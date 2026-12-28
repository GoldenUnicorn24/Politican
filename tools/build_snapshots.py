"""Erzeugt die datierten Personen-, Amts-, Wahl- und Länderdaten für alle Startszenarien.

Aufruf:  python3 -I tools/build_snapshots.py <rohdatenordner> <repo>

Rohdaten (Abruf 28.12.2026, Prüfsummen im Manifest):
  mdb/MDB_STAMMDATEN.XML  Deutscher Bundestag, Open Data
  br.json                 Mitgliederliste des Bundesrates (tools/lies_bundesrat.py)
  kerg2.csv               Bundeswahlleiterin, endgültiges Ergebnis der Bundestagswahl 2025
  wb.json                 Weltbank, World Development Indicators
  l_P6.json, l_P35.json   Wikidata, Regierungschefs und Staatsoberhäupter mit Amtszeiten
  pers.json, pers2.json   Wikidata, Geburtsdaten und Geschlecht der Landesregierungsmitglieder
  laender_de.json         Eurostat, Bevölkerung und BIP der Länder
Es wird nichts erfunden: Fehlt ein Wert, bricht das Skript ab oder er landet als "geschätzt" in der Lückenliste.
"""
import collections, csv, hashlib, json, re, sys, unicodedata
import xml.etree.ElementTree as ET
raw, repo = sys.argv[1], sys.argv[2]
res = f"{repo}/sim/src/main/resources/data"; quelle = f"{repo}/tools/daten"
luecken = []
STICHTAGE = {2024: "2024-01-01", 2025: "2025-01-01", 202505: "2025-05-07", 202612: "2026-12-28"}
PARTEI = {"CDU": "cdu", "CSU": "csu", "SPD": "spd", "BÜNDNIS 90/DIE GRÜNEN": "gru", "FREIE WÄHLER": "fw", "FDP": "fdp", "AfD": "afd", "DIE LINKE.": "lin", "DIE LINKE": "lin", "BSW": "bsw", "SSW": "ssw", "Thüringen.Gerecht": "tge"}
LAENDER = "BW BY BE BB HB HH HE MV NI NW RP SL SN ST SH TH".split()

def iso(d): return "-".join(reversed(d.split("."))) if d else ""
def zeilen(p): return [z.rstrip("\n").split("|") for z in open(p, encoding="utf-8") if z.strip() and not z.startswith("#")]
def slug(s):
    for a, b in (("ä", "ae"), ("ö", "oe"), ("ü", "ue"), ("ß", "ss"), ("ı", "i")): s = s.lower().replace(a, b)
    return re.sub("[^a-z]", "", unicodedata.normalize("NFKD", s).encode("ascii", "ignore").decode())
def aktiv(v, b, t): return (not v or v <= t) and (not b or b > t)

# ------------------------------------------------------------------ Personen: bisherige Liste, Zusatzliste, Bundestag
person = collections.OrderedDict()   # id -> [vor, nach, geb, g, land]
partei_alt = {}
for a in zeilen(f"{quelle}/personen_bestand.txt"): person[a[0]] = [a[1], a[2], a[3], a[4], a[6]]; partei_alt[a[0]] = a[5].rstrip(">")
wd = collections.defaultdict(dict)
for f in ("pers.json", "pers2.json"):
    for x in json.load(open(f"{raw}/{f}")):
        if x.get("geb"): wd[x["l"]].setdefault(x["p"].split("/")[-1], (x["geb"][:10], "w" if x.get("g", "").endswith("Q6581072") else "m", x.get("partei", "") or "", x.get("d", "") or ""))
