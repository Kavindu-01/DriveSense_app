package com.example.drivesense_app

import android.app.Application
import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[35],application=Application::class,manifest=Config.NONE)
class HotspotStoreTest {
    private val app:Context get()=RuntimeEnvironment.getApplication()
    @Before fun reset() { app.getSharedPreferences("safety_config",Context.MODE_PRIVATE).edit().clear().commit() }
    @Test fun bundledLocationsAreAvailableWithoutAnImportAndRetainAudit() {
        SafetyStore(app).use { store ->
            val rows=store.hotspots(); assertEquals(90,rows.length())
            val all=(0 until rows.length()).map { rows.getJSONObject(it) }
            assertEquals(90,all.count { it.getBoolean("alertsEnabled") })
            assertEquals(50,all.count { it.getString("province")=="Western" && it.getBoolean("alertsEnabled") })
            assertEquals(20,all.count { it.getString("province")=="North Western" && it.getBoolean("alertsEnabled") })
            assertEquals(20,all.count { it.getString("province")=="Southern" && it.getBoolean("alertsEnabled") })
            assertEquals(90,all.map { it.getString("id") }.toSet().size)
            assertTrue(all.all { it.getInt("radiusMeters")==100 && it.has("originalLatitude") })
            val nupe=all.single { it.getString("id")=="southern-02" }
            assertEquals(2,nupe.getInt("priority")); assertEquals("2023",nupe.getString("period"))
            assertTrue(nupe.getDouble("coordinateAdjustmentMeters")>100)
            assertEquals("historical_severity",nupe.getString("riskEvidence"))
            val motorway=all.single { it.getString("id")=="southern-14" }
            assertTrue(motorway.getBoolean("alertsEnabled"))
            assertEquals("representative_road_point",motorway.getString("coordinateStatus"))
            assertTrue(motorway.getString("sourceName").contains("76 km"))
            assertFalse(motorway.getString("name").contains("76 km"))
            val katukurunda=all.single { it.getString("id")=="western-48" }
            assertEquals("Katukurunda Junction",katukurunda.getString("name"))
            assertEquals(6.5611121,katukurunda.getDouble("latitude"),0.000001)
        }
    }
    @Test fun arbitraryImportsCannotClaimVerifiedPriorityOrReplaceBundledEntries() {
        SafetyStore(app).use { store ->
            store.hotspots() // populate cache before import
            fun row(id:String)=JSONObject().put("id",id).put("name","Imported place").put("latitude",6.9).put("longitude",79.9)
                .put("source","My notes").put("alertsEnabled",true).put("priority",99).put("extraEvidence","Keep this")
            store.importHotspots(JSONArray().put(row("custom")).put(row("southern-02")).toString())
            val rows=store.hotspots(); assertEquals(91,rows.length())
            val custom=(0 until rows.length()).map { rows.getJSONObject(it) }.single { it.getString("id")=="custom" }
            assertFalse(custom.getBoolean("alertsEnabled")); assertEquals(0,custom.getInt("priority"))
            assertEquals("Keep this",custom.getString("extraEvidence"))
            val nupe=(0 until rows.length()).map { rows.getJSONObject(it) }.single { it.getString("id")=="southern-02" }
            assertNotEquals("Imported place",nupe.getString("name"))
        }
    }
    @Test fun legacyImportsAreRetainedAsReviewOnly() {
        val old=JSONArray().put(JSONObject().put("id","old").put("name","Old point").put("latitude",6.8).put("longitude",80.1).put("source","Team"))
        app.getSharedPreferences("safety_config",Context.MODE_PRIVATE).edit().putString("hotspots",old.toString()).commit()
        SafetyStore(app).use { store ->
            assertEquals(91,store.hotspots().length())
            assertFalse(store.hotspots().getJSONObject(90).getBoolean("alertsEnabled"))
        }
    }
}
