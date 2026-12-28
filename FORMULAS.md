# Formeln und Modellannahmen

Alle Größen sind Modellwerte für ein Spiel. Sie sollen nachvollziehbar reagieren, nicht die Wirklichkeit vorhersagen. Maßgeblich ist der genannte Quelltext in `sim/src/main/kotlin/de/politican/sim`.

Schreibweise: `N` ist eine angenähert standardnormalverteilte Zufallszahl, Indizes laufen von 0 bis 100, Positionen von −100 bis +100.

## Unterstützung und Umfragen (`Waehler.kt`)

Neun Wählergruppen mit eigenen Positionen und Themengewichten. Ihr Anteil je Land folgt aus Dichte, Einkommen, Altersaufbau und Arbeitslosigkeit der Wahlkreise.

```
Nähe(p, g)   = − Σ w(g,i) · t(i) · ((pos(p,i) − pos(g,i)) / 100)² / Σ w(g,i) · t(i)
Nutzen(p)    = Basis(p, Land) + 3,1 · Nähe + Stimmung(p) + Stimmung(p, Land)
Anteil(p, g) = exp(Nutzen(p)) / Σ exp(Nutzen)
```

- `t` ist die Themenkonjunktur (0,45 bis 2,3) und kehrt monatlich um 9 % zu 1 zurück.
- `Basis` wird zum Start so bestimmt, dass Bund und Länder die Ausgangswerte treffen.
- Jede Änderung der Stimmung wird mit Grund verbucht. Daraus entsteht die Anzeige „Was die Umfrage bewegt“. Grenzen: Bund ±1,6, Land ±1,3.
- Stammwählerschaft: monatlich 2,2 % der Stimmung plus Zufall, Rückzug von 0,5 % zum Ausgangswert. Gedämpft (ab 24 % im Land) wird nur, was über den Ausgangswert hinausgeht. Damit bleibt jede Partei ohne politischen Anlass im Mittel dort, wo sie startet.
- Regierungen gewinnen oder verlieren mit `(Zustimmung − 49) / 100`; 49 ist das Mittel im Langlauf.
- Startwert ist das Mittel der veröffentlichten Umfragen zum Stichtag (`parteien.txt`), auf 100 % normiert.
- Umfrage im Spiel: Stichprobe 1.000 bis 2.300, Fehler `N · √(p(1−p)/n) · 1,35`, Rundung auf halbe Punkte.

## Bundestagswahl (`Wahlen.kt`)

1. Je Wahlkreis: Landeswert × regionaler Faktor aus der letzten Wahl vor dem Stichtag (2021, ab dem Start 07.05.2025 das amtliche Ergebnis 2025) × `exp(N·0,055 + N·0,035 + N·0,03)` (Bund, Land, Wahlkreis).
2. Erststimmen weichen nach dem Muster von 2021 ab und enthalten den persönlichen Faktor der Spielfigur aus Bekanntheit, Rhetorik, Glaubwürdigkeit und Ansprache.
3. Zugang zur Sitzverteilung: 5 % der Zweitstimmen, drei Grundmandate (nicht beim Start 2024, siehe DATA_SOURCES) oder Partei einer nationalen Minderheit.
4. Oberverteilung von 630 Sitzen nach Sainte-Laguë, danach Unterverteilung auf die Landeslisten.
5. Wahlkreissiege zählen nur bei Zweitstimmendeckung; es gelten die höchsten Erststimmenanteile je Land und Partei.

Gleichstände löst eine feste alphabetische Reihenfolge der Parteikennungen statt eines Loses. Landtagswahlen verwenden Regelgröße, Hürde und Sainte-Laguë ohne Überhang und Ausgleich, Kommunalwahlen verzichten auf Hürde und Kumulieren. Ein Bürgermeisteramt geht ohne absolute Mehrheit in die Stichwahl. In Hamburg und Berlin wird nur die Bezirksversammlung oder BVV gewählt; ein Bündnis mit Mehrheit (`Wahlen.bezirksmehrheit`) bestimmt danach die Bezirksamtsleitung.

## Wahlkampf (`Aktionen.kt`)