# Mehrdeutige Namen: von Hand anhand der amtlichen Biografie zugeordnet.
FEST = {"Christian Dürr": "Q102641", "Martin Hagen": "Q50413517", "Josef Schmid": "Q1705661", "Aminata Touré": "Q32165079", "Matthias Büttner": "Q23560433"}
ALIAS = {"Alexander Lorz": "Ralph Alexander Lorz", "Cansel Kiziltepe": "Cansel Kızıltepe", "Kerstin von der Decken": "Kerstin Odendahl", "Rudolf Hoogvliet": "Rudi Hoogvliet"}
OHNE = {"Petra Olschowski": ("1965-07-01", "w")}   # nur Geburtsjahr öffentlich gefunden
def ausWd(name):
    k = wd.get(ALIAS.get(name, name))
    if not k:
        if name in OHNE: luecken.append(f"Geburtstag geschätzt (nur Jahr bekannt): {name}"); return OHNE[name]
        raise SystemExit(f"Kein Geburtsdatum für {name}")
    q = FEST.get(name) or (next(iter(k)) if len(k) == 1 else None)
    if q is None: raise SystemExit(f"Mehrdeutig: {name} {k}")
    return k[q][0], k[q][1]
for a in zeilen(f"{quelle}/personen_zusatz.txt"):
    geb = ausWd(f"{a[1]} {a[2]}")[0] if a[3] == "wd" else a[3]
    person[a[0]] = [a[1], a[2], geb, a[4], a[5]]
nachName = {(slug(p[0].split()[0]), slug(p[1])): i for i, p in person.items()}
KURZ = {("patrick", "schnieder"): "pschnieder", ("steffen", "bilger"): "bilger", ("carsten", "schneider"): "cschneider", ("nina", "warken"): "warken", ("alois", "rainer"): "rainer", ("reem", "alabaliradovan"): "alabali", ("verena", "hubertz"): "hubertz", ("johann", "wadephul"): "wadephul", ("franziska", "hoppermann"): "hoppermann", ("tim", "kluessendorf"): "kluessendorf", ("luigi", "pantisano"): "pantisano"}
nachName.update(KURZ)

wurzel = ET.parse(f"{raw}/mdb/MDB_STAMMDATEN.XML").getroot(); stand_mdb = wurzel.findtext("VERSION")
AUSSCH = {"Haushaltsausschuss": "haushalt", "Ausschuss für Arbeit und Soziales": "arbeit", "Innenausschuss": "inneres", "Ausschuss für Inneres und Heimat": "inneres", "Ausschuss für Wirtschaft und Energie": "wirtschaft", "Wirtschaftsausschuss": "wirtschaft", "Verteidigungsausschuss": "verteidigung", "Auswärtiger Ausschuss": "aussen",
    "Ausschuss für Bildung, Familie, Senioren, Frauen und Jugend": "bildung", "Ausschuss für Bildung, Forschung und Technikfolgenabschätzung": "bildung", "Ausschuss für Gesundheit": "gesundheit", "Verkehrsausschuss": "verkehr", "Ausschuss für Umwelt, Klimaschutz, Naturschutz und nukleare Sicherheit": "umwelt", "Ausschuss für Umwelt, Naturschutz, nukleare Sicherheit und Verbraucherschutz": "umwelt",
    "Ausschuss für die Angelegenheiten der Europäischen Union": "europa", "Ausschuss für Recht und Verbraucherschutz": "recht", "Rechtsausschuss": "recht", "Finanzausschuss": "finanzen", "Ausschuss für Digitales und Staatsmodernisierung": "digital", "Ausschuss für Digitales": "digital", "Ausschuss für Forschung, Technologie, Raumfahrt und Technikfolgenabschätzung": "forschung",
    "Ausschuss für Menschenrechte und humanitäre Hilfe": "menschenrechte", "Ausschuss für Wohnen, Stadtentwicklung, Bauwesen und Kommunen": "bauen", "Petitionsausschuss": "petition", "Ausschuss für Sport und Ehrenamt": "sport", "Sportausschuss": "sport", "Ausschuss für Landwirtschaft, Ernährung und Heimat": "landwirtschaft", "Ausschuss für Ernährung und Landwirtschaft": "landwirtschaft",
    "Ausschuss für Tourismus": "tourismus", "Ausschuss für wirtschaftliche Zusammenarbeit und Entwicklung": "entwicklung", "Ausschuss für Kultur und Medien": "kultur", "Ausschuss für Wahlprüfung, Immunität und Geschäftsordnung": "wahlpruefung", "Ausschuss für Wahlprüfung, Immunität u. Geschäftsordnung": "wahlpruefung", "Ausschuss für Klimaschutz und Energie": "energie", "Ausschuss für Familie, Senioren, Frauen und Jugend": "familie"}
