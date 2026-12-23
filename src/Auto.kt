package local.redprobe
import android.app.*
import android.content.*
import android.media.MediaMetadata as M
import android.media.session.*
import android.os.*
import android.database.sqlite.SQLiteDatabase

internal val Context.settings get()=getSharedPreferences("auto6",0)
private const val channel="likes"
private val Context.nm get()=getSystemService(NotificationManager::class.java)
internal fun Context.allowed():Boolean {
 nm.createNotificationChannel(NotificationChannel(channel,"收藏与撤销",NotificationManager.IMPORTANCE_DEFAULT))
 return nm.areNotificationsEnabled() && nm.getNotificationChannel(channel)?.importance!=0
}
private fun Context.notice(id:String,text:String,token:String?=null){
 val b=Notification.Builder(this,channel).setSmallIcon(android.R.drawable.btn_star_big_on)
    .setContentTitle(text).setAutoCancel(false)
 if(token!=null){
    val intent=Intent(this,Undo::class.java).setData(android.net.Uri.parse("redprobe://undo/"+token)).putExtra("song",id)
    val action=PendingIntent.getBroadcast(this,0,intent,PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_ONE_SHOT)
    b.addAction(Notification.Action.Builder(null as android.graphics.drawable.Icon?,"撤销并排除",action).build())
 }
 runCatching { nm.notify(id,6,b.build()) }
}
private fun Context.current()=runCatching{
 getSystemService(MediaSessionManager::class.java).getActiveSessions(ComponentName(this,Listener::class.java))
 .filter{it.packageName=="com.netease.cloudmusic"}.singleOrNull()
}.getOrNull()

