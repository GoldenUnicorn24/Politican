package de.politican.sim

import kotlin.math.abs

/** Regierungsbildung, Kabinett, Koalitionsvertrauen, Vertrauensfrage und Misstrauensvotum. */
object Regieren {
    fun abstand(s: Spielstand, a: String, b: String): Double { val x = s.parteien.getValue(a).pos; val y = s.parteien.getValue(b).pos; return x.indices.sumOf { abs(x[it] - y[it]) } / 14.0 }
    fun vereinbar(s: Spielstand, ps: List<String>) = ps.all { a -> ps.all { b -> a == b || b !in s.parteien.getValue(a).ausschluss } }
    private fun kern(p: Collection<String>): List<String> { val r = p.toMutableList(); if ("cdu" in r && "csu" !in r) Unit; return r }

    /** Blöcke, die nur gemeinsam koalieren (Fraktionsgemeinschaft CDU/CSU im Bund). */
    fun bloecke(s: Spielstand, pl: Parlament): Map<List<String>, Int> = pl.sitze.filter { it.key != "son" && it.value > 0 }.keys.groupBy { if (pl.id == "BT") s.fraktion(it) else it }.values.associateWith { b -> b.sumOf { pl.sitze.getValue(it) } }

    fun koalitionen(s: Spielstand, pl: Parlament, minderheit: Boolean = false): List<Pair<List<String>, Double>> {
        val b = bloecke(s, pl).entries.sortedByDescending { it.value }; val r = ArrayList<Pair<List<String>, Double>>(); val n = b.size.coerceAtMost(9)
        for (m in 1 until (1 shl n)) {
            if (Integer.bitCount(m) > 4) continue
            val teil = (0 until n).filter { m shr it and 1 == 1 }.map { b[it] }; val sitze = teil.sumOf { it.value }
            if (sitze < pl.mehrheit && !(minderheit && sitze > pl.gesamt * 0.33)) continue
            if (sitze >= pl.mehrheit && teil.size > 1 && teil.any { sitze - it.value >= pl.mehrheit }) continue
            val ps = teil.flatMap { it.key }.sortedByDescending { pl.sitze.getValue(it) }; if (!vereinbar(s, ps)) continue
            var d = 0.0; var c = 0; for (i in ps.indices) for (j in 0 until i) { d += abstand(s, ps[i], ps[j]); c++ }
            r += ps to (if (c == 0) 0.0 else d / c) + (teil.size - 1) * 5.0 + (if (b[0] in teil) 0.0 else 9.0) + (if (sitze < pl.mehrheit) 25.0 else 0.0)
        }
        return r.sortedBy { it.second }
    }

    fun starteBildung(s: Spielstand, id: String) {
        val pl = s.parlamente.getValue(id); s.regierungen[id]?.geschaeftsfuehrend = true
        s.bildungen.removeAll { it.parlament == id }
        val gr = bloecke(s, pl).entries.maxByOrNull { it.value }?.key ?: return
        val fuehrung = gr.maxBy { pl.sitze.getValue(it) }
        val b = Regierungsbildung(id, s.tag, "sondierung", fuehrung, mutableListOf(), naechste = s.tag + 6); s.bildungen += b
        b.verlauf += "${s.tag.kurz()}: ${s.parteien[fuehrung]?.kurz} hat als stärkste Kraft den ersten Zugriff."
        pruefeSpieler(s, b)
    }

    private fun spielerfuehrt(s: Spielstand, b: Regierungsbildung) = s.spieler.partei == b.fuehrung && s.darf(Recht.KOALITION, b.parlament)
    private fun pruefeSpieler(s: Spielstand, b: Regierungsbildung) {
        b.ich = spielerfuehrt(s, b); if (!b.ich) return
        s.entscheidungen.removeAll { it.art == "koalition" && it.ref == b.parlament }
        s.entscheidungen += Entscheidung(s.neu("d"), "koalition", "Regierungsbildung: ${s.parlamente[b.parlament]?.name}", "Deine Partei führt die Gespräche. Wähle Partner, verhandle Themen und Ressorts und lege den Vertrag vor.", listOf(Option("Verhandlungen öffnen"), Option("In die Opposition gehen")), s.tag + 28, true, ref = b.parlament, vorgabe = 1, seit = s.tag)
        b.naechste = s.tag + 40
    }

    /** Zentrale Streitpunkte: Felder mit dem größten Abstand zwischen den Beteiligten. */
    fun streitpunkte(s: Spielstand, ps: List<String>): List<Int> = (0 until FELDER).sortedByDescending { f -> val x = ps.map { s.parteien.getValue(it).pos[f] }; (x.max() - x.min()) + x.sumOf { abs(it) } / 12 }.take(6)

