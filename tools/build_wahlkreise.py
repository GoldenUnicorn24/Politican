"""Erzeugt wahlkreise.json und karte_de.json aus den Open-Data-Dateien der Bundeswahlleiterin.
Aufruf: python3 -I build_wahlkreise.py <rohdatenordner> <zielordner>"""
import csv, json, sys, shapefile
from shapely.geometry import shape
import shapely
from pyproj import Transformer
raw, out = sys.argv[1], sys.argv[2]
P = [("cdu","CDU"),("csu","CSU"),("spd","SPD"),("gru","GRÜNE"),("fdp","FDP"),("afd","AfD"),("lin","DIE LINKE"),("fw","FREIE WÄHLER"),("ssw","SSW")]
r = list(csv.reader(open(f"{raw}/umr.csv", encoding="utf-8-sig"), delimiter=";"))
h = r[5]; col = {k: h.index(n) for k, n in P}
g1, g2 = h.index("Gültige"), h.index("Gültig") if "Gültig" in h else h.index("Gültige")+1
s = {}
for x in csv.reader(open(f"{raw}/struk.csv", encoding="utf-8-sig"), delimiter=";"):
    if len(x) > 40 and x[1].isdigit() and int(x[1]) <= 299: s[int(x[1])] = x
f = lambda v: float(v.replace(".", "").replace(",", ".")) if v and v not in "–-." else 0.0
i = lambda v: int(v) if v.strip().isdigit() else 0
wk = []
for x in r[7:]:
    if not x[0].isdigit() or int(x[0]) > 299: continue
    n = int(x[0]); t = s[n]
    e = {k: i(x[c]) for k, c in col.items()}; z = {k: i(x[c+1]) for k, c in col.items()}
    e["son"] = i(x[g1]) - sum(e.values()); z["son"] = i(x[g2]) - sum(z.values())
    wk.append(dict(nr=n, land=x[1], name=x[2], wb=i(x[3]), waehler=i(x[7]),
        erst={k: v for k, v in e.items() if v}, zweit={k: v for k, v in z.items() if v},
        ew=round(f(t[5])*1000), dichte=f(t[8]), u18=f(t[11]), ue60=round(f(t[15])+f(t[16]),1),
        einkommen=round(f(t[35])), bip=round(f(t[36])), industrie=f(t[39]), alq=f(t[46])))
assert len(wk) == 299, len(wk)
json.dump(wk, open(f"{out}/wahlkreise.json", "w"), ensure_ascii=False, separators=(",", ":"))
rd = shapefile.Reader(f"{raw}/wk/btw25_geometrie_wahlkreise_vg250.shp", encoding="utf-8")
print([q[0] for q in rd.fields], rd.record(0))
tr = Transformer.from_crs(open(f"{raw}/wk/btw25_geometrie_wahlkreise_vg250.prj").read(), "EPSG:25832", always_xy=True)
geo = {}
for sr in rd.shapeRecords():
    d = sr.record.as_dict(); n = int(d["WKR_NR"])
    g = shapely.make_valid(shapely.transform(shape(sr.shape.__geo_interface__), lambda a: __import__("numpy").array(tr.transform(a[:,0], a[:,1])).T))
    geo[n] = geo[n].union(g) if n in geo else g
ns = sorted(geo); arr = shapely.coverage_simplify([geo[n] for n in ns], 1500)
b = shapely.total_bounds(arr); W = 3000; sc = W/(b[2]-b[0]); H = round((b[3]-b[1])*sc)
def rings(g, amin):
    ps = [p for p in (g.geoms if hasattr(g, "geoms") else [g]) if p.geom_type == "Polygon"]
    ps.sort(key=lambda p: -p.area); res = []
    for q, p in enumerate(ps):
        if q and p.area < amin: continue
        for ring in [p.exterior]+[h for h in p.interiors if h.length > 8000]:
            res.append(" ".join(f"{round((X-b[0])*sc)},{round((b[3]-Y)*sc)}" for X, Y in ring.coords[:-1]))
    return res
land = {w["nr"]: w["land"] for w in wk}
wks = {str(n): rings(a, 6e6) for n, a in zip(ns, arr)}
lds = {}
for l in sorted(set(land.values())):
    u = shapely.coverage_union_all([a for n, a in zip(ns, arr) if land[n] == l])
    lds[l] = rings(u, 6e6)
json.dump(dict(w=W, h=H, wahlkreise=wks, laender=lds), open(f"{out}/karte_de.json", "w"), separators=(",", ":"))
print(W, H, sum(len(z) for v in wks.values() for z in v))
