package com.example.drivesense_app

import android.Manifest
import android.content.Context
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorManager
import android.location.Location
import android.location.LocationManager
import android.os.Looper
import android.os.SystemClock
import android.telecom.TelecomManager
import android.telephony.SmsManager
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements
import org.robolectric.annotation.LooperMode
import org.robolectric.shadows.ShadowSmsManager
import org.robolectric.shadows.ShadowTelecomManager
import java.time.Duration
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[35],application=DriveSenseApplication::class,shadows=[ReplaySmsManager::class])
@LooperMode(LooperMode.Mode.PAUSED)
class ReleaseReplayTest {
    private data class Profile(val name:String,val range:Float,val hz:Int,val gyro:Boolean)
    private val profiles=listOf(Profile("OnePlus 15R",16f,50,true),
        Profile("Galaxy A03s LTE",8f,25,false),Profile("Galaxy A06 LTE",16f,50,false))
    private val app get()=RuntimeEnvironment.getApplication()
    private val loop get()=Shadows.shadowOf(Looper.getMainLooper())
    private val contact="+94770000000"
    private val gravity=SensorManager.GRAVITY_EARTH

    @Test fun onePlus15R()=ordinaryReplay(profiles[0],101)
    @Test fun galaxyA03s()=ordinaryReplay(profiles[1],202)
    @Test fun galaxyA06()=ordinaryReplay(profiles[2],303)

    private fun withMonitor(vehicle:String, run:(MonitoringService)->Unit) {
        Shadows.shadowOf(app).grantPermissions(Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION,Manifest.permission.POST_NOTIFICATIONS,
            Manifest.permission.SEND_SMS,Manifest.permission.CALL_PHONE)
        SafetyStore(app).use { it.saveSettings(JSONObject().put("camera",false).put("vehicle",vehicle)
            .put("contact",contact).put("uiVersion",2)) }
        val controller=Robolectric.buildService(MonitoringService::class.java).create()
        val monitor=controller.get()
        val phone=Shadows.shadowOf(monitor.getSystemService(TelecomManager::class.java))
        phone.setCallPhonePermission(true)
        phone.setCallRequestMode(ShadowTelecomManager.CallRequestMode.MANUAL)
        try {
            monitor.onStartCommand(Intent(app,MonitoringService::class.java),0,1)
            loop.idle()
            assertTrue(monitor.ready())
            run(monitor)
        } finally {
            controller.destroy()
        }
    }

    private fun location(service:MonitoringService,speed:Float?,metres:Double,accuracyValue:Float=5f,
                         provider:String=LocationManager.GPS_PROVIDER) {
        service.onLocationChanged(Location(provider).apply {
            latitude=6.8447
            longitude=80.005+metres/110400.0
            accuracy=accuracyValue
            if(speed!=null) {
                this.speed=speed
                speedAccuracyMetersPerSecond=0.2f
            }
            elapsedRealtimeNanos=SystemClock.elapsedRealtimeNanos()
        })
    }

    @Test fun positionOnlyGpsRestartsAfterStartupGapAndAutomaticallyRecordsTrip() {
        withMonitor("motorcycle") { service ->
            location(service,null,0.0)
            loop.idleFor(Duration.ofSeconds(13))
            for(second in 0..32) {
                location(service,null,250.0+second*3.0)
                loop.idleFor(Duration.ofSeconds(1))
            }
            val beforeGap=JSONObject(service.snapshot())
            assertTrue(beforeGap.getBoolean("tripActive"))
            assertEquals("estimated",beforeGap.getString("speedSource"))
            assertTrue(beforeGap.getDouble("distance")>20)
            loop.idleFor(Duration.ofSeconds(13))
            assertFalse(JSONObject(service.snapshot()).getBoolean("speedValid"))
            for(second in 0..13) {
                location(service,null,600.0+second*3.0)
                loop.idleFor(Duration.ofSeconds(1))
            }
            val recovered=JSONObject(service.snapshot())
            assertTrue(recovered.getBoolean("speedValid"))
            val added=recovered.getDouble("distance")-beforeGap.getDouble("distance")
            assertTrue("distance after GPS recovery: $added",added in 10.0..50.0)
            service.toggleTrip()
            SafetyStore(app).use { store ->
                val trip=JSONObject(store.history()).getJSONArray("trips").getJSONObject(0)
                assertTrue(trip.getBoolean("complete"))
                assertTrue(store.route(trip.getLong("id")).length()>2)
            }
        }
    }

    @Test fun networkOnlyPositionsDoNotStartDriving() {
        withMonitor("motorcycle") { service ->
            for(second in 0..25) {
                location(service,10f,second*10.0,provider=LocationManager.NETWORK_PROVIDER)
                loop.idleFor(Duration.ofSeconds(1))
            }
            val state=JSONObject(service.snapshot())
            assertFalse(state.getBoolean("tripActive"))
            assertFalse(state.getBoolean("speedValid"))
        }
    }

