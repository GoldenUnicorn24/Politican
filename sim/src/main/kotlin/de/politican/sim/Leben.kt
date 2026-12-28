package de.politican.sim

/** Alltag, Beziehungen, Familie, Finanzen und Gesundheit der Spielfigur. */
object Leben {
    class WohnTyp(val id: String, val titel: String, val miete: Double, val kauf: Double, val komfort: Int)
    val WOHNUNGEN = listOf(WohnTyp("wg", "WG-Zimmer", 520.0, 0.0, 30), WohnTyp("ein", "Einzimmerwohnung", 680.0, 145000.0, 40), WohnTyp("zwei", "Zweizimmerwohnung", 940.0, 240000.0, 52), WohnTyp("drei", "Dreizimmerwohnung", 1320.0, 355000.0, 64), WohnTyp("vier", "Familienwohnung", 1750.0, 480000.0, 74), WohnTyp("haus", "Reihenhaus", 2250.0, 620000.0, 84))
    val FAHRZEUGE = listOf(Triple("Fahrrad", 900.0, 6.0), Triple("Gebrauchter Kleinwagen", 7500.0, 190.0), Triple("Elektroauto", 34000.0, 210.0), Triple("Familienkombi", 29000.0, 290.0))
    val ANSCHAFFUNGEN = listOf(Triple("Neues Sofa", 1400.0, 4), Triple("Gutes Kochset", 350.0, 2), Triple("Laufausrüstung", 220.0, 2), Triple("Musikinstrument", 900.0, 3), Triple("Kamera", 1100.0, 3), Triple("Garderobe für Auftritte", 1600.0, 2), Triple("Bücherregal samt Inhalt", 600.0, 3), Triple("Campingausrüstung", 700.0, 3))
    fun wohnung(id: String, ort: String, kauf: Boolean = false): Wohnung = (WOHNUNGEN.firstOrNull { it.id == id } ?: WOHNUNGEN[2]).let { Wohnung(it.id, it.titel, ort, if (kauf) it.kauf * 0.0011 else it.miete, kauf, if (kauf) it.kauf else 0.0, it.komfort) }

    fun umfeld(s: Spielstand) {
        val p = s.spieler; val alter = p.alter(s.tag); val g = s.ich.gemeinde
        fun neu(k: Kreis, a: IntRange, symp: Int, beruf: String? = null, nach: String? = null): Person { val x = Personal.fiktiv(s, null, p.land, a, k, 45, g); x.ziel = ""; beruf?.let { x.beruf = it }; nach?.let { x.nach = it }; Personal.kenne(s, x, symp, symp - 4); for (i in x.pos.indices) x.pos[i] = (x.pos[i] * 2.6).toInt().coerceIn(-80, 80); return x }
        if (alter < 62) neu(Kreis.FAMILIE, (alter + 23).coerceAtMost(84)..(alter + 34).coerceAtMost(90), 72, "Elternteil", p.nach)
        neu(Kreis.FAMILIE, (alter - 6).coerceAtLeast(18)..alter + 6, 64, "Geschwister", p.nach)
        repeat(3) { neu(Kreis.PRIVAT, (alter - 6).coerceAtLeast(18)..alter + 7, 58) }
        repeat(2) { neu(Kreis.BERUF, (alter - 10).coerceAtLeast(19)..(alter + 14).coerceAtMost(66), 46, BERUFE.firstOrNull { it.id == s.ich.beruf }?.titel) }
    }

