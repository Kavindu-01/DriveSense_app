package com.example.drivesense_app

import android.Manifest
import android.annotation.SuppressLint
import android.app.*
import android.content.*
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.hardware.*
import android.location.*
import android.media.*
import android.net.Uri
import android.os.*
import android.speech.tts.TextToSpeech
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleService
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.*
import com.google.mlkit.vision.face.FaceDetector
import com.google.mlkit.vision.pose.*
import com.google.mlkit.vision.pose.defaults.PoseDetectorOptions
import org.json.*
import java.util.Locale
import java.util.concurrent.Executors
import kotlin.math.*

class MonitoringService : LifecycleService(), SensorEventListener, LocationListener {
    companion object { var current:MonitoringService?=null; private set }
    private val handler=Handler(Looper.getMainLooper())
    private lateinit var store:SafetyStore
    private lateinit var sensors:SensorManager
    private lateinit var locations:LocationManager
    private val executor=Executors.newSingleThreadExecutor()
    private var wake:PowerManager.WakeLock?=null
    private var tts:TextToSpeech?=null
    private var speechReady=false
    private var tone:ToneGenerator?=null
    private var provider:ProcessCameraProvider?=null
    private var analysis:ImageAnalysis?=null
    @Volatile private var cameraGeneration=0
    private var cameraRotation=android.view.Surface.ROTATION_0
    private var previewUseCase:Preview?=null
    private var orientation:android.view.OrientationEventListener?=null
    private var previewView:androidx.camera.view.PreviewView?=null
    private var detector:FaceDetector?=null
    @Volatile private var alive=true
    private val faceWork=FaceWorkGate()
    private var reopenAfter=0L
    private var lastAnalysisAt=0L
    @Volatile private var analysisRetryAt=0L
    @Volatile private var lastFrame=0L
    private var recorder:AudioRecord?=null
    private var cameraStatus="Starting"
    private var cameraPhase="idle"
    private var isArmed=false
    private var cameraStarting=false
    private var cameraStartAt=0L
    @Volatile private var lastCameraFrame=0L
    private var lastFaceAt=0L
    private var issue=""
    private var issueAt=0L
    private var lastHeadJoltAt=0L
    private var coverageNotified=false
    private val problemTimes=mutableMapOf<String,Long>()
    private var audioStatus="Starting"
    private var gpsStatus="Waiting for GPS"
    private var locationPhase="waiting"
    private val locationProviders=mutableSetOf<String>()
    private var foregroundTypes=0
    private var sensorStatus="Starting"
    private var warning=""
    private var warningLocalized=false
    private var warnAt=0L
    private var lastCriticalWarning=0L
    private var audioPeak=0.0
    private var audioAt=0L
    private var gpsDropAt=0L
    private var peakG=0.0
    private var candidateAt=0L
    private var stillSince=0L
    private var linearG=0.0
    private var gyro=0.0
    private var hasLinear=false
    private var speed=0.0
    private var location:Location?=null
    private var lastFix=0L
    private var tripId=0L
    private var tripStart=0L
    private var tripDistance=0.0
    private var topSpeed=0.0
    private var tripEvents=0
    private var tripFatigue=0
    private var validEyeSeconds=0
    private var lastEyeAt=0L
    private var movingSince=0L
    private var stoppedSince=0L
    private var autoSuppressedUntil=0L
    private var countdownEnd=0L
    private var dispatchState="Not attempted"
    private var battery=100
    private var temperature=0.0
    private var charging=false
    private var thermal=0
    private var thermalListener:PowerManager.OnThermalStatusChangedListener?=null
    private var burstUntil=0L
    private var nextBurst=0L
    private var faceCount=0
    private var eyeLeft:Float?=null
    private var eyeRight:Float?=null
    private var pitch=0.0
    private var faceId:Int?=null
    private var lastNod=0L
    private var mouthCounted=false
    private var mouthSince=0L
    private var yawnCount=0
    private var lastYawn=0L
    private var lastFatigue=0L
    private var lastDistraction=0L
    private var processedFrames=0
    private var fps=0
    private val motionFilter=MotionFilter()
    private val speedFilter=SpeedFilter()
    private val tripSpeeds=TripSpeeds()
    private val patterns=DrivingPatternRule()
    private val headRule=HeadMovementRule()
    private var poseDetector:PoseDetector?=null
    private val poseBusy=java.util.concurrent.atomic.AtomicBoolean(false)
    private var poseAttemptAt=0L
    private var poseTaskAt=0L
    private var headAt=0L
    private var headSource="none"
    private var headSignals=0
    private var eyeSignals=0
    private var imageLuma=0.0
    private var imageContrast=0.0
    private var gpsObservedSeconds=0.0
    private var saturatedAt=0L
    private var sensorRangeG=0.0
    private var highForceMs=0L
    private var forceSampleAt=0L
    private var orientationImpactAt=0L
    private var lastDrivingAt=0L
    private var lastBumpAt=0L
    private var emergencyIncident=""
    private var callAt=0L
    private var incidentContact=""
    private var emergencyPhase="idle"
    private lateinit var criticalAlarm:CriticalAlarm
    private var scoreCache=JSONObject()
    private var poseEpoch=0

