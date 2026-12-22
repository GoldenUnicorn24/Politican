# Abnahmematrix

„Fertig“ heißt: im Spiel erreichbar, verändert den Spielzustand und ist durch den genannten Nachweis belegt. „Teilweise“ und „blockiert“ nennen, was fehlt. Die Kapitelnummern beziehen sich auf den Entwicklungsauftrag.

**Stand:** 74 Anforderungen, davon 60 fertig, 13 teilweise, 1 blockiert (Entwicklungsstand 1.0.1, UI-Nachtest für Porträts ausstehend).

| Kap. | ID | Anforderung | Umsetzung | Nachweis oder Lücke | Status |
|---|---|---|---|---|---|
| 02 | TECH-01 | Native Android-App, Kotlin und Compose, eine Activity | `app/` | Build, Emulatorlauf Android 11 | fertig |
| 02 | TECH-02 | Regeln von der Oberfläche getrennt und testbar | `sim/` | 48 Tests ohne Android | fertig |
| 02 | TECH-03 | Keine Internetberechtigung, keine Tracker, kein Konto | `AndroidManifest.xml` | `keineBerechtigungen`, `aapt2 dump`, Lauf im Flugmodus | fertig |
| 02 | TECH-04 | Zustandsänderung nur über Befehle | `Spiel.kt` | `Unberechtigte Befehle …` | fertig |
| 03 | START-01 | Start 1.1.2024 als Vorgabe, 2025 als zweiter Datensatz | `Start.kt` | `Startdaten 2024 und 2025 …` | fertig |
| 03 | START-02 | Freies Jahr und freier Tag, gekennzeichnet | `Start.kt`, `NeuesSpielUi.kt` | `Freies Startjahr …`, `Individueller Starttag …` | fertig |
| 03 | START-03 | Modi Deutschland, Fiktiv, Sandbox, Eigenes Szenario | `Start.kt` | `Fiktive Welt …`, `sandboxKanzleramt …` | fertig |
| 03 | START-04 | Sandbox mit freiem Länder- und Parteieditor | `NeuesSpielUi.kt` | Umfragen, Wirtschaft, Krisen, Startamt einstellbar; bestehende Parteien und Bundesländer nicht einzeln editierbar | **teilweise** |
| 03 | START-05 | Charaktereditor mit Vorgaben, Zusammenfassung, ohne Eingabeverlust | `NeuesSpielUi.kt` | `neuesSpielBisZumFortsetzen`, Emulator | fertig |
| 03 | START-06 | Zufallsprofil | `NeuesSpielUi.kt` | Vollständiges Zufallsprofil inkl. Beruf, Fähigkeiten, Wohnort und Lebensumständen; 200 generierte Profile getestet, UI-Test ausstehend | **teilweise** |
| 04 | PARTEI-01 | Reale Parteien je Datum, CDU und CSU getrennt | `parteien.txt` | `CSU und CDU sind regional getrennt` | fertig |
| 04 | PARTEI-02 | Antrag, Aufnahme, Austritt, Wechsel, Ausschluss | `Parteiwesen.kt` | `Beitritt ist ein Verfahren …`, `Parteiwechsel …` | fertig |
| 04 | PARTEI-03 | Aufstieg über innerparteiliche Wahlen mit Begründung | `Parteiwesen.kt` | `Vollstaendige Karriere …` | fertig |
| 04 | PARTEI-04 | Eigene Partei: Programm, Satzung, Zeichen, Team | `ParteiFormular` | `parteigruendungUeberFormular` | fertig |
| 04 | PARTEI-05 | Gründung, Unterlagen, Unterschriften, Zulassung | `Parteiwesen.kt` | `Eigene Partei braucht …` | fertig |
| 04 | PARTEI-06 | Zusammenschluss | `Parteiwesen.fusion` | Schaltfläche in der Parteiseite, kein eigener Test | fertig |
| 04 | PARTEI-07 | Abspaltung mit neuer Konkurrenzpartei | `ereignisse_politik.txt` | nur als Ereignis mit Folgen, es entsteht keine neue Partei | **teilweise** |
| 04 | PARTEI-08 | Kreisverbände als eigene Ebene | `Parteiwesen.kt` | Kreis nur am Wohnort, Stärke je Land | **teilweise** |
| 05 | ZEIT-01 | Drei Zeitfenster, Energie, Kalender, Überschneidungen | `Leben.kt`, `Haupt.kt` | `Terminkonflikt zwingt zur Wahl` | fertig |
| 05 | ZEIT-02 | Zeitsprung gleich Einzeltage, Halt bei Wichtigem | `Spiel.weiter` | `Tag fuer Tag und Zeitsprung …` | fertig |
| 05 | ZEIT-03 | Mindestens 30 Jahre, Ruhestand, neue Figur | `Spiel.kt` | `Hundert Seeds …`, `Ruhestand …` | fertig |
| 05 | ZEIT-04 | Einführung am ersten Tag, Begriffe | `Haupt.kt`, `glossar.txt` | Emulator | fertig |
| 06 | NPC-01 | Eigene Ziele, Gedächtnis, getrennte Beziehungswerte | `Model.kt`, `Kontakte.kt` | `NPCs erinnern sich …` | fertig |
| 06 | NPC-02 | Chat mit Freitext, lokal ausgewertet | `Kontakte.deute` | `Freitext …`, `nachrichtSchreiben` | fertig |
| 06 | NPC-03 | Kontaktwege Messenger, Treffen, Büro | `Kontakte.kt` | Telefon und E-Mail nicht als eigene Kanäle | **teilweise** |
| 06 | NPC-04 | Reale Personen nur öffentlich belegt, Antworten als fiktives Büro | `Kontakte.buero` | `Reale Amtstraeger …` | fertig |
| 06 | NPC-05 | Suche, Filter, Sortierung, Archiv | `KontakteUi.kt` | Bildtest | fertig |
| 07 | PRIV-01 | Partnereditor, Kennenlernen, Zustimmung, Trennung | `Leben.kt`, `PartnerFormular` | `Partnerin oder Partner entscheidet mit` | fertig |
| 07 | PRIV-02 | Romantik abschaltbar, nur Erwachsene | `Spiel.kt` | `Romantik ist abschaltbar`, `Editor lehnt …` | fertig |
| 07 | PRIV-03 | Kinder, Familie, Freunde, Tagebuch, Fotos | `PrivatUi.kt` | Langlauf, Bildtest | fertig |
| 07 | PRIV-04 | Getrennte Kassen, Wohnen, Kredit, Fahrzeuge | `Leben.kt` | `Kassen sind getrennt` | fertig |
| 08 | AMT-01 | Kompetenzmatrix | `Rechte.kt` | `Unberechtigte Befehle …`, `Parteivorsitz …` | fertig |
| 08 | AMT-02 | Kommune, Land, Bund, Fraktion, Regierung | `Parlamente.kt`, `Regieren.kt` | `Vollstaendige Karriere …` | fertig |
| 08 | AMT-03 | Landespolitik in der Tiefe des Bundes | `Regieren.kt`, `Oekonomie.kt` | Wahlen, Koalitionen, Gesetze ja; Landeshaushalt nur als Kasse ohne Einzelpläne | **teilweise** |
| 08 | AMT-04 | Opposition und Machtverlust | `Aktionen.kt`, `Karriere` | Langlauf mit Rückkehr | fertig |
| 09 | WAHL-01 | Bundestag: Sainte-Laguë, Hürde, Grundmandate, Zweitstimmendeckung | `Wahlen.kt` | `Bundestagswahl erfuellt alle Summen`, `Sperrklausel …` | fertig |
| 09 | WAHL-02 | Landtage, Europa, Kommune, Stichwahl, Bundespräsidium | `Wahlen.kt` | `Alle Landtagswahlen …`; vereinfacht, siehe FORMULAS | fertig |
| 09 | WAHL-03 | Umfragen als Stichprobe mit Begründung | `Waehler.kt` | Bildtest, `RegelTest` | fertig |
| 09 | WAHL-04 | Wahlabend in Stufen, Karte, Rechner, Archiv | `WahlUi.kt` | Bildtest | fertig |
| 09 | WAHL-05 | Wahlkampf mit Budget und Themen | `Aktionen.kt` | Langlauf | fertig |
| 10 | REG-01 | Koalition verhandeln, Basis, Kanzlerwahl, Kabinett | `Regieren.kt` | `Koalitionsverhandlung …` | fertig |
| 10 | REG-02 | Gesetzgebung mit Bundesrat, Vermittlung, Gericht, Bilanz | `Parlamente.kt` | `Gesetz durchlaeuft alle Stufen …` | fertig |
| 10 | REG-03 | Vertrauensfrage, Misstrauensvotum, Neuwahl | `Regieren.kt` | Langlauf (87 vorgezogene Wahlen in 100 Läufen) | fertig |
| 11 | WIRT-01 | Makromodell mit Verzögerung und Schocks | `Oekonomie.kt` | `Schwankungen bleiben …`, 100 Seeds | fertig |
| 11 | WIRT-02 | Bundeshaushalt nach Ressorts, Schuldenregel | `Oekonomie.kt` | `Haushalt beachtet Schuldenregel` | fertig |
| 11 | WIRT-03 | Nachtragshaushalt mit Änderung der Ansätze | `Oekonomie.kt` | Geänderte Einzelpläne für laufendes Haushaltsjahr einbringbar, Schuldenregel und Inkrafttreten geprüft; UI-Test ausstehend | **teilweise** |
| 11 | WIRT-04 | Wirkungsvorschau und Verlauf | `StaatUi.kt` | Bildtest | fertig |
| 12 | WELT-01 | Zoombare Offline-Weltkarte, Länderprofile | `Diagramme.kt`, `WeltUi.kt` | `Weltdaten sind plausibel`, `laendernamen …` | fertig |
| 12 | WELT-02 | Diplomatie nach Amt, EU-Mehrheit, NATO | `Aussen.kt` | `Unberechtigte Befehle …` | fertig |
| 12 | WELT-03 | Staaten handeln selbst | `Aussen.kt` | Langlauf; 66 Staaten einzeln, übrige vereinfacht | fertig |
| 13 | WEHR-01 | Teilstreitkräfte, Beschaffung, Mandate, Kontrolle | `Wehrwesen.kt` | `Beschaffung braucht den Bundestag …` | fertig |
| 14 | MED-01 | Nachrichten aus dem Spielzustand, Rubriken, Stimmen | `Medien.kt` | Bildtest | fertig |
| 14 | MED-02 | 150+ Ereignisse, 80+ Maßnahmen | `resources/data` | 158 und 99, `DatenTest` | fertig |
| 14 | MED-03 | Interviews und Debatten mit Fragen und Antworten | `Aktionen.kt`, Ereignisse | als Tätigkeit und Ereignis, kein eigener Ablauf Frage für Frage | **teilweise** |
| 15 | SIM-01 | 100 Seeds über Jahrzehnte | `LanglaufTest` | siehe TEST_REPORT | fertig |
| 15 | SIM-02 | Erklärung wichtiger Ergebnisse | `Faktor` | Umfrage, Nominierung, Koalition, Abstimmung | fertig |
| 15 | SIM-03 | Vier Schwierigkeitsgrade, Delegation | `Schwierigkeit`, `Befehl.Delegation` | Bildtest | fertig |
| 16 | UI-01 | Fünf Hauptziele, Kalender und Entscheidungen immer erreichbar | `Geruest.kt` | `alleSeitenOeffnen` | fertig |
| 16 | UI-02 | Hell und dunkel, Textgröße, reduzierte Bewegung | `Thema.kt` | Bildtest 360/393/412/480 dp | fertig |
| 16 | UI-03 | Beschriftung aller Schaltflächen für Vorlesehilfen | alle Bildschirme | `alleSeitenOeffnen`; kein Test mit TalkBack | **teilweise** |
| 16 | UI-04 | Tablets | `Wurzel` | Breite begrenzt, kein eigenes Layout, nicht auf Tablet geprüft | **teilweise** |
| 17 | BILD-01 | 50+ echte, lizenzierte Motive | `assets/img` | 73 Fotos, Nachweis je Bild | fertig |
| 17 | BILD-02 | 60 Porträtfotos realer Politikerinnen und Politiker | `Portraet.kt`, Assets | 92/92 reale Porträts mit Lizenzmanifest, Dateivalidierung und Sichtprüfung; Android-Rendering noch nicht erneut getestet | **teilweise** |
| 17 | BILD-03 | Parteilogos oder neutrale Marke | `ParteiMarke` | neutrale Farbmarke mit echtem Namen | fertig |
| 17 | BILD-04 | Flaggen, Karten, fiktive Porträts | `assets/flags`, `Portraet.kt` | `Bilder Flaggen und Nachweise …` | fertig |
| 17 | BILD-05 | Bildimport mit Zuschnitt | `Bilder.kt` | Import, Verkleinerung, Löschen; Ausschnitt automatisch mittig, kein Zuschneiden von Hand; `eigenesFoto…`, `eigenesBild…` | **teilweise** |
| 17 | DATEN-01 | Quellen und Manifest | `DATA_SOURCES.md` | Haushalts- und Wirtschaftswerte gerundet, nicht zeilenweise abgeglichen | **teilweise** |
| 18 | SAVE-01 | Beliebig viele Stände, Autosave, atomar, Wiederherstellung | `Ablage.kt` | `AblageTest`, Prozessabbruch auf Emulator | fertig |
| 18 | SAVE-02 | Export und Import von Stand, Szenario, Partei | `Speicher.kt`, `Vorspann.kt` | `exportUndImportUeberSystemauswahl`, `Szenario und Parteivorlage …`; Auswahl im Test nachgestellt | fertig |
| 18 | SAVE-03 | Migration älterer Schemata | `Speicher.migriere` | `Aeltere Schemaversion …` | fertig |
| 18 | SAVE-04 | Sprache Deutsch, Hinweispriorität, Töne | `Vorspann.kt` | keine Musik | fertig |
| 21 | QA-01 | Lint ohne Fehler, signierte APK | Gradle | siehe TEST_REPORT | fertig |
| 21 | QA-02 | Test auf echtem Gerät | - | nur Emulator, kein physisches Telefon verfügbar | **blockiert** |
| 21 | QA-03 | CI mit Tests, Lint, APK | `.github/workflows/android.yml` | siehe TEST_REPORT | fertig |
