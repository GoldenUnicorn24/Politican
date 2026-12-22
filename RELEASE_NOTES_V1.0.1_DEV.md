# Politican – Entwicklungsstand 1.0.1

Ausgangspunkt: Claude V1.0.0, Commit 9c5813172cce22e2cc9b5ef7cb1e69fc0813f217.

- 92 reale Porträts aus Wikimedia Commons, lokal gebündelt, mit Autoren- und Lizenznachweis; eigene Importe haben weiter Vorrang, fehlende Fotos werden neutral dargestellt.
- Privatleben: deterministischer eigener Tagesplan der Partnerfigur für Arbeit, Hobbys und reservierte Termine. Gemeinsame Unternehmungen belegen ausschließlich gemeinsame freie Zeit. Kein Geld-, Energie- oder Zeitverlust, wenn kein passender Zeitraum vorhanden ist.
- Einladungen berücksichtigen freie Abende. Alltag im Partnerchat reagiert auf den simulierten Tagesplan.
- Verzögerte NPC-Antworten behalten zusätzlich Ton, Thema und Erkennungssicherheit. Alte Spielstände mit alten Warteschlangeneinträgen bleiben lesbar.
- Neuer Regressionstest für gemeinsame Zeitfenster und Kostenfreiheit bei Konflikten.

## Verifikation
48 Regel-/Datentests und Langlauf mit 3 Seeds (21.915 simulierte Tage) bestanden, Kotlin 2.2.21 manuell kompiliert. Android-Gradle-Build blockiert bei Auflösung des Android-Gradle-Plugins; kein neuer APK-Nachweis.

## Einschränkungen
Dies ist ein Entwicklungsstand, kein bestätigter Release. Das Chatsystem bleibt regel- und vorlagenbasiert; es enthält kein neuronales Sprachmodell. Parteilogos und andere offene V1-Anforderungen sind weiterhin separat zu bearbeiten. Porträts sind repräsentativ und nicht zwingend aus dem gewählten Startjahr.
