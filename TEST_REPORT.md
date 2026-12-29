# Testbericht

## Nachtrag 1.2.0 (29. Dezember 2026)

| Befehl | Ergebnis |
|---|---|
| `./gradlew :sim:test --rerun-tasks` | bestanden, 108 Tests, 100 Seeds, Protokoll in [`docs/simulationstests.txt`](docs/simulationstests.txt) |
| `./gradlew :app:testDebugUnitTest --rerun-tasks` | bestanden, 32 Tests |
| `./gradlew :app:lintRelease :app:assembleRelease` | 0 Fehler, 18 Warnungen, Bau erfolgreich |

Neu sind `BindungTest` (15 Tests) und `RegieTest` (5 Tests). `Partnerfigur bleibt trotz voller Sympathie nicht auf Bekannt stehen` stellt den gemeldeten Fehler nach.

Im ersten vollen Lauf fiel der Wahlkampftest für die SPD bundesweit durch (15,7 → 16,2 %). Mit 18 statt 6 Läufen je Partei liegt der Schub bei 15,8 → 17,2 %. Ursache war das Rauschen einzelner Wahlen. Die Schwelle ist unverändert, der Test nutzt jetzt bundesweit 18 Läufe.

### Sprachmodell

Mit den echten Modelldateien auf dem Entwicklungsrechner (2 Kerne, nur Prozessor), je 80 Spielsituationen aus `kiprobe`. 30 davon beantwortet das Spiel absichtlich selbst.

| | Gemma 4 E4B | Gemma 4 E2B |
|---|---|---|
| Prüfung im ersten Anlauf bestanden | 48 von 50 | 46 von 50 |
| im zweiten Anlauf | 2 | 0 |
| Text des Spiels eingesprungen | 0 | 4 |
| Schwierige Nachrichten richtig eingeordnet | 20 von 20 | 16 von 20 |
| Zeit je Antwort auf diesem Rechner | 7,1 s | 2,6 s |

Die Stichwörter allein ordnen von denselben 20 Nachrichten 3 richtig ein. Die Beschreibungen der Absichten wurden an diesen Sätzen verbessert, die Quote ist also eher günstig.

„Bestanden“ heißt: kein erkannter Regelverstoß. Gutes Deutsch misst die Prüfung nicht. Beim Durchlesen der 50 Antworten von E4B klangen sechs schief oder ungelenk, etwa „Welches Rassenhunde hast du dir denn ausgesucht?“. Ein vorheriger Lauf mit 110 anderen Situationen ergab 65 im ersten und 4 im zweiten Anlauf sowie 3 Ersatztexte.

**Nicht geprüft:** das Modell auf einem Telefon, der Grafikchip, die Übernahme der 3,7 GB großen Datei auf dem Gerät. Die Anbindung ist übersetzt und mit einem Platzhalter an der Oberfläche getestet. Laut Anbieter schreibt E4B auf einem Galaxy S26 Ultra etwa 22 Wortteile je Sekunde auf dem Grafikchip.

APK: `Politican-v1.2.0-TEST-debugsigniert.apk`, 1.2.0-test (10200), 36.176.841 Byte, SHA-256 `b3cc2a42bb7c9565c019d0ea6cd730521544d5c9564902e7bc343f47a6562c5e`, gleiches Debug-Zertifikat wie 1.1.0 und 1.1.1, keine Internetberechtigung.

## Nachtrag 1.1.1 (28. Dezember 2026)

| Befehl | Ergebnis |
|---|---|
| `./gradlew :sim:test --rerun-tasks` | bestanden, 88 Tests, 100 Seeds, Protokoll in [`docs/simulationstests.txt`](docs/simulationstests.txt) |
| `./gradlew :app:testDebugUnitTest` | bestanden, 30 Tests |
| `./gradlew :app:lintRelease :app:assembleRelease` | 0 Fehler, 16 Warnungen, Bau erfolgreich |

**Wirkung des Wahlkampfs.** Gleicher Spielstand, einmal ohne und einmal mit täglichem Wahlkampf bis zur Wahl, Mittel aus sechs Läufen:

| Partei | Landtag NRW 2027, einfache Kandidatur, 53 Tage | Bundestag 2025, Parteivorsitz, 23 Tage |
|---|---|---|
| AfD | 13,4 → 16,8 % | 18,4 → 20,8 % |
| CDU | 28,5 → 36,8 % | 26,0 → 28,3 % |
| SPD | 19,9 → 27,8 % | 15,9 → 18,1 % |
| Grüne | 19,8 → 25,3 % | 12,6 → 14,8 % |
| Linke | 5,3 → 7,3 % | 3,3 → 3,7 % |

Die ersten Dauerläufe schlugen zweimal fehl. Der erste Fehler war echt: Wer Kanzleramt und Landesvorsitz verband, wechselte in einer Schleife zwischen Kanzleramt und Staatskanzlei. Er ist behoben und hat einen eigenen Test. Beim zweiten lag die Personenzahl mit 912 über der Prüfgrenze von 900, weil ausgeschiedene reale Personen seit 1.1.0 erhalten bleiben. Die Prüfung zählt sie jetzt getrennt (übrige höchstens 720, alle höchstens 1.100).

