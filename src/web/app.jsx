import React,{useState,useEffect} from 'react'
import {createRoot} from 'react-dom/client'
import {MotionConfig,motion} from 'motion/react'
import {PanelsTopLeft,Download,Upload,Activity,AudioLines,Bell,ChevronRight,Clock3,Disc3,Heart,HeartOff,History,Headphones,Layers,ListMusic,LockKeyhole,Minus,Plus,Radio,Settings,Settings2,SlidersHorizontal} from 'lucide-react'
import {Sheet,Switch} from './ui'
const send=(op,args={})=>window.Red.send(JSON.stringify({op,...args}))
const pad=t=>String(t).padStart(2,'0')
const clock=t=>Math.floor(t/60)+':'+pad(t%60)
function date(t){const d=new Date(t);return (d.getMonth()+1)+'月'+d.getDate()+'日 '+[d.getHours(),d.getMinutes(),d.getSeconds()].map(pad).join(':')}
function Empty({text}){return <p className="empty">{text}</p>}
function Row({icon:Icon,name,note,end,go}){
 return <button className="row" onClick={go}><Icon size={19}/><span>{name}{note&&<small>{note}</small>}</span><small>{end}</small><ChevronRight size={16}/></button>
}
const groups=[
 ['days','滚动统计周期','天',365,[1,3,7,30],'自定义天数'],
 ['trigger','触发收藏次数','次',999,[2,3,5,10],'自定义次数'],
 ['percent','有效播放比例','%',99,[50,75,100],'自定义比例']
]
function Edit({d,close}){
 const init=source=>Object.fromEntries(groups.map(([key,,,,choices])=>[key,{value:source[key],custom:!choices.includes(source[key])}]))
 const [form,set]=useState(()=>init(d))
 const valid=groups.every(([k,,,max])=>!form[k].custom||(+form[k].value>=1&&+form[k].value<=max))
 const full=!form.percent.custom&&form.percent.value===100
 const save=()=>{send('rules',Object.fromEntries(groups.map(([k])=>[k,+form[k].value])));close()}
 return <>
 {groups.map(([key,name,u,max,choices,customName])=>{
   const {value,custom}=form[key]
   const choose=(value,custom=false)=>set({...form,[key]:{value,custom}})
   return <div key={key} role="group" aria-label={name} className="options">
    <strong>{name}</strong>
    <div className="chips">{choices.map(n=><button key={n} aria-pressed={!custom&&value===n} onClick={()=>choose(n)}>{n===100?'一整次':n+u}</button>)}
    <button aria-label={customName} aria-pressed={custom} onClick={()=>choose(value>max?'':value,true)}>自定义</button></div>
    {custom&&<div className="field"><span>{customName}<small>1 – {max} {u}</small></span>
    <button aria-label={'减少'+name} disabled={+value<=1} onClick={()=>choose(+value-1,true)}><Minus size={17}/></button>
    <input aria-label={name} inputMode="numeric" value={value} onFocus={e=>e.target.select()} onChange={e=>{if(/^\d{0,3}$/.test(e.target.value))choose(e.target.value,true)}}/>
    <button aria-label={'增加'+name} disabled={+value>=max} onClick={()=>choose(+value+1,true)}><Plus size={17}/></button></div>}
   </div>
 })}
 <p className="ruleNote">{!valid?'请在标注范围内填写自定义数值。':full?'从头听到曲尾计一次，暂停不计时，快进跳过不算完整播放。':'单轮实际播放超过 '+(+form.percent.value)+'% 计一次，暂停和跳过的时间不计。'}<br/>周期和次数立即生效，可能触发已有任务。比例从下一轮生效，历史记录保留。</p>
 <div className="pair"><button className="soft" onClick={()=>set(init({days:7,trigger:6,percent:50}))}>恢复默认</button>
 <button className="primary" disabled={!valid} onClick={save}>保存规则</button></div></>
}
function App({d}){
 const [page,nav]=useState(0),[popup,show]=useState(null),[tab,choose]=useState(0),[mode,sort]=useState(0)
 const go=i=>{nav(i);window.scrollTo(0,0)}
 const close=()=>show(null),open=(type,x)=>show({type,x}),type=popup?.type,x=popup?.x
 useEffect(()=>{window.backPage=()=>popup?close():page?go(0):send('exit')})
 const active=d.id&&d.listen,blocked=d.excluded.some(s=>s[0]===d.id)
 const library=i=>{choose(i);go(1)}
 const data=[d.saved,d.excluded,d.recent][tab]
 const ready=d.listen&&(!d.enabled||d.notice)
 const items=mode?[...d.songs].sort((a,b)=>b[2]-a[2]):d.songs
 const labels=['听歌','记录','设置']
 return <MotionConfig reducedMotion="user"><main>
 <motion.section key={page} initial={{opacity:0,y:7}} animate={{opacity:1,y:0}} transition={{duration:.21}}>
 {page===0?<><header><h1><span className="brand"><AudioLines size={21}/></span>红心助手</h1><button className="signal" onClick={()=>go(2)}><i className={ready?'ok':''}/>{ready?'监听中':'检查权限'}<ChevronRight size={14}/></button></header>
 <div className="hero">
 <div className="vinyl"><div className="label"><Heart fill="white" strokeWidth={0} size={29}/></div></div>
 <div className="heroInfo"><div className="kicker"><AudioLines size={16}/>{active?(d.playing?'正在播放':'暂停或等待'):'等待播放'}</div>
 <h2>{active?d.title:'还没有歌曲'}</h2><p>{active?d.artist||'网易云音乐':'打开网易云音乐听歌'}</p>
 <div className="bar"><motion.div animate={{scaleX:active?Math.min(1,d.seconds/Math.max(d.duration,1)):0}}/></div>
 <div className="time"><span>本轮 {clock(active?d.seconds:0)}</span><span>{active?clock(d.duration):'--:--'}</span></div></div>
 <div className="heroFoot"><span>近 {d.days} 天 · {active?d.n:0} 次有效播放</span><b>{active&&(blocked?'已排除':d.liked?<><Heart size={14} fill="currentColor"/>已喜欢</>:d.counted?'本轮已计入':'本轮未计入')}</b></div>
 </div>
 <div className="panel rules"><div className="switchLine"><Heart className="accent" size={20} fill="currentColor"/><strong>自动收藏</strong><Switch aria-label="自动收藏" checked={d.enabled} onCheckedChange={()=>open('auto')}/></div>
 <button className="summary" onClick={()=>open('rules')}>{[[d.days,'天','统计周期'],[d.trigger,'次','收藏门槛'],[d.percent===100?'整曲':d.percent,d.percent===100?'':'%','有效播放']].map(([v,u,l])=><div key={l}><b>{v}</b> {u}<small>{l}</small></div>)}<ChevronRight size={18}/></button></div>
 <header className="sub"><h3>近 {d.days} 天常听</h3><button onClick={()=>sort(+!mode)}><SlidersHorizontal size={15}/>{mode?'按次数':'按最近'}</button></header>
 <div className="panel songs">{items.length?items.map(([id,t,n,time],i)=><button key={id} className="song" onClick={()=>open('song',[id,t,n,time])}><span className={'tile t'+i%4}>{id===d.id?<AudioLines/>:<Disc3/>}</span><span>{t}<small>{date(time)}</small></span><b>{n} 次</b></button>):<Empty text="听完一首歌的有效时长后，记录会出现在这里"/>}</div>
 </>:page===1?<><header><h1>我的记录</h1><History/></header>
 <div className="tabs">{['自动收藏','已排除','播放时间'].map((v,i)=><button key={i} className={tab===i?'sel':''} onClick={()=>choose(i)}>{v}{tab===i&&<motion.i layoutId="tab"/>}</button>)}</div>
 <p>{['可撤销的收藏，点击歌曲可恢复通知','排除的歌曲不会自动收藏，点击可解除','本机最近 30 次有效播放'][tab]}</p>
 <div className="panel">{data.length?data.map((row,i)=><Row key={i} icon={[Heart,HeartOff,Clock3][tab]} name={row[1]} note={tab===2?date(row[2]):'ID '+row[0]} go={()=>open(['undo','release','detail'][tab],row)}/>):<Empty text={['暂无可撤销的收藏','暂无排除的歌曲','暂无有效播放'][tab]}/>}</div>
 {tab===0&&d.uncertain.length>0&&<><h3>待核对 · 不自动重试</h3>{d.uncertain.map(([id,t])=><p key={id}>{t} · {id}</p>)}</>}</>:<><header><h1>设置</h1><Settings2/></header>
 <h4>播放与收藏</h4><div className="panel"><Row icon={SlidersHorizontal} name="播放与收藏规则" end={d.days+'天 / '+d.trigger+'次 / '+(d.percent===100?'一整次':d.percent+'%')} go={()=>open('rules')}/><Row icon={Heart} name="自动收藏" end={d.enabled?'已开启':'已关闭'} go={()=>open('auto')}/><Row icon={HeartOff} name="排除名单" end={d.excluded.length+' 首'} go={()=>library(1)}/></div>
 <h4>权限与服务</h4><div className="panel"><Row icon={Radio} name="通知使用权" note={d.message} go={()=>send('listen')}/><Row icon={Layers} name="无障碍服务" end={d.access?'已连接':'未连接'} go={()=>send('access')}/><Row icon={Bell} name="收藏成功通知" end={d.notice?'已允许':'去开启'} go={()=>send('notice')}/>
 <div className="row overlayRow"><PanelsTopLeft size={19}/><span>应用内悬浮窗<small>{!d.appOverlay?'已关闭 · 仅在唱片封面显示':!d.access?'无障碍未连接，暂时无法显示':!d.listen?'请检查通知使用权':'已开启 · 仅在唱片封面显示'}</small></span><Switch aria-label="应用内悬浮窗" checked={!!d.appOverlay} onCheckedChange={on=>send('overlay',{on})}/></div>
 {d.appOverlay&&!d.access&&<div className="accessHelp"><small>请开启「红心助手 · 封面悬浮窗」。若已开启，请关闭后重新开启。</small><button onClick={()=>send('access')}>去连接<ChevronRight size={15}/></button></div>}</div>
 <h4>本地数据</h4><div className="panel"><Row icon={Download} name="导出备份" note="播放记录、排除名单和规则" go={()=>send('backup')}/><Row icon={Upload} name="恢复备份" note="合并记录，替换规则" go={()=>send('import')}/></div>
 <p>备份文件未加密，请妥善保存。仅恢复来自自己的备份。</p>
 <h4>关于</h4><div className="panel"><Row icon={Activity} name="运行诊断" go={()=>open('info')}/><Row icon={LockKeyhole} name="隐私与开源许可" end="v0.8.7" go={()=>open('legal')}/></div>
 <p>在 OriginOS 最近任务中锁定本应用，可减少一键清理引起的监听中断。</p></>}
 </motion.section></main>
 <nav>{[Headphones,ListMusic,Settings].map((Icon,i)=><button key={i} className={page===i?'sel':''} onClick={()=>go(i)}><Icon size={23}/>{labels[i]}</button>)}</nav>
 {popup&&<Sheet title={{rules:'播放与收藏规则',auto:d.enabled?'关闭自动收藏？':'开启自动收藏',info:'运行诊断',legal:'隐私与开源许可'}[type]||x?.[1]} close={close}>
 {type==='rules'?<Edit d={d} close={close}/>:type==='auto'?<><p>{d.enabled?'关闭后继续统计播放，不再发送新的收藏请求。':!d.notice?'请先允许收藏成功通知，再返回开启自动收藏。':'仅处理首次开启后入队的歌曲。切歌或同时操作红心可能导致误切换。离线期间的手动取消可能无法识别。'}</p><button className="primary" onClick={()=>{if(!d.enabled&&!d.notice)send('notice');else send('auto',{on:!d.enabled});close()}}>{d.enabled?'确认关闭':d.notice?'确认开启':'允许通知'}</button></>:type==='info'?<><p>{d.message}<br/>应用内悬浮窗 · {d.appOverlay?'已开启':'已关闭'}<br/>无障碍服务 · {d.access?'已连接':'未连接'}<br/>上次悬浮窗检查 · {d.check}<br/>{d.appOverlay&&d.coverTrace&&<>{d.coverTrace}<br/></>}歌曲 ID · {d.id||'暂无'}<br/>当前状态 · {d.playing?'播放中':'暂停或等待'}</p></>:type==='legal'?<><p>播放记录、排除名单和设置保存在本机。通知使用权用于读取媒体会话，无障碍用于识别网易云前台窗口和唱片封面，显示可穿透的进度提示。卸载会删除数据。</p><pre>{window.credits}</pre></>:<>
 <p>歌曲 ID · {x[0]}<br/>{type==='detail'?date(x[2]):type==='song'?'近 '+d.days+' 天有效播放 '+x[2]+' 次':type==='release'?'解除排除后，下一次有效播放达标时可能再次收藏。':'撤销将尝试取消真实收藏并永久排除。请暂停在原曲，保留至少 15 秒，期间不要切歌。'}</p>
 {type==='undo'&&<button className="soft" onClick={()=>{send('restore',{id:x[0],token:x[2]});close()}}>重新显示通知</button>}
 {['undo','release'].includes(type)&&<button className="primary" onClick={()=>{send(type,{id:x[0],token:x[2]});close()}}>{type==='undo'?'撤销并排除':'解除排除'}</button>}</>}</Sheet>}
 </MotionConfig>
}
const root=createRoot(document.querySelector('#app'))
window.update=d=>root.render(<App d={d}/>)
send('ready')
