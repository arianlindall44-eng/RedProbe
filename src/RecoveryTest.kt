package local.redprobe
fun main(){
 val r=Recovery()
 var n=0
 fun run(g:Boolean?,c:Boolean,t:Long)=r.check(g,c,t){n++}
 check(run(null,false,0).startsWith("无法"))
 check(run(false,false,0).startsWith("未授权") && n==0)
 check(run(true,false,0).contains("等待") && n==1)
 run(true,false,4000);check(n==1)
 run(true,false,6000);check(n==2)
 check(run(true,false,12000).contains("未连接") && n==2)
 check(run(true,true,14000).contains("已连接") && n==2)
 run(true,false,16000);check(n==3)
 println("recovery OK")
}
