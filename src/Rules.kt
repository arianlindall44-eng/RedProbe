package local.redprobe
data class Rules(val days:Int=7,val trigger:Int=6,val percent:Int=50){
 init { require(days in 1..365 && trigger in 1..999 && percent in 1..100) }
 val window get()=days*86400000L
 fun progress(n:Int):String{
    val width=trigger.coerceIn(6,10)
    val fill=n.coerceIn(0,trigger)*width/trigger
    return "近${days}天  $n/$trigger\n"+"━".repeat(fill)+"─".repeat(width-fill)
 }
}
