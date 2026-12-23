package local.redprobe

class Meter(val duration:Long,var counted:Boolean=false,var percent:Int=50) {
    var restored=counted
    var heard=0L
    var last=-1L
    var playing=false
    var position=0L
    private var rate=1f
    var loops=0
    fun total(t:Long):Long {
        if(!playing)return heard
        val remaining=((duration-position).coerceAtLeast(0)/rate).toLong()
        return heard+(t-last).coerceIn(0,remaining)
    }
    // Bound the error from session startup and loop callbacks. Never credit a seek.
    private val slack=minOf(500L,duration/100)
    private var startOffset:Long?=null
    private var skipped=false
    fun claim(t:Long,ending:Boolean=false):Boolean {
        if(counted)return false
        if(percent==100){
            val start=startOffset?:return false
            val tail=if(ending) minOf(200L,slack) else 0L
            val at=position+if(playing)((t-last).coerceAtLeast(0)*rate).toLong() else 0L
            if(skipped || start>slack || at<duration-tail || total(t)+start+tail<duration)return false
        }else if(total(t)*100<=duration*percent)return false
        counted=true
        return true
    }
    fun event(t:Long,state:Int,pos:Long,speed:Float=1f):Boolean {
        if(t<last)return false
        val predicted=position+if(playing)((t-last)*rate).toLong() else 0L
        val loop=playing && state==3 && pos in 0..350 && predicted>=duration-200 && predicted<=duration+1500 && duration>3000
        if(startOffset!=null && pos>predicted+slack)skipped=true
        val earned=claim(t,loop)
        heard=total(t)
        if(loop){
            startOffset=null
            skipped=false
            loops++
            restored=false
            heard=0
            counted=false
        }
        playing=state==3 && speed>0 && speed.isFinite() && pos in 0..duration
        if(playing && startOffset==null)startOffset=pos
        rate=speed
        last=t
        position=pos
        return earned
    }
}
