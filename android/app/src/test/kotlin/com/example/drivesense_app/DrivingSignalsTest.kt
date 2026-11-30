package com.example.drivesense_app

import org.junit.Assert.*
import org.junit.Test

class DrivingSignalsTest {
    @Test fun rawAccelerationCalibratesWithoutStartupImpact() {
        val f=MotionFilter()
        for(t in 1000L..4000L step 20) {
            val v=f.observe(t,doubleArrayOf(0.0,0.0,9.80665),false)
            assertEquals(0.0,v.peakG,0.00001)
            if(t<2500) assertFalse(v.ready)
        }
        assertTrue(f.observe(4020,doubleArrayOf(0.0,0.0,9.80665),false).ready)
    }
    @Test fun gravitySubtractionPreservesActualImpactAndStationaryZero() {
        val f=MotionFilter(); val gravity=doubleArrayOf(0.0,0.0,9.80665)
        assertEquals(0.0,f.observe(1000,gravity,false,gravity).peakG,0.0001)
        assertTrue(f.observe(1020,doubleArrayOf(35.0,0.0,9.80665),false,gravity).peakG>3.0)
    }
    @Test fun sensorGapRequiresRawRecalibration() {
        val f=MotionFilter()
        f.observe(1000,doubleArrayOf(0.0,0.0,9.8),false)
        val reading=f.observe(10000,doubleArrayOf(9.8,0.0,0.0),false)
        assertFalse(reading.ready); assertEquals(0.0,reading.peakG,0.0)
    }
    private fun fix(t:Long,speed:Double?,distance:Double?=0.0,accuracy:Double=5.0,speedAccuracy:Double?=.3)=
        SpeedFix(t,accuracy,speed,speedAccuracy,distance,accuracy,true)
    @Test fun stationaryPositionJitterDoesNotBecomeTravel() {
        val f=SpeedFilter()
        f.observe(fix(1000,null))
        for(t in 2000L..20000L step 1000) {
            val v=f.observe(fix(t,null,4.0)) ?: continue
            assertEquals(0.0,v.displayKmh,0.0)
            assertEquals(0.0,v.distance,0.0)
        }
    }
    @Test fun smallPositionChangesAccumulateWithoutReportingAStopTooSoon() {
        val f=SpeedFilter()
        assertNull(f.observe(fix(1000,null)))
        assertNull(f.observe(fix(2000,null,3.0)))
        assertNull(f.observe(fix(3000,null,6.0)))
        val v=f.observe(fix(4000,null,9.0))!!
        assertEquals(3.0,v.mps,.01)
        assertTrue(v.trackable)
        assertFalse(v.reported)
        assertFalse(v.trusted)
    }
    @Test fun dopplerSpeedTakesPriorityOverNoisyCoordinateDistance() {
        val f=SpeedFilter(); f.observe(fix(1000,10.0))
        val v=f.observe(fix(2000,10.0,25.0))!!
        assertEquals(36.0,v.displayKmh,.01)
        assertEquals(10.0,v.distance,.01)
        assertTrue(v.trusted)
    }
    @Test fun inaccurateSpeedDoesNotBecomeTrustedMotionEvidence() {
        val f=SpeedFilter(); f.observe(fix(1000,0.0))
        assertNull(f.observe(fix(2000,40.0,2.0,speedAccuracy=8.0)))
        val v=f.observe(fix(5000,40.0,2.0,speedAccuracy=8.0))!!
        assertFalse(v.trusted); assertEquals(0.0,v.displayKmh,0.0)
    }
    @Test fun impossibleSpeedJumpAndOutOfOrderFixAreRejected() {
        val f=SpeedFilter(); f.observe(fix(1000,0.0))
        assertNull(f.observe(fix(2000,40.0)))
        assertNull(f.observe(fix(900,1.0)))
        assertNotNull(f.observe(fix(3000,1.0)))
    }
    @Test fun gpsGapDoesNotInventDistanceAcrossTheGap() {
        val f=SpeedFilter(); f.observe(fix(1000,10.0))
        val resumed=f.observe(fix(20000,12.0,1000.0))!!
        assertEquals(0.0,resumed.distance,0.0)
        assertEquals(0.0,resumed.dt,0.0)
    }
    @Test fun weakLocationsDoNotOverwriteSpeed() {
        val f=SpeedFilter(); f.observe(fix(1000,10.0))
        assertNull(f.observe(fix(2000,20.0,accuracy=80.0)))
        val resumed=f.observe(fix(3000,10.0))!!
        assertEquals(36.0,resumed.displayKmh,.01)
    }
    @Test fun reliablePositionChangeCanReplaceMissingGpsVelocity() {
        val f=SpeedFilter()
        assertNull(f.observe(fix(1000,null)))
        val v=f.observe(fix(4000,null,30.0,accuracy=3.0))!!
        assertEquals(36.0,v.displayKmh,.01)
        assertTrue(v.trusted)
    }
    @Test fun stoppedSamplesCountTowardsAverageButNotMovingMinimum() {
        val s=TripSpeeds()
        s.observe(36.0,2.0,20.0); s.observe(0.0,2.0,0.0); s.observe(18.0,2.0,10.0)
        assertEquals(36.0,s.top,.001)
        assertEquals(18.0,s.minimum!!,.001)
        assertEquals(18.0,s.average!!,.001)
        s.reset(); assertNull(s.minimum); assertNull(s.average)
    }
    private fun neutral(n:HeadNodRule) {
        for(t in 1000L..2000L step 200) assertFalse(n.observe(t,0.0))
    }
    @Test fun headNodRequiresTwoDownAndReturnCycles() {
        val n=HeadNodRule(); neutral(n)
        assertFalse(n.observe(2200,-20.0)); assertFalse(n.observe(2400,-22.0))
        assertFalse(n.observe(2600,0.0))
        assertFalse(n.observe(3000,-21.0))
        assertTrue(n.observe(3400,0.0))
    }
    @Test fun heldDownPoseIsNotManyNods() {
        val n=HeadNodRule(); neutral(n)
        for(t in 2200L..12200L step 200) assertFalse(n.observe(t,-25.0))
        assertFalse(n.observe(12400,0.0))
        assertFalse(n.observe(13000,-22.0))
        assertFalse(n.observe(13400,0.0))
    }
    @Test fun phoneHandlingCannotCountAsHeadNodding() {
        val n=HeadNodRule(); neutral(n)
        for(t in 2200L..5000L step 200) assertFalse(n.observe(t,if(t%400==0L) 0.0 else -25.0,false))
        assertFalse(n.observe(5200,0.0))
        assertFalse(n.observe(5400,-20.0)); assertFalse(n.observe(5800,0.0))
    }
    @Test fun cameraGapDoesNotCreateAnUnobservedNod() {
        val n=HeadNodRule(); neutral(n)
        assertFalse(n.observe(2200,-20.0))
        n.pause()
        assertFalse(n.observe(12000,0.0))
        assertFalse(n.observe(12200,-20.0)); assertFalse(n.observe(12600,0.0))
    }
    @Test fun missingPoseDoesNotKeepCounting() {
        val n=HeadNodRule(); neutral(n)
        n.observe(2200,-20.0); n.observe(2400,null)
        assertFalse(n.observe(2600,0.0))
    }
    @Test fun repeatedMixedDrivingChangesProduceOneGentleBreakReminder() {
        val p=DrivingPatternRule()
        assertFalse(p.observe(1000,"braking"))
        assertFalse(p.observe(9000,"acceleration"))
        assertFalse(p.observe(17000,"braking"))
        assertTrue(p.observe(25000,"turning"))
        for(t in 33000L..90000L step 8000) assertFalse(p.observe(t,if(t%16000L==1000L) "braking" else "turning"))
    }
    @Test fun repeatedCorrelatedSamplesDoNotBecomeFatigue() {
        val p=DrivingPatternRule()
        for(t in 1000L..80000L step 1000) assertFalse(p.observe(t,"braking"))
    }
    @Test fun oldDrivingChangesExpire() {
        val p=DrivingPatternRule()
        p.observe(1000,"braking"); p.observe(9000,"turning")
        assertFalse(p.observe(120000,"acceleration"))
        assertFalse(p.observe(128000,"turning"))
    }
    @Test fun coverRequiresSustainedNearAndStaysPausedUntilUncovered() {
        val c=CoverRule()
        assertFalse(c.covered(1000,true)); assertFalse(c.covered(2000,true))
        assertTrue(c.covered(2500,true)); assertTrue(c.covered(600000,true))
        assertFalse(c.covered(600100,false)); assertFalse(c.covered(600200,true))
    }
    @Test fun slowerInferenceCanStillObserveContinuousEyeClosure() {
        val c=ClosureRule()
        assertFalse(c.observe(1000,true)); assertFalse(c.observe(1750,true))
        assertTrue(c.observe(2500,true))
        assertFalse(c.observe(2600,null))
    }
    @Test fun criticalWarningIsNotBlockedByRoutineCooldown() {
        assertTrue(WarningGate.allow(30000,true,false,29000,29000,true))
    }
    @Test fun breakReminderCanFollowAGentleDrivingWarning() {
        assertTrue(WarningGate.allow(30000,false,true,29000,0,false))
    }
    @Test fun routineWarningsStillHaveCooldown() {
        assertFalse(WarningGate.allow(30000,false,false,29000,0,false))
        assertTrue(WarningGate.allow(50000,false,false,29000,0,false))
    }
    @Test fun breakReminderCannotInterruptCriticalAlert() {
        assertFalse(WarningGate.allow(30000,false,true,29000,29000,false))
    }
    @Test fun breakReminderCannotInterruptEmergencyCountdown() {
        assertFalse(WarningGate.allow(30000,false,true,1000,0,true))
    }
}

