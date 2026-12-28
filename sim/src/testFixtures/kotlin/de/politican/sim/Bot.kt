package de.politican.sim

/** Spielt ausschließlich über reguläre Befehle. Keine Zustandsmanipulation. */
class Bot(val g: Spiel, val stil: String = "karriere") {
    val s get() = g.s
    val log = LinkedHashMap<String, Int>()
    private fun tu(b: Befehl) = g.fuehreAus(b)
    fun entscheidungen() {
        for (d in s.entscheidungen.toList()) {
            if (s.entscheidungen.none { it.id == d.id }) continue
            when (d.art) {
                "koalition" -> koalition(d)
                "koalitionspartner" -> tu(Befehl.Entscheide(d.id, 0))
                "regierungskrise" -> tu(Befehl.Entscheide(d.id, 2))
                else -> tu(Befehl.Entscheide(d.id, 0))
            }
        }
    }
    private fun koalition(d: Entscheidung) {
        val pl = s.parlamente.getValue(d.ref); val b = s.bildungen.firstOrNull { it.parlament == d.ref } ?: return
        for (k in Regieren.koalitionen(s, pl).filter { b.fuehrung in it.first }.take(4)) {
            tu(Befehl.KoalitionPartner(d.ref, k.first))
            for (versuch in 0..3) {
                val r = tu(Befehl.KoalitionVorlegen(d.ref)); if (r.ok) { log.merge("koalition", 1, Int::plus); return }
                if (b.partner.isEmpty()) break
                b.punkte.getOrNull(versuch)?.let { tu(Befehl.KoalitionPunkt(d.ref, it.feld, 0)) }
                b.ressorts.entries.firstOrNull { it.value == b.fuehrung && it.key != "kanzleramt" }?.let { tu(Befehl.KoalitionRessort(d.ref, it.key, b.partner[versuch % b.partner.size])) }
            }
        }
        tu(Befehl.Entscheide(d.id, 1))
    }
    fun tag() {
        entscheidungen()
        s.termine.filter { it.tag == s.tag && it.status == "offen" }.forEach { tu(Befehl.TerminAntwort(it.id, true)) }
        val i = s.ich
        for (a in i.buero.aufgaben.toList()) if (a.delegiertBis == 0) { if (Arbeitsplatz.kapazitaet(s) > 0 && s.tag % 2 == 0 && tu(Befehl.DelegiereAufgabe(a.id)).ok) log.merge("delegiert", 1, Int::plus) else if (i.energie > 40 && tu(Befehl.ErledigeAufgabe(a.id)).ok) log.merge("aufgabe:${a.art}", 1, Int::plus) }
        if (s.tag % 7 == 0) {
            if (s.hat(AmtTyp.MDB) && i.buero.ausschuss.isBlank()) tu(Befehl.WaehleAusschuss(listOf("haushalt", "umwelt", "inneres", "arbeit")[(s.seed % 4).toInt()]))
            if (s.meinePartei?.aktiv == true && Arbeitsplatz.antragOffen(s) == null && i.ansehen > 25 && tu(Befehl.Parteitagsantrag(((s.tag / 7) % FELDER), if (s.spieler.pos[(s.tag / 7) % FELDER] < s.meinePartei!!.pos[(s.tag / 7) % FELDER]) -1 else 1)).ok) log.merge("antrag", 1, Int::plus)
            if (s.darf(Recht.HAUSHALT_LAND) && tu(Befehl.Landeshaushalt(mapOf("BILDUNG" to 1.04, "VERWALTUNG" to 0.92))).ok) log.merge("landeshaushalt", 1, Int::plus)
            s.vorlagen.firstOrNull { it.stufe == VorlagenStufe.AUSSCHUSS && "aenderung:${it.id}" !in s.story.marken }?.let { if (tu(Befehl.Aenderungsantrag(it.id, false)).ok) log.merge("aenderung", 1, Int::plus) }
            if (stil == "karriere") {
                for (t in listOf(AmtTyp.PARTEIVORSITZ, AmtTyp.BUNDESVORSTAND, AmtTyp.LANDESVORSITZ, AmtTyp.LANDESVORSTAND, AmtTyp.KREISVORSITZ, AmtTyp.ORTSVORSTAND)) if (Parteiwesen.kannBewerben(s, t) == null && !(t == AmtTyp.PARTEIVORSITZ && i.ansehen < 60)) { tu(Befehl.BewerbeAmt(t)); break }
                for (w in s.wahltermine.toList()) if (w.art in (if (s.hat(AmtTyp.MDB)) setOf("BT") else setOf("KO", "LT", "BT")) && Wahlen.kannKandidieren(s, w) == null && !(w.art == "LT" && s.hat(AmtTyp.MDB)) && s.kandidaturen.none { it.status in setOf("angemeldet", "aufgestellt") && !it.art.startsWith("P") }) { tu(Befehl.Kandidiere(w.id)); break }
                if (s.parlamente.getValue("BT").naechste - s.tag in 40..200) tu(Befehl.Kanzlerkandidatur)
            }
            if (s.darf(Recht.GESETZ_BUND) || s.darf(Recht.GESETZ_LAND) || s.darf(Recht.ANTRAG_KOMMUNE)) { val e = if (s.darf(Recht.GESETZ_BUND)) Ebene.BUND else if (s.darf(Recht.GESETZ_LAND)) Ebene.LAND else Ebene.KOMMUNE; Inhalt.massnahmen.filter { e in it.ebenen && s.vorlagen.none { v -> v.massnahme == it.id } && s.wirkungen.none { w -> w.massnahme == it.id && w.ebene == e } }.maxByOrNull { it.naehe(s.meinePartei?.pos ?: s.spieler.pos) - it.kosten }?.let { if (tu(Befehl.BringeEin(it.id, e, 60)).ok) log.merge("vorlage", 1, Int::plus) } }
        }
        val plan = buildList {
            if (i.stress > 55) { add("ausruhen"); add("sport") }
            if (s.meinePartei?.eigene == true) { if (s.story.marken["partei_anerkannt"] == null) add("unterlagen"); add("werben"); if (s.tag % 3 == 0) add("struktur"); if (s.tag % 4 == 0) add("unterschriften"); if (s.tag % 5 == 0) add("spenden") }
            if (s.kandidaturen.any { it.status == "angemeldet" }) add("delegierte")
            if (s.kampagne != null) { add("haustuer"); add("kundgebung"); add("debatte") }
            if (s.aemterVon(ICH).any { it.typ.art == "mandat" }) { add("ausschuss"); add("rede") }
            if (s.hat(AmtTyp.KANZLER) || s.hat(AmtTyp.MP)) add("erklaerung"); if (s.tag % 11 == 0) add("empfang"); if (s.rangstufe() >= 5) { add("koalitionsrunde"); add("pressekonferenz") }
            addAll(listOf("infostand", "gespraeche", "arbeitskreis", "interview", "sport"))
        }
        var n = 0; for (a in plan) { if (n >= 2 || i.energie < 25) break; if (tu(Befehl.Tun(a, if (a in Aktionen.MIT_LAND) (if (s.tag % 4 == 0) s.spieler.land else Waehler.laender[(s.tag / 9) % 16]) else "0")).ok) n++ }
    }
    fun jahre(j: Int) { val ende = s.tag + (j * 365.25).toInt(); while (s.tag < ende && !s.beendet) { tag(); entscheidungen(); g.blockiert()?.let { throw AssertionError("Sackgasse: ${it.art} ${it.titel}") }; g.tagBeenden() } }
}

