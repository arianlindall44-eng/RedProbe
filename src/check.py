from playwright.sync_api import sync_playwright
import pathlib
with sync_playwright() as p:
 b=p.chromium.launch(executable_path='/usr/bin/chromium',args=['--no-sandbox'])
 page=b.new_page(viewport={'width':394,'height':850})
 errors=[]
 page.on('pageerror',lambda e:errors.append(e))
 page.evaluate('window.sent=[];window.Red={send:x=>sent.push(JSON.parse(x))}');page.set_content(pathlib.Path('assets/index.html').read_text())
 page.evaluate("""update(window.sample={listen:true,access:true,message:'已授权 · 通知监听已连接',notice:true,enabled:true,days:7,trigger:6,percent:50,id:'1',title:'示例歌曲甲',artist:'演示歌手',playing:true,counted:true,seconds:153,duration:272,n:4,saved:[['2','示例歌曲乙','a']],excluded:[['3','示例歌曲丙']],uncertain:[],songs:[['1','示例歌曲甲',4,Date.now()],['2','示例歌曲乙',6,Date.now()-600000],['3','示例歌曲丙',2,Date.now()-3600000]],recent:[['1','示例歌曲甲',Date.now()]]})""")
 page.set_default_timeout(15000)
 def shot(name):
  page.wait_for_timeout(500)
  assert page.evaluate('document.documentElement.scrollWidth <= innerWidth')
  page.screenshot(path=name+'.png')
 def click(t):page.get_by_text(t,exact=True).first.click()
 shot('home');page.locator('.summary').click();shot('edit');page.get_by_label('增加触发收藏次数').click();click('保存规则')
 click('记录');shot('records');page.locator('.row').first.click();click('重新显示通知');click('已排除');page.locator('.row').first.click();click('解除排除')
 click('设置');shot('settings');page.get_by_role('button',name='导出备份').click();page.get_by_role('button',name='恢复备份').click();click('播放与收藏规则');click('恢复默认');click('保存规则')
 page.set_viewport_size({'width':320,'height':660});page.emulate_media(color_scheme='dark');click('听歌');shot('dark')
 page.get_by_role('switch').click();click('确认关闭')
 actions=page.evaluate('sent')
 assert [a['op'] for a in actions]==['ready','rules','restore','release','backup','import','rules','auto']
 assert actions[1]['trigger']==7 and actions[6]['trigger']==6 and actions[7]['on']==False
 assert not errors, errors
 print(actions)
 click('设置')
 page.get_by_role('switch',name='应用内悬浮窗').click()
 assert page.evaluate('sent.at(-1)')=={'op':'overlay','on':True}
 click('播放与收藏规则')
 for t in ['1天','3天','7天','30天','2次','3次','5次','10次','50%','75%','一整次']:
  page.locator('.chips').get_by_text(t,exact=True).click()
 assert page.locator('.chips [aria-pressed=true]').all_text_contents()==['30天','10次','一整次']
 shot('full83')
 click('保存规则')
 assert page.evaluate('sent.at(-1)')=={'op':'rules','days':30,'trigger':10,'percent':100}
 click('播放与收藏规则')
 for i,limit in enumerate([365,999,99]):
  page.locator('.chips').nth(i).locator('button').last.click()
  field=page.locator('.options').nth(i).locator('input')
  field.fill('0')
  assert page.get_by_text('保存规则',exact=True).is_disabled()
  field.fill(str(limit))
 click('保存规则')
 assert page.evaluate('sent.at(-1)')=={'op':'rules','days':365,'trigger':999,'percent':99}
 assert not errors,errors
 print('Overlay, all presets and custom boundaries OK')

 page.evaluate("update({...window.sample,appOverlay:true,coverTrace:'网易云事件 6 · 检查 4 · 命中 3 · 挂载 1',check:'唱片区域异常'})")
 page.get_by_text('已开启 · 仅在唱片封面显示',exact=True).wait_for()
 click('运行诊断')
 diag=page.get_by_role('dialog')
 for t in ['网易云事件 6 · 检查 4 · 命中 3 · 挂载 1','应用内悬浮窗 · 已开启','无障碍服务 · 已连接','上次悬浮窗检查 · 唱片区域异常']:
  assert t in diag.inner_text()
 page.get_by_label('关闭',exact=True).click()
 page.get_by_role('switch',name='应用内悬浮窗').click()
 assert page.evaluate('sent.at(-1)')=={'op':'overlay','on':False}
 assert not errors,errors
 print('Diagnostic and switch off OK')
 page.evaluate("update({...window.sample,appOverlay:true,access:false})")
 page.get_by_role('button',name='去连接').click()
 assert page.evaluate('sent.at(-1)')=={'op':'access'}
 page.evaluate("update({...window.sample,appOverlay:true,access:true})")
 page.get_by_role('button',name='去连接').wait_for(state='hidden')
 assert not errors,errors
 print('Accessibility connection prompt OK')
