package de.politican.sim

import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.pow

/** Wahltermine, Aufstellung, Stimmen, Sitzverteilung und Mandatsvergabe. Alle Anzeigen lesen dieselbe Struktur [Wahlergebnis]. */
object Wahlen {
    /** Sainte-Laguë/Schepers als Höchstzahlverfahren. Bei Gleichstand entscheidet die höhere Stimmenzahl, dann die Reihenfolge (Losersatz). */
    fun sainteLague(stimmen: Map<String, Long>, sitze: Int): Map<String, Int> {
        val r = LinkedHashMap<String, Int>(); val ps = stimmen.filterValues { it > 0 }.keys.toList()
        ps.forEach { r[it] = 0 }
        if (ps.isEmpty()) return r
        repeat(sitze) {
            var best = ps[0]; var q = -1.0
            for (p in ps) { val x = stimmen.getValue(p) / (2.0 * r.getValue(p) + 1); if (x > q || (x == q && stimmen.getValue(p) > stimmen.getValue(best))) { q = x; best = p } }
            r[best] = r.getValue(best) + 1
        }
        return r
    }

    /** Parteien, die an der Sitzverteilung des Bundestages teilnehmen. */
    fun zugelasseneParteien(recht: Wahlrecht, prozent: Map<String, Double>, direkt: Map<String, Int>, minderheit: Set<String>): Set<String> =
        prozent.filter { (p, v) -> p != "son" && (v >= recht.huerde || p in minderheit || (recht.grundmandatAktiv && (direkt[p] ?: 0) >= recht.grundmandate)) }.keys

    val MINDERHEIT = setOf("ssw", "nfw")
    fun basisId(id: String): String = REAL[id] ?: id
    private val REAL: Map<String, String> by lazy { Inhalt.fiktivparteien.entries.associate { it.value[1] to it.key } }

    fun setzeTermin(s: Spielstand, parl: String, tag: Tag) {
        val p = s.parlamente.getValue(parl); p.naechste = tag
        s.wahltermine.removeAll { !it.erledigt && it.ref == parl && it.art != "BM" }
        val art = when { parl == "BT" -> "BT"; parl == "EP" -> "EP"; parl.startsWith("LT-") -> "LT"; else -> "KO" }
        val vorlauf = if (tag - s.tag < 150) ((tag - s.tag) * 0.45).toInt() else if (art == "KO") 90 else 150
        s.wahltermine += Wahltermin(s.neu("w"), art, parl, tag, when (art) { "BT" -> "Bundestagswahl"; "EP" -> "Europawahl"; "LT" -> if (p.land in setOf("HH", "HB")) "Bürgerschaftswahl ${landname(p.land!!)}" else if (p.land == "BE") "Abgeordnetenhauswahl Berlin" else "Landtagswahl ${landname(p.land!!)}"; else -> "Kommunalwahl ${p.name}" }, tag - vorlauf)
        s.wahltermine.sortBy { it.tag }
    }

    /** Hamburg und Berlin gliedern sich in Bezirke ohne eigene Gemeinderechte. */
    fun bezirk(land: String) = land == "HH" || land == "BE"
    /**
     * Bezirksamt: Eine Mehrheit der Bezirksversammlung bestimmt die Leitung. In Hamburg wird sie auf Vorschlag der Versammlung vom Senat bestellt,
     * in Berlin wählt die Bezirksverordnetenversammlung das Bezirksamt nach Fraktionsstärke und die stärkste Zählgemeinschaft stellt die Leitung.
     */
    fun bezirksmehrheit(s: Spielstand, pl: Parlament): List<String> {
        val f = pl.sitze.entries.filter { it.key != "son" && it.value > 0 }.sortedByDescending { it.value }.map { it.key }; val erste = f.firstOrNull() ?: return emptyList(); val r = mutableListOf(erste)
        for (p in f.drop(1).filter { x -> x !in s.parteien.getValue(erste).ausschluss }.sortedBy { Regieren.abstand(s, erste, it) - (pl.sitze[it] ?: 0) * 0.4 }) { if (r.sumOf { pl.sitze.getValue(it) } >= pl.mehrheit) break; r += p }
        return r
    }
    fun bezirksleitung(s: Spielstand, g: Gemeinde, kandidatIch: Boolean = false): Boolean {
        val pl = s.parlamente["KO-${g.id}"] ?: return false; val mehr = bezirksmehrheit(s, pl); val erste = mehr.firstOrNull() ?: return false; val amt = s.aemter.firstOrNull { it.typ == AmtTyp.BUERGERMEISTER && it.ref == g.id }
        if (kandidatIch) {
            val ja = s.spieler.partei in mehr && s.chance((0.35 + s.ich.ansehen / 160 + s.ich.netzwerk / 260 + (if (s.spieler.partei == erste) 0.12 else -0.15)).coerceIn(0.05, 0.92))
            if (ja) { if (amt != null && amt.person != ICH) s.aemter.remove(amt); if (amt?.person != ICH) Karriere.erhalte(s, AmtTyp.BUERGERMEISTER, g.id); return true }
        }
        if (amt != null && s.personen[amt.person]?.let { it.aktiv && it.partei in mehr } == true) return false
        if (amt != null) { if (amt.person == ICH) Karriere.verliere(s, amt, "Neue Mehrheit in der Bezirksversammlung") else s.aemter.remove(amt) }
        s.aemter += Amt(AmtTyp.BUERGERMEISTER, g.id, Personal.fiktiv(s, erste, g.land, 40..60, guete = 57, gemeinde = g.id).id, s.tag); return false
    }

