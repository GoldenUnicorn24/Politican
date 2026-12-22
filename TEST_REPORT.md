# Testbericht 1.0.0

Stand 22. Dezember 2026. Umgebung: Linux, 2 Kerne ohne Virtualisierung, OpenJDK 21, Gradle 8.14.3, Android SDK 36.

## Abnahmebau

```
./gradlew clean test lint assembleRelease
BUILD SUCCESSFUL in 6m 12s
106 actionable tasks: 62 executed, 42 from cache, 2 up-to-date
```

Auszug: [`docs/abnahmebau.txt`](docs/abnahmebau.txt). `:sim:test` kam dabei aus dem Gradle-Zwischenspeicher, weil sich der Quelltext der Simulation seit dem vollständigen Lauf davor nicht geändert hatte (`BUILD SUCCESSFUL in 4m 44s`, [`docs/simulationstests.txt`](docs/simulationstests.txt)). Der erste Lauf in GitHub Actions hat den Test selbst ausgeführt.

| Testklasse | Tests | Fehler | Prüft |
|---|---|---|---|
| `RegelTest` | 36 | 0 | Rechte, Parteien, Wahlen, Koalition, Gesetze, Haushalt, Privatleben, Determinismus, Spielstandformat |
| `DatenTest` | 11 | 0 | Kennungen, Stichtage, Karten, Bilder, Ereignisse, Maßnahmen |
| `LanglaufTest` | 1 | 0 | 100 Seeds über mehrere Jahrzehnte |
| `AblageTest` | 7 | 0 | mehrere Stände, Beschädigung, Abbruch beim Schreiben, Kopie |
| `BedienungTest` | 9 | 0 | Neues Spiel, Parteigründung, Chat, Zeitsprung, alle Seiten, Export, Import, Foto, Berechtigungen |
| `BilderTest` | 7 | 0 | Bildschirme in 360, 393, 412 und 480 dp, hell und dunkel, bis 130 % Schrift |

Die 23 App-Tests liefen für die Debug- und die Release-Variante. Übersprungen wurde keiner. Lint: 0 Fehler, 16 Warnungen (vor allem Parameterreihenfolge und die feste Hochformatausrichtung).

## Langlauf

```
LANGLAUF Seeds=100 Tage=767020 ms/Tag=0.36 größter Spielstand=272 KB
LANGLAUF Inflation min=0.26 max=3.7 Mittel=1.73 | Schuldenquote Ende min=41.1 max=58.3 Mittel=48.4 | vorgezogene Wahlen=87
LANGLAUF stärkste Partei am Ende: {cdu=48, spd=42, p_bnw=2, gru=4, afd=4}
```

Der Testspieler nutzt nur reguläre Befehle. Er erreichte in 73 Läufen den Bundestag und in 24 das Kanzleramt. Werte außerhalb festgelegter Grenzen, Sackgassen, NaN oder unendliche Zahlen lassen den Test scheitern.

## Bildschirmprüfung

Aufnahmen der gerenderten Oberfläche wurden angesehen und Mängel behoben, darunter:

- Frankreich, Australien und Brasilien trugen den Namen eines Außengebiets und ihr Umriss fehlte auf der Weltkarte
- abgeschnittene Zahlen und Kopfzeile bei großer Schrift auf 360 dp
- verdeckte Energieanzeige bei großer Schrift
- unpassendes Kabinett beim Sandbox-Start im Kanzleramt
- Lieferverzug in Tagen, beschriftet als Monate

## Release-APK auf Emulator

Android 11 (API 30), x86_64, Softwareemulation, Flugmodus vor dem ersten Start eingeschaltet. Bedient über Tippen und Texteingabe per `adb`.

| Schritt | Ergebnis |
|---|---|
| Installation und erster Start im Flugmodus | erfolgreich |
| Neues Spiel mit Partei und Partner anlegen, dabei zurück und wieder vor | Eingaben erhalten |
| Tätigkeit, Tag beenden, alle fünf Hauptbereiche, Woche vorspulen | erfolgreich |
| App beenden erzwingen, neu starten, fortsetzen | gleicher Spieltag |
| Finale APK über die vorige Version installiert | Spielstand erhalten, danach weitergespielt |
| Export ohne Dateiauswahl im System | Vorversion stürzte ab, finale APK läuft weiter |

Der Emulator hat keine Dateiauswahl. Export und Import sind deshalb nur mit nachgestellter Auswahl geprüft (`exportUndImportUeberSystemauswahl`).

## Messwerte

| Messung | Wert | Umgebung |
|---|---|---|
| Simulation je Tag | 0,36 ms | JVM |
| Speichern, 204 KB nach 6 Jahren | 73 bis 149 ms | JVM |
| Laden desselben Stands | 33 bis 87 ms | JVM |
| Kaltstart | 6,4 bis 8,8 s | Softwareemulation ohne KVM |
| Spielstand öffnen | rund 60 s einschließlich Messwerkzeug | Softwareemulation ohne KVM |
| Arbeitsspeicher im Spiel | 55 MB PSS | Emulator |

Die Emulatorzeiten sagen nichts über echte Telefone aus. Dort wurde nicht gemessen.

## Kontinuierliche Prüfung

Der Workflow `Politican prüfen und bauen` führt Tests, Lint und APK-Bau aus und startet `GeraeteTest` auf Emulatoren mit Android 8.0 (API 26) und Android 14 (API 34). Lauf [51157011143](https://github.com/GoldenUnicorn24/Politican/actions/runs/51157011143) für Commit `4a356a1` und Lauf [51166301504](https://github.com/GoldenUnicorn24/Politican/actions/runs/51166301504) für Commit `1025da2` waren in allen drei Teilen erfolgreich. Der zweite übernahm `:sim:test` aus dem Zwischenspeicher. Die APK aus GitHub Actions trägt den Debug-Schlüssel und hat deshalb eine andere Prüfsumme.

## Ausgelieferte APK

Gebaut aus dem Stand von `1025da2`, 11.813.266 Byte, Signaturschema v2, Zertifikat SHA-256 `6a98755a45705a82ff795044fef6242904ffb7bc40d7202bd4daad77d304e7dc`.

```
7c0152c58c2da75877a01a0ab47992a0a4c4a09e254dc0c58e0ca74973eec188  Politican-v1.0.0.apk
```

## Nicht geprüft

- physisches Telefon, insbesondere Galaxy S26 Ultra
- Tablets und TalkBack
- Export und Import mit der echten Dateiauswahl
- Bildrate und Akkuverbrauch
