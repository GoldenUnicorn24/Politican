# Politican 1.1.0

Versionscode 10100, Basis 1.0.2-dev.

## Neu

- **Aktuelle Lage als Start:** 28. Dezember 2026, dazu 7. Mai 2025, 1. Januar 2025 und 1. Januar 2024. Ein freies Datum nutzt den letzten früheren Stand.
- **Echte Ämter und Mandate:** 1.276 Personen, alle Abgeordneten des Bundestages, Bundes- und Landesregierungen, 52 bis 61 Rathäuser, mit Beginn, Ende und Quelle.
- **Endgültiges Ergebnis der Bundestagswahl 2025** in allen 299 Wahlkreisen, Haushalt 2026 und beschlossener Haushalt 2027.
- **Freundschaften mit Politikerinnen und Politikern aller Parteien:** kennenlernen, zusammenarbeiten, einladen, widersprechen. Fünf Stufen, die Monate bis Jahre brauchen. Suche nach Name, Amt, Partei und Land.
- **Politischer Alltag:** Aufgaben mit Fristen, Team, Ausschuss, Änderungsanträge, Anträge auf dem Parteitag, Landeshaushalt, Länderrunde, Bezirksamt in Hamburg und Berlin, Jahresbilanz, Zeitstrahl.
- **Heute:** genau eine Hauptsache, darunter Termine und offene Entscheidungen. In den ersten Tagen führt sie durch die Einstiegsschritte.
- **Daten und Modell:** Seite mit Stichtag, Abdeckung, Quellen und Grenzen.

## Behoben

- Starke Parteien verloren allein durch Zeitablauf an Zustimmung.
- Freie Startdaten griffen auf spätere Ereignisse vor.
- Bezirksamtsleitungen wurden direkt gewählt.
- Verschobene Termine belegten zwei Zeitfenster, Nachrichten erschienen doppelt.
- Geltende Gesetze ließen sich jedes Jahr erneut beschließen.
- Alte Bundestagswahlen verschwanden aus dem Archiv.
- Ausgeschiedene reale Personen verschwanden aus dem Spiel.

Einzelheiten mit Ursache und Test: [`docs/PLAN_1.1.0.md`](docs/PLAN_1.1.0.md).

## Spielstände

Stände aus 1.0.x laufen weiter und behalten ihre Ausgangslage. Vor der ersten Umstellung sichert die App die Originaldatei; sie lässt sich unter „Spielstände“ exportieren und läuft auch in der alten Version.

**Vor einem Wechsel der APK immer exportieren:** Spielstände › Stand antippen › Als Datei exportieren. Eine Test-APK mit Debug-Schlüssel lässt sich nicht über eine anders signierte Version installieren. Dann muss die alte App deinstalliert werden, und dabei gehen nicht exportierte Stände verloren.

## Grenzen

Reale Personen sprechen nicht in wörtlicher Rede. Begegnungen erscheinen als Bericht mit dem Zusatz „(Simulation)“ und sagen nichts über ihr wirkliches Leben aus. Offene Punkte stehen in [`REQUIREMENTS.md`](REQUIREMENTS.md).
