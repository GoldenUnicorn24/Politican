package de.politican.sim

object Aussen {
    fun start(ds: Int, sz: Szenario, y: Tag): Welt {
        val m = LinkedHashMap<String, Staat>()
        val werte = Inhalt.welt.associate { it.iso to Daten.land(it, ds) }; val ges = Inhalt.welt.filter { it.iso != "DEU" }.sumOf { (werte.getValue(it.iso).bip ?: it.bip).coerceAtLeast(0.1) }
        for (d in Inhalt.welt) if (d.iso != "DEU") {
            val v = if (d.kern) d.vertrauen.toDouble() else 46.0 + (d.iso.hashCode().mod(17) - 8)
            val x = werte.getValue(d.iso); val bip = x.bip ?: d.bip; val h = if (d.kern) d.handelsgewicht * 115 else bip / ges * 700
            m[d.iso] = Staat(d.iso, if (!d.kern) "" else if (sz.modus == Modus.FIKTIV) "" else Daten.spitze(d, ds), v, v, if (d.kern) 40 + v * 0.45 else 48.0, bip, (x.wachstum ?: d.wachstum).coerceIn(-3.0, 7.0), if (d.iso in setOf("RUS", "BLR", "IRN", "CHN", "PRK")) -60 else if (d.eu || d.nato) 60 else 0,
                y + 120 + (d.iso.hashCode()).mod(1300), handel = h.r1(), eu = d.eu, nato = d.nato || (d.iso == "SWE" && ds >= 2025), sanktion = d.iso in setOf("RUS", "BLR", "IRN", "PRK", "SYR"), ruestung = x.wehr ?: d.wehr)
            if (d.eu) m.getValue(d.iso).vertraege += "Europäische Union"; if (d.nato || d.iso == "SWE" && ds >= 2025) m.getValue(d.iso).vertraege += "NATO"
        }
        m["RUS"]?.konflikt = "Krieg gegen die Ukraine"; m["UKR"]?.konflikt = "Verteidigung gegen den russischen Angriff"; m["UKR"]?.vertraege?.add("EU-Beitrittskandidat"); m["FRA"]?.vertraege?.add("Vertrag von Aachen")
        val ziele = listOf("stabile Energieversorgung", "mehr Exporte", "Sicherheit an den Grenzen", "Investitionen anziehen", "regionaler Einfluss", "Klimaanpassung", "Schuldenabbau", "technologische Eigenständigkeit")
        for (s in m.values) { s.ziel = ziele[s.iso.hashCode().mod(ziele.size)]; m.keys.filter { Inhalt.weltNachIso[it]?.kern == true && it != s.iso }.shuffledBy(s.iso.hashCode()).take(if (Inhalt.weltNachIso[s.iso]?.kern == true) 6 else 0).forEach { o -> s.beziehungen[o] = if (s.eu && m.getValue(o).eu) 72 else if (s.ausrichtung * m.getValue(o).ausrichtung < 0) 22 else 50 } }
        return Welt(m, sz.spannung ?: if (ds == 2024) 58.0 else 61.0, 100.0)
    }
    private fun <T> List<T>.shuffledBy(seed: Int): List<T> = sortedBy { (it.hashCode() * 31 + seed) * -1640531527 }

    class Aktion(val id: String, val titel: String, val text: String, val recht: Recht, val slots: Int, val energie: Int, val mrd: Double = 0.0)
    val AKTIONEN = listOf(
        Aktion("gespraech", "Bilaterales Gespräch", "Telefonat oder Treffen auf Arbeitsebene.", Recht.DIPLOMATIE, 1, 8), Aktion("besuch", "Staatsbesuch", "Mehrtägige Reise mit Delegation, stärkt Vertrauen deutlich.", Recht.DIPLOMATIE, 3, 24),
        Aktion("handel", "Wirtschaftsabkommen", "Erleichtert Handel und Investitionen.", Recht.DIPLOMATIE_WIRTSCHAFT, 2, 16), Aktion("klima", "Klimapartnerschaft", "Gemeinsame Projekte für Energie und Emissionen.", Recht.DIPLOMATIE_WIRTSCHAFT, 2, 14, 0.4),
        Aktion("sicherheit", "Sicherheitskooperation", "Austausch, Ausbildung und gemeinsame Übungen auf strategischer Ebene.", Recht.DIPLOMATIE, 2, 16), Aktion("kultur", "Kultur- und Jugendaustausch", "Stipendien, Schulpartnerschaften, Institute.", Recht.DIPLOMATIE, 1, 8, 0.05),
        Aktion("hilfe", "Humanitäre Hilfe", "Mittel für Versorgung und Wiederaufbau.", Recht.HUMANITAER, 1, 8, 0.3), Aktion("sanktion", "Sanktionen vorschlagen", "Wirken nur gemeinsam mit den EU-Partnern.", Recht.DIPLOMATIE, 1, 12), Aktion("entspannung", "Sanktionen lockern", "Setzt Zustimmung der EU-Partner voraus.", Recht.DIPLOMATIE, 1, 12), Aktion("vermittlung", "Vermittlung anbieten", "Gesprächskanäle in einem Konflikt öffnen.", Recht.DIPLOMATIE, 2, 20),
    )

