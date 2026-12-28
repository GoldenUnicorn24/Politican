package de.politican.sim

/** Die eine wichtigste Sache für heute, abgeleitet aus Fristen, Terminen und Laufbahn. */
object Tagesplan {
    class Haupt(val art: String, val titel: String, val text: String, val knopf: String, val ref: String = "")

    fun haupt(s: Spielstand): Haupt {
        val e = s.entscheidungen.sortedWith(compareByDescending<Entscheidung> { it.wichtig }.thenBy { it.frist }).firstOrNull()
        if (e != null && (e.wichtig || e.frist - s.tag <= 2)) return Haupt("entscheidung", e.titel, if (e.frist <= s.tag) "Heute läuft die Frist ab." else "Zeit bis ${e.frist.mitWochentag()}.", "Entscheiden", e.id)
        val frei = Aktionen.frei(s); val kann = frei > 0 && s.ich.energie >= 10 && s.ich.krankBis <= s.tag
        if (s.ich.krankBis > s.tag) return Haupt("tag", "Erhol dich", "Du bist bis ${s.ich.krankBis.kurz()} krankgemeldet. Nichts drängt.", "Tag beenden")
        s.termine.filter { it.status == "offen" && it.tag == s.tag }.minByOrNull { it.zeit }?.let { t -> if (frei > 0) return Haupt("termin", t.titel, "${Zeit.entries[t.zeit].titel}${if (t.ort.isNotBlank()) ", ${t.ort}" else ""}", "Hingehen", t.id) }
        s.bildungen.firstOrNull { it.ich }?.let { return Haupt("koalition", "Koalition verhandeln", s.parlamente[it.parlament]?.name ?: "", "Verhandlungen öffnen", it.parlament) }
        val a = s.ich.buero.aufgaben.filter { it.delegiertBis == 0 }.minByOrNull { it.frist }
        if (a != null && kann) return Haupt("aufgabe", a.titel, "${a.text} Frist: ${a.frist.mitWochentag()}.", "Jetzt erledigen", a.id)
        val p = s.meinePartei
        if (s.ich.parteistatus == "antrag") return Haupt("tag", "Dein Mitgliedsantrag wird geprüft", "Antwort bis ${s.ich.antragsfrist.kurz()}. Bis dahin gehört die Zeit dir.", "Tag beenden")
        if (p == null) return Haupt("partei", "Wähle deinen politischen Weg", "Tritt einer Partei bei, gründe eine eigene oder bleib vorerst Privatperson.", "Parteien ansehen")
        if (p.eigene && p.aktiv) {
            if (s.story.marken["partei_anerkannt"] == null) return if (p.mitglieder >= 25 && kann) Haupt("tun", "Unterlagen der Partei einreichen", "Satzung, Programm und Vorstandsliste gehen an die Wahlleitung.", "Einreichen", "unterlagen") else if (kann) Haupt("tun", "Mitglieder gewinnen", "${p.mitglieder} von 25 nötigen Mitgliedern. Danach könnt ihr die Unterlagen einreichen.", "Heute werben", "werben") else tagEnde(s)
            if (p.zugelassen.isEmpty()) return if (kann && frei >= 2) Haupt("aufbau", "Unterschriften sammeln", "Ohne Zulassung steht ihr auf keinem Stimmzettel.", "Parteiaufbau öffnen") else tagEnde(s)
        }
        // Geführter Anfang: erst vor Ort bekannt werden, dann über Ämter reden.
        if (s.rangstufe() == 1 && s.tag - s.szenario.start < 40 && kann) for ((id, t, x) in listOf(Triple("infostand", "Dein erster Infostand", "Der Ortsverband steht heute auf dem Marktplatz. Hier lernst du die Leute kennen."), Triple("gespraeche", "Mitglieder kennenlernen", "Ruf an, hör zu, merk dir Namen. Rückhalt beginnt im Gespräch."), Triple("arbeitskreis", "Ein Fachthema finden", "Im Arbeitskreis zeigst du, wofür du stehst."))) if ((s.ich.statistik["g:$id"] ?: 0) == 0 && Aktionen.hindernis(s, Aktionen.NACH_ID.getValue(id)) == null) return Haupt("tun", t, x, "Los geht’s", id)
        s.kampagne?.let { k -> s.wahltermine.firstOrNull { it.id == k.wahltermin }?.let { w -> if (kann) return Haupt("kampagne", "Wahlkampf führen", "${w.titel} am ${w.tag.mitWochentag()}.", "Wahlkampf öffnen") } }
        s.kandidaturen.filter { it.status == "angemeldet" && it.entscheidung - s.tag in 0..45 }.minByOrNull { it.entscheidung }?.let { k -> if (kann) return Haupt("tun", "Rückhalt für deine Bewerbung", "Entschieden wird am ${k.entscheidung.mitWochentag()}.", "Gespräche führen", "delegierte") }
        Parteiwesen.POSTEN.filter { it.typ.rang < 50 }.firstOrNull { Parteiwesen.kannBewerben(s, it.typ) == null && it.typ.rang > (s.aemterVon(ICH).filter { a -> a.typ.art == "partei" }.maxOfOrNull { a -> a.typ.rang } ?: 0) }?.let { return Haupt("gremien", "Für ein Amt bewerben", "Offen steht dir: ${it.typ.titel}.", "Ämter ansehen") }
        s.wahltermine.firstOrNull { w -> w.art in setOf("KO", "LT", "BT") && w.tag - s.tag < 400 && Wahlen.kannKandidieren(s, w) == null && s.aemterVon(ICH).none { it.typ == AmtTyp.MDB && w.art != "BT" } }?.let { return Haupt("wahl", "Kandidatur prüfen", "${it.titel} am ${it.tag.text()}.", "Wahlen ansehen") }
        return if (kann) Haupt("aktionen", "Nutze deine freie Zeit", "$frei ${if (frei == 1) "Zeitfenster ist" else "Zeitfenster sind"} frei. Nichts drängt.", "Tätigkeit wählen") else tagEnde(s)
    }
    private fun tagEnde(s: Spielstand) = Haupt("tag", "Feierabend", if (Aktionen.frei(s) == 0) "Der Tag ist verplant." else "Dir fehlt die Kraft für mehr.", "Tag beenden")
}
