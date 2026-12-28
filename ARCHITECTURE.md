# Architektur

## Module

| Modul | Inhalt | Abhängigkeiten |
|---|---|---|
| `:sim` | Gesamte Spielregel-Engine, Daten, Spielstandformat. Reines Kotlin/JVM ohne Android. | kotlinx.serialization |
| `:app` | Oberfläche (Jetpack Compose), Dateiablage, Einstellungen, Bildimport. | `:sim`, AndroidX |

Zwei Module genügen: Die Grenze, auf die es ankommt, liegt zwischen Regeln und Darstellung. Innerhalb von `:sim` trennt je eine Datei die Fachgebiete.

| Datei | Verantwortung |
|---|---|
| `Model.kt` | Serialisierbarer Zustand `Spielstand` und alle Datentypen |
| `Daten.kt` | Datierte Ausgangslagen: Personen, Amtszeiten, Mandate, Kennzahlen, amtliches Ergebnis 2025 |
| `Katalog.kt` | Reale Personen, die erst bei Bedarf in den Spielstand kommen; öffentliche Laufbahn bis zum Stichtag |
| `Inhalt.kt` | Laden der Datendateien, Zufallsgenerator, Datum, Zahlenformat |
| `Rechte.kt` | Kompetenzmatrix: welche Rolle welche Handlung auslösen darf |
| `Spiel.kt` | `Befehl`, Ausführung, Tagestakt |
| `Start.kt` | Szenarien, Figur, Anfangszustand |
| `Waehler.kt`, `Wahlen.kt` | Unterstützung, Umfragen, alle Wahlarten, Sitzverteilung |
| `Parteiwesen.kt` | Mitgliedschaft, Gründung, Zulassung, innerparteiliche Wahlen, Karriere |
| `Parlamente.kt`, `Regieren.kt` | Gesetzgebung, Bundesrat, Koalition, Kabinett, Regierungskrisen |
| `Oekonomie.kt`, `Aussen.kt`, `Wehrwesen.kt` | Wirtschaft und Haushalt, Staaten und EU, Bundeswehr |
| `Netzwerk.kt` | Zugang, Verfügbarkeit, Begegnungen, Beziehungsstufen, Suche |
| `Arbeitsplatz.kt` | Aufgaben, Delegation, Ausschuss, Änderungs- und Parteitagsanträge, Landeshaushalt, Bilanzen |
| `Tagesplan.kt` | Die eine Hauptsache für heute |
| `Leben.kt`, `Kontakte.kt` | Privatleben, Finanzen, Chat |
| `Story.kt`, `Medien.kt`, `Aktionen.kt` | Ereignisse, Nachrichten, Tätigkeiten |
| `Speicher.kt` | Spielstandformat, Prüfsumme, Migration, Vorlagen |

## Zustand und Datenfluss

```
Bildschirm ──Befehl──▶ Spiel.fuehreAus ──▶ Recht prüfen ──▶ Spielstand ändern ──▶ Ergebnis(ok, Text, Faktoren)
     ▲                                                                                   │
     └──────────────── Ui(modell, spielstand, rev) ◀── rev++ ◀───────────────────────────┘
```

- Es gibt genau einen veränderlichen `Spielstand`. Bildschirme lesen ihn und halten keine Kopien.
- Geschrieben wird nur über `Befehl`. `Spiel.fuehreAus` prüft Zuständigkeit, Zeit, Energie und Geld, auch wenn die Oberfläche eine Schaltfläche fälschlich anbieten würde.
- Nach jedem Befehl steigt der Zähler `rev`; damit zeichnet Compose neu. Strong Skipping ist deshalb abgeschaltet.
- Ein Mutex in `Modell` verhindert, dass gespeichert wird, während die Simulation schreibt.
- Einzelne Tage laufen auf dem Hauptthread, längere Zeitsprünge auf `Dispatchers.Default` mit Fortschritt und Abbruch nach jedem vollständigen Tag.

## Datierte Ausgangslagen

`szenario.datensatz` hält die Kennung der Ausgangslage im Spielstand fest. `Daten` liest beim ersten Zugriff alle Personen, Amtszeiten und Mandate und beantwortet nur Fragen zu einem Datum (`aemterAm`, `bundestag`, `wert`). Ein Amt gilt, wenn der Stichtag in seinem Zeitraum liegt; dieselbe Person kann deshalb 2024 Fraktionsvorsitz und 2026 Ministerpräsident sein. Neue Ausgangslagen brauchen Daten, keinen Code.

Im Spielstand leben nur Personen mit Rolle oder Beziehung. Alle übrigen Abgeordneten liegen im Katalog und werden beim Öffnen oder Kontaktieren erzeugt.

## Zeit und Zufall

Kleinste Einheit ist der Tag. `Spiel.weiter(n)` führt n-mal denselben Tagestakt aus, daher liefern Einzeltage und Zeitsprung bei gleichen Entscheidungen denselben Zustand. Wöchentliche Aufgaben laufen montags, monatliche am Ersten.

Der Zufallsgenerator liegt mit seinem Zustand im Spielstand. Gleicher Seed und gleiche Befehle ergeben denselben Verlauf, auch über Speichern und Laden hinweg.

Wichtige Entscheidungen blockieren den Takt (`Spiel.blockiert`). Unwichtige fallen nach Fristablauf auf eine festgelegte Vorgabe zurück.

## Spielstände

`Speicher` schreibt Kennung, Schemaversion, Prüfsumme und komprimiertes JSON. `Ablage` legt je Stand einen Ordner an:

1. `stand.neu` schreiben und mit `fsync` sichern
2. `stand.dat` in `stand.vor` umbenennen
3. `stand.neu` in `stand.dat` umbenennen

Schema 2 leitet beim Laden älterer Stände die Beziehungsstufen aus den vorhandenen Werten ab (`Netzwerk.ableiten`). Die Originaldatei bleibt vorher als `stand.original` erhalten und lässt sich unter „Spielstände“ exportieren.

Beim Laden wird die Prüfsumme geprüft; ist die aktuelle Fassung beschädigt, wird die vorherige geladen und das gemeldet. Importierte Dateien sind in der Größe begrenzt und werden nur als Daten gelesen.

## Oberfläche

- Eine Activity, eigener Navigationsstapel aus `Ziel`-Objekten in `Modell.kt`; `ui/Haupt.kt` ordnet jedem Ziel einen Bildschirm zu.
- `design/` enthält Farben, Schrift, Bausteine, Symbole, Diagramme, Karten und gezeichnete Porträts.
- Reale Personen zeigen ein frei lizenziertes Foto, sonst ein Monogramm in Parteifarbe, fiktive ein gezeichnetes Porträt aus einem gespeicherten Zahlencode.
- Eigene Bilder werden verkleinert, ohne Metadaten neu geschrieben und nur im privaten App-Speicher abgelegt.

## Abweichungen vom Vorschlag im Auftrag

- **Dateien statt Room:** Der Spielstand wird immer ganz geladen und ganz geschrieben. Eine atomar ersetzte Datei mit Vorgängerfassung ist dafür einfacher und leichter zu exportieren.
- **Eigener Navigationsstapel statt Navigation Compose:** Ziele sind typisierte Objekte ohne Serialisierung in Routen.
