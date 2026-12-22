"""Ergänzt gemeinden.txt um die Wahlkreisnummer aus der Gemeindezuordnung der Bundeswahlleiterin."""
import csv, json, sys
raw, f = sys.argv[1], sys.argv[2]
r = [x for x in csv.reader(open(f"{raw}/gem.csv", encoding="utf-8-sig"), delimiter=";") if x and x[0].isdigit()]
wk = {w["nr"]: w for w in json.load(open(f.replace("gemeinden.txt", "wahlkreise.json")))}
LN = dict(SH="Schleswig-Holstein",HH="Hamburg",HB="Bremen",NI="Niedersachsen",NW="Nordrhein-Westfalen",HE="Hessen",RP="Rheinland-Pfalz",BW="Baden-Württemberg",BY="Bayern",SL="Saarland",BE="Berlin",BB="Brandenburg",MV="Mecklenburg-Vorpommern",SN="Sachsen",ST="Sachsen-Anhalt",TH="Thüringen")
out = []
for l in open(f, encoding="utf8"):
    l = l.rstrip("\n")
    if l.startswith("#"): out.append(l); continue
    a = l.split("|"); s = a[5] if len(a) > 5 else a[1]
    if a[3] == "0":
        c = [int(x[0]) for x in r if x[7] == LN[a[0]] and (x[11] == s or x[11].startswith(s + ","))] or [int(x[0]) for x in r if x[7] == LN[a[0]] and x[11].startswith(s)]
        a[3] = str(c[0]) if c else "0"
        if not c: print("fehlt", s)
    n = int(a[3])
    if n and wk[n]["land"] != a[0]: print("Land falsch", l, wk[n])
    if a[0] in ("BE", "HH"): print(a[1], n, wk[n]["name"])
    out.append("|".join(a))
open(f, "w", encoding="utf8").write("\n".join(out) + "\n")
