"""Erzeugt oder prüft docs/datenmanifest.json.

Aufruf:  python3 -I tools/manifest.py <repo> [<rohdatenordner>]     erzeugen; Prüfsummen der Rohdaten nur mit Ordner
         python3 -I tools/manifest.py <repo> --pruefen              Prüfsummen, Kennungen, Fremdschlüssel, Summen, Wertebereiche
"""
import collections, hashlib, json, os, sys
repo = sys.argv[1]; D = "sim/src/main/resources/data"
SCHEMA = 2; ABRUF = "2026-12-28"
SZ = [("2024", "2024-01-01"), ("2025", "2025-01-01"), ("202505", "2025-05-07"), ("202612", "2026-12-28")]
def sha(p): return hashlib.sha256(open(p, "rb").read()).hexdigest()
def zeilen(n): return [z.rstrip("\n").split("|") for z in open(f"{repo}/{D}/{n}", encoding="utf-8") if z.strip() and not z.startswith("#")]

BY = "dl-de/by-2-0"; TAT = "Tatsachenangaben"
# id, Datei, Inhalt, Quelle, URL, Berichtszeitraum, Einheit, Einordnung, Lizenz, Umwandlung, Stichtage
SAETZE = [
 ("szenarien", "szenarien.txt", "Vier datierte Ausgangslagen", "eigene Zusammenstellung", "", "Stichtage", "-", "Text eigen", "eigene Texte", "von Hand", "alle"),
 ("personen", "personen.txt", "1.276 Personen mit öffentlichem Amt oder Mandat: Name, Geburtsdatum, Land", "Deutscher Bundestag, Stammdaten aller Abgeordneten; Bundesrat; Wikidata (Geburtsdaten)", "https://www.bundestag.de/services/opendata", "2024-01-01 bis 2026-12-28", "-", "amtlich; ein Geburtstag geschätzt (Petra Olschowski, nur Jahr bekannt)", "Bundestag Open Data; CC0 (Wikidata)", "tools/build_snapshots.py", "alle"),
 ("amtszeiten", "amtszeiten.txt", "565 Amtszeiten mit Beginn, Ende und Quellenkürzel je Zeile", "bt Bundestag; br Bundesrat und Landesregierungen; breg Bundesregierung; lt Landtage; wd Wikidata; partei Parteiseiten; presse Meldung", "https://www.bundesregierung.de/breg-de/bundesregierung/bundeskabinett", "2024-01-01 bis 2026-12-28", "-", "amtlich, wd und presse nicht amtlich; Landesministerien der Quelle br nur für 2026-12-28", f"{TAT}; CC0 (Wikidata)", "tools/build_snapshots.py aus tools/daten/aemter_kuratiert.txt", "alle"),
 ("abgeordnete", "abgeordnete.txt", "Alle Mandate der 20. und 21. Wahlperiode mit Fraktion, Wahlkreis oder Liste und Ausschuss", "Deutscher Bundestag, Stammdaten aller Abgeordneten", "https://www.bundestag.de/services/opendata", "2024-01-01 bis 2026-12-28", "-", "amtlich", "Bundestag Open Data", "tools/build_snapshots.py", "alle"),
 ("ergebnis_bt25", "ergebnis_bt25.json", "Endgültiges Ergebnis der Bundestagswahl 2025 je Wahlkreis, Erst- und Zweitstimmen", "Die Bundeswahlleiterin, Wiesbaden (kerg2)", "https://www.bundeswahlleiterin.de/bundestagswahlen/2025/ergebnisse/opendata.html", "Wahltag 2025-02-23", "Stimmen", "amtlich, nicht gerundet", BY, "tools/build_snapshots.py", "202505, 202612"),
 ("wahlkreise", "wahlkreise.json", "299 Wahlkreise: Ergebnis 2021 umgerechnet auf den Zuschnitt 2025, Strukturdaten", "Die Bundeswahlleiterin, Wiesbaden", "https://www.bundeswahlleiterin.de/bundestagswahlen/2025/wahlkreiseinteilung.html", "Wahltag 2021-09-26; Strukturdaten 2024", "Stimmen, Personen, Prozent, EUR", "amtlich, Umrechnung durch die Bundeswahlleiterin", BY, "tools/build_wahlkreise.py", "2024, 2025; Strukturdaten alle"),
 ("karte_de", "karte_de.json", "Umrisse der Wahlkreise und Länder", "Die Bundeswahlleiterin; © GeoBasis-DE / BKG 2024", "https://www.bundeswahlleiterin.de/bundestagswahlen/2025/wahlkreiseinteilung/downloads.html", "2024", "Bildkoordinaten", "amtlich, vereinfacht", BY, "tools/build_wahlkreise.py", "alle"),
 ("gemeinden", "gemeinden.txt", "Auswahl spielbarer Orte mit Einwohnerzahl und Wahlkreis", "Die Bundeswahlleiterin (Zuordnung)", "https://www.bundeswahlleiterin.de/bundestagswahlen/2025/wahlkreiseinteilung.html", "Ende 2023", "Personen", "Zuordnung amtlich, Einwohner gerundet, Kommunalwahltermine teils modelliert", BY, "tools/build_gemeinden.py", "alle"),
 ("landtage", "landtage.txt", "Ergebnisse, Sitze, Regierungen und Wahltermine der 16 Länder je Stichtag", "Landeswahlleitungen und Landtage", "", "letzte Wahl vor dem Stichtag", "Prozent, Sitze", "amtlich; BW und RP 2026 vorläufiges Endergebnis; spätere Wahltermine nach Wahlperiode geschätzt", TAT, "von Hand", "alle"),
 ("laenderdaten", "laenderdaten.txt", "Bevölkerung und BIP der Länder", "Eurostat demo_r_d2jan, nama_10r_2gdp", "https://ec.europa.eu/eurostat/databrowser/view/nama_10r_2gdp", "je Zeile angegeben", "Personen, Mrd. EUR", "amtlich", "Eurostat, Weiterverwendung mit Quellenangabe", "tools/build_snapshots.py", "alle"),
 ("parteien", "parteien.txt", "Mitglieder, Umfragemittel, Positionen", "Parteiangaben; Umfragen: Mittel der letzten Erhebungen der Institute laut wahlrecht.de", "https://www.wahlrecht.de/umfragen/", "Feldzeiten je Erhebung in tools/daten/umfragen_mittel.json", "Personen, Prozent, Skala -100..100", "Umfragen gemittelt; Mitglieder gerundet, 202612 für CDU, CSU, SPD, Grüne fortgeschrieben; CDU/CSU-Aufteilung, BSW 2024, Kasse und Positionen modelliert", f"{TAT}, eigene Zusammenfassungen", "tools/umfragen_mitteln.py", "alle"),
 ("wirtschaft", "wirtschaft.txt", "Konjunktur, Arbeitsmarkt, Staatsschulden, Bundeshaushalt, Personal der Bundeswehr; Quelle, Zeitraum und Einordnung je Zeile", "Eurostat; Destatis; Bundesagentur für Arbeit; EZB; BMF/Bundestag; Bundeswehr", "https://www.bundeshaushalt.de/", "je Zeile angegeben", "je Zeile angegeben", "je Zeile: amtlich, gerundet, geschätzt oder modelliert", "Eurostat, Weiterverwendung mit Quellenangabe; Tatsachenangaben", "von Hand aus Abrufen", "alle"),
 ("laender_welt", "laender_welt.json", "202 Staaten und Gebiete einschließlich Deutschland, Jahresreihen 2022 bis 2025, Regierungsspitze je Stichtag", "Weltbank (WDI); Wikidata; Natural Earth", "https://databank.worldbank.org/source/world-development-indicators", "2022 bis 2025, je Wert das Jahr vor dem Stichtag", "Personen, Mrd. USD nominal, Prozent", "amtliche Reihen; fehlende Werte bleiben leer und werden als geschätzt gezeigt; Vertrauen und Handelsgewicht modelliert", "CC BY 4.0; CC0; gemeinfrei", "tools/build_welt.py, tools/build_snapshots.py", "alle"),
 ("karte_welt", "karte_welt.json", "Umrisse, 1:10 Mio.", "Natural Earth, Fassung „Germany point of view“", "https://www.naturalearthdata.com/", "5.1.1", "Bildkoordinaten", "vereinfacht", "gemeinfrei", "tools/build_welt.py", "alle"),
]
UNVERAENDERT = {"wahlkreise", "karte_de", "gemeinden", "karte_welt"}
ROH = {
 "mdb.zip": "Deutscher Bundestag, MdB-Stammdaten (XML)", "bralle.html": "Bundesrat, Mitgliederliste", "br.json": "daraus mit tools/lies_bundesrat.py", "kab.html": "Bundesregierung, Kabinettseite",
 "kerg2.csv": "Bundeswahlleiterin, endgültiges Ergebnis 2025", "wb.json": "Weltbank, WDI-API", "laender_de.json": "Eurostat-API", "umfragen.json": "wahlrecht.de, veröffentlichte Erhebungen",
 "umfr_mittel.json": "daraus mit tools/umfragen_mitteln.py", "hg2026.txt": "Haushaltsgesetz 2026, Gesamtplan", "bh_2027_Gesamtplan_und_Uebersichten.pdf": "Bundeshaushalt 2027, Gesamtplan", "bh_2026_Gesamtplan_und_Uebersichten.pdf": "Bundeshaushalt 2026, Gesamtplan",
 "l_P6.json": "Wikidata, tools/abfragen/l_P6.rq", "l_P35.json": "Wikidata, tools/abfragen/l_P35.rq", "pers.json": "Wikidata, tools/abfragen/pers.rq", "pers2.json": "Wikidata, tools/abfragen/pers2.rq", "ob.json": "Wikidata, tools/abfragen/ob.rq", "ob2.json": "Wikidata, tools/abfragen/ob2.rq", "ob3.json": "Wikidata, tools/abfragen/ob3.rq",
}

