package com.example.drivesense_app

import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class RevisionPoliciesTest {
    @Test fun longTripUsesReliableGpsEvenWithNoEyeData() {
        val events = listOf(ScoreEvent("bump", 50.0), ScoreEvent("confirmed_fatigue", 50.0),
            ScoreEvent("risk_pattern", 6.0, 8.0, time=120000))
        val result = ScorePolicy.calculate(7200.0, 40000.0, 2400.0, 0.0, events)
        assertEquals(1, result.counted)
        assertTrue(result.score!! < 100)
        assertNull(ScorePolicy.calculate(7200.0, 40000.0, 30.0, 0.0, events).score)
        val reviewed = ScorePolicy.calculate(7200.0, 40000.0, 2400.0, 0.0,
            events.map { it.copy(reviewedNormal=true) })
        assertEquals(100, reviewed.score)
    }

    @Test fun repeatedHeadFixturesDistinguishNodsGlancesAndJolts() {
        for (seed in 0..9) {
            val random = Random(seed)
            fun observed(sparse:Boolean, corroborated:Boolean, jolt:Boolean, glance:Boolean):Int {
                val rule = HeadMovementRule()
                val step = if(sparse) 720L else 200L
                var time = 1000L
                var alerts = 0
                fun sample(pitch:Double, stable:Boolean=true) {
                    if(rule.observe(time,pitch+random.nextDouble(-0.4,0.4),0.0,0.0,
                            stable,corroborated,sparse).signal!=null) alerts++
                    time += step
                }
                repeat(if(sparse) 3 else 7) { sample(0.0) }
                repeat(2) {
                    if(glance) { sample(-16.0); sample(0.0) }
                    else {
                        repeat(if(sparse) 1 else 3) { sample(-18.0,!jolt) }
                        sample(0.0)
                    }
                }
                return alerts
            }
            assertEquals("clear nod seed $seed",1,observed(false,false,false,false))
            assertEquals("short glance seed $seed",0,observed(false,false,false,true))
            assertEquals("jolt seed $seed",0,observed(false,false,true,false))
            assertEquals("supported silhouette seed $seed",1,observed(true,true,false,false))
            assertEquals("unsupported silhouette seed $seed",0,observed(true,false,false,false))
        }
    }

    @Test fun lowLightPreservesBlackAndEnhancesOnlyUsableContrast() {
        val dark = ByteArray(256)
        assertFalse(LowLight.needsBoost(dark, dark.size))
        val dim = ByteArray(256) { if(it%2==0) 20 else 50 }
        assertTrue(LowLight.needsBoost(dim, dim.size))
        assertTrue(LowLight.mean(LowLight.enhance(dim,dim.size),dim.size)>LowLight.mean(dim,dim.size))
    }

    @Test fun crashDecisionsAcrossClippingAndTimingVariations() {
        for(range in listOf(0.0,8.0,16.0)) for(seed in 0..9) {
            val g=16.5+seed*.1
            val base=CrashContext(g,40L+seed,range>0,range,true,true,true,true,true)
            assertEquals(if(range==8.0) "uncertain" else "severe",CrashPolicy.severity(base))
            assertEquals("uncertain",CrashPolicy.severity(base.copy(peakG=5.0,highForceMs=0,saturated=false)))
            assertEquals("none",CrashPolicy.severity(base.copy(gps=false)))
            assertEquals("none",CrashPolicy.severity(base.copy(movingRecently=false)))
            assertEquals("none",CrashPolicy.severity(base.copy(peakG=6.0,gps=false,audio=false)))
        }
    }

    @Test fun smsRetriesAndReceiptsDistinguishDeliveryCancellationAndPartialSuccess() {
        val failure=listOf(SmsPartState(failed=true,error=4))
        assertEquals(15000L,SmsReceiptPolicy.decide(failure,1,false)!!.delay)
        assertEquals(45000L,SmsReceiptPolicy.decide(failure,2,false)!!.delay)
        assertEquals("failed",SmsReceiptPolicy.decide(failure,3,false)!!.state)
        assertEquals("cancelled",SmsReceiptPolicy.decide(failure,1,true)!!.state)
        assertEquals("partially_sent",SmsReceiptPolicy.decide(failure+SmsPartState(sent=true),1,false)!!.state)
        assertEquals("sent_delivery_unknown",SmsReceiptPolicy.decide(listOf(SmsPartState(sent=true)),1,false)!!.state)
        assertEquals("delivered",SmsReceiptPolicy.decide(listOf(SmsPartState(sent=true,delivered=true)),1,false)!!.state)
        assertFalse(EmergencyPolicy.validNumber("119"))
    }
}