    fun kommunalparlament(s: Spielstand, g: Gemeinde, erste: Tag?): Parlament = s.parlamente.getOrPut("KO-${g.id}") {
        val groesse = when { g.ew > 900000 -> 90; g.ew > 400000 -> 72; g.ew > 200000 -> 60; g.ew > 100000 -> 50; g.ew > 50000 -> 42; else -> 32 } + 1
        val st = kommunal(s, g)
        val t = erste ?: s.parlamente["KO-${g.id}"]?.naechste ?: (s.tag + 500).naechsterSonntag()
        val pl = Parlament("KO-${g.id}", (if (g.land == "HH") "Bezirksversammlung " else if (g.land == "BE") "Bezirksverordnetenversammlung " else "Rat ") + g.name.removePrefix("Hamburg-").removePrefix("Berlin-"), Ebene.KOMMUNE, g.land, sainteLague(st.mapValues { (it.value * 1000).toLong() }, groesse).toMutableMap(), t.plusJahre(-5), t, 5, groesse)
        s.parlamente["KO-${g.id}"] = pl
        if (s.inhaber(AmtTyp.BUERGERMEISTER, g.id) == null) { val sp = pl.sitze.entries.filter { it.key != "son" }.maxBy { it.value }.key; s.aemter += Amt(AmtTyp.BUERGERMEISTER, g.id, Personal.fiktiv(s, sp, g.land, 40..62, guete = 58, gemeinde = g.id).id, s.tag) }
        // In Hamburg und Berlin wird die Bezirksleitung nicht vom Volk gewählt, sondern von der Bezirksversammlung bestimmt.
        if (erste != null) { setzeTermin(s, pl.id, t); if (!bezirk(g.land)) s.wahltermine += Wahltermin(s.neu("w"), "BM", g.id, t, "Bürgermeisterwahl " + g.name, t - 90); s.wahltermine.sortBy { it.tag } }
        pl
    }

    private fun kommunal(s: Spielstand, g: Gemeinde): Map<String, Double> {
        val land = s.stand[g.land] ?: Waehler.anteile(s, g.land)
        val w = Daten.wk(s.szenario.datensatz, g.wk)
        val r = land.mapValues { (p, v) -> v.coerceAtLeast(0.05) * faktorWk(s, p, g.land, w, true).pow(0.8) * (if (basisId(p) == "fw") 2.4 else if (p == "son") 1.8 else 1.0) * exp(s.normal() * 0.08) }.toMutableMap()
        s.meinePartei?.let { if (g.id == s.ich.gemeinde) r[it.id] = (r[it.id] ?: 0.05) * (1 + s.ich.bekannt / 160 + if (it.eigene) 0.6 else 0.0) }
        val sum = r.values.sum(); return r.mapValues { it.value / sum * 100 }
    }


    private fun faktorWk(s: Spielstand, partei: String, land: String, w: WkDaten?, zweit: Boolean): Double {
        if (w == null) return 1.0
        val g = w.zweit.values.sum().toDouble(); val la = Daten.landAnteile(s.szenario.datensatz).getValue(land)
        fun q(x: String): Double { val b = la[x] ?: return 1.0; return if (b < 0.004) 1.0 else ((w.zweit[x] ?: 0) / g / b).coerceIn(0.15, 4.0) }
        val f = when (basisId(partei)) { "bsw" -> if ("bsw" in la) q("bsw") else (q("lin") + q("afd")) / 2; "son" -> 1.0; else -> q(basisId(partei)) }.pow(0.88)
        if (zweit) return f
        val e = w.erst[basisId(partei)]?.toDouble() ?: return f
        val z = (w.zweit[basisId(partei)] ?: 0).toDouble().coerceAtLeast(1.0)
        return f * (e / w.erst.values.sum() / (z / g)).coerceIn(0.45, 2.0)
    }

    private fun normiert(m: Map<String, Double>): Map<String, Double> { val x = m.values.sum(); return m.mapValues { it.value / x } }
    private fun beteiligung(s: Spielstand, land: String?): Double {
        val b = land?.let { Waehler.merkmale.getValue(it).turnout } ?: 0.764
        return (b * (1 + (s.wirtschaft.vertrauen - 45) / 600) + s.normal() * 0.012).coerceIn(0.35, 0.93)
    }
    private fun stufen(s: Spielstand, end: Map<String, Double>): List<Stufe> = listOf(Triple("Prognose", "18:00", 0.95), Triple("Hochrechnung", "19:15", 0.5), Triple("Hochrechnung", "21:30", 0.22), Triple("Vorläufiges Ergebnis", "01:40", 0.0)).map { (n, z, f) ->
        val r = end.mapValues { (_, v) -> (v + s.normal() * f * (0.35 + kotlin.math.sqrt(v) / 6)).coerceAtLeast(0.0) }; val x = r.values.sum(); Stufe(n, z, r.mapValues { (it.value / x * 100).r1() })
    }

    /** Persönliche Zugkraft der Spielfigur im Wahlkreis (Erststimme). */
    fun direktbonus(s: Spielstand, k: Kandidatur?): Double = if (k == null || !k.direkt) 1.0 else exp((s.ich.bekannt - 18) / 130.0 + (s.spieler.attr[Attr.RHETORIK.ordinal] - 50) / 420.0 + (s.ich.glaub - 50) / 380.0 + (s.kampagne?.persoenlich ?: 0.0) / 260.0 + (s.ich.buero.verankerung - 50) / 420.0)

    fun durchfuehren(s: Spielstand, w: Wahltermin): Wahlergebnis? {
        w.erledigt = true
        val erg = when (w.art) { "BT" -> bundestag(s, w); "LT" -> landtag(s, w); "EP" -> europa(s, w); "KO" -> kommune(s, w); "BM" -> buergermeister(s, w); "BP" -> bundesversammlung(s, w); else -> null } ?: return null
        s.wahlen.add(0, erg)
        // Wahlkreisdetails nur für die drei letzten Bundestagswahlen aufbewahren.
        s.wahlen.filter { it.parlament == "BT" }.drop(3).forEach { it.wahlkreise = emptyList() }
        // Das Archiv ist begrenzt. Zuerst entfallen fremde Kommunal- und Landeswahlen, nie Bundestagswahlen oder eigene Kandidaturen.
        if (s.wahlen.size > 160) s.wahlen.removeAt(s.wahlen.indexOfLast { it.parlament != "BT" && it.ich == null }.takeIf { it >= 0 } ?: s.wahlen.lastIndex)
        s.kandidaturen.filter { it.wahltermin == w.id }.forEach { it.status = if (erg.ich?.gewaehlt == true) "gewählt" else "nicht gewählt" }
        if (s.kampagne?.wahltermin == w.id) { s.meinePartei?.let { it.kasse += (s.kampagne?.budget ?: 0.0) }; s.kampagne = null }
        val relevant = w.art == "BT" || w.art == "EP" || w.ref == "LT-${s.spieler.land}" || w.art == "KO" || w.art == "BM" || erg.ich != null
        if (relevant) s.letzteWahlnacht = erg.id
        Medien.wahlbericht(s, erg)
        erg.ich?.let { i -> s.ich.werdegang += Chronik(s.tag, "Wahl", if (i.gewaehlt) "Gewählt: ${erg.titel}" else "Nicht gewählt: ${erg.titel}", i.text); s.ich.zufrieden = (s.ich.zufrieden + if (i.gewaehlt) 12 else -10).coerceIn(0, 100); s.ich.bekannt = (s.ich.bekannt + if (i.gewaehlt) 5 else 2).coerceAtMost(100.0) }
        return erg
    }