object Neu {
    fun spiel(seed: Long = 1, partei: String? = "spd", weg: String = "mitglied", ort: String = "HH-hamburgaltona", modus: Modus = Modus.HISTORISCH, ds: Int = 2024, start: Tag = Daten.lage(ds).stichtag, eigene: ParteiEntwurf? = null, partner: PartnerEntwurf? = null, startamt: String = "", schwer: Schwierigkeit = Schwierigkeit.NORMAL, attr: Int = 50): Spiel =
        Spiel(Start.neu(NeuesSpiel(Szenario(modus, start, ds, schwer, startamt = startamt), seed, "Mara", "Lindholm", tag(1990, 5, 4), Geschlecht.W, ort, attr = IntArray(10) { attr }, pos = Inhalt.parteien.firstOrNull { it.id == partei }?.pos ?: IntArray(14), startweg = weg, partei = partei, eigenePartei = eigene, partner = partner, look = 2 + 7 * (7 + 12 * 1), interessen = listOf("Laufen"))))
    fun entwurf() = ParteiEntwurf("Bündnis Neue Wege", "BNW", "Zuhören. Handeln.", 0xFF2A7F62, intArrayOf(5, -25, -5, -20, -20, 5, 5, 40, -30, 20, -25, -20, 10, -15), listOf(4, 7, 0), 8, Satzung(), "Hamburg")
    fun partner() = PartnerEntwurf("Jonas", "Petersen", tag(1989, 3, 2), Geschlecht.M, "Architekt/in", listOf("herzlich"), listOf("Laufen", "Kochen"), listOf("Toleranz"), "beziehung", "Wir trafen uns im Regen am Hafen.")
}