    private fun ordinaryReplay(profile:Profile,seed:Int) {
        val started=System.nanoTime()
        var samples=0
        var fixes=0
        var travelled=0.0
        var alerts=0
        val random=Random(seed)
        withMonitor("motorcycle") { service ->
            service.toggleTrip()
            val start=SystemClock.elapsedRealtime()
            val range=gravity*profile.range
            for(second in 0 until 7200) {
                if(second==3600) {
                    service.toggleTrip()
                    SafetyStore(app).use { store -> store.saveSettings(store.settings().put("vehicle","three_wheeler")) }
                    service.refreshSettings()
                    service.toggleTrip()
                }
                val moving=second%90 !in 80..87
                val speed=if(moving) 9f+(second%90).coerceAtMost(55)*.055f else 0f
                if(second%600 !in 200..228) {
                    location(service,speed,travelled,if(second%211==0) 40f else 5f)
                    fixes++
                }
                travelled+=speed
                val base=SystemClock.elapsedRealtime()
                if(second>=3600) service.acceptEyeReading(base,
                    if(second%300 in 0..79) false else null)
                if(second%600==0) service.acceptPowerStatus(
                    90-second/120,if(second in 4800..5399) 47.0 else 32.0,second>=5400
                )
                for(i in 0 until profile.hz) {
                    val shock=i==4 && second%79==0
                    val x=when {
                        shock && second%2==0 -> 5f*gravity
                        shock -> range
                        else -> random.nextDouble(-0.35,0.35).toFloat()
                    }
                    if(profile.gyro && i%5==0) service.acceptSensor(Sensor.TYPE_GYROSCOPE,
                        floatArrayOf(if(shock) 3f else .04f,0f,0f),20f,base+i*1000L/profile.hz)
                    service.acceptSensor(Sensor.TYPE_ACCELEROMETER,floatArrayOf(x,0f,gravity),
                        range,base+i*1000L/profile.hz)
                    samples++
                }
                service.acceptAudioPeak(if(second%131==0) .63 else .12,second%131==0)
                loop.idleFor(Duration.ofSeconds(1))
                if(second%60==0) {
                    val state=JSONObject(service.snapshot())
                    assertTrue("monitor diagnostics: "+state.optString("issue"),
                        state.optString("issue")!="monitor")
                    if(state.optBoolean("emergencyActive")) alerts++
                    if(second in 4800..5399) assertEquals("hot",state.getString("cameraPhase"))
                    if(second>=5400) assertTrue(state.getBoolean("charging"))
                }
            }
            assertEquals(7200000L,SystemClock.elapsedRealtime()-start)
            service.toggleTrip()
        }
        assertEquals(7200*profile.hz,samples)
        assertEquals(6852,fixes)
        assertEquals(0,alerts)
        assertEquals(0,SmsOutbox.report(app).length())
        assertTrue(Shadows.shadowOf(app.getSystemService(TelecomManager::class.java)).allOutgoingCalls.isEmpty())
        SafetyStore(app).use { store ->
            val trips=JSONObject(store.history()).getJSONArray("trips")
            assertEquals(2,trips.length())
            for(i in 0 until trips.length()) {
                val trip=trips.getJSONObject(i)
                assertEquals(3600,trip.getInt("duration"))
                assertTrue(trip.getDouble("distance")>25000)
                assertTrue(trip.getDouble("gpsObservedSeconds") in 2500.0..3500.0)
                if(trip.getString("vehicle")=="motorcycle") assertEquals(0,trip.getInt("eyeObservedSeconds"))
                else assertTrue(trip.getInt("eyeObservedSeconds") in 800..1100)
                assertEquals(100,trip.getInt("score"))
            }
        }
        val seconds=(System.nanoTime()-started)/1e9
        assertTrue("Replay took ${seconds}s",seconds<=240)
        println("DRIVESENSE_REPLAY profile=${profile.name} seed=$seed virtualSeconds=7200 wallSeconds=$seconds motion=$samples fixes=$fixes falseDispatch=0")
    }

    @Test fun repeatedCorroboratedBrakingLowersSavedTripScore() =
        brakingReplay(setOf(35,65,95,125), true, 2)

    @Test fun oneCorroboratedBrakingEventKeepsFullScore() =
        brakingReplay(setOf(35), true, 0)

    @Test fun repeatedGpsDropsWithoutMotionKeepFullScore() =
        brakingReplay(setOf(35,65,95,125), false, 0)