    fun partnerAnlegen(s: Spielstand, e: PartnerEntwurf): Person {
        val p = Personal.fiktiv(s, null, s.spieler.land, 25..30, Kreis.PRIVAT, 50, s.ich.gemeinde)
        val x = Person(p.id, e.vor.trim(), e.nach.trim().ifBlank { p.nach }, e.geb, e.geschlecht, false, e.beruf.ifBlank { p.beruf }, e.partei?.takeIf { it in s.parteien }, s.spieler.land, p.attr, p.pos, p.ambition, 70, 72, e.look, Kreis.PRIVAT, "", e.foto, gemeinde = s.ich.gemeinde); s.personen[p.id] = x
        val naehe = mapOf("fremd" to 12, "bekannt" to 28, "freundschaft" to 48, "kollegium" to 32, "interesse" to 34, "beziehung" to 70, "zusammen" to 76, "verheiratet" to 82)[e.stufe] ?: 30
        Personal.kenne(s, x, 40 + naehe / 2, 34 + naehe / 2)
        val st = when (e.stufe) { "beziehung", "zusammen", "verheiratet" -> e.stufe; "freundschaft" -> "freundschaft"; "fremd" -> "erste Begegnung"; else -> "bekannt" }
        val ps = Partnerschaft(p.id, st, naehe, 68, s.tag, s.zwischen(2300, 4300).toDouble(), st in setOf("zusammen", "verheiratet"), kennenlernen = e.geschichte, hobbys = e.hobbys.toMutableList(), zuege = e.zuege.toMutableList(), jahrestag = if (naehe >= 70) s.tag - s.zwischen(200, 1500) else 0, haltung = e.haltung, karriere = e.beruf)
        ps.meilensteine += Erinnerung(s.tag, when (e.stufe) { "beziehung", "zusammen", "verheiratet" -> "Ihr seid bereits ein Paar."; "freundschaft" -> "Ihr kennt euch seit Jahren."; "kollegium" -> "Ihr arbeitet zusammen."; "interesse" -> "Ihr teilt politische Themen."; else -> "Eure Wege kreuzen sich." }, 5); if (e.geschichte.isNotBlank()) ps.meilensteine += Erinnerung(s.tag, e.geschichte.take(240), 5)
        s.ich.partnerschaft = ps; s.ich.werdegang += Chronik(s.tag, "Privat", if (naehe >= 70) "In einer Beziehung mit ${x.vor}" else "${x.vor} tritt in dein Leben")
        if (naehe < 70) s.termine += Termin(s.neu("t"), s.tag + 2, 2, if (st == "erste Begegnung") "Straßenfest im Viertel" else "Treffen mit ${x.vor}", "Café am Markt", "treffen", listOf(x.id), privat = true)
        else s.termine += Termin(s.neu("t"), (s.tag + 3).naechster(4), 2, "Gemeinsamer Abend mit ${x.vor}", "Zuhause", "partner", listOf(x.id), privat = true)
        return x
    }
    /** Der Weg einer Beziehung in der Reihenfolge, wie er in der Oberfläche erscheint. */
    val WEG = linkedMapOf("erste Begegnung" to "Kennenlernen", "bekannt" to "Näher kennengelernt", "freundschaft" to "Gut befreundet", "beziehung" to "Ein Paar", "zusammen" to "Zusammen wohnen", "verlobt" to "Verlobt", "verheiratet" to "Verheiratet")
    fun standtitel(stufe: String) = WEG[stufe] ?: stufe.replaceFirstChar { it.uppercase() }
    /** Schwelle der Nähe für den nächsten Abschnitt, der sich von allein ergibt. Alles ab „Ein Paar“ braucht ein Gespräch. */
    fun naechsteNaehe(ps: Partnerschaft): Int? = when (ps.stufe) { "erste Begegnung" -> 20; "bekannt" -> 45; else -> null }
    /** Hält Beziehungsstand, Nähe und Kontaktstufe zusammen, egal ob geschrieben, telefoniert oder etwas unternommen wurde. */
    fun abgleich(s: Spielstand) {
        val ps = s.ich.partnerschaft ?: return; val b = s.personen[ps.person]?.beziehung ?: return
        // Wer sich mag und vertraut, ist sich auch nah: Zuneigung zieht die Nähe nach, ohne sie zu ersetzen.
        val erwartet = ((b.sympathie + b.vertrauen) / 2 - 22).coerceIn(0, 62); if (b.streit == null && ps.naehe < erwartet && ps.stufe !in PAARSTUFEN && s.tag - s.personen.getValue(ps.person).zuletzt <= 14) ps.naehe = minOf(erwartet, ps.naehe + if (erwartet - ps.naehe > 20) 6 else 3)
        if (ps.stufe == "erste Begegnung" && ps.naehe >= 20) { ps.stufe = "bekannt"; erinner(s, ps, "Ihr habt euch näher kennengelernt.", 5) }
        if (ps.stufe == "bekannt" && ps.naehe >= 45) { ps.stufe = "freundschaft"; erinner(s, ps, "Aus Bekanntschaft wird Freundschaft.", 6) }
        val st = when (ps.stufe) { "erste Begegnung" -> 1; "bekannt" -> if (ps.naehe >= 34) 3 else 2; "getrennt" -> b.stufe.coerceIn(1, 2); else -> 4 }; if (st > b.stufe || ps.stufe !in PAARSTUFEN) b.stufe = maxOf(st, if (b.distanz) 1 else st); if (b.distanz && b.sympathie > 40) b.distanz = false
    }
    val PAARSTUFEN = setOf("beziehung", "zusammen", "verlobt", "verheiratet")
    fun paar(s: Spielstand) = s.ich.partnerschaft?.takeIf { it.stufe in PAARSTUFEN }

