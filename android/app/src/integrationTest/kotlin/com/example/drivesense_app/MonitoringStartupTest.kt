package com.example.drivesense_app

import android.Manifest
import android.app.Application
import android.content.Intent
import android.location.Location
import android.location.LocationManager
import android.os.Looper
import android.os.SystemClock
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.annotation.LooperMode
import java.time.Duration

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[35],application=DriveSenseApplication::class)
@LooperMode(LooperMode.Mode.PAUSED)
class MonitoringStartupTest {
    @Test fun gpsSubscriptionRecoversAfterPrecisePermissionAndProviderEnable() {
        val app=RuntimeEnvironment.getApplication()
        val permissions=Shadows.shadowOf(app)
        permissions.grantPermissions(Manifest.permission.ACCESS_COARSE_LOCATION,Manifest.permission.POST_NOTIFICATIONS)
        SafetyStore(app).use { it.saveSettings(JSONObject().put("camera",false).put("uiVersion",2)) }
        val controller=Robolectric.buildService(MonitoringService::class.java).create()
        val service=controller.get()
        val locations=Shadows.shadowOf(service.getSystemService(LocationManager::class.java))
        val loop=Shadows.shadowOf(Looper.getMainLooper())
        val provider=LocationManager.GPS_PROVIDER
        locations.setProviderEnabled(provider,false)
        try {
            service.onStartCommand(Intent(app,MonitoringService::class.java),0,1)
            assertEquals("precise",JSONObject(service.snapshot()).getString("locationPhase"))
            permissions.grantPermissions(Manifest.permission.ACCESS_FINE_LOCATION)
            service.recoverLocation()
            assertEquals("disabled",JSONObject(service.snapshot()).getString("locationPhase"))
            locations.setProviderEnabled(provider,true)
            loop.idleFor(Duration.ofSeconds(6))
            locations.simulateLocation(Location(provider).apply {
                latitude=6.84
                longitude=80.00
                speed=10f
                accuracy=5f
                elapsedRealtimeNanos=SystemClock.elapsedRealtimeNanos()
            })
            loop.idle()
            val state=JSONObject(service.snapshot())
            assertEquals("ready",state.getString("locationPhase"))
            assertTrue(state.getBoolean("speedValid"))
        } finally { controller.destroy() }
    }
    @Test fun armedServiceSurvivesRepeatedChecksWithoutCameraView() {
        val app=RuntimeEnvironment.getApplication()
        Shadows.shadowOf(app).grantPermissions(
            Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION,
            Manifest.permission.POST_NOTIFICATIONS)
        SafetyStore(app).saveSettings(JSONObject().put("camera",false).put("language","en").put("uiVersion",2))
        val controller=Robolectric.buildService(MonitoringService::class.java).create()
        val service=controller.get()
        try {
            service.onStartCommand(Intent(app,MonitoringService::class.java),0,1)
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(12))
            val state=JSONObject(service.snapshot())
            assertTrue(state.getBoolean("running"))
            assertEquals("off",state.getString("cameraPhase"))
            assertFalse(SafetyStore(app).history().contains("NullPointerException"))
        } finally { controller.destroy() }
    }
    @Test fun faceClientCanBeCreatedAgainWithoutDoubleInitialization() {
        val app=RuntimeEnvironment.getApplication()
        FaceClients.create(app).close()
        FaceClients.create(app).close()
    }
    @Test fun missingCameraPermissionHasARecoverableState() {
        val app=RuntimeEnvironment.getApplication()
        val controller=Robolectric.buildService(MonitoringService::class.java).create()
        try {
            val service=controller.get()
            service.retryCamera()
            assertFalse(JSONObject(service.snapshot()).optBoolean("previewStreaming"))
            assertFalse(SafetyStore(app).history().contains("NullPointerException"))
        } finally { controller.destroy() }
    }
}
