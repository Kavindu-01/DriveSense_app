package com.example.drivesense_app
import kotlin.math.*

data class HeadResult(val phase:String,val signal:String?=null,val calibrated:Boolean=false,val cycles:Int=0)
class HeadMovementRule {
    private val samples=ArrayDeque<Triple<Long,Double,Double>>()
    private var basePitch:Double?=null
    private var baseRoll=0.0
    private var last=0L
    private var downAt:Long?=null
    private var droopAt:Long?=null
    private var neutralSeen=false
    private val cycles=ArrayDeque<Long>()
    private var lastAlert= -60000L
    var result=HeadResult("waiting"); private set
    fun reset() { samples.clear(); basePitch=null; baseRoll=0.0; pause(); cycles.clear(); lastAlert= -60000 }
    fun pause() { last=0; downAt=null; droopAt=null; neutralSeen=false; result=HeadResult("waiting",calibrated=basePitch!=null) }
    fun observe(t:Long,pitch:Double?,roll:Double?,yaw:Double?,stable:Boolean,support:Boolean,
                sparse:Boolean=false):HeadResult {
        if(pitch==null || roll==null || yaw==null || !pitch.isFinite() || !roll.isFinite() || !yaw.isFinite()) {
            pause(); return result
        }
        if(!stable) { pause(); samples.clear(); cycles.clear(); result=HeadResult("phone_moving",calibrated=basePitch!=null); return result }
        if(last!=0L && t<=last) return result
        if(last!=0L && t-last>(if(sparse) 2200 else 1500)) {
            downAt=null; droopAt=null; neutralSeen=false; samples.clear(); cycles.clear()
        }
        last=t
        val base=basePitch
        if(base==null) {
            if(abs(yaw)>30 || abs(roll)>30) { samples.clear(); return HeadResult("face_forward").also { result=it } }
            samples.addLast(Triple(t,pitch,roll))
            while(samples.isNotEmpty() && t-samples.first().first>(if(sparse) 4200 else 2200)) samples.removeFirst()
            if(samples.size>=(if(sparse) 3 else 6) && t-samples.first().first>=1000) {
                val ordered=samples.map { it.second }.sorted()
                if(ordered.last()-ordered.first()<=10) {
                    basePitch=ordered[ordered.size/2]; baseRoll=samples.map { it.third }.sorted()[samples.size/2]
                    neutralSeen=true
                }
            }
            result=HeadResult(if(basePitch==null) "learning" else "ready",calibrated=basePitch!=null)
            return result
        }
        if(abs(yaw)>40) {
            downAt=null; droopAt=null; neutralSeen=false
            return HeadResult("looking_away",calibrated=true,cycles=cycles.size).also { result=it }
        }
        val down=base-pitch; val side=abs(roll-baseRoll)
        val drooping=down>=12 || side>=22
        if(down>=10 && neutralSeen && downAt==null) { downAt=t; neutralSeen=false }
        if(drooping) {
            if(droopAt==null) droopAt=t
            if(support && t-droopAt!!>=2500 && t-lastAlert>15000) {
                lastAlert=t
                return HeadResult("drooping","supported_droop",true,cycles.size).also { result=it }
            }
        } else droopAt=null
        if(down<5 && side<12) {
            val started=downAt
            if(started!=null && t-started in 350..3500) {
                cycles.addLast(t)
                while(cycles.isNotEmpty() && t-cycles.first()>45000) cycles.removeFirst()
                downAt=null
                if(cycles.size>=2 && t-lastAlert>15000 && (!sparse || support)) {
                    lastAlert=t; val count=cycles.size; cycles.clear(); neutralSeen=true
                    return HeadResult("ready","repeated_nods",true,count).also { result=it }
                }
            }
            downAt=null; neutralSeen=true
            if(abs(down)<4 && side<8) { basePitch=base*.995+pitch*.005; baseRoll=baseRoll*.995+roll*.005 }
        }
        if(downAt!=null && t-downAt!!>3500) downAt=null
        result=HeadResult(if(drooping) "drooping" else if(down< -15) "looking_up" else "ready",calibrated=true,cycles=cycles.size)
        return result
    }
}

data class ScoreEvent(val type:String,val safety:Double=0.0,val smoothness:Double=0.0,val reviewedNormal:Boolean=false,
                      val time:Long=0,val maneuver:ScoredManeuver?=null)
enum class ScoredManeuver(val safety:Double,val smoothness:Double) {
    BRAKING(3.0,4.0), ACCELERATION(2.0,4.0), TURNING(3.0,3.0)
}
data class ScoreResult(val score:Int?,val safety:Int?,val smoothness:Int?,val status:String,val counted:Int,val reviewed:Int)
object ScorePolicy {
    const val VERSION = 4

    // Count non-overlapping pairs of the same independently corroborated maneuver.
    private fun repeatedManeuvers(events:List<ScoreEvent>):List<ScoredManeuver> = buildList {
        val pending=mutableMapOf<ScoredManeuver,Long>()
        for(event in events) {
            val maneuver=event.maneuver ?: continue
            val earlier=pending[maneuver]
            when {
                earlier==null || event.time-earlier>90000 -> pending[maneuver]=event.time
                event.time-earlier>=7000 -> { add(maneuver); pending.remove(maneuver) }
            }
        }
    }

