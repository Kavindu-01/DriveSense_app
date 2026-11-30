package com.example.drivesense_app

import kotlin.math.*

/** Device-frame motion, in g, with a time-based gravity fallback. Never integrate it into speed. */
class MotionFilter {
    private var gravity:DoubleArray?=null
    private var last=0L
    private var started=0L
    private var smoothed=0.0
    data class Reading(val peakG:Double,val displayG:Double,val ready:Boolean)
    fun observe(t:Long,v:DoubleArray,linear:Boolean,externalGravity:DoubleArray?=null):Reading {
        require(v.size==3 && v.all { it.isFinite() })
        if(last==0L || t-last>2000) {
            gravity=v.copyOf(); started=t; smoothed=0.0
        }
        val dt=if(last==0L) .02 else ((t-last)/1000.0).coerceIn(.001,.2)
        last=t
        val g=gravity!!
        val acceleration=if(linear) v else if(externalGravity!=null) DoubleArray(3) { v[it]-externalGravity[it] }
        else {
            val alpha=exp(-dt/.8)
            for(i in 0..2) g[i]=alpha*g[i]+(1-alpha)*v[i]
            DoubleArray(3) { v[it]-g[it] }
        }
        val ready=linear || externalGravity!=null || t-started>=1500
        val peak=if(ready) sqrt(acceleration.sumOf { it*it })/9.80665 else 0.0
        smoothed+= (1-exp(-dt/.25))*(peak-smoothed)
        return Reading(peak,smoothed,ready)
    }
}

data class SpeedFix(val time:Long,val accuracy:Double,val reportedMps:Double?,val speedAccuracy:Double?,
                    val distance:Double?,val previousAccuracy:Double?,val satellite:Boolean)
data class SpeedReading(val mps:Double,val displayKmh:Double,val dt:Double,val distance:Double,
                        val trusted:Boolean,val trackable:Boolean,val reported:Boolean)
class SpeedFilter {
    private var lastTime=0L
    private var lastMps:Double?=null
    private var display=0.0
    fun reset() { lastTime=0; lastMps=null; display=0.0 }
    fun observe(f:SpeedFix):SpeedReading? {
        if(!f.accuracy.isFinite() || f.accuracy>35 || f.accuracy<=0 || f.time<=lastTime) return null
        val dt=if(lastTime==0L) 0.0 else (f.time-lastTime)/1000.0
        val raw=f.reportedMps?.takeIf { it.isFinite() && it>=0 && it<=65 && (f.speedAccuracy==null || f.speedAccuracy<=2.5) }
        if(lastTime==0L && raw==null) { lastTime=f.time; return null }
        val uncertainty=max(f.accuracy,f.previousAccuracy ?: f.accuracy)
        // Position-derived speed is only meaningful when movement exceeds the uncertainty envelope.
        val derived=if(dt in 2.0..8.0 && f.distance!=null && f.distance>max(5.0,uncertainty*1.5)) f.distance/dt else null
        // Give small displacements time to accumulate before classifying a fix as stationary.
        val stationary=dt in 4.0..8.0 && f.distance!=null && f.distance<=uncertainty*1.5
        var mps=raw ?: derived ?: if(stationary) 0.0 else return null
        if(mps>65 || !mps.isFinite()) return null
        val old=lastMps
        if(old!=null && dt in .1..8.0 && abs(mps-old)/dt>12.0) return null
        // Below walking pace, GNSS noise is not useful driving speed.
        if(mps<.83) mps=0.0
        display=if(old==null || dt>8) mps*3.6 else display+(1-exp(-dt/0.7))*(mps*3.6-display)
        val reliableDelta=dt in .5..8.0 && old!=null
        if(mps==0.0) display=0.0
        val distance=if(reliableDelta) {
            if(raw!=null) (old+mps)*.5*dt
            else if(mps>0) f.distance ?: 0.0 else 0.0
        } else 0.0
        lastTime=f.time; lastMps=mps
        val trusted=if(raw!=null) f.satellite && f.accuracy<=25 && (f.speedAccuracy ?: 1.5)<=1.5
            else derived!=null && f.satellite && f.accuracy<=10 && dt>=2 && f.distance!!>uncertainty*3
        val trackable=f.satellite && if(raw!=null) f.accuracy<=30 else uncertainty<=15
        return SpeedReading(mps,display,if(reliableDelta) dt else 0.0,distance,trusted,trackable,raw!=null)
    }
}