    fun setzePartner(s: Spielstand, b: Regierungsbildung, partner: List<String>) {
        b.partner = partner.toMutableList(); b.punkte.clear(); val alle = listOf(b.fuehrung) + partner
        if (partner.isNotEmpty()) streitpunkte(s, alle).forEach { b.punkte += Verhandlungspunkt(it, 1) }
        verteileRessorts(s, b)
    }
    private fun verteileRessorts(s: Spielstand, b: Regierungsbildung) {
        val pl = s.parlamente.getValue(b.parlament); val alle = listOf(b.fuehrung) + b.partner; b.ressorts.clear()
        val keys = if (b.parlament == "BT") s.bundesressorts.keys.toList() else LANDESRESSORTS.keys.toList()
        val quoten = Wahlen.sainteLague(alle.associateWith { (pl.sitze[it] ?: 1).toLong() }, keys.size).toMutableMap()
        val wunsch = alle.associateWith { p -> val pos = s.parteien.getValue(p).pos; keys.sortedByDescending { r -> neigung(pos, r) } }
        val frei = keys.toMutableSet(); if (b.parlament == "BT") { b.ressorts["kanzleramt"] = b.fuehrung; frei -= "kanzleramt"; quoten.merge(b.fuehrung, -1, Int::plus) }
        while (frei.isNotEmpty()) { var gezogen = false; for (p in alle.sortedBy { if (it == b.fuehrung) 1 else 0 }) if ((quoten[p] ?: 0) > 0) { wunsch.getValue(p).firstOrNull { it in frei }?.let { b.ressorts[it] = p; frei -= it; quoten.merge(p, -1, Int::plus); gezogen = true } }; if (!gezogen) { frei.toList().forEach { b.ressorts[it] = b.fuehrung }; frei.clear() } }
    }
    private fun neigung(pos: IntArray, r: String): Int = when (r) { "finanzen" -> 60 + pos[Feld.STEUERN.ordinal] / 3; "wirtschaft" -> 45 + pos[0] / 3; "inneres" -> 40 + pos[6] / 2; "arbeit", "soziales" -> 42 - pos[1] / 2; "umwelt" -> 20 - pos[10] / 2; "verteidigung" -> 35 + pos[9] / 3; "aussen" -> 50 - pos[8] / 5; "justiz" -> 30 - pos[11] / 3; "familie" -> 22 - pos[11] / 4; "verkehr" -> 38 + pos[13] / 5; "gesundheit" -> 34 - pos[1] / 5; "bildung" -> 33 - pos[4] / 5; "landwirtschaft" -> 24 + pos[10] / 3; "bauen" -> 28 - pos[0] / 5; "entwicklung" -> 16 - pos[8] / 4; "digital" -> 24 + pos[7] / 4; else -> 25 }

    /** Zufriedenheit eines Partners mit dem Verhandlungsstand, als Faktoren. */
    fun zufriedenheit(s: Spielstand, b: Regierungsbildung, p: String): List<Faktor> {
        val pl = s.parlamente.getValue(b.parlament); val f = mutableListOf(Faktor("Programmnähe", ((42 - abstand(s, b.fuehrung, p)) * 0.55).toInt()))
        var th = 0; for (x in b.punkte) { val diff = abs(s.parteien.getValue(p).pos[x.feld] - s.parteien.getValue(b.fuehrung).pos[x.feld]); th += when (x.haltung) { 0 -> diff / 9; 1 -> -diff / 26; else -> -diff / 8 } }
        f += Faktor("Inhaltliche Einigung", th)
        val alle = listOf(b.fuehrung) + b.partner; val ges = alle.sumOf { pl.sitze[it] ?: 0 }.coerceAtLeast(1)
        val soll = (pl.sitze[p] ?: 0).toDouble() / ges * b.ressorts.size; val ist = b.ressorts.values.count { it == p }
        f += Faktor("Ressortverteilung", ((ist - soll) * 5.5).toInt().coerceIn(-26, 24)); if (b.ressorts["finanzen"] == p) f += Faktor("Finanzressort", 5); if (b.ressorts["aussen"] == p) f += Faktor("Auswärtiges Amt", 3)
        val spitze = s.inhaber(if (b.parlament == "BT") AmtTyp.PARTEIVORSITZ else AmtTyp.LANDESVORSITZ, if (b.parlament == "BT") p else "$p:${b.parlament.drop(3)}")
        if (b.ich) { f += Faktor("Beziehung zur Parteispitze", (((spitze?.beziehung?.vertrauen ?: 38) - 38) * 0.25).toInt()); f += Faktor("Verhandlungsgeschick", ((s.spieler.attr[Attr.VERHANDLUNG.ordinal] - 48) * 0.18).toInt()) }
        f += Faktor("Regierungswille", 14 - (s.parteien.getValue(p).dyn * 6).toInt())
        return f.filter { it.wert != 0 }
    }
    /** Zustimmung der eigenen Basis zum Vertrag in Prozent. */
    fun basisZustimmung(s: Spielstand, b: Regierungsbildung): Int { var x = 78.0; for (v in b.punkte) { val ps = b.partner.maxOfOrNull { abs(s.parteien.getValue(it).pos[v.feld] - s.parteien.getValue(b.fuehrung).pos[v.feld]) } ?: 0; x += when (v.haltung) { 0 -> -ps / 9.0; 1 -> -ps / 40.0; else -> ps / 22.0 } }
        val soll = b.ressorts.size * (s.parlamente.getValue(b.parlament).sitze[b.fuehrung] ?: 1).toDouble() / (listOf(b.fuehrung) + b.partner).sumOf { s.parlamente.getValue(b.parlament).sitze[it] ?: 0 }.coerceAtLeast(1); x += (b.ressorts.values.count { it == b.fuehrung } - soll) * 2.5; if (b.ich) x += (s.ich.ansehen - 50) * 0.16; return x.toInt().coerceIn(12, 98) }

