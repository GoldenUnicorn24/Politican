# Politican

Politische Lebenssimulation für Android. Du spielst eine Person, keinen Staat: vom ersten Treffen im Ortsverein über Rat, Landtag und Bundestag bis ins Kanzleramt, mit Partnerschaft, Freunden, Beruf und Konto. Deutschsprachig, Hochformat, vollständig offline.

> Politican ist eine Alternativsimulation. Es macht keine Wahlprognose und keine Aussage über künftiges Verhalten realer Personen. Reale Personen erscheinen nur mit öffentlich dokumentierten Ämtern zum Startdatum. Freundschaften und Begegnungen mit ihnen sind erfunden. Alle Dialoge, Werte und Ereignisse danach sind erfunden oder modelliert.

| | | |
|---|---|---|
| ![Ausgangslage](docs/screenshots/21_ausgangslage.jpg) | ![Heute](docs/screenshots/04_ueberblick.jpg) | ![Netzwerk](docs/screenshots/22_netzwerk.jpg) |

## Was drin ist

- **Ausgangslagen:** 28.12.2026, 07.05.2025, 01.01.2025, 01.01.2024 oder ein freies Datum, mit echten Ämtern, Mandaten und Wahlergebnissen bis zum Stichtag.
- **Netzwerk:** 1.276 Personen, Suche, fünf Beziehungsstufen bis zur Freundschaft über Parteigrenzen hinweg.
- **Alltag:** Aufgaben, Team, Ausschuss, Änderungs- und Parteitagsanträge, Landeshaushalt.
- **Laufbahn:** Parteibeitritt oder eigene Partei, Vorstandswahlen, Aufstellungen, Mandate, Fraktionsämter, Ministerien, Kanzleramt, Opposition, Machtverlust, Ruhestand.
- **Wahlen:** Bundestag mit 299 Wahlkreisen und Zweitstimmendeckung, 16 Länder, Europa, Kommunen, Bürgermeisteramt mit Stichwahl, Bundesversammlung.
- **Staat:** Gesetzgebung mit Bundesrat und Vermittlung, 99 Maßnahmen, Haushalt mit Schuldenregel, Koalitionsverhandlungen, Vertrauensfrage, Misstrauensvotum.
- **Welt:** Wirtschaftsmodell, 201 weitere Staaten und Gebiete, EU-Vorhaben, NATO, Bundeswehr auf strategischer Ebene.
- **Privat:** Partnereditor, Kinder, Wohnen, Finanzen, Gesundheit, Tagebuch. Erfundene Freunde, Familie und Partner haben Charakter, eigene Sorgen, Geheimnisse, Streit und ein Gedächtnis; über 20 gemeinsame Unternehmungen und Gesten.
- **Inhalte:** 158 Ereignisvorlagen, Gespräche mit Rückfragen und Erinnerung, Nachrichten aus dem Spielzustand.
- **Sprachmodell (freiwillig):** Gemma 4 formuliert auf 64-Bit-ARM-Geräten die Antworten erfundener Figuren, vollständig auf dem Gerät. Einmal von Hand laden, siehe „Einstellungen › Gespräche“. Ohne Modell schreibt das Spiel selbst.

## Installieren

Vorher Spielstände exportieren (Spielstände › Stand antippen › Als Datei exportieren). APK auf das Gerät kopieren, öffnen und die Installation aus dieser Quelle erlauben. Android 8.0 (API 26) oder neuer. Politican fragt keine Berechtigungen ab und hat keine Internetberechtigung.

## Bauen

Voraussetzungen: JDK 21, Android SDK mit Plattform 36. Alles andere holt der Gradle-Wrapper.

```bash
./gradlew :sim:test                  # Simulation, 100 Seeds (5 bis 8 Minuten)
./gradlew :app:testDebugUnitTest     # Oberfläche und Speicherung
./gradlew :app:lintRelease :app:assembleRelease
```

Kürzerer Langlauf: `./gradlew :sim:test -Dpolitican.seeds=10`. Bildschirmfotos der laufenden Oberfläche: `./gradlew :app:testDebugUnitTest --tests '*BilderTest*' -Proborazzi.test.record=true`, Ausgabe in `app/build/bilder`.

### Signatur

Der Release-Schlüssel liegt nicht im Repository. Lokal liest Gradle `keystore.properties` (von Git ignoriert):

```properties
storeFile=/pfad/politican-release.jks
storePassword=…
keyAlias=politican
keyPassword=…
```

In GitHub Actions kommen dieselben Werte aus den Secrets `POLITICAN_KEYSTORE_BASE64`, `POLITICAN_STORE_PASSWORD`, `POLITICAN_KEY_ALIAS` und `POLITICAN_KEY_PASSWORD`. Fehlen sie, wird mit dem Debug-Schlüssel signiert. Eine so signierte APK trägt den Versionsnamen `…-test` und lässt sich nicht über eine mit dem Release-Schlüssel signierte installieren.

## Weiterlesen

[Architektur](ARCHITECTURE.md) · [Formeln](FORMULAS.md) · [Abnahmematrix](REQUIREMENTS.md) · [Testbericht](TEST_REPORT.md) · [Datenquellen](DATA_SOURCES.md) · [Datenupdate](DATA_UPDATE_REPORT.md) · [Plan und Fehlermatrix](docs/PLAN_1.1.0.md) · [Bildnachweise](ASSET_CREDITS.md) · [Inhalte erweitern](docs/INHALTE.md) · [Versionshinweise](RELEASE_NOTES_V1.2.0.md), [1.1.1](RELEASE_NOTES_V1.1.1.md), [1.1.0](RELEASE_NOTES_V1.1.0.md)

Für den Quelltext ist keine Lizenz festgelegt; das entscheidet die Inhaberin oder der Inhaber des Repositorys. Für Bilder, Daten, Schriften und Symbole gelten die genannten Lizenzen.
