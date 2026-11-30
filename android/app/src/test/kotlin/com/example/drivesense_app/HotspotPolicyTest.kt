package com.example.drivesense_app
import org.junit.Assert.*
import org.junit.Test

class HotspotPolicyTest {
    private fun hit(p:HotspotPolicy,t:Long,d:Double,s:Double?=30.0,accuracy:Double=5.0,age:Long=0,busy:Boolean=false,
        active:Boolean=true,id:String="a")=p.observe(t,accuracy,age,s,active,busy,listOf(HotspotRange(id,d)))
    @Test fun warnsInside100ButNeverOutside() {
        val p=HotspotPolicy(); assertNull(hit(p,0,101.0)); assertTrue(hit(p,1000,90.0)!!.audible)
        for(t in 2000L..600000L step 1000) assertNull(hit(p,t,80.0))
    }
    @Test fun boundaryNeedsConfirmationAndJitterDoesNotRearm() {
        val p=HotspotPolicy(); assertNull(hit(p,0,99.0)); assertNotNull(hit(p,1000,99.0))
        for(t in 2000L..100000L step 1000) assertNull(hit(p,t,if(t%2000==0L) 105.0 else 99.0))
    }
    @Test fun reentryRequiresOutsideDwellAndTwentyMinutes() {
        val p=HotspotPolicy(); hit(p,0,80.0)
        hit(p,1000,180.0); hit(p,6000,180.0); assertNull(hit(p,7000,80.0))
        hit(p,1200000,180.0); hit(p,1205000,180.0); assertTrue(hit(p,1210000,80.0)!!.audible)
    }
    @Test fun stoppedOrUnknownSpeedUsesVisualOnlyAndNoLaterCatchup() {
        for(s in listOf(0.0,null)) {
            val p=HotspotPolicy(); assertFalse(hit(p,0,80.0,s)!!.audible); assertNull(hit(p,1000,70.0,40.0))
        }
    }
    @Test fun poorStaleAndInactiveFixesDoNotConsumeEntry() {
        val p=HotspotPolicy(); assertNull(hit(p,0,80.0,accuracy=40.0)); assertNull(hit(p,1000,80.0,age=6000))
        assertNull(hit(p,2000,80.0,active=false)); assertTrue(hit(p,3000,80.0)!!.audible)
    }
    @Test fun overlappingSitesChooseEvidencePriorityOnlyOnce() {
        val p=HotspotPolicy(); val ranges=listOf(HotspotRange("a",20.0,0),HotspotRange("b",80.0,2))
        assertEquals("b",p.observe(0,5.0,0,30.0,true,false,ranges)!!.id)
        assertNull(p.observe(1000,5.0,0,30.0,true,false,ranges))
    }
    @Test fun nearbyDifferentZonesCannotSpeakEveryMinute() {
        val p=HotspotPolicy(); assertTrue(hit(p,0,80.0)!!.audible)
        assertFalse(hit(p,60000,80.0,id="b")!!.audible)
        assertTrue(hit(p,300000,80.0,id="c")!!.audible)
    }
    @Test fun criticalWarningHasPriorityAndNoDeferredSpeech() {
        val p=HotspotPolicy(); assertFalse(hit(p,0,80.0,busy=true)!!.audible); assertNull(hit(p,60000,80.0))
    }
    @Test fun movingAwayGetsVisualEntryOnly() {
        val p=HotspotPolicy(); assertNull(hit(p,0,80.0,accuracy=25.0))
        assertFalse(hit(p,1000,99.0,accuracy=5.0)!!.audible)
    }
    @Test fun nonFiniteInputsDoNotAlert() {
        assertNull(hit(HotspotPolicy(),0,Double.NaN)); assertNull(hit(HotspotPolicy(),0,80.0,accuracy=Double.NaN))
    }
}
