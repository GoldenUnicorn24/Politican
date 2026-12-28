package de.politican.sim

/** Ereignisse mit Bedingungen, Verzweigungen, Folgeketten und Wiederholungssperre. */
object Story {
    private val VERGLEICH = Regex("([a-zA-Z_:äöü]+)(>=|<=|<|>|=)(.+)")
    /** Zerlegte Bedingungen; die Texte sind fest, die Auswertung hängt nur vom Spielstand ab. */
    private val zerlegt = java.util.concurrent.ConcurrentHashMap<String, List<String>>()
    fun erfuellt(s: Spielstand, b: String): Boolean {
        if (b.startsWith("!")) return !erfuellt(s, b.drop(1))
        val m = zerlegt.getOrPut(b) { VERGLEICH.matchEntire(b)?.groupValues?.drop(1) ?: emptyList() }
        if (m.isNotEmpty()) {
            val (k, op, v) = m
            if (k == "monat") return s.tag.datum.monthValue in v.split("-").let { it[0].toInt()..it.last().toInt() }
            val x: Double = when { k == "rolle" -> s.rangstufe().toDouble(); k.startsWith("ind:") -> s.wirtschaft.ind[k.drop(4)] ?: 50.0; k == "infl" -> s.wirtschaft.inflation; k == "alq" -> s.wirtschaft.arbeitslosigkeit; k == "wachstum" -> s.wirtschaft.wachstum; k == "stress" -> s.ich.stress.toDouble(); k == "bekannt" -> s.ich.bekannt; k == "ansehen" -> s.ich.ansehen; k == "alter" -> s.spieler.alter(s.tag).toDouble(); k == "konto" -> s.ich.konto; k == "spannung" -> s.welt.spannung
                k == "gesundheit" -> s.ich.gesundheit.toDouble(); k == "zustimmung" -> s.regierungen["BT"]?.zustimmung ?: 50.0; k == "saldo" -> s.wirtschaft.haushalt.saldo; k == "wehr" -> s.wehr.bereitschaft; k == "kasse" -> s.meinePartei?.kasse ?: 0.0; k == "mitglieder" -> (s.meinePartei?.mitglieder ?: 0).toDouble(); k == "naehe" -> (s.ich.partnerschaft?.naehe ?: 0).toDouble(); k == "kinder" -> s.ich.kinder.size.toDouble(); k == "energiepreis" -> s.wirtschaft.energiepreis; k == "jahre" -> (s.tag - s.szenario.start) / 365.0; k == "glaub" -> s.ich.glaub; else -> return false }
            val z = v.toDouble(); return when (op) { ">=" -> x >= z; "<=" -> x <= z; ">" -> x > z; "<" -> x < z; else -> x == z }
        }
        return when {
            b == "partei" -> s.spieler.partei != null && s.ich.parteistatus == "mitglied"; b == "parteilos" -> s.spieler.partei == null; b == "eigene" -> s.meinePartei?.let { it.eigene && it.aktiv } == true; b == "etabliert" -> s.meinePartei?.eigene == false
            b == "partner" -> Leben.paar(s) != null; b == "single" -> s.ich.partnerschaft == null; b == "romantik" -> s.ich.romantik; b == "bekanntschaft" -> s.ich.partnerschaft != null && Leben.paar(s) == null
            b == "mandat" -> s.aemterVon(ICH).any { it.typ.art == "mandat" }; b == "mdb" -> s.hat(AmtTyp.MDB); b == "mdl" -> s.hat(AmtTyp.MDL); b == "rat" -> s.hat(AmtTyp.GEMEINDERAT); b == "bm" -> s.hat(AmtTyp.BUERGERMEISTER); b == "minister" -> s.hat(AmtTyp.MINISTER); b.startsWith("minister:") -> s.hat(AmtTyp.MINISTER, b.drop(9)) || s.hat(AmtTyp.KANZLER); b == "kanzler" -> s.hat(AmtTyp.KANZLER); b == "mp" -> s.hat(AmtTyp.MP); b == "vorsitz" -> s.hat(AmtTyp.PARTEIVORSITZ); b == "vorstand" -> s.aemterVon(ICH).any { it.typ.art == "partei" }
            b == "reg" -> s.spieler.partei in s.regierungen.getValue("BT").parteien; b == "opp" -> s.spieler.partei != null && s.spieler.partei !in s.regierungen.getValue("BT").parteien; b == "job" -> s.ich.beruf !in setOf("politik", "ruhestand", "ohne"); b == "politik" -> s.ich.beruf == "politik"
            b == "wk" -> s.kampagne != null; b == "kandidat" -> s.kandidaturen.any { it.status == "aufgestellt" }; b == "kinder" -> s.ich.kinder.isNotEmpty(); b == "kleinkind" -> s.ich.kinder.any { s.tag - it.geb < 2200 }; b == "schulkind" -> s.ich.kinder.any { (s.tag - it.geb) / 365 in 6..18 }; b == "stab" -> s.ich.stab.isNotEmpty(); b == "auto" -> s.ich.fahrzeug.isNotBlank() && s.ich.fahrzeug != "Fahrrad"; b == "miete" -> !s.ich.wohnung.eigentum
            b == "krise" -> s.wirtschaft.schock < 0; b == "weltkrise" -> s.welt.krisen.any { it.ende == 0 }; b.startsWith("marke:") -> b.drop(6) in s.story.marken; b.startsWith("land:") -> s.spieler.land in b.drop(5).split(","); b == "stadt" -> (s.gemeinden[s.ich.gemeinde]?.ew ?: 0) > 200000; b == "wochenende" -> s.tag.wochentag >= 5; b == "fiktiv" -> true
            else -> false
        }
    }