APK: `Politican-v1.1.1-TEST-debugsigniert.apk`, 1.1.1-test (10101), 14.009.791 Byte, SHA-256 `8573671567eddd65a8e53f117f5bd8690d6f5a833c6d50db5332fc95ada34db3`, gleiches Debug-Zertifikat wie die Test-APK 1.1.0. Nicht auf einem physischen Gerät geprüft.

## Bericht 1.1.0

28. Dezember 2026. Umgebung: Linux, 2 Kerne, 8 GB, keine Virtualisierung, OpenJDK 21, Gradle 8.14.3, Android SDK 36. Alle Zahlen stammen aus den Läufen unmittelbar vor der Auslieferung.

## Ergebnis

| Befehl | Ergebnis |
|---|---|
| `./gradlew :sim:test --rerun-tasks` | bestanden, 85 Tests, 5 min 28 s |
| `./gradlew :app:testDebugUnitTest --rerun-tasks` | bestanden, 28 Tests, 127 Bildschirmbilder |
| `./gradlew :app:lintRelease` | 0 Fehler, 16 Warnungen |
| `./gradlew :app:assembleRelease` | erfolgreich |
| `python3 -I tools/manifest.py . --pruefen` | keine Mängel |

Der `BenchTest` läuft nur auf Anforderung und ist im normalen Lauf übersprungen. Kein Test wurde abgeschaltet. Protokoll: [`docs/abnahmebau.txt`](docs/abnahmebau.txt).

| Testklasse | Tests | Prüft |
|---|---|---|
| `RegelTest` | 37 | Rechte, Parteien, Wahlen, Koalition, Gesetze, Haushalt, Privatleben, Determinismus, Migration |
| `SzenarioTest` | 12 | Stichtage, amtliche Sitze, Wahlrecht, Umfragen, alte Spielstände, keine Zeitdrift |
| `DatenTest` | 11 | Kennungen, Karten, Bilder, Ereignisse, Maßnahmen |
| `ArbeitsplatzTest` | 8 | Aufgaben, Delegation, Ausschuss, Anträge, Landeshaushalt, Bezirke |
| `NetzwerkTest` | 8 | Freundschaft in allen Lagern, gleiche Regeln, keine wörtliche Rede realer Personen |
| `BeobachtungTest` | 5 | 30 Jahre, eigene Partei, Kanzleramt bis Machtverlust, Neumitglied, Gleichstand |
| `NachtragTest`, `ZufallsprofilTest`, `LanglaufTest` | 4 | Nachtragshaushalt, Profile, 100 Seeds |
| `BedienungTest` | 12 | Neues Spiel, Ausgangslage, Hauptsache, Kontakt über die Suche, Export, Import, alle Seiten |
| `AblageTest` | 8 | Beschädigung, abgebrochenes Schreiben, Kopie, Original vor der Umstellung |
| `BilderTest` | 8 | 360, 393, 412, 480 dp, hell und dunkel, bis 130 % Schrift |

## Langlauf

100 Seeds, je 20 oder 30 Jahre, 767.020 Tage, vier Ausgangslagen und eine fiktive Welt, nur reguläre Befehle.

| Größe | Ergebnis |
|---|---|
| Unmögliche Werte, Sackgassen, Abstürze | 0 |
| Rechenzeit je Tag | 0,3 ms |
| Größter Spielstand | 304 KB |
| Inflation | 0,4 bis 3,7 %, Mittel 1,7 |
| Arbeitslosigkeit | 4,2 bis 7,2 %, Mittel 5,5 |
| Wachstum | −1,1 bis 2,9 %, Mittel 1,1 |
| Schuldenquote am Ende | 44 bis 85 %, Mittel 55 |
| Vorgezogene Wahlen | 134 |
| Stärkste Partei am Ende | CDU 66, AfD 13, Grüne 8, eigene 7, SPD 6 |
| Bundestag erreicht | 68 Läufe |
| Kanzleramt erreicht | 28 Läufe, nach 3 bis 29 Jahren |
| Freundschaften | 32, davon 28 über Parteigrenzen |
| Abspaltungen | 69 |

Die CDU liegt so oft vorn, weil der Großteil der Läufe 2024 beginnt, als CDU und CSU in Umfragen bei 32 % standen.

**Ohne Zutun, sechs Jahre, Mittel aus 14 Läufen:** Keine der geprüften Parteien weicht mehr als 18 % von ihrem Ausgangswert ab (Start 2026: AfD 28,0 → 26,8, CDU 16,0 → 16,7, Grüne 15,6 → 16,9, SPD 13,7 → 13,7, Linke 10,0 → 9,8).

