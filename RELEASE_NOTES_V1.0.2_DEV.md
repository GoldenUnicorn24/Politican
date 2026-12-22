# Politican – Entwicklungsstand 1.0.2

Baut auf V1.0.1-dev auf.

- Figureneditor: vollständiges Zufallsprofil mit Namen, Geburtsdaten, Beruf, Wohnort, Fähigkeiten (510 Punkte), Charakterzügen, Hobbys, Werten, Ersparnissen, Wohnung und Aussehen. Szenario, Positionen und Partnerentwurf bleiben erhalten. Die Parteiauswahl wird beim Wechsel des Wohnorts zurückgesetzt. Bereits ausgefüllte Profile erfordern eine Bestätigung.
- Bund: Nachtragshaushalt für das laufende Haushaltsjahr. Ressortansätze werden auf Basis des gültigen Plans statt einer zusätzlichen jährlichen Fortschreibung geändert. Die Ausgaben dürfen erst nach dem Beschluss wirksam werden, und die simulierte Schuldenregel bleibt verbindlich. Ein zu spät verabschiedeter alter Haushalt überschreibt das neue Haushaltsjahr nicht.
- Eingaben mit unbekannten Ressorts, negativen oder nicht endlichen Beträgen werden abgelehnt.

## Verifikation
51 Regel- und Datentests im Simulationsmodul bestanden, einschließlich 200 reproduzierbar generierter Spielerprofile und gezielter Haushaltsregressionen. Android-Build dieser zusätzlichen Version muss auf GitHub Actions separat geprüft werden.

## Grenzen
Die Haushaltsrechnung modelliert Jahresansätze und daraus abgeleitete zukünftige Ausgaben, keine echte rückwirkende Buchhaltung für einzelne Ressorts. Die offenen Bereiche aus dem ursprünglichen Auftrag bleiben in REQUIREMENTS.md dokumentiert.