    private fun kandidatur(s: Spielstand, w: Wahltermin) = s.kandidaturen.firstOrNull { it.wahltermin == w.id && it.status == "aufgestellt" }

    // ---------------------------------------------------------------- Bundestag
    private fun bundestag(s: Spielstand, w: Wahltermin): Wahlergebnis {
        val vor = s.wahlen.firstOrNull { it.parlament == "BT" }
        val k = kandidatur(s, w); val kwk = k?.wk ?: 0
        val tagN = s.parteien.keys.associateWith { s.normal() * 0.055 }
        val turnout = beteiligung(s, null) / 0.764
        val stZ = HashMap<String, Long>(); val stLand = LinkedHashMap<String, MutableMap<String, Long>>(); val direkt = HashMap<String, Int>()
        class Roh(val d: WkDaten, val erst: Map<String, Double>, val zweit: Map<String, Double>, val sieger: String, val vorsprung: Double)
        val roh = ArrayList<Roh>(299); var gueltig = 0L; var berechtigt = 0L
        for ((l, ks) in s.wahlkreise.groupBy { it.land }) {
            val lz = s.stand.getValue(l).filterKeys { p -> s.parteien.getValue(p).let { !it.eigene || l in it.zugelassen } }
            val landN = lz.keys.associateWith { s.normal() * 0.035 }
            for (d in ks) {
                val z = normiert(lz.mapValues { (p, v) -> v.coerceAtLeast(1e-4) * faktorWk(s, p, l, d, true) * exp(tagN.getValue(p) + landN.getValue(p) + s.normal() * 0.03) * (if (p == s.spieler.partei && d.nr == kwk) 1 + s.ich.bekannt / 900 else 1.0) })
                val e = normiert(z.mapValues { (p, v) -> v * faktorWk(s, p, l, d, false) / faktorWk(s, p, l, d, true) * exp(s.normal() * 0.07) * (if (p == s.spieler.partei && d.nr == kwk) direktbonus(s, k) else 1.0) })
                val o = e.entries.filter { it.key != "son" }.sortedByDescending { it.value }
                val stimmen = (d.wb * Waehler.merkmale.getValue(l).turnout * turnout * 0.991).toLong(); gueltig += stimmen; berechtigt += d.wb
                for ((p, v) in z) { val n = (v * stimmen).toLong(); stZ.merge(p, n, Long::plus); stLand.getOrPut(l) { HashMap() }.merge(p, n, Long::plus) }
                direkt.merge(o[0].key, 1, Int::plus); roh += Roh(d, e, z, o[0].key, (o[0].value - o[1].value) * 100)
            }
        }
        val ges = stZ.values.sum().toDouble(); val proz = stZ.mapValues { (it.value / ges * 100) }
        val dabei = zugelasseneParteien(s.wahlrecht, proz, direkt, MINDERHEIT)
        val ober = sainteLague(stZ.filterKeys { it in dabei }.toSortedMap(), s.wahlrecht.sitze)
        // Unterverteilung auf die Landeslisten, danach Zweitstimmendeckung der Wahlkreissiege.
        val unter = ober.keys.associateWith { p -> sainteLague(stLand.entries.filter { (it.value[p] ?: 0) > 0 }.associate { it.key to it.value.getValue(p) }, ober.getValue(p)) }
        val gedeckt = HashSet<Int>()
        for ((l, rs) in roh.groupBy { it.d.land }) for ((p, x) in rs.groupBy { it.sieger }) { val platz = unter[p]?.get(l) ?: 0; x.sortedByDescending { it.erst.getValue(p) }.take(platz).forEach { gedeckt += it.d.nr } }
        val wks = roh.map { r -> WkErgebnis(r.d.nr, r.erst.filterValues { it > 0.01 }.mapValues { (it.value * 100).r1() }, r.zweit.filterValues { it > 0.01 }.mapValues { (it.value * 100).r1() }, r.sieger, r.d.nr in gedeckt, r.vorsprung.r1(), if (r.d.nr == kwk && r.sieger == s.spieler.partei && k?.direkt == true) ICH else null) }
        val ich = k?.let { kk ->
            val p = s.spieler.partei ?: ""; val eigener = wks.firstOrNull { it.nr == kk.wk }; val l = s.spieler.land
            val sitzeL = unter[p]?.get(l) ?: 0; val direktL = wks.filter { it.mandat && it.sieger == p && Inhalt.wkNachNr.getValue(it.nr).land == l }.size
            val erst = eigener?.erst?.get(p) ?: 0.0
            val freieListe = sitzeL - direktL; val vorMir = ((kk.listenplatz - 1) * (1 - 0.55 * direktL / 20.0.coerceAtLeast(direktL.toDouble()))).toInt()
            when {
                kk.direkt && eigener?.sieger == p && eigener.mandat -> IchErgebnis(true, "direkt", erst, kk.listenplatz, "Wahlkreis ${Inhalt.wkNachNr.getValue(kk.wk).name} mit ${erst.zahl()} % gewonnen.")
                kk.listenplatz in 1..200 && vorMir < freieListe -> IchErgebnis(true, "liste", erst, kk.listenplatz, "Über Platz ${kk.listenplatz} der Landesliste eingezogen; die Liste reichte bis Platz ${kk.listenplatz + freieListe - vorMir - 1}.")
                kk.direkt && eigener?.sieger == p -> IchErgebnis(false, "nicht gedeckt", erst, kk.listenplatz, "Wahlkreis gewonnen, aber nach dem Prinzip der Zweitstimmendeckung ohne Sitz.")
                p !in dabei -> IchErgebnis(false, "Hürde", erst, kk.listenplatz, "Die Partei nimmt nicht an der Sitzverteilung teil.")
                else -> IchErgebnis(false, "Liste", erst, kk.listenplatz, if (kk.listenplatz > 0) "Listenplatz ${kk.listenplatz} reichte nicht; vergeben wurden $freieListe Listenplätze." else "Ohne Listenplatz und ohne Direktmandat.")
            }
        }
        val pl = s.parlamente.getValue("BT")
        val erg = Wahlergebnis(s.neu("e"), "BT", "Bundestagswahl ${s.tag.datum.year}", s.tag, stZ.toSortedMap(), proz.mapValues { it.value.r2() }, ober.filterValues { it > 0 }, vor?.prozent.orEmpty(), pl.sitze.toMap(), (gueltig / 0.991 / berechtigt * 100).r1(),
            stLand.mapValues { (_, m) -> val g = m.values.sum().toDouble(); m.mapValues { (it.value / g * 100).r1() } }, wks, direkt, stufen(s, proz), ich, hinweis = "Regelstand: ${s.wahlrecht.sitze} Sitze, Hürde ${s.wahlrecht.huerde.zahl(0)} %, Grundmandatsklausel ${if (s.wahlrecht.grundmandatAktiv) "gilt" else "gilt nicht"}. ${299 - gedeckt.size} Wahlkreissiege ohne Sitz.")
        pl.sitze = erg.sitze.toMutableMap(); pl.gewaehlt = s.tag; pl.groesse = s.wahlrecht.sitze; pl.aufgeloest = false
        setzeTermin(s, "BT", s.tag.plusJahre(4).naechsterSonntag())
        mandate(s, AmtTyp.MDB, "BT", ich?.gewaehlt == true)
        s.story.marken["bt_wahl"] = s.tag
        Parlamente.konstituiere(s, "BT"); s.vorlagen.filter { it.parlament == "BT" && !it.stufe.beendet && it.stufe != VorlagenStufe.AUSFERTIGUNG && it.stufe != VorlagenStufe.GERICHT }.forEach { it.stufe = VorlagenStufe.GESCHEITERT; it.verlauf += "${s.tag.kurz()}: Mit Ende der Wahlperiode erledigt (Diskontinuität)." }
        Regieren.starteBildung(s, "BT")
        return erg
    }

