"""Erzeugt laender_welt.json und karte_welt.json aus Natural Earth (deutsche Sichtweise), Weltbank und Wikidata.
Aufruf: python3 -I build_welt.py <rohdatenordner> <zielordner>"""
import json, sys, shapefile, shapely
import numpy as np
from shapely.geometry import shape
from pyproj import Transformer
raw, out = sys.argv[1], sys.argv[2]
def wb(i):
    d = {}
    for r in json.load(open(f"{raw}/wb_{i}.json"))[1]:
        if r["value"] is not None and (r["countryiso3code"] not in d or r["date"] > d[r["countryiso3code"]][0]): d[r["countryiso3code"]] = (r["date"], r["value"])
    return {k: v[1] for k, v in d.items()}
pop, gdp, gr, mil, alq, inf, debt = (wb(i) for i in ("SP.POP.TOTL","NY.GDP.MKTP.CD","NY.GDP.MKTP.KD.ZG","MS.MIL.XPND.GD.ZS","SL.UEM.TOTL.ZS","FP.CPI.TOTL.ZG","GC.DOD.TOTL.GD.ZS"))
wd = json.load(open(f"{raw}/wd.json"))
EU = "FRA ITA ESP POL NLD BEL LUX AUT CZE SVK HUN ROU BGR GRC PRT IRL DNK SWE FIN EST LVA LTU SVN HRV CYP MLT DEU".split()
NATO24 = "FRA ITA ESP POL NLD BEL LUX CZE SVK HUN ROU BGR GRC PRT DNK FIN EST LVA LTU SVN HRV DEU GBR USA CAN NOR ISL TUR ALB MNE MKD".split()  # Schweden: Beitritt 07.03.2024
G7 = "FRA ITA GBR USA CAN JPN DEU".split()
G20 = G7 + "CHN RUS IND BRA AUS KOR SAU ZAF MEX ARG IDN TUR".split()
# Verantwortliche Regierungsspitze zum 01.01.2024 / 01.01.2025 (Wikidata, von Hand geprüft und korrigiert)
L = """FRA|Emmanuel Macron|=|Präsident|1.0,0.72
GBR|Rishi Sunak|Keir Starmer|Premierminister|0.8,0.62
ITA|Giorgia Meloni|=|Ministerpräsidentin|0.9,0.6
ESP|Pedro Sánchez|=|Ministerpräsident|0.9,0.68
POL|Donald Tusk|=|Ministerpräsident|0.95,0.55
NLD|Mark Rutte|Dick Schoof|Ministerpräsident|1.2,0.76
BEL|Alexander De Croo|=|Premierminister|0.9,0.7
LUX|Luc Frieden|=|Premierminister|0.5,0.75
AUT|Karl Nehammer|=|Bundeskanzler|1.2,0.74
CZE|Petr Fiala|=|Ministerpräsident|1.1,0.66
SVK|Robert Fico|=|Ministerpräsident|0.6,0.42
HUN|Viktor Orbán|=|Ministerpräsident|0.8,0.3
ROU|Marcel Ciolacu|=|Ministerpräsident|0.5,0.6
BGR|Nikolaj Denkow|Dimitar Glawtschew|Ministerpräsident|0.3,0.57
GRC|Kyriakos Mitsotakis|=|Ministerpräsident|0.3,0.58
PRT|António Costa|Luís Montenegro|Ministerpräsident|0.5,0.66
IRL|Leo Varadkar|Simon Harris|Taoiseach|0.5,0.66
DNK|Mette Frederiksen|=|Ministerpräsidentin|0.7,0.72
SWE|Ulf Kristersson|=|Ministerpräsident|0.7,0.72
FIN|Petteri Orpo|=|Ministerpräsident|0.4,0.72
EST|Kaja Kallas|Kristen Michal|Ministerpräsident/in|0.1,0.68
LVA|Evika Siliņa|=|Ministerpräsidentin|0.1,0.67
LTU|Ingrida Šimonytė|Gintautas Paluckas|Ministerpräsident/in|0.2,0.7
SVN|Robert Golob|=|Ministerpräsident|0.2,0.64
HRV|Andrej Plenković|=|Ministerpräsident|0.2,0.64
CYP|Nikos Christodoulidis|=|Präsident|0.05,0.58
MLT|Robert Abela|=|Premierminister|0.05,0.58
NOR|Jonas Gahr Støre|=|Ministerpräsident|0.6,0.74
ISL|Katrín Jakobsdóttir|Kristrún Frostadóttir|Ministerpräsidentin|0.05,0.68
TUR|Recep Tayyip Erdoğan|=|Präsident|0.7,0.4
ALB|Edi Rama|=|Ministerpräsident|0.05,0.56
MNE|Milojko Spajić|=|Ministerpräsident|0.03,0.55
MKD|Dimitar Kovačevski|Hristijan Mickoski|Ministerpräsident|0.1,0.55
USA|Joe Biden|=|Präsident|2.2,0.72
CAN|Justin Trudeau|=|Premierminister|0.3,0.72
CHN|Xi Jinping|=|Präsident|2.2,0.3
RUS|Wladimir Putin|=|Präsident|0.15,0.05
UKR|Wolodymyr Selenskyj|=|Präsident|0.2,0.72
JPN|Fumio Kishida|Shigeru Ishiba|Premierminister|0.5,0.72
IND|Narendra Modi|=|Premierminister|0.4,0.55
CHE|Viola Amherd|Karin Keller-Sutter|Bundespräsidentin|1.1,0.72
BRA|Luiz Inácio Lula da Silva|=|Präsident|0.3,0.58
AUS|Anthony Albanese|=|Premierminister|0.2,0.7
KOR|Yoon Suk-yeol|Choi Sang-mok (geschäftsführend)|Präsident|0.4,0.66
SAU|Mohammed bin Salman|=|Premierminister|0.2,0.4
ISR|Benjamin Netanjahu|=|Ministerpräsident|0.1,0.55
IRN|Ebrahim Raisi|Massud Peseschkian|Präsident|0.05,0.12
EGY|Abd al-Fattah as-Sisi|=|Präsident|0.15,0.42
ZAF|Cyril Ramaphosa|=|Präsident|0.3,0.5
NGA|Bola Tinubu|=|Präsident|0.1,0.48
MEX|Andrés Manuel López Obrador|Claudia Sheinbaum|Präsident/in|0.35,0.56
ARG|Javier Milei|=|Präsident|0.1,0.52
IDN|Joko Widodo|Prabowo Subianto|Präsident|0.15,0.52
VNM|Phạm Minh Chính|=|Premierminister|0.25,0.48
SRB|Ana Brnabić|Miloš Vučević|Ministerpräsident/in|0.15,0.42
GEO|Irakli Gharibaschwili|Irakli Kobachidse|Ministerpräsident|0.03,0.45
MDA|Dorin Recean|=|Ministerpräsident|0.03,0.62
BLR|Aljaksandr Lukaschenka|=|Präsident|0.05,0.08
KAZ|Qassym-Schomart Toqajew|=|Präsident|0.15,0.46
ARE|Muhammad bin Zayid Al Nahyan|=|Präsident|0.2,0.5
QAT|Tamim bin Hamad Al Thani|=|Emir|0.1,0.5
PAK|Anwaar-ul-Haq Kakar (geschäftsführend)|Shehbaz Sharif|Premierminister|0.05,0.42
MAR|Aziz Akhannouch|=|Ministerpräsident|0.1,0.52
TUN|Kais Saied|=|Präsident|0.05,0.44
KEN|William Ruto|=|Präsident|0.03,0.56
ETH|Abiy Ahmed|=|Ministerpräsident|0.02,0.42"""
lead = {}
for z in L.split("\n"):
    a = z.split("|"); h, t = a[4].split(",")
    lead[a[0]] = (a[1], a[1] if a[2] == "=" else a[2], a[3], float(h), float(t))
