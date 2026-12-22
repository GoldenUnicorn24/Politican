"""Fetch freely licensed images associated with exact public figure article names.
Review generated manifest and thumbnails before release. No network use at runtime."""
import json,re,html,urllib.parse,urllib.request,time,concurrent.futures,io,sys
from pathlib import Path
from PIL import Image,ImageOps
ROOT=Path(__file__).resolve().parents[1]
ASSETS=ROOT/'app/src/main/assets'
UA='PoliticanAssetResearch/1.1 (offline game, Wikimedia attribution; repository GoldenUnicorn24/Politican)'
def fetch(url, params=None):
    if params:url+='?'+urllib.parse.urlencode(params)
    for i in range(2):
        try:
            with urllib.request.urlopen(urllib.request.Request(url,headers={'User-Agent':UA}),timeout=25) as r:return r.read()
        except Exception:
            if i:raise
            time.sleep(1)
def api(host,**kw):return json.loads(fetch('https://'+host+'/w/api.php',dict(format='json',action='query',**kw)))
def clean(x):return ' '.join(html.unescape(re.sub('<[^>]*>',' ',x or '')).split())
rows=[line.split('|') for line in (ROOT/'sim/src/main/resources/data/amtsinhaber.txt').read_text().splitlines() if line and not line.startswith('#')]
names={r[1]+' '+r[2]:r[0] for r in rows}
aliases={'Wolfgang Schmidt':'Wolfgang Schmidt (Politiker, 1970)','Martin Huber':'Martin Huber (Politiker, 1977)','Johannes Vogel':'Johannes Vogel (Politiker)','Sven Schulze':'Sven Schulze (Politiker, 1979)'}
if len(sys.argv)>1: names={n:i for n,i in names.items() if i in sys.argv[1:]}
(ASSETS/'portraits').mkdir(exist_ok=True)
matches={}
for off in range(0,len(names),20):
    titles=list(names)[off:off+20]
    q=api('de.wikipedia.org',titles='|'.join(aliases.get(n,n) for n in titles),redirects=1,prop='pageimages|pageterms',piprop='name',pilicense='free',wbptterms='description').get('query',{})
    redirects={a['from']:a['to'] for a in q.get('redirects',[])}
    pages={p['title']:p for p in q.get('pages',{}).values()}
    for n in titles:
        article=aliases.get(n,n)
        p=pages.get(redirects.get(article,article),{})
        desc=' '.join(p.get('terms',{}).get('description',[]))
        file=p.get('pageimage')
        if n == 'Manuela Schwesig': file='Manuela Schwesig in Grabow, 2026.jpg' # CC0 alternate from English article
        if file and ('politiker' in desc.lower() or 'minister' in desc.lower() or 'präsident' in desc.lower() or 'banker' in desc.lower() or 'jurist' in desc.lower() or 'bürgermeister' in desc.lower()):
            matches[n]=(names[n],file,p['title'],desc)
        else:print('SKIP article',n,p.get('title'),desc,file,flush=True)
files=list(dict.fromkeys('File:'+v[1] for v in matches.values()))
infos={}
for off in range(0,len(files),15):
    q=api('commons.wikimedia.org',titles='|'.join(files[off:off+15]),prop='imageinfo',iiprop='url|extmetadata|mime',iiurlwidth=512,redirects=1).get('query',{})
    for p in q.get('pages',{}).values():
        if p.get('imageinfo'):infos[p['title']]=p['imageinfo'][0]
    for r in q.get('normalized',[])+q.get('redirects',[]):
        if r['to'] in infos:infos[r['from']]=infos[r['to']]
def download(item):
    n,(id,file,title,desc)=item
    info=infos.get('File:'+file)
    if not info:return None,(n,'missing commons result')
    meta=info.get('extmetadata',{})
    val=lambda k:clean(meta.get(k,{}).get('value',''))
    license=val('LicenseShortName'); author=val('Artist'); restrictions=val('Restrictions')
    if not (re.fullmatch(r'CC BY(?:-SA)? [1-4]\.\d(?: [A-Z]{2,3})?',license) or license in ('CC0','Public domain','CC0 1.0')) or not author:
        return None,(n,'license/author: '+license+' '+author[:50])
    # Portraits must be photograph files, not a random diagram or coat of arms.
    if not info.get('mime','').startswith('image/') or info['mime'] in ('image/svg+xml','image/gif'):
        return None,(n,'not a photographic file')
    try:
        # Use the API's actual thumbnail or original URL, never guessed URLs.
        path=ASSETS/'portraits'/f'{id}.webp'
        data=path.read_bytes() if path.exists() else fetch(info.get('thumburl',info['url']))
        try: im=ImageOps.exif_transpose(Image.open(io.BytesIO(data))).convert('RGB')
        except Exception:
            im=ImageOps.exif_transpose(Image.open(io.BytesIO(fetch(info['url'])))).convert('RGB')
        if min(im.size)<150:return None,(n,'resolution too low')
        im.thumbnail((512,512)); path=ASSETS/'portraits'/f'{id}.webp'; im.save(path,'WEBP',quality=84)
        record={'assetId':'portrait_'+id,'datei':'portraits/'+id+'.webp','motiv':n,'quelle':info['descriptionurl'],'autor':author,'lizenz':license,'lizenzUrl':val('LicenseUrl'),'datum':val('DateTimeOriginal') or val('DateTime'),'bearbeitung':'verkleinert, in WebP umgewandelt; repräsentatives Porträt, nicht zwingend aus dem Startjahr','breite':im.width,'hoehe':im.height,'personId':id,'artikel':'https://de.wikipedia.org/wiki/'+urllib.parse.quote(title.replace(' ','_')),'beschreibung':desc,'einschraenkungen':restrictions}
        return record,None
    except Exception as e:return None,(n,str(e))
manifest=ASSETS/'assets_manifest.json'
out=json.loads(manifest.read_text())
with concurrent.futures.ThreadPoolExecutor(max_workers=6) as pool:
    for record,fail in pool.map(download,matches.items()):
        if record:
            out[record['assetId']]=record; print('OK',record['motiv'],record['lizenz'],flush=True)
        else: print('SKIP',fail,flush=True)
        manifest.write_text(json.dumps(out,ensure_ascii=False,indent=1)+'\n')
manifest.write_text(json.dumps(out,ensure_ascii=False,indent=1)+'\n')
print(f'{sum(k.startswith("portrait_") for k in out)} / {len(rows)} portraits',flush=True)