MINI = {"Bundeskanzleramt": "kanzleramt", "Bundesministerium der Justiz": "justiz", "Bundesministerium für Umwelt": "umwelt", "Bundesministerium für Arbeit": "arbeit", "Bundesministerium für Wohnen": "bauen", "Bundesministerium für Wirtschaft und": "wirtschaft", "Bundesministerium für Digitales und Staats": "digital", "Bundesministerium des Innern": "inneres", "Auswärtiges Amt": "aussen", "Bundesministerium für Forschung": "bildung", "Bundesministerium für Bildung und Forschung": "bildung", "Bundesministerium für wirtschaftliche": "entwicklung", "Bundesministerium der Finanzen": "finanzen",
    "Bundesministerium für Bildung, Familie": "familie", "Bundesministerium für Familie": "familie", "Bundesministerium für Verkehr": "verkehr", "Bundesministerium für Digitales und Verkehr": "verkehr", "Bundesministerium für Gesundheit": "gesundheit", "Bundesministerium der Verteidigung": "verteidigung", "Bundesministerium für Landwirtschaft": "landwirtschaft", "Bundesministerium für Ernährung": "landwirtschaft"}
def fraktion(n):
    for a, b in (("Christlich Demokratischen", "union"), ("Sozialdemokrat", "spd"), ("GRÜNEN", "gru"), ("Freien Demokrat", "fdp"), ("Alternative", "afd"), ("Linke", "lin"), ("DIE LINKE", "lin"), ("BSW", "bsw"), ("Wagenknecht", "bsw")):
        if a in n: return b
    return ""