    private fun personFuer(s: Spielstand, e: Ereignis): Person? {
        val k = when (e.art) { "partei", "politik" -> Kreis.POLITIK; "freunde", "alltag" -> Kreis.PRIVAT; "familie" -> Kreis.FAMILIE; "beruf" -> Kreis.BERUF; "medien" -> Kreis.MEDIEN; "stab" -> Kreis.STAB; "partner" -> return s.ich.partnerschaft?.let { s.personen[it.person] }; else -> null } ?: return null
        val l = s.personen.values.filter { it.kreis == k && it.aktiv && !it.real && it.id != ICH && it.id != s.ich.partnerschaft?.person && (k != Kreis.POLITIK || it.partei == s.spieler.partei && it.beziehung != null) }
        return if (l.isEmpty()) null else s.waehle(l)
    }

    fun tag(s: Spielstand) {
        val f = s.story.ketten.filter { it.second <= s.tag }; s.story.ketten.removeAll(f)
        for ((id, _) in f) {
            if (id.startsWith("antwort:")) { val teile = id.split(":"); val p = teile[1]; val a = teile[2]; val ton = teile.getOrNull(3) ?: "sachlich"; val feld = teile.getOrNull(4)?.toIntOrNull()?.takeIf { it in 0..13 }; val sicherheit = teile.getOrNull(5)?.toIntOrNull() ?: 80; s.personen[p]?.takeIf { it.aktiv }?.let { Kontakte.antworte(s, it, Kontakte.Absicht(a, ton, feld, sicherheit)); s.threads[p]?.let { t -> t.ungelesen++ } }; continue }
            val e = Inhalt.ereignisNachId[id] ?: continue; if (e.bedingungen.all { erfuellt(s, it) }) ausloesen(s, e)
        }
        if (s.entscheidungen.size >= 7) return
        val p = 0.17 + s.rangstufe() * 0.018; if (!s.chance(p)) return
        val heute = HashMap<String, Boolean>()
        val kand = Inhalt.ereignisse.filter { e -> !e.nurKette && (s.story.zuletzt[e.id]?.let { s.tag - it >= e.pause } ?: true) && e.bedingungen.all { heute.getOrPut(it) { erfuellt(s, it) } } }
        if (kand.isEmpty()) return
        // Themen zuletzt gezeigter Ereignisse und häufige Wiederholungen treten zurück.
        val letzteArt = s.story.zuletzt.entries.sortedByDescending { it.value }.take(3).mapNotNull { Inhalt.ereignisNachId[it.key]?.art }
        val gew = kand.map { it.gewicht / (1 + 1.4 * (s.story.anzahl[it.id] ?: 0)) * (if (it.art in letzteArt) 0.5 else 1.0) }; var r = s.zufall() * gew.sum(); for ((i, g) in gew.withIndex()) { r -= g; if (r <= 0) { ausloesen(s, kand[i]); return } }
    }