**Tage bis zur Freundschaft, je drei Läufe:** Siegmund 407 bis 938, Weidel 492 bis 1.184, Merz 433 bis 1.420, Klingbeil 553 bis 834, Söder 406 bis 940, Reichinnek 406 bis 533, Brantner 406 bis 599, Kubicki 322 bis 868, Wagenknecht 429 bis 700, Habeck 490 bis 788, Lindner 637 bis 809, Chrupalla 408 bis 743. Der Testspieler gehört jeweils einer anderen Partei an.

Beobachtete Verläufe zum Nachlesen: [30 Jahre](docs/verlauf/30_jahre_ab_2026.md), [eigene Partei](docs/verlauf/eigene_partei_seed_1.md), [Kanzleramt bis Machtverlust](docs/verlauf/kanzleramt_seed_1.md), [Neumitglied](docs/verlauf/neumitglied_seed_1.md).

## Leistung vorher und nachher

`BenchTest`, dieselbe Maschine, dieselbe JVM, Seed 7, Start 2024, abwechselnd zwei Durchgänge je Version, 25 Messungen je Durchgang (10 Jahre: 10). Angegeben sind beide Mediane, dahinter beide p95-Werte in Millisekunden.

| Vorgang | 1.0.2 | 1.1.0 |
|---|---|---|
| Neue Laufbahn | 26 / 26 (p95 36 / 42) | 30 / 23 (p95 68 / 43) |
| Spielstand schreiben | 41 / 48 (p95 60 / 73) | 65 / 39 (p95 85 / 69) |
| Spielstand lesen | 30 / 29 (p95 45 / 48) | 27 / 25 (p95 36 / 33) |
| 7 Tage | 6,3 / 6,9 (p95 12 / 12) | 6,1 / 4,0 (p95 11 / 5) |
| 30 Tage | 10 / 12 (p95 16 / 16) | 10 / 7 (p95 17 / 12) |
| 365 Tage | 121 / 115 (p95 167 / 154) | 108 / 100 (p95 155 / 176) |
| 10 Jahre | 874 / 695 (p95 957 / 823) | 643 / 474 (p95 803 / 637) |
| Spielstand nach zwei Jahren | 158 KB | 170 KB |
| APK (Release, Debug-Schlüssel) | 13,83 MB | 13,99 MB |

Zehn Jahre rechnen rund 30 % schneller, obwohl Aufgaben, Netzwerk und Landeshaushalte hinzukamen. Schreiben und Neustart schwanken stärker als der Unterschied der Versionen. Der Start 2026 braucht für zehn Jahre 565 ms (p95 832 ms). Diese Werte gelten für eine JVM auf einem Server, nicht für ein Telefon.

## Spielstände

Vier echte Stände aus 1.0.2 liegen als Testdaten im Repository. Sie laden, behalten Datum und Ausgangslage, laufen weiter und lassen sich erneut speichern. Beim Speichern wird atomar ersetzt; beim Laden eines älteren Schemas bleibt die Originaldatei Byte für Byte erhalten.

## Ausgelieferte APK

| | |
|---|---|
| Datei | `Politican-v1.1.0-TEST-debugsigniert.apk` |
| Version | 1.1.0-test (10100), `de.politican.game`, ab Android 8.0 |
| Größe | 13.993.411 Byte |
| SHA-256 | `ad74358b5777398d9886802f67b17e5126111628479c27c2f5ed16b8d45115d5` |
| Zertifikat | Android Debug, SHA-256 `0b8b8ebd2c8f60dbb8cff226d93fe7ee1f0a51c7a0a58a472a0a10219b876497`, Schema v2 |
| Internetberechtigung | keine |

Der private Release-Schlüssel lag nicht vor. Diese APK ist deshalb **kein Update** für eine anders signierte Installation. Spielstände vorher exportieren.

## Emulator in GitHub Actions

Lauf [52365448338](https://github.com/GoldenUnicorn24/Politican/actions/runs/52365448338), Commit `18c0863`, Flugmodus: `GeraeteTest` auf Android 8.0 (API 26) und Android 14 (API 34) bestanden. Geprüft werden neue Laufbahn, Tageswechsel, alle fünf Bereiche, Neuaufbau der Activity, Fortsetzen und Bildimport. Installiert war die Debug-Variante, nicht die ausgelieferte Release-APK.

Im Lauf davor ([52363443131](https://github.com/GoldenUnicorn24/Politican/actions/runs/52363443131), Commit `751662e`) bestanden Simulationstests, Oberflächentests, Lint und APK-Bau. Der Gerätetest schlug dort fehl, weil er auf den Filter „Privat“ der Kontaktseite tippte statt auf die Navigation; geändert wurde nur der Test. Der App-Code der ausgelieferten APK entspricht beiden Commits.

## Nicht geprüft

- Installation und Bedienung auf einem physischen Telefon oder Tablet
- Kaltstart, Bildrate, Arbeitsspeicher und Akku auf einem Gerät
- TalkBack, echte Dateiauswahl des Systems
