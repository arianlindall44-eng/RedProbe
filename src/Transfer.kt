package local.redprobe

import android.app.*
import android.content.*
import android.net.Uri
import android.widget.Toast
import java.util.concurrent.Executors

private val worker=Executors.newSingleThreadExecutor()
private const val EXPORT=82
private const val IMPORT=83
private fun Activity.tell(msg:String)=Toast.makeText(applicationContext,msg,Toast.LENGTH_LONG).show()

fun Activity.pickBackup(export:Boolean){
    if(!export && settings.getBoolean("enabled",false)){
        tell("恢复前请先关闭自动收藏");return
    }
    val i=Intent(if(export)Intent.ACTION_CREATE_DOCUMENT else Intent.ACTION_OPEN_DOCUMENT)
        .addCategory(Intent.CATEGORY_OPENABLE)
    i.type=if(export)"application/octet-stream" else "*/*"
    if(export)i.putExtra(Intent.EXTRA_TITLE,"RedProbe-${System.currentTimeMillis()}.rpb")
    startActivityForResult(i,if(export)EXPORT else IMPORT)
}

private fun Context.snapshot():Archive {
    val ex=settings.all.filterKeys{it.startsWith("exclude")}.mapKeys{it.key.removePrefix("exclude")}.mapValues{it.value.toString()}
    val plays=mutableListOf<Play>()
    db().use{db->
        db.rawQuery("SELECT id,title,t FROM plays ORDER BY rowid LIMIT 200001",null).use{
            while(it.moveToNext())plays.add(Play(it.getString(0),it.getString(1)?:"",it.getLong(2)))
        }
    }
    return Archive(rules,ex,plays)
}

private fun Context.merge(a:Archive):Int {
    val prefs=settings
    check(!prefs.getBoolean("enabled",false))
    val e=prefs.edit().putInt("days",a.rules.days).putInt("trigger",a.rules.trigger)
        .putInt("percent",a.rules.percent).putLong("revision",System.currentTimeMillis())
    for((id,title) in a.excluded){
        if(!prefs.contains("exclude$id"))e.putString("exclude$id",title)
        e.remove("owner$id")
    }
    check(e.commit())
    var added=0
    db().use{db->
        db.beginTransaction()
        try{
            for(id in a.excluded.keys)db.delete("pending","id=?",arrayOf(id))
            db.compileStatement("INSERT INTO plays(id,title,t) SELECT ?,?,? WHERE NOT EXISTS (SELECT 1 FROM plays WHERE id=? AND t=?)").use{s->
                for(p in a.plays){
                    s.bindString(1,p.id);s.bindString(2,p.title);s.bindLong(3,p.time)
                    s.bindString(4,p.id);s.bindLong(5,p.time)
                    added+=s.executeUpdateDelete()
                }
            }
            db.setTransactionSuccessful()
        }finally{db.endTransaction()}
    }
    return added
}

fun Activity.backupResult(code:Int,uri:Uri){
    if(code!=EXPORT && code!=IMPORT)return
    if(uri.scheme!="content"){tell("请选择文档文件");return}
    val app=applicationContext
    fun job(error:String,work:()->Unit){
        worker.execute{
            try{work()}catch(_:Exception){runOnUiThread{tell(error)}}
        }
    }
    if(code==EXPORT){
        job("备份失败，请检查空间、文件权限和数据大小"){
            val a=app.snapshot()
            val bytes=a.encode()
            requireNotNull(app.contentResolver.openOutputStream(uri,"wt")).use{it.write(bytes)}
            runOnUiThread{tell("已备份 ${a.plays.size} 条播放和 ${a.excluded.size} 首排除歌曲")}
        }
    }else job("无法读取备份，请选择完整的 .rpb 文件"){
        val a=requireNotNull(app.contentResolver.openInputStream(uri)).use{Archive.read(it)}
        runOnUiThread{
            if(isFinishing || isDestroyed)return@runOnUiThread
            AlertDialog.Builder(this).setTitle("合并备份？")
                .setMessage("播放记录 ${a.plays.size} 条，排除名单 ${a.excluded.size} 首。保留本机记录并去重。规则将改为 ${a.rules.days} 天 / ${a.rules.trigger} 次 / ${a.rules.percent}%。自动收藏保持关闭，不恢复待处理任务。")
                .setNegativeButton("取消",null)
                .setPositiveButton("合并"){_,_->
                    job("合并未完成，规则或排除名单可能已更新，请关闭自动收藏后重试"){
                        val n=app.merge(a)
                        runOnUiThread{tell("恢复完成，新增 $n 条播放记录")}
                    }
                }.show()
        }
    }
}
