# Plan und Fehlermatrix 1.1.0

## Ausgangsbasis

| | |
|---|---|
| Gewählt | `codex/politican-v1.0.1-dev`, Commit `b9f268fe64fee3fcce4a21d17af46deb6e091b3a`, Version 1.0.2-dev (10002) |
| Grund | enthält den Default-Branch `claude/politican-v1-complete` (`9c58131`) vollständig und ist der neueste Stand |
| Arbeitsbranch | `claude/v1.1.0-living-democracy` |
| Bestätigter Umfang der Basis | 299 Wahlkreise, 16 Länder, 99 Maßnahmen, 202 Staaten und Gebiete, 158 Ereignisvorlagen (durch `DatenTest`, nicht neu in 1.1.0) |

## Arbeitspakete

| Paket | Annahme erfüllt, wenn |
|---|---|
| 1 Datierte Daten | vier Stichtage; keine Tatsache nach dem Stichtag; amtliche Sitze 2025 aus amtlichen Stimmen berechnet; Manifest und Validierer laufen |
| 2 Spielstände | echte Stände aus 1.0.2 laden, laufen weiter und behalten ihren Datensatz; Original bleibt erhalten |
| 3 Personen und Freundschaft | alle genannten Personen auffindbar; Freundschaft in allen Lagern nach denselben Regeln erspielbar; keine wörtliche Rede realer Personen |
| 4 Politischer Alltag | Aufgaben, Delegation, Ausschuss, Anträge und Landeshaushalt sind bedienbar und verändern den Zustand |
| 5 Oberfläche | eine Hauptsache auf „Heute“; Ausgangslage beim Start wählbar; 360 bis 480 dp, bis 130 % Schrift |
| 6 Langzeit und Leistung | 100 Seeds, beobachtete 30 Jahre, kein Mangel; 10 Jahre Simulation nicht langsamer als vorher |

## Fehlermatrix

| Prio | Fehler in 1.0.2 | Ursache | Behebung | Regressionstest |
|---|---|---|---|---|
| P0 | Freies Datum nutzte spätere Daten (BSW, tge, Ämter vor der Zeit) | Wahl des nächstliegenden statt des letzten früheren Datensatzes; Parteien ohne Gründungsprüfung | `Daten.lageFuer`, Gründungsdatum je Partei | `Kein Datum und keine Partei aus der Zukunft`, `Freies Datum …` |
| P0 | Bezirksamtsleitung in Hamburg und Berlin direkt gewählt | Gemeindemodell auf Bezirke angewandt | Wahl durch Mehrheit der Bezirksversammlung | `Bezirke in Hamburg und Berlin …`, `Alte Direktwahltermine …` |
| P0 | Wahlkreise des aktuellen Stands beruhten auf 2021 | Ergebnis 2025 fehlte | amtliches Ergebnis je Wahlkreis | `Amtliche Wahl 2025 …` |
| P1 | Starke Parteien verloren ohne Anlass: Die AfD fiel vom Start 2026 in neun Jahren im Mittel von 28 auf 20 %, Regierungsparteien legten zu | Dämpfung ab 24 % je Land ohne Bezug zum Ausgangswert; Regierungsbilanz an zu niedrigem Mittel gemessen | Dämpfung nur oberhalb des Ausgangswerts, Bezugswert 49 statt 44 | `Kein Lager gewinnt oder verliert allein durch Zeitablauf` |
| P1 | Verschobener Termin belegte zwei Zeitfenster | Verschieben legte neu an, ohne den alten Slot freizugeben | alter Termin wird ersetzt | `Termine mit Kontakten belegen keinen Zeitraum doppelt` |
| P1 | Dieselbe Nachricht mehrfach im Verlauf | keine Prüfung gegen die letzten Nachrichten | `Kontakte.frisch` | `NPCs erinnern sich …` |
| P1 | Kommunale Maßnahmen summierten sich bei Wiederholung; geltendes Recht jährlich neu beschließbar | alte Wirkung nur in Bund und Land ersetzt | Ersetzen auf allen Ebenen, Sperre bei gleichem Umfang | `Geltendes Recht laesst sich nicht wiederholt …` |
| P1 | Ausgeschiedene reale Personen verschwanden aus dem Spielstand | Aufräumen löschte jede inaktive Figur ohne Beziehung | reale Personen bleiben | `Dreissig Jahre ab heute …` |
| P1 | Monatswechsel dauerte spürbar länger als andere Tage | Bedingungen aller Ereignisse und Abgeordnetenauswahl mehrfach neu berechnet | Zwischenspeicher je Lauf, schnellere Auswahl | `BenchTest` |
| P2 | Alte Bundestagswahlen und eigene Kandidaturen fielen nach rund zwölf Jahren aus dem Wahlarchiv | Archiv löschte immer den ältesten Eintrag, Kommunalwahlen verdrängten alles andere | fremde Kommunal- und Landeswahlen entfallen zuerst | `LanglaufTest` (mindestens vier Bundestagswahlen im Archiv) |
| P2 | Kanzleramt nach zwei Jahren in einzelnen Läufen | keine Mindestzeit in Vorämtern | 540 Tage in passendem Amt | `LanglaufTest` (Ausgabe „Kanzleramt nach Jahren“) |
| P2 | Hinweis „kein Foto“ neben sichtbarem Foto | alter Text nach Porträteinbau | entfernt | Bildtest |