    fun ausfuehren(s: Spielstand, iso: String, a: Aktion): Pair<Boolean, String> {
        val l = s.welt.staaten.getValue(iso); val d = Inhalt.weltNachIso.getValue(iso); val k = s.spieler.attr[Attr.VERHANDLUNG.ordinal]
        val p = ((l.vertrauen * 0.6 + l.beziehung * 0.3 + k * 0.45 + s.welt.ansehen * 0.2 - 28) / 100).coerceIn(0.08, 0.94); val ok = s.chance(p)
        if (a.mrd > 0) s.wirtschaft.schuldenBund += a.mrd
        l.letzteAktion = s.tag
        fun prot(t: String) { s.welt.protokoll.add(0, "${s.tag.kurz()} · ${d.name}: $t"); if (s.welt.protokoll.size > 60) s.welt.protokoll.removeAt(60) }
        val r: Pair<Boolean, String> = when (a.id) {
            "gespraech" -> { l.beziehung = (l.beziehung + if (ok) 2.5 else 0.3).coerceAtMost(100.0); l.vertrauen = (l.vertrauen + if (ok) 1.5 else -0.4).coerceIn(0.0, 100.0); ok to if (ok) "Das Gespräch verlief konstruktiv." else "Freundlich im Ton, aber ohne Annäherung." }
            "besuch" -> { l.beziehung = (l.beziehung + if (ok) 7 else 2).coerceAtMost(100.0); l.vertrauen = (l.vertrauen + if (ok) 6 else 1).coerceAtMost(100.0); s.ich.bekannt = (s.ich.bekannt + 0.8).coerceAtMost(100.0); true to if (ok) "Der Besuch stärkt das Verhältnis deutlich." else "Protokollarisch gelungen, inhaltlich bleibt vieles offen." }
            "handel" -> if (l.eu) false to "Innerhalb der EU gilt der gemeinsame Binnenmarkt; eigene Abkommen sind nicht möglich." else if (l.sanktion) false to "Gegen dieses Land bestehen Sanktionen." else if ("Investitionspartnerschaft" in l.vertraege) false to "Diese Partnerschaft besteht bereits." else if (ok) { l.vertraege += "Investitionspartnerschaft"; l.handel *= 1.06; s.wirtschaft.weltnachfrage += 0.12; true to "Investitionspartnerschaft vereinbart. Zölle bleiben Sache der EU." } else { l.vertrauen -= 1; false to "Keine Einigung über Marktzugang und Standards." }
            "klima" -> if ("Klimapartnerschaft" in l.vertraege) false to "Diese Partnerschaft besteht bereits." else if (ok) { l.vertraege += "Klimapartnerschaft"; s.welt.klimaabkommen += 1.5; s.welt.ansehen += 0.6; true to "Klimapartnerschaft unterzeichnet." } else false to "Die Verhandlungen werden vertagt."
            "sicherheit" -> if (l.ausrichtung < 0) false to "Mit diesem Land gibt es derzeit keine Grundlage für Sicherheitskooperation." else if ("Sicherheitskooperation" in l.vertraege) false to "Diese Kooperation besteht bereits." else if (ok) { l.vertraege += "Sicherheitskooperation"; s.wehr.ruf = (s.wehr.ruf + 1.2).coerceAtMost(100.0); l.vertrauen += 3; true to "Kooperation vereinbart." } else false to "Offene Fragen zu Datenschutz und Finanzierung verhindern einen Abschluss."
            "kultur" -> { l.beziehung = (l.beziehung + 2).coerceAtMost(100.0); if ("Kulturaustausch" !in l.vertraege) l.vertraege += "Kulturaustausch"; true to "Das Austauschprogramm startet." }
            "hilfe" -> { l.beziehung = (l.beziehung + 5).coerceAtMost(100.0); l.stabil = (l.stabil + 3).coerceAtMost(100.0); s.welt.ansehen = (s.welt.ansehen + 0.8).coerceAtMost(100.0); s.welt.krisen.filter { it.iso == iso && it.ende == 0 }.forEach { it.hilfe += a.mrd; it.schwere -= 6 }; true to "Die Hilfe erreicht die Betroffenen über Partnerorganisationen." }
            "sanktion" -> { val eu = euMehrheit(s, Feld.EUROPA.ordinal, -40, 0.62 - l.vertrauen / 160); if (l.eu || l.nato) false to "Gegen Bündnispartner ist das kein gangbarer Weg." else if (l.sanktion) false to "Sanktionen bestehen bereits." else if (eu.first) { l.sanktion = true; l.beziehung -= 25; l.vertrauen -= 20; l.handel *= 0.55; s.welt.spannung += 2; true to "Der Rat der EU beschließt gemeinsame Maßnahmen (${eu.second})." } else false to "Im Rat der EU fehlt die nötige Einstimmigkeit (${eu.second})." }
            "entspannung" -> { val eu = euMehrheit(s, Feld.EUROPA.ordinal, -20, l.vertrauen / 110); if (!l.sanktion) false to "Es bestehen keine Sanktionen." else if (l.konflikt.isNotEmpty() && l.ausrichtung < 0) false to "Solange der Konflikt andauert, lehnen die EU-Partner eine Lockerung ab." else if (eu.first) { l.sanktion = false; l.beziehung += 8; l.handel *= 1.4; true to "Die EU lockert die Maßnahmen schrittweise." } else false to "Die EU-Partner lehnen eine Lockerung ab (${eu.second})." }
            else -> { val kr = s.welt.krisen.firstOrNull { it.iso == iso && it.ende == 0 }; if (kr == null) false to "Hier läuft kein Konflikt, in dem Vermittlung gefragt ist." else if (ok) { kr.schwere -= 18; kr.phase = "Verhandlung"; s.welt.ansehen += 2; true to "Die Parteien stimmen Gesprächen zu." } else false to "Die Konfliktparteien lehnen das Angebot ab." }
        }
        prot("${a.titel} – ${r.second}"); if (r.first && a.id in setOf("besuch", "handel", "klima", "sanktion", "vermittlung")) Medien.bericht(s, "Welt", "${a.titel}: ${d.name}", r.second, 3, "diplomatie"); return r
    }

