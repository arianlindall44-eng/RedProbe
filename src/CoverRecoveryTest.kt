package local.redprobe
fun main(){
 val r=CoverRecovery()
 var n=0
 fun test(t:Long,p:Boolean?)=r.check(t,{p}){n++}
 check(test(0,false)=="请开启通知使用权" && n==0)
 test(5000,null);check(n==0)
 for(t in 10000L..40000L step 300L)test(t,true)
 check(n==2 && test(45000,true)=="已授权 · 未连接")
 r.reset()
 test(46000,true);check(n==3)
 println("cover recovery OK")
}
