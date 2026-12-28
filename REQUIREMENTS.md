# Abnahmematrix 1.1.0

**DONE** heißt: im Spiel erreichbar, verändert den Zustand oder ist als Nachweis vorhanden, und durch die genannte Stelle belegt. **PARTIAL** nennt, was fehlt. **NOT DONE** ist nicht umgesetzt. Die Kapitel folgen dem Master-Auftrag 1.1.0.

**Stand:** 60 Punkte, 38 DONE, 19 PARTIAL, 3 NOT DONE.

| Kap. | Anforderung | Status | Nachweis oder Lücke |
|---|---|---|---|
| 01 | Basis gewählt, SHA dokumentiert, eigene Branch | DONE | `docs/PLAN_1.1.0.md`; kein Merge, kein Force-Push |
| 02 | Szenario 01.01.2024, 01.01.2025, 07.05.2025, 28.12.2026 | DONE | `SzenarioTest` |
| 02 | Freies Datum auf letztem früheren Stand, gekennzeichnet | DONE | `Freies Datum nutzt den letzten frueheren Stand` |
| 02 | Keine Zukunftsdaten vor dem Stichtag | DONE | `Kein Datum und keine Partei aus der Zukunft` |
| 02 | Laufende Spielstände bleiben unverändert datiert | DONE | `Spielstaende aus Version 1_0_2 …` mit vier echten Ständen |
| 02 | Bundestag, Wahl 2025, Bundesregierung, Regierungschefs aus amtlichen Quellen | DONE | `Amtliche Wahl 2025 …`, `Bundestag stimmt …`, `Amtsinhaber …` |
| 02 | Wirtschaft, Haushalt, Bundeswehr je Kennzahl mit Quelle | **PARTIAL** | `wirtschaft.txt`; Haushalt 2025 fortgeschrieben, Personalstärke vor 2026 gerundet |
| 02 | Internationale Daten bis 2025 | **PARTIAL** | Lücken als geschätzt gezeigt; Staatsschulden meist geschätzt, Regierungsspitzen nur aus Wikidata; PPP, OECD und IWF nicht verwendet |
| 02 | Umfragen datiert und mit Instituten | DONE | `tools/daten/umfragen_mittel.json`, `Umfragen treffen das Mittel …` |
| 02 | Import- und Prüfskripte, Manifest mit Hash, Lizenz, snapshotId, asOfDate, schemaVersion | DONE | `tools/`, `docs/datenmanifest.json`, `tools/manifest.py --pruefen` |
| 02 | Wahlrecht je Stichtag | **PARTIAL** | 2024 und ab Urteil 2024 geprüft (`Wahlrecht haengt …`); Landtage ohne Überhang und Ausgleich, Ergebnis 2021 nicht nachgerechnet |
| 02 | Bezirke Hamburg und Berlin | DONE | `Bezirke in Hamburg und Berlin …` |
| 02 | Szenarioinformation in der App | DONE | Seite „Daten und Modell“, `alleSeitenOeffnen` |
| 03 | Audit und Fehlermatrix | DONE | `docs/PLAN_1.1.0.md` |
| 03 | Messung vorher und nachher | **PARTIAL** | Simulation, Laden und Speichern gemessen; Bildrate, Kaltstart und Scrollen nicht, kein Gerät verfügbar |
| 03 | Simulation im Hintergrund | **PARTIAL** | Zeitsprünge laufen im Hintergrund mit Abbruch; ein einzelner Tag läuft weiter auf dem Hauptthread |
| 04 | Geführter Einstieg, freiwillig | DONE | `Tagesplan.kt`, `heuteFuehrtZurHauptsache` |
| 04 | Neumitglied bis Mandat | DONE | `Beitritt Kandidatur Mandat …`, `docs/verlauf/neumitglied_seed_1.md` |
| 04 | Eigene Partei bis zur ersten Wahl | DONE | `Eigene Partei bis zur ersten Wahl`: 4 von 4 aktiven Läufen mit Mandaten, 0 von 3 untätigen |
| 04 | Zeit in Vorämtern statt Klickfolge zum Kanzleramt | DONE | `LanglaufTest`: Kanzleramt meist nach 6 bis 29 Jahren, frühester Fall 3 Jahre |
| 04 | Parteiämter, Delegierte, Parteitag, Wechsel, Ausschluss | DONE | `RegelTest`, `ArbeitsplatzTest` |
| 04 | Kreisverbände bundesweit als eigene Ebene | **PARTIAL** | Kreis nur am Wohnort, sonst Stärke je Land |
| 04 | Wahlen auf allen Ebenen mit Wahlabend | **PARTIAL** | vorhanden und getestet; Kommunal- und Landtagswahlrecht vereinfacht |
| 05 | Gesetzgebung bis Inkrafttreten, Vermittlung, Gericht, Zwischenbilanz | DONE | `Gesetz durchlaeuft alle Stufen …`, `Geltendes Recht …` |
| 05 | Koalition, Vertrauensfrage, Misstrauensvotum, Minderheitsregierung | DONE | `Regierung Haushalt Gesetz Wahl und Machtverlust`, `Gleichstand und Minderheitsregierung` |
| 05 | Wirtschaft kausal, Startwert gegen Modellverlauf | DONE | `Oekonomie.rueckblick`, `modellverlauf`; FORMULAS |
| 05 | Haushalt mit Soll und Plan | **PARTIAL** | Soll, Plan und Nachtrag; Ist-Werte werden nicht eigens ausgewiesen |
| 05 | EU, Diplomatie, Verteidigung auf strategischer Ebene | DONE | aus 1.0 übernommen, `RegelTest`; keine operativen Inhalte |
| 06 | NPCs mit Kalender, Zielen, Erinnerung und Initiative | DONE | `NPCs erinnern sich …`, `NetzwerkTest` |
| 06 | Partner und Privatleben nur mit fiktiven Erwachsenen | DONE | `Partnerin oder Partner entscheidet mit`, `Reale Personen … nie Partner` |
| 06 | Kleines Sprachmodell auf dem Gerät | **PARTIAL** | seit 1.2.0 freiwillig: Gemma 4 auf dem Gerät, `Regie.kt`, `KiDienst.kt`; auf dem Entwicklungsrechner mit dem echten Modell geprüft, auf keinem Telefon |
| 06A | Siegmund, Weidel, Chrupalla, Merz, Klingbeil, Söder, Reichinnek, Wagenknecht, Habeck, Lindner geprüft | DONE | `DATA_UPDATE_REPORT.md`, `Amtsinhaber stimmen je Stichtag` |
| 06A | Vollständiger Abgeordnetenkatalog | DONE | `Bundestag stimmt …`, `Suche findet …` |
| 06A | 16 Landesregierungen | **PARTIAL** | Regierungschefs an allen Stichtagen, Ministerien nur 28.12.2026 |
| 06A | Fraktionsführungen der Landtage | **PARTIAL** | 5 belegt, übrige fiktiv |
| 06A | Bürgermeisterämter großer Städte | **PARTIAL** | 52 bis 61 Städte; einzelne Nachfolgen 2026 offen |
| 06A | EU und internationale Spitzen | **PARTIAL** | mit Amt gezeigt; ausländische Regierungschefs sind nicht als Kontakt spielbar |
| 06A | Freundschaft 3.0 mit gleichen Regeln für alle Parteien | DONE | `Freundschaft ist mit Figuren aller Lager …` (12 Personen, je 3 Läufe), `Zugang haengt nicht davon ab …` |
| 06A | Abnahmepfad Siegmund und Weidel | DONE | `Siegmund und Weidel vollstaendiger Pfad …` |
| 06A | Netzwerkseite, Favoriten, Suche, Verfügbarkeit, Verlauf | DONE | `kontaktAufnehmenUeberSuche`, Bilder 22 bis 24 |
| 06A | Freie Dialoge mit realen Personen | **PARTIAL** | bewusst nur als Bericht in dritter Person, damit niemandem Zitate zugeschrieben werden |
| 06B | Büro, Aufgaben, Fristen, Delegation, Ausschuss, Anträge | DONE | `ArbeitsplatzTest` (8 Tests), Seite „Dein Büro“ |
| 06B | Parteitag mit eigenem Antrag und geheimer Abstimmung | DONE | `Parteitagsantrag wird geheim abgestimmt …` |
| 06B | Landeshaushalt, Länderrunde, Bezirke | **PARTIAL** | spielbar; Volumen und Verteilung sind Modellwerte |
| 06B | Interview und Debatte Frage für Frage | **NOT DONE** | weiterhin als Tätigkeit und Ereignis |
| 06B | Szenarioeditor | **PARTIAL** | Umfragen, Wirtschaft, Krise, Startamt, Export und Import; eigene Politikerprofile und freie Sitzverteilung fehlen |
| 06B | Abspaltungen und Generationenwechsel | DONE | `LanglaufTest`, `Dreissig Jahre ab heute …` |
| 06C | Superpowers und UI/UX Pro Max | **PARTIAL** | Anleitungen gelesen und von Hand angewandt, Installation nicht möglich; Tabelle in `docs/PLAN_1.1.0.md` |
| 06D | Sitzplan, Fraktionen, Ausschüsse, Änderungsanträge | **PARTIAL** | Sitzverteilung als Halbrund, Abstimmung je Fraktion; keine namentliche Liste aller Stimmen |
| 06D | Startbekanntschaften in der Sandbox | DONE | `Startbekanntschaften nur in der Sandbox` |
| 06D | 15- und 30-Jahre-Verlauf automatisiert und beobachtet | DONE | `docs/verlauf/30_jahre_ab_2026.md`, `LanglaufTest` |
| 06D | Zeitstrahl und Jahresbilanz | DONE | Bild 27, `alleSeitenOeffnen` |
| 07 | Fünf feste Bereiche, eine Hauptsache auf „Heute“ | DONE | Bilder 04, 29, 30 |
| 07 | Deutsche Formate, große Schrift, 360 bis 480 dp | DONE | `BilderTest`, `zahlenformat` |
| 07 | Vorlesehilfe und Tablets | **PARTIAL** | Beschriftungen vorhanden; nicht mit TalkBack und nicht auf Tablet geprüft |
| 08 | 100 Seeds und Dauerlauf | DONE | `docs/simulationstests.txt` |
| 08 | Tag für Tag gleich Zeitsprung, Migration, abgebrochenes Schreiben | DONE | `RegelTest`, `AblageTest` |
| E | Original vor Umstellung gesichert und exportierbar | DONE | `alterStandBleibtVorDerUmstellungErhalten` |
| E | Installierbare APK, Prüfsumme, Zertifikat geprüft | **PARTIAL** | Test-APK mit Debug-Schlüssel, Release-Schlüssel nicht verfügbar |
| E | Prüfung auf echtem Gerät | **NOT DONE** | kein physisches Gerät verfügbar; Emulator Android 8 und 14 in GitHub Actions bestanden |

## Restplan

1. Release-APK mit dem privaten Schlüssel bauen (`keystore.properties`), Update über 1.0.2 auf einem Telefon prüfen.
2. Kaltstart, Bildrate und Scrollen auf einem Gerät messen.
3. Landtagsfraktionen und Landesministerien 2024 und 2025 aus den Landtagsverzeichnissen nachtragen.
4. Szenarioeditor um eigene Personen und Sitzverteilungen erweitern.
5. Interviews und Debatten Frage für Frage ausbauen.
