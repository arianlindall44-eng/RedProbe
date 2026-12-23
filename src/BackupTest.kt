package local.redprobe
fun main(){
 val a=Archive(Rules(365,999,99),mapOf("4444444444" to "歌曲🎵"),listOf(Play("9999999999","测试",123)))
 val b=a.encode()
 check(Archive.read(b.inputStream())==a)
 check(runCatching{Archive.read(b.copyOf(31).inputStream())}.isFailure)
 b[5]=0
 check(runCatching{Archive.read(b.inputStream())}.isFailure)
 check(runCatching{a.copy(plays=listOf(Play("","",1))).encode()}.isFailure)
 check(runCatching{a.copy(plays=listOf(Play("1","",-1))).encode()}.isFailure)
 check(Archive(Rules(),emptyMap(),emptyList()).encode().isNotEmpty())
 println("Backup roundtrip and invalid data OK")
}
