package de.politican.sim

/** Strategische Ebene der Verteidigung: Personal, Material, Beschaffung, Mandate. Keine Einsatzführung, keine realen Standorte. */
object Wehrwesen {
    class Projekt(val id: String, val titel: String, val text: String, val mrd: Double, val monate: Int, val zweig: String, val wirkung: Double)
    val PROJEKTE = listOf(
        Projekt("panzer", "Modernisierung der Landfahrzeuge", "Ersatz alter Fahrzeuge, neue Ersatzteilpakete.", 6.5, 46, "heer", 9.0), Projekt("ifv", "Schützen- und Transportfahrzeuge", "Geschützte Mobilität für mittlere Kräfte.", 4.2, 40, "heer", 7.0),
        Projekt("munition", "Munitions- und Materialdepots", "Bevorratung nach Bündnisvorgaben.", 8.0, 30, "heer", 8.0), Projekt("flugabwehr", "Luftverteidigungssysteme", "Schutz von Bevölkerung und Infrastruktur im europäischen Verbund.", 7.5, 44, "luftwaffe", 9.0),
        Projekt("jets", "Kampfflugzeuge der nächsten Generation", "Ablösung alter Muster im Rahmen der Bündnisplanung.", 10.0, 62, "luftwaffe", 11.0), Projekt("transport_luft", "Lufttransport und Betankung", "Kapazitäten für Evakuierung und Hilfe.", 3.0, 36, "luftwaffe", 6.0),
        Projekt("hubschrauber", "Transporthubschrauber", "Auch für Katastrophenhilfe nutzbar.", 5.0, 48, "luftwaffe", 6.0), Projekt("fregatten", "Fregatten", "Schutz von Seewegen und Bündnisaufgaben.", 6.8, 72, "marine", 11.0), Projekt("uboote", "U-Boote im europäischen Verbund", "Gemeinschaftsprojekt mit Partnern.", 4.6, 78, "marine", 8.0),
        Projekt("minenabwehr", "Minenabwehr und Unterwassersicherheit", "Schutz kritischer Infrastruktur auf See.", 1.8, 34, "marine", 5.0), Projekt("cyber", "Cyberabwehrzentrum", "Lagebild und Schutz der eigenen Netze.", 1.6, 22, "cir", 11.0), Projekt("satelliten", "Satellitenkommunikation und Aufklärung", "Gesicherte Verbindungen.", 3.4, 54, "cir", 10.0),
        Projekt("funk", "Digitale Führung und Funk", "Einheitliche Kommunikation der Verbände.", 5.2, 42, "cir", 9.0), Projekt("kasernen", "Kasernen und Ausbildungsstätten", "Sanierung von Unterkünften, Küchen und Werkstätten.", 4.0, 32, "stuetz", 8.0), Projekt("sanitaet", "Sanitätsdienst und Lazarette", "Auch für zivile Notlagen.", 1.9, 28, "stuetz", 7.0), Projekt("logistik", "Logistik und Instandsetzung", "Mehr einsatzbereites Material durch schnellere Wartung.", 2.6, 24, "stuetz", 9.0),
    )
    val ZWEIGE = linkedMapOf("heer" to "Heer", "luftwaffe" to "Luftwaffe", "marine" to "Marine", "cir" to "Cyber- und Informationsraum", "stuetz" to "Unterstützung und Sanitätsdienst")
    fun start(ds: Int): Wehr {
        fun p(z: String) = Daten.wert("personal:$z", ds)
        return Wehr(mutableListOf(
        Teilstreitkraft("heer", "Heer", p("heer"), 48.0, 46.0, 60.0, 56.0), Teilstreitkraft("luftwaffe", "Luftwaffe", p("luftwaffe"), 54.0, 52.0, 64.0, 59.0), Teilstreitkraft("marine", "Marine", p("marine"), 50.0, 48.0, 62.0, 57.0),
        Teilstreitkraft("cir", "Cyber- und Informationsraum", p("cir"), 52.0, 50.0, 60.0, 60.0), Teilstreitkraft("stuetz", "Unterstützung und Sanitätsdienst", p("stuetz"), 51.0, 49.0, 60.0, 57.0)), if (ds == 2024) 44.0 else 49.0, 47.0, 88.0, 55.0, 42.0).also {
        it.einsaetze += Einsatz("e1", "Bündnispräsenz im Baltikum", "LTU", 850, 180.0, 0, 99999999, true, "Bündnis"); it.einsaetze += Einsatz("e2", "Sicherung des Friedens im Kosovo", "XKX", 80, 20.0, 0, 99999999, true, "Mandat"); it.einsaetze += Einsatz("e3", "Seesicherung im Mittelmeer", "ITA", 300, 45.0, 0, 99999999, true, "Mandat")
        }
    }
    fun quote(s: Spielstand): Double = ((s.wirtschaft.haushalt.ausgaben["verteidigung"] ?: 0.0) + (s.wirtschaft.sondervermoegen["bundeswehr"] ?: 0.0).coerceAtMost(20.0) + 13.0) / s.wirtschaft.bipNominal * 100
    fun projektkapazitaet(s: Spielstand) = 4 + ((s.wirtschaft.haushalt.ausgaben["verteidigung"] ?: 50.0) / 25).toInt()

