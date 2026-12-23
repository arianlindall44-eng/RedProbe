package local.redprobe
fun main(){
 val base=mapOf("owner123" to "a","historya" to "song","liked123" to true)
 val item=Saved("123","a","song")
 check(saved(base)==listOf(item))
 check(saved(base-"owner123").isEmpty())
 check(saved(base-"historya").isEmpty())
 check(saved(base+("exclude123" to "song")).isEmpty())
 check(item !in saved(base+("owner123" to "b")))
 check(saved(base+mapOf("owner456" to "c","historyc" to "song")).size==2)
 println("6 checks passed")
}
