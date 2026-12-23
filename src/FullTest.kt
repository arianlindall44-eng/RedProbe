package local.redprobe
fun main(){
    val rules=Rules(30,10,100)
    check(Archive.read(Archive(rules,emptyMap(),emptyList()).encode().inputStream()).rules==rules)
    fun start(offset:Long=0)=Meter(100000,false,100).apply{event(0,3,offset)}
    val a=start()
    check(!a.claim(99999) && a.claim(100000) && !a.claim(100001))
    val b=start()
    b.event(35000,2,35000)
    check(!b.claim(130000))
    b.event(150000,3,35000)
    check(!b.claim(214999) && b.claim(215000))
    val c=start()
    c.event(20000,3,90000)
    check(!c.claim(30000) && !c.claim(120000))
    check(!start(3000).claim(100000))
    val d=start(120)
    check(d.event(99880,3,0) && d.loops==1 && d.event(199880,3,0))
    check(start().claim(99900,true) && !start().claim(99000,true))
    check(!Meter(100000,true,100).apply{event(0,3,0)}.claim(100000))
    println("Full listen OK")
}