    fun beschaffen(s: Spielstand, p: Projekt): String? {
        if (s.wehr.beschaffungen.count { !it.fertig } >= projektkapazitaet(s)) return "Industrie und Beschaffungsamt sind ausgelastet. Schließe zuerst laufende Projekte ab."
        if (s.wehr.beschaffungen.any { it.id.startsWith(p.id + ":") && !it.fertig }) return "Dieses Vorhaben läuft bereits."
        if (s.vorlagen.any { it.massnahme == "beschaffung:${p.id}" && !it.stufe.beendet }) return "Der Haushaltsausschuss berät bereits über dieses Vorhaben."
        val v = Parlamente.einbringen(s, "beschaffung:${p.id}", Ebene.BUND, "BT", 100, "", ICH, s.regierungen.getValue("BT").parteien.first(), "Beschaffung: ${p.titel}", einsatz = "b:${p.id}"); v.verlauf.clear(); v.verlauf += "${s.tag.kurz()}: Vorlage über ${p.mrd.zahl()} Mrd. € an den Haushaltsausschuss."; return null
    }
    fun starteProjekt(s: Spielstand, id: String) { val p = PROJEKTE.firstOrNull { it.id == id } ?: return; s.wehr.beschaffungen.add(0, Beschaffung("${p.id}:${s.neu("b")}", p.titel, p.mrd, 0.0, s.tag, s.tag + p.monate * 30, p.zweig, p.wirkung)); Medien.bericht(s, "Sicherheit", "Bundestag bewilligt: ${p.titel}", "Das Vorhaben kostet rund ${p.mrd.zahl()} Mrd. €. Die ersten Lieferungen werden in ${p.monate / 12} bis ${p.monate / 12 + 1} Jahren erwartet.", 3, "verteidigung") }

