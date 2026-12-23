package local.redprobe
fun main(){
    for(on in listOf(false,true))for(connected in listOf(false,true))
        for(song in listOf("","123"))for(badge in listOf("",Rules().progress(4),Rules().progress(6))){
            check(appBadge(on,connected,song,badge)==if(on && connected && song!="" && badge!="")badge else null)
        }
    check(Rules().progress(4)=="近7天  4/6\n━━━━──")
    check(Rules().progress(0)=="近7天  0/6\n──────")
    check(Rules().progress(8)=="近7天  8/6\n━━━━━━")
    for(t in listOf(1,2,3,5,6,10,999)){
        val r=Rules(30,t)
        for(n in 0..t+1){
            val lines=r.progress(n).lines()
            check(lines.size==2 && lines[0]=="近30天  $n/$t")
            check(lines[1].all{it=='━'||it=='─'} && lines[1].length==t.coerceIn(6,10))
            check(lines[1].count{it=='━'}==minOf(n,t)*lines[1].length/t)
        }
    }
    check(validDisc(0,200,1080,900,1080,3f))
    check(!validDisc(0,200,1080,270,1080,3f))
    check(!validDisc(0,0,1080,900,1080,3f))
    check(validDisc(10,200,1080,900,1080,3f))
    check(validDisc(1,200,1079,900,1080,3f))
    check(validDisc(144,200,792,900,1080,3f))
    check(!validDisc(0,200,600,900,1080,3f))
    val plan=CoverRetries()
    check(plan.next()==null)
    plan.arm()
    check(List(5){plan.next()}==listOf(180L,350L,700L,1200L,null))
    plan.arm()
    check(plan.next()==180L)
    check(!validDisc(0,200,400,900,1080,3f))
    println("Overlay badge OK")
}