    fun ausloesen(s: Spielstand, e: Ereignis) {
        s.story.zuletzt[e.id] = s.tag; s.story.anzahl.merge(e.id, 1, Int::plus); val p = personFuer(s, e); if (e.text.contains("{name}") && p == null) return
        val t = Kontakte.fuelle(s, p, e.titel); val x = Kontakte.fuelle(s, p, e.text)
        if (e.nachricht) Medien.bericht(s, when (e.art) { "wirtschaft" -> "Wirtschaft"; "welt" -> "Welt"; "sicherheit" -> "Sicherheit"; "partei" -> "Partei"; "kommune" -> "Kommune"; else -> "Bund" }, t, x, 3, e.bild)
        if (e.optionen.isEmpty()) return
        s.entscheidungen += Entscheidung(s.neu("d"), "story", t, x, e.optionen.map { o -> Option(Kontakte.fuelle(s, p, o.text), o.effekt, Kontakte.fuelle(s, p, o.ergebnis), o.probe, o.fehl, Kontakte.fuelle(s, p, o.fehltext), vorhersage(o)) }, s.tag + if (e.art == "krise") 4 else 6, e.art == "krise", ref = e.id, person = p?.id, vorgabe = e.optionen.lastIndex, seit = s.tag, bild = e.bild)
    }
    private fun vorhersage(o: Option): String { val t = o.effekt.split(";").mapNotNull { k -> NAMEN.entries.firstOrNull { k.trim().startsWith(it.key) }?.let { (_, n) -> n + (if (k.contains("-")) " ↓" else " ↑") } }.distinct().take(3).joinToString("  "); val pr = o.probe.split(":"); return listOfNotNull(if (o.probe.isNotEmpty()) "Probe: ${Attr.valueOf(pr[0]).titel}" else null, t.ifBlank { null }).joinToString(" · ") }
    private val NAMEN = linkedMapOf("ans" to "Ansehen", "bek" to "Bekanntheit", "glaub" to "Glaubwürdigkeit", "netz" to "Netzwerk", "en" to "Energie", "str" to "Stress", "ges" to "Gesundheit", "zuf" to "Zufriedenheit", "geld" to "Geld", "kasse" to "Parteikasse", "umf" to "Umfrage", "reg" to "Regierung", "koal" to "Koalition", "rel" to "Beziehung", "part" to "Partnerschaft", "wehr" to "Bereitschaft", "ansehen" to "Ansehen im Ausland", "ind" to "Lage", "staat" to "Haushalt")