    private fun mandate(s: Spielstand, typ: AmtTyp, ref: String, ich: Boolean) {
        val parl = when (typ) { AmtTyp.MDB -> "BT"; AmtTyp.MDEP -> "EP"; else -> "LT-$ref" }
        val sitze = s.parlamente.getValue(parl).sitze
        for ((p, liste) in s.aemter.filter { it.typ == typ && it.ref == ref && it.person != ICH }.groupBy { s.personen[it.person]?.partei }) {
            val n = p?.let { sitze[it] } ?: 0; val rang = liste.sortedByDescending { a -> s.hauptamt(a.person)?.typ?.rang ?: 0 }
            for ((i, a) in rang.withIndex()) { val alt = s.personen[a.person]?.alter(s.tag) ?: 50; if (n == 0 || i >= n || s.chance(if (alt > 67) 0.45 else 0.12)) s.aemter.remove(a) }
        }
        val hatte = s.hat(typ, ref)
        if (ich && !hatte) {
            // Unvereinbare Parlamentsmandate: Mit dem neuen Mandat endet das bisherige.
            s.aemter.filter { it.person == ICH && it.typ in setOf(AmtTyp.MDB, AmtTyp.MDL, AmtTyp.MDEP) }.forEach { Karriere.verliere(s, it, "Wechsel in ein anderes Parlament") }
            Karriere.erhalte(s, typ, ref)
        } else if (!ich && hatte) s.aemter.filter { it.person == ICH && it.typ == typ }.forEach { Karriere.verliere(s, it, "Ende der Wahlperiode") }
    }

    // ---------------------------------------------------------------- Landtage
    private fun landtag(s: Spielstand, w: Wahltermin): Wahlergebnis {
        val pl = s.parlamente.getValue(w.ref); val l = pl.land!!; val k = kandidatur(s, w); val reg = s.regierungen[w.ref]
        val vor = s.wahlen.firstOrNull { it.parlament == w.ref }
        val mp = s.inhaber(AmtTyp.MP, l)
        val roh = normiert(s.stand.getValue(l).filterKeys { p -> s.parteien.getValue(p).let { !it.eigene || l in it.zugelassen } }.mapValues { (p, v) ->
            v.coerceAtLeast(1e-4) * exp((s.regionalbonus["$l:$p"] ?: 0.0) + s.normal() * 0.06 + (if (mp?.partei == p) (0.06 + ((reg?.zustimmung ?: 45.0) - 45) / 160) else 0.0))
        }).mapValues { it.value * 100 }
        val direktPartei = roh.entries.filter { it.key != "son" }.maxBy { it.value }.key
        val proz = roh; val dabei = proz.filter { (p, v) -> p != "son" && (v >= 5.0 || (p in MINDERHEIT && l == "SH")) }.keys
        val wb = Waehler.merkmale.getValue(l).wb; val bet = (beteiligung(s, l) - 0.09).coerceIn(0.4, 0.85); val gueltig = (wb * bet * 0.99).toLong()
        val st = proz.mapValues { (it.value / 100 * gueltig).toLong() }
        val sitze = sainteLague(st.filterKeys { it in dabei }.toSortedMap(), pl.groesse).toMutableMap()
        val ich = k?.let { kk ->
            val p = s.spieler.partei ?: ""; val d = Daten.wk(s.szenario.datensatz, kk.wk)
            val lokal = normiert(proz.mapValues { (q, v) -> v * faktorWk(s, q, l, d, false) * (if (q == p) direktbonus(s, kk) else 1.0) * exp(s.normal() * 0.08) }.filterKeys { it != "son" })
            val erst = lokal[p]?.times(100) ?: 0.0; val siegt = kk.direkt && lokal.maxBy { it.value }.key == p; val n = sitze[p] ?: 0
            val direktAnteil = if (p == direktPartei) 0.5 else 0.15; val liste = (n * (1 - direktAnteil * 0.6)).toInt()
            when {
                siegt -> { if (n == 0) { sitze[p] = 1 }; IchErgebnis(true, "direkt", erst.r1(), kk.listenplatz, "Wahlkreis direkt gewonnen (${erst.zahl()} %).") }
                kk.listenplatz in 1..n.coerceAtMost(liste.coerceAtLeast(1)) && n > 0 -> IchErgebnis(true, "liste", erst.r1(), kk.listenplatz, "Über Listenplatz ${kk.listenplatz} eingezogen.")
                else -> IchErgebnis(false, "Liste", erst.r1(), kk.listenplatz, if (n == 0) "Die Partei verfehlt die Fünf-Prozent-Hürde." else "Listenplatz ${kk.listenplatz} reichte bei $n Sitzen nicht aus.")
            }
        }
        val erg = Wahlergebnis(s.neu("e"), w.ref, "${w.titel} ${s.tag.datum.year}", s.tag, st, proz.mapValues { it.value.r2() }, sitze.filterValues { it > 0 }, vor?.prozent.orEmpty(), pl.sitze.toMap(), (bet * 100).r1(), stufen = stufen(s, proz), ich = ich, hinweis = "Vereinfachtes Modell: Regelgröße ohne Überhang- und Ausgleichsmandate, landesweite Fünf-Prozent-Hürde.")
        pl.sitze = erg.sitze.toMutableMap(); pl.gewaehlt = s.tag; pl.aufgeloest = false
        for (p in proz.keys) s.regionalbonus["$l:$p"] = (s.regionalbonus["$l:$p"] ?: 0.0) * 0.8 + s.normal() * 0.03
        setzeTermin(s, w.ref, s.tag.plusJahre(pl.periode).naechsterSonntag())
        mandate(s, AmtTyp.MDL, l, ich?.gewaehlt == true)
        Parlamente.konstituiere(s, w.ref); Regieren.starteBildung(s, w.ref)
        return erg
    }

