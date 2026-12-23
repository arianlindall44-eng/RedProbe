import re,pathlib
rules=re.findall(r'listOf\((.*?)\)',open('Cover.kt').read())
deny,need=[set(re.findall('"([^"]+)"',s)) for s in rules]
need.add('disk')
def match(ids):return need<=ids and not deny&ids
cover={'disk','playerAlbumCover','playerControlContainer','songName','playSeekBar'}
assert match(cover)
assert match(cover|{'likeBtnStyle1'})
assert not match(set())
assert not match(cover|{'lrc'})
assert not match(need|deny)
for id in need:assert not match(need-{id})

# PhoneWindow.getInsetsController() dereferences mDecor on Android 16.
startup=pathlib.Path('Probe.kt').read_text().split('override fun onCreate(b:Bundle?)')[1].split('override fun onResume')[0]
assert startup.index('setContentView(box)') < startup.index('window.insetsController')
print('Startup insets order OK')