    /** Vertrag vorlegen: Partner und eigene Basis entscheiden. */
    fun vorlegen(s: Spielstand, b: Regierungsbildung): Pair<Boolean, String> {
        val pl = s.parlamente.getValue(b.parlament); val alle = listOf(b.fuehrung) + b.partner; b.runde++
        if (!vereinbar(s, alle)) return false to "Mindestens eine Partei hat eine Zusammenarbeit per Beschluss ausgeschlossen."
        for (p in b.partner) { val z = zufriedenheit(s, b, p).sumOf { it.wert }; b.zufrieden[p] = z; if (z < 12 + s.szenario.schwierigkeit.ki * 3) { b.verlauf += "${s.tag.kurz()}: ${s.parteien[p]?.kurz} lehnt das Angebot ab."; if (b.runde >= 5) { b.gescheitert += b.partner.sorted().joinToString("+"); b.partner.clear(); b.punkte.clear(); b.runde = 0; return false to "${s.parteien[p]?.kurz} bricht die Gespräche ab. Du brauchst andere Partner." }; return false to "${s.parteien[p]?.kurz} ist noch nicht überzeugt. Bewege dich bei Themen oder Ressorts." } }
        val basis = basisZustimmung(s, b); if (basis + s.normal() * 4 < 50) { b.verlauf += "${s.tag.kurz()}: Eigene Basis lehnt den Vertrag ab ($basis %)."; s.ich.ansehen = (s.ich.ansehen - 4).coerceAtLeast(0.0); return false to "Der Parteitag lehnt den Vertrag mit $basis % Zustimmung ab. Er enthält zu viele Zugeständnisse." }
        b.phase = "wahl"; b.naechste = s.tag + 6; b.kandidat = kandidat(s, b); s.entscheidungen.removeAll { it.art == "koalition" && it.ref == b.parlament }
        b.verlauf += "${s.tag.kurz()}: Vertrag angenommen, eigene Zustimmung $basis %."
        val sum = alle.sumOf { pl.sitze[it] ?: 0 }
        return true to "Der Vertrag steht. Am ${b.naechste.kurz()} wählt das Parlament die Regierungsspitze ($sum von ${pl.gesamt} Sitzen)."
    }

    /** Wer das Bundeskanzleramt führt oder dafür zur Wahl steht, wird nicht nebenbei ins Land gewählt und verliert dadurch das Kanzleramt. */
    private fun kanzleramtHatVorrang(s: Spielstand) = s.hat(AmtTyp.KANZLER) || s.bildungen.any { it.parlament == "BT" && it.phase == "wahl" && it.kandidat == ICH }
    internal fun kandidat(s: Spielstand, b: Regierungsbildung): String {
        if (b.parlament == "BT") {
            if (s.spieler.partei == b.fuehrung && (s.ich.kanzlerkandidat || s.hat(AmtTyp.PARTEIVORSITZ, b.fuehrung))) return ICH
            val k = s.kanzler(); if (k != null && k.partei == b.fuehrung && k.alter(s.tag) < 72 && k.id != ICH) return k.id
            val v = s.aemter.filter { it.typ == AmtTyp.PARTEIVORSITZ && it.ref == b.fuehrung && it.person != ICH }.mapNotNull { s.personen[it.person] }.filter { it.aktiv }
            return (v.maxByOrNull { it.bekannt + it.attr[Attr.FUEHRUNG.ordinal] } ?: Personal.fiktiv(s, b.fuehrung, "BE", guete = 62)).id
        }
        val l = b.parlament.drop(3); val m = s.inhaber(AmtTyp.MP, l); if (m != null && m.partei == b.fuehrung && m.alter(s.tag) < 70) return m.id
        if (s.spieler.partei == b.fuehrung && s.hat(AmtTyp.LANDESVORSITZ, "${b.fuehrung}:$l") && !kanzleramtHatVorrang(s)) return ICH
        return (s.inhaber(AmtTyp.LANDESVORSITZ, "${b.fuehrung}:$l")?.takeIf { it.id != ICH && it.aktiv } ?: Personal.fiktiv(s, b.fuehrung, l, guete = 58)).id
    }

    /** Vakanz im Kanzleramt: Eine Person aus dem Kabinett führt die Geschäfte, bis eine neue Mehrheit steht. */
    private fun vakanz(s: Spielstand) {
        if (s.kanzler() != null) return
        s.aemter.removeAll { it.typ == AmtTyp.KANZLER }
        val r = s.regierungen.getValue("BT"); val fuehrend = r.parteien.firstOrNull() ?: s.parlamente.getValue("BT").sitze.maxBy { it.value }.key
        val n = s.inhaber(AmtTyp.VIZEKANZLER)?.takeIf { it.id != ICH } ?: s.aemter.filter { it.typ == AmtTyp.MINISTER && it.person != ICH }.mapNotNull { s.personen[it.person] }.maxByOrNull { it.bekannt } ?: Personal.fiktiv(s, fuehrend, "BE", guete = 60)
        s.aemter.removeAll { it.person == n.id && it.typ in setOf(AmtTyp.MINISTER, AmtTyp.VIZEKANZLER) }; s.aemter += Amt(AmtTyp.KANZLER, "", n.id, s.tag); r.geschaeftsfuehrend = true; kabinettFuellen(s)
        Medien.bericht(s, "Bund", "${n.name} führt die Geschäfte des Bundeskanzleramts", "Bis zur Wahl einer Nachfolge bleibt die Regierung geschäftsführend im Amt.", 4, "kanzleramt")
        if (!s.parlamente.getValue("BT").aufgeloest && s.bildungen.none { it.parlament == "BT" }) starteBildung(s, "BT")
    }

