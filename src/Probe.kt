package local.redprobe

import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.PlaybackState
import android.app.Activity
import android.content.*
import android.view.WindowInsets
import android.media.session.MediaSessionManager
import android.os.*
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.widget.*
import android.database.sqlite.SQLiteDatabase
import android.media.MediaMetadata as M

internal val Context.rules:Rules get()=Rules(settings.getInt("days",7),settings.getInt("trigger",6),settings.getInt("percent",50))
internal fun Context.db()=openOrCreateDatabase("stats.db",0,null).apply {
 execSQL("CREATE TABLE IF NOT EXISTS plays(id TEXT,title TEXT,t INTEGER)")
 execSQL("CREATE INDEX IF NOT EXISTS bySong ON plays(id,t)")
 execSQL("CREATE TABLE IF NOT EXISTS pending(id TEXT PRIMARY KEY,t INTEGER)")
 execSQL("CREATE TABLE IF NOT EXISTS latch(id TEXT,done INTEGER)")
}
internal fun SQLiteDatabase.count(id:String,now:Long,window:Long)=rawQuery("SELECT count(*) FROM plays WHERE id=? AND t>? AND t<=?",arrayOf(id,(now-window).toString(),now.toString())).use{it.moveToFirst();it.getInt(0)}
internal fun Context.granted():Boolean?=runCatching {
 getSystemService(android.app.NotificationManager::class.java)
    .isNotificationListenerAccessGranted(ComponentName(this,Listener::class.java))
}.getOrNull()
object Live {
 var song=""
 var artist=""
 var heard=0L
 var duration=0L
 var playing=false
 var counted=false
 var n=0
 var liked:Boolean?=null
 var access=false
 var listener=false
 var result="尚未识别封面"
 var coverTrace=""
 var title=""
 var badge=""
 var info="等待网易云播放"
}
class Listener:NotificationListenerService(){
 private val h=Handler(Looper.getMainLooper())
 private val manager by lazy { getSystemService(MediaSessionManager::class.java) }
 private val component by lazy { ComponentName(this,Listener::class.java) }
 private val store by lazy { db() }
 private var c:MediaController?=null
 private var meter:Meter?=null
 private var id=""
 private var title=""
 private var heart:Boolean?=null
 private var floor=0L
 private val auto by lazy { Auto(this,store) }
 private val tick=Runnable { refresh() }
 private val cb=object:MediaController.Callback(){
    override fun onSessionDestroyed(){ bind(null) }
    override fun onMetadataChanged(m:M?){ refresh() }
    override fun onPlaybackStateChanged(s:PlaybackState?){
        val current=c ?: return
        if(current.metadata?.getString(M.METADATA_KEY_MEDIA_ID)==id && s!=null && s.lastPositionUpdateTime>=floor)
            feed(s)
        refresh()
    }
 }
 private val changes=MediaSessionManager.OnActiveSessionsChangedListener { list ->
    bind(list?.filter{it.packageName=="com.netease.cloudmusic"}?.singleOrNull())
 }
 private val ruleChange=SharedPreferences.OnSharedPreferenceChangeListener { _,key ->
    if(key=="revision" && Live.listener)refresh()
 }
 override fun onListenerConnected(){
    settings.registerOnSharedPreferenceChangeListener(ruleChange)
    Live.listener=true
    Live.info="等待网易云播放"
    runCatching {
        manager.addOnActiveSessionsChangedListener(changes,component,h)
        changes.onActiveSessionsChanged(manager.getActiveSessions(component))
    }.onFailure { Live.info="媒体会话读取失败，请检查通知使用权" }
 }
 override fun onListenerDisconnected(){
    Live.listener=false
    manager.removeOnActiveSessionsChangedListener(changes)
    bind(null)
    Live.info="通知监听已断开"
    runCatching { if(granted()==true) requestRebind(component) }
 }
 override fun onDestroy(){
    settings.unregisterOnSharedPreferenceChangeListener(ruleChange)
    Live.listener=false
    manager.removeOnActiveSessionsChangedListener(changes)
    bind(null)
    super.onDestroy()
 }
 private fun clear(){
    auto.reset()
    h.removeCallbacks(tick)
    Live.title="";Live.badge="";Live.info="等待有效的网易云歌曲信息"
    Live.song="";Live.playing=false
    meter=null;id=""
 }
 private fun bind(next:MediaController?){
    if(next!=null && next.sessionToken==c?.sessionToken)return
    c?.unregisterCallback(cb)
    clear()
    c=next
    next?.registerCallback(cb,h)
    refresh()
 }
 private fun save(add:Boolean,at:Long){
    store.beginTransaction()
    try {
        store.execSQL("DELETE FROM latch")
        store.execSQL("INSERT INTO latch VALUES(?,?)",arrayOf(id,if(meter?.counted==true) 1 else 0))
        if(add){
            store.execSQL("INSERT INTO plays VALUES(?,?,?)",arrayOf(id,title,at))
            if(!settings.contains("exclude$id") && heart!=true && store.count(id,at,rules.window)>=rules.trigger)
                store.execSQL("INSERT OR IGNORE INTO pending VALUES(?,?)",arrayOf(id,at))
        }
        store.setTransactionSuccessful()
    } finally { store.endTransaction() }
 }
 private fun feed(s:PlaybackState){
    val a=meter?:return
    val t=s.lastPositionUpdateTime
    if(t<=a.last || t>SystemClock.elapsedRealtime())return
    val before=a.loops
    val add=a.event(t,s.state,s.position,s.playbackSpeed)
    if(a.loops!=before)a.percent=rules.percent
    if(add || a.loops!=before)save(add,System.currentTimeMillis()-(SystemClock.elapsedRealtime()-t))
 }
 private fun refresh(){
    h.removeCallbacks(tick)
    val ctl=c?:return
    val m=ctl.metadata
    val key=m?.getString(M.METADATA_KEY_MEDIA_ID)
    val duration=m?.getLong(M.METADATA_KEY_DURATION)?:0L
    val s=ctl.playbackState
    if(m==null || key.isNullOrBlank() || duration<=0 || s==null){clear();return}
    val now=SystemClock.elapsedRealtime()
    val wall=System.currentTimeMillis()
    val changed=key!=id || meter?.duration!=duration
    if(changed){
        auto.reset()
        val switching=id.isNotEmpty() && key!=id
        // A metadata change may precede the next poll. Finish the outgoing song first.
        val old=meter
        if(switching && old!=null && old.percent==100 && old.playing){
            val end=if(s.lastPositionUpdateTime in (old.last+1)..now && s.position in 0..500)
                s.lastPositionUpdateTime else now
            if(old.claim(end,true))save(true,wall-(now-end))
        }
        id=key
        val done=store.rawQuery("SELECT done FROM latch WHERE id=?",arrayOf(id)).use{it.moveToFirst() && it.getInt(0)==1}
        meter=Meter(duration,done,rules.percent)
        floor=now
        save(false,wall)
        if(!switching || s.lastPositionUpdateTime>=now-500){
            val p=if(s.state==3) s.position+((now-s.lastPositionUpdateTime).coerceAtLeast(0)*s.playbackSpeed).toLong() else s.position
            meter!!.event(now,s.state,if(s.position<0)-1 else p,s.playbackSpeed)
        } else floor=now-500
    }
    title=m.getString(M.METADATA_KEY_TITLE)?:key
    heart=m.getRating(M.METADATA_KEY_USER_RATING)?.takeIf{it.isRated && it.ratingStyle==1}?.hasHeart()

    if(s.lastPositionUpdateTime>=floor)feed(s)
    val a=meter!!
    if(a.claim(now))save(true,wall)
    val n=store.count(id,wall,rules.window)
    auto.observe(id,title,heart,s,n)
    Live.title=title
    Live.song=id;Live.artist=m.getString(M.METADATA_KEY_ARTIST).orEmpty();Live.heard=a.total(now); Live.duration=duration; Live.counted=a.counted; Live.playing=a.playing; Live.n=n; Live.liked=heart
    Live.badge=rules.progress(n)
    Live.info=title+"  ·  "+id+"\n"+(if(a.playing)"正在播放" else "暂停或等待")+(if(a.restored)"   重连后 " else "   本轮 ")+a.total(now)/1000+" / "+duration/1000+" 秒"+(if(a.restored)"\n沿用上次计数，未重复增加" else if(a.counted)"  已计入" else "")+"\n近 ${rules.days} 天有效播放  "+n+" 次"
    if(a.playing)h.postDelayed(tick,3000)
 }
}
class Probe:Activity(){
 private val h=Handler(Looper.getMainLooper())
 private lateinit var web:android.webkit.WebView
 private val store by lazy { db() }
 private var recovery=Recovery()
 private var active=false
 private var prev=""
 private val poll=object:Runnable{
   override fun run(){
     if(!active)return
     render()
     h.postDelayed(this,2000)
   }
 }
 private fun render(){
    val t=System.currentTimeMillis()
    val r=rules
    val grant=granted()
    val message=recovery.check(grant,Live.listener,SystemClock.elapsedRealtime()){
        NotificationListenerService.requestRebind(ComponentName(this,Listener::class.java))
    }
    val data=org.json.JSONObject()
    fun put(k:String,v:Any){data.put(k,v)}
    val all=settings.all
    put("listen",Live.listener && grant==true);put("message",message)
    put("coverTrace",Live.coverTrace)
    put("appOverlay",all["appOverlay"]==true)
    put("access",Live.access);put("notice",allowed());put("enabled",all["enabled"]==true)
    put("days",r.days);put("trigger",r.trigger);put("percent",r.percent)
    put("id",Live.song);put("title",Live.title);put("artist",Live.artist);put("n",Live.n)
    put("playing",Live.playing);put("counted",Live.counted);put("liked",Live.liked==true)
    put("seconds",Live.heard/1000);put("duration",Live.duration/1000);put("check",when{
        all["appOverlay"]!=true -> "应用内悬浮窗已关闭"
        !Live.access -> "无障碍服务未连接，请检查系统设置"
        !Live.listener -> "通知监听未连接"
        Live.song.isBlank() -> "未取得网易云播放信息"
        else -> Live.result
    })
    put("saved",org.json.JSONArray(saved(all).map{ listOf(it.id,it.title,it.token) }))
    for((key,prefix) in listOf("excluded" to "exclude","uncertain" to "sent")){
        put(key,org.json.JSONArray(all.filterKeys{it.startsWith(prefix)}.mapNotNull{(k,v)->
            val id=k.drop(prefix.length)
            if(prefix=="sent" && (all.containsKey("owner$id") || all.containsKey("exclude$id")))null else listOf(id,v.toString())
        }))
    }
    val rows=org.json.JSONArray()
    store.rawQuery("SELECT id,title,count(*),max(t) FROM plays WHERE t>? AND t<=? GROUP BY id ORDER BY max(t) DESC LIMIT 200",arrayOf((t-r.window).toString(),t.toString())).use{
        while(it.moveToNext())rows.put(org.json.JSONArray().put(it.getString(0)).put(it.getString(1)).put(it.getInt(2)).put(it.getLong(3)))
    }
    put("songs",rows)
    val recent=org.json.JSONArray()
    store.rawQuery("SELECT id,title,t FROM plays ORDER BY t DESC LIMIT 30",null).use{
        while(it.moveToNext())recent.put(org.json.JSONArray().put(it.getString(0)).put(it.getString(1)).put(it.getLong(2)))
    }
    put("recent",recent)
    val json=data.toString()
    if(prev!=json){prev=json;web.evaluateJavascript("window.update&&window.update("+json+")",null)}
 }
 inner class Bridge {
    @android.webkit.JavascriptInterface fun send(command:String){
        runOnUiThread{
            if(!active || isDestroyed)return@runOnUiThread
            runCatching{
                val a=org.json.JSONObject(command)
                val id=a.optString("id")
                when(a.getString("op")){
                    "ready" -> prev=""
                    "rules" -> {
                        val r=Rules(a.getInt("days"),a.getInt("trigger"),a.getInt("percent"))
                        settings.edit().putInt("days",r.days).putInt("trigger",r.trigger).putInt("percent",r.percent).putLong("revision",System.currentTimeMillis()).apply()
                    }
                    "notice" -> {
                        if(Build.VERSION.SDK_INT>=33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=0 && !settings.contains("asked")){
                            settings.edit().putBoolean("asked",true).apply()
                            requestPermissions(arrayOf("android.permission.POST_NOTIFICATIONS"),60)
                        }else startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE,packageName))
                    }
                    "overlay" -> settings.edit().putBoolean("appOverlay",a.getBoolean("on")).apply()
                    "backup" -> pickBackup(true)
                    "import" -> pickBackup(false)
                    "listen" -> startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                    "access" -> startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                    "auto" -> {
                        val on=a.getBoolean("on")
                        if(!on || allowed()){
                            val e=settings.edit().putBoolean("enabled",on)
                            if(on && !settings.contains("start"))e.putLong("start",System.currentTimeMillis())
                            e.apply()
                        }
                    }
                    "release" -> if(settings.contains("exclude$id"))
                        settings.edit().remove("exclude$id").remove("sent$id").remove("liked$id").apply()
                    "undo","restore" -> saved(settings.all).singleOrNull{it.id==id && it.token==a.optString("token")}?.let{
                        Toast.makeText(this@Probe,restoreEntry(it,a.getString("op")=="undo"),Toast.LENGTH_LONG).show()
                    }
                    "exit" -> moveTaskToBack(true)
                }
                render()
            }.onFailure{Toast.makeText(this@Probe,"操作未完成，请检查系统设置",0).show()}
        }
    }
 }
 override fun onCreate(b:Bundle?){
    super.onCreate(b)
    val box=FrameLayout(this)
    val night=resources.configuration.isNightModeActive
    box.setBackgroundColor(if(night)0xff21181b.toInt() else 0xfffff3f1.toInt())
    box.setOnApplyWindowInsetsListener{v,i->
        val x=i.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout() or WindowInsets.Type.ime())
        v.setPadding(x.left,x.top,x.right,x.bottom);WindowInsets.CONSUMED
    }
    web=android.webkit.WebView(this)
    web.setBackgroundColor(android.graphics.Color.TRANSPARENT)
    web.settings.apply{
        allowFileAccess=false;allowContentAccess=false;blockNetworkLoads=true
        javaScriptEnabled=true
    }
    web.webViewClient=object:android.webkit.WebViewClient(){
        override fun shouldOverrideUrlLoading(v:android.webkit.WebView,r:android.webkit.WebResourceRequest)=true
        override fun onPageFinished(v:android.webkit.WebView,u:String){prev="";if(active)render()}
    }
    web.addJavascriptInterface(Bridge(),"Red")
    box.addView(web);setContentView(box)
    // PhoneWindow needs the decor installed by setContentView before accessing insets.
    window.insetsController?.setSystemBarsAppearance(if(night)0 else 24,24)
    web.loadDataWithBaseURL("https://local.invalid/",assets.open("index.html").bufferedReader().use{it.readText()},"text/html","UTF-8",null)
 }
 override fun onActivityResult(requestCode:Int,resultCode:Int,data:Intent?){
    super.onActivityResult(requestCode,resultCode,data)
    if(resultCode==RESULT_OK)data?.data?.let{backupResult(requestCode,it)}
 }
 override fun onResume(){super.onResume();active=true;prev="";recovery=Recovery();poll.run()}
 override fun onPause(){active=false;h.removeCallbacks(poll);super.onPause()}
 @Deprecated("Back") override fun onBackPressed(){web.evaluateJavascript("window.backPage&&window.backPage()",null)}
 override fun onDestroy(){web.removeJavascriptInterface("Red");web.destroy();store.close();super.onDestroy()}
}