GOV = [("absolute", "Monarchie"), ("Militär", "Militärregierung"), ("onarchie", "Konstitutionelle Monarchie"), ("emipräs", "Semipräsidentielle Republik"), ("präsid", "Präsidialrepublik"), ("Präsid", "Präsidialrepublik"), ("Volksrep", "Einparteienstaat"), ("inpartei", "Einparteienstaat"), ("parlament", "Parlamentarische Republik"), ("undes", "Bundesrepublik")]
GOVFIX = dict(FRA="Semipräsidentielle Republik", USA="Präsidialrepublik", CHN="Einparteienstaat", RUS="Autoritäre Präsidialrepublik", BLR="Autoritäre Präsidialrepublik", IRN="Islamische Republik", CHE="Bundesstaat mit Konkordanzsystem", AUT="Parlamentarische Republik", POL="Parlamentarische Republik", TUR="Präsidialrepublik", IND="Parlamentarische Republik", SAU="Absolute Monarchie", VNM="Einparteienstaat", PRK="Einparteienstaat", CUB="Einparteienstaat", LAO="Einparteienstaat", ISR="Parlamentarische Republik", DEU="Parlamentarische Bundesrepublik", KOR="Präsidialrepublik", EGY="Präsidialrepublik")
rd = shapefile.Reader(f"{raw}/ned/ne_10m_admin_0_countries_deu.shp", encoding="utf-8")
tr = Transformer.from_crs("EPSG:4326", "+proj=eqearth +lon_0=11", always_xy=True)
cs, geo, names = [], {}, {}
def pj(a):
    x, y = tr.transform(np.clip(a[:,0], -168.99, 180), a[:,1]); return np.column_stack([x, y])
cut = shapely.box(-169, -58, 180, 84)
for sr in rd.shapeRecords():
    d = sr.record.as_dict(); iso = d["ADM0_A3"] if d["ISO_A3_EH"] == "-99" else d["ISO_A3_EH"]
    if iso == "ATA": continue
    g = shapely.make_valid(shape(sr.shape.__geo_interface__)).intersection(cut)
    if g.is_empty: continue
    # Gleiches Kürzel für Mutterland und Außengebiete (z. B. FRA, AUS): Flächen vereinen, Namen des größten Teils behalten.
    g = shapely.segmentize(g, 2)
    if iso not in geo or g.area > geo[iso].area: names[iso] = d
    geo[iso] = shapely.union(geo[iso], g) if iso in geo else g
