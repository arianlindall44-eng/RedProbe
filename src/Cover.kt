package local.redprobe
import android.accessibilityservice.AccessibilityService
import android.app.KeyguardManager
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.os.*
import android.view.*
import android.view.accessibility.*
import android.widget.TextView

class Cover: AccessibilityService() {
    private val target="com.netease.cloudmusic"
    private val main=Handler(Looper.getMainLooper())
    private val wm by lazy { getSystemService(WindowManager::class.java) }
    private var tag:TextView?=null
    private var caption=""
    private var eventWindow=-1
    private var events=0
    private var checks=0
    private var roots=0
    private var mounts=0
    private var lastLookup="等待检查"
    private var started=""
    private val history by lazy { getSharedPreferences("cover_diagnostics",0) }
    private var previous=""
    private var saved=""
    private fun trace(){
        Live.coverTrace="连接 $started · 网易云事件 $events · 检查 $checks · 命中 $roots · 挂载 $mounts · $lastLookup"
        if(previous.isNotBlank())Live.coverTrace+=" · 上次连接 $previous"
        val state="$started / "+(if(roots>0)Live.result else lastLookup)
        if(state!=saved && (roots>0 || events>0 || checks==1)){
            saved=state
            history.edit().putString("last",state).apply()
        }
    }
    private fun refreshTree(){
        if(Build.VERSION.SDK_INT>=33)runCatching { clearCache() }
    }
    private val preferenceChange=android.content.SharedPreferences.OnSharedPreferenceChangeListener { _,key ->
        if(key=="appOverlay")restartChecks()
    }
    private val attempts=CoverRetries()
    private val reconnect=CoverRecovery()
    private fun retry():String {
        if(Live.listener){reconnect.reset();return ""}
        return reconnect.check(SystemClock.elapsedRealtime(),{granted()}){
            android.service.notification.NotificationListenerService.requestRebind(android.content.ComponentName(this, Listener::class.java))
        }
    }
    private val check=Runnable { inspect() }
    private fun hide(){
        tag?.let { runCatching { wm.removeViewImmediate(it) } }
        tag=null
    }
    // Some OS builds omit page-change events. Only look for a foreground window
    // when a music session is present, and never traverse a non-CloudMusic tree.
    private val watch=object:Runnable{
        override fun run(){
            if(!Live.access || !settings.getBoolean("appOverlay",false))return
            if(Live.listener && Live.song.isNotBlank() && tag==null &&
                !main.hasCallbacks(check) && !main.hasCallbacks(soon)){refreshTree();inspect()}
            main.postDelayed(this,2000)
        }
    }
    private fun restartChecks(){
        main.removeCallbacks(watch)
        eventWindow=-1
        events=0;checks=0;roots=0;mounts=0
        lastLookup="等待检查"
        started=android.text.format.DateFormat.format("HH:mm:ss",System.currentTimeMillis()).toString()
        previous=history.getString("last","").orEmpty()
        Live.result="尚未取得网易云窗口"
        hide()
        attempts.arm()
        inspect()
        if(settings.getBoolean("appOverlay",false))main.postDelayed(watch,2000)
    }
    override fun onInterrupt(){ main.removeCallbacks(soon); main.removeCallbacks(check); hide() }
    override fun onDestroy(){ settings.unregisterOnSharedPreferenceChangeListener(preferenceChange); Live.access=false; main.removeCallbacks(watch); onInterrupt(); super.onDestroy() }
    override fun onServiceConnected(){ settings.registerOnSharedPreferenceChangeListener(preferenceChange); Live.access=true; retry(); restartChecks() }
    override fun onAccessibilityEvent(event:AccessibilityEvent){
        if(event.packageName?.toString()!=target){ onInterrupt(); return }
        if(!settings.getBoolean("appOverlay",false))return
        events++
        eventWindow=event.windowId
        if(event.eventType==AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED)refreshTree()
        attempts.arm()
        if(event.eventType==AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED || event.eventType==AccessibilityEvent.TYPE_VIEW_CLICKED) hide()
        if(tag==null) {
            if(!main.hasCallbacks(check)) main.postDelayed(check,120)
        } else if(!main.hasCallbacks(soon)) main.postDelayed(soon,55)
    }
    private val soon=Runnable { inspect() }
    private fun inspect(){
        main.removeCallbacks(check)
        main.removeCallbacks(soon)
        if(!settings.getBoolean("appOverlay",false)){
            Live.result="应用内悬浮窗已关闭"
            return hide()
        }
        checks++
        try{ inspectWindow() }finally{ trace() }
    }
    private fun inspectWindow(){
        val area=runCatching { coverArea() }.onFailure { Live.result="读取失败 "+it.javaClass.simpleName }.getOrNull()
        if(area==null){
            hide()
            if(!main.hasCallbacks(check))attempts.next()?.let{main.postDelayed(check,it)}
            return
        }
        val dp=resources.displayMetrics.density
        val y=area.top+(8*dp).toInt()
        val x=area.left+(16*dp).toInt()
        if(tag?.let { (it.layoutParams as WindowManager.LayoutParams).let{p->p.y==y && p.x==x} }!=true){
            hide()
            val badge=TextView(this).apply {
                text=caption
                val horizontal=(12*dp).toInt()
                val vertical=(6*dp).toInt()
                setPadding(horizontal,vertical,horizontal,vertical)
                textSize=13f
                setTextColor(Color.WHITE)
                background=GradientDrawable().apply {setColor(0xCA23232A.toInt());cornerRadius=24*dp}
                importantForAccessibility=View.IMPORTANT_FOR_ACCESSIBILITY_NO
            }
            val p=WindowManager.LayoutParams(-2,-2,WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,PixelFormat.TRANSLUCENT)
            p.gravity=Gravity.TOP or Gravity.LEFT
            p.y=y
            p.x=x
            p.setFitInsetsTypes(0)
            runCatching { wm.addView(badge,p);tag=badge;mounts++ }.onFailure { Live.result="显示失败 "+it.javaClass.simpleName }
        }
        if(tag?.text!=caption)tag?.text=caption
        if(tag!=null) Live.result="封面 · "+caption.replace("\n"," ")
        if(tag!=null){attempts.arm();main.postDelayed(check,300)}
        else attempts.next()?.let{main.postDelayed(check,it)}
    }
    private fun coverArea():Rect? {
        if(!getSystemService(PowerManager::class.java).isInteractive || getSystemService(KeyguardManager::class.java).isKeyguardLocked) return null
        val visible=runCatching{windows}.getOrNull().orEmpty().filter{
            it.type!=AccessibilityWindowInfo.TYPE_ACCESSIBILITY_OVERLAY
        }
        val states=visible.map{WindowState(it.id,it.isFocused,it.isActive,
            it.type==AccessibilityWindowInfo.TYPE_APPLICATION)}
        val active=runCatching{rootInActiveWindow}.getOrNull()
        val id=foregroundId(states,active?.windowId)
        fun miss(why:String):Rect? {
            // Preserve the last real music-page check when the user returns to Probe.
            if(roots==0 && (events==0 || why!="非网易云前台" || eventWindow==id)){
                lastLookup=why
                Live.result=if(events==0)"无网易云事件 · $why" else why
            }
            return null
        }
        if(id==null)return miss(if(visible.isEmpty())"窗口列表和活动根节点为空" else "没有唯一应用焦点")
        val w=visible.firstOrNull{it.id==id}
        val direct=active?.takeIf{it.windowId==id}
        val windowRoot=if(direct?.packageName?.toString()==target)null else runCatching{w?.root}.getOrNull()
        val root=windowRoot?.takeIf{it.windowId==id && it.packageName?.toString()==target}
            ?: direct ?: windowRoot ?: return miss("无法取得前台根节点")
        if(root.windowId!=id)return miss("前台窗口切换中")
        if(root.packageName?.toString()!=target){
            if(root.packageName?.toString()==packageName)return null
            return miss(if(root.packageName==null)"根节点缺少包名" else "非网易云前台")
        }
        roots++
        lastLookup=if(root===direct)"活动根节点" else "焦点窗口"
        Live.result="正在识别网易云页面"
        fun node(id:String)=root.findAccessibilityNodeInfosByViewId(target+":id/"+id).firstOrNull { it.isVisibleToUser }
        if(listOf("lrc","lrcViewContainer","lyricLikeBtn").any { node(it)!=null }){
            Live.result="歌词页，已隐藏"
            return null
        }
        val required=listOf("playerAlbumCover","playerControlContainer","songName","playSeekBar")
        val nodes=required.associateWith{node(it)}
        val missing=nodes.filterValues{it==null}.keys
        if(missing.isNotEmpty()){
            Live.result=if(missing.size==required.size)"未进入播放页" else "缺少控件 · "+missing.joinToString()
            return null
        }
        val disk=node("disk")
        if(disk==null){Live.result="未找到唱片控件 disk";return null}
        val rect=Rect()
        disk.getBoundsInScreen(rect)
        val bounds=Rect()
        if(w!=null)w.getBoundsInScreen(bounds) else root.getBoundsInScreen(bounds)
        if(bounds.isEmpty)bounds.set(wm.currentWindowMetrics.bounds)
        if(!validDisc(rect.left-bounds.left,rect.top-bounds.top,rect.width(),rect.height(),
                bounds.width(),resources.displayMetrics.density) || rect.top>=bounds.bottom){
            Live.result="唱片区域异常 · ${rect.width()}×${rect.height()} / 窗口 ${bounds.width()}"
            return null
        }
        rect.left=bounds.left
        val pending=retry()
        val songNode=nodes.getValue("songName")!!
        val page=songNode.text?.toString()?.takeIf{it.isNotBlank()} ?: songNode.contentDescription?.toString().orEmpty()
        val reason=label(page,Live.title,Live.badge,Live.listener)
        val progress=appBadge(settings.getBoolean("appOverlay",false),Live.listener,Live.song,Live.badge)
        if(progress==null || reason!=progress){
            Live.result=pending.ifEmpty{if(page.isBlank())"页面歌名为空" else reason}
            main.postDelayed(check,600)
            return null
        }
        caption=progress
        return rect
    }
}

