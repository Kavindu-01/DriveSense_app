package com.example.drivesense_app

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import org.json.JSONArray
import org.json.JSONObject

class SafetyStore(context:Context) : SQLiteOpenHelper(context.applicationContext,"drivesense_real.db",null,2) {
    private val prefs=context.applicationContext.getSharedPreferences("safety_config",Context.MODE_PRIVATE)
    private val bundled:JSONArray by lazy {
        context.applicationContext.assets.open("crash_hotspots.json").bufferedReader().use { JSONArray(it.readText()) }
    }
    private var hotspotCache:JSONArray?=null
    override fun onCreate(db:SQLiteDatabase) {
        db.execSQL("CREATE TABLE trips (id INTEGER PRIMARY KEY, data TEXT NOT NULL)")
        db.execSQL("CREATE TABLE events (id INTEGER PRIMARY KEY AUTOINCREMENT, trip INTEGER NOT NULL DEFAULT 0, data TEXT NOT NULL)")
        db.execSQL("CREATE INDEX events_trip ON events(trip)")
        db.execSQL("CREATE TABLE points (id INTEGER PRIMARY KEY AUTOINCREMENT, trip INTEGER NOT NULL, lat REAL NOT NULL, lon REAL NOT NULL)")
    }
    override fun onUpgrade(db:SQLiteDatabase,old:Int,new:Int) {
        if(old<2) {
            db.execSQL("ALTER TABLE events ADD COLUMN trip INTEGER NOT NULL DEFAULT 0")
            db.rawQuery("SELECT id,data FROM events",null).use { c ->
                while(c.moveToNext()) {
                    val trip=try { JSONObject(c.getString(1)).optLong("trip",0) } catch(_:Exception) { 0L }
                    db.execSQL("UPDATE events SET trip=? WHERE id=?",arrayOf<Any>(trip,c.getLong(0)))
                }
            }
            db.execSQL("CREATE INDEX IF NOT EXISTS events_trip ON events(trip)")
        }
    }
    fun settings():JSONObject {
        val saved=prefs.getString("settings",null)
        val defaults=JSONObject("""{"name":"","phone":"","vehicle":"motorcycle","plate":"","contact":"","autoDispatch":false,"countdown":30,"camera":true,"driverSide":"center","kmPerLitre":35,"volume":0.8,"language":"en","smsLanguage":"en","onboarded":false,"languageChosen":false,"uiVersion":2,"emergencyEnabled":true,"headFallback":true,"lowLight":true,"cameraMode":"auto"}""")
        if(saved!=null) {
            val old=JSONObject(saved)
            old.keys().forEach { key -> defaults.put(key,old.get(key)) }
            if(old.optInt("uiVersion",0)<2) {
                defaults.put("autoDispatch",false).put("onboarded",false).put("languageChosen",false).put("uiVersion",2)
                prefs.edit().putString("settings",defaults.toString()).apply()
            }
        }
        val obsoleteDestination = defaults.remove("testDestination") != null
        defaults.remove("cameraMode")
        if(obsoleteDestination) saveSettings(defaults)
        return defaults
    }
    fun saveSettings(json:JSONObject) {
        json.remove("testDestination")
        json.remove("cameraMode")
        prefs.edit().putString("settings",json.toString()).apply()
    }
    fun event(type:String,message:String,lat:Double?,lon:Double?,trip:Long=0,safety:Double=0.0,smoothness:Double=0.0,
              maneuver:String?=null,maneuverTime:Long?=null):Long {
        val j=JSONObject().put("time",System.currentTimeMillis()).put("trip",trip).put("type",type).put("message",message)
            .put("lat",lat ?: JSONObject.NULL).put("lon",lon ?: JSONObject.NULL)
            .put("safetyWeight",safety).put("smoothnessWeight",smoothness).put("reviewedNormal",false)
        if(maneuver!=null) j.put("scoredManeuver",maneuver)
        if(maneuverTime!=null) j.put("maneuverTime",maneuverTime)
        return writableDatabase.insertOrThrow("events",null,android.content.ContentValues().apply { put("data",j.toString()); put("trip",trip) })
    }
    fun tripEvents(trip:Long):JSONArray {
        val events=JSONArray()
        readableDatabase.rawQuery("SELECT id,data FROM events WHERE trip=? ORDER BY id",arrayOf(trip.toString())).use { c ->
            while(c.moveToNext()) {
                val j=JSONObject(c.getString(1))
                if(j.optLong("trip")==trip) {
                    if(!j.has("scoredManeuver")) {
                        val maneuver=when {
                            // These historical detectors already required motion corroboration.
                            j.optString("type")=="braking" &&
                                j.optString("message")=="Quality-checked speed drop with motion corroboration where available" -> ScoredManeuver.BRAKING
                            j.optString("type")=="motion" &&
                                j.optString("message")=="Repeated rapid speed-increase candidate" -> ScoredManeuver.ACCELERATION
                            else -> null
                        }
                        if(maneuver!=null) j.put("scoredManeuver",maneuver.name)
                    }
                    events.put(j.put("id",c.getLong(0)))
                }
            }
        }
        return events
    }
    fun score(json:JSONObject):JSONObject {
        if(json.optInt("scoreVersion") !in 2..ScorePolicy.VERSION) return json
        val events=tripEvents(json.getLong("id"))
        val inputs=(0 until events.length()).map { events.getJSONObject(it) }.map {
            val kind=it.optString("scoredManeuver")
            ScoreEvent(it.optString("type"),it.optDouble("safetyWeight",0.0),it.optDouble("smoothnessWeight",0.0),
                it.optBoolean("reviewedNormal"),it.optLong("maneuverTime",it.optLong("time")),
                ScoredManeuver.entries.find { maneuver -> maneuver.name==kind })
        }
        val result=ScorePolicy.calculate(json.optDouble("duration"),json.optDouble("distance"),
            json.optDouble("gpsObservedSeconds",0.0),json.optDouble("eyeObservedSeconds",0.0),inputs)
        return json.put("scoreVersion",ScorePolicy.VERSION).put("score",result.score ?: JSONObject.NULL).put("safetyScore",result.safety ?: JSONObject.NULL)
            .put("smoothnessScore",result.smoothness ?: JSONObject.NULL).put("scoreStatus",result.status)
            .put("scoredEvents",result.counted).put("reviewedEvents",result.reviewed)
    }
    fun reviewEvent(id:Long,normal:Boolean):Boolean {
        var trip=0L
        readableDatabase.rawQuery("SELECT data FROM events WHERE id=?",arrayOf(id.toString())).use { c ->
            if(!c.moveToFirst()) return false
            val j=JSONObject(c.getString(0)); trip=j.optLong("trip")
            if(trip==0L || j.optString("type") !in listOf("braking","motion","bump","risk_pattern","confirmed_fatigue","head_movement")) return false
            j.put("reviewedNormal",normal).put("reviewedAt",System.currentTimeMillis())
            writableDatabase.execSQL("UPDATE events SET data=? WHERE id=?",arrayOf<Any>(j.toString(),id))
        }
        readableDatabase.rawQuery("SELECT data FROM trips WHERE id=?",arrayOf(trip.toString())).use { c ->
            if(c.moveToFirst()) saveTrip(JSONObject(c.getString(0)))
        }
        return true
    }
    fun point(trip:Long,lat:Double,lon:Double) { writableDatabase.execSQL("INSERT INTO points(trip,lat,lon) VALUES (?,?,?)",arrayOf<Any>(trip,lat,lon)) }
    fun saveTrip(json:JSONObject):JSONObject {
        val result=score(json)
        writableDatabase.execSQL("INSERT OR REPLACE INTO trips(id,data) VALUES (?,?)",arrayOf<Any>(json.getLong("id"),result.toString()))
        return result
    }
    fun history():String {
        val trips=JSONArray(); val events=JSONArray()
        readableDatabase.rawQuery("SELECT data FROM trips ORDER BY id DESC LIMIT 100",null).use { c ->
            while(c.moveToNext()) {
                val trip=JSONObject(c.getString(0))
                trips.put(if(trip.optInt("scoreVersion") in 2 until ScorePolicy.VERSION) score(trip) else trip)
            }
        }
        readableDatabase.rawQuery("SELECT id,data FROM events ORDER BY id DESC LIMIT 200",null).use { c -> while(c.moveToNext()) events.put(JSONObject(c.getString(1)).put("id",c.getLong(0))) }
        return JSONObject().put("trips",trips).put("events",events).toString()
    }
    fun route(trip:Long):JSONArray {
        val points=JSONArray()
        readableDatabase.rawQuery("SELECT lat,lon FROM points WHERE trip=? ORDER BY id",arrayOf(trip.toString())).use { c ->
            // Bound map rendering while retaining the complete trip's start and end.
            val stride=maxOf(1,(c.count+4998)/4999)
            var index=0
            while(c.moveToNext()) {
                if(index%stride==0 || index==c.count-1) points.put(JSONArray().put(c.getDouble(0)).put(c.getDouble(1)))
                index++
            }
        }
        return points
    }
    fun recentRoutes(): JSONArray {
        val routes = JSONArray()
        readableDatabase.rawQuery(
            "SELECT id,data FROM trips WHERE id IN (SELECT trip FROM points GROUP BY trip HAVING COUNT(*) > 1) ORDER BY id DESC",
            null
        ).use { cursor ->
            while (routes.length() < 10 && cursor.moveToNext()) {
                if(JSONObject(cursor.getString(1)).optBoolean("complete",true)) routes.put(route(cursor.getLong(0)))
            }
        }
        return routes
    }
    fun hotspots():JSONArray {
        hotspotCache?.let { return it }
        val result=JSONArray(); val ids=mutableSetOf<String>()
        for(i in 0 until bundled.length()) {
            val row=bundled.getJSONObject(i); result.put(row); ids.add(row.getString("id"))
        }
        val custom=JSONArray(prefs.getString("hotspots","[]")!!)
        for(i in 0 until custom.length()) {
            val row=custom.getJSONObject(i)
            if(ids.add(row.getString("id"))) {
                // Imports have no independently checked location or crash-risk provenance.
                result.put(JSONObject(row.toString()).put("alertsEnabled",false).put("priority",0)
                    .put("coordinateStatus","needs_review").put("riskEvidence","team_reported"))
            }
        }
        return result.also { hotspotCache=it }
    }
    fun importHotspots(text:String):String {
        val input=JSONArray(text); require(input.length()<=2000) { "Maximum 2000 hotspots per import" }
        val clean=JSONArray(); val ids=mutableSetOf<String>()
        for(i in 0 until input.length()) {
            val j=input.getJSONObject(i)
            val lat=j.getDouble("latitude"); val lon=j.getDouble("longitude")
            require(lat.isFinite() && lon.isFinite() && lat in 5.8..10.0 && lon in 79.0..82.0) { "Invalid Sri Lanka coordinates at record $i" }
            require(j.getString("source").isNotBlank() && j.getString("name").isNotBlank()) { "Each record needs name and source" }
            val id=j.getString("id"); require(ids.add(id) && id.isNotBlank()) { "Duplicate or missing ID" }
            clean.put(JSONObject(j.toString()).put("id",id).put("name",j.getString("name").take(150)).put("latitude",lat).put("longitude",lon).put("source",j.getString("source").take(500)).put("period",j.optString("period","Unknown observation period"))
                .put("alertsEnabled",false).put("priority",0).put("coordinateStatus","needs_review").put("riskEvidence","team_reported").put("radiusMeters",100))
        }
        prefs.edit().putString("hotspots",clean.toString()).apply()
        hotspotCache=null
        return "Imported ${clean.length()} sourced locations. Verify provenance before relying on warnings."
    }
    fun clearHistory() { writableDatabase.execSQL("DELETE FROM points"); writableDatabase.execSQL("DELETE FROM trips"); writableDatabase.execSQL("DELETE FROM events") }
    fun idleSnapshot():String = JSONObject().put("running",false).put("cameraStatus","Stopped").put("audioStatus","Stopped").put("hotspots",hotspots()).put("route",JSONArray()).put("warning","").put("countdown",-1).toString()
}