Jede Aktion gibt der eigenen Partei einen Schub im eigenen Bundesland: Kundgebung 0,008 · Rhetorik/50, gewonnene Debatte 0,007, Plakate 0,005, Haustür und Infostand 0,003, geteilt durch `1 + 0,38 · Wiederholungen der letzten Zeit`. Führt die Spielfigur mit Parteivorsitz oder Kanzlerkandidatur in eine Bundestagswahl, wirken Kundgebungen, Debatten, Plakate und Themenwahl zusätzlich mit 60 % bundesweit. Der Schub ist für jede Partei gleich; wie viele Prozentpunkte daraus werden, hängt von Ausgangswert und Wählergruppen ab.

**Wissen** (0 bis 100 je Politikfeld) verstärkt Reden, Beiträge und Gegenentwürfe zum Thema um `Wissen / 200`, erhöht die Aussicht in Debatten über die eigenen Wahlkampfthemen um bis zu 10 Prozentpunkte und zählt bei der Vergabe von Ressorts.

**Freier Modus:** hebt nur die Punktegrenze von 510 und die Spanne 25 bis 75 auf. Alle Formeln bleiben gleich.

## Innerparteiliche Wahlen (`Parteiwesen.kt`)

Rückhalt ist die Summe benannter Faktoren: Nähe zum Programm, Ämter, Ansehen (× 0,26), Beziehungen, Netzwerk, Bekanntheit, Auftreten, Glaubwürdigkeit, Dauer der Mitgliedschaft. Gegenkandidaturen durchlaufen dieselbe Rechnung. Stimmenanteile folgen aus einer Exponentialfunktion des Rückhalts mit Streuung. Die Faktoren werden nach der Wahl angezeigt.

Wege nach oben brauchen Zeit: Der Bundesvorsitz verlangt 540 Tage in einem Amt ab Rang 45, die Kanzlerkandidatur 540 Tage ab Rang 48. Beides gilt für jede Partei; ausgenommen ist nur die selbst gegründete.

**Abspaltung:** `Konflikt = (60 − Geschlossenheit) − 30 · Dynamik`. Über 5,5 kann sich ein Flügel einer Partei mit mehr als 9 % abspalten; es entsteht eine neue Partei mit eigener Führung.

Bekanntheit und Ansehen haben je politischer Ebene eine weiche Obergrenze, damit häufiges Wiederholen keine Karriere ersetzt.

## Gesetzgebung (`Parlamente.kt`)

```
Haltung = 0,62 · Programmnähe + Koalitionsdisziplin + Oppositionsrolle + Kosten + Kompromiss + Überzeugungsarbeit
Zustimmung = 1 / (1 + exp(−(Haltung + 5N) / 11))
```

Fraktionen stimmen überwiegend geschlossen. Die Zahl der Abweichungen steigt bei knapper Haltung und geringer Geschlossenheit. Im Bundesrat stimmen Länder einheitlich; uneinige Landesregierungen enthalten sich.

Wirkung einer Maßnahme: Zielwert × Umfang, linear ansteigend über die angegebenen Monate. Mehrere Maßnahmen auf dieselbe Größe sättigen (`g · tanh(x/g)`), sie addieren sich nicht unbegrenzt.

Eine bereits geltende Regelung lässt sich im selben Umfang (±10) nicht erneut beschließen. Ein anderer Umfang ersetzt die alte Fassung.

**Änderungsantrag** im Ausschuss: Erfolg `0,3 + Summe der Faktoren / 110` (5 bis 90 %), Faktoren sind Sachkunde, Verhandlungsgeschick, Stärke der Partei, Regierungsmehrheit (+14) oder Opposition (−12), Mitgliedschaft im zuständigen Ausschuss (+12). Angenommen ändert er den Umfang um ein Viertel.

**Parteitagsantrag:** `Ja = 48 + Faktoren + 6N`, geheim. Eine Mehrheit verschiebt die Parteiposition um 9 Punkte.

## Politischer Alltag (`Arbeitsplatz.kt`)