    fun waehle(s: Spielstand, d: Entscheidung, i: Int): String {
        val o = d.optionen[i]; val p = d.person?.let { s.personen[it] }
        var gut = true; if (o.probe.isNotEmpty()) { val (a, z) = o.probe.split(":"); val w = s.spieler.attr[Attr.valueOf(a).ordinal]; val ch = (0.5 + (w - z.toInt()) / 55.0 - (s.ich.stress - 40).coerceAtLeast(0) / 250.0) * s.szenario.schwierigkeit.nachsicht; gut = s.chance(ch.coerceIn(0.06, 0.95)); Leben.lerne(s, Attr.valueOf(a), if (gut) 5 else 7) }
        wende(s, if (gut) o.effekt else o.fehl, p, d.titel)
        return (if (gut) o.ergebnis else o.fehltext).ifBlank { "Entschieden." }
    }
    fun erfolgschance(s: Spielstand, o: Option): Int? { if (o.probe.isEmpty()) return null; val (a, z) = o.probe.split(":"); return (((0.5 + (s.spieler.attr[Attr.valueOf(a).ordinal] - z.toInt()) / 55.0 - (s.ich.stress - 40).coerceAtLeast(0) / 250.0) * s.szenario.schwierigkeit.nachsicht).coerceIn(0.06, 0.95) * 100).toInt() }