aemter = []      # (person, partei, funktion, von, bis, quelle)
mandate = []     # (person, partei, land, wk, art, von, bis, wp)
for m in wurzel.findall("MDB"):
    wps = [w for w in m.findall("WAHLPERIODEN/WAHLPERIODE") if w.findtext("WP") in ("20", "21")]
    if not wps: continue
    n = m.findall("NAMEN/NAME")[-1]; b = m.find("BIOGRAFISCHE_ANGABEN")
    vor = n.findtext("VORNAME").strip(); nach = " ".join(x for x in (n.findtext("ADEL") if False else "", n.findtext("PRAEFIX") or "", n.findtext("NACHNAME")) if x).strip()
    key = (slug(vor.split()[0]), slug(nach)); pid = nachName.get(key) or nachName.get((key[0], slug(n.findtext("NACHNAME"))))
    p = PARTEI.get(b.findtext("PARTEI_KURZ") or "", ""); land = next((w.findtext("LISTE") or w.findtext("WKR_LAND") for w in reversed(wps)), "") or ""
    if land not in LAENDER: land = next((w.findtext("WKR_LAND") for w in wps if (w.findtext("WKR_LAND") or "") in LAENDER), "BE")
    if pid is None or (pid in person and pid not in KURZ.values() and abs(int(person[pid][2][:4]) - int(b.findtext("GEBURTSDATUM")[-4:])) > 1): pid = "m" + m.findtext("ID")
    if pid not in person: person[pid] = [vor, nach, iso(b.findtext("GEBURTSDATUM")), "w" if b.findtext("GESCHLECHT") == "weiblich" else "m", land]
    elif person[pid][2] != iso(b.findtext("GEBURTSDATUM")): luecken.append(f"Geburtsdatum korrigiert: {vor} {nach} {person[pid][2]} -> {iso(b.findtext('GEBURTSDATUM'))}"); person[pid][2] = iso(b.findtext("GEBURTSDATUM"))
    for w in wps:
        art = {"Direktwahl": "D", "Landesliste": "L"}.get(w.findtext("MANDATSART"), "L"); wk = (w.findtext("WKR_NUMMER") or "") if w.findtext("WP") == "21" else ""
        l = w.findtext("LISTE") if (w.findtext("LISTE") or "") in LAENDER else (w.findtext("WKR_LAND") or land)
        frak = [(fraktion(i.findtext("INS_LANG")) or "-", iso(i.findtext("MDBINS_VON")), iso(i.findtext("MDBINS_BIS") or "")) for i in w.findall("INSTITUTIONEN/INSTITUTION") if i.findtext("INSART_LANG") == "Fraktion/Gruppe"]
        mandate.append((pid, p, l, wk, art, iso(w.findtext("MDBWP_VON")), iso(w.findtext("MDBWP_BIS") or ""), w.findtext("WP"), frak))
        for i in w.findall("INSTITUTIONEN/INSTITUTION"):
            a, ins, f, v, e = (i.findtext(x) or "" for x in ("INSART_LANG", "INS_LANG", "FKT_LANG", "FKTINS_VON", "FKTINS_BIS")); v, e = iso(v), iso(e); e = e or iso(w.findtext("MDBWP_BIS") or "")
            t = None
            if a == "Fraktion/Gruppe":
                fr = fraktion(ins)
                if f in ("Vorsitzende", "Vorsitzender"): t = f"FRAKTIONSVORSITZ:BT:{fr}"
                elif f.startswith("Erste") and "Geschäftsführer" in f: t = f"PGF:BT:{fr}"
                elif "tellv" in f and "Vorsitz" in f and "Geschäft" not in f: t = f"FRAKTIONSVORSTAND:BT:{fr}"
            elif a == "Ausschuss" and f.startswith("Vorsitzende"):
                if ins not in AUSSCH: luecken.append(f"Ausschuss ohne Zuordnung: {ins}")
                else: t = f"AUSSCHUSSVORSITZ:{AUSSCH[ins]}"
            elif a == "Deutscher Bundestag" and "Präsident" in f: t = "BTVIZE" if f.startswith("Vize") else None if "Alters" in f else "BTPRAESIDENT"
            elif a == "Ministerium" and (f.startswith("Parlamentarische") or f.startswith("Staatsminister")):
                r = next((MINI[k] for k in sorted(MINI, key=len, reverse=True) if ins.startswith(k)), None)
                if r is None: luecken.append(f"Ministerium ohne Zuordnung: {ins}")
                else: t = f"STAATSSEKRETAER:{r}"
            if t: aemter.append((pid, p, t, v, e, "bt"))

# ------------------------------------------------------------------ Kuratierte Ämter und Landesregierungen
kur = [tuple(z + [""] * (6 - len(z))) for z in zeilen(f"{quelle}/aemter_kuratiert.txt")]
for z in kur:
    if z[0] not in person: raise SystemExit(f"Unbekannte Person in aemter_kuratiert: {z[0]}")
