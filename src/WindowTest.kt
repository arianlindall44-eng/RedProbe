package local.redprobe
fun main(){
    val player=WindowState(8,true,false,true)
    val stale=WindowState(4,false,true,true)
    val system=WindowState(12,true,false,false)
    check(foregroundId(listOf(stale,player),4)==8)
    check(foregroundId(listOf(stale,player),null)==8)
    check(foregroundId(listOf(system,stale),4)==null)
    check(foregroundId(listOf(system,player),8)==null)
    check(foregroundId(listOf(player,player.copy(id=9)),8)==null)
    check(foregroundId(emptyList(),8)==8)
    check(foregroundId(emptyList(),null)==null)
    check(foregroundId(listOf(stale),8)==8)
    check(foregroundId(listOf(stale),null)==4)
    check(foregroundId(listOf(system.copy(focused=false)),12)==null)
    println("Window focus selection OK")
}
