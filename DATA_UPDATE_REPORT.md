# Bericht zum Datenupdate 1.1.0

Abruf aller neuen Daten: 28. Dezember 2026. Stichtag und Berichtszeitraum sind getrennt: Der Start am 28.12.2026 nutzt zum Beispiel die Inflation vom November und das BIP der vier Quartale bis Q3/2026, weil spätere Werte noch nicht veröffentlicht waren.

## Bestand vor dem Update

| Feld in 1.0.2 | Befund | Jetzt |
|---|---|---|
| Stichtage | nur 01.01.2024 und 01.01.2025 | vier Ausgangslagen bis 28.12.2026 |
| Freies Datum | nahm den nächstliegenden, auch späteren Datensatz | letzter nicht späterer Stand |
| Amtsinhaber | 92 Personen, zwei Stände | 1.276 Personen, 565 Amtszeiten mit Beginn, Ende und Quelle |
| Bundestag | nur Spitzen, Sitze pauschal | alle Abgeordneten je Stichtag aus den amtlichen Stammdaten |
| Wahl 2025 | fehlte, Ersatz durch umgerechnetes Ergebnis 2021 | endgültiges amtliches Ergebnis je Wahlkreis |
| Umfragen | gerundete Modellwerte | Mittel von 7 bis 8 veröffentlichten Erhebungen je Stichtag mit Datum |
| Wirtschaft | gerundet, ohne Quelle je Wert | je Größe Quelle, Zeitraum und Einordnung |
| Haushalt | Soll 2024, Fortschreibung | zusätzlich Soll 2026 und beschlossener Haushalt 2027 |
| Weltdaten | bis 2023, Lücken mit Standardwerten gefüllt | Jahresreihen 2022 bis 2025, Lücken als geschätzt gekennzeichnet |
| BSW und tge | erschienen teils vor ihrer Gründung | erst ab Gründung |
| Bezirke HH/BE | Leitung direkt gewählt (falsch) | Wahl durch Bezirksversammlung oder BVV |

## Alt und neu

| Größe (Deutschland) | 1.0.2, Start 2025 | 1.1.0, Start 2025 | 1.1.0, Start 28.12.2026 | Quelle |
|---|---|---|---|---|
| BIP nominal, Mrd. € | 4.305 | 4.386,94 | 4.662,01 | Eurostat |
| Wachstum real, % | −0,2 | 0,0 | 1,1 | Eurostat |
| Inflation, % | 2,6 | 2,6 | 2,6 | Destatis |
| Arbeitslosenquote, % | 6,0 | 6,0 | 6,2 | Bundesagentur für Arbeit |
| Schulden gesamt (Maastricht), Mrd. € | gerundet | 2.671,8 | 2.924,7 | Eurostat |
| Verteidigungsetat, Mrd. € | 53,1 | 53,1 (Fortschreibung) | 82,7; Plan 2027: 109,8 | Bundeshaushalt |

| Umfragemittel, % | CDU/CSU | AfD | SPD | Grüne | Linke | BSW | FDP | Erhebungen |
|---|---|---|---|---|---|---|---|---|
| 01.01.2024 | 31,7 | 21,4 | 14,6 | 14,3 | 3,4 | modelliert | 5,0 | 7 |
| 01.01.2025 | 32,3 | 18,4 | 15,9 | 13,3 | 3,3 | 5,4 | 3,6 | 7 |
| 07.05.2025 | 26,1 | 24,3 | 15,4 | 11,5 | 9,9 | 3,9 | 3,6 | 8 |
| 28.12.2026 | 20,3 | 28,0 | 13,8 | 15,6 | 10,0 | 3,1 | 3,4 | 8 |

Institute und Veröffentlichungsdatum jeder Erhebung: `tools/daten/umfragen_mittel.json`.

## Ausdrücklich zu prüfende Personen