aemter = [a for a in aemter if not (a[2].startswith("STAATSSEKRETAER") and any(k[0] == a[0] and k[2].startswith("MINISTER") and k[3] <= a[3] and a[3] for k in kur if k[3]))] + kur
RES = [("finanzen", "Finanz"), ("inneres", "Inner|Inneres|Innern"), ("bildung", "Kultus|Schule|Bildung|Unterricht"), ("wirtschaft", "Wirtschaft(?!s?wissen)"), ("gesundheit", "Gesundheit"), ("arbeit", "Arbeit|Soziales"), ("umwelt", "Umwelt|Landwirtschaft"), ("justiz", "Justiz"), ("soziales", "Soziales|Zusammenhalt|Familie")]
br = json.load(open(f"{raw}/br.json")); belegt = {(a[2].split(":")[1], a[2].split(":")[2]) for a in kur if a[2].startswith("LANDESMINISTER") and aktiv(a[3], a[4], STICHTAGE[202612])}
kurminister = {(a[0], a[2].split(":")[1]) for a in kur if a[2].startswith("LANDESMINISTER") and aktiv(a[3], a[4], STICHTAGE[202612])}
nr = collections.Counter(); titelvon = {}
for o in br:
    name = re.sub(r"^((Prof\.|Dr\.|R\.)\s*)+", "", o["name"]).strip(); l = o["land"]; am = [x for x in o["aemter"] if not re.match(r"^(Staatsminister|Hessische[r]? Staats|Stellvertret|2\. Stell|Zweite Stell|Bürgermeister(in)?$|Bürgermeister(in)? des|Erster Vize|Zweiter Vize|Präsident des Bundesrates|Bevollm)", x)]
    if any("Ministerpräsident" in x or "Regierende Bürgermeister" in x or "Präsident des Senats" in x for x in o["aemter"]) and not any(x.startswith(("Minister", "Senator")) for x in am if "Religions" not in x and "Kultur der Freien Hansestadt Bremen" not in x and "präsident" not in x): continue
    if name in ("Andreas Bovenschulte",): continue
    if not am or all(re.match("Staatssekret|Staatsrät|Staatsrat|Leiter der|Chef der Säch", x) for x in am): continue
    geb, g = None, None
    key = (slug(name.split()[0]), slug(" ".join(name.split()[1:]))); pid = nachName.get(key)
    if pid is None:
        geb, g = ausWd(name); teile = name.split(); i = next((k for k, x in enumerate(teile) if x in ("von", "der", "de")), len(teile) - 1)
        pid = next((k for k, v in person.items() if k.startswith("m1") and (slug(v[0].split()[0]), slug(v[1])) == (slug(teile[0]), slug(" ".join(teile[i:]))) and v[2] == geb), None)
        if pid is None: pid = "l_" + slug(name); person[pid] = [" ".join(teile[:i]), " ".join(teile[i:]), geb, g, l]
    p = PARTEI.get(o["partei"], "")
    if o["partei"] not in PARTEI and o["partei"] != "parteilos": raise SystemExit("Partei? " + o["partei"])
    text = re.sub(r"\s+(des Landes|der Freien|des Saarlandes|des Freistaat).*$", "", am[0]); text = re.sub(r"^(Bayerische[r]? |Sächsische[r]? |Thüringer |Niedersächsische[r]? |Hessische[r]? )", "", text).replace("Senatorin, Präses der Behörde", "Senatorin").replace("Senator, Präses der Behörde", "Senator")
    titelvon[(pid, l)] = text
    if (pid, l) in kurminister: continue
    voll = " ".join(am); r = next((k for k, m in RES if re.search(m, voll) and (l, k) not in belegt), None)
    if r is None: nr[l] += 1; r = f"m{nr[l]}"
    belegt.add((l, r)); aemter.append((pid, p, f"LANDESMINISTER:{l}:{r}", STICHTAGE[202612], "", "br"))
# In den 2024/2025-Szenarien nicht einzeln belegte Landesressorts besetzt das Spiel mit fiktiven Personen.

# ------------------------------------------------------------------ Ausgabe Personen und Amtszeiten
genutzt = {a[0] for a in aemter} | {m[0] for m in mandate}
with open(f"{res}/personen.txt", "w", encoding="utf-8") as f:
    f.write("# id|Vorname|Nachname|Geburtsdatum|Geschlecht|Land\n# Quellen: MdB-Stammdaten des Deutschen Bundestages, Mitgliederliste des Bundesrates, Wikidata (Geburtsdaten). Keine privaten Angaben.\n")
    for i, v in person.items():
        if i in genutzt: f.write("|".join([i] + v) + "\n")