    private val TEIL = Regex("([a-z]+)(?::([A-Za-zäöüÄÖÜ_]+))?(?:@(\\d+))?([+-]\\d+(?:\\.\\d+)?)?")
    /** Prüft einen Effektausdruck; wird auch vom Datentest verwendet. */
    fun gueltig(e: String): Boolean = e.isBlank() || e.split(";").filter { it.isNotBlank() }.all { t -> TEIL.matchEntire(t.trim())?.let { m -> m.groupValues[1] in KENNER && (m.groupValues[1] != "kette" || m.groupValues[2] in Inhalt.ereignisNachId) && (m.groupValues[1] != "xp" || Attr.entries.any { it.name == m.groupValues[2].uppercase() }) && (m.groupValues[1] != "ind" || Ind.entries.any { it.name == m.groupValues[2] }) } ?: false }
    private val KENNER = setOf("ans", "bek", "glaub", "netz", "en", "str", "ges", "zuf", "geld", "kasse", "xp", "umf", "umfland", "reg", "koal", "ind", "infl", "staat", "rel", "vert", "resp", "riv", "part", "ansehen", "wehr", "kette", "marke", "mitglieder", "vertrauen", "thema", "treue", "spannung", "kampagne", "stil", "begegnung", "unterschriften", "kind")
    fun wende(s: Spielstand, effekt: String, p: Person?, grund: String) {
        val i = s.ich; val pid = s.spieler.partei
        for (t in effekt.split(";")) {
            val m = TEIL.matchEntire(t.trim()) ?: continue; val (k, arg, tage, w) = m.destructured; val x = w.toDoubleOrNull() ?: 0.0
            when (k) {
                "ans" -> i.ansehen = (i.ansehen + x).coerceIn(0.0, 100.0); "bek" -> i.bekannt = (i.bekannt + x).coerceIn(0.0, 100.0); "glaub" -> i.glaub = (i.glaub + x).coerceIn(0.0, 100.0); "netz" -> i.netzwerk = (i.netzwerk + x).coerceIn(0.0, 100.0)
                "en" -> i.energie = (i.energie + x.toInt()).coerceIn(0, 100); "str" -> i.stress = (i.stress + x.toInt()).coerceIn(0, 100); "ges" -> i.gesundheit = (i.gesundheit + x.toInt()).coerceIn(5, 100); "zuf" -> i.zufrieden = (i.zufrieden + x.toInt()).coerceIn(0, 100)
                "geld" -> i.konto += x * s.wirtschaft.preisniveau / 100; "kasse" -> s.meinePartei?.let { it.kasse += x * if (it.eigene) 1.0 else 4.0 }; "xp" -> Leben.lerne(s, Attr.valueOf(arg.uppercase()), x.toInt())
                "umf" -> if (pid != null) { val gew = when (s.rangstufe()) { 0, 1 -> 0.15; 2 -> 0.25; 3 -> 0.5; 4 -> 0.8; else -> 1.2 } * if (s.meinePartei?.eigene == true) 2.2 else 1.0; Waehler.impuls(s, pid, x * 0.03 * gew, grund, if (s.rangstufe() <= 3) s.spieler.land else null) }
                "umfland" -> if (pid != null) Waehler.impuls(s, pid, x * 0.03, grund, s.spieler.land); "reg" -> s.regierungen["BT"]?.let { it.zustimmung = (it.zustimmung + x).coerceIn(5.0, 90.0) }; "koal" -> s.regierungen["BT"]?.let { r -> r.parteien.forEach { q -> r.vertrauen[q] = ((r.vertrauen[q] ?: 55) + x.toInt()).coerceIn(0, 100) } }
                "ind" -> s.wirtschaft.ind[arg] = ((s.wirtschaft.ind[arg] ?: 50.0) + x).coerceIn(3.0, 97.0); "infl" -> s.wirtschaft.inflation += x; "staat" -> s.wirtschaft.schuldenBund = (s.wirtschaft.schuldenBund - x).coerceAtLeast(0.0)
                "rel" -> p?.let { val b = Personal.kenne(s, it); b.sympathie = (b.sympathie + x.toInt()).coerceIn(0, 100); it.merke(s.tag, grund, x.toInt()); it.zuletzt = s.tag }; "vert" -> p?.let { val b = Personal.kenne(s, it); b.vertrauen = (b.vertrauen + x.toInt()).coerceIn(0, 100) }; "resp" -> p?.let { val b = Personal.kenne(s, it); b.respekt = (b.respekt + x.toInt()).coerceIn(0, 100) }; "riv" -> p?.let { val b = Personal.kenne(s, it); b.rivalitaet = (b.rivalitaet + x.toInt()).coerceIn(0, 100) }
                "part" -> i.partnerschaft?.let { it.zufrieden = (it.zufrieden + x.toInt()).coerceIn(0, 100); it.naehe = (it.naehe + x.toInt() / 2).coerceIn(0, 100); if (x > 0) it.letzteZeit = s.tag }; "kind" -> i.kinder.forEach { it.bindung = (it.bindung + x.toInt()).coerceIn(0, 100) }
                "ansehen" -> s.welt.ansehen = (s.welt.ansehen + x).coerceIn(5.0, 98.0); "wehr" -> s.wehr.zweige.forEach { it.bereitschaft = (it.bereitschaft + x).coerceIn(5.0, 98.0) }; "spannung" -> s.welt.spannung = (s.welt.spannung + x).coerceIn(10.0, 95.0); "vertrauen" -> s.wirtschaft.vertrauen = (s.wirtschaft.vertrauen + x).coerceIn(5.0, 90.0)
                "kette" -> s.story.ketten += arg to s.tag + (tage.toIntOrNull() ?: 7); "marke" -> s.story.marken[arg] = s.tag; "mitglieder" -> s.meinePartei?.let { it.mitglieder = (it.mitglieder + x.toInt()).coerceAtLeast(7) }; "thema" -> Feld.entries.firstOrNull { it.name == arg.uppercase() }?.let { f -> s.themen[f.ordinal] = (s.themen[f.ordinal] + x / 10).coerceIn(0.4, 2.3); i.fachgebiete.merge(f.ordinal, 2, Int::plus) }
                "treue" -> i.fraktionstreue = (i.fraktionstreue + x.toInt()).coerceIn(0, 100); "kampagne" -> s.kampagne?.let { it.persoenlich = (it.persoenlich + x).coerceIn(0.0, 100.0) }; "unterschriften" -> s.meinePartei?.takeIf { it.eigene }?.let { it.unterschriften.merge(s.spieler.land, x.toInt(), Int::plus); Parteiwesen.pruefeZulassung(s, it, s.spieler.land) }
                "begegnung" -> Leben.begegnung(s)?.let { q -> Kontakte.nachrichtVon(s, q, "Hey, hier ist ${q.vor}. War schön, dich kennenzulernen. Magst du mal einen Kaffee trinken?") }
            }
        }
    }
}