    private fun europa(s: Spielstand, w: Wahltermin): Wahlergebnis {
        val k = kandidatur(s, w); val vor = s.wahlen.firstOrNull { it.parlament == "EP" }
        val r = normiert(s.stand.getValue("BT").filterKeys { p -> s.parteien.getValue(p).let { !it.eigene || it.zugelassen.isNotEmpty() } }.mapValues { (p, v) -> v.coerceAtLeast(1e-4) * exp(s.normal() * 0.08) * (if (p == "son") 1.9 else 1.0) }).mapValues { it.value * 100 }
        val bet = (0.62 + s.normal() * 0.02); val g = (Waehler.merkmale.values.sumOf { it.wb } * bet).toLong(); val st = r.mapValues { (it.value / 100 * g).toLong() }
        val sitze = sainteLague(st.toSortedMap(), 96)
        val ich = k?.let { val n = sitze[s.spieler.partei] ?: 0; if (it.listenplatz in 1..n) IchErgebnis(true, "liste", 0.0, it.listenplatz, "Über Listenplatz ${it.listenplatz} gewählt.") else IchErgebnis(false, "liste", 0.0, it.listenplatz, "Die Liste reichte bis Platz $n.") }
        s.parlamente.getValue("EP").let { it.sitze = sitze.filterValues { v -> v > 0 }.toMutableMap(); it.gewaehlt = s.tag }
        val erg = Wahlergebnis(s.neu("e"), "EP", "Europawahl ${s.tag.datum.year}", s.tag, st, r.mapValues { it.value.r2() }, sitze.filterValues { it > 0 }, vor?.prozent.orEmpty(), vor?.sitze.orEmpty(), (bet * 100).r1(), stufen = stufen(s, r), ich = ich, hinweis = "96 deutsche Sitze ohne Sperrklausel.")
        setzeTermin(s, "EP", s.tag.plusJahre(5).naechsterSonntag()); mandate(s, AmtTyp.MDEP, "EP", ich?.gewaehlt == true)
        return erg
    }

    private fun kommune(s: Spielstand, w: Wahltermin): Wahlergebnis {
        val pl = s.parlamente.getValue(w.ref); val g = s.gemeinden.getValue(w.ref.removePrefix("KO-")); val k = kandidatur(s, w); val vor = s.wahlen.firstOrNull { it.parlament == w.ref }
        val pr = kommunal(s, g).filterKeys { p -> s.parteien.getValue(p).let { !it.eigene || (it.unterschriften["KO"] ?: 0) >= 100 } }.let { m -> normiert(m).mapValues { it.value * 100 } }
        val bet = 0.55 + s.normal() * 0.03; val st = pr.mapValues { (it.value / 100 * g.ew * 0.78 * bet).toLong() }
        val sitze = sainteLague(st.toSortedMap(), pl.groesse)
        val ich = k?.let {
            val n = sitze[s.spieler.partei] ?: 0; val vorzug = (s.ich.bekannt / 9 + s.ich.netzwerk / 14).toInt(); val platz = (it.listenplatz - vorzug).coerceAtLeast(1)
            if (platz <= n) IchErgebnis(true, "liste", 0.0, it.listenplatz, "Gewählt: ${s.meinePartei?.kurz} erhält $n Sitze, durch Personenstimmen auf Rang $platz.") else IchErgebnis(false, "liste", 0.0, it.listenplatz, "Rang $platz bei $n Sitzen.")
        }
        val erg = Wahlergebnis(s.neu("e"), w.ref, "${w.titel} ${s.tag.datum.year}", s.tag, st, pr.mapValues { it.value.r2() }, sitze.filterValues { it > 0 }, vor?.prozent.orEmpty(), pl.sitze.toMap(), (bet * 100).r1(), stufen = stufen(s, pr), ich = ich, hinweis = "Kommunales Modell ohne Sperrklausel; Personenstimmen wirken über Bekanntheit und Netzwerk.")
        pl.sitze = erg.sitze.toMutableMap(); pl.gewaehlt = s.tag; setzeTermin(s, w.ref, s.tag.plusJahre(5).naechsterSonntag())
        val hatte = s.hat(AmtTyp.GEMEINDERAT)
        if (bezirk(g.land)) s.story.marken["bezirksamt:${g.id}"] = s.tag + 24
        if (ich?.gewaehlt == true && !hatte) Karriere.erhalte(s, AmtTyp.GEMEINDERAT, g.id) else if (ich?.gewaehlt != true && hatte) s.aemter.filter { it.person == ICH && it.typ == AmtTyp.GEMEINDERAT }.forEach { Karriere.verliere(s, it, "Ende der Wahlperiode") }
        return erg
    }