with open(f"{res}/amtszeiten.txt", "w", encoding="utf-8") as f:
    f.write("# person|partei|Funktion|von|bis|Quelle|amtlicher Titel\n# leeres von = vor dem 01.01.2024, leeres bis = am 28.12.2026 im Amt. Landesministerien der Quelle br gelten nur für den Stichtag 28.12.2026.\n")
    sehen = set()
    for a in sorted(set(aemter), key=lambda a: (a[2].split(":")[0], a[2], a[3])):
        if a[4] and a[4] <= "2024-01-01": continue
        k = (a[0], a[2], a[3])
        if k in sehen: continue
        sehen.add(k); t = titelvon.get((a[0], a[2].split(":")[1]), "") if a[2].startswith("LANDESMINISTER") and not a[4] else ""
        f.write("|".join([*a[:6], t]) + "\n")
with open(f"{res}/abgeordnete.txt", "w", encoding="utf-8") as f:
    f.write("# person|partei|Land|Wahlkreis (21. WP)|D=direkt L=Liste|von|bis|Wahlperiode|Fraktionen (Kennung,von,bis;…)\n# Quelle: Deutscher Bundestag, MdB-Stammdaten. Ohne Familienstand, Religion und Nebentätigkeiten.\n")
    for m in mandate:
        if m[6] and m[6] <= "2024-01-01": continue
        f.write("|".join(m[:8]) + "|" + ";".join(",".join(x) for x in m[8] if not x[2] or x[2] > "2024-01-01") + "\n")

# ------------------------------------------------------------------ Bundestagswahl 2025: endgültiges Ergebnis je Wahlkreis
KP = {"CDU": "cdu", "CSU": "csu", "SPD": "spd", "GRÜNE": "gru", "FDP": "fdp", "AfD": "afd", "Die Linke": "lin", "BSW": "bsw", "FREIE WÄHLER": "fw", "SSW": "ssw"}
wk = {}; bund = {"zweit": collections.Counter()}
ls = open(f"{raw}/kerg2.csv", encoding="utf-8-sig").read().splitlines(); st = next(i for i, z in enumerate(ls) if z.startswith("Wahlart;"))
for r in csv.DictReader(ls[st:], delimiter=";"):
    n = int(r["Anzahl"]) if r["Anzahl"] else 0
    if r["Gebietsart"] == "Bund" and r["Gruppenart"] == "Partei" and r["Stimme"] == "2": bund["zweit"][KP.get(r["Gruppenname"], "son")] += n
    if r["Gebietsart"] != "Wahlkreis": continue
    k = wk.setdefault(int(r["Gebietsnummer"]), {"nr": int(r["Gebietsnummer"]), "wb": 0, "waehler": 0, "erst": collections.Counter(), "zweit": collections.Counter()})
    if r["Gruppenname"] == "Wahlberechtigte": k["wb"] = n
    elif r["Gruppenname"] == "Wählende": k["waehler"] = n
    elif r["Gruppenart"] in ("Partei", "Einzelbewerber/Wählergruppe") and r["Stimme"] in ("1", "2"): k["erst" if r["Stimme"] == "1" else "zweit"][KP.get(r["Gruppenname"], "son")] += n
direkt = {m[3]: m for m in mandate if m[7] == "21" and m[4] == "D" and m[5] == "2025-03-25"}
assert len(wk) == 299, len(wk)
for k in wk.values(): k["sitz"] = str(k["nr"]) in direkt or f"{k['nr']:03d}" in direkt
summe = sum((k["zweit"] for k in wk.values()), collections.Counter()); assert summe == bund["zweit"], "Wahlkreissummen weichen vom Bundesergebnis ab"
json.dump([{**k, "erst": dict(k["erst"]), "zweit": dict(k["zweit"])} for _, k in sorted(wk.items())], open(f"{res}/ergebnis_bt25.json", "w"), ensure_ascii=False, separators=(",", ":"))