def pruefen():
    m = json.load(open(f"{repo}/docs/datenmanifest.json", encoding="utf-8")); f = []
    for d in m["datensaetze"]:
        p = f"{repo}/{d['datei']}"
        if not os.path.exists(p): f.append(f"fehlt: {d['datei']}")
        elif sha(p) != d["sha256"]: f.append(f"Prüfsumme weicht ab: {d['datei']}")
    da = {d["datei"].split("/")[-1] for d in m["datensaetze"]}
    pers = zeilen("personen.txt"); ids = [a[0] for a in pers]; menge = set(ids)
    f += [f"Person doppelt: {i}" for i, n in collections.Counter(ids).items() if n > 1]
    f += [f"Geburtsdatum: {a[0]} {a[3]}" for a in pers if not "1920-01-01" <= a[3] <= "2008-12-31"]
    par = {a[0] for a in zeilen("parteien.txt")} | {"", "parteilos"}
    for a in zeilen("amtszeiten.txt"):
        if a[0] not in menge: f.append(f"Amt ohne Person: {a[0]}")
        if a[1] not in par: f.append(f"unbekannte Partei: {a[1]} bei {a[0]}")
        if a[3] and a[4] and a[3] > a[4]: f.append(f"Amtsende vor Beginn: {a}")
        if a[3] > ABRUF: f.append(f"Amtsbeginn nach dem Abruf: {a}")
    for a in zeilen("landtage.txt"):
        if len(a) < 12: continue
        summe = sum(int(x.split()[1]) for x in a[10].split(",")); proz = sum(float(x.split()[1]) for x in a[9].split(","))
        if summe < int(a[4]) - 1: f.append(f"{a[0]} {a[6]}: {summe} Sitze bei Regelgröße {a[4]}")
        if not 70 <= proz <= 100.5: f.append(f"{a[0]} {a[6]}: {proz} Prozent")
    if len({a[0] for a in zeilen("landtage.txt")}) != 16: f.append("nicht 16 Länder")
    wk = json.load(open(f"{repo}/{D}/ergebnis_bt25.json")); wk = wk if isinstance(wk, list) else wk.get("wk", wk)
    if len(wk) != 299: f.append(f"{len(wk)} statt 299 Wahlkreise")
    welt = json.load(open(f"{repo}/{D}/laender_welt.json"))
    if len({x["iso"] for x in welt}) != len(welt): f.append("Staat doppelt")
    f += [f"negative Bevölkerung: {x['iso']}" for x in welt if x["ew"] <= 0 or any((r[0] or 0) < 0 for r in x.get("reihe", {}).values())]
    print("\n".join(f) if f else f"Daten geprüft: {len(ids)} Personen, {len(zeilen('amtszeiten.txt'))} Amtszeiten, {len(wk)} Wahlkreise, {len(welt)} Staaten und Gebiete, {len(da)} Dateien. Keine Mängel."); sys.exit(1 if f else 0)

