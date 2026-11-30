package com.example.drivesense_app

import android.app.Application
import android.content.Context
import android.content.Intent
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[35],application=Application::class,manifest=Config.NONE)
class StoreRevisionTest {
    private val app:Context get()=RuntimeEnvironment.getApplication()

    @Test fun saved07TripsRecalculateWhenDataAllowsAndKeepOriginalEvidence() {
        SafetyStore(app).use { store ->
            val trip=JSONObject().put("id",12).put("scoreVersion",2).put("duration",7200)
                .put("distance",28000).put("gpsObservedSeconds",2800).put("eyeObservedSeconds",0)
                .put("scoreStatus","insufficient")
            store.writableDatabase.execSQL("INSERT INTO trips(id,data) VALUES (?,?)",arrayOf<Any>(12,trip.toString()))
            val short=JSONObject(trip.toString()).put("id",13).put("gpsObservedSeconds",12)
            store.writableDatabase.execSQL("INSERT INTO trips(id,data) VALUES (?,?)",arrayOf<Any>(13,short.toString()))
            val event=store.event("risk_pattern","Original evidence",null,null,12,15.0,10.0)
            store.point(12,6.9,79.9); store.point(12,6.92,79.92)
            fun trips()=JSONObject(store.history()).getJSONArray("trips")
            assertTrue(trips().getJSONObject(0).isNull("score"))
            assertEquals(ScorePolicy.VERSION,trips().getJSONObject(1).getInt("scoreVersion"))
            assertTrue(trips().getJSONObject(1).getInt("score")<100)
            assertTrue(store.reviewEvent(event,true))
            assertEquals(100,trips().getJSONObject(1).getInt("score"))
            assertEquals(1,store.recentRoutes().length())
            assertEquals(2,store.route(12).length())
            assertEquals("Original evidence",store.tripEvents(12).getJSONObject(0).getString("message"))
        }
    }

    @Test fun savedVersionThreePerfectScoreUsesRetainedBrakingEvidence() {
        SafetyStore(app).use { store ->
            val trip=JSONObject().put("id",22).put("scoreVersion",3).put("duration",3600)
                .put("distance",28000).put("gpsObservedSeconds",2800).put("score",100)
            store.writableDatabase.execSQL("INSERT INTO trips(id,data) VALUES (?,?)",arrayOf<Any>(22,trip.toString()))
            val detail="Quality-checked speed drop with motion corroboration where available"
            val first=store.event("braking",detail,null,null,22)
            store.event("braking",detail,null,null,22)
            val original=store.tripEvents(22).getJSONObject(0)
            original.put("time",original.getLong("time")-30000)
            store.writableDatabase.execSQL("UPDATE events SET data=? WHERE id=?",arrayOf<Any>(original.toString(),first))
            fun score()=JSONObject(store.history()).getJSONArray("trips").getJSONObject(0).getInt("score")
            assertTrue(score()<100)
            assertTrue(store.reviewEvent(first,true))
            assertEquals(100,score())
        }
    }

    @Test fun queuedLegacyIncidentAndLateReceiptCannotSendOnUpgrade() {
        val recipient=JSONObject().put("number","+94770000000").put("attempt",1).put("state","retry_wait")
            .put("parts",JSONArray().put(JSONObject()))
        val incident=JSONObject().put("id","legacy").put("message","old").put("recipients",JSONArray().put(recipient))
        val prefs=app.getSharedPreferences("emergency_outbox",Context.MODE_PRIVATE)
        prefs.edit().putString("items",JSONArray().put(incident).toString()).commit()
        SmsOutbox.pump(app)
        assertEquals("cancelled",SmsOutbox.report(app).getJSONObject(0).getString("state"))
        SmsOutbox.receipt(app,Intent().setAction(app.packageName+".SMS_SENT")
            .putExtra("incident","legacy").putExtra("recipient",0).putExtra("part",0).putExtra("attempt",1),4)
        assertEquals("cancelled",SmsOutbox.report(app).getJSONObject(0).getString("state"))
    }

    @Test fun missingSmsPermissionShowsFailureAndDoesNotSubmit() {
        org.robolectric.Shadows.shadowOf(RuntimeEnvironment.getApplication()).denyPermissions(android.Manifest.permission.SEND_SMS)
        SafetyStore(app).use { it.saveSettings(JSONObject().put("contact","+94770000000").put("uiVersion",2)) }
        SmsOutbox.enqueue(app,"no-permission","+94770000000","Host simulation")
        val record=SmsOutbox.report(app).getJSONObject(0)
        assertEquals("permission_missing",record.getString("state"))
        assertEquals(0,record.getInt("attempt"))
        assertFalse(record.toString().contains("+94770000000"))
    }
}
