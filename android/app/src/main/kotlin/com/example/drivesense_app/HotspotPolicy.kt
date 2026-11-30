package com.example.drivesense_app

/** Visit-based alerts. All times are monotonic milliseconds; no timer repeats an alert. */
data class HotspotRange(val id:String,val distance:Double,val priority:Int=0)
data class HotspotEntry(val id:String,val audible:Boolean)
class HotspotPolicy {
    private data class Visit(var inside:Boolean=false,var samples:Int=0,var outsideAt:Long?=null,
        var lastDistance:Double?=null,var alertedAt:Long?=null)
    private val visits=mutableMapOf<String,Visit>()
    private var lastSpeech:Long?=null
    fun observe(time:Long,accuracy:Double,age:Long,speedKmh:Double?,active:Boolean,
        busy:Boolean,ranges:List<HotspotRange>):HotspotEntry? {
        if(!active || !accuracy.isFinite() || accuracy !in 0.0..25.0 || age !in 0L..5000L) return null
        val entries=mutableListOf<Pair<HotspotRange,Boolean>>()
        for(range in ranges) {
            if(!range.distance.isFinite() || range.distance<0) continue
            val visit=visits.getOrPut(range.id) { Visit() }
            val previous=visit.lastDistance
            visit.lastDistance=range.distance
            if(range.distance>150+accuracy) {
                visit.samples=0
                if(visit.outsideAt==null) visit.outsideAt=time
                if(time-visit.outsideAt!!>=5000) visit.inside=false
                continue
            }
            visit.outsideAt=null
            if(range.distance>100) { visit.samples=0; continue }
            visit.samples++
            if(visit.inside || (range.distance+accuracy>100 && visit.samples<2)) continue
            visit.inside=true
            val eligible=visit.alertedAt==null || time-visit.alertedAt!!>=20*60_000L
            // Consume this visit even if stopped, another warning has priority, or an adjacent zone wins.
            visit.alertedAt=time
            if(eligible) {
                val away=previous!=null && range.distance-previous>maxOf(10.0,accuracy)
                entries.add(range to (!away && speedKmh!=null && speedKmh.isFinite() && speedKmh>=5.0))
            }
        }
        val chosen=entries.sortedWith(compareByDescending<Pair<HotspotRange,Boolean>> { it.first.priority }
            .thenBy { it.first.distance }.thenBy { it.first.id }).firstOrNull() ?: return null
        val audible=chosen.second && !busy && (lastSpeech==null || time-lastSpeech!!>=5*60_000L)
        if(audible) lastSpeech=time
        return HotspotEntry(chosen.first.id,audible)
    }
}