if "--pruefen" in sys.argv: pruefen()
alt = f"{repo}/docs/datenmanifest.json"; roh = []
if len(sys.argv) > 2:
    for n, q in ROH.items():
        p = f"{sys.argv[2]}/{n}"
        if os.path.exists(p): roh.append({"datei": n, "quelle": q, "abruf": ABRUF, "byte": os.path.getsize(p), "sha256": sha(p)})
elif os.path.exists(alt): roh = json.load(open(alt, encoding="utf-8")).get("rohdaten", [])
saetze = [dict(id=i, datei=f"{D}/{f}", inhalt=inh, quelle=q, url=u, abruf=ABRUF if i not in UNVERAENDERT else "vor 1.1.0, unverändert übernommen", berichtszeitraum=z, einheit=e, einordnung=o, lizenz=l, umwandlung=w, stichtage=st, sha256=sha(f"{repo}/{D}/{f}")) for i, f, inh, q, u, z, e, o, l, w, st in SAETZE]
json.dump({"projekt": "Politican", "version": "1.1.0", "schemaVersion": SCHEMA, "abruf": ABRUF, "hinweis": "Startwerte. Alles nach dem Startdatum ist Simulation.",
  "snapshots": [{"snapshotId": a, "asOfDate": b, "schemaVersion": SCHEMA} for a, b in SZ], "datensaetze": saetze, "rohdaten": roh}, open(alt, "w", encoding="utf-8"), ensure_ascii=False, indent=1)
print(len(saetze), "Datensätze,", len(roh), "Rohdateien")