    class PartnerAktion(val id: String, val titel: String, val slots: Int, val energie: Int, val kosten: Double, val naehe: Int, val abNaehe: Int, val nurPaar: Boolean)
    val PARTNERAKTIONEN = listOf(
        PartnerAktion("spaziergang", "Spazieren gehen", 1, 3, 0.0, 4, 0, false), PartnerAktion("essen", "Essen gehen", 1, 5, 75.0, 6, 15, false), PartnerAktion("kochen", "Gemeinsam kochen", 1, 4, 28.0, 5, 30, false), PartnerAktion("sport", "Zusammen Sport machen", 1, 11, 0.0, 4, 15, false),
        PartnerAktion("kultur", "Konzert oder Theater", 1, 6, 95.0, 6, 20, false), PartnerAktion("ausflug", "Tagesausflug", 3, 12, 130.0, 10, 30, false), PartnerAktion("ueberraschung", "Kleine Überraschung", 1, 3, 45.0, 5, 25, false), PartnerAktion("urlaub", "Gemeinsamer Urlaub (7 Tage)", 3, 0, 1450.0, 16, 55, true), PartnerAktion("aussprache", "In Ruhe aussprechen", 1, 9, 0.0, 5, 10, false),
    )
    private fun erinner(s: Spielstand, ps: Partnerschaft, t: String, w: Int) { ps.meilensteine.add(0, Erinnerung(s.tag, t, w)); if (ps.meilensteine.size > 60) ps.meilensteine.removeAt(60) }

    /** Reproduzierbarer Alltagsplan: Laden/Ansehen verbraucht keinen Simulationszufall. */
    fun partnerPlan(s: Spielstand, tag: Tag = s.tag): List<String> {
        val ps = s.ich.partnerschaft ?: return emptyList()
        val p = s.personen[ps.person] ?: return emptyList()
        val plan = MutableList(3) { "Frei" }
        if (tag < s.ich.urlaubBis) return plan
        if (tag.wochentag < 5 && p.alter(tag) < 67) {
            plan[0] = "Arbeit"; plan[1] = "Arbeit"
        }
        val hobby = Math.floorMod(ps.person.hashCode() + tag, 7)
        if (hobby == 2 && ps.hobbys.isNotEmpty())
            plan[if (tag.wochentag < 5) 2 else 1] = ps.hobbys.first()
        // Bereits vereinbarte gemeinsame Termine sind für spontane Unternehmungen reserviert.
        s.termine.filter { it.tag == tag && it.status == "offen" && ps.person in it.personen && it.zeit in 0..2 }
            .forEach { plan[it.zeit] = "Termin: ${it.titel}" }
        return plan
    }

    /** Bitmaske der wirklich gemeinsam freien Zeitfenster; keine Veränderung am Spielstand. */
    fun partnerZeit(s: Spielstand, slots: Int): Int? {
        val plan = partnerPlan(s)
        if (plan.size != 3 || slots !in 1..3) return null
        val frei = (0..2).filter { plan[it] == "Frei" && (s.ich.belegt and (1 shl it)) == 0 }
        if (frei.size < slots) return null
        return frei.take(slots).fold(0) { maske, slot -> maske or (1 shl slot) }
    }

    /** Suche einen freien Abend für eine Einladung, ohne bestehende Termine zu verdrängen. */
    fun partnerAbend(s: Spielstand, ab: Tag = s.tag + 1): Tag? =
        (ab..ab + 14).firstOrNull { tag ->
            partnerPlan(s, tag).getOrNull(2) == "Frei" &&
                s.termine.none { it.tag == tag && it.zeit == 2 && it.status == "offen" } &&
                (tag != s.tag || s.ich.belegt and 4 == 0)
        }