Montags entstehen je nach Amt null bis drei Aufgaben. Selbst erledigt wirkt eine Aufgabe voll, vom Team nach drei Tagen zur Hälfte, nach Fristablauf kostet sie Glaubwürdigkeit und Ansehen. Die Zahl gleichzeitig delegierter Aufgaben entspricht den Mitarbeitenden. `Verankerung` (0 bis 100) verbessert Direktwahlen und fällt monatlich um 3 % des Abstands auf 45 zurück.

**Landeshaushalt:** Volumen `Einwohner · 6.150 €` (Modellwert), sechs Bereiche, je ±20 %. Mehrausgaben höchstens 0,35 % des Landes-BIP. Nötig ist die Mehrheit im Landtag. Wirkung auf den Bereichsindex: `(Faktor − 1) · 26`.

## Netzwerk und Freundschaft (`Netzwerk.kt`)

Sympathie, Vertrauen, Respekt, Arbeitsbeziehung und politische Übereinstimmung sind getrennte Werte. Für alle Personen gilt dieselbe Rechnung; der Code kennt keine Partei- oder Personenausnahme.

```
Aussicht auf Antwort = (62 − Unterschied der Ämter + Netzwerk + Bekanntheit + gleiche Partei 10 + gleiches Land 7 + Verhältnis) · Verfügbarkeit
Wirkung einer Begegnung ~ (0,72 + Übereinstimmung/360 + (Harmonie − 60)/200 + Empathie/500) / (1 + 0,05 · Wiederholungen) / Enge
Enge = 1 + 0,25 · (vertraute Kontakte über drei)
```

| Stufe | Bedingung |
|---|---|
| Bekannt | erste Begegnung |
| Beruflicher Kontakt | 3 Begegnungen, Arbeitsbeziehung 14, Respekt 44 |
| Vertrauter politischer Kontakt | 6 Begegnungen, 3 verschiedene Anlässe, Vertrauen 52, Respekt 50, 90 Tage |
| Freundschaft | 4 persönliche Treffen, Sympathie 68, Vertrauen 66, 300 Tage |

- `Harmonie` (45 bis 90) ist je Spielstand und Person zufällig und hat keinen Bezug zur Partei.
- Verfügbarkeit folgt dem Kalender: Wahlkampf 0,55, Koalitionsverhandlung 0,6, Bundesregierung 0,7, Sommerpause 1,15.
- Ohne Kontakt über 120 bis 200 Tage kühlt das Verhältnis ab, Rückstufung erst mit Abstand zur Aufstiegsschwelle.
- Ein Parteiwechsel kostet Vertrauen, bei Freundschaften nur 40 % davon.
- Freundschaft verändert weder Ämter noch Stimmen noch staatliche Mittel.

## Koalition (`Regieren.kt`)

Zufriedenheit eines Partners = Programmnähe + inhaltliche Einigung (je Punkt nachgeben, Kompromiss, durchsetzen) + Ressortverteilung gegenüber dem Sitzanteil + Beziehung + Verhandlungsgeschick + Regierungswille. Unter etwa 15 lehnt er ab, nach fünf Runden bricht er ab. Danach entscheidet die eigene Basis; unter 50 % ist der Vertrag gescheitert.

## Wirtschaft (`Oekonomie.kt`, monatlich)

Nominale Größen in Mrd. EUR je Jahr, Preisniveau 100 zum Spielstart.

| Größe | Regel (gekürzt) |
|---|---|
| Potenzialwachstum | 0,65 + Maßnahmen + Infrastruktur, Forschung, Digitalisierung + Zuwanderung − Alterung − Energiepreis, −0,9 bis 2,6 |
| Produktionslücke | 0,945 · Vormonat + 0,05 · Fiskalimpuls − 0,035 · (Realzins − 0,6) + Weltnachfrage + Schock |
| Inflation | nähert sich monatlich um 11 % an 2 + 0,32 · Lücke + Maßnahmen + 0,035 · (Energiepreis − 100) an |
| Arbeitslosigkeit | nähert sich um 7,5 % an 5,6 − 0,42 · Lücke + Maßnahmen an |
| Leitzins | Taylor-Regel 0,9 + π + 0,5 (π − 2) + 0,2 · Lücke, höchstens 0,14 Punkte je Monat |
| Zins auf Bundesschuld | gleitende Refinanzierung über rund 80 Monate, Aufschlag ab 65 % Schuldenquote |
| Bereichsindex | Grundwert + 14 · (Mittel/Grundbedarf − 1) + Maßnahmen − Verschleiß, monatlich 5,5 % Annäherung |

