package local.redprobe
fun main(){
 val a=Observation("1111111111","session",1,1000,false,2131238552,true,3,60000)
 val b=a.copy(time=2500)
 fun test(y:Observation=b,x:Observation=a,n:Int=6,block:Boolean=false,attempt:Boolean=false,t:Long=2600)=reviewQueue(a.song,n,block,attempt,x,y,t)
 check(test()==Review.CHECKED)
 check(test(n=5)==Review.WAIT)
 check(test(block=true)==Review.EXCLUDE)
 check(test(attempt=true)==Review.WAIT)
 check(test(t=68750)==Review.WAIT)
 val liked=b.copy(heart=true,icon=2131238554)
 check(test(liked)==Review.SKIP)
 check(test(x=liked.copy(time=1000))==Review.EXCLUDE)
 for(y in listOf(b.copy(song="other"),b.copy(session="new"),b.copy(turn=3),b.copy(time=1001),
    b.copy(heart=null),b.copy(heart=true),b.copy(icon=2131238554),b.copy(star=false),
    b.copy(state=6),b.copy(remaining=1000)))check(test(y)==Review.WAIT)
 println("17 checks passed")
}
