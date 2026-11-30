package com.example.drivesense_app
import android.content.Context
import android.media.*
import android.os.*

class CriticalAlarm(private val context:Context) {
    private val handler=Handler(Looper.getMainLooper())
    private var track:AudioTrack?=null
    private var focus:AudioFocusRequest?=null
    private var stopTask:Runnable?=null
    var failure:String?=null; private set
    val attributes:AudioAttributes get()=AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
    fun start(milliseconds:Long) {
        stop()
        try {
            val pcm=AlarmWave.samples()
            val sound=AudioTrack.Builder().setAudioAttributes(attributes)
                .setAudioFormat(AudioFormat.Builder().setSampleRate(22050).setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                .setBufferSizeInBytes(pcm.size*2).setTransferMode(AudioTrack.MODE_STATIC).build()
            track=sound
            val audio=context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            if(Build.VERSION.SDK_INT>=26) {
                focus=AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                    .setAudioAttributes(attributes).setOnAudioFocusChangeListener { change ->
                        if(change==AudioManager.AUDIOFOCUS_LOSS) stop()
                    }.build()
                audio.requestAudioFocus(focus!!)
            }
            audio.getDevices(AudioManager.GET_DEVICES_OUTPUTS).firstOrNull { it.type==AudioDeviceInfo.TYPE_BUILTIN_SPEAKER }?.let {
                sound.setPreferredDevice(it)
            }
            check(sound.write(pcm,0,pcm.size)==pcm.size) { "Alarm buffer incomplete" }
            check(sound.setLoopPoints(0,pcm.size,-1)==AudioTrack.SUCCESS) { "Alarm loop unavailable" }
            sound.setVolume(1f); sound.play(); failure=null
            stopTask=Runnable { stop() }.also { handler.postDelayed(it,milliseconds) }
        } catch(e:Exception) { failure=e.javaClass.simpleName; stop() }
    }
    fun stop() {
        stopTask?.let { handler.removeCallbacks(it) }; stopTask=null
        try { track?.stop(); track?.release() } catch(_:Exception) {}
        track=null
        if(Build.VERSION.SDK_INT>=26) focus?.let {
            (context.getSystemService(Context.AUDIO_SERVICE) as AudioManager).abandonAudioFocusRequest(it)
        }
        focus=null
    }
}