    fun tick(s: Spielstand) {
        vakanz(s)
        for (b in s.bildungen.toList()) {
            if (s.tag < b.naechste) continue
            val pl = s.parlamente.getValue(b.parlament)
            when (b.phase) {
                "sondierung" -> {
                    if (b.ich && spielerfuehrt(s, b)) { b.ich = false }
                    val opt = koalitionen(s, pl, minderheit = b.gescheitert.size >= 3).filter { k -> k.first.sorted().joinToString("+") !in b.gescheitert }
                    val w = opt.firstOrNull { b.fuehrung in it.first } ?: opt.firstOrNull()
                    if (w == null) { if (b.gescheitert.size > 6 || opt.isEmpty()) sackgasse(s, b) else b.naechste = s.tag + 10; continue }
                    b.fuehrung = w.first.first(); b.partner = w.first.drop(1).toMutableList(); setzePartner(s, b, b.partner); b.phase = "verhandlung"; b.naechste = s.tag + if (b.parlament == "BT") s.zwischen(22, 48) else s.zwischen(14, 34)
                    b.verlauf += "${s.tag.kurz()}: ${w.first.joinToString(", ") { s.parteien[it]?.kurz ?: it }} nehmen Verhandlungen auf."
                    if (b.partner.contains(s.spieler.partei) && s.darf(Recht.KOALITION, b.parlament)) s.entscheidungen += Entscheidung(s.neu("d"), "koalitionspartner", "Einladung zu Koalitionsgesprächen", "${s.parteien[b.fuehrung]?.name} lädt deine Partei zu Verhandlungen ein. Schwerpunkte: ${b.punkte.take(3).joinToString { Feld.entries[it.feld].titel }}.", listOf(Option("Verhandeln, eigene Themen betonen"), Option("Verhandeln, Ressorts betonen"), Option("Absagen")), s.tag + 9, true, ref = b.parlament, vorgabe = 2, seit = s.tag)
                    else if (b.parlament == "BT") Medien.bericht(s, "Bund", "Koalitionsgespräche beginnen", "${w.first.joinToString(", ") { s.parteien[it]?.kurz ?: it }} verhandeln über eine gemeinsame Regierung.", 3, "kanzleramt")
                }
                "verhandlung" -> {
                    val d = if (b.partner.isEmpty()) 0.0 else b.partner.maxOf { abstand(s, b.fuehrung, it) }; val p = 0.1 + (d - 25).coerceAtLeast(0.0) / 130 * s.szenario.schwierigkeit.ki
                    if (s.chance(p)) { b.gescheitert += (listOf(b.fuehrung) + b.partner).sorted().joinToString("+"); b.verlauf += "${s.tag.kurz()}: Verhandlungen gescheitert."; b.phase = "sondierung"; b.naechste = s.tag + 7; if (b.parlament == "BT") Medien.bericht(s, "Bund", "Koalitionsverhandlungen gescheitert", "Die Beteiligten konnten sich nicht auf einen Vertrag einigen. Nun beginnen neue Sondierungen.", 3, "bundestag") }
                    else { b.phase = "wahl"; b.kandidat = kandidat(s, b); b.naechste = s.tag + 7; b.verlauf += "${s.tag.kurz()}: Koalitionsvertrag vereinbart und von den Parteigremien bestätigt." }
                }
                "wahl" -> wahl(s, b, pl)
            }
        }
    }