# ------------------------------------------------------------------ Länder: Bevölkerung (1.1.) und BIP des letzten berichteten Jahres
ld = json.load(open(f"{raw}/laender_de.json"))
with open(f"{res}/laenderdaten.txt", "w") as f:
    f.write("# Land|Szenario|Bevölkerung|Stand|BIP Mrd. EUR|Berichtsjahr   Quelle: Eurostat demo_r_d2jan, nama_10r_2gdp\n")
    for l in LAENDER:
        for s, (ej, bj) in {2024: ("2024", "2022"), 2025: ("2025", "2023"), 202505: ("2025", "2023"), 202612: ("2025", "2024")}.items():
            f.write(f"{l}|{s}|{ld[l]['ew'][ej]}|{ej}-01-01|{ld[l]['bip'][bj] / 1000:.2f}|{bj}\n")

# ------------------------------------------------------------------ Welt: Zeitreihen 2022–2025 und Regierungsspitzen je Stichtag
welt = json.load(open(f"{raw}/laender_welt_alt.json")); wb = json.load(open(f"{raw}/wb.json"))
reihe = collections.defaultdict(lambda: collections.defaultdict(dict))
for g, l in wb.items():
    for i, j, v in l: reihe[i][j][g] = v
amt = collections.defaultdict(list)
for q in ("P6", "P35"):
    for x in json.load(open(f"{raw}/l_{q}.json")): amt[x["iso"], q].append((x.get("name") or x["p"].split("/")[-1], x.get("von", "")[:10], x.get("bis", "")[:10], x["rang"].endswith("PreferredRank")))
NAMEN = {"Q451791": "Giorgia Meloni", "Q1780398": "Ulf Kristersson", "Q5771800": "Claudia Sheinbaum", "Q11764394": "Luís Montenegro", "Q42478807": "Đuro Macut", "Q1058": "Narendra Modi", "Q57641": "Viktor Orbán", "Wladimir Wladimirowitsch Putin": "Wladimir Putin", "Shahbaz Sharif": "Shehbaz Sharif", "Kristrún Mjöll Frostadóttir": "Kristrún Frostadóttir"}
# Länder, deren verantwortliche Spitze das Staatsoberhaupt ist; Sonderfälle von Hand.
FEST_W = {"MAR": {202505: "Aziz Akhannouch", 202612: "Fatima Ezzahra El Mansouri"}, "CHE": {202505: "Karin Keller-Sutter", 202612: "Guy Parmelin"}, "SAU": {202505: "Mohammed bin Salman", 202612: "Mohammed bin Salman"}, "KOR": {202505: "Lee Ju-ho (geschäftsführend)", 202612: "Lee Jae-myung"}, "IRN": {202505: "Massud Peseschkian", 202612: "Massud Peseschkian"}, "SRB": {202505: "Đuro Macut", 202612: "Đuro Macut"}, "ALB": {202505: "Edi Rama", 202612: "Edi Rama"}, "IDN": {202505: "Prabowo Subianto", 202612: "Prabowo Subianto"}, "MEX": {202505: "Claudia Sheinbaum", 202612: "Claudia Sheinbaum"}, "BLR": {202505: "Aljaksandr Lukaschenka", 202612: "Aljaksandr Lukaschenka"}}
FRAU = {"Giorgia Meloni", "Mette Frederiksen", "Kristrún Frostadóttir", "Evika Siliņa", "Claudia Sheinbaum", "Sanae Takaichi", "Fatima Ezzahra El Mansouri", "Karin Keller-Sutter"}
def spitze(l, s):
    if l["iso"] in FEST_W: return FEST_W[l["iso"]][s]
    t = l["titel"]; q = "P35" if t.startswith(("Präsident", "Emir")) and l["iso"] != "CYP" else "P6"; d = STICHTAGE[s]
    k = sorted((x for x in amt[l["iso"], q] if x[1] and aktiv(x[1], x[2], d)), key=lambda x: x[1], reverse=True)
    if not k: FEHLER.append((l["iso"], s, amt[l["iso"], q])); return "?"
    return NAMEN.get(k[0][0], k[0][0])
