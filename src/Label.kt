package local.redprobe

private fun normalize(value:String)=java.text.Normalizer.normalize(value,java.text.Normalizer.Form.NFC)
    .replace(Regex("[\\s\\p{Z}\\u200B\\uFEFF]+")," ").trim()

fun label(page:String,session:String,stats:String,connected:Boolean):String {
    if(!connected)return "通知监听未连接"
    if(stats.isBlank())return "等待播放信息"
    val a=normalize(page)
    if(a.isBlank() || a!=normalize(session))return "歌曲待核对"
    return stats
}

fun appBadge(enabled:Boolean,connected:Boolean,song:String,badge:String):String? =
    badge.takeIf{enabled && connected && song.isNotBlank() && it.isNotBlank()}

// Bounds are relative to the active music window, not the physical display.
fun validDisc(left:Int,top:Int,width:Int,height:Int,screenWidth:Int,density:Float):Boolean =
    screenWidth>0 && top>0 && height>90*density && width>=screenWidth*0.50f &&
        left>=-screenWidth*0.02f && left+width<=screenWidth*1.02f &&
        kotlin.math.abs(left+width/2-screenWidth/2)<=screenWidth*0.12f

class CoverRetries {
    private var left=0
    fun arm(){left=4}
    fun next():Long?=when(left){
        0 -> null
        else -> longArrayOf(1200,700,350,180)[--left]
    }
}

// A focused application outranks a stale active window on a transition.
// Reject ambiguous focus and system panels. Only the selected tree is inspected.
data class WindowState(val id:Int,val focused:Boolean,val active:Boolean,val application:Boolean)
fun foregroundId(windows:List<WindowState>,activeRootId:Int?):Int? {
    val focused=windows.filter{it.focused}
    if(focused.isNotEmpty())return focused.singleOrNull()?.takeIf{it.application}?.id
    if(activeRootId!=null){
        val owner=windows.firstOrNull{it.id==activeRootId}
        if(owner!=null && !owner.application)return null
        return activeRootId
    }
    return windows.singleOrNull{it.active && it.application}?.id
}
