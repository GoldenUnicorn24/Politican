import re,json,subprocess,datetime as D
from bs4 import BeautifulSoup
inst={'allensbach':'Allensbach','emnid':'Verian','forsa':'Forsa','politbarometer':'Forschungsgruppe Wahlen','gms':'GMS','dimap':'Infratest dimap','insa':'INSA','yougov':'YouGov'}
M={'CDU/CSU':'union','SPD':'spd','GRÜNE':'gru','FDP':'fdp','LINKE':'lin','DIE LINKE':'lin','AfD':'afd','BSW':'bsw','FW':'fw','Sonstige':'son'}
def z(x):
    m=re.search(r'(\d+(?:,\d+)?)\s*%',x); return float(m[1].replace(',','.')) if m else None
rows=[]
for k,n in inst.items():
    h=subprocess.run(['curl','-sL','--compressed','-m','40',f'https://www.wahlrecht.de/umfragen/{k}.htm'],capture_output=True).stdout
    s=BeautifulSoup(h,'lxml'); t=s.find('table',class_='wilko')
    if not t: print('?',k,len(h)); continue
    head=[c.get_text(' ',strip=True) for c in t.find('thead').find_all(['th','td'])]
    for tr in t.find('tbody').find_all('tr') if t.find('tbody') else t.find_all('tr'):
        c=[x.get_text(' ',strip=True) for x in tr.find_all(['td','th'])]
        m=re.match(r'(\d\d)\.(\d\d)\.(\d{4})',c[0]) if c else None
        if not m: continue
        r={'inst':n,'datum':f'{m[3]}-{m[2]}-{m[1]}'}
        for hh,v in zip(head,c):
            kk=M.get(re.sub(r'[\s\u00ad]','',hh).replace('DIELINKE','DIE LINKE')); 
            if kk and z(v) is not None: r[kk]=z(v)
            if hh=='Sonstige':
                for p in ('BSW','FW','FDP','LINKE'):
                    q=re.search(p+r'\.?\s*(\d+(?:,\d+)?)',v)
                    if q and M[p] not in r: r[M[p]]=float(q[1].replace(',','.'))
        for v in c[-3:]:
            if '–' in v and '.' in v: r['feld']=v
            if '•' in v: r['n']=v
        rows.append(r)
json.dump(rows,open('umfragen.json','w'),ensure_ascii=False,indent=0); print(len(rows))
out={}
for d in ('2024-01-01','2025-01-01','2025-05-07','2026-12-28'):
    dd=D.date.fromisoformat(d); sel=[]
    for n in inst.values():
        c=[r for r in rows if r['inst']==n and r['datum']<=d and (dd-D.date.fromisoformat(r['datum'])).days<=45]
        if c: sel.append(max(c,key=lambda r:r['datum']))
    print(d,[(r['inst'],r['datum'],r.get('feld')) for r in sel])
    m={}
    for p in ('union','spd','gru','fdp','lin','afd','bsw','fw'):
        v=[r[p] for r in sel if p in r]; m[p]=(round(sum(v)/len(v),2),len(v)) if v else None
    print('  ',m); out[d]=dict(mittel=m,erhebungen=sel)
json.dump(out,open('umfr_mittel.json','w'),ensure_ascii=False,indent=1)