    /** Qualifizierte Mehrheit: 55 % der Mitgliedstaaten und 65 % der Bevölkerung. */
    fun euMehrheit(s: Spielstand, feld: Int, linie: Int, basis: Double): Pair<Boolean, String> {
        val eu = s.welt.staaten.values.filter { it.eu }; var n = 1; var ew = 83.3; var ges = 83.3
        for (l in eu) { val e = Inhalt.weltNachIso.getValue(l.iso).ew / 1e6; ges += e; val neig = ((l.iso.hashCode() * 31 + feld * 977).mod(100) - 50) * 0.9; val p = basis + (100 - kotlin.math.abs(neig - linie)) / 420.0 + (l.vertrauen - 60) / 260 + s.normal() * 0.12; if (p > 0.5) { n++; ew += e } }
        val a = n * 100.0 / (eu.size + 1); val b = ew / ges * 100; return (a >= 55 && b >= 65) to "$n von ${eu.size + 1} Staaten, ${b.zahl(0)} % der Bevölkerung"
    }

    private val EU = listOf(Triple("Gemeinsame Regeln für künstliche Intelligenz in Behörden", Feld.DIGITALES, -25), Triple("Verschärfte Emissionsziele 2040", Feld.UMWELT, -60), Triple("Gemeinsamer Verteidigungsfonds", Feld.VERTEIDIGUNG, 45), Triple("Reform der Asylverteilung", Feld.MIGRATION, 10), Triple("Entlastung kleiner Betriebe von Berichtspflichten", Feld.WIRTSCHAFT, 55), Triple("Kapitalmarktunion", Feld.EUROPA, -55), Triple("Mindeststandards für Plattformarbeit", Feld.SOZIALES, -45), Triple("Schnellere Genehmigung von Stromtrassen", Feld.ENERGIE, -30), Triple("Neuer Finanzrahmen mit Eigenmitteln", Feld.STEUERN, -30), Triple("Europäisches Bahnnetz", Feld.INFRASTRUKTUR, -60), Triple("Handelsabkommen mit Partnern im Pazifik", Feld.WIRTSCHAFT, 60), Triple("Schutz kritischer Rohstoffe", Feld.WIRTSCHAFT, -20))