    /** Nach der Bezirkswahl: Wer der tragenden Mehrheit angehört und genügend Rückhalt hat, kann vorgeschlagen werden. */
    fun bezirkstag(s: Spielstand) {
        for (k in s.story.marken.keys.filter { it.startsWith("bezirksamt:") }) { if (s.story.marken.getValue(k) > s.tag) continue; s.story.marken.remove(k); val g = s.gemeinden[k.removePrefix("bezirksamt:")] ?: continue; val pl = s.parlamente["KO-${g.id}"] ?: continue; val mehr = bezirksmehrheit(s, pl)
            if (s.hat(AmtTyp.GEMEINDERAT, g.id) && s.spieler.partei in mehr && s.ich.ansehen > 30 && !s.hat(AmtTyp.BUERGERMEISTER, g.id) && s.aemterVon(ICH).none { it.typ.rang >= 40 }) s.entscheidungen += Entscheidung(s.neu("d"), "bezirksamt", "Bezirksamtsleitung", "Eine Mehrheit aus ${mehr.joinToString(", ") { s.parteien[it]?.kurz ?: it }} sucht eine Leitung für das Bezirksamt. ${if (g.land == "HH") "Die Versammlung schlägt vor, der Senat bestellt." else "Die Bezirksverordnetenversammlung wählt."} Stellst du dich zur Verfügung?", listOf(Option("Bewerben"), Option("Verzichten")), s.tag + 10, true, ref = g.id, vorgabe = 1, seit = s.tag)
            else bezirksleitung(s, g, s.hat(AmtTyp.BUERGERMEISTER, g.id)) }
    }

    private fun buergermeister(s: Spielstand, w: Wahltermin): Wahlergebnis? {
        // Ältere Spielstände enthalten für Bezirke noch einen Direktwahltermin. Er wird durch die Wahl in der Bezirksversammlung ersetzt.
        if (bezirk(s.gemeinden.getValue(w.ref).land)) { s.kandidaturen.filter { it.wahltermin == w.id && it.status in setOf("angemeldet", "aufgestellt") }.forEach { it.status = "zurückgezogen" }; if (s.kampagne?.wahltermin == w.id) { s.meinePartei?.let { it.kasse += s.kampagne!!.budget }; s.kampagne = null }; s.story.marken["bezirksamt:${w.ref}"] = s.tag + 24; return null }
        val g = s.gemeinden.getValue(w.ref); val k = kandidatur(s, w); val amt = s.inhaber(AmtTyp.BUERGERMEISTER, g.id)
        val basis = kommunal(s, g); val kand = LinkedHashMap<String, Double>(); val namen = HashMap<String, String>()
        for ((p, v) in basis.entries.filter { it.key != "son" }.sortedByDescending { it.value }.take(5)) {
            if (k != null && p == s.spieler.partei) continue
            val per = if (amt?.partei == p && amt.id != ICH) amt else Personal.fiktiv(s, p, g.land, 38..62, guete = 52, gemeinde = g.id)
            kand[per.id] = v.pow(0.75) * exp(s.normal() * 0.15 + if (per == amt) 0.35 else 0.0); namen[per.id] = per.name
        }
        if (k != null) { kand[ICH] = (basis[s.spieler.partei] ?: 4.0).coerceAtLeast(3.0).pow(0.75) * direktbonus(s, k.also { it.direkt = true }) * (if (amt?.id == ICH) 1.4 else 1.0) * exp(s.normal() * 0.12 + (s.ich.bekannt - 12) / 70); namen[ICH] = s.spieler.name }
        val pr = normiert(kand).mapValues { it.value * 100 }; val top = pr.entries.sortedByDescending { it.value }
        var sieger = top[0].key; var stich = emptyMap<String, Double>()
        if (top[0].value <= 50 && top.size > 1) {
            val rest = 100 - top[0].value - top[1].value; val anteil = (0.5 + s.normal() * 0.13 + (top[0].value - top[1].value) / 300).coerceIn(0.15, 0.85)
            val a = top[0].value + rest * anteil; stich = mapOf(top[0].key to a.r1(), top[1].key to (100 - a).r1()); sieger = if (a >= 50) top[0].key else top[1].key
        }
        val ich = k?.let { if (sieger == ICH) IchErgebnis(true, "direkt", pr.getValue(ICH).r1(), 0, if (stich.isEmpty()) "Im ersten Wahlgang gewählt." else "In der Stichwahl mit ${stich[ICH]?.zahl()} % gewählt.") else IchErgebnis(false, "direkt", pr.getValue(ICH).r1(), 0, "${pr.getValue(ICH).zahl()} % im ersten Wahlgang.") }
        s.aemter.filter { it.typ == AmtTyp.BUERGERMEISTER && it.ref == g.id }.forEach { if (it.person == ICH && sieger != ICH) Karriere.verliere(s, it, "Abgewählt") else if (it.person != sieger) s.aemter.remove(it) }
        if (!s.hat(AmtTyp.BUERGERMEISTER, g.id, sieger)) if (sieger == ICH) Karriere.erhalte(s, AmtTyp.BUERGERMEISTER, g.id) else s.aemter += Amt(AmtTyp.BUERGERMEISTER, g.id, sieger, s.tag)
        val t = s.tag.plusJahre(5).naechsterSonntag(); s.wahltermine += Wahltermin(s.neu("w"), "BM", g.id, t, w.titel, t - 90); s.wahltermine.sortBy { it.tag }
        return Wahlergebnis(s.neu("e"), "BM-${g.id}", "${w.titel} ${s.tag.datum.year}", s.tag, pr.mapValues { (it.value * g.ew * 0.004).toLong() }, pr.mapValues { it.value.r1() }, emptyMap(), emptyMap(), emptyMap(), (48 + s.normal() * 3).r1(), stufen = stufen(s, pr), ich = ich, stichwahl = stich, personen = namen + kand.keys.associate { "p:$it" to (s.personen[it]?.partei ?: "") }, hinweis = if (stich.isEmpty()) "Absolute Mehrheit im ersten Wahlgang." else "Stichwahl zwei Wochen nach dem ersten Wahlgang; Ergebnis hier zusammengefasst.")
    }

