package com.example.drivesense_app

import android.app.*
import android.content.*
import android.os.Build
import android.os.SystemClock
import android.telephony.SmsManager
import android.telephony.SmsMessage
import org.json.*

/** Local durable outbox. No SMS composer, network server, or per-event chooser. */
object SmsOutbox {
    private fun prefs(c:Context)=c.getSharedPreferences("emergency_outbox",Context.MODE_PRIVATE)
    private fun read(c:Context)=JSONArray(prefs(c).getString("items","[]"))
    private fun save(c:Context,a:JSONArray) {
        val storage=prefs(c)
        val value=a.toString()
        if(storage.getString("items","[]")!=value) storage.edit().putString("items",value).commit()
    }
    @Synchronized fun enqueue(c:Context,id:String,target:String,message:String) {
        if(!EmergencyPolicy.validNumber(target)) return
        val a=read(c)
        if((0 until a.length()).any { a.getJSONObject(it).getString("id")==id }) return
        val recipients=JSONArray().put(JSONObject().put("number",target).put("attempt",0)
            .put("state","queued").put("due",System.currentTimeMillis()))
        val j=JSONObject().put("id",id).put("contactOnly",true).put("message",message)
            .put("created",System.currentTimeMillis()).put("recipients",recipients)
        val bounded=JSONArray()
        for(i in maxOf(0,a.length()-9) until a.length()) bounded.put(a.getJSONObject(i))
        bounded.put(j); save(c,bounded); pump(c)
    }
    @Synchronized fun cancelPending(c:Context,id:String) {
        val a=read(c)
        for(i in 0 until a.length()) {
            val j=a.getJSONObject(i)
            if(j.getString("id")!=id) continue
            j.put("cancelled",true)
            val recipients=j.getJSONArray("recipients")
            for(k in 0 until recipients.length()) {
                val r=recipients.getJSONObject(k)
                if(r.optString("state") in listOf("queued","retry_wait")) r.put("state","cancelled")
            }
        }
        save(c,a)
    }
    @Suppress("DEPRECATION")
    private fun manager(c:Context):SmsManager=if(Build.VERSION.SDK_INT>=31) c.getSystemService(SmsManager::class.java) else SmsManager.getDefault()
    @Synchronized fun pump(c:Context) {
        val a=read(c)
        if(a.length()==0) return
        val settings=SafetyStore(c).use { it.settings() }
        val contact=settings.optString("contact").replace(" ","")
        val enabled=settings.optBoolean("emergencyEnabled",true)
        val t=System.currentTimeMillis()
        for(i in 0 until a.length()) {
            val j=a.getJSONObject(i); val rs=j.getJSONArray("recipients")
            if(j.optBoolean("cancelled")) continue
            for(k in 0 until rs.length()) {
                val r=rs.getJSONObject(k); val state=r.optString("state")
                if(state in listOf("queued","retry_wait") &&
                    (!j.optBoolean("contactOnly") || !enabled || r.optString("number")!=contact)) {
                    r.put("state","cancelled")
                    continue
                }
                if(state=="sending" && t-r.optLong("submitted")>45000) {
                    r.put("state","submission_unknown") // No retry: it may already have been sent.
                }
                if(state !in listOf("queued","retry_wait") || t<r.optLong("due")) continue
                if(c.checkSelfPermission(android.Manifest.permission.SEND_SMS)!=android.content.pm.PackageManager.PERMISSION_GRANTED) {
                    r.put("state","permission_missing"); continue
                }
                val attempt=r.optInt("attempt")+1
                try {
                    val sms=manager(c); val parts=sms.divideMessage(j.getString("message"))
                    r.put("attempt",attempt).put("state","sending").put("submitted",t)
                    val ps=JSONArray(); val sent=ArrayList<PendingIntent>(); val delivered=ArrayList<PendingIntent>()
                    for(part in parts.indices) {
                        ps.put(JSONObject().put("sent",false).put("delivered",false).put("failed",false))
                        fun intent(action:String,mutable:Boolean):PendingIntent {
                            val payload=Intent(c,SmsStatusReceiver::class.java).setAction(c.packageName+action)
                                .putExtra("incident",j.getString("id")).putExtra("recipient",k).putExtra("attempt",attempt).putExtra("part",part)
                            val request=(j.getString("id")+":"+k+":"+attempt+":"+part+action).hashCode() and Int.MAX_VALUE
                            return PendingIntent.getBroadcast(c,request,payload,PendingIntent.FLAG_UPDATE_CURRENT or
                                if(mutable && Build.VERSION.SDK_INT>=31) PendingIntent.FLAG_MUTABLE else PendingIntent.FLAG_IMMUTABLE)
                        }
                        sent.add(intent(".SMS_SENT",false)); delivered.add(intent(".SMS_DELIVERED",true))
                    }
                    r.put("parts",ps)
                    // Persist before handing work to the modem; callbacks may arrive immediately.
                    save(c,a)
                    sms.sendMultipartTextMessage(r.getString("number"),null,parts,sent,delivered)
                } catch(e:Exception) {
                    r.put("state",if(e is SecurityException) "permission_missing" else "failed").put("error",e.javaClass.simpleName)
                }
            }
        }
        save(c,a)
    }
    @Synchronized fun receipt(c:Context,intent:Intent,result:Int) {
        val a=read(c)
        for(i in 0 until a.length()) {
            val j=a.getJSONObject(i)
            if(j.getString("id")!=intent.getStringExtra("incident")) continue
            val r=j.getJSONArray("recipients").optJSONObject(intent.getIntExtra("recipient",-1)) ?: continue
            if(r.optInt("attempt")!=intent.getIntExtra("attempt",-1)) continue
            val parts=r.optJSONArray("parts") ?: continue
            val p=parts.optJSONObject(intent.getIntExtra("part",-1)) ?: continue
            if(intent.action?.endsWith("SMS_SENT")==true) {
                if(result==Activity.RESULT_OK) p.put("sent",true)
                else p.put("failed",true).put("errorCode",result)
            } else {
                val pdu=intent.getByteArrayExtra("pdu")
                @Suppress("DEPRECATION")
                val report=try { if(pdu!=null) SmsMessage.createFromPdu(pdu,intent.getStringExtra("format") ?: "3gpp") else null } catch(_:Exception) { null }
                if(report!=null && report.status in 0..31) p.put("delivered",true).put("sent",true)
                else p.put("deliveryReport",true)
            }
            val all=(0 until parts.length()).map { parts.getJSONObject(it) }
            val decision=SmsReceiptPolicy.decide(all.map {
                SmsPartState(it.optBoolean("sent"),it.optBoolean("delivered"),it.optBoolean("failed"),it.optInt("errorCode"))
            },r.optInt("attempt"),j.optBoolean("cancelled") || !j.optBoolean("contactOnly") || r.optString("state")=="cancelled")
            if(decision!=null) {
                r.put("state",decision.state)
                decision.delay?.let { delay ->
                    r.put("due",System.currentTimeMillis()+delay)
                    val retry=PendingIntent.getBroadcast(c,j.getString("id").hashCode(),
                        Intent(c,SmsStatusReceiver::class.java).setAction(c.packageName+".SMS_RETRY"),
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                    (c.getSystemService(Context.ALARM_SERVICE) as AlarmManager)
                        .setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP,SystemClock.elapsedRealtime()+delay,retry)
                }
            }
        }
        save(c,a)
    }
    @Synchronized fun report(c:Context):JSONArray {
        val a=read(c); val out=JSONArray()
        for(i in 0 until a.length()) {
            val j=a.getJSONObject(i); val rs=j.getJSONArray("recipients")
            for(k in 0 until rs.length()) {
                val r=rs.getJSONObject(k); val n=r.getString("number")
                out.put(JSONObject().put("incident",j.getString("id")).put("recipient","•••"+n.takeLast(4))
                    .put("state",r.optString("state")).put("attempt",r.optInt("attempt")))
            }
        }
        return out
    }
}
class SmsStatusReceiver:BroadcastReceiver() {
    override fun onReceive(context:Context,intent:Intent) {
        if(intent.action?.endsWith("SMS_RETRY")==true) SmsOutbox.pump(context)
        else SmsOutbox.receipt(context,intent,resultCode)
    }
}

