# Inhalte erweitern

Alle Inhalte liegen als Textdateien in `sim/src/main/resources/data`. Nach Änderungen `./gradlew :sim:test --tests '*DatenTest*'` ausführen; der Test prüft Kennungen, Bedingungen, Wirkungen, Folgeketten und Bilder.

## Ereignisse (`ereignisse_*.txt`)

```
@ kennung | art | gewicht | pause in Tagen | bedingungen #bild:dateiname
Titel
Text mit {ort}, {name}, {partei}, {feld}
> Antwort ?attribut schwelle | wirkung;wirkung | Ergebnistext || wirkung bei Misserfolg | Text bei Misserfolg
```

Ohne `?attribut schwelle` gelingt die Antwort immer. Bedingungen und Wirkungen stehen in `Story.kt` (`erfuellt`, `wende`).

## Maßnahmen (`massnahmen.txt`)

Die erste Zeile der Datei nennt die Spalten. Kosten in Mrd. EUR je Jahr bei Umfang 100, Wirkungen als `Größe:Zielwert@Monate`.

## Gespräche (`chat.txt`)

`absicht|kreis|ton|Beziehung von-bis|Text|Text…`. Absichten erkennt `Kontakte.deute`.

## Neue Ausgangslage

1. Zeile in `szenarien.txt` ergänzen und die Kennung in `Daten.kt` und `tools/manifest.py` aufnehmen.
2. Ämter mit Beginn, Ende und Quelle in `tools/daten/aemter_kuratiert.txt` nachtragen, dann `tools/build_snapshots.py` ausführen. `personen.txt`, `amtszeiten.txt` und `abgeordnete.txt` nie von Hand ändern.
3. Werte in `wirtschaft.txt`, `parteien.txt` und `landtage.txt` mit Quelle und Berichtszeitraum ergänzen.
4. `tools/manifest.py` ausführen, danach mit `--pruefen` und `SzenarioTest` prüfen.

Für reale Personen nur öffentlich belegte Ämter eintragen. Fähigkeiten bleiben neutral, Gespräche bleiben Berichte in dritter Person mit dem Zusatz „(Simulation)“.