def geschlecht(t, n):
    t = t.replace("/in", "")
    b = re.sub("in$", "", t) if t.endswith(("präsidentin", "ministerin", "Präsidentin")) else t
    return b + "in" if n in FRAU and not b.endswith(("Emir", "Taoiseach")) else b
fehlt = collections.Counter(); FEHLER = []
for l in welt:
    r = {}
    for j in (2022, 2023, 2024, 2025):
        x = reihe[l["iso"]].get(j, {}); w = [x.get("ew"), x.get("bip") and x["bip"] / 1e9, x.get("wachstum"), x.get("alq"), x.get("infl"), x.get("schulden"), x.get("wehr")]
        r[str(j)] = [None if v is None else int(v) if i == 0 else round(v, 2) for i, v in enumerate(w)]
        for i, v in enumerate(w): fehlt[j, i] += v is None
    l["reihe"] = r
    if l.get("spitze25"):
        l["spitzen"] = {"202505": spitze(l, 202505), "202612": spitze(l, 202612)}; l["titelNeu"] = geschlecht(l["titel"], l["spitzen"]["202612"])
if FEHLER: raise SystemExit(f"Regierungsspitzen fehlen: {FEHLER}")
json.dump(welt, open(f"{res}/laender_welt.json", "w"), ensure_ascii=False, separators=(",", ":"))

# ------------------------------------------------------------------ Bericht
bericht = {"abruf": "2026-12-28", "mdbStand": stand_mdb, "personen": len(genutzt), "amtszeiten": len(sehen), "luecken": sorted(set(luecken)),
    "sha256": {f: hashlib.sha256(open(f"{raw}/{f}", "rb").read()).hexdigest() for f in ("mdb/MDB_STAMMDATEN.XML", "br.json", "kerg2.csv", "wb.json", "l_P6.json", "l_P35.json", "pers.json", "pers2.json", "laender_de.json", "umfr_mittel.json")},
    "sitzeJeStichtag": {}, "weltOhneWert2025": {n: fehlt[2025, i] for i, n in enumerate(("Bevölkerung", "BIP", "Wachstum", "Arbeitslosigkeit", "Inflation", "Schulden", "Verteidigung"))}}
for s, t in STICHTAGE.items():
    c = collections.Counter(m[1] or "parteilos" for m in mandate if aktiv(m[5], m[6], t)); bericht["sitzeJeStichtag"][s] = {"gesamt": sum(c.values()), **dict(c.most_common())}
    d = collections.defaultdict(list)
    for a in set(aemter):
        if aktiv(a[3], a[4], t) and a[2].split(":")[0] in ("KANZLER", "MINISTER", "MP", "BUNDESPRAESIDENT", "BTPRAESIDENT", "PGF", "AUSSCHUSSVORSITZ"): d[a[2]].append(a[0])
    print(s, t, bericht["sitzeJeStichtag"][s]); print("  doppelt:", {k: v for k, v in d.items() if len(v) > 1}); print("  MP:", len([k for k in d if k.startswith("MP")]), "Minister:", sorted(k[9:] for k in d if k.startswith("MINISTER")))
json.dump(bericht, open(f"{quelle}/bericht.json", "w"), ensure_ascii=False, indent=1)
print(json.dumps({k: bericht[k] for k in ("personen", "amtszeiten", "weltOhneWert2025", "luecken")}, ensure_ascii=False, indent=1))