| Person | 01.01.2024 | 28.12.2026 | Quelle |
|---|---|---|---|
| Ulrich Siegmund | Fraktionsvorsitz AfD, Landtag Sachsen-Anhalt | Ministerpräsident von Sachsen-Anhalt seit 08.12.2026 | Landtag |
| Alice Weidel | Partei- und Fraktionsvorsitz AfD | unverändert | Partei, Bundestag |
| Tino Chrupalla | Partei- und Fraktionsvorsitz AfD | unverändert | Partei, Bundestag |
| Friedrich Merz | Partei- und Fraktionsvorsitz CDU | Bundeskanzler seit 06.05.2025, Parteivorsitz | Bundesregierung |
| Lars Klingbeil | Parteivorsitz SPD | Vizekanzler, Finanzminister, Parteivorsitz | Bundesregierung |
| Markus Söder | Ministerpräsident, Parteivorsitz CSU | unverändert | Bundesrat |
| Heidi Reichinnek | MdB | Fraktionsvorsitz Die Linke | Bundestag |
| Sahra Wagenknecht | MdB | kein Mandat, kein Parteivorsitz (seit 06.12.2025 Fabio De Masi neben Amira Mohamed Ali) | Bundestag, Presse |
| Robert Habeck | Vizekanzler, Wirtschaftsminister | kein Mandat, kein Regierungsamt | Bundestag |
| Christian Lindner | Finanzminister, Parteivorsitz FDP | kein Mandat; Parteivorsitz seit 30.05.2026 Wolfgang Kubicki | Bundestag, Wikidata |

Der Test `Amtsinhaber stimmen je Stichtag` hält diese Zuordnung fest. Für 2024 und 2025 wird nichts rückwirkend eingetragen.

## Abdeckung

| Bereich | Abdeckung |
|---|---|
| Bundesregierung, Bundespräsident, Bundestagspräsidentin | vollständig je Stichtag |
| Bundestag | vollständig: 734, 733, 630, 630 Mandate |
| Parlamentarische Staatssekretariate, Ausschussvorsitze | aus Bundestag und Bundesregierung |
| 16 Regierungschefinnen und -chefs | vollständig je Stichtag |
| Landesministerien | vollständig nur für 28.12.2026 |
| Partei- und Bundestagsfraktionsspitzen | vollständig |
| Landtagsfraktionen | nur 5 belegt, übrige fiktiv |
| Bürgermeisterämter | 80 Amtszeiten, 52 bis 61 Städte je Stichtag |
| Staats- und Regierungsspitzen der Welt | aus Wikidata je Stichtag, nicht amtlich gegengeprüft |

## Weltdaten ohne Wert für 2025

Von 202 Staaten und Gebieten: Bevölkerung 3, BIP 14, Wachstum 14, Arbeitslosigkeit 30, Inflation 37, Verteidigungsausgaben 52, Staatsschulden 189. In diesen Fällen gilt der letzte frühere Wert; fehlt auch der, zeigt die App „geschätzt“.

## Offen oder unsicher

- **Martin Huber** als CSU-Generalsekretär: Parteiseite, kein datierter Nachweis aus dem Dezember 2026.
- **Freie Wähler, Generalsekretariat:** Amtsbeginn nicht belegt.
- **Mitgliederzahlen** von CDU, CSU, SPD und Grünen Ende 2026: fortgeschrieben, als geschätzt geführt.
- **Oberbürgermeisterämter** in München, Augsburg, Schwerin und Niedersachsen: Nachfolge nach den Wahlen 2026 nicht sicher belegt, deshalb frei gelassen und im Spiel fiktiv besetzt.
- **Wahltermine ab 2027**, die noch nicht amtlich feststehen: nach regulärer Wahlperiode geschätzt, auch die Bundestagswahl am 25.02.2029.
- **BW und RP 2026:** vorläufiges Endergebnis.
- **Haushalt 2025:** vorläufige Haushaltsführung, daher Fortschreibung von 2024 als Modellwert.
- **Landeshaushalte:** Volumen aus Einwohnerzahl und BIP abgeleitet, keine amtlichen Einzelpläne.
- **Petra Olschowski:** Geburtstag geschätzt, öffentlich ist nur das Jahr.
