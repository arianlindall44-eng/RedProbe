package local.redprobe
fun main(){
 var ok=0
 for(p in listOf(true,false))for(h in listOf(true,false,null))for(i in listOf(2131238552,2131238554,null))for(n in listOf("like","收藏",null))for(t in 0..1)
   if(canTestStar(p,h,i,n,t))ok++
 check(ok==1 && canTestStar(true,false,2131238552,"like",1))
 println("108 combinations checked")
}
