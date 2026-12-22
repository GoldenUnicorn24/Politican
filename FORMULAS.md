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
- Umfrage: Stichprobe 1.000 bis 2.300, Fehler `N · √(p(1−p)/n) · 1,35`, Rundung auf halbe Punkte.

## Bundestagswahl (`Wahlen.kt`)

1. Je Wahlkreis: Landeswert × regionaler Faktor aus dem Ergebnis 2021 × `exp(N·0,055 + N·0,035 + N·0,03)` (Bund, Land, Wahlkreis).
2. Erststimmen weichen nach dem Muster von 2021 ab und enthalten den persönlichen Faktor der Spielfigur aus Bekanntheit, Rhetorik, Glaubwürdigkeit und Ansprache.
3. Zugang zur Sitzverteilung: 5 % der Zweitstimmen, drei Grundmandate oder Partei einer nationalen Minderheit.
4. Oberverteilung von 630 Sitzen nach Sainte-Laguë, danach Unterverteilung auf die Landeslisten.
5. Wahlkreissiege zählen nur bei Zweitstimmendeckung; es gelten die höchsten Erststimmenanteile je Land und Partei.

Gleichstände löst eine feste alphabetische Reihenfolge der Parteikennungen statt eines Loses. Landtagswahlen verwenden Regelgröße, Hürde und Sainte-Laguë ohne Überhang und Ausgleich, Kommunalwahlen verzichten auf Hürde und Kumulieren. Ein Bürgermeisteramt geht ohne absolute Mehrheit in die Stichwahl. Bezirke in Hamburg und Berlin werden vereinfacht wie Gemeinden behandelt.

## Innerparteiliche Wahlen (`Parteiwesen.kt`)

Rückhalt ist die Summe benannter Faktoren: Nähe zum Programm, Ämter, Ansehen (× 0,26), Beziehungen, Netzwerk, Bekanntheit, Auftreten, Glaubwürdigkeit, Dauer der Mitgliedschaft. Gegenkandidaturen durchlaufen dieselbe Rechnung. Stimmenanteile folgen aus einer Exponentialfunktion des Rückhalts mit Streuung. Die Faktoren werden nach der Wahl angezeigt.

Bekanntheit und Ansehen haben je politischer Ebene eine weiche Obergrenze, damit häufiges Wiederholen keine Karriere ersetzt.

## Gesetzgebung (`Parlamente.kt`)

```
Haltung = 0,62 · Programmnähe + Koalitionsdisziplin + Oppositionsrolle + Kosten + Kompromiss + Überzeugungsarbeit
Zustimmung = 1 / (1 + exp(−(Haltung + 5N) / 11))
```

Fraktionen stimmen überwiegend geschlossen. Die Zahl der Abweichungen steigt bei knapper Haltung und geringer Geschlossenheit. Im Bundesrat stimmen Länder einheitlich; uneinige Landesregierungen enthalten sich.

Wirkung einer Maßnahme: Zielwert × Umfang, linear ansteigend über die angegebenen Monate. Mehrere Maßnahmen auf dieselbe Größe sättigen (`g · tanh(x/g)`), sie addieren sich nicht unbegrenzt.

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

Zulässige Nettokreditaufnahme: `BIP · (0,35 % + 0,22 % · negative Lücke)`, mit Reform der Schuldenregel zusätzlich 0,9 %. Ohne beschlossenen Haushalt gilt vorläufige Haushaltsführung.

## Privatleben (`Leben.kt`)

- Erholung je Nacht: 37 + Gesundheit − Stress + Wohnkomfort + Urlaub, geteilt durch die Schwierigkeit.
- Arbeit belegt werktags zwei Zeitfenster (Vollzeit) oder eines. Bundesweite Feiertage sind frei.
- Stress nähert sich täglich um 7 % einem Zielwert aus Amt, Arbeit, Geldsorgen und Beziehung.
- Netto: vereinfachter gestaffelter Abzug, keine Steuerberechnung. Partei-, Wahlkampf- und Staatsgeld sind getrennte Konten.
- Beziehungsschritte brauchen Nähe und die Zustimmung der anderen Person.

## Bundeswehr und Außenpolitik

Beschaffungen kosten Geld über ihre Laufzeit und wirken erst nach Lieferung; Verzögerungen treten zufällig auf, bei höherer Schwierigkeit öfter. Beziehungen zu Staaten verändern sich durch Handlungen, Bündnisse, Spannung und Regierungswechsel. EU-Beschlüsse brauchen eine qualifizierte Mehrheit (55 % der Staaten, 65 % der Bevölkerung) oder Einstimmigkeit.

## Schwierigkeit

Verändert Kosten und Erholung, Stärke der Konkurrenz, Nachsicht der Gremien und Umfrageunsicherheit. Keine Partei erhält im Quelltext einen eigenen Bonus oder Malus.
