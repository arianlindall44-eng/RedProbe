package local.redprobe
fun main(){
 check(label("甲","甲","2/6",true)=="2/6")
 check(label(" A　B ","A B","1/6",true)=="1/6")
 check(label("A","B","1/6",true)=="歌曲待核对")
 check(label("","","",true)=="等待播放信息")
 check(label("A","A","1/6",false)=="通知监听未连接")
 check(label("","A","1/6",true)=="歌曲待核对")
 println("6 OK")
}