    private fun brakingReplay(brakingAt:Set<Int>,motion:Boolean,expectedPatterns:Int) {
        withMonitor("motorcycle") { service ->
            service.toggleTrip()
            var speed=12f
            var distance=0.0
            for(second in 0 until 150) {
                val braking=second in brakingAt
                speed=if(braking) 7f else (speed+.5f).coerceAtMost(12f)
                val now=SystemClock.elapsedRealtime()
                service.acceptSensor(Sensor.TYPE_LINEAR_ACCELERATION,
                    floatArrayOf(if(braking && motion) -5f else 0f,0f,0f),16f*gravity,now)
                location(service,speed,distance)
                distance+=speed
                loop.idleFor(Duration.ofSeconds(1))
            }
            service.toggleTrip()
            SafetyStore(app).use { store ->
                val trip=JSONObject(store.history()).getJSONArray("trips").getJSONObject(0)
                assertEquals(store.tripEvents(trip.getLong("id")).toString(),expectedPatterns,trip.getInt("scoredEvents"))
                if(expectedPatterns>0) assertTrue(trip.getInt("score")<100)
                else assertEquals(100,trip.getInt("score"))
            }
        }
    }

    private fun emergencyCountdownCancellationAndOnlySavedRelativeGetThrough(vehicle:String) {
        withMonitor(vehicle) { service ->
            val sms=Shadows.shadowOf(service.getSystemService(SmsManager::class.java))
            val calls=Shadows.shadowOf(service.getSystemService(TelecomManager::class.java))
            repeat(10) {
                service.beginCountdown()
                loop.idleFor(Duration.ofSeconds(19L+it))
                service.cancelSOS()
                loop.idleFor(Duration.ofSeconds(35))
                assertNull(sms.lastSentMultipartTextMessageParams)
                assertTrue(calls.allOutgoingCalls.isEmpty())
            }
            service.beginCountdown()
            loop.idleFor(Duration.ofSeconds(29))
            assertNull(sms.lastSentMultipartTextMessageParams)
            loop.idleFor(Duration.ofSeconds(1))
            assertEquals(SmsOutbox.report(app).toString(),contact,
                sms.lastSentMultipartTextMessageParams?.destinationAddress)
            assertEquals(1,SmsOutbox.report(app).length())
            assertTrue(calls.allOutgoingCalls.isEmpty())
            loop.idleFor(Duration.ofSeconds(20))
            assertEquals(contact,calls.onlyOutgoingCall.address.schemeSpecificPart)
        }
    }

    @Test fun motorcycleEmergencyCountdown() =
        emergencyCountdownCancellationAndOnlySavedRelativeGetThrough("motorcycle")

    @Test fun threeWheelerEmergencyCountdown() =
        emergencyCountdownCancellationAndOnlySavedRelativeGetThrough("three_wheeler")

    @Test fun motorcycleCorroboratedSevereImpacts() =
        corroboratedHighRangeImpactsSubmitImmediatelyAcrossRepeatedScenarios("motorcycle")

    @Test fun threeWheelerCorroboratedSevereImpacts() =
        corroboratedHighRangeImpactsSubmitImmediatelyAcrossRepeatedScenarios("three_wheeler")

    private fun corroboratedHighRangeImpactsSubmitImmediatelyAcrossRepeatedScenarios(vehicle:String) {
        withMonitor(vehicle) { service ->
            val sms=Shadows.shadowOf(service.getSystemService(SmsManager::class.java))
            val range=gravity*16f
            var distance=0.0
            service.toggleTrip()
            repeat(10) { seed ->
                service.cancelSOS()
                sms.clearLastSentMultipartTextMessageParams()
                val speed=8f+seed*.19f
                repeat(5) {
                    location(service,speed,distance)
                    distance+=speed
                    val now=SystemClock.elapsedRealtime()
                    repeat(50) { sample ->
                        service.acceptSensor(Sensor.TYPE_ACCELEROMETER,floatArrayOf(0f,0f,gravity),
                            range,now+sample*20)
                    }
                    loop.idleFor(Duration.ofSeconds(1))
                }
                val now=SystemClock.elapsedRealtime()
                val step=16L+seed
                repeat(4) { sample ->
                    service.acceptSensor(Sensor.TYPE_ACCELEROMETER,floatArrayOf(range,0f,gravity),
                        range,now+sample*step)
                }
                service.acceptSensor(Sensor.TYPE_ACCELEROMETER,floatArrayOf(0f,gravity,0f),
                    range,now+4*step)
                location(service,0f,distance)
                service.acceptAudioPeak(.78,true)
                loop.idleFor(Duration.ofSeconds(1))
                assertEquals("incident seed $seed",contact,sms.lastSentMultipartTextMessageParams?.destinationAddress)
                assertEquals("call_pending",JSONObject(service.snapshot()).getString("emergencyPhase"))
                service.cancelSOS()
            }
            assertTrue(Shadows.shadowOf(service.getSystemService(TelecomManager::class.java)).allOutgoingCalls.isEmpty())
        }
    }
}

@Implements(SmsManager::class)
class ReplaySmsManager : ShadowSmsManager() {
    @Implementation
    fun divideMessage(text: String): ArrayList<String> = ArrayList(text.chunked(65))
}
