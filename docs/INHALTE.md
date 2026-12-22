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

## Personen, Parteien, Länder

`amtsinhaber.txt`, `parteien.txt`, `landtage.txt`, `gemeinden.txt`. Für reale Personen nur öffentlich belegte Ämter zum Stichtag eintragen und die Quelle in `DATA_SOURCES.md` ergänzen.