class TripSpeeds {
    var top=0.0; private set
    var minimum:Double?=null; private set
    var observedSeconds=0.0; private set
    var distance=0.0; private set
    fun reset() { top=0.0; minimum=null; observedSeconds=0.0; distance=0.0 }
    fun observe(speedKmh:Double,dt:Double,metres:Double) {
        if(dt !in .5..8.0 || !speedKmh.isFinite()) return
        observedSeconds+=dt; distance+=max(0.0,metres)
        top=max(top,speedKmh)
        if(speedKmh>=3) minimum=min(minimum ?: speedKmh,speedKmh)
    }
    val average:Double? get()=if(observedSeconds>0) distance/observedSeconds*3.6 else null
}

/** A reminder from repeated driving behaviour, never a diagnosis of sleep. */
class DrivingPatternRule {
    private val events=ArrayDeque<Pair<Long,String>>()
    private val lastByKind=mutableMapOf<String,Long>()
    private var lastReminder:Long?=null
    fun reset() { events.clear(); lastByKind.clear(); lastReminder=null }
    fun observe(t:Long,kind:String):Boolean {
        if(t-(lastByKind[kind] ?: (t-10000))<5000) return false
        lastByKind[kind]=t
        events.addLast(t to kind)
        while(events.isNotEmpty() && t-events.first().first>90000) events.removeFirst()
        if(events.size<4 || events.map { it.second }.distinct().size<2 || t-events.first().first<15000) return false
        if(lastReminder!=null && t-lastReminder!!<180000) return false
        lastReminder=t; events.clear()
        return true
    }
}

/** Calibrate to a neutral pose, then count down-and-return cycles, not individual low frames. */
class HeadNodRule {
    private val calibration=mutableListOf<Double>()
    private var baseline:Double?=null
    private var last=0L
    private var downAt:Long?=null
    private var armed=false
    private val nods=ArrayDeque<Long>()
    fun reset() { calibration.clear(); baseline=null; last=0; downAt=null; armed=false; nods.clear() }
    fun pause() { downAt=null; last=0; armed=false }
    fun observe(t:Long,pitch:Double?,stable:Boolean=true):Boolean {
        if(pitch==null || !pitch.isFinite() || !stable) { pause(); return false }
        if(last!=0L && t-last>1200) { downAt=null; armed=false }
        last=t
        val base=baseline
        if(base==null) {
            calibration.add(pitch)
            if(calibration.size>=6) { baseline=calibration.sorted()[calibration.size/2]; armed=true }
            return false
        }
        val drop=base-pitch
        if(drop>14 && downAt==null && armed) { downAt=t; armed=false }
        val down=downAt
        if(down!=null && t-down>4000) downAt=null
        if(drop<7) {
            armed=true
            if(down!=null && t-down in 200..4000) {
                nods.addLast(t)
                while(nods.isNotEmpty() && t-nods.first()>60000) nods.removeFirst()
                downAt=null
                if(nods.size>=2) { nods.clear(); return true }
            }
            baseline=base*.99+pitch*.01
            downAt=null
        }
        return false
    }
}

class CoverRule {
    private var nearSince:Long?=null
    fun covered(t:Long,near:Boolean):Boolean {
        if(!near) { nearSince=null; return false }
        if(nearSince==null) nearSince=t
        return t-nearSince!!>=1500
    }
}

object WarningGate {
    fun allow(now:Long,critical:Boolean,breakReminder:Boolean,lastWarning:Long,lastCritical:Long,emergencyActive:Boolean):Boolean {
        if(critical) return true
        if(emergencyActive || (lastCritical!=0L && now-lastCritical<15000)) return false
        return breakReminder || lastWarning==0L || now-lastWarning>=20000
    }
}

