# Datenquellen

Maschinenlesbar: [`docs/datenmanifest.json`](docs/datenmanifest.json). Die Umwandlung aus den Rohdaten steht in `tools/`.

Historische Tatsachen gelten für die Stichtage **1. Januar 2024** und **1. Januar 2025**. Alles danach ist Simulation. Andere Startdaten verwenden den nächstliegenden Datensatz und sind in der App als Alternativgeschichte gekennzeichnet.

| Datensatz | Inhalt | Quelle | Stand | Einordnung | Lizenz |
|---|---|---|---|---|---|
| `wahlkreise` | 299 Wahlkreise: Wahlberechtigte, Wählende, Erst- und Zweitstimmen 2021 umgerechnet auf den Zuschnitt 2025; Strukturdaten | [Die Bundeswahlleiterin, Wiesbaden](https://www.bundeswahlleiterin.de/bundestagswahlen/2025/wahlkreiseinteilung.html) | Umrechnung und Strukturdaten 2024 | amtlich, unverändert übernommen | dl-de/by-2-0 |
| `karte_de` | Umrisse der Wahlkreise und Länder | [Die Bundeswahlleiterin; © GeoBasis-DE / BKG 2024](https://www.bundeswahlleiterin.de/bundestagswahlen/2025/wahlkreiseinteilung/downloads.html) | 2024 | amtlich, vereinfacht | dl-de/by-2-0 |
| `gemeinden` | Auswahl spielbarer Orte mit Einwohnerzahl und Wahlkreis | [Die Bundeswahlleiterin (Zuordnung); Einwohner gerundet](https://www.bundeswahlleiterin.de/bundestagswahlen/2025/wahlkreiseinteilung.html) | Ende 2023 | Zuordnung amtlich, Einwohner gerundet, Kommunalwahltermine teils modelliert | dl-de/by-2-0 |
| `landtage` | Wahlergebnisse, Sitze, Regierungen, Wahltermine der 16 Länder | Landeswahlleitungen, Zusammenstellung von Hand | 01.01.2024 und 01.01.2025 | historische Tatsachen, gerundet; künftige Termine nach regulärer Wahlperiode geschätzt | Tatsachenangaben |
| `amtsinhaber` | 92 Personen mit öffentlichen Ämtern an beiden Stichtagen | [Zusammenstellung von Hand, Geburtsdaten gegen Wikidata geprüft](https://www.wikidata.org/) | 01.01.2024 und 01.01.2025 | historische Tatsachen; Fähigkeiten einheitlich neutral gesetzt | CC0 (Wikidata) |
| `parteien` | Name, Gründung, Mitgliederzahl, Umfrage, Positionen | Zusammenstellung von Hand | Anfang 2024 und Anfang 2025 | Mitglieder und Umfragen gerundet; Kasse und Positionen Modellwerte | Tatsachenangaben, eigene Zusammenfassungen |
| `laender_welt` | 202 Staaten und Gebiete: Bevölkerung, BIP, Wachstum, Arbeitslosigkeit, Inflation, Schulden, Verteidigung, Hauptstadt, Regierungsspitze | [Weltbank (WDI); Wikidata; Natural Earth](https://databank.worldbank.org/source/world-development-indicators) | letzter verfügbarer Wert bis 2023 | amtliche Reihen, Ausreißer begrenzt; fehlende Werte durch Standardwerte ersetzt; Vertrauen und Handelsgewicht Modellwerte | CC BY 4.0; CC0; gemeinfrei |
| `karte_welt` | Umrisse, 1:10 Mio. | [Natural Earth, Fassung „Germany point of view“](https://www.naturalearthdata.com/) | 5.1.1 | vereinfacht | gemeinfrei |
| `wirtschaft` | BIP, Inflation, Arbeitslosigkeit, Schulden, Ressortausgaben, Wirtschaftsbereiche | [Gerundet nach Destatis, Bundesagentur für Arbeit, Bundesbank, Bundeshaushalt 2024](https://www.bundeshaushalt.de/) | Jahresbeginn 2024 und 2025 | gerundete Startwerte, nicht zeilenweise mit der Quelle abgeglichen; Verlauf Modell | Tatsachenangaben |
| `wehr` | Personal je Organisationsbereich, Reserve | [Gerundet nach öffentlichen Angaben der Bundeswehr](https://www.bundeswehr.de/) | 2024 | gerundet; Bereitschaft, Material, Moral und Projektkosten sind Spielwerte | Tatsachenangaben |

Pflichtangaben: Die Bundeswahlleiterin, Wiesbaden 2024/2025, [Datenlizenz Deutschland – Namensnennung – Version 2.0](https://www.govdata.de/dl-de/by-2-0). © GeoBasis-DE / BKG 2024. The World Bank, World Development Indicators, CC BY 4.0. Die Daten wurden zusammengefasst und die Geometrien vereinfacht.

## Modellgrenzen

- **Wahlrecht:** Stand der Reform 2023 mit 630 Sitzen, Zweitstimmendeckung und der nach dem Urteil vom 30. Juli 2024 fortgeltenden Grundmandatsklausel. Der Bundestag des Starts 2024 hat noch 736 Sitze.
- **Ergebnis 2021:** Prozentwerte auf Wahlkreise 2025 umgerechnet, Sitzverteilung nach damaligem Recht.
- **Länder:** Wahlperioden und Hürden, aber kein Überhang und Ausgleich und keine Sonderregeln wie Kumulieren.
- **Kommunen:** ein vereinheitlichtes Modell. Bezirke in Hamburg und Berlin werden wie Gemeinden behandelt; die Leitung wird dort direkt gewählt, was rechtlich nicht zutrifft.
- **Ämter:** Nicht einzeln recherchierte Posten, etwa viele Landesministerien, besetzt das Spiel mit fiktiven Personen.
- **Fähigkeiten realer Personen:** einheitliche neutrale Werte. Das Spiel bewertet niemanden.
- **Umfragen:** die Institute sind erfunden, die Startwerte gerundete Modellwerte.
- **Strittige Gebiete:** Darstellung nach der deutschen Sichtweise von Natural Earth, mit Hinweis im Länderprofil.