    fun mitPartner(s: Spielstand, a: PartnerAktion): String {
        val ps = s.ich.partnerschaft ?: return "Derzeit gibt es keine gemeinsame Zeit zu planen."; val p = s.personen.getValue(ps.person)
        val passt = when (a.id) { "sport" -> ps.hobbys.any { it in setOf("Laufen", "Radfahren", "Fußball", "Segeln") }; "kultur" -> ps.hobbys.any { it in setOf("Musik", "Theater", "Lesen") }; "ausflug", "spaziergang" -> ps.hobbys.any { it in setOf("Wandern", "Fotografie", "Reisen", "Garten") }; "kochen", "essen" -> "Kochen" in ps.hobbys; else -> false }
        val lang = s.tag - ps.letzteZeit; val f = (if (passt) 1.5 else 1.0) * (if (lang < 2) 0.55 else 1.0)
        val plus = (a.naehe * f).toInt().coerceAtLeast(1); ps.naehe = (ps.naehe + plus).coerceAtMost(100); ps.zufrieden = (ps.zufrieden + plus + (if (a.id == "aussprache") 6 else 0)).coerceAtMost(100); ps.letzteZeit = s.tag; if (a.id == "aussprache") ps.grenze = (ps.grenze - 2).coerceAtLeast(0)
        p.beziehung?.let { it.sympathie = (it.sympathie + 2).coerceAtMost(100); it.vertrauen = (it.vertrauen + 2).coerceAtMost(100) }
        s.ich.stress = (s.ich.stress - 7 - a.slots * 3).coerceAtLeast(0); s.ich.zufrieden = (s.ich.zufrieden + 3 + a.slots).coerceAtMost(100)
        if (a.id == "urlaub") { s.ich.urlaubBis = s.tag + 7; s.ich.stress = (s.ich.stress - 25).coerceAtLeast(0); erinner(s, ps, "Gemeinsamer Urlaub", 8) } else if (a.id == "ausflug") erinner(s, ps, "Tagesausflug", 4)
        val b = Personal.kenne(s, p); b.begegnungen++; b.persoenlich++; val art = mapOf("kultur" to "kino", "ausflug" to "tagesausflug")[a.id] ?: a.id; b.gemeinsam.merge(art, 1, Int::plus); b.zuletztJe["erlebt:$art"] = s.tag; p.zuletzt = s.tag; ps.eifersucht = (ps.eifersucht - 12).coerceAtLeast(0)
        b.verlauf.add(0, Erinnerung(s.tag, Netzwerk.titel(art), 5)); while (b.verlauf.size > 24) b.verlauf.removeAt(b.verlauf.lastIndex)
        val vers = if (a.id == "aussprache" && b.streit != null) Bindung.versoehne(s, p, true) else null; val vor = ps.stufe; abgleich(s); val neu = if (ps.stufe != vor) " Ihr seid einen Schritt weiter: ${standtitel(ps.stufe)}." else ""
        if (vers != null) return if (vers) "Ihr redet, bis alles gesagt ist. Der Streit ist vorbei.$neu" else "Ihr redet, aber ${p.vor} braucht noch Zeit."
        Bindung.danach(s, p, art)
        return (if (Bindung.SZENEN.containsKey(art)) Bindung.szene(s, p, art) + " " else if (passt) "Genau das Richtige für euch beide. " else "Schöne Zeit zu zweit. ") + "Nähe +$plus.$neu"
    }

