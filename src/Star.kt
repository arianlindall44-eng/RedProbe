package local.redprobe
const val STAR="com.netease.cloudmusic.STAR"
fun canTestStar(paused:Boolean,heart:Boolean?,icon:Int?,name:String?,type:Int)=
    paused && heart==false && icon==2131238552 && name=="like" && type==1