    private val coverRule=CoverRule()
    private val sensorAvailable=mutableMapOf<Int,Boolean>()
    private val sensorSeen=mutableMapOf<Int,Long>()
    private var externalGravity:DoubleArray?=null
    private var gravitySeen=0L
    private var rotationSeen=0L
    private var previousRotation:DoubleArray?=null
    private var magnetic:FloatArray?=null
    private var acceleration:FloatArray?=null
    private var proximityNear=false
    private var lightLux:Double?=null
    private var handledUntil=0L
    private var motionReady=false
    private var lastMotionAt=0L
    private var recentMotionPeak=0.0
    private var recentMotionPeakAt=0L
    private var totalG=0.0
    private var displayG=0.0
    private var rawSpeedMps=0.0
    private var speedValid=false
    private var speedTrackable=false
    private var speedReported=false
    private var speedTrusted=false
    private var speedSource="unavailable"
    private var speedLocation:Location?=null
    private var lastGpsAt=0L
    private var lastTimedBreak=0L
    private var faceUnavailableSince=0L
    private var cameraDeferredUntil=0L
    private var cameraDeferralReason="face_unavailable"
    private var cameraFailures=0
    private var detectorTaskStarted=0L
    @Volatile private var detectorGeneration=0
    private var lastCameraRotation=0
    private val closure=ClosureRule()
    private val hotspotPolicy=HotspotPolicy()
    private var hotspotNotice=""
    private var hotspotNoticeAt=0L
    private var hotDistance:Double?=null
    private var hotName=""
    private var cachedRoute=JSONArray()
    private var routeReadAt=0L
    private var tickCount=0
    private var settings=JSONObject()
    private var hotspots=JSONArray()
    private val batteryReceiver=object:BroadcastReceiver() {
        override fun onReceive(context:Context,intent:Intent) {
            acceptPowerStatus(
                intent.getIntExtra(BatteryManager.EXTRA_LEVEL,100)*100/max(1,intent.getIntExtra(BatteryManager.EXTRA_SCALE,100)),
                intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE,0)/10.0,
                intent.getIntExtra(BatteryManager.EXTRA_PLUGGED,0)!=0
            )
        }
    }
    internal fun acceptPowerStatus(percent:Int,celsius:Double,isCharging:Boolean) {
        battery=percent.coerceIn(0,100)
        temperature=celsius
        charging=isCharging
    }
    override fun onCreate() {
        super.onCreate(); current=this; store=SafetyStore(this); settings=store.settings(); hotspots=store.hotspots()
        createChannels()
        criticalAlarm=CriticalAlarm(this)
        orientation=object:android.view.OrientationEventListener(this) {
            override fun onOrientationChanged(degrees:Int) {
                if(degrees==ORIENTATION_UNKNOWN) return
                cameraRotation=when(degrees) { in 45..134->android.view.Surface.ROTATION_270; in 135..224->android.view.Surface.ROTATION_180; in 225..314->android.view.Surface.ROTATION_90; else->android.view.Surface.ROTATION_0 }
                analysis?.targetRotation=cameraRotation
                previewUseCase?.targetRotation=cameraRotation
            }
        }.also { if(it.canDetectOrientation()) it.enable() }
        sensors=getSystemService(SENSOR_SERVICE) as SensorManager
        locations=getSystemService(LOCATION_SERVICE) as LocationManager
        tts=TextToSpeech(this) { status -> speechReady=status==TextToSpeech.SUCCESS; if(speechReady) {
            tts?.language=Locale.UK
            tts?.setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
        } }
        try { tone=ToneGenerator(AudioManager.STREAM_ALARM,80) } catch(_:Exception) {}
        registerReceiver(batteryReceiver,IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        if(Build.VERSION.SDK_INT>=29) {
            thermalListener=PowerManager.OnThermalStatusChangedListener { thermal=it }
            (getSystemService(POWER_SERVICE) as PowerManager).addThermalStatusListener(thermalListener!!)
        }
    }
    override fun onStartCommand(intent:Intent?,flags:Int,id:Int):Int {
        super.onStartCommand(intent,flags,id)
        if(intent?.action=="cancel") { cancelSOS(); return START_NOT_STICKY }
        if(intent?.action=="stop") { cancelSOS(); stopSelf(); return START_NOT_STICKY }
        if(wake!=null) return START_NOT_STICKY
        try {
            var types=0
            if(granted(Manifest.permission.ACCESS_FINE_LOCATION)||granted(Manifest.permission.ACCESS_COARSE_LOCATION)) types=types or ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
            if(granted(Manifest.permission.CAMERA)) types=types or ServiceInfo.FOREGROUND_SERVICE_TYPE_CAMERA
            if(granted(Manifest.permission.RECORD_AUDIO)) types=types or ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
            require(types!=0) { "Grant at least location, camera, or microphone permission" }
            if(Build.VERSION.SDK_INT>=29) startForeground(11,notification(words("Ready for your next trip","ඊළඟ ගමන සඳහා සූදානම්")),types) else startForeground(11,notification(words("Ready for your next trip","ඊළඟ ගමන සඳහා සූදානම්")))
            foregroundTypes=types
            wake=(getSystemService(POWER_SERVICE) as PowerManager).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK,"DriveSense:monitor").apply { acquire(4*60*60*1000L) }
            isArmed=true
            startSensors(); startLocation(); startAudio(); nextBurst=now()
            store.event("monitoring","Real device monitoring started",null,null)
            handler.post(ticker)
        } catch(e:Exception) { isArmed=false; reportProblem("start",e); stopSelf() }
        return START_NOT_STICKY
    }
    private fun emergencyBusy()=countdownEnd!=0L || callAt!=0L ||
        emergencyPhase in listOf("contact_missing","disabled","call_attempted","call_blocked")
    private fun now()=SystemClock.elapsedRealtime()
    private fun granted(p:String)=checkSelfPermission(p)==PackageManager.PERMISSION_GRANTED
    private fun createChannels() {
        if(Build.VERSION.SDK_INT>=26) {
            val nm=getSystemService(NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(NotificationChannel("monitor",words("DriveSense checks","DriveSense පරීක්ෂා"),NotificationManager.IMPORTANCE_LOW))
            nm.createNotificationChannel(NotificationChannel("alerts",words("Safety alerts","ආරක්ෂක දැනුම්දීම්"),NotificationManager.IMPORTANCE_HIGH))
        }
    }
    private fun openIntent():PendingIntent=PendingIntent.getActivity(this,0,Intent(this,MainActivity::class.java),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    private fun notification(text:String):Notification {
        val b=if(Build.VERSION.SDK_INT>=26) Notification.Builder(this,"monitor") else Notification.Builder(this)
        return b.setContentTitle("DriveSense").setContentText(text).setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .setContentIntent(openIntent()).setOngoing(true).setOnlyAlertOnce(true)
            .setSubText(if(analysis!=null && lastEyeAt!=0L && now()-lastEyeAt<1500) words("Eye and driving checks","ඇස් හා ගමන් පරීක්ෂා")
                else if(speedValid) words("Eye checks unavailable · driving patterns on","ඇස් පරීක්ෂා නැහැ · ගමන් රටාව බලනවා")
                else words("Some checks unavailable · open DriveSense","සමහර පරීක්ෂා සීමිතයි · DriveSense බලන්න")).setStyle(Notification.BigTextStyle().bigText(text))
            .addAction(Notification.Action.Builder(android.R.drawable.ic_media_pause,words("Stop","නවත්වන්න"),PendingIntent.getService(this,3,Intent(this,MonitoringService::class.java).setAction("stop"),PendingIntent.FLAG_IMMUTABLE)).build()).build()
    }
    private fun startSensors() {
        val types=listOf(Sensor.TYPE_ACCELEROMETER,Sensor.TYPE_LINEAR_ACCELERATION,Sensor.TYPE_GRAVITY,
            Sensor.TYPE_GYROSCOPE,Sensor.TYPE_ROTATION_VECTOR,Sensor.TYPE_MAGNETIC_FIELD,Sensor.TYPE_PROXIMITY,Sensor.TYPE_LIGHT)
        for(type in types) {
            val sensor=sensors.getDefaultSensor(type)
            val delay=if(type in listOf(Sensor.TYPE_ACCELEROMETER,Sensor.TYPE_LINEAR_ACCELERATION,Sensor.TYPE_GRAVITY)) SensorManager.SENSOR_DELAY_GAME else SensorManager.SENSOR_DELAY_UI
            sensorAvailable[type]=sensor!=null && sensors.registerListener(this,sensor,delay)
            if(type==Sensor.TYPE_ACCELEROMETER && sensor!=null) sensorRangeG=sensor.maximumRange/9.80665
        }
        hasLinear=sensorAvailable[Sensor.TYPE_LINEAR_ACCELERATION]==true
        sensorStatus=if(sensorAvailable[Sensor.TYPE_ACCELEROMETER]!=true && !hasLinear) "Accelerometer unavailable"
            else if(sensorAvailable[Sensor.TYPE_GYROSCOPE]!=true) "Accelerometer active • GPS turning fallback"
            else "Accelerometer + gyroscope active"
    }
    override fun onAccuracyChanged(sensor:Sensor?,accuracy:Int) {}
    private fun detectRotation(t:Long,up:DoubleArray) {
        val old=previousRotation
        if(old!=null && rotationSeen!=0L) {
            val dt=(t-rotationSeen)/1000.0
            if(dt in .005..1.0) {
                val dot=old.indices.sumOf { old[it]*up[it] }.coerceIn(-1.0,1.0)
                if(acos(dot)>.45) orientationImpactAt=t
                if(acos(dot)/dt>2.5) handledUntil=t+700
            }
        }
        previousRotation=up; rotationSeen=t
    }
    override fun onSensorChanged(e:SensorEvent) {
        acceptSensor(e.sensor.type, e.values, e.sensor.maximumRange)
    }
    internal fun acceptSensor(type:Int, values:FloatArray, maximumRange:Float, t:Long=now()) {
        if(!alive) return
        if(values.isEmpty() || values.any { !it.isFinite() }) return
        sensorSeen[type]=t
        when(type) {
            Sensor.TYPE_PROXIMITY -> {
                val wasNear=proximityNear
                proximityNear=values[0]<min(5f,maximumRange)
                if(wasNear && !proximityNear) { cameraDeferredUntil=0; nextBurst=t }
                return
            }
            Sensor.TYPE_LIGHT -> {
                val old=lightLux; lightLux=values[0].toDouble()
                if(old!=null && old<3 && lightLux!!>15) { cameraDeferredUntil=0; nextBurst=t }
                return
            }
            Sensor.TYPE_GRAVITY -> { externalGravity=DoubleArray(3) { values[it].toDouble() }; gravitySeen=t; return }
            Sensor.TYPE_GYROSCOPE -> {
                gyro=sqrt(values.take(3).sumOf { it.toDouble()*it })
                if(gyro>2.5) handledUntil=t+700
                return
            }
            Sensor.TYPE_ROTATION_VECTOR -> {
                val matrix=FloatArray(9); SensorManager.getRotationMatrixFromVector(matrix,values)
                // The device's up vector changes with handling; yaw from road turns does not change it.
                detectRotation(t,doubleArrayOf(matrix[6].toDouble(),matrix[7].toDouble(),matrix[8].toDouble()))
                return
            }
            Sensor.TYPE_MAGNETIC_FIELD -> { magnetic=values.copyOf(); return }
            Sensor.TYPE_ACCELEROMETER -> {
                if(values.size<3) return
                sensorRangeG=if(maximumRange.isFinite() && maximumRange>0) maximumRange.toDouble()/SensorManager.GRAVITY_EARTH else 0.0
                acceleration=values.copyOf()
                totalG=sqrt(values.take(3).sumOf { it.toDouble()*it })/SensorManager.GRAVITY_EARTH
                if(maximumRange>0 && values.take(3).any { abs(it)>=maximumRange*.95 }) saturatedAt=t
                if(sensorAvailable[Sensor.TYPE_ROTATION_VECTOR]!=true) {
                    val matrix=FloatArray(9)
                    if(magnetic!=null && SensorManager.getRotationMatrix(matrix,null,acceleration,magnetic))
                        detectRotation(t,doubleArrayOf(matrix[6].toDouble(),matrix[7].toDouble(),matrix[8].toDouble()))
                    else if(totalG in .8..1.2) detectRotation(t,DoubleArray(3) { values[it]/(totalG*SensorManager.GRAVITY_EARTH) })
                }
                if(hasLinear && t-(sensorSeen[Sensor.TYPE_LINEAR_ACCELERATION] ?: 0)<2000) return
            }
            Sensor.TYPE_LINEAR_ACCELERATION -> {}
            else -> return
        }
        if(values.size<3) return
        val reading=motionFilter.observe(t,DoubleArray(3) { values[it].toDouble() },
            type==Sensor.TYPE_LINEAR_ACCELERATION,externalGravity?.takeIf { t-gravitySeen<1500 })
        linearG=reading.peakG; displayG=reading.displayG; motionReady=reading.ready; lastMotionAt=t
        if(linearG>=1.25) lastHeadJoltAt=t
        if(linearG>.18) { recentMotionPeak=max(recentMotionPeak.takeIf { t-recentMotionPeakAt<2000 } ?: 0.0,linearG); recentMotionPeakAt=t }
        if(motionReady && linearG<.12 && (!speedValid || rawSpeedMps<.83)) { if(stillSince==0L) stillSince=t } else stillSince=0
        if(linearG>=8 && forceSampleAt!=0L && t-forceSampleAt<150) highForceMs+=(t-forceSampleAt)
        forceSampleAt=if(linearG>=8) t else 0
        if(tripId!=0L && motionReady && linearG>2 && t-lastBumpAt>10000 && (!speedTrusted || now()-gpsDropAt>3000)) {
            lastBumpAt=t
            if(t<=handledUntil) event("phone_movement","Phone movement and impact")
            else event("bump","Road jolt candidate")
        }
        if(tripId!=0L && !emergencyBusy() && motionReady && (linearG>4.0 || t-saturatedAt<200)) {
            peakG=max(peakG,linearG)
            if(candidateAt==0L) { candidateAt=t; highForceMs=0; event("candidate","Impact candidate; checking independent signals and 30 s stillness") }
        }
    }
    @SuppressLint("MissingPermission")
    private fun startLocation() {
        val fine=granted(Manifest.permission.ACCESS_FINE_LOCATION)
        val coarse=granted(Manifest.permission.ACCESS_COARSE_LOCATION)
        val gpsEnabled=locations.isProviderEnabled(LocationManager.GPS_PROVIDER)
        for(provider in listOf(LocationManager.GPS_PROVIDER,LocationManager.NETWORK_PROVIDER)) {
            if(provider in locationProviders || !locations.isProviderEnabled(provider)) continue
            if(!fine && (provider==LocationManager.GPS_PROVIDER || !coarse)) continue
            if(Build.VERSION.SDK_INT>=29 && foregroundTypes and ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION==0) continue
            try {
                locations.requestLocationUpdates(provider,1000L,0f,this,Looper.getMainLooper())
                locationProviders.add(provider)
            } catch(e:Exception) { reportProblem("location",e) }
        }
        if(!fine || !gpsEnabled || !speedValid) {
            locationPhase=when {
                !fine -> if(coarse) "precise" else "permission"
                !gpsEnabled -> "disabled"
                locationPhase=="weak" -> "weak"
                else -> "waiting"
            }
            gpsStatus=when(locationPhase) {
                "precise" -> "Precise location needed"
                "permission" -> "Location permission denied"
                "disabled" -> "Phone location is off"
                "weak" -> "Waiting for a stronger GPS fix"
                else -> "Waiting for accurate position"
            }
        }
    }
    fun recoverLocation() {
        if(!isArmed) return
        val locationType=ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
        if(Build.VERSION.SDK_INT>=29 && foregroundTypes and locationType==0 &&
            (granted(Manifest.permission.ACCESS_COARSE_LOCATION) || granted(Manifest.permission.ACCESS_FINE_LOCATION))) {
            try {
                val types=foregroundTypes or locationType
                startForeground(11,notification(words("Ready for your next trip","ඊළඟ ගමන සඳහා සූදානම්")),types)
                foregroundTypes=types
            } catch(e:Exception) { reportProblem("location",e) }
        }
        startLocation()
    }
    override fun onProviderEnabled(provider:String) { if(isArmed) startLocation() }
    override fun onProviderDisabled(provider:String) {
        if(provider==LocationManager.GPS_PROVIDER) {
            clearSpeed()
            locationPhase="disabled"
            gpsStatus="Phone location is off"
        }
    }
    private fun clearSpeed() {
        speedFilter.reset(); speedLocation=null
        lastFix=0; speed=0.0; rawSpeedMps=0.0
        speedValid=false; speedTrusted=false; speedTrackable=false; speedReported=false
        speedSource="unavailable"; movingSince=0; stoppedSince=0
    }
    override fun onLocationChanged(fix:Location) {
        val t=now(); val measuredAt=fix.elapsedRealtimeNanos/1_000_000
        if(!alive || !fix.hasAccuracy() || !fix.accuracy.isFinite() || fix.accuracy<=0 || t-measuredAt !in 0..10000) return
        val gps=fix.provider==LocationManager.GPS_PROVIDER
        if(!gps) {
            // Network locations can update the map without becoming driving evidence or a GPS anchor.
            if(fix.accuracy<=50 && (lastGpsAt==0L || t-lastGpsAt>=10000) &&
                fix.elapsedRealtimeNanos>(location?.elapsedRealtimeNanos ?: 0L)) location=fix
            return
        }
        if(fix.accuracy>35) {
            if(!speedValid) { locationPhase="weak"; gpsStatus="Waiting for a stronger GPS fix" }
            return
        }
        if(gps) lastGpsAt=t
        val priorAnchor=speedLocation
        if(priorAnchor!=null && fix.elapsedRealtimeNanos<=priorAnchor.elapsedRealtimeNanos) return
        if(priorAnchor!=null && measuredAt-priorAnchor.elapsedRealtimeNanos/1_000_000>8000) clearSpeed()
        location=fix
        val oldFix=speedLocation
        val previouslyTrusted=speedTrusted
        val previouslyTrackable=speedTrackable
        val previouslyReported=speedReported
        val oldMps=rawSpeedMps
        val reading=speedFilter.observe(SpeedFix(measuredAt,fix.accuracy.toDouble(),
            if(fix.hasSpeed()) fix.speed.toDouble() else null,
            if(Build.VERSION.SDK_INT>=26 && fix.hasSpeedAccuracy()) fix.speedAccuracyMetersPerSecond.toDouble() else null,
            oldFix?.distanceTo(fix)?.toDouble(),oldFix?.accuracy?.toDouble(),gps))
        if(reading==null) {
            if(oldFix==null && fix.accuracy<=35) speedLocation=fix
            checkHotspots(fix,false); return
        }
        speedLocation=fix; lastFix=measuredAt; speedValid=true; speedTrusted=reading.trusted
        speedTrackable=reading.trackable; speedReported=reading.reported
        rawSpeedMps=reading.mps; speed=reading.displayKmh
        if(reading.trusted && reading.mps>2.22) lastDrivingAt=t
        speedSource=if(reading.reported) "satellite" else "estimated"
        locationPhase="ready"
        gpsStatus="GPS ±"+fix.accuracy.toInt()+" m"
        if(reading.dt in 0.5..3.0 && reading.trusted && previouslyTrusted && reading.reported && previouslyReported) {
            val decel=(oldMps-reading.mps)/reading.dt
            val motionCorroborated=motionReady && recentMotionPeakAt!=0L && t-recentMotionPeakAt<3000 && recentMotionPeak>.18
            val scoreEvidence=previouslyTrusted && reading.dt in 0.5..2.5 && motionCorroborated &&
                abs(measuredAt-recentMotionPeakAt)<2000 && recentMotionPeak<1.25 && t>handledUntil
            if(oldMps>5.5 && decel>4 && reading.dt<=3.0) gpsDropAt=t
            if(tripId!=0L && motionCorroborated && oldMps>5.5 && decel>(if(settings.optString("vehicle")=="motorcycle") 4.0 else 3.5)) {
                drivingChange(ScoredManeuver.BRAKING,"Quality-checked speed drop with motion corroboration where available",true,scoreEvidence)
            } else if(tripId!=0L && reading.mps>5.5 && decel< -(if(settings.optString("vehicle")=="motorcycle") 4.0 else 3.5) && motionCorroborated) {
                drivingChange(ScoredManeuver.ACCELERATION,"Repeated rapid speed-increase candidate",true,scoreEvidence)
            }
            if(tripId!=0L && oldFix!=null && reading.mps>5 && oldFix.hasBearing() && fix.hasBearing()
                && t>handledUntil && fix.accuracy<=20) {
                val bearingGood=Build.VERSION.SDK_INT<26 || !fix.hasBearingAccuracy() || fix.bearingAccuracyDegrees<=20
                val angle=abs((fix.bearing-oldFix.bearing+540)%360-180)
                if(bearingGood && angle/reading.dt>(if(settings.optString("vehicle")=="motorcycle") 28 else 22))
                    drivingChange(ScoredManeuver.TURNING,"Rapid GPS heading change",motionCorroborated,scoreEvidence)
            }
        }
        if(reading.mps>2.22 && reading.trackable) {
            stoppedSince=0; if(movingSince==0L) movingSince=measuredAt
            if(tripId==0L && measuredAt-movingSince>=15000 && t>autoSuppressedUntil) startTrip()
        } else {
            movingSince=0
            if(reading.trackable && reading.mps<.83) { if(stoppedSince==0L) stoppedSince=t }
            else stoppedSince=0
        }
        if(tripId!=0L) {
            if(oldFix!=null && oldFix.elapsedRealtimeNanos/1_000_000>=tripStart) {
                if(reading.trackable && previouslyTrackable && reading.dt in 0.5..8.0) {
                    tripSpeeds.observe(reading.mps*3.6,reading.dt,reading.distance)
                }
                if(reading.trusted && previouslyTrusted && reading.dt in 0.5..2.5) {
                    gpsObservedSeconds+=reading.dt
                }
                tripDistance=tripSpeeds.distance; topSpeed=tripSpeeds.top
            }
            store.point(tripId,fix.latitude,fix.longitude)
        }
        checkHotspots(fix,reading.trusted)
    }
    private val lastDrivingEvent=mutableMapOf<ScoredManeuver,Long>()
    private fun drivingChange(maneuver:ScoredManeuver,detail:String,corroborated:Boolean,scoreEvidence:Boolean) {
        val t=now()
        if(t-(lastDrivingEvent[maneuver] ?: -10000)<7000) return
        lastDrivingEvent[maneuver]=t
        event(if(maneuver==ScoredManeuver.BRAKING) "braking" else "motion",detail,
            if(scoreEvidence) maneuver.name else "")
        if(corroborated && patterns.observe(t,maneuver.name)) {
            event("break_reminder","Repeated driving changes; fatigue not confirmed")
            warn("Repeated driving changes. Stop safely for a break",false,true)
        }
    }
    private fun averageSpeed():Double? = if(tripId!=0L && tripSpeeds.observedSeconds>0 && now()>tripStart) tripDistance/(now()-tripStart)*3600 else null
    private fun startTrip() {
        if(tripId!=0L) return
        tripId=System.currentTimeMillis(); tripStart=now(); tripDistance=0.0; topSpeed=0.0; tripEvents=0; tripFatigue=0; validEyeSeconds=0
        tripSpeeds.reset(); patterns.reset(); lastDrivingEvent.clear(); gpsObservedSeconds=0.0; scoreCache=JSONObject(); highForceMs=0; cachedRoute=JSONArray(); routeReadAt=0; lastTimedBreak=now(); coverageNotified=false; faceUnavailableSince=0; cameraDeferredUntil=0
        location?.let { store.point(tripId,it.latitude,it.longitude) }; event("trip","Trip started"); checkpoint(false)
    }
    fun toggleTrip() { if(tripId==0L) startTrip() else { finishTrip(); autoSuppressedUntil=now()+60000 } }
    private fun finishTrip() { if(tripId==0L) return; checkpoint(true); event("trip","Trip completed"); tripId=0L; candidateAt=0; peakG=0.0; tripSpeeds.reset(); tripDistance=0.0; topSpeed=0.0 }
    private fun checkpoint(complete:Boolean) {
        if(tripId==0L) return
        val record=JSONObject().put("id",tripId).put("duration",(now()-tripStart)/1000).put("distance",tripDistance).put("topSpeed",topSpeed).put("averageSpeed",averageSpeed() ?: JSONObject.NULL).put("minimumSpeed",tripSpeeds.minimum ?: JSONObject.NULL).put("speedObservedSeconds",tripSpeeds.observedSeconds).put("events",tripEvents).put("fatigue",tripFatigue).put("scoreVersion",ScorePolicy.VERSION).put("gpsObservedSeconds",gpsObservedSeconds).put("eyeObservedSeconds",validEyeSeconds).put("complete",complete).put("vehicle",settings.optString("vehicle"))
        scoreCache=store.saveTrip(record)
    }
    @SuppressLint("MissingPermission")
    private fun startAudio() {
        if(!granted(Manifest.permission.RECORD_AUDIO)) { audioStatus="Microphone permission denied • reduced coverage"; return }
        try {
            val size=max(4096,AudioRecord.getMinBufferSize(16000,AudioFormat.CHANNEL_IN_MONO,AudioFormat.ENCODING_PCM_16BIT))
            val r=AudioRecord(MediaRecorder.AudioSource.MIC,16000,AudioFormat.CHANNEL_IN_MONO,AudioFormat.ENCODING_PCM_16BIT,size)
            require(r.state==AudioRecord.STATE_INITIALIZED) { "Microphone unavailable" }; recorder=r; r.startRecording(); audioStatus="Microphone active • no recordings"
            Thread({
                val b=ShortArray(2048); var baseline=0.02
                while(alive && recorder===r) {
                    val n=try { r.read(b,0,b.size) } catch(_:Exception) { -1 }
                    if(n<=0) { handler.post { audioStatus="Microphone interrupted • reduced coverage" }; break }
                    val rms=sqrt((0 until n).sumOf { b[it].toDouble()*b[it] }/n)/32768.0
                    val transient=rms>max(0.35,baseline*5); baseline=baseline*0.97+rms*0.03
                    handler.post { acceptAudioPeak(rms,transient) }
                }
            },"DriveSense-audio").start()
        } catch(e:Exception) { audioStatus="Microphone unavailable • reduced coverage"; event("coverage",e.message ?: audioStatus) }
    }
    internal fun acceptAudioPeak(rms:Double, transient:Boolean) {
        if(!alive) return
        audioPeak=rms
        if(transient) audioAt=now()
    }
    fun attachPreview(view:androidx.camera.view.PreviewView) {
        if(previewView===view) return
        previewView=view
        if(analysis!=null) connectPreview()
        else if(!cameraStarting) nextBurst=max(now(),reopenAfter)
    }
    private fun connectPreview() {
        val view=previewView ?: return
        val a=analysis ?: return
        val cameraProvider=provider ?: return
        try {
            val existing=previewUseCase
            if(existing!=null) {
                existing.setSurfaceProvider(view.surfaceProvider)
                return
            }
            @Suppress("DEPRECATION")
            val preview=Preview.Builder().setTargetResolution(android.util.Size(640,480))
                .setTargetRotation(view.display?.rotation ?: cameraRotation).build()
            preview.setSurfaceProvider(view.surfaceProvider)
            cameraProvider.bindToLifecycle(this,CameraSelector.DEFAULT_FRONT_CAMERA,a,preview)
            previewUseCase=preview
        } catch(e:Exception) { reportProblem("preview",e) }
    }
    fun detachPreview(view:androidx.camera.view.PreviewView) {
        if(previewView!==view) return
        previewView=null
        previewUseCase?.let { preview ->
            preview.setSurfaceProvider(null)
            try { provider?.unbind(preview) } catch(e:Exception) { reportProblem("preview",e) }
        }
        previewUseCase=null
        // Keep analysis alive. The normal periodic-check policy will let it rest.
        burstUntil=now()+8000
    }
    fun ready()=isArmed
    fun refreshSettings() { val oldLanguage=settings.optString("language"); settings=store.settings(); if(oldLanguage!=settings.optString("language")) createChannels() }
    fun retryCamera(force:Boolean=false) {
        if(force) { coverageNotified=false; cameraDeferredUntil=0; faceUnavailableSince=0; cameraFailures=0; nextBurst=now() }
        if(cameraStarting) return
        if(!force && analysis!=null) { connectPreview(); return }
        if(analysis!=null) stopCamera("Trying camera again")
        issue=""
        nextBurst=max(now(),reopenAfter)
    }
    private fun reportProblem(stage:String,e:Exception) {
        issue=stage; issueAt=now()
        android.util.Log.e("DriveSense",stage,e)
        if(now()-(problemTimes[stage] ?: -60000)>30000) {
            problemTimes[stage]=now()
            store.event("diagnostic",stage+"\n"+android.util.Log.getStackTraceString(e),null,null)
        }
    }
    private fun runCheck(stage:String,block:()->Unit) {
        try { block() } catch(e:Exception) { reportProblem(stage,e) }
    }
    private fun startCamera() {
        if(cameraStarting || analysis!=null || now()<reopenAfter) return
        if(!granted(Manifest.permission.CAMERA)) { cameraPhase="permission"; cameraStatus="Camera permission needed"; return }
        cameraGeneration++
        val generation=cameraGeneration
        cameraStarting=true; cameraStartAt=now(); lastCameraFrame=0L; lastAnalysisAt=0L
        cameraPhase="starting"; cameraStatus="Opening camera"
        faceId=null; lastFrame=0
        closure.reset(); faceId=null; eyeLeft=null; eyeRight=null
        try {
            if(detector==null) detector=FaceClients.create(applicationContext)
            val future=ProcessCameraProvider.getInstance(applicationContext)
            future.addListener({
                if(!alive || generation!=cameraGeneration) return@addListener
                try {
                    val cameraProvider=future.get()
                    provider=cameraProvider
                    check(cameraProvider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA)) { "No front camera available" }
                    val rotation=previewView?.display?.rotation ?: cameraRotation
                    @Suppress("DEPRECATION")
                    val a=ImageAnalysis.Builder().setTargetResolution(android.util.Size(640,480))
                        .setTargetRotation(rotation).setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST).build()
                    a.setAnalyzer(executor) { image ->
                        if(!alive || generation!=cameraGeneration) { image.close(); return@setAnalyzer }
                        val t=now()
                        lastCameraFrame=t
                        handler.post {
                            if(alive && generation==cameraGeneration && cameraStarting) {
                                cameraStarting=false
                                burstUntil=now()+8000
                                cameraStatus="Checking your face"; cameraPhase="analysis_wait"
                                if(issue=="camera") issue=""
                            }
                        }
                        if(t-lastFrame<150 || t<analysisRetryAt || !faceWork.acquire()) { image.close(); return@setAnalyzer }
                        lastFrame=t
                        val modelGeneration=detectorGeneration
                        handler.post { if(generation==cameraGeneration && modelGeneration==detectorGeneration) detectorTaskStarted=t }
                        val input:InputImage
                        val faceWidth:Int
                        val imageBrightness:Double
                        val contrast:Double
                        val boosted:Boolean
                        try {
                            val degrees=image.imageInfo.rotationDegrees
                            val bytes=CameraFrames.nv21(image.width,image.height,image.planes.map {
                                CameraFrames.Plane(it.buffer,it.rowStride,it.pixelStride)
                            })
                            faceWidth=if(degrees%180==0) image.width else image.height
                            imageBrightness=LowLight.mean(bytes,image.width*image.height); imageLuma=imageBrightness
                            contrast=LowLight.contrast(bytes,image.width*image.height); imageContrast=contrast
                            boosted=settings.optBoolean("lowLight",true) && LowLight.needsBoost(bytes,image.width*image.height)
                            val source=if(boosted) LowLight.enhance(bytes,image.width*image.height) else bytes
                            input=InputImage.fromByteArray(source,image.width,image.height,degrees,android.graphics.ImageFormat.NV21)
                        } catch(e:Exception) {
                            faceWork.release()
                            handler.post { if(alive && generation==cameraGeneration) reportProblem("vision",e) }
                            return@setAnalyzer
                        } finally {
                            // Never hold a CameraX image while ML Kit loads or processes a frame.
                            image.close()
                        }
                        try {
                            detector!!.process(input).addOnSuccessListener { faces ->
                                if(alive && generation==cameraGeneration && modelGeneration==detectorGeneration && now()-t<2000) {
                                    lastAnalysisAt=now(); processedFrames++; cameraFailures=0
                                    if(issue=="vision") issue=""
                                    val usableImage=imageBrightness>=5 && contrast>=3
                                    onFaces(if(usableImage) faces else emptyList(),faceWidth,t)
                                    if(usableImage && faces.isEmpty() && settings.optBoolean("headFallback",true)) {
                                        processPose(input,t,generation,imageBrightness)
                                    }
                                }
                            }.addOnFailureListener { e ->
                                if(alive && generation==cameraGeneration && modelGeneration==detectorGeneration) {
                                    analysisRetryAt=now()+2000
                                    cameraPhase="analysis_wait"
                                    reportProblem("vision",e)
                                }
                            }.addOnCompleteListener {
                                if(modelGeneration==detectorGeneration) {
                                    faceWork.release(); detectorTaskStarted=0
                                }
                            }
                        } catch(e:Exception) {
                            if(modelGeneration==detectorGeneration) faceWork.release()
                            handler.post {
                                if(alive && generation==cameraGeneration && modelGeneration==detectorGeneration) {
                                    analysisRetryAt=now()+2000
                                    cameraPhase="analysis_wait"
                                    reportProblem("vision",e)
                                }
                            }
                        }
                    }
                    val view=previewView
                    if(view!=null) {
                        @Suppress("DEPRECATION")
                        val preview=Preview.Builder().setTargetResolution(android.util.Size(640,480)).setTargetRotation(rotation).build()
                        preview.setSurfaceProvider(view.surfaceProvider)
                        cameraProvider.bindToLifecycle(this,CameraSelector.DEFAULT_FRONT_CAMERA,a,preview)
                        previewUseCase=preview
                    } else cameraProvider.bindToLifecycle(this,CameraSelector.DEFAULT_FRONT_CAMERA,a)
                    analysis=a
                    burstUntil=now()+30000
                    cameraStatus="Waiting for the first camera image"
                } catch(e:Exception) { if(generation==cameraGeneration) failCamera(e) }
            },ContextCompat.getMainExecutor(this))
        } catch(e:Exception) { failCamera(e) }
    }
    private fun failCamera(e:Exception) {
        reportProblem("camera",e)
        stopCamera("Camera could not open")
        cameraPhase="failed"
        cameraFailures++
        nextBurst=now()+(15000L*cameraFailures.coerceAtMost(4))
    }
    private fun stopCamera(status:String) {
        cameraGeneration++
        cameraStarting=false
        reopenAfter=now()+1500
        lastCameraFrame=0L; lastAnalysisAt=0L
        analysis?.clearAnalyzer()
        try { provider?.unbindAll() } catch(e:Exception) { reportProblem("camera",e) }
        analysis=null; previewUseCase=null; cameraStatus=status
        closure.reset(); headRule.pause(); lastEyeAt=0; eyeLeft=null; eyeRight=null; faceCount=0
        mouthSince=0; mouthCounted=false
    }
    private fun updateCamera() {
        val t=now()
        val tooHot=temperature>=45 || thermal>=3
        val needed=tripId!=0L || previewView!=null
        if(!settings.optBoolean("camera",true) || tooHot || !needed) {
            if(analysis!=null || cameraStarting) stopCamera("Camera is resting")
            cameraPhase=if(tooHot) "hot" else if(!settings.optBoolean("camera",true)) "off" else "idle"
            return
        }
        val covered=coverRule.covered(t,proximityNear)
        if(previewView==null && (covered || t<cameraDeferredUntil)) {
            if(analysis!=null || cameraStarting) stopCamera("Eye checks paused; motion checks continue")
            cameraPhase=if(covered) "covered" else cameraDeferralReason
            return
        }
        if(poseTaskAt!=0L && t-poseTaskAt>15000) {
            poseEpoch++; poseTaskAt=0; poseBusy.set(false)
            try { poseDetector?.close() } catch(_:Exception) {}
            poseDetector=null
        }
        if(detectorTaskStarted!=0L && t-detectorTaskStarted>15000) {
            // Detector recovery is independent of the capture stream; old callbacks are fenced.
            detectorGeneration++; detectorTaskStarted=0; faceWork.release()
            try { detector?.close() } catch(_:Exception) {}
            detector=FaceClients.create(applicationContext)
            cameraPhase="analysis_wait"; analysisRetryAt=t+1000
        }
        CameraHealth.problem(now(),analysis!=null,cameraStarting,cameraStartAt,lastCameraFrame)?.let {
            failCamera(IllegalStateException(it))
            return
        }
        if(previewView==null && faceUnavailableSince!=0L && t-faceUnavailableSince>15000 && t-headAt>2000) {
            stopCamera("Face unavailable; eye checks resting")
            cameraDeferralReason="face_unavailable"; cameraDeferredUntil=t+60000; nextBurst=cameraDeferredUntil
            faceUnavailableSince=0
            cameraPhase="face_unavailable"
            return
        }
        // Keep the dedicated setup/check screen live; periodic checks continue during normal driving.
        if(analysis!=null && !cameraStarting && previewView==null && now()>burstUntil) {
            stopCamera("Camera resting between checks")
            cameraPhase="resting"
            nextBurst=now()+if(battery<20) 30000 else if(charging) 4000 else 12000
        } else if(analysis==null && !cameraStarting && now()>=nextBurst && now()>=reopenAfter) {
            nextBurst=now()+15000
            startCamera()
        }
        if(!coverageNotified && previewView==null && tripId!=0L && cameraPhase in listOf("face_missing","eyes_hidden") && t-cameraStartAt>4000) {
            coverageNotified=warn("We cannot see your eyes clearly. Check your phone position when safe",false)
        }
    }
    private fun onFaces(faces:List<Face>,width:Int,capturedAt:Long) {
        faceCount=faces.size
        if(faces.isEmpty()) {
            if(faceUnavailableSince==0L) faceUnavailableSince=now()
            cameraPhase="face_missing"; cameraStatus="Face unavailable"
            if(now()-headAt>2000) headRule.pause()
            eyeLeft=null; eyeRight=null
            acceptEyeReading(capturedAt,null)
            return
        }
        faceUnavailableSince=0; cameraDeferredUntil=0
        val target=when(settings.optString("driverSide","center")) { "left"->0.25; "right"->0.75; else->0.5 }
        lastFaceAt=now()
        val f=faces.minByOrNull { abs(it.boundingBox.centerX().toDouble()/width-target) }!!
        if(faceId!=null && f.trackingId!=null && faceId!=f.trackingId) headRule.reset()
        faceId=f.trackingId
        if(lastCameraRotation!=cameraRotation) { headRule.reset(); lastCameraRotation=cameraRotation }
        eyeLeft=f.leftEyeOpenProbability; eyeRight=f.rightEyeOpenProbability; pitch=f.headEulerAngleX.toDouble()
        val valid=eyeLeft!=null && eyeRight!=null && abs(f.headEulerAngleY)<=18
        cameraPhase=if(valid) "checking" else "eyes_hidden"
        cameraStatus=if(valid) "Eyes/head measurable • burst active" else "Head visible • eye coverage reduced"
        acceptEyeReading(capturedAt,if(valid) eyeLeft!!<0.3 && eyeRight!!<0.3 else null)
        observeHead(capturedAt,pitch,f.headEulerAngleZ.toDouble(),f.headEulerAngleY.toDouble(),"face",
            (valid && eyeLeft!!<.45 && eyeRight!!<.45) || (lastYawn!=0L && now()-lastYawn<15000))
        val left=f.getLandmark(FaceLandmark.MOUTH_LEFT)?.position
        val right=f.getLandmark(FaceLandmark.MOUTH_RIGHT)?.position
        val bottom=f.getLandmark(FaceLandmark.MOUTH_BOTTOM)?.position
        val mouthOpen=left!=null && right!=null && bottom!=null && abs(f.headEulerAngleY)<20 &&
            (bottom.y-(left.y+right.y)/2)/max(1.0,hypot((right.x-left.x).toDouble(),(right.y-left.y).toDouble()))>.30
        if(mouthOpen) {
            if(mouthSince==0L) mouthSince=capturedAt
            if(capturedAt-mouthSince>1800 && !mouthCounted && now()-lastYawn>10000) {
                mouthCounted=true; lastYawn=now(); yawnCount++
                event("yawn","Sustained mouth-opening candidate; talking can resemble yawning")
                if(yawnCount>=2 && (now()-lastNod<60000 || (tripId!=0L && now()-tripStart>90*60000)))
                    warn("Possible fatigue. Stop safely for a break",false)
            }
        } else { mouthSince=0; mouthCounted=false }
        if(abs(f.headEulerAngleY)>30 && now()-lastDistraction>15000) { lastDistraction=now(); event("looking_away","Head turned away; logged without alarm") }
    }
    internal fun acceptEyeReading(capturedAt:Long,closed:Boolean?) {
        lastEyeAt=if(closed==null) 0 else capturedAt
        if(closed!=null) coverageNotified=false
        if(tripId!=0L && closure.observe(capturedAt,closed) && now()-lastFatigue>5000) {
            lastFatigue=now(); tripFatigue++; eyeSignals++
            store.event("confirmed_fatigue","Observed prolonged eye closure >=1.5 s",location?.latitude,location?.longitude,tripId,6.0,0.0)
            warn("Eyes closed. Stop safely and rest",true)
        }
    }
    fun recalibrateHead() { headRule.reset(); headSource="none"; headAt=0 }
    fun alarmVolume(fraction:Double) {
        val audio=getSystemService(AUDIO_SERVICE) as AudioManager
        audio.setStreamVolume(AudioManager.STREAM_ALARM,(fraction.coerceIn(0.0,1.0)*audio.getStreamMaxVolume(AudioManager.STREAM_ALARM)).roundToInt(),0)
    }
    internal fun observeHead(t:Long,p:Double,r:Double,y:Double,source:String,support:Boolean) {
        if(now()-t>2000) return
        if(headSource!=source) { headRule.reset(); headSource=source }
        headAt=t
        val stable=t>handledUntil && (lastHeadJoltAt==0L || t-lastHeadJoltAt>750)
        val result=headRule.observe(t,p,r,y,stable,support,sparse=source=="pose")
        if(result.signal!=null) {
            headSignals++; lastNod=now()
            if(source=="pose" && !support) return
            val supported=support
            if(supported) {
                tripFatigue++; store.event("confirmed_fatigue","Head movement with supporting eye/mouth evidence",location?.latitude,location?.longitude,tripId,6.0,0.0)
            } else event("head_movement","Observed "+result.signal+"; not confirmed sleep; no score penalty")
            if(now()-lastFatigue>10000) {
                lastFatigue=now()
                warn(if(supported) "Repeated head nodding. Take a break" else "Repeated head movement. Stay alert and rest if tired",source=="face",true)
            }
        }
    }
    private fun processPose(input:InputImage,t:Long,generation:Int,brightness:Double) {
        if(thermal>=2 || now()-poseAttemptAt<(if(battery<20) 1800 else 700) || !poseBusy.compareAndSet(false,true)) return
        poseAttemptAt=now(); poseTaskAt=now()
        val epoch=poseEpoch
        try {
            if(poseDetector==null) poseDetector=PoseDetection.getClient(PoseDetectorOptions.Builder()
                .setDetectorMode(PoseDetectorOptions.STREAM_MODE).build())
            poseDetector!!.process(input).addOnSuccessListener { pose ->
                if(!alive || generation!=cameraGeneration || epoch!=poseEpoch || now()-t>2000) return@addOnSuccessListener
                fun point(type:Int)=pose.getPoseLandmark(type)?.takeIf { it.inFrameLikelihood>=.65f }?.position
                val nose=point(PoseLandmark.NOSE); val left=point(PoseLandmark.LEFT_EAR); val right=point(PoseLandmark.RIGHT_EAR)
                val ls=point(PoseLandmark.LEFT_SHOULDER); val rs=point(PoseLandmark.RIGHT_SHOULDER)
                val found=nose!=null && left!=null && right!=null && ls!=null && rs!=null && brightness>=5
                if(found) { processedFrames++; lastAnalysisAt=now() }
                if(found && (lastFaceAt==0L || now()-lastFaceAt>1500)) {
                    val span=hypot((rs!!.x-ls!!.x).toDouble(),(rs.y-ls.y).toDouble())
                    if(span<40 || nose!!.y>max(ls.y,rs.y)) return@addOnSuccessListener
                    val earSpan=max(1.0,hypot((right!!.x-left!!.x).toDouble(),(right.y-left.y).toDouble()))
                    observeHead(t,-(nose.y-(left.y+right.y)/2)/span*90,
                        Math.toDegrees(atan2((right.y-left.y).toDouble(),abs(right.x-left.x).toDouble())),
                        (nose.x-(left.x+right.x)/2)/earSpan*60,"pose",lastYawn!=0L && t-lastYawn in 0..15000)
                    faceUnavailableSince=0
                }
            }.addOnFailureListener { e -> if(alive && generation==cameraGeneration) reportProblem("pose",e) }
                .addOnCompleteListener { if(epoch==poseEpoch) { poseBusy.set(false); poseTaskAt=0 } }
        } catch(e:Exception) { poseBusy.set(false); reportProblem("pose",e) }
    }
    private val ticker=object:Runnable {
        override fun run() {
            if(!alive) return
            try { tick() } catch(e:Exception) { reportProblem("monitor",e) }
            handler.postDelayed(this,1000)
        }
    }
    private fun tick() {
        tickCount++
        if(tripId!=0L && lastEyeAt!=0L && now()-lastEyeAt<1500) validEyeSeconds++
        if(tickCount%5==0) runCheck("storage") { settings=store.settings(); hotspots=store.hotspots(); checkpoint(false) }
        fps=processedFrames; processedFrames=0
        if(lastFix!=0L && now()-lastFix>8000) {
            clearSpeed()
            locationPhase="weak"
            gpsStatus="Waiting for a stronger GPS fix"
        }
        if(tickCount%5==0) runCheck("location") { startLocation() }
        if(lastMotionAt==0L || now()-lastMotionAt>2000) {
            motionReady=false; linearG=0.0; displayG=0.0
            // Without motion hardware, GPS can only provide weaker stillness evidence.
            if(speedValid && speedTrusted && rawSpeedMps==0.0) { if(stillSince==0L) stillSince=now() } else stillSince=0
        }
        if(tripId!=0L && now()-lastTimedBreak>=90*60000) {
            lastTimedBreak=now(); event("break_reminder","Driving-duration reminder; fatigue not confirmed")
            warn("You have been driving for a while. Stop safely for a break",false,true)
        }
        if(tripId!=0L && stoppedSince!=0L && now()-stoppedSince>180000 && candidateAt==0L && countdownEnd==0L) finishTrip()
        if(tripId!=0L && !emergencyBusy() && candidateAt==0L && countdownEnd==0L && gpsDropAt!=0L && audioAt!=0L && abs(gpsDropAt-audioAt)<4000 && now()-gpsDropAt<8000) {
            candidateAt=gpsDropAt; event("candidate","Coincident GPS/audio candidate; checking post-event stillness")
        }
        if(candidateAt!=0L && countdownEnd==0L) {
            val gps=abs(gpsDropAt-candidateAt)<8000 && gpsDropAt!=0L
            val audio=abs(audioAt-candidateAt)<4000 && audioAt!=0L
            val still=stillSince!=0L && now()-stillSince>=30000
            val saturated=saturatedAt!=0L && abs(saturatedAt-candidateAt)<3000
            val rotation=orientationImpactAt!=0L && abs(orientationImpactAt-candidateAt)<4000
            val travelled=lastDrivingAt!=0L && candidateAt-lastDrivingAt in -8000L..20000L
            val severity=CrashPolicy.severity(CrashContext(peakG,highForceMs,saturated,sensorRangeG,
                gps,audio,rotation,travelled,still))
            if(severity=="severe") {
                event("severe_crash","Strong corroboration: high-force/saturation + speed + sound + orientation")
                criticalAlarm.start(120000); dispatch()
                candidateAt=0; peakG=0.0; highForceMs=0
            } else if(severity=="uncertain") { beginCountdown(); candidateAt=0; peakG=0.0; highForceMs=0 }
            else if(now()-candidateAt>90000) { event("candidate_cleared","Crash candidate expired without sufficient evidence"); candidateAt=0; peakG=0.0; highForceMs=0 }
        }
        if(countdownEnd!=0L) {
            if(now()>=countdownEnd) { countdownEnd=0; dispatch() }

        }
        if(callAt!=0L && now()>=callAt) { callAt=0; callContact() }
        runCheck("sms") { SmsOutbox.pump(this) }
        runCheck("camera") { updateCamera() }
        if(tickCount%2==0) runCheck("notification") {
            (getSystemService(NOTIFICATION_SERVICE) as? NotificationManager)?.notify(11,
                notification(if(countdownEnd!=0L) words("Please respond to the emergency alert","හදිසි දැනුම්දීමට ප්‍රතිචාර දක්වන්න")
                    else if(tripId!=0L || speedValid) tripNotification() else words("Ready to notice your next trip","ඊළඟ ගමනට සූදානම්")))
        }
        runCheck("power") { wake?.let { if(!it.isHeld) it.acquire(4*60*60*1000L) } }

    }
    private fun tripNotification():String {
        fun value(n:Double?)=n?.let { String.format(Locale.US,"%.1f",it) } ?: "—"
        return words("Now ","දැන් ")+(if(speedValid) speed.roundToInt().toString() else "—")+" km/h • "+
            words("Top ","වැඩිම ")+value(tripSpeeds.top)+" • "+words("Avg ","සාමාන්‍ය ")+value(averageSpeed())+
            " km/h • "+String.format(Locale.US,"%.2f",tripDistance/1000)+" km"
    }
    private fun checkHotspots(fix:Location,trustedSpeed:Boolean) {
        hotDistance=null; hotName=""
        val ranges=mutableListOf<HotspotRange>()
        val rows=mutableMapOf<String,JSONObject>()
        for(i in 0 until hotspots.length()) {
            val h=hotspots.getJSONObject(i); val dist=FloatArray(1)
            if(!h.optBoolean("alertsEnabled",false)) continue
            Location.distanceBetween(fix.latitude,fix.longitude,h.getDouble("latitude"),h.getDouble("longitude"),dist)
            val d=dist[0].toDouble(); val id=h.getString("id")
            if(hotDistance==null || d<hotDistance!!) { hotDistance=d; hotName=h.getString("name") }
            ranges.add(HotspotRange(id,d,h.optInt("priority",0))); rows[id]=h
        }
        val t=now()
        val busy=emergencyBusy() || t-lastCriticalWarning<30000 || t-warnAt<20000
        val entry=hotspotPolicy.observe(t,fix.accuracy.toDouble(),t-fix.elapsedRealtimeNanos/1_000_000,
            if(trustedSpeed && speedValid) speed else null,tripId!=0L,busy,ranges) ?: return
        val row=rows[entry.id] ?: return
        val name=row.getString("name"); val high=row.optInt("priority")>=2
        val english=if(high) "Extra caution. $name. Past crashes here were more severe. Slow down safely and watch for traffic."
            else if(row.optInt("priority")==1) "Crash-prone area. $name. Stay alert and watch for traffic."
            else "Reported crash location. $name. Take care and watch for traffic."
        val local=if(settings.optString("language")=="si") {
            val intro=if(high) "වැඩිපුර සැලකිලිමත් වෙන්න. කලින් මෙතැන බරපතළ අනතුරු වාර්තා වෙලා තියෙනවා."
                else if(row.optInt("priority")==1) "අනතුරු වැඩියෙන් වාර්තා වුණු ප්‍රදේශයක්."
                else "අනතුරු වාර්තා වුණු බව සඳහන් ස්ථානයක්."
            "$name. $intro වටපිටාව බලලා පරිස්සමින් යන්න."
        } else english
        event("hotspot","Entered 100 m: $name; evidence=${row.optString("riskEvidence")}; spoken=${entry.audible}")
        hotspotNotice=local; hotspotNoticeAt=t
        if(entry.audible) warn(english,false,localized=local)
    }
    private fun event(type:String,message:String,maneuver:String?=null) {
        store.event(type,message,location?.latitude,location?.longitude,tripId,
            maneuver=maneuver,maneuverTime=if(!maneuver.isNullOrEmpty()) now()-tripStart else null)
        if(tripId!=0L && type in listOf("braking","motion")) tripEvents++
    }
    private fun warn(message:String,critical:Boolean,breakReminder:Boolean=false,localized:String?=null):Boolean {
        if(!WarningGate.allow(now(),critical,breakReminder,warnAt,lastCriticalWarning,countdownEnd!=0L)) return false
        if(critical) lastCriticalWarning=now()
        warning=localized ?: message; warningLocalized=localized!=null; warnAt=now()
        if(critical) {
            criticalAlarm.start(if(countdownEnd!=0L) 120000 else 7000)
            if(criticalAlarm.failure!=null) tone?.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD,1800)
        } else tone?.startTone(ToneGenerator.TONE_PROP_BEEP,300)
        @Suppress("DEPRECATION")
        val vibrator=getSystemService(VIBRATOR_SERVICE) as Vibrator
        if(Build.VERSION.SDK_INT>=26) vibrator.vibrate(VibrationEffect.createOneShot(if(critical) 1200 else 300,VibrationEffect.DEFAULT_AMPLITUDE)) else vibrator.vibrate(500)
        if(speechReady) tts?.speak(message,TextToSpeech.QUEUE_FLUSH,Bundle().apply { putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME,settings.optDouble("volume",0.8).toFloat()) },"warning")
        val b=if(Build.VERSION.SDK_INT>=26) Notification.Builder(this,"alerts") else Notification.Builder(this)
        (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).notify(12,b.setContentTitle("DriveSense").setContentText(localized ?: SafetyWords.translate(message,settings.optString("language","en"))).setSmallIcon(android.R.drawable.ic_dialog_alert).setContentIntent(openIntent()).setAutoCancel(true).build())
        return true
    }
    fun beginCountdown() {
        if(countdownEnd!=0L || callAt!=0L) return
        emergencyPhase="countdown"
        incidentContact=settings.optString("contact").replace(" ","")
        emergencyIncident=System.currentTimeMillis().toString()
        countdownEnd=now()+30000L
        dispatchState="Awaiting driver cancellation"
        event("sos_countdown",dispatchState)
        warn("Possible crash. Press I'm OK if you are safe",true)
        val cancel=PendingIntent.getService(this,4,Intent(this,MonitoringService::class.java).setAction("cancel"),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val b=if(Build.VERSION.SDK_INT>=26) Notification.Builder(this,"alerts") else Notification.Builder(this)
        (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).notify(13,b.setContentTitle(words("Are you safe?","ඔබ ආරක්ෂිතද?")).setContentText(words("Open DriveSense to respond","ප්‍රතිචාර දැක්වීමට DriveSense විවෘත කරන්න")).setSmallIcon(android.R.drawable.ic_dialog_alert).setContentIntent(openIntent()).setOngoing(true).addAction(Notification.Action.Builder(android.R.drawable.ic_media_pause,words("I am safe","මම ආරක්ෂිතයි"),cancel).build()).build())
    }
    fun cancelSOS() {
        countdownEnd=0; callAt=0; incidentContact=""; candidateAt=0; peakG=0.0; highForceMs=0; stillSince=0
        SmsOutbox.cancelPending(this,emergencyIncident); emergencyPhase="cancelled"
        dispatchState="Cancelled pending actions; submitted SMS cannot be recalled"
        criticalAlarm.stop(); gpsDropAt=0; audioAt=0; orientationImpactAt=0; saturatedAt=0
        (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).cancel(13)
        tone?.stopTone(); tts?.stop(); event("sos_cancelled",dispatchState)
    }
    private fun showEmergencyNotification() {
        val cancel=PendingIntent.getService(this,4,Intent(this,MonitoringService::class.java).setAction("cancel"),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val builder=if(Build.VERSION.SDK_INT>=26) Notification.Builder(this,"alerts") else Notification.Builder(this)
        (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).notify(13,builder
            .setContentTitle(words("Are you safe?","ඔයා ආරක්ෂිතද?"))
            .setContentText(words("Open DriveSense for emergency status","හදිසි තත්ත්වය බලන්න DriveSense විවෘත කරන්න"))
            .setSmallIcon(android.R.drawable.ic_dialog_alert).setContentIntent(openIntent()).setOngoing(true)
            .addAction(Notification.Action.Builder(android.R.drawable.ic_media_pause,words("I am safe","මම ආරක්ෂිතයි"),cancel).build()).build())
    }
    @SuppressLint("MissingPermission")
    private fun dispatch() {
        if(emergencyIncident.isBlank() || emergencyPhase !in listOf("countdown","idle","cancelled")) {
            if(emergencyPhase in listOf("sms_sent","call_pending","call_attempted")) return
        }
        val fromCountdown=emergencyPhase=="countdown"
        if(!fromCountdown) emergencyIncident=System.currentTimeMillis().toString()
        val currentSettings=store.settings()
        val contact=currentSettings.optString("contact").replace(" ","")
        if(fromCountdown && contact!=incidentContact) {
            emergencyPhase="contact_missing"; showEmergencyNotification()
            dispatchState="Emergency contact changed; alarm active"
            criticalAlarm.start(120000); event("dispatch",dispatchState); return
        }
        if(!EmergencyPolicy.validNumber(contact)) {
            emergencyPhase="contact_missing"; showEmergencyNotification(); dispatchState="Emergency contact setup incomplete; alarm active"
            criticalAlarm.start(120000); event("dispatch",dispatchState); return
        }
        if(!currentSettings.optBoolean("emergencyEnabled",true)) {
            emergencyPhase="disabled"; showEmergencyNotification(); dispatchState="Automatic emergency contact disabled; alarm active"
            criticalAlarm.start(120000); event("dispatch",dispatchState); return
        }
        val loc=location
        val si=settings.optString("smsLanguage","en")=="si"
        val age=loc?.let { max(0,now()-it.elapsedRealtimeNanos/1000000)/1000 }
        val place=if(loc==null) {
            if(si) "ස්ථානය ලැබී නැහැ" else "Location unavailable"
        } else "https://maps.google.com/?q="+loc.latitude+","+loc.longitude+
            (if(si) "; නිරවද්‍යතා ඇස්තමේන්තුව " else "; accuracy ")+loc.accuracy.toInt()+"m"+
            (if(si) "; ස්ථාන දත්තේ වයස " else "; fix age ")+age+"s"
        val title=if(si) "DriveSense: අනතුරක් වෙලා විය හැකියි" else "DriveSense possible crash"
        val vehicle=if(si) {
            if(settings.optString("vehicle")=="motorcycle") "බයික්" else "ත්‍රීවීල්"
        } else settings.optString("vehicle")
        val message=title+" ["+emergencyIncident+"]; "+settings.optString("name")+"; "+
            (if(si) "වාහනය " else "Vehicle ")+vehicle+" "+settings.optString("plate")+"; "+
            (if(si) "ආපසු අමතන්න " else "Callback ")+settings.optString("phone")+"; "+
            (if(si) "වේලාව " else "Time ")+java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss Z",Locale.US).format(java.util.Date())+"; "+place
        incidentContact=contact
        SmsOutbox.enqueue(this,emergencyIncident,contact,message)
        emergencyPhase="call_pending"; callAt=now()+20000; showEmergencyNotification()
        dispatchState="SMS queued automatically; call follows after 20 seconds without response"
        criticalAlarm.start(120000); event("dispatch",dispatchState)
    }
    @SuppressLint("MissingPermission")
    private fun callContact() {
        val currentSettings=store.settings()
        val contact=currentSettings.optString("contact").replace(" ","")
        if(contact!=incidentContact || !EmergencyPolicy.validNumber(contact) || !currentSettings.optBoolean("emergencyEnabled",true)) {
            emergencyPhase="call_blocked"
            dispatchState="Emergency contact changed or alerts were disabled"
            event("dispatch",dispatchState)
            return
        }
        val result=EmergencyDialer.request(this,contact)
        if(result=="requested") criticalAlarm.stop()
        emergencyPhase=if(result=="requested") "call_attempted" else "call_blocked"
        dispatchState=when(result) {
            "requested" -> "System phone call requested to saved contact; connection not verified"
            "permission_missing" -> "Call permission missing; check SMS status"
            else -> "System phone service could not place the call; check SMS status"
        }
        event("dispatch",dispatchState)
    }
    private fun words(en:String,si:String)=if(settings.optString("language","en")=="si") si else en
    private fun sensorCapabilities():JSONArray {
        val names=mapOf(Sensor.TYPE_ACCELEROMETER to "accelerometer",Sensor.TYPE_LINEAR_ACCELERATION to "linearAcceleration",
            Sensor.TYPE_GRAVITY to "gravity",Sensor.TYPE_GYROSCOPE to "gyroscope",Sensor.TYPE_ROTATION_VECTOR to "rotation",
            Sensor.TYPE_MAGNETIC_FIELD to "magnetometer",Sensor.TYPE_PROXIMITY to "proximity",Sensor.TYPE_LIGHT to "light")
        return JSONArray().apply {
            for((type,name) in names) put(JSONObject().put("sensor",name).put("available",sensorAvailable[type]==true)
                .put("active",sensorSeen.containsKey(type)).put("ageMs",sensorSeen[type]?.let { now()-it } ?: -1))
        }
    }
    fun snapshot():String {
        if(tripId!=0L && now()-routeReadAt>5000) { cachedRoute=store.route(tripId); routeReadAt=now() }
        if(tripId==0L) cachedRoute=JSONArray()
        val deadline=if(countdownEnd!=0L) countdownEnd else callAt
        val remaining=if(deadline==0L) -1 else max(0,ceil((deadline-now())/1000.0).toInt())
        val audio=getSystemService(AUDIO_SERVICE) as AudioManager
        return JSONObject().put("running",isArmed).put("tripActive",tripId!=0L).put("speed",speed).put("gForce",displayG).put("peakGForce",linearG).put("totalG",totalG).put("motionReady",motionReady).put("gyro",gyro)
            .put("speedValid",speedValid).put("speedSource",speedSource).put("topSpeed",tripSpeeds.top).put("averageSpeed",averageSpeed() ?: JSONObject.NULL).put("minimumSpeed",tripSpeeds.minimum ?: JSONObject.NULL)
            .put("gpsStatus",gpsStatus).put("locationPhase",locationPhase).put("sensorStatus",sensorStatus).put("audioStatus",audioStatus).put("audioPeak",audioPeak)
            .put("cameraStatus",cameraStatus).put("cameraPhase",cameraPhase)
            .put("cameraWait",if(cameraPhase=="face_unavailable") max(0,ceil((cameraDeferredUntil-now())/1000.0).toInt()) else if(cameraPhase=="resting" || cameraPhase=="failed") max(0,ceil((nextBurst-now())/1000.0).toInt()) else 0)
            .put("eyeChecksAvailable",analysis!=null && lastEyeAt!=0L && now()-lastEyeAt<1500)
            .put("fatigueMode",if(analysis!=null && lastEyeAt!=0L && now()-lastEyeAt<1500) "eyes_and_motion" else if(speedValid) "driving_patterns" else "limited")
            .put("sensorMaxG",sensorRangeG).put("saturationAge",if(saturatedAt==0L) -1 else now()-saturatedAt).put("highForceMs",highForceMs)
            .put("covered",proximityNear).put("lightLux",lightLux ?: JSONObject.NULL)
            .put("sensorCapabilities",sensorCapabilities())
            .put("previewStreaming",previewView?.previewStreamState?.value==androidx.camera.view.PreviewView.StreamState.STREAMING)
            .put("frameAge",if(lastCameraFrame==0L) -1 else now()-lastCameraFrame)
            .put("analysisAge",if(lastAnalysisAt==0L) -1 else now()-lastAnalysisAt)
            .put("cameraGeneration",cameraGeneration).put("previewAttached",previewView!=null)
            .put("faceAge",if(lastFaceAt==0L) -1 else now()-lastFaceAt)
            .put("issue",if(now()-issueAt<30000) issue else "").put("faces",faceCount).put("leftEye",eyeLeft ?: JSONObject.NULL).put("rightEye",eyeRight ?: JSONObject.NULL)
            .put("pitch",pitch).put("fps",fps).put("yawns",yawnCount).put("distance",tripDistance).put("duration",if(tripId==0L) 0 else (now()-tripStart)/1000)
            .put("score",scoreCache.opt("score") ?: JSONObject.NULL).put("scoreStatus",scoreCache.optString("scoreStatus","insufficient"))
            .put("headAvailable",headAt!=0L && now()-headAt<2000 && analysis!=null)
            .put("headPhase",if(headAt==0L || now()-headAt>2000 || analysis==null) "waiting" else headRule.result.phase).put("headCalibrated",headRule.result.calibrated)
            .put("headSource",headSource).put("imageContrast",imageContrast).put("headSignals",headSignals).put("eyeSignals",eyeSignals).put("imageLuma",imageLuma)
            .put("emergencyPhase",emergencyPhase).put("emergencyIncident",emergencyIncident)
            .put("emergencyActive",emergencyPhase in listOf("countdown","contact_missing","disabled","call_pending","call_attempted","call_blocked")).put("smsStatus",SmsOutbox.report(this))
            .put("contactReady",EmergencyPolicy.validNumber(settings.optString("contact")))
            .put("smsPermission",granted(Manifest.permission.SEND_SMS)).put("callPermission",granted(Manifest.permission.CALL_PHONE))
            .put("alarmVolume",audio.getStreamVolume(AudioManager.STREAM_ALARM))
            .put("alarmMax",audio.getStreamMaxVolume(AudioManager.STREAM_ALARM)).put("alarmFailure",criticalAlarm.failure ?: "").put("battery",battery).put("temperature",temperature).put("charging",charging)
            .put("warning",if(now()-warnAt<15000) warning else "").put("warningLocalized",warningLocalized).put("countdown",remaining).put("candidate",candidateAt!=0L)
            .put("dispatch",dispatchState).put("latitude",location?.latitude ?: JSONObject.NULL).put("longitude",location?.longitude ?: JSONObject.NULL)
            .put("hotspots",hotspots).put("hotspotNotice",if(now()-hotspotNoticeAt<20000) hotspotNotice else "")
            .put("nearestDistance",hotDistance ?: JSONObject.NULL).put("nearestName",hotName)
            .put("route",cachedRoute).toString()
    }
    override fun onDestroy() {
        alive=false; isArmed=false; orientation?.disable(); handler.removeCallbacksAndMessages(null); finishTrip(); sensors.unregisterListener(this)
        try { locations.removeUpdates(this) } catch(_:Exception) {}
        try { recorder?.stop(); recorder?.release() } catch(_:Exception) {}; recorder=null
        stopCamera("Stopped"); criticalAlarm.stop(); poseDetector?.close(); detector?.close(); executor.shutdown(); tts?.stop(); tts?.shutdown(); tone?.release()
        try { unregisterReceiver(batteryReceiver) } catch(_:Exception) {}
        if(wake?.isHeld==true) wake?.release(); wake=null
        (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).cancel(13)
        if(Build.VERSION.SDK_INT>=29) thermalListener?.let { (getSystemService(POWER_SERVICE) as PowerManager).removeThermalStatusListener(it) }
        current=null; store.close(); super.onDestroy()
    }
}