    /** Gemeinsame Schritte brauchen Zustimmung beider Seiten. */
    val SCHRITTE = linkedMapOf("beziehung" to ("Gefühle ansprechen" to 58), "zusammen" to ("Zusammenziehen vorschlagen" to 72), "verlobt" to ("Verlobung vorschlagen" to 82), "verheiratet" to ("Heiraten" to 86), "familie" to ("Über Kinder sprechen" to 76), "trennung" to ("Beziehung beenden" to 0))
    fun moeglicheSchritte(s: Spielstand): List<String> { val ps = s.ich.partnerschaft ?: return emptyList(); if (!s.ich.romantik) return emptyList(); return when (ps.stufe) { "beziehung" -> listOf("zusammen", "trennung"); "zusammen" -> listOf("verlobt", "familie", "trennung"); "verlobt" -> listOf("verheiratet", "trennung"); "verheiratet" -> listOf("familie", "trennung"); "getrennt" -> emptyList(); else -> listOf("beziehung") } }
    fun schritt(s: Spielstand, id: String): String {
        val ps = s.ich.partnerschaft ?: return "Dafür fehlt eine Beziehung."; val p = s.personen.getValue(ps.person); if (id !in moeglicheSchritte(s)) return "Dieser Schritt passt gerade nicht."
        if (id == "trennung") { trennen(s, "Du hast die Beziehung beendet."); return "Ihr geht getrennte Wege." }
        val noetig = SCHRITTE.getValue(id).second; val kraft = ps.naehe * 0.7 + ps.zufrieden * 0.3 + s.normal() * 5 - ps.grenze * 2
        if (kraft < noetig) { ps.zufrieden = (ps.zufrieden - 3).coerceAtLeast(0); ps.grenze = (ps.grenze + 1).coerceAtMost(10); p.merke(s.tag, "Wollte mehr Zeit, bevor wir den nächsten Schritt gehen", -3); return if (id == "beziehung") "${p.vor} mag dich, möchte es aber bei einer Freundschaft belassen. Das ist in Ordnung." else "${p.vor} fühlt sich dafür noch nicht bereit und sagt das offen." }
        when (id) {
            "beziehung" -> { ps.stufe = "beziehung"; ps.jahrestag = s.tag; erinner(s, ps, "Ihr seid ein Paar.", 10) }
            "zusammen" -> { ps.stufe = "zusammen"; ps.wohntHier = true; erinner(s, ps, "Gemeinsame Wohnung", 9) }
            "verlobt" -> { ps.stufe = "verlobt"; erinner(s, ps, "Verlobt", 10) }
            "verheiratet" -> { ps.stufe = "verheiratet"; ps.wohntHier = true; s.ich.konto -= 3800.0; erinner(s, ps, "Hochzeit", 10); s.termine += Termin(s.neu("t"), s.tag, 2, "Hochzeitsfeier", "Mit Familie und Freunden", "feier", privat = true) }
            "familie" -> if (s.ich.geburtAm > 0) return "Ihr erwartet bereits Nachwuchs." else if (s.spieler.alter(s.tag) > 58 || s.ich.kinder.size >= 5) return "Ihr entscheidet euch gemeinsam dagegen." else { s.ich.geburtAm = s.tag + s.zwischen(270, 420); erinner(s, ps, "Ihr wünscht euch ein Kind.", 9) }
        }
        ps.zufrieden = (ps.zufrieden + 10).coerceAtMost(100); s.ich.zufrieden = (s.ich.zufrieden + 9).coerceAtMost(100)
        s.ich.werdegang += Chronik(s.tag, "Privat", when (id) { "beziehung" -> "Beziehung mit ${p.vor}"; "zusammen" -> "Zusammengezogen mit ${p.vor}"; "verlobt" -> "Verlobung mit ${p.vor}"; "verheiratet" -> "Hochzeit mit ${p.vor}"; else -> "Familienplanung" }); s.chronik.add(0, Chronik(s.tag, "Privat", s.ich.werdegang.last().titel, "", privat = true))
        return when (id) { "beziehung" -> "${p.vor} empfindet dasselbe. Ihr seid ein Paar."; "zusammen" -> "Ihr sucht euch gemeinsam eine Wohnung aus."; "verlobt" -> "${p.vor} sagt Ja."; "verheiratet" -> "Ihr habt im Kreis eurer Familien geheiratet."; else -> "Ihr seid euch einig: Ihr möchtet ein Kind." }
    }
    fun trennen(s: Spielstand, grund: String) {
        val ps = s.ich.partnerschaft ?: return; val p = s.personen.getValue(ps.person); val eng = ps.stufe in PAARSTUFEN; ps.stufe = "getrennt"; ps.wohntHier = false; p.beziehung?.let { it.sympathie -= 25; it.vertrauen -= 25 }; p.merke(s.tag, "Trennung", -15)
        if (eng) { s.ich.zufrieden = (s.ich.zufrieden - 22).coerceAtLeast(5); s.ich.stress = (s.ich.stress + 18).coerceAtMost(100); s.ich.werdegang += Chronik(s.tag, "Privat", "Trennung von ${p.vor}", grund); s.chronik.add(0, Chronik(s.tag, "Privat", "Trennung von ${p.vor}", grund, privat = true)); s.termine.removeAll { it.status == "offen" && ps.person in it.personen } }
        s.ich.partnerschaft = null; s.ich.geburtAm = 0
    }
    fun begegnung(s: Spielstand): Person? {
        if (!s.ich.romantik || s.ich.partnerschaft != null) return null
        val a = s.spieler.alter(s.tag); val p = Personal.fiktiv(s, if (s.chance(0.2)) s.spieler.partei else null, s.spieler.land, (a - 9).coerceAtLeast(18)..(a + 8).coerceIn(20, 80), Kreis.PRIVAT, 48, s.ich.gemeinde); Personal.kenne(s, p, 48, 34)
        s.ich.partnerschaft = Partnerschaft(p.id, "erste Begegnung", 15, 55, s.tag, s.zwischen(2200, 4600).toDouble(), hobbys = mutableListOf(s.waehle(HOBBYS), s.waehle(HOBBYS)), zuege = mutableListOf(s.waehle(CHARAKTERZUEGE), s.waehle(CHARAKTERZUEGE)), haltung = s.waehle(listOf("unpolitisch", "interessiert", "engagiert", "skeptisch gegenüber Parteien"))).also { it.karriere = p.beruf; erinner(s, it, "Erste Begegnung", 5) }
        return p
    }

