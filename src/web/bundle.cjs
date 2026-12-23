const fs=require("fs"),build=require("esbuild").buildSync
const b=build({entryPoints:['app.jsx'],bundle:true,write:false,minify:true,target:'chrome100',define:{'process.env.NODE_ENV':'"production"'}}).outputFiles[0].text
const read=f=>fs.readFileSync(f,'utf8')
let credits=['shadcn/ui\n'+read('shadcn.LICENSE')]
for(let p of Object.keys(require('./package-lock.json').packages)){
 if(!p||p.includes('esbuild')||!fs.existsSync(p))continue
 const lic=fs.readdirSync(p).find(f=>/^licen[sc]e/i.test(f))
 if(lic)credits.push(p.slice(13)+'\n'+read(p+'/'+lic))
}
fs.mkdirSync('../assets',{recursive:true})
fs.writeFileSync('../assets/index.html',`<!doctype html><html lang="zh-CN"><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><meta http-equiv="Content-Security-Policy" content="default-src 'none';style-src 'unsafe-inline';script-src 'unsafe-inline';img-src data:"><style>${read('style.css')}</style><body><div id="app"></div><script>window.credits=${JSON.stringify(credits.join('\n\n')).replace(/</g,'\\u003c')};${b.replace(/<\/script/gi,'<\\/script')}</script></body></html>`)