    private fun wahl(s: Spielstand, b: Regierungsbildung, pl: Parlament) {
        val alle = listOf(b.fuehrung) + b.partner; b.wahlgang++; if (s.personen[b.kandidat]?.aktiv != true || b.kandidat == ICH && b.parlament != "BT" && kanzleramtHatVorrang(s)) b.kandidat = kandidat(s, b)
        val basis = alle.sumOf { p -> val n = pl.sitze[p] ?: 0; n - (n * (1 - (s.parteien[p]?.geschlossen ?: 60) / 100.0) * 0.07 * (1 + s.normal() * 0.5).coerceAtLeast(0.0)).toInt() }
        val koal = alle.sumOf { pl.sitze[it] ?: 0 }; val ok = basis >= pl.mehrheit || (b.wahlgang >= 3)
        if (!ok) { b.verlauf += "${s.tag.kurz()}: $basis Stimmen im $b.wahlgang. Wahlgang, nötig sind ${pl.mehrheit}.".replace("$b.wahlgang", "${b.wahlgang}"); b.naechste = s.tag + if (b.wahlgang == 1) 3 else 9; if (b.parlament == "BT") Medien.bericht(s, "Bund", "Keine Mehrheit im ${b.wahlgang}. Wahlgang", "Für die Kanzlerwahl fehlten ${pl.mehrheit - basis} Stimmen.", 3, "plenarsaal"); return }
        val alt = s.regierungen[b.parlament]; val neu = Regierung(b.parlament, alle.toMutableList(), s.tag, alle.associateWith { 66 + s.zufall(12) }.toMutableMap(), 50.0 + s.normal() * 3, vertragsname = "Koalitionsvertrag ${s.tag.datum.year}")
        for (x in b.punkte) { val fpos = s.parteien.getValue(b.fuehrung).pos[x.feld]; val ppos = b.partner.map { s.parteien.getValue(it).pos[x.feld] }.average().toInt(); val l = when (x.haltung) { 0 -> ppos; 1 -> (fpos + ppos) / 2; else -> fpos }; neu.ziele += Koalitionsziel(x.feld, l, Feld.entries[x.feld].let { "${it.titel}: ${if (l < -8) it.links else if (l > 8) it.rechts else "ausgewogener Kurs"}" }) }
        if (b.partner.isEmpty()) s.parteien.getValue(b.fuehrung).prioritaeten.ifEmpty { listOf(0, 1, 3) }.take(4).forEach { f -> neu.ziele += Koalitionsziel(f, s.parteien.getValue(b.fuehrung).pos[f], Feld.entries[f].titel) }
        s.regierungen[b.parlament] = neu; s.bildungen.remove(b); s.entscheidungen.removeAll { it.art in setOf("koalition", "koalitionspartner") && it.ref == b.parlament }
        if (b.parlament == "BT") {
            s.aemter.filter { it.typ in setOf(AmtTyp.KANZLER, AmtTyp.VIZEKANZLER, AmtTyp.MINISTER, AmtTyp.STAATSSEKRETAER) }.forEach { a -> if (a.person == ICH && !(a.typ == AmtTyp.KANZLER && b.kandidat == ICH)) Karriere.verliere(s, a, "Neue Bundesregierung") else if (a.person != ICH) s.aemter.remove(a) }
            if (b.kandidat == ICH) Karriere.erhalte(s, AmtTyp.KANZLER, "") else s.aemter += Amt(AmtTyp.KANZLER, "", b.kandidat, s.tag)
            s.ich.kanzlerkandidat = false; kabinettFuellen(s, b.ressorts)
            Medien.bericht(s, "Bund", "${s.personen[b.kandidat]?.name} zum Bundeskanzleramt gewählt", "Der Bundestag wählte mit $basis Stimmen. Die Regierung bilden ${alle.joinToString(", ") { s.parteien[it]?.kurz ?: it }} (${koal} von ${pl.gesamt} Sitzen).", 5, "kanzleramt")
            angebot(s, neu)
        } else {
            val l = b.parlament.drop(3)
            s.aemter.filter { (it.typ == AmtTyp.MP && it.ref == l) || (it.typ == AmtTyp.LANDESMINISTER && it.ref.startsWith("$l:")) }.forEach { a -> if (a.person == ICH && !(a.typ == AmtTyp.MP && b.kandidat == ICH)) Karriere.verliere(s, a, "Neue Landesregierung") else if (a.person != ICH) s.aemter.remove(a) }
            if (b.kandidat == ICH) Karriere.erhalte(s, AmtTyp.MP, l) else if (s.inhaber(AmtTyp.MP, l) == null) s.aemter += Amt(AmtTyp.MP, l, b.kandidat, s.tag)
            for ((r, p) in b.ressorts) { val x = s.personen.values.filter { it.partei == p && it.land == l && it.id != ICH && it.aktiv && !it.real && s.aemterVon(it.id).none { a -> a.typ.art == "regierung" } }.maxByOrNull { it.attr[Attr.FACHWISSEN.ordinal] + s.zufall(25) } ?: Personal.fiktiv(s, p, l, guete = 52); s.aemter += Amt(AmtTyp.LANDESMINISTER, "$l:$r", x.id, s.tag) }
            Medien.bericht(s, landname(l), "Neue Regierung in ${landname(l)}", "${alle.joinToString(", ") { s.parteien[it]?.kurz ?: it }} regieren künftig. An der Spitze steht ${s.personen[b.kandidat]?.name}.", if (l == s.spieler.land) 4 else 2, "landtag_$l", Ebene.LAND)
            if (l == s.spieler.land && s.spieler.partei in alle && b.kandidat != ICH && s.ich.ansehen + s.ich.bekannt > 76 && (s.aemterVon(ICH).any { it.typ == AmtTyp.MDL && s.tag - it.seit > 600 } || s.hat(AmtTyp.LANDESVORSTAND) || s.hat(AmtTyp.LANDESVORSITZ)) && !s.hat(AmtTyp.MDB) && s.rangstufe() < 5) {
                val r = b.ressorts.entries.filter { it.value == s.spieler.partei }.map { it.key }.ifEmpty { null }?.let { rs -> rs.maxByOrNull { x -> (s.ich.fachgebiete.entries.sumOf { (f, w) -> if (feldRessort(f) == x) w else 0 }) + s.zufall(10) } }
                if (r != null) s.entscheidungen += Entscheidung(s.neu("d"), "landesminister", "Angebot: Landesregierung", "Du sollst das Ressort ${LANDESRESSORTS[r]} in ${landname(l)} übernehmen.", listOf(Option("Annehmen"), Option("Ablehnen")), s.tag + 6, true, ref = "$l:$r", vorgabe = 1, seit = s.tag)
            }
        }
        for (p in alle) Waehler.impuls(s, p, 0.03, "Regierungsbildung", if (b.parlament == "BT") null else b.parlament.drop(3)); Waehler.aktualisiere(s)
    }
    fun feldRessort(f: Int) = when (Feld.entries[f]) { Feld.WIRTSCHAFT -> "wirtschaft"; Feld.SOZIALES -> "arbeit"; Feld.STEUERN -> "finanzen"; Feld.ENERGIE -> "wirtschaft"; Feld.BILDUNG -> "bildung"; Feld.MIGRATION, Feld.SICHERHEIT -> "inneres"; Feld.DIGITALES, Feld.INFRASTRUKTUR -> "verkehr"; Feld.EUROPA -> "aussen"; Feld.VERTEIDIGUNG -> "verteidigung"; Feld.UMWELT -> "umwelt"; Feld.BUERGERRECHTE -> "justiz"; Feld.FOEDERALISMUS -> "bauen" }