    // ------------------------------------------------------------- Finanzen
    fun amtsbezug(s: Spielstand): Double = s.aemterVon(ICH).filter { it.typ.art != "partei" }.map { when (it.typ) { AmtTyp.KANZLER -> 21900.0; AmtTyp.BUNDESPRAESIDENT -> 21300.0; AmtTyp.MINISTER, AmtTyp.VIZEKANZLER -> 17900.0; AmtTyp.MP -> 17500.0; AmtTyp.STAATSSEKRETAER -> 14200.0; AmtTyp.LANDESMINISTER -> 14000.0; AmtTyp.MDB -> 10592.0; AmtTyp.MDEP -> 10075.0; AmtTyp.MDL -> 8300.0; AmtTyp.BUERGERMEISTER -> 9300.0; AmtTyp.GEMEINDERAT -> 420.0; else -> 0.0 } }.sortedDescending().let { l -> (l.firstOrNull() ?: 0.0) + l.drop(1).sumOf { if (it < 1000) it else it * 0.25 } } * (s.wirtschaft.preisniveau / 100)
    fun parteigehalt(s: Spielstand): Double = if (s.hat(AmtTyp.PARTEIVORSITZ) && s.meinePartei?.eigene != true || s.hat(AmtTyp.GENERALSEKRETAER)) 5200.0 else 0.0
    fun netto(brutto: Double): Double = brutto - brutto * 0.0 - (brutto.coerceAtMost(7000.0) * 0.19) - ((brutto - 1000).coerceAtLeast(0.0) * 0.13) - ((brutto - 4000).coerceAtLeast(0.0) * 0.14) - ((brutto - 9000).coerceAtLeast(0.0) * 0.08)
    class Posten(val titel: String, val betrag: Double)
    fun monatsrechnung(s: Spielstand): List<Posten> {
        val i = s.ich; val pn = s.wirtschaft.preisniveau / 100; val l = mutableListOf<Posten>()
        val beruf = if (i.beruf == "politik") 0.0 else i.gehalt; val amt = amtsbezug(s) + parteigehalt(s); val rente = if (i.ruhestand) 2100.0 * pn + (i.statistik["aemter"] ?: 0) * 180 else 0.0
        if (beruf > 0) l += Posten("Beruf (netto)", netto(beruf)); if (amt > 0) l += Posten("Mandat und Amt (netto)", netto(amt + beruf) - netto(beruf)); if (rente > 0) l += Posten("Altersbezüge (netto)", netto(rente))
        val paar = paar(s)?.takeIf { it.wohntHier }; val haushalt = if (paar != null) 0.6 else 1.0
        l += Posten(if (i.wohnung.eigentum) "Nebenkosten Eigentum" else "Miete", -i.wohnung.miete * haushalt * (if (i.wohnung.eigentum) pn else 1.0)); l += Posten("Energie und Nebenkosten", -165.0 * pn * (s.wirtschaft.energiepreis / 100) * haushalt); l += Posten("Lebenshaltung und Vorsorge", -(620.0 + i.wohnung.komfort * 3) * pn - (netto(beruf + amt) - 2600 * pn).coerceAtLeast(0.0) * 0.42)
        FAHRZEUGE.firstOrNull { it.first == i.fahrzeug }?.let { l += Posten("Mobilität: ${it.first}", -it.third * pn) } ?: l.add(Posten("Mobilität: Nahverkehr", -58.0 * pn))
        val kl = i.kinder.count { (s.tag - it.geb) / 365 < 21 }; if (kl > 0) { l += Posten("Kinder", -430.0 * kl * pn); l += Posten("Kindergeld", 250.0 * kl * pn) }
        if (i.schulden > 0) { l += Posten("Kreditrate", -(i.schulden * 0.0045 + 60).coerceAtMost(i.schulden)) }
        s.meinePartei?.let { l += Posten("Mitgliedsbeitrag", -it.beitrag.toDouble()) }; if (amt > 5000) l += Posten("Abgaben an die Partei", -netto(amt) * 0.06)
        return l
    }
    fun monat(s: Spielstand) {
        val i = s.ich; val sum = monatsrechnung(s).sumOf { it.betrag }; i.konto += sum
        if (i.schulden > 0) i.schulden = (i.schulden - (60 + i.schulden * 0.0012)).coerceAtLeast(0.0); i.erspartes *= 1 + (s.wirtschaft.leitzins * 0.45).coerceIn(0.0, 4.0) / 1200
        i.gehalt *= 1 + s.wirtschaft.lohnwachstum / 1200
        if (i.konto < 0) { if (i.erspartes >= -i.konto) { i.erspartes += i.konto; i.konto = 0.0 } else { i.schulden += -i.konto * 1.02; i.konto = 0.0; i.stress = (i.stress + 6).coerceAtMost(100); s.chronik.add(0, Chronik(s.tag, "Privat", "Konto überzogen", "Ein Dispokredit deckt die Lücke. Prüfe deine Ausgaben.", privat = true)) } }
        s.personen.values.filter { it.kreis == Kreis.FAMILIE || it.kreis == Kreis.PRIVAT }.forEach { p -> p.beziehung?.let { b -> if (s.tag - p.zuletzt > 70) { b.sympathie = (b.sympathie - 1).coerceAtLeast(18) } } }
        if (i.kinder.isNotEmpty() && s.tag.datum.monthValue % 3 == 0) i.kinder.forEach { it.bindung = (it.bindung - if (i.stress > 60) 3 else 1).coerceAtLeast(20) }
        if (s.spieler.alter(s.tag) >= 67 && !i.ruhestand && i.beruf != "politik") { i.ruhestand = true; i.arbeitszeit = 0; i.gehalt = 0.0; i.beruf = "ruhestand"; i.werdegang += Chronik(s.tag, "Beruf", "Ruhestand") }
    }

