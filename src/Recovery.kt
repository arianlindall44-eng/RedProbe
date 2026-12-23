package local.redprobe
class Recovery {
    private var tries=0
    private var next=0L
    fun check(granted:Boolean?,connected:Boolean,now:Long,rebind:()->Unit):String {
        if(granted==null)return "无法查询授权，请检查通知使用权"
        if(!granted || connected){
            tries=0
            next=0
            return if(!granted)"未授权，请开启通知使用权" else "已授权 · 通知监听已连接"
        }
        if(now>=next && tries<2){
            tries++
            next=now+5000
            runCatching { rebind() }.onFailure {return "已授权 · 重连请求失败"}
        }
        return if(tries==2 && now>=next)"已授权 · 未连接，请关闭再开启本应用的通知使用权"
            else "已授权 · 等待系统重连（第"+tries+"次）"
    }
}

class CoverRecovery {
    private var next=0L
    private var attempts=0
    private var status="检查通知监听"
    fun reset(){ attempts=0; next=0 }
    fun check(now:Long,permission:()->Boolean?,request:()->Unit):String {
        if(now<next)return status
        when(permission()){
            false -> { attempts=0; next=now+5000; status="请开启通知使用权" }
            null -> { next=now+5000; status="检查通知使用权" }
            true -> {
                if(attempts<2){
                    attempts++
                    next=now+5000
                    status=runCatching {request(); "通知监听重连中" }.getOrElse { "重连请求失败" }
                }else{
                    next=now+10000
                    status="已授权 · 未连接"
                }
            }
        }
        return status
    }
}