    private fun bundesversammlung(s: Spielstand, w: Wahltermin): Wahlergebnis {
        val bt = s.parlamente.getValue("BT"); val stim = HashMap<String, Int>(); bt.sitze.forEach { (p, n) -> stim.merge(p, n, Int::plus) }
        val ew = Waehler.merkmale.values.sumOf { it.wb }.toDouble()
        for (l in Waehler.laender) { val n = (bt.gesamt * Waehler.merkmale.getValue(l).wb / ew).toInt(); sainteLague(s.parlamente.getValue("LT-$l").sitze.mapValues { it.value.toLong() }.toSortedMap(), n).forEach { (p, x) -> stim.merge(p, x, Int::plus) } }
        val ges = stim.values.sum(); val lager = s.regierungen.getValue("BT").parteien
        val will = s.story.marken["bp_kandidatur"] != null && s.spieler.alter(s.tag) >= 40
        val kand = LinkedHashMap<String, Pair<String, String?>>()
        val gross = stim.entries.filter { it.key != "son" }.sortedByDescending { it.value }
        val haupt = lager.maxByOrNull { stim[it] ?: 0 } ?: gross[0].key
        val amt = s.inhaber(AmtTyp.BUNDESPRAESIDENT)
        val a = if (will && s.spieler.partei == haupt) s.spieler else Personal.fiktiv(s, haupt, s.waehle(Waehler.laender), 55..68, guete = 66)
        kand[a.id] = haupt to a.name
        for (g in gross.filter { it.key != haupt && it.key !in lager }.take(2)) { val x = if (will && s.spieler.partei == g.key) s.spieler else Personal.fiktiv(s, g.key, s.waehle(Waehler.laender), 52..68, guete = 60); kand[x.id] = g.key to x.name }
        var sieger = ""; var stimmen = mapOf<String, Int>(); var gang = 0
        while (sieger.isEmpty()) {
            gang++
            val r = kand.keys.associateWith { 0 }.toMutableMap(); var enth = 0
            for ((p, n) in stim) {
                val best = kand.entries.maxBy { (id, v) -> val pp = s.parteien.getValue(p); val kp = s.parteien.getValue(v.first); val nah = 100 - kp.pos.indices.sumOf { kotlin.math.abs(kp.pos[it] - pp.pos[it]) } / 14.0; nah + (if (v.first == p) 80 else 0) + (if (p in lager && v.first in lager) 45 else 0) + (if (v.first in pp.ausschluss) -120 else 0) + (if (id == ICH) (s.ich.glaub - 50) / 3 + s.ich.bekannt / 8 else 0.0) }
                val nah = best.value.first == p || p in lager
                val e = if (nah) (n * 0.03).toInt() else (n * (0.45 - gang * 0.1)).toInt(); enth += e; r[best.key] = r.getValue(best.key) + n - e
            }
            stimmen = r; val o = r.entries.sortedByDescending { it.value }
            if (gang < 3 && o[0].value > ges / 2 || gang == 3) sieger = o[0].key
        }
        s.aemter.filter { it.typ == AmtTyp.BUNDESPRAESIDENT }.forEach { if (it.person == ICH && sieger != ICH) Karriere.verliere(s, it, "Ende der Amtszeit") else s.aemter.remove(it) }
        if (sieger == ICH) { s.aemter.filter { it.person == ICH && it.typ != AmtTyp.BUNDESPRAESIDENT }.forEach { Karriere.verliere(s, it, "Unvereinbar mit dem Bundespräsidialamt") }; Karriere.erhalte(s, AmtTyp.BUNDESPRAESIDENT, "") } else s.aemter += Amt(AmtTyp.BUNDESPRAESIDENT, "", sieger, s.tag)
        val t = s.tag.plusJahre(5).naechsterSonntag(); s.wahltermine += Wahltermin(s.neu("w"), "BP", "BP", t, "Bundesversammlung", t - 60); s.wahltermine.sortBy { it.tag }; s.story.marken.remove("bp_kandidatur")
        return Wahlergebnis(s.neu("e"), "BP", "Bundesversammlung ${s.tag.datum.year}", s.tag, stimmen.mapValues { it.value.toLong() }, stimmen.mapValues { (it.value * 100.0 / ges).r1() }, stimmen, emptyMap(), emptyMap(), 98.0, ich = if (will && ICH in kand) IchErgebnis(sieger == ICH, "Versammlung", (stimmen[ICH] ?: 0) * 100.0 / ges, 0, "${stimmen[ICH] ?: 0} von $ges Stimmen im $gang. Wahlgang.") else null, personen = kand.mapValues { it.value.second ?: "" } + kand.entries.associate { "p:${it.key}" to it.value.first }, hinweis = "$ges Mitglieder, entschieden im $gang. Wahlgang.")
    }

    // ---------------------------------------------------------------- Kandidatur
    fun kannKandidieren(s: Spielstand, w: Wahltermin): String? {
        val p = s.spieler; val alter = p.alter(w.tag)
        val pa = s.meinePartei
        return when {
            w.erledigt || w.tag <= s.tag -> "Diese Wahl ist vorbei."
            s.kandidaturen.any { it.wahltermin == w.id && it.status !in setOf("abgelehnt", "zurückgezogen") } -> "Du bewirbst dich bereits."
            w.art == "BM" && bezirk(s.gemeinden[w.ref]?.land ?: "") -> "Die Bezirksamtsleitung wird nicht direkt gewählt. Die Bezirksversammlung bestimmt sie nach der Wahl."
            w.tag - s.tag < 45 -> "Die Einreichungsfrist ist abgelaufen."
            alter < 18 -> "Für diese Wahl musst du volljährig sein."
            w.art == "BP" && alter < 40 -> "Für das Bundespräsidialamt gilt ein Mindestalter von 40 Jahren."
            w.art in setOf("BT", "LT", "BP") && s.ich.staatsangehoerigkeit !in setOf("deutsch", "deutsch und weitere") -> "Dafür ist die deutsche Staatsangehörigkeit erforderlich."
            w.art in setOf("KO", "BM", "EP") && s.ich.staatsangehoerigkeit == "andere (Nicht-EU)" -> "Dafür ist die Staatsangehörigkeit eines EU-Landes erforderlich."
            w.art == "LT" && w.ref != "LT-${p.land}" -> "Du musst im Land wohnen, um dort zu kandidieren."
            (w.art == "KO" && w.ref != "KO-${s.ich.gemeinde}") || (w.art == "BM" && w.ref != s.ich.gemeinde) -> "Du musst in der Gemeinde wohnen."
            pa == null && w.art != "BM" -> "Ohne Partei fehlt dir eine Liste. Tritt einer Partei bei oder gründe eine."
            pa != null && s.ich.parteistatus != "mitglied" -> "Deine Mitgliedschaft ist noch nicht bestätigt."
            pa != null && !pa.eigene && s.tag - s.ich.eintritt < (if (w.art == "KO" || w.art == "BM") 30 else 90) -> "Dafür musst du länger Mitglied sein."
            pa?.eigene == true && s.story.marken["partei_anerkannt"] == null -> "Deine Partei hat ihre Unterlagen noch nicht eingereicht."
            pa?.eigene == true && w.art == "LT" && w.ref.drop(3) !in pa.zugelassen -> "In ${landname(w.ref.drop(3))} fehlen noch Unterstützungsunterschriften."
            pa?.eigene == true && w.art == "BT" && pa.zugelassen.isEmpty() -> "Es ist noch keine Landesliste zugelassen."
            pa?.eigene == true && w.art == "EP" && pa.zugelassen.isEmpty() -> "Es ist noch keine Liste zugelassen."
            pa?.eigene == true && w.art == "KO" && (pa.unterschriften["KO"] ?: 0) < 100 -> "Für den Rat brauchst du 100 Unterstützungsunterschriften vor Ort."
            w.art == "BP" && s.ich.bekannt < 45 -> "Für eine Nominierung fehlt dir bundesweite Bekanntheit."
            else -> null
        }
    }