Startwerte je Stichtag stehen mit Quelle in `wirtschaft.txt`. Der Impuls des Haushalts misst sich am Defizit der Ausgangslage, das sich langsam (3 % je Monat) anpasst.

Zulässige Nettokreditaufnahme: `BIP · (0,35 % + 0,22 % · negative Lücke)`, mit Reform der Schuldenregel zusätzlich 0,9 %. Ab dem Start 07.05.2025 kommt die Bereichsausnahme hinzu: Verteidigungsetat und sicherheitsbezogene Ausgaben oberhalb von 1 % des BIP zählen nicht mit. Ohne beschlossenen Haushalt gilt vorläufige Haushaltsführung.

## Privatleben (`Leben.kt`)

- Erholung je Nacht: 37 + Gesundheit − Stress + Wohnkomfort + Urlaub, geteilt durch die Schwierigkeit.
- Arbeit belegt werktags zwei Zeitfenster (Vollzeit) oder eines. Bundesweite Feiertage sind frei.
- Stress nähert sich täglich um 7 % einem Zielwert aus Amt, Arbeit, Geldsorgen und Beziehung.
- Netto: vereinfachter gestaffelter Abzug, keine Steuerberechnung. Partei-, Wahlkampf- und Staatsgeld sind getrennte Konten.
- Beziehungsschritte brauchen Nähe und die Zustimmung der anderen Person.
- Nähe wächst auch durch Zuneigung: Ziel `(Sympathie + Vertrauen)/2 − 22`, höchstens 62, solange der letzte Kontakt keine 14 Tage her ist. Ab 20 „Näher kennengelernt“, ab 45 „Gut befreundet“.

## Beziehungen zu erfundenen Figuren (`Bindung.kt`)

| Größe | Regel |
|---|---|
| Stufen im Privaten | Begegnungen `2 + 2·Stufe`, Sympathie `44 + 6·Stufe`, Vertrauen `38 + 7·Stufe` |
| Enge Freundschaft | Freundschaft, Vertrauen 80, Sympathie 76, 16 Begegnungen, davon 8 persönlich |
| Lebensfaden | 26 bis 58 Tage, Aussicht `0,46 + 0,17 · Hilfe`, höchstens 0,94; höchstens drei gleichzeitig |
| Versöhnung | `52 + 22 (persönlich) + Vertrauen/4 + Empathie/5 + 8 (2 bis 40 Tage Abstand) ± Charakter − Schwere − 25 (unter 3 Tagen erneut)`, 4 bis 96 % |
| Geheimnis verraten | 65 % Entdeckung: Vertrauen −20, Streit mit Schwere 48 |
| Eifersucht | je Treffen mit anderen +2, nach 7 Tagen ohne gemeinsame Zeit +8, nach 14 Tagen +14; Gespräch ab 42 |
| Eigenes Gesetz | Übereinstimmung über 34: Respekt +5; unter −34: Vertrauen −3; unter −58 bei direkten, skeptischen oder ehrgeizigen Figuren Streit |

## Bundeswehr und Außenpolitik

Beschaffungen kosten Geld über ihre Laufzeit und wirken erst nach Lieferung; Verzögerungen treten zufällig auf, bei höherer Schwierigkeit öfter. Beziehungen zu Staaten verändern sich durch Handlungen, Bündnisse, Spannung und Regierungswechsel. EU-Beschlüsse brauchen eine qualifizierte Mehrheit (55 % der Staaten, 65 % der Bevölkerung) oder Einstimmigkeit.

## Schwierigkeit

Verändert Kosten und Erholung, Stärke der Konkurrenz, Nachsicht der Gremien und Umfrageunsicherheit. Keine Partei erhält im Quelltext einen eigenen Bonus oder Malus.