## Werkzeuge und Nachweise

Superpowers und UI/UX Pro Max waren nicht installiert. Das Klonen von github.com war in der Entwicklungsumgebung gesperrt; gelesen wurden die veröffentlichten Anleitungen (beide MIT-Lizenz). Ihre Skripte liefen nicht, die Arbeitsweise wurde von Hand angewandt. Keines der Werkzeuge ist Teil der APK.

| Skill oder Werkzeug | Bearbeitetes Problem | Beleg | Ergebnis |
|---|---|---|---|
| Superpowers, systematic-debugging | Freundschaften entstanden zu schnell bei vielen Kontakten; Kanzleramt nach zwei Jahren; verschwundene Personen | Fehlermatrix, `Netzwerk.enge`, Commits auf dieser Branch | Ursache je Fall benannt und behoben |
| Superpowers, test-driven-development | Bezirke, Stichtage, Migration, wiederholte Gesetze | `ArbeitsplatzTest`, `SzenarioTest`, `BeobachtungTest` | neue Tests, alle bestanden |
| Superpowers, verification-before-completion | keine alten Testzahlen weitergeben | `TEST_REPORT.md`, `docs/simulationstests.txt` neu erzeugt | Zahlen stammen aus dem Lauf vor der Auslieferung |
| UI/UX Pro Max (Checkliste) | „Heute“ ohne klare Hauptaktion; Touch-Ziele, Kontrast, große Schrift, leere Zustände | `Tagesplan.kt`, `BilderTest`, Bilder in `docs/screenshots` | eine Hauptsache, leere Zustände mit Ursache |
| Robolectric, Compose UI Test, Roborazzi | Bedienwege und Darstellung | `BedienungTest`, `BilderTest` | siehe `TEST_REPORT.md` |
| `tools/manifest.py --pruefen` | Prüfsummen, Fremdschlüssel, Sitzsummen | Ausgabe im Testbericht | keine Mängel |
| `BenchTest` | Vergleich mit der Basis auf derselben Maschine | `TEST_REPORT.md` | siehe dort |
| Android Lint, R8, apksigner | statische Prüfung, Release-Bau, Zertifikat | `TEST_REPORT.md` | siehe dort |
| Android Studio Profiler, Perfetto, Macrobenchmark | Bildrate, Kaltstart | – | **nicht eingesetzt**, kein Gerät und keine Virtualisierung verfügbar |
