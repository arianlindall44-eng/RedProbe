package local.redprobe

data class Observation(val song:String,val session:String,val turn:Long,
    val time:Long,val heart:Boolean?,val icon:Int?,val star:Boolean,
    val state:Int,val remaining:Long)
enum class Review { WAIT, SKIP, EXCLUDE, CHECKED }
fun reviewQueue(target:String,count:Int,excluded:Boolean,attempted:Boolean,
                a:Observation,b:Observation,now:Long,threshold:Int=6):Review {
    if(excluded)return Review.EXCLUDE
    if(target.isBlank() || a.song!=target || b.song!=target ||
        a.session.isBlank() || a.session!=b.session || a.turn!=b.turn ||
        b.time-a.time !in 1000..3000 || now-b.time !in 0..500)return Review.WAIT
    if(b.heart==true && b.icon==2131238554)return Review.SKIP
    if(a.heart==true && a.icon==2131238554 && b.heart==false && b.icon==2131238552)
        return Review.EXCLUDE
    if(count<threshold || attempted || a.state!=b.state ||
       listOf(a,b).any{it.state !in 2..3 || it.remaining<15000 || !it.star ||
          it.heart!=false || it.icon!=2131238552})return Review.WAIT
    return Review.CHECKED
}
