# Politican

Politische Lebenssimulation für Android. Du spielst eine Person, keinen Staat: vom ersten Treffen im Ortsverein über Rat, Landtag und Bundestag bis ins Kanzleramt, mit Partnerschaft, Freunden, Beruf und Konto. Deutschsprachig, Hochformat, vollständig offline.

> Politican ist eine Alternativsimulation. Es macht keine Wahlprognose und keine Aussage über künftiges Verhalten realer Personen. Reale Personen erscheinen nur mit öffentlich dokumentierten Ämtern zum Startdatum. Alle Dialoge, Werte und Ereignisse danach sind erfunden oder modelliert.

| | | |
|---|---|---|
| ![Start](docs/screenshots/01_start.jpg) | ![Überblick](docs/screenshots/04_ueberblick.jpg) | ![Wahlabend](docs/screenshots/08_wahlabend.jpg) |

## Was drin ist

- **Laufbahn:** Parteibeitritt oder eigene Partei, Vorstandswahlen, Aufstellungen, Mandate, Fraktionsämter, Ministerien, Kanzleramt, Opposition, Machtverlust, Ruhestand.
- **Wahlen:** Bundestag mit 299 Wahlkreisen und Zweitstimmendeckung, 16 Länder, Europa, Kommunen, Bürgermeisteramt mit Stichwahl, Bundesversammlung.
- **Staat:** Gesetzgebung mit Bundesrat und Vermittlung, 99 Maßnahmen, Haushalt mit Schuldenregel, Koalitionsverhandlungen, Vertrauensfrage, Misstrauensvotum.
- **Welt:** Wirtschaftsmodell, 201 weitere Staaten und Gebiete, EU-Vorhaben, NATO, Bundeswehr auf strategischer Ebene.
- **Privat:** Partnereditor, Beziehung, Kinder, Wohnen, Finanzen, Gesundheit, Tagebuch.
- **Inhalte:** 158 Ereignisvorlagen, lokaler Chat mit Stichwortauswertung, Nachrichten aus dem Spielzustand.

## Installieren

APK auf das Gerät kopieren, öffnen und die Installation aus dieser Quelle erlauben. Android 8.0 (API 26) oder neuer. Politican fragt keine Berechtigungen ab und hat keine Internetberechtigung.

## Bauen

Voraussetzungen: JDK 21, Android SDK mit Plattform 36. Alles andere holt der Gradle-Wrapper.

```bash
./gradlew :sim:test                  # Simulation, 100 Seeds (4 bis 5 Minuten)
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

In GitHub Actions kommen dieselben Werte aus den Secrets `POLITICAN_KEYSTORE_BASE64`, `POLITICAN_STORE_PASSWORD`, `POLITICAN_KEY_ALIAS` und `POLITICAN_KEY_PASSWORD`. Fehlen sie, wird mit dem Debug-Schlüssel signiert. Eine so signierte APK lässt sich nicht über eine mit dem Release-Schlüssel signierte installieren.

## Weiterlesen

[Architektur](ARCHITECTURE.md) · [Formeln](FORMULAS.md) · [Abnahmematrix](REQUIREMENTS.md) · [Testbericht](TEST_REPORT.md) · [Datenquellen](DATA_SOURCES.md) · [Bildnachweise](ASSET_CREDITS.md) · [Inhalte erweitern](docs/INHALTE.md) · [Versionshinweise](RELEASE_NOTES_V1.0.0.md)

Für den Quelltext ist keine Lizenz festgelegt; das entscheidet die Inhaberin oder der Inhaber des Repositorys. Für Bilder, Daten, Schriften und Symbole gelten die genannten Lizenzen.