    fun anmelden(s: Spielstand, w: Wahltermin, wk: Int): Kandidatur {
        val entsch = if (w.aufstellung > s.tag + 7) w.aufstellung else s.tag + 10
        val k = Kandidatur(s.neu("k"), w.art, w.ref, w.id, s.tag, entsch, wk = if (wk > 0) wk else s.gemeinden.getValue(s.ich.gemeinde).wk)
        s.kandidaturen.add(0, k)
        s.termine += Termin(s.neu("t"), entsch, 2, "Aufstellungsversammlung: ${w.titel}", "Parteihaus", "aufstellung", pflicht = true, ref = k.id)
        return k
    }

    /** Aufstellungsversammlung: Delegierte entscheiden über Listenplatz und Direktkandidatur. */
    fun aufstellen(s: Spielstand, k: Kandidatur) {
        val w = s.wahltermine.firstOrNull { it.id == k.wahltermin } ?: return
        val pa = s.meinePartei
        if (pa == null) { k.status = "aufgestellt"; k.direkt = true; return }
        val fak = Parteiwesen.rueckhalt(s, ICH, if (w.art == "BT" || w.art == "EP") Ebene.BUND else if (w.art == "LT") Ebene.LAND else Ebene.KOMMUNE).toMutableList()
        if (k.werbung > 0) fak += Faktor("Gespräche vor der Versammlung", k.werbung.coerceAtMost(10))
        val amt = when (w.art) { "BT" -> s.hat(AmtTyp.MDB); "LT" -> s.hat(AmtTyp.MDL); "EP" -> s.hat(AmtTyp.MDEP); "KO" -> s.hat(AmtTyp.GEMEINDERAT); else -> s.hat(AmtTyp.BUERGERMEISTER) }
        if (amt) fak += Faktor("Amtsinhaber/in", 14)
        val kraft = fak.sumOf { it.wert } + s.normal() * 4
        val pl = s.parlamente[w.ref]; val vorSitze = pl?.sitze?.get(pa.id) ?: 0
        val anteil = ((s.stand[if (w.art == "LT") pa.let { w.ref.drop(3) } else if (w.art == "BT") s.spieler.land else "BT"]?.get(pa.id)) ?: 1.0) / 100
        val erwartet = when (w.art) { "BT" -> anteil * s.wahlrecht.sitze * Waehler.merkmale.getValue(s.spieler.land).wb / Waehler.merkmale.values.sumOf { it.wb }; "EP" -> anteil * 96; "KO" -> maxOf(vorSitze.toDouble(), anteil * (pl?.groesse ?: 40)); else -> anteil * (pl?.groesse ?: 100) }.coerceAtLeast(1.0)
        val pool = (erwartet * 2.4 + 6); val mitte = when (w.art) { "KO" -> 26.0; "LT" -> 48.0; "EP" -> 53.0; else -> 54.0 } * (if (pa.eigene) 0.55 else 1.0) * s.szenario.schwierigkeit.ki
        val z = (kraft - mitte) / 11; val oben = 1 / (1 + exp(1.7 * z))
        k.listenplatz = if (s.hat(AmtTyp.PARTEIVORSITZ)) 1 else (1 + oben * pool).toInt().coerceAtLeast(1)
        val gegner = (1..2).map { Personal.fiktiv(s, pa.id, s.spieler.land, 30..60, guete = when (w.art) { "KO" -> 38; "LT" -> 46; else -> 50 }) }
        if (w.art == "BM" || w.art == "BP") {
            val erg = Parteiwesen.abstimmung(s, listOf(ICH to kraft) + gegner.map { it.id to mitte + 4 + s.normal() * 6 })
            if (erg.first().first == ICH) { k.status = "aufgestellt"; k.direkt = true; if (w.art == "BP") s.story.marken["bp_kandidatur"] = s.tag } else k.status = "abgelehnt"
            s.chronik.add(0, Chronik(s.tag, "Partei", if (k.status == "aufgestellt") "Nominiert: ${w.titel}" else "Nicht nominiert: ${w.titel}", erg.joinToString(", ") { "${s.personen[it.first]?.name}: ${it.second.zahl()} %" }, fak)); Medien.partei(s, s.chronik[0].titel, s.chronik[0].text); return
        }
        if (w.art == "BT" || w.art == "LT") {
            val erg = Parteiwesen.abstimmung(s, listOf(ICH to kraft) + gegner.map { it.id to mitte + (if (w.art == "BT") 7 else 3) + s.normal() * 7 })
            k.direkt = erg.first().first == ICH; if (!k.direkt) gegner.forEach { k.gegner += it.id }
        }
        k.status = "aufgestellt"
        val aussicht = if (k.listenplatz <= erwartet * 0.7) "aussichtsreich" else if (k.listenplatz <= erwartet * 1.15) "auf der Kippe" else "wenig aussichtsreich"
        s.chronik.add(0, Chronik(s.tag, "Partei", "Listenplatz ${k.listenplatz} · ${w.titel}", "Der Platz gilt als $aussicht." + (if (k.direkt) " Außerdem trittst du als Direktkandidat/in im Wahlkreis ${Inhalt.wkNachNr[k.wk]?.name} an." else if (w.art == "BT" || w.art == "LT") " Die Direktkandidatur ging an ${s.personen[k.gegner.firstOrNull()]?.name}." else ""), fak))
        if (s.kampagne == null) s.kampagne = Kampagne(w.id)
        Kontakte.nachrichtVon(s, Parteiwesen.ansprechpartner(s), "Die Aufstellung ist durch: Listenplatz ${k.listenplatz}${if (k.direkt) " und Direktkandidatur" else ""}. Lass uns den Wahlkampf planen.")
    }
}
