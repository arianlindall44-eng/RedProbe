"""Validate the service-to-XML link after aapt2 has compiled the APK."""
import re
import subprocess
import sys

apk = sys.argv[1]

def dump(kind, *args):
    return subprocess.check_output(['aapt2','dump',kind,apk,*args],text=True)

def require(condition,message):
    if not condition:
        raise SystemExit(f'{apk}: {message}')

def sections(text,tag):
    lines=text.splitlines()
    for i,line in enumerate(lines):
        if not line.lstrip().startswith('E: '+tag+' '):
            continue
        indent=len(line)-len(line.lstrip())
        end=i+1
        while end<len(lines):
            row=lines[end]
            if row.lstrip().startswith('E:') and len(row)-len(row.lstrip())<=indent:
                break
            end+=1
        yield '\n'.join(lines[i:end])

manifest=dump('xmltree','--file','AndroidManifest.xml')
services=[s for s in sections(manifest,'service') if re.search(r'="(?:local\.redprobe)?\.Cover"',s)]
require(len(services)==1,'expected one Cover service')
service=services[0]
require('"android.permission.BIND_ACCESSIBILITY_SERVICE"' in service and
        '"android.accessibilityservice.AccessibilityService"' in service,'wrong service binding')
meta=[m for m in sections(service,'meta-data') if '="android.accessibilityservice"' in m]
require(len(meta)==1,'Cover missing android.accessibilityservice metadata')
resource=re.search(r'resource (0x[0-9a-f]+) xml/access\b',dump('resources'))
require(resource and ('=@'+resource[1]) in meta[0],'Cover metadata must point to @xml/access')
xml=dump('xmltree','--file','res/xml/access.xml')
require('E: accessibility-service ' in xml,'wrong config root')
require(re.search(r'android:packageNames\([^)]*\)="com\.netease\.cloudmusic"',xml),'wrong target')
require(re.search(r'android:canRetrieveWindowContent\([^)]*\)=true',xml),'missing window access')
for key,mask in [('accessibilityFlags',0x50),('accessibilityEventTypes',0x401821)]:
    field=re.search(r'android:'+key+r'\([^)]*\)=(0x[0-9a-f]+)',xml)
    require(field and int(field[1],16)&mask==mask,'missing flags in '+key)
print(apk,'Cover -> @xml/access: OK')
