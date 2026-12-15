from pathlib import Path
import base64,json
a=Path('assets')
def load(f):return (a/f).read_text(encoding='utf8')
def data(f):return base64.b64encode(f.read_bytes()).decode()
css=load('ui.css')
js=load('app.js').replace("new Audio('a/'+keys[i]+'.mp3')","new Audio('data:audio/mpeg;base64,'+clips[keys[i]])")
js=js.replace('background:linear-gradient(95deg,','--wash:linear-gradient(95deg,').replace('),url(tiles.png) ',');background-position:').replace('% / 200% 300%','%')
css=css.replace('url(art.png)','url(data:image/png;base64,'+data(a/'art.png')+')')+'\n.tile:before{content:"";position:absolute;inset:0;background:var(--wash)}.tile{background-size:200% 300%;background-image:url(data:image/png;base64,'+data(a/'tiles.png')+')} @media(min-width:680px){main,nav{max-width:470px}main{box-shadow:0 0 50px #152b6722}.hero{max-height:210px}.art:not(.hero){max-height:191px}button:hover{filter:brightness(.95)}}'
html=load('index.html').replace('<link rel="stylesheet" href="ui.css">','<style>'+css+'</style>')
for f in ('db.js','extra.js'):
 html=html.replace('<script src="'+f+'"></script>','<script>'+load(f)+'</script>')
loader="""const clips=new Proxy({}, {get:(_,key)=>{const el=document.getElementById('audio-'+key);if(!el)throw new Error('音频尚未载入');return el.textContent}});
"""
html=html.replace('<script src="app.js"></script>','<script>'+loader+js+'</script>').split('</body>')[0]
with open('Hibi.html','w',encoding='utf8',newline='\n') as f:
 f.write(html)
 for p in sorted((a/'a').glob('*.mp3')):
  f.write('<script type="audio/mpeg" id="audio-'+p.stem+'">'+data(p)+'</script>\n')
 f.write('</body></html>')