isos = sorted(geo); arr = shapely.transform(np.array([geo[i] for i in isos], dtype=object), pj)
arr = shapely.coverage_simplify(arr, 22000)
b = shapely.total_bounds(arr); W = 4000; sc = W/(b[2]-b[0]); H = round((b[3]-b[1])*sc)
def rings(g):
    ps = sorted([p for p in (g.geoms if hasattr(g, "geoms") else [g]) if p.geom_type == "Polygon"], key=lambda p: -p.area); r = []
    for q, p in enumerate(ps):
        if q and p.area < 3e9: continue
        r.append(" ".join(f"{round((X-b[0])*sc)},{round((b[3]-Y)*sc)}" for X, Y in p.exterior.coords[:-1]))
    return r
m = {}
souv = set(wd) | {"XKX", "TWN", "PSE"}
for i, g in zip(isos, arr):
    d = names[i]; key = "XKX" if i in ("KOS", "XKX") else i
    m[key] = rings(g)
    if key not in souv: continue
    w = wd.get(i, {}); gv = "; ".join(w.get("gov", []))
    gov = GOVFIX.get(i) or next((v for k, v in GOV if k in gv), "Republik")
    p = pop.get(i) or d["POP_EST"]; q = (gdp.get(i, 0)/1.08e9) or d["GDP_MD"]/1.08e3
    c = dict(iso=key, iso2=d["ISO_A2_EH"].lower(), name=d["NAME_DE"], hauptstadt=(w.get("cap") or [""])[-1 if i=="ZAF" else 0], ew=int(p), bip=round(q, 2),
        wachstum=round(max(-6, min(9, gr.get(i, 2.0))), 1), alq=round(alq.get(i, 7.0), 1), infl=round(max(-1, min(60, inf.get(i, 5.0))), 1), schulden=round(debt.get(i, 60.0)), wehr=round(mil.get(i, 1.5), 1),
        staatsform=gov, kontinent=d["REGION_WB"] if d["CONTINENT"] == "Seven seas (open ocean)" else d["CONTINENT"], eu=i in EU, nato=i in NATO24, g7=i in G7, g20=i in G20)
    if i in lead:
        a = lead[i]; c.update(kern=True, spitze24=a[0], spitze25=a[1], titel=a[2], handelsgewicht=a[3], vertrauen=round(a[4]*100))
    cs.append(c)
fix = {"USA": "USA", "GBR": "Großbritannien", "CHN": "China", "TWN": "Taiwan", "PSE": "Palästinensische Gebiete", "XKX": "Kosovo", "NLD": "Niederlande", "CZE": "Tschechien"}
KONT = {"Europe": "Europa", "Asia": "Asien", "Africa": "Afrika", "North America": "Nordamerika", "South America": "Südamerika", "Latin America & Caribbean": "Südamerika", "Oceania": "Ozeanien"}
for c in cs:
    c["name"] = fix.get(c["iso"], c["name"]); c["kontinent"] = KONT.get(c["kontinent"], "Afrika" if c["iso"] in ("MUS","SYC") else "Asien" if c["iso"]=="MDV" else c["kontinent"])
    if c["iso"] in ("TWN", "PSE", "XKX"): c["hinweis"] = "Völkerrechtlicher Status international umstritten bzw. nicht allgemein anerkannt."
cap = {"XKX": "Pristina", "VAT": "Vatikanstadt", "BOL": "Sucre", "ISR": "Jerusalem", "UKR": "Kyjiw", "MDA": "Chișinău"}
for c in cs:
    c["hauptstadt"] = cap.get(c["iso"], c["hauptstadt"])
    if c["iso"] == "XKX": c["iso2"] = "xk"
    if c["ew"] <= 0: c["ew"] = 800
    if c["bip"] <= 0: c["bip"] = 0.1
cs.sort(key=lambda c: c["name"])
json.dump(cs, open(f"{out}/laender_welt.json", "w"), ensure_ascii=False, separators=(",", ":"))
json.dump(dict(w=W, h=H, laender=m), open(f"{out}/karte_welt.json", "w"), separators=(",", ":"))
print(len(cs), W, H, sum(len(z) for v in m.values() for z in v), "Kern", sum("kern" in c for c in cs), "fehlend", set(lead)-{c["iso"] for c in cs}, "EU", sum(c["eu"] for c in cs), "NATO", sum(c["nato"] for c in cs))
print([ (c["iso"],c["name"],c["hauptstadt"],c["staatsform"],c["bip"],c["ew"]) for c in cs if c["iso"] in ("DEU","KOR","XKX","TWN","PSE","ERI","VEN","PRK","BOL","LKA")]); print([c["iso"] for c in cs if not c["hauptstadt"] or c["ew"]<=0 or c["bip"]<=0 or c["iso2"]=="-99"]); print({c["kontinent"] for c in cs})