    /** Neuer Tag: Schlaf, Erholung, Verpflichtungen. */
    fun morgen(s: Spielstand) {
        val i = s.ich; val k = s.szenario.schwierigkeit.knapp; val urlaub = i.urlaubBis > s.tag; val krank = i.krankBis > s.tag
        val erholung = (37 + (i.gesundheit - 60) * 0.18 - i.stress * 0.14 + i.wohnung.komfort * 0.06 + (if (urlaub) 25 else 0) - (if (krank) 12 else 0)) / k
        i.energie = (i.energie + erholung.toInt()).coerceIn(5, 100 - (if (krank) 45 else 0)); i.belegt = 0
        if (!urlaub && !krank && s.tag.arbeitstag) when (i.arbeitszeit) { 2 -> { i.belegt = 3; i.energie = (i.energie - 17).coerceAtLeast(5) }; 1 -> { val voll = i.beruf == "politik" && s.rangstufe() >= 5; i.belegt = if (voll) 3 else 1; i.energie = (i.energie - (if (voll) 22 else if (i.beruf == "politik") 13 else 8) + (if (i.stab.size > 3) 4 else 0)).coerceAtLeast(5) } }
        val last = (s.rangstufe() * 0.45 + i.arbeitszeit * 0.7) * (if (i.stab.isNotEmpty()) 0.75 else 1.0)
        val zielStress = (14 + last * 6.5 + (if (i.schulden > 20000) 8 else 0) + (if (i.konto < 500 && i.erspartes < 1000) 7 else 0) - (paar(s)?.let { (it.zufrieden - 50) / 9 } ?: 0) - (s.spieler.attr[Attr.BELASTBARKEIT.ordinal] - 45) / 6).coerceIn(4.0, 72.0)
        i.stress = (i.stress + kotlin.math.round((zielStress - i.stress) * 0.07 - (if (urlaub) 5 else 0)).toInt()).coerceIn(0, 100)
        if (s.tag.wochentag == 0) { val alter = s.spieler.alter(s.tag); val z = 88 - (alter - 40).coerceAtLeast(0) * 0.55 - i.stress * 0.22 + (i.statistik["sportwoche"] ?: 0) * 4; i.gesundheit = (i.gesundheit + kotlin.math.round((z - i.gesundheit) * 0.12).toInt()).coerceIn(12, 100); i.statistik["sportwoche"] = 0; i.zufrieden = (i.zufrieden + kotlin.math.round((60 + (i.wohnung.komfort - 50) * 0.12 - (i.stress - 30) * 0.25 + (if (paar(s) != null) 5 else 0) - i.zufrieden) * 0.08).toInt()).coerceIn(5, 100) }
        if (!krank && s.chance(0.0016 + (i.stress / 100.0) * 0.004 + (60 - i.gesundheit).coerceAtLeast(0) * 0.0001)) { i.krankBis = s.tag + s.zwischen(2, 6); s.chronik.add(0, Chronik(s.tag, "Privat", "Erkältet", "Ein paar Tage Ruhe tun dir gut.", privat = true)) }
        geburt(s); partnerTag(s); abgleich(s); Bindung.tag(s)
    }
    private fun geburt(s: Spielstand) {
        val i = s.ich; if (i.geburtAm == 0 || s.tag < i.geburtAm) return; i.geburtAm = 0
        val g = if (s.chance(0.5)) Geschlecht.W else Geschlecht.M; val k = Kind(s.neu("kind"), s.waehle(if (g == Geschlecht.W) Inhalt.vorW else Inhalt.vorM), s.tag, g); i.kinder += k; i.zufrieden = (i.zufrieden + 14).coerceAtMost(100)
        i.werdegang += Chronik(s.tag, "Privat", "Euer Kind ${k.vor} ist da"); s.chronik.add(0, Chronik(s.tag, "Privat", "Willkommen, ${k.vor}", "Eure Familie wächst.", privat = true)); i.partnerschaft?.let { erinner(s, it, "${k.vor} ist geboren", 10) }
        if ("elternzeit" !in i.delegation) s.entscheidungen += Entscheidung(s.neu("d"), "elternzeit", "Zeit für die Familie", "Wie teilt ihr die ersten Monate auf?", listOf(Option("Zwei Monate zurücktreten"), Option("Abwechselnd, mit Unterstützung"), Option("Weiterarbeiten")), s.tag + 10, false, vorgabe = 1, seit = s.tag)
    }
    private fun partnerTag(s: Spielstand) {
        val ps = s.ich.partnerschaft ?: return; val p = s.personen.getValue(ps.person); val paar = ps.stufe in PAARSTUFEN; val lang = s.tag - maxOf(ps.letzteZeit, ps.seit)
        if (s.tag.wochentag == 0) {
            val druck = if (paar) (if (lang > 14) 2 else if (lang > 7) 1 else 0) else if (lang > 25) 2 else 0; ps.naehe = (ps.naehe - druck + (if (ps.wohntHier && lang <= 14) 1 else 0)).coerceIn(0, 100); ps.zufrieden = (ps.zufrieden + (if (lang <= 7) 2 else if (lang > 21) -3 else -1) - (if (s.ich.stress > 70) 1 else 0)).coerceIn(0, 100)
            if (ps.wohntHier && lang > 14 && ps.zufrieden < 48) ps.zufrieden++ // Verständnis im gemeinsamen Alltag
            if (s.chance(0.012)) { ps.einkommen *= 1.08; ps.karriere = s.waehle(listOf("Beförderung", "neues Projekt", "Weiterbildung", "Wechsel des Arbeitgebers")); if (paar) Kontakte.nachrichtVon(s, p, "Ich habe Neuigkeiten aus der Arbeit: ${ps.karriere}! Lass uns das heute Abend feiern, ja?#zeit") }
            if (paar && ps.zufrieden < 14 && ps.naehe < 30 && s.chance(0.3)) { trennen(s, "${p.vor} hat die Beziehung beendet. Ihr hattet euch auseinandergelebt."); Kontakte.nachrichtVon(s, p, "Es fällt mir schwer, das zu schreiben. Ich glaube, wir sollten getrennte Wege gehen."); return }
            if (!paar && ps.naehe <= 2 && lang > 120) { s.ich.partnerschaft = null; return }
        }
        // Eigenständige Nachrichten und Terminvorschläge
        if (s.chance(if (paar) 0.11 else 0.05) && (s.threads[ps.person]?.ungelesen ?: 0) < 2) Kontakte.partnerNachricht(s, ps, p)
        if (paar && s.chance(0.05) && s.termine.none { it.status == "offen" && ps.person in it.personen }) { val t = partnerAbend(s, s.tag + s.zwischen(2, 6)) ?: return; s.termine += Termin(s.neu("t"), t, 2, s.waehle(listOf("Abendessen mit ${p.vor}", "Filmabend mit ${p.vor}", "Verabredung mit ${p.vor}", "Besuch bei Freunden mit ${p.vor}")), "", "partner", listOf(p.id), privat = true); Kontakte.nachrichtVon(s, p, "Ich habe uns ${WOCHENTAGE[t.wochentag]} in den Kalender eingetragen. Nur du und ich.") }
        val d = s.tag.datum; val gb = p.geb.datum
        if (paar && ps.jahrestag > 0 && ps.jahrestag.datum.let { it.dayOfMonth == d.dayOfMonth && it.monthValue == d.monthValue } && s.tag > ps.jahrestag + 300) s.termine += Termin(s.neu("t"), s.tag, 2, "Jahrestag mit ${p.vor}", "", "partner", listOf(p.id), privat = true, vorbereitung = 1)
        if (gb.dayOfMonth == d.dayOfMonth && gb.monthValue == d.monthValue && ps.naehe > 25) s.termine += Termin(s.neu("t"), s.tag, 2, "Geburtstag von ${p.vor}", "", "partner", listOf(p.id), privat = true, vorbereitung = 1)
    }
    fun stabEinstellen(s: Spielstand, n: Int) { repeat(n) { val x = Personal.fiktiv(s, s.spieler.partei, s.spieler.land, 24..52, Kreis.STAB, 58, s.ich.gemeinde); x.beruf = s.waehle(listOf("Büroleitung", "Fachreferat", "Pressearbeit", "Terminplanung")); x.ziel = ""; Personal.kenne(s, x, 52, 50); s.ich.stab += x.id } }

    fun lerne(s: Spielstand, a: Attr, xp: Int) { val i = a.ordinal; val v = s.spieler.attr[i]; s.ich.xp[i] += xp; val noetig = 14 + v * v / 70; while (s.ich.xp[i] >= noetig && s.spieler.attr[i] < 97) { s.ich.xp[i] -= noetig; s.spieler.attr[i]++; if (s.spieler.attr[i] % 5 == 0) s.chronik.add(0, Chronik(s.tag, "Entwicklung", "${a.titel} auf ${s.spieler.attr[i]}", "Erfahrung zahlt sich aus.", privat = true)) } }
}
