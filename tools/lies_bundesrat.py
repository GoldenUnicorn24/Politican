import re,json,sys
from bs4 import BeautifulSoup
L={'Baden-Württemberg':'BW','Freistaat Bayern':'BY','Berlin':'BE','Brandenburg':'BB','Freie Hansestadt Bremen':'HB','Freie und Hansestadt Hamburg':'HH','Hessen':'HE','Mecklenburg-Vorpommern':'MV','Niedersachsen':'NI','Nordrhein-Westfalen':'NW','Rheinland-Pfalz':'RP','Saarland':'SL','Freistaat Sachsen':'SN','Sachsen-Anhalt':'ST','Schleswig-Holstein':'SH','Freistaat Thüringen':'TH'}
s=BeautifulSoup(open(sys.argv[1]),'lxml'); t=re.sub(r'\n\s*\n+','\n',re.sub(r'[ \t\xa0]+',' ',s.get_text('\n')))
ls=[x.strip() for x in t.split('\n')]; out=[]; i=0; stop={'Empfehlungen','Zusatzinformationen','Teilen'}
while i<len(ls)-2:
    if ls[i].endswith('|') and ls[i+2] in L:
        j=i+3; am=[]
        while j<len(ls) and not (ls[j].endswith('|')) and ls[j] not in stop: am.append(ls[j]); j+=1
        out.append(dict(name=ls[i][:-1].strip(),partei=ls[i+1],land=L[ls[i+2]],aemter=am)); i=j
    else: i+=1
json.dump(out,open('br.json','w'),ensure_ascii=False,indent=1)
print(len(out))
for l in L.values():
    print('##',l)
    for o in out:
        if o['land']==l: print('  ',o['name'],'|',o['partei'],'|',' ; '.join(o['aemter'])[:170])