    private fun angebot(s: Spielstand, r: Regierung) {
        val p = s.spieler.partei ?: return; if (p !in r.parteien || s.hat(AmtTyp.KANZLER) || !(s.hat(AmtTyp.MDB) || s.hat(AmtTyp.PARTEIVORSITZ) || s.hat(AmtTyp.LANDESVORSITZ) || s.hat(AmtTyp.MP))) return
        val wert = s.ich.ansehen * 0.5 + s.ich.bekannt * 0.35 + s.spieler.attr[Attr.FACHWISSEN.ordinal] * 0.25 + (if (s.hat(AmtTyp.PARTEIVORSITZ)) 45 else 0) - (if (s.aemterVon(ICH).any { it.typ.rang >= 40 && s.tag - it.seit > 700 }) 0 else 14) + (if (s.hat(AmtTyp.FRAKTIONSVORSTAND) || s.hat(AmtTyp.SPRECHER) || s.hat(AmtTyp.AUSSCHUSSVORSITZ)) 9 else 0)
        val res = s.bundesressorts.keys.filter { x -> s.inhaber(AmtTyp.MINISTER, x)?.partei == p }
        if (res.isEmpty()) return
        val best = res.maxBy { x -> s.ich.fachgebiete.entries.sumOf { (f, w) -> if (feldRessort(f) == x) w else 0 } + s.zufall(8) }
        if (wert > 78 * s.szenario.schwierigkeit.ki) s.entscheidungen += Entscheidung(s.neu("d"), "minister", "Angebot: Bundesministerium", "Du sollst das Ressort ${s.bundesressorts[best]} übernehmen. Damit wächst deine Verantwortung, freie Abende werden selten.", listOf(Option("Annehmen"), Option("Ablehnen")), s.tag + 5, true, ref = best, vorgabe = 1, seit = s.tag)
        else if (wert > 50 && s.hat(AmtTyp.MDB)) s.entscheidungen += Entscheidung(s.neu("d"), "staatssekretaer", "Angebot: Parlamentarische Staatssekretärin / Staatssekretär", "Du könntest das Ressort ${s.bundesressorts[best]} als Parlamentarische/r Staatssekretär/in unterstützen.", listOf(Option("Annehmen"), Option("Ablehnen")), s.tag + 5, true, ref = best, vorgabe = 1, seit = s.tag)
    }

    fun kabinettFuellen(s: Spielstand, ressorts: Map<String, String> = emptyMap()) {
        val r = s.regierungen.getValue("BT"); val pl = s.parlamente.getValue("BT")
        val vert = ressorts.ifEmpty { val b = Regierungsbildung("BT", s.tag, "", r.parteien[0], r.parteien.drop(1).toMutableList()); setzePartner(s, b, r.parteien.drop(1)); b.ressorts }
        for ((x, p) in vert) if (s.inhaber(AmtTyp.MINISTER, x) == null) ernenne(s, x, besterMinister(s, x, p).id, still = true)
        if (r.parteien.size > 1 && s.aemter.none { it.typ == AmtTyp.VIZEKANZLER }) { val p2 = r.parteien.filter { s.fraktion(it) != s.fraktion(r.parteien[0]) }.maxByOrNull { pl.sitze[it] ?: 0 } ?: r.parteien[1]; s.aemter.filter { it.typ == AmtTyp.MINISTER && s.personen[it.person]?.partei == p2 && it.person != ICH }.maxByOrNull { s.personen[it.person]?.bekannt ?: 0 }?.let { s.aemter += Amt(AmtTyp.VIZEKANZLER, "", it.person, s.tag) } }
    }
    fun besterMinister(s: Spielstand, ressort: String, partei: String): Person = kandidaten(s, ressort, partei).firstOrNull() ?: Personal.fiktiv(s, partei, s.waehle(Waehler.laender.filter { Waehler.tritAn(s.parteien.getValue(partei), it) }), 36..62, guete = 56)
    fun kandidaten(s: Spielstand, ressort: String, partei: String): List<Person> = s.personen.values.filter { it.partei == partei && it.id != ICH && it.aktiv && it.alter(s.tag) < 69 && s.aemterVon(it.id).none { a -> a.typ in setOf(AmtTyp.MINISTER, AmtTyp.KANZLER, AmtTyp.MP, AmtTyp.BTPRAESIDENT, AmtTyp.EUKOMMISSION, AmtTyp.BUNDESPRAESIDENT, AmtTyp.FRAKTIONSVORSITZ, AmtTyp.LANDESMINISTER, AmtTyp.BUERGERMEISTER) } }.sortedByDescending { it.attr[Attr.FACHWISSEN.ordinal] + it.attr[Attr.FUEHRUNG.ordinal] * 0.6 + it.bekannt * 0.8 + (it.id.hashCode() + ressort.hashCode()).mod(26) }.take(8)

    fun ernenne(s: Spielstand, ressort: String, id: String, still: Boolean = false) {
        s.aemter.filter { it.typ == AmtTyp.MINISTER && it.ref == ressort }.forEach { if (it.person == ICH) Karriere.verliere(s, it, "Kabinettsumbildung") else s.aemter.remove(it) }
        if (id == ICH) Karriere.erhalte(s, AmtTyp.MINISTER, ressort) else s.aemter += Amt(AmtTyp.MINISTER, ressort, id, s.tag)
        if (!still) Medien.bericht(s, "Bund", "${s.bundesressorts[ressort]}: ${s.personen[id]?.name} übernimmt", "Das Kabinett wird an dieser Stelle neu besetzt.", 3, "bellevue")
    }