    fun monat(s: Spielstand) {
        val w = s.wehr; val etat = s.wirtschaft.haushalt.ausgaben["verteidigung"] ?: 50.0; val real = etat / (s.wirtschaft.preisniveau / 100); val druck = ((real - 52) / 52).coerceIn(-0.7, 1.6); val g = Parlamente.wirkung(s, "wehr"); val pers = Parlamente.wirkung(s, "personal")
        var rate = 0.0
        for (b in w.beschaffungen) if (!b.fertig) {
            val mon = ((b.liefer - b.start) / 30.4).coerceAtLeast(1.0); val r = b.kosten / mon; b.bezahlt = (b.bezahlt + r).coerceAtMost(b.kosten * 1.3); rate += r
            if (s.chance(0.035 * s.szenario.schwierigkeit.knapp)) { val v = s.zwischen(30, 120); b.liefer += v; b.verzug += v; if (b.verzug > 200 && s.rangstufe() >= 5) s.chronik.add(0, Chronik(s.tag, "Verteidigung", "Verzug: ${b.titel}", "Lieferung verschiebt sich auf ${b.liefer.monatsname()} ${b.liefer.datum.year}.")) }
            if (s.tag >= b.liefer) { b.fertig = true; w.zweige.firstOrNull { it.id == b.zweig }?.let { it.material = (it.material + b.wirkung * 1.4).coerceAtMost(98.0) }; if (b.zweig == "stuetz") w.logistik = (w.logistik + b.wirkung).coerceAtMost(98.0); Medien.bericht(s, "Sicherheit", "Projekt abgeschlossen: ${b.titel}", "Nach ${((b.liefer - b.start) / 365.0).zahl()} Jahren ist die Auslieferung abgeschlossen.", 2, "verteidigung") }
        }
        val sv = s.wirtschaft.sondervermoegen["bundeswehr"] ?: 0.0; val ausSv = minOf(sv, rate + 0.7); s.wirtschaft.sondervermoegen["bundeswehr"] = sv - ausSv; s.wirtschaft.schuldenBund += ausSv; if (rate > ausSv) s.wirtschaft.schuldenBund += (rate - ausSv) * 0.35
        val ein = w.einsaetze.filter { it.aktiv }.sumOf { it.personal } / 1000.0
        for (z in w.zweige) {
            val anteil = z.personal / w.personal; val ziel = START_P.getValue(z.id) * (1 + druck * 0.10 - (s.wirtschaft.arbeitslosigkeit - 5.7) * -0.004) + pers * anteil; z.personal = (z.personal + (ziel - z.personal) * 0.02).coerceIn(4.0, 260.0)
            z.material = (z.material + (47 + druck * 26 + g * 0.6 + (w.ersatzteile - 42) * 0.1 - z.material) * 0.018 + s.normal() * 0.25).coerceIn(8.0, 98.0); z.ausbildung = (z.ausbildung + (60 + druck * 10 + g * 0.3 - ein * 0.8 - z.ausbildung) * 0.03 + s.normal() * 0.2).coerceIn(15.0, 97.0); z.moral = (z.moral + (56 + druck * 11 + (w.logistik - 47) * 0.15 - ein - z.moral) * 0.04 + s.normal() * 0.3).coerceIn(10.0, 96.0)
            val zb = z.material * 0.45 + z.ausbildung * 0.25 + w.logistik * 0.2 + z.moral * 0.1; z.bereitschaft = (z.bereitschaft + (zb - z.bereitschaft) * 0.09).coerceIn(5.0, 98.0)
        }
        w.logistik = (w.logistik + (47 + druck * 22 - w.logistik) * 0.02 + s.normal() * 0.2).coerceIn(8.0, 98.0); w.ersatzteile = (w.ersatzteile + (42 + druck * 30 - w.ersatzteile) * 0.03).coerceIn(5.0, 98.0); w.reserve = (w.reserve + (44 + pers * 1.2 + druck * 12 - w.reserve) * 0.02).coerceIn(10.0, 300.0)
        w.ruf = (w.ruf + (52 + (quote(s) - 2.0) * 11 + (w.bereitschaft - 51) * 0.3 - w.ruf) * 0.05 + s.normal() * 0.2).coerceIn(5.0, 98.0); w.zivilschutz = (w.zivilschutz + (38 + Parlamente.wirkung(s, "zivil") + (s.wirtschaft.ind.getValue("SICHERHEIT") - 62) * 0.2 - w.zivilschutz) * 0.05).coerceIn(5.0, 98.0)
        w.verlauf += w.bereitschaft.toInt(); if (w.verlauf.size > 120) w.verlauf.removeAt(0)
        for (e in w.einsaetze) if (e.aktiv && s.tag >= e.bis) { e.aktiv = false; Medien.bericht(s, "Sicherheit", "Einsatz beendet: ${e.titel}", "Das Mandat ist ausgelaufen, die Kräfte kehren zurück.", 2, "transport") }
    }
    private val START_P = mapOf("heer" to 62.8, "luftwaffe" to 27.4, "marine" to 15.8, "cir" to 14.6, "stuetz" to 60.9)
}