    @Suppress("UNUSED_PARAMETER")
    fun calculate(duration:Double,distance:Double,gpsSeconds:Double,eyeSeconds:Double,events:List<ScoreEvent>):ScoreResult {
        val reviewed=events.count { it.reviewedNormal }
        val ordered=events.sortedBy { it.time }
        val usable=ordered.filterNot { it.reviewedNormal }
        val repeated=repeatedManeuvers(usable)
        // Older trips may only retain an aggregated warning. Avoid charging both records.
        var lastLegacy:Long?=null
        val legacy=if(repeatedManeuvers(ordered).isEmpty()) usable.filter { event ->
            if(event.type!="risk_pattern" || (lastLegacy?.let { event.time-it<30000 }==true)) false
            else { lastLegacy=event.time; true }
        } else emptyList()
        val counted=repeated.size+legacy.size
        if(!duration.isFinite() || !distance.isFinite() || !gpsSeconds.isFinite() || duration<120 || gpsSeconds<60)
            return ScoreResult(null,null,null,"insufficient",counted,reviewed)
        val exposure=max(1.0,sqrt(max(0.0,distance)/5000+gpsSeconds/600))
        val safetyPenalty=repeated.sumOf { it.safety }+legacy.sumOf { it.safety }
        val smoothPenalty=repeated.sumOf { it.smoothness }+legacy.sumOf { it.smoothness }
        fun score(penalty:Double):Int {
            if(penalty<=0) return 100
            return (100-(penalty/exposure).roundToInt().coerceIn(1,100))
        }
        return ScoreResult(score(safetyPenalty*.8+smoothPenalty*.2),score(safetyPenalty),score(smoothPenalty),
            "provisional",counted,reviewed)
    }
}
data class CrashContext(val peakG:Double,val highForceMs:Long,val saturated:Boolean,val rangeG:Double,
                        val gps:Boolean,val audio:Boolean,val orientation:Boolean,val movingRecently:Boolean,val still:Boolean)
object CrashPolicy {
    fun severity(c:CrashContext):String {
        val impact=c.peakG>=4 || c.saturated
        val groups=listOf(impact,c.gps,c.audio).count { it }
        val severeForce=if(c.saturated) c.rangeG>=15
            else c.peakG>=15 && c.highForceMs>=40
        if(severeForce && c.movingRecently && c.gps && c.audio && c.orientation) return "severe"
        if(groups>=2 && c.gps && c.still && c.movingRecently) return "uncertain"
        return "none"
    }
}
object EmergencyPolicy {
    fun validNumber(n:String)=n.replace(" ","").matches(Regex("\\+?[0-9]{9,15}"))
    fun retryable(result:Int)=result in setOf(1,2,4) // generic failure, radio off, no service
    fun retryDelay(attempt:Int):Long?=when(attempt) { 1->15000L; 2->45000L; else->null }
}
data class SmsPartState(val sent:Boolean=false,val delivered:Boolean=false,val failed:Boolean=false,val error:Int=0)
data class SmsDecision(val state:String,val delay:Long?=null)
object SmsReceiptPolicy {
    fun decide(parts:List<SmsPartState>,attempt:Int,cancelled:Boolean):SmsDecision? {
        if(parts.isEmpty()) return null
        if(parts.all { it.delivered }) return SmsDecision("delivered")
        if(parts.all { it.sent }) return SmsDecision("sent_delivery_unknown")
        val failed=parts.filter { it.failed }
        if(failed.isEmpty() || !parts.all { it.sent || it.failed }) return null
        if(cancelled) return SmsDecision("cancelled")
        val delay=EmergencyPolicy.retryDelay(attempt)
        if(delay!=null && parts.none { it.sent } && failed.all { EmergencyPolicy.retryable(it.error) })
            return SmsDecision("retry_wait",delay)
        return SmsDecision(if(parts.any { it.sent }) "partially_sent" else "failed")
    }
}
object LowLight {
    fun contrast(bytes:ByteArray,size:Int):Double {
        val m=mean(bytes,size); var sum=0.0; var n=0
        for(i in 0 until min(size,bytes.size) step max(1,min(size,bytes.size)/8192)) { val d=(bytes[i].toInt() and 255)-m; sum+=d*d; n++ }
        return sqrt(sum/max(1,n))
    }
    fun needsBoost(bytes:ByteArray,size:Int):Boolean {
        val m=mean(bytes,size)
        if(m<5 || contrast(bytes,size)<3) return false
        if(m<=75) return true
        var dark=0; var bright=0; var count=0
        for(i in 0 until min(size,bytes.size) step max(1,min(size,bytes.size)/8192)) {
            val y=bytes[i].toInt() and 255; if(y in 17..55) dark++; if(y>120) bright++; count++
        }
        return dark>count/12 && bright>count/4
    }
    fun mean(bytes:ByteArray,size:Int):Double {
        if(size<=0) return 0.0
        var total=0L; var count=0
        for(i in 0 until min(size,bytes.size) step max(1,min(size,bytes.size)/8192)) { total+=bytes[i].toInt() and 255; count++ }
        return total.toDouble()/max(1,count)
    }
    fun enhance(bytes:ByteArray,lumaSize:Int):ByteArray {
        val mean=mean(bytes,lumaSize)
        if(!needsBoost(bytes,lumaSize)) return bytes
        val gain=(100/max(1.0,mean)).coerceIn(1.0,2.5)
        val lut=IntArray(256) { y ->
            if(mean<=90) (((y-16)*gain)+16).roundToInt().coerceIn(0,235)
            else (max(0.0,(y-16)/219.0).pow(.65)*219+16).roundToInt().coerceIn(0,235)
        }
        return bytes.copyOf().also { out ->
            for(i in 0 until min(lumaSize,out.size)) out[i]=lut[out[i].toInt() and 255].toByte()
        }
    }
}
object AlarmWave {
    fun samples(rate:Int=22050):ShortArray=ShortArray(rate*2) { i ->
        val t=i.toDouble()/rate
        val frequency=if((t*4).toInt()%2==0) 850.0 else 1350.0
        (sin(2*PI*frequency*t)*26000).toInt().toShort()
    }
}