    private fun sackgasse(s: Spielstand, b: Regierungsbildung) {
        if (b.parlament == "BT") neuwahl(s, "Keine Mehrheit für eine Regierungsbildung") else { val pl = s.parlamente.getValue(b.parlament); pl.aufgeloest = true; s.bildungen.remove(b); Wahlen.setzeTermin(s, b.parlament, (s.tag + 63).naechsterSonntag()); Medien.bericht(s, landname(pl.land!!), "Neuwahl in ${landname(pl.land)}", "Eine Regierungsbildung ist gescheitert.", 3, "landtag_${pl.land}", Ebene.LAND) }
    }
    fun neuwahl(s: Spielstand, grund: String) {
        val pl = s.parlamente.getValue("BT"); pl.aufgeloest = true; s.regierungen["BT"]?.geschaeftsfuehrend = true; s.bildungen.removeAll { it.parlament == "BT" }
        Wahlen.setzeTermin(s, "BT", (s.tag + 54).naechsterSonntag())
        Medien.bericht(s, "Bund", "Bundestag aufgelöst, Neuwahl am ${pl.naechste.kurz()}", "$grund. Der Bundespräsident hat den Bundestag aufgelöst; binnen 60 Tagen wird neu gewählt (Art. 39, 68 GG).", 5, "bundestag")
    }

    /** Vertrauensfrage nach Art. 68 GG. */
    fun vertrauensfrage(s: Spielstand, absicht: Boolean = false): Pair<Boolean, Abstimmung> {
        val pl = s.parlamente.getValue("BT"); val r = s.regierungen.getValue("BT"); val ja = linkedMapOf<String, Int>(); val nein = linkedMapOf<String, Int>(); val en = linkedMapOf<String, Int>()
        for ((p, n) in pl.sitze) if (p in r.parteien) { val treu = (((r.vertrauen[p] ?: 50) / 100.0) * 0.5 + 0.52 + s.normal() * 0.02).coerceIn(0.0, 1.0); val j = if (absicht) 0 else (n * minOf(1.0, treu)).toInt(); ja[p] = j; en[p] = n - j; nein[p] = 0 } else { ja[p] = 0; nein[p] = n; en[p] = 0 }
        val a = Abstimmung(s.tag, "Bundestag – Vertrauensfrage", ja, nein, en, emptyMap(), pl.mehrheit, ja.values.sum() >= pl.mehrheit)
        if (a.angenommen) { r.parteien.forEach { r.vertrauen.merge(it, 9, Int::plus) }; r.zustimmung += 2; Medien.bericht(s, "Bund", "Bundestag spricht Vertrauen aus", "${ja.values.sum()} Abgeordnete stimmten mit Ja.", 4, "plenarsaal") } else neuwahl(s, "Die Vertrauensfrage fand keine Mehrheit (${ja.values.sum()} von ${pl.mehrheit} nötigen Stimmen)")
        return a.angenommen to a
    }

    /** Konstruktives Misstrauensvotum nach Art. 67 GG: Nur mit gleichzeitiger Wahl einer Nachfolge. */
    fun misstrauensvotum(s: Spielstand, nachfolge: String): Pair<Boolean, String> {
        val pl = s.parlamente.getValue("BT"); val r = s.regierungen.getValue("BT"); val np = s.personen[nachfolge]?.partei ?: return false to "Unbekannte Person."
        var ja = 0; for ((p, n) in pl.sitze) { if (p == "son") continue; val w = if (p == np) 0.99 else if (np in s.parteien.getValue(p).ausschluss) 0.0 else ((62 - abstand(s, p, np)) / 40 - (if (p in r.parteien) (r.vertrauen[p] ?: 50) / 55.0 else 0.0) + s.normal() * 0.05).coerceIn(0.0, 0.98); ja += (n * w).toInt() }
        if (ja < pl.mehrheit) { r.parteien.forEach { r.vertrauen.merge(it, 5, Int::plus) }; Medien.bericht(s, "Bund", "Misstrauensvotum gescheitert", "$ja Stimmen für ${s.personen[nachfolge]?.name}, nötig waren ${pl.mehrheit}.", 4, "plenarsaal"); return false to "$ja von ${pl.mehrheit} nötigen Stimmen. Der Antrag ist gescheitert." }
        val partner = pl.sitze.keys.filter { it != "son" && it != np && np !in s.parteien.getValue(it).ausschluss }.sortedBy { abstand(s, it, np) }; val koal = mutableListOf(np); for (p in partner) { if (koal.sumOf { pl.sitze[it] ?: 0 } >= pl.mehrheit) break; koal += p }
        val b = Regierungsbildung("BT", s.tag, "wahl", np, koal.drop(1).toMutableList(), kandidat = nachfolge, wahlgang = 2); setzePartner(s, b, koal.drop(1)); s.bildungen.removeAll { it.parlament == "BT" }; s.bildungen += b; wahl(s, b, pl)
        return true to "Mit $ja Stimmen wurde ${s.personen[nachfolge]?.name} gewählt."
    }