private data class Sample(val ctl:MediaController,val action:PlaybackState.CustomAction,val title:String,val o:Observation)
private fun Context.sample(id:String,turn:Long):Sample? {
 val c=current()?:return null
 val m=c.metadata?:return null
 val title=m.getString(M.METADATA_KEY_TITLE)?.takeIf{it.isNotBlank()}?:return null
 val s=c.playbackState?:return null
 val star=s.customActions.singleOrNull{it.action==STAR && it.name.toString()=="like"}?:return null
 val heart=m.getRating(M.METADATA_KEY_USER_RATING)?.takeIf{it.isRated && it.ratingStyle==1}?.hasHeart()?:return null
 val now=SystemClock.elapsedRealtime()
 if(m.getString(M.METADATA_KEY_MEDIA_ID)!=id || c.metadata?.getString(M.METADATA_KEY_MEDIA_ID)!=id ||
    s.position<0 || s.state !in 2..3 || s.playbackSpeed!=1f || c.ratingType!=1 ||
    (s.state==3 && now-s.lastPositionUpdateTime !in 0..1500))return null
 if(star.icon!=if(heart)2131238554 else 2131238552)return null
 val left=m.getLong(M.METADATA_KEY_DURATION)-s.position
 return Sample(c,star,title,Observation(id,c.sessionToken.hashCode().toString(),turn,now,heart,star.icon,true,s.state,left))
}
internal fun Context.block(db:SQLiteDatabase,id:String,title:String){
 settings.edit().putString("exclude$id",title).remove("owner$id").commit()
 db.delete("pending","id=?",arrayOf(id))
 nm.cancel(id,6)
}
internal class Auto(val ctx:Context,val db:SQLiteDatabase){
 private val h=Handler(Looper.getMainLooper())
 private val p=ctx.settings
 private var generation=0L
 private var busy=false
 fun reset(){generation++;busy=false}
 fun observe(id:String,title:String,heart:Boolean?,s:PlaybackState,n:Int){
    if(!Live.listener || id.isBlank())return
    val icon=s.customActions.singleOrNull{it.action==STAR}?.icon
    if(heart==true){
        if(!p.contains("liked$id"))p.edit().putBoolean("liked$id",true).apply()
        if(icon==2131238554)db.delete("pending","id=?",arrayOf(id))
        return
    }
    if(heart==false && p.contains("liked$id")){
        if(!p.contains("exclude$id"))ctx.block(db,id,title)
        p.edit().remove("liked$id").apply()
        return
    }
    if(busy || n<ctx.rules.trigger || heart!=false || !ready(id) || !ctx.allowed())return
    val gen=generation
    val a=ctx.sample(id,gen)?:return
    if(a.o.heart!=false || a.title!=title)return
    busy=true
    h.postDelayed({
        if(gen!=generation)return@postDelayed
        busy=false
        if(!ready(id) || !ctx.allowed())return@postDelayed
        val b=ctx.sample(id,gen)?:return@postDelayed
        if(a.ctl.sessionToken!=b.ctl.sessionToken || b.title!=title ||
            reviewQueue(id,db.count(id,System.currentTimeMillis(),ctx.rules.window),false,false,a.o,b.o,SystemClock.elapsedRealtime(),ctx.rules.trigger)!=Review.CHECKED)return@postDelayed
        if(!p.edit().putString("sent$id",title).commit())return@postDelayed
        val final=ctx.sample(id,gen)
        if(final==null || final.ctl.sessionToken!=a.ctl.sessionToken || final.title!=title ||
           final.o.heart!=false || final.o.state!=b.o.state || final.o.remaining<15000){
            p.edit().remove("sent$id").apply()
            return@postDelayed
        }
        runCatching { final.ctl.transportControls.sendCustomAction(final.action,null) }.onFailure{return@postDelayed}
        var clean=true
        for(i in 1..6)h.postDelayed({
            val v=ctx.sample(id,gen)
            if(generation!=gen || v==null || v.ctl.sessionToken!=final.ctl.sessionToken ||
               v.title!=title || (i>=5 && v.o.heart!=true))clean=false
            if(i==6 && clean && !p.contains("exclude$id")){
                val token=java.util.UUID.randomUUID().toString()
                p.edit().putString("owner$id",token).putString("history$token",title).putBoolean("liked$id",true).commit()
                db.delete("pending","id=?",arrayOf(id))
                ctx.notice(id,"已喜欢 · "+title,token)
            }
        },1000L*i)
    },1500)
 }
 private fun ready(id:String):Boolean {
    if(!Live.listener || !p.getBoolean("enabled",false) || p.contains("exclude$id") ||
       p.contains("sent$id") || p.contains("liked$id") || !id.matches(Regex("[1-9][0-9]{0,23}")))return false
    return db.rawQuery("SELECT t FROM pending WHERE id=?",arrayOf(id)).use{
        it.moveToFirst() && it.getLong(0)>=p.getLong("start",Long.MAX_VALUE)
    }
 }
}
class Undo:BroadcastReceiver(){
 override fun onReceive(ctx:Context,intent:Intent){
    val id=intent.getStringExtra("song")?:return
    val p=ctx.settings
    val token=intent.data?.lastPathSegment?:return
    if(p.getString("owner$id",null)!=token)return
    val title=p.getString("history$token",null)?:return
    ctx.db().use{ctx.block(it,id,title)}
    val async=goAsync()
    val h=Handler(Looper.getMainLooper())
    val a=ctx.sample(id,0)
    fun end(ok:Boolean){
        ctx.notice(id,if(ok)"已撤销并排除 · "+title else "已排除，请在网易云手动核对红心 · "+title)
        async.finish()
    }
    h.postDelayed({
        val b=ctx.sample(id,0)
        if(a==null || b==null || a.title!=title || b.title!=title || a.ctl.sessionToken!=b.ctl.sessionToken ||
           a.o.heart!=true || b.o.heart!=true || b.o.remaining<15000 || a.o.state!=b.o.state ||
           !p.contains("exclude$id") || b.o.time-a.o.time !in 1000..2500){end(false)}
        else {
            runCatching{b.ctl.transportControls.sendCustomAction(b.action,null)}.onFailure{end(false);return@postDelayed}
            h.postDelayed({
                val v=ctx.sample(id,0)
                end(v!=null && v.ctl.sessionToken==b.ctl.sessionToken && v.o.heart==false)
            },4000)
        }
    },1200)
 }
}

internal fun Context.restoreEntry(item:Saved,direct:Boolean):String {
 if(item !in saved(settings.all))return "该记录已失效"
 if(!allowed())return "请先开启本应用通知"
 if(!direct){
    notice(item.id,"已喜欢 · "+item.title,item.token)
    return "已请求重新显示通知"
 }
 val a=sample(item.id,0)
 if(a==null || a.title!=item.title || a.o.heart!=true || a.o.state!=2 || a.o.remaining<15000)
    return "请暂停在原曲，保留至少 15 秒且确认红心已亮"
 sendBroadcast(Intent(this,Undo::class.java).setData(android.net.Uri.parse("redprobe://undo/"+item.token)).putExtra("song",item.id))
 return "正在核对，请勿切歌"
}