    fun monat(s: Spielstand) {
        val w = s.welt
        w.spannung = (w.spannung + (50 + w.krisen.filter { it.ende == 0 }.sumOf { it.schwere } * 0.07 + (s.szenario.krisen - 1) * 8 - w.spannung) * 0.05 + s.normal() * 1.1).coerceIn(15.0, 95.0)
        w.welthandel = (w.welthandel * (1 + (2.0 - (w.spannung - 50) * 0.05) / 1200) + s.normal() * 0.15).coerceIn(60.0, 400.0); w.ansehen = (w.ansehen + (62 + Parlamente.wirkung(s, "ansehen") + (s.wehr.ruf - 55) * 0.08 - w.ansehen) * 0.05 + s.normal() * 0.3).coerceIn(10.0, 98.0)
        for (l in w.staaten.values) {
            val d = Inhalt.weltNachIso.getValue(l.iso)
            l.wachstum = (l.wachstum + (d.wachstum.coerceIn(0.3, 5.5) * 0.8 - l.wachstum) * 0.05 + s.normal() * 0.16 + s.wirtschaft.weltnachfrage * 0.02).coerceIn(-9.0, 9.0); l.bip *= 1 + (l.wachstum + 2) / 1200
            l.stabil = (l.stabil + ((if (d.kern) 40 + d.vertrauen * 0.45 else 48.0) - l.stabil) * 0.03 + l.wachstum * 0.03 + s.normal() * 0.7).coerceIn(4.0, 97.0)
            if (!d.kern) continue
            val ziel = d.vertrauen + (w.ansehen - 62) * 0.25 - (if (l.sanktion) 12 else 0) + l.vertraege.size * 0.6 + (if (l.nato) (s.wehr.bereitschaft - 52) * 0.08 else 0.0)
            l.vertrauen = (l.vertrauen + (ziel - l.vertrauen) * 0.02 + s.normal() * 0.55).coerceIn(0.0, 100.0); l.beziehung = (l.beziehung + (l.vertrauen - l.beziehung) * 0.04 + s.normal() * 0.5).coerceIn(0.0, 100.0)
            l.handel = (l.handel * (1 + (l.wachstum + 1.2 + (l.beziehung - 55) * 0.02) / 1200)).coerceAtLeast(0.05); l.verlauf += l.vertrauen.toInt(); if (l.verlauf.size > 60) l.verlauf.removeAt(0)
            if (l.sanktion && l.konflikt.isEmpty() && l.vertrauen > 45) l.sanktion = false
            // Eigene Interessen: Annäherung oder Abgrenzung zu Drittstaaten.
            l.beziehungen.keys.randomOrSelf(s)?.let { o -> l.beziehungen[o] = (l.beziehungen.getValue(o) + (if (l.ausrichtung * (w.staaten[o]?.ausrichtung ?: 0) < 0) -0.6 else 0.4) * 3 + s.normal() * 3).toInt().coerceIn(0, 100) }
            l.ruestung = (l.ruestung + (w.spannung - 52) * 0.0009 + s.normal() * 0.01).coerceIn(0.2, 12.0)
            if (s.tag >= l.naechsteWahl) { l.naechsteWahl = s.tag + s.zwischen(1350, 1600); val wechsel = s.chance((0.5 - l.wachstum * 0.05).coerceIn(0.15, 0.8)); if (wechsel && l.ausrichtung > -50) { val g = s.chance(0.45); l.spitze = "Neue Regierung (fiktiv)"; l.ausrichtung = (l.ausrichtung + s.normal() * 12).toInt().coerceIn(-40, 90); l.vertrauen += s.normal() * 4; Medien.bericht(s, "Welt", "Regierungswechsel: ${d.name}", "Nach der Wahl übernimmt eine neue Regierung. Beobachter erwarten ${if (g) "Kontinuität gegenüber Deutschland" else "neue Schwerpunkte in der Zusammenarbeit"}.", 2, "diplomatie") } }
        }
        if (w.staaten["SWE"]?.nato == false && s.szenario.datensatz == 2024 && s.chance(0.35)) { w.staaten.getValue("SWE").nato = true; w.staaten.getValue("SWE").vertraege += "NATO"; Medien.bericht(s, "Welt", "Schweden tritt der NATO bei", "Alle Mitgliedstaaten haben den Beitritt ratifiziert.", 3, "nato") }
        // EU-Vorhaben
        if (w.euVorhaben.count { it.ergebnis.isEmpty() } < 3 && s.chance(0.4)) { val (t, f, l) = s.waehle(EU.filter { e -> w.euVorhaben.none { it.titel == e.first && s.tag - it.frist < 1500 } }.ifEmpty { EU }); w.euVorhaben.add(0, EuVorhaben(s.neu("eu"), t, f.ordinal, l, s.tag + s.zwischen(50, 130))); if (s.darf(Recht.EU_POSITION, Regieren.feldRessort(f.ordinal))) s.entscheidungen += Entscheidung(s.neu("d"), "eu", "EU-Rat: $t", "Deutschland muss seine Position festlegen. Deine Entscheidung bindet das Kabinett im Rat.", listOf(Option("Zustimmen"), Option("Nachverhandeln"), Option("Ablehnen")), w.euVorhaben[0].frist, false, ref = w.euVorhaben[0].id, vorgabe = 1, seit = s.tag) }
        for (e in w.euVorhaben) if (e.ergebnis.isEmpty() && s.tag >= e.frist) { val (ok, t) = euMehrheit(s, e.feld, e.linie, 0.28 + e.position * 0.07); e.ergebnis = (if (ok) "Beschlossen" else "Keine qualifizierte Mehrheit") + ": $t"; Medien.bericht(s, "Europa", e.titel, e.ergebnis + ".", 2, "eu_kommission", Ebene.EU) }
        while (w.euVorhaben.size > 24) w.euVorhaben.removeAt(w.euVorhaben.lastIndex)
        // Fiktive internationale Krisen
        for (k in w.krisen.filter { it.ende == 0 }) { k.schwere = (k.schwere + s.normal() * 4 - 2.4 - k.hilfe).coerceIn(0.0, 100.0); if (k.schwere < 12) { k.ende = s.tag; k.phase = "Beigelegt"; Medien.bericht(s, "Welt", "Entspannung: ${k.titel}", "Die Lage hat sich beruhigt. Hilfsorganisationen kehren zurück.", 2, "uno") } else k.phase = if (k.schwere > 65) "Eskalation" else if (k.schwere > 35) "Angespannt" else "Verhandlung" }
        if (w.krisen.count { it.ende == 0 } < 3 && s.chance(0.035 * s.szenario.krisen * (w.spannung / 50))) { val l = s.waehle(w.staaten.values.filter { !it.eu && it.stabil < 55 && Inhalt.weltNachIso.getValue(it.iso).let { d -> !d.kern && d.ew > 2_000_000 } }); val d = Inhalt.weltNachIso.getValue(l.iso); val t = s.waehle(listOf("Versorgungskrise", "Grenzstreit", "Politische Unruhen", "Flutkatastrophe", "Dürre und Vertreibung")); w.krisen.add(0, WeltKrise(s.neu("kr"), "$t (${d.name})", l.iso, s.zwischen(38.0, 78.0), s.tag, "Angespannt")); l.stabil -= 12; Medien.bericht(s, "Welt", "$t in ${d.name}", "Fiktives Szenario: Die Vereinten Nationen rufen zu Unterstützung auf. Über deutsche Hilfe entscheidet die Bundesregierung.", 3, "uno"); if (s.rangstufe() >= 5) s.story.ketten += "welt_krise" to s.tag + 3 }
        while (w.krisen.size > 20) w.krisen.removeAt(w.krisen.lastIndex)
    }
    private fun <T> Set<T>.randomOrSelf(s: Spielstand): T? = if (isEmpty()) null else toList()[s.zufall(size)]
}
