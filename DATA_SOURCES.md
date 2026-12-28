# Datenquellen

Datenstand der App: **28. Dezember 2026**. Maschinenlesbar mit Prüfsummen, Abrufdatum, Berichtszeitraum und Lizenz: [`docs/datenmanifest.json`](docs/datenmanifest.json). Was sich gegenüber 1.0.2 geändert hat und was offen ist: [`DATA_UPDATE_REPORT.md`](DATA_UPDATE_REPORT.md).

## Ausgangslagen

| snapshotId | asOfDate | Titel |
|---|---|---|
| `2024` | 01.01.2024 | Ampeljahr |
| `2025` | 01.01.2025 | Vor der Neuwahl |
| `202505` | 07.05.2025 | Nach der Kanzlerwahl |
| `202612` | 28.12.2026 | Aktuelle Lage (empfohlen) |

Ein freies Datum verwendet die letzte Ausgangslage, die nicht später liegt. Startet das Spiel nicht genau an einem Stichtag, rechnet die Simulation die Tage dazwischen selbst und die App kennzeichnet das als Alternativgeschichte. Laufende Spielstände behalten ihre Ausgangslage; neue Daten gelten nur für neue Laufbahnen.

## Datensätze

| Datensatz | Inhalt | Quelle | Berichtszeitraum | Einordnung | Lizenz |
|---|---|---|---|---|---|
| `szenarien` | Vier datierte Ausgangslagen | eigene Zusammenstellung | Stichtage | Text eigen | eigene Texte |
| `personen` | 1.276 Personen mit öffentlichem Amt oder Mandat: Name, Geburtsdatum, Land | [Deutscher Bundestag, Stammdaten aller Abgeordneten; Bundesrat; Wikidata (Geburtsdaten)](https://www.bundestag.de/services/opendata) | 2024-01-01 bis 2026-12-28 | amtlich; ein Geburtstag geschätzt (Petra Olschowski, nur Jahr bekannt) | Bundestag Open Data; CC0 (Wikidata) |
| `amtszeiten` | 565 Amtszeiten mit Beginn, Ende und Quellenkürzel je Zeile | [bt Bundestag; br Bundesrat und Landesregierungen; breg Bundesregierung; lt Landtage; wd Wikidata; partei Parteiseiten; presse Meldung](https://www.bundesregierung.de/breg-de/bundesregierung/bundeskabinett) | 2024-01-01 bis 2026-12-28 | amtlich, wd und presse nicht amtlich; Landesministerien der Quelle br nur für 2026-12-28 | Tatsachenangaben; CC0 (Wikidata) |
| `abgeordnete` | Alle Mandate der 20. und 21. Wahlperiode mit Fraktion, Wahlkreis oder Liste und Ausschuss | [Deutscher Bundestag, Stammdaten aller Abgeordneten](https://www.bundestag.de/services/opendata) | 2024-01-01 bis 2026-12-28 | amtlich | Bundestag Open Data |
| `ergebnis_bt25` | Endgültiges Ergebnis der Bundestagswahl 2025 je Wahlkreis, Erst- und Zweitstimmen | [Die Bundeswahlleiterin, Wiesbaden (kerg2)](https://www.bundeswahlleiterin.de/bundestagswahlen/2025/ergebnisse/opendata.html) | Wahltag 2025-02-23 | amtlich, nicht gerundet | dl-de/by-2-0 |
| `wahlkreise` | 299 Wahlkreise: Ergebnis 2021 umgerechnet auf den Zuschnitt 2025, Strukturdaten | [Die Bundeswahlleiterin, Wiesbaden](https://www.bundeswahlleiterin.de/bundestagswahlen/2025/wahlkreiseinteilung.html) | Wahltag 2021-09-26; Strukturdaten 2024 | amtlich, Umrechnung durch die Bundeswahlleiterin | dl-de/by-2-0 |
| `karte_de` | Umrisse der Wahlkreise und Länder | [Die Bundeswahlleiterin; © GeoBasis-DE / BKG 2024](https://www.bundeswahlleiterin.de/bundestagswahlen/2025/wahlkreiseinteilung/downloads.html) | 2024 | amtlich, vereinfacht | dl-de/by-2-0 |
| `gemeinden` | Auswahl spielbarer Orte mit Einwohnerzahl und Wahlkreis | [Die Bundeswahlleiterin (Zuordnung)](https://www.bundeswahlleiterin.de/bundestagswahlen/2025/wahlkreiseinteilung.html) | Ende 2023 | Zuordnung amtlich, Einwohner gerundet, Kommunalwahltermine teils modelliert | dl-de/by-2-0 |
| `landtage` | Ergebnisse, Sitze, Regierungen und Wahltermine der 16 Länder je Stichtag | Landeswahlleitungen und Landtage | letzte Wahl vor dem Stichtag | amtlich; BW und RP 2026 vorläufiges Endergebnis; spätere Wahltermine nach Wahlperiode geschätzt | Tatsachenangaben |
| `laenderdaten` | Bevölkerung und BIP der Länder | [Eurostat demo_r_d2jan, nama_10r_2gdp](https://ec.europa.eu/eurostat/databrowser/view/nama_10r_2gdp) | je Zeile angegeben | amtlich | Eurostat, Weiterverwendung mit Quellenangabe |
| `parteien` | Mitglieder, Umfragemittel, Positionen | [Parteiangaben; Umfragen: Mittel der letzten Erhebungen der Institute laut wahlrecht.de](https://www.wahlrecht.de/umfragen/) | Feldzeiten je Erhebung in tools/daten/umfragen_mittel.json | Umfragen gemittelt; Mitglieder gerundet, 202612 für CDU, CSU, SPD, Grüne fortgeschrieben; CDU/CSU-Aufteilung, BSW 2024, Kasse und Positionen modelliert | Tatsachenangaben, eigene Zusammenfassungen |
| `wirtschaft` | Konjunktur, Arbeitsmarkt, Staatsschulden, Bundeshaushalt, Personal der Bundeswehr; Quelle, Zeitraum und Einordnung je Zeile | [Eurostat; Destatis; Bundesagentur für Arbeit; EZB; BMF/Bundestag; Bundeswehr](https://www.bundeshaushalt.de/) | je Zeile angegeben | je Zeile: amtlich, gerundet, geschätzt oder modelliert | Eurostat, Weiterverwendung mit Quellenangabe; Tatsachenangaben |
| `laender_welt` | 202 Staaten und Gebiete einschließlich Deutschland, Jahresreihen 2022 bis 2025, Regierungsspitze je Stichtag | [Weltbank (WDI); Wikidata; Natural Earth](https://databank.worldbank.org/source/world-development-indicators) | 2022 bis 2025, je Wert das Jahr vor dem Stichtag | amtliche Reihen; fehlende Werte bleiben leer und werden als geschätzt gezeigt; Vertrauen und Handelsgewicht modelliert | CC BY 4.0; CC0; gemeinfrei |
| `karte_welt` | Umrisse, 1:10 Mio. | [Natural Earth, Fassung „Germany point of view“](https://www.naturalearthdata.com/) | 5.1.1 | vereinfacht | gemeinfrei |

In `wirtschaft.txt` steht zu jeder einzelnen Größe Einheit, Einordnung, Quelle und Berichtszeitraum je Stichtag; in `amtszeiten.txt` zu jeder Amtszeit Beginn, Ende und Quelle.

Pflichtangaben: Die Bundeswahlleiterin, Wiesbaden 2024/2025, [Datenlizenz Deutschland – Namensnennung – Version 2.0](https://www.govdata.de/dl-de/by-2-0). © GeoBasis-DE / BKG 2024. The World Bank, World Development Indicators, CC BY 4.0. Quelle: Eurostat. Die Daten wurden zusammengefasst und die Geometrien vereinfacht.

## Neu erzeugen und prüfen

```bash
python3 -I tools/wikidata_abfragen.py tools/abfragen/l_P6.rq <rohdaten>/l_P6.json   # je Abfrage
python3 -I tools/umfragen_mitteln.py                                                # Mittel je Stichtag
python3 -I tools/build_snapshots.py <rohdaten> .                                    # Personen, Ämter, Mandate, Wahl 2025, Länder, Staaten
python3 -I tools/manifest.py . <rohdaten>                                           # Manifest mit Prüfsummen
python3 -I tools/manifest.py . --pruefen                                            # Validierung
./gradlew :sim:test --tests '*DatenTest*' --tests '*SzenarioTest*'
```

Die Rohdateien liegen nicht im Repository. Ihre Prüfsummen stehen im Manifest unter `rohdaten`. Von Hand geprüfte Ämter stehen mit Quelle in `tools/daten/aemter_kuratiert.txt`.

## Modellgrenzen

- **Wahlrecht 2024:** Der Start 2024 rechnet mit der Reform 2023 ohne Grundmandatsklausel; ab dem Urteil vom 30. Juli 2024 gilt die Klausel wieder. Der Bundestag des Jahres 2024 hat seine damalige Größe.
- **Länder:** Wahlperioden, Hürden und Sitzzahlen je Stichtag, bei simulierten Wahlen aber kein Überhang und Ausgleich und kein Kumulieren.
- **Hamburg und Berlin:** Bezirke wählen Bezirksversammlung oder BVV. Die Leitung bestimmt die Mehrheit dort, es gibt keine Direktwahl.
- **Landesministerien:** belegt nur für den 28.12.2026. In den drei früheren Ausgangslagen stehen dort fiktive Personen.
- **Fraktionsspitzen der Landtage und Bezirksamtsleitungen:** bis auf Berlin (Linke) und Hamburg (CDU) fiktiv.
- **Fähigkeiten realer Personen:** einheitliche neutrale Werte. Das Spiel bewertet niemanden.
- **Umfragen im Spiel:** Der Startwert ist das Mittel veröffentlichter Umfragen, alles Spätere stammt von erfundenen Instituten. Werte einzelner Länder sind aus dem Bundesmittel und der letzten Wahl im Land berechnet, keine Landesumfragen.
- **Kreditrahmen:** Finanzielle Transaktionen und Rücklagen sind nicht modelliert. Ein vor Spielbeginn beschlossener Haushalt kann deshalb über der Grenze liegen, die das Modell für neue Haushalte zieht; die App weist darauf hin.
- **Strittige Gebiete:** Darstellung nach der deutschen Sichtweise von Natural Earth, mit Hinweis im Länderprofil.