    fun monat(s: Spielstand) {
        for ((id, r) in s.regierungen) {
            if (r.geplantAb in 1..s.tag) { r.parteien = r.geplant.toMutableList(); r.geplantAb = 0; r.vertrauen.clear(); r.parteien.forEach { r.vertrauen[it] = 68 }; r.seit = s.tag; val l = id.drop(3); s.aemter.filter { it.typ == AmtTyp.LANDESMINISTER && it.ref.startsWith("$l:") && it.person != ICH && s.personen[it.person]?.partei !in r.parteien }.forEach { s.aemter.remove(it) }; Start.landeskabinett(s, r, l); Medien.bericht(s, landname(l), "Neue Koalition in ${landname(l)}", "${r.parteien.joinToString(", ") { s.parteien[it]?.kurz ?: it }} haben die Regierungsarbeit aufgenommen.", 2, "landtag_$l", Ebene.LAND) }
            val w = s.wirtschaft; val bund = id == "BT"
            val leistung = if (bund) (w.wachstum - 1.0) * 3.2 - (w.inflation - 2.2).coerceAtLeast(0.0) * 3.4 - (w.arbeitslosigkeit - 5.6) * 2.6 + (w.ind.values.average() - (w.strukturell["gewohnt"] ?: 51.0)) * 1.3 else ((s.laender[id.drop(3)]?.ind?.values?.average() ?: 50.0) - 51) * 0.9 - ((s.laender[id.drop(3)]?.alq ?: 6.0) - 6) * 0.8 + 3
            val zusammenhalt = if (r.parteien.size > 1) (r.parteien.map { r.vertrauen[it] ?: 60 }.average() - 58) * 0.16 else 2.0; val alter = (s.tag - r.seit) / 365.0; val honey = if (alter < 0.5) 6.0 else -(alter - 2).coerceIn(0.0, 9.0) * 0.9
            val ziel = (46 + leistung + zusammenhalt + honey + (w.vertrauen - 45) * 0.15).coerceIn(12.0, 70.0); r.zustimmung = (r.zustimmung + (ziel - r.zustimmung) * 0.16 + s.normal() * 1.3).coerceIn(6.0, 88.0)
            val druck = (r.zustimmung - 49) / 100 // 49: Mittel im Langlauf. Eine durchschnittliche Regierung gewinnt und verliert nichts.
            for ((i, p) in r.parteien.withIndex()) Waehler.impuls(s, p, druck * (if (i == 0) 0.10 else 0.075) * (if (bund) 1.0 else 0.55), if (druck >= 0) "Regierungsbilanz" else "Unzufriedenheit mit der Regierung", if (bund) null else id.drop(3))
            if (bund) for (p in s.parlamente.getValue("BT").sitze.keys) if (p != "son" && p !in r.parteien && s.parteien[p]?.aktiv == true) Waehler.impuls(s, p, -druck * 0.045 + s.normal() * 0.012, "Rolle in der Opposition")
            if (r.geschaeftsfuehrend || r.parteien.size < 2) continue
            for (p in r.parteien) { val d = r.parteien.filter { it != p }.map { abstand(s, p, it) }.average(); val zielV = 78 - d * 0.72 + (s.parteien.getValue(p).dyn * 16) + (r.zustimmung - 44) * 0.3 - (if (s.spieler.partei == r.parteien[0] && s.hat(AmtTyp.KANZLER)) (50 - s.spieler.attr[Attr.VERHANDLUNG.ordinal]) * 0.15 else 0.0); r.vertrauen[p] = ((r.vertrauen[p] ?: 60) + (zielV - (r.vertrauen[p] ?: 60)) * 0.08 + s.normal() * 2.2).toInt().coerceIn(0, 100) }
            val wack = r.parteien.drop(1).minByOrNull { r.vertrauen[it] ?: 60 } ?: continue; val v = r.vertrauen[wack] ?: 60
            if (v < 17 && s.chance(0.3) && s.parlamente.getValue(id).naechste - s.tag > 200) bruch(s, id, r, wack)
        }
    }
    fun bruch(s: Spielstand, id: String, r: Regierung, partei: String) {
        r.parteien.remove(partei); r.vertrauen.remove(partei); val pl = s.parlamente.getValue(id); val mehr = r.parteien.sumOf { pl.sitze[it] ?: 0 } >= pl.mehrheit
        if (id == "BT") {
            s.aemter.filter { it.typ in setOf(AmtTyp.MINISTER, AmtTyp.VIZEKANZLER, AmtTyp.STAATSSEKRETAER) && s.personen[it.person]?.partei == partei }.forEach { if (it.person == ICH) Karriere.verliere(s, it, "Koalitionsbruch") else s.aemter.remove(it) }; kabinettFuellen(s)
            Medien.bericht(s, "Bund", "${s.parteien[partei]?.kurz} verlässt die Bundesregierung", "Nach langem Streit zieht die Partei ihre Kabinettsmitglieder zurück.", 5, "kanzleramt"); r.zustimmung -= 5
            if (!mehr) { if (s.hat(AmtTyp.KANZLER)) s.entscheidungen += Entscheidung(s.neu("d"), "regierungskrise", "Die Koalition ist zerbrochen", "Ohne ${s.parteien[partei]?.kurz} fehlt dir die Mehrheit. Wie geht es weiter?", listOf(Option("Vertrauensfrage stellen"), Option("Als Minderheitsregierung weiterarbeiten"), Option("Neue Koalition suchen")), s.tag + 8, true, vorgabe = 0, seit = s.tag) else if (s.chance(0.75)) vertrauensfrage(s) else starteBildung(s, "BT") }
        } else { val l = id.drop(3); s.aemter.filter { it.typ == AmtTyp.LANDESMINISTER && it.ref.startsWith("$l:") && s.personen[it.person]?.partei == partei }.forEach { if (it.person == ICH) Karriere.verliere(s, it, "Koalitionsbruch") else s.aemter.remove(it) }; Start.landeskabinett(s, r, l); Medien.bericht(s, landname(l), "Regierungskrise in ${landname(l)}", "${s.parteien[partei]?.kurz} hat die Koalition verlassen.", 3, "landtag_$l", Ebene.LAND); if (!mehr) starteBildung(s, id) }
    }
}
