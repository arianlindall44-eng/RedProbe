package local.redprobe
fun main(){
 check(Rules().window==604800000L && Rules(365).window==31536000000L)
 for(p in 1..99){
   val m=Meter(100000,false,p)
   m.event(0,3,0)
   check(!m.claim(p*1000L) && m.claim(p*1000L+1) && !m.claim(p*1000L+2))
 }
 val a=Observation("123","abc",1,1000,false,2131238552,true,3,60000)
 for(n in listOf(1,2,6,12,999)){
   val r=Rules(2,n,30)
   check("/$n" in r.progress(n-1) && r.progress(n).startsWith("近2天  $n/$n"))
   fun test(count:Int)=reviewQueue("123",count,false,false,a,a.copy(time=2500),2600,n)
   check(test(n-1)==Review.WAIT && test(n)==Review.CHECKED)
 }
 check(runCatching{Rules(0)}.isFailure && runCatching{Rules(1,0)}.isFailure && runCatching{Rules(1,1,101)}.isFailure)
 println("Rules OK")
}
