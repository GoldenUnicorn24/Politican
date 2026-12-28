import sys,json,urllib.request,urllib.parse
q=open(sys.argv[1]).read()
r=urllib.request.Request("https://query.wikidata.org/sparql",data=urllib.parse.urlencode({"query":q,"format":"json"}).encode(),headers={"User-Agent":"PoliticanDataTool/1.1 (offline game data check)","Accept":"application/sparql-results+json"})
d=json.load(urllib.request.urlopen(r,timeout=180))['results']['bindings']
json.dump([{k:v['value'] for k,v in b.items()} for b in d],open(sys.argv[2],'w'),ensure_ascii=False,indent=0); print(len(d))
