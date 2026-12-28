package de.politican.sim

/** Nachrichten, Beziehungen und eigenständige Personen. Antworten entstehen lokal aus Zustand und Vorlagen. */
object Kontakte {
    private fun thread(s: Spielstand, id: String) = s.threads.getOrPut(id) { Thread(id) }
    fun erreichbarkeit(s: Spielstand, p: Person): Int { if (p.kreis == Kreis.POLITIK) return Netzwerk.chance(Netzwerk.zugang(s, p)); val r = s.hauptamt(p.id)?.typ?.rang ?: 0; val ich = s.hauptamt(ICH)?.typ?.rang ?: 0; return (92 - (r - ich).coerceAtLeast(0) * 0.9 + (p.beziehung?.gesamt ?: 15) * 0.45 + s.ich.bekannt * 0.12).toInt().coerceIn(6, 98) }
    fun uebereinstimmung(s: Spielstand, p: Person): Int = (100 - p.pos.indices.sumOf { kotlin.math.abs(p.pos[it] - s.spieler.pos[it]) } / 14.0 * 1.35).toInt().coerceIn(0, 100)

    /** Endet ein Text mit #stichwort, erwartet die Person darauf eine Antwort. */
    fun nachrichtVon(s: Spielstand, p: Person, text: String, optionen: List<ChatOption>? = null, hinweis: Boolean = false) {
        val t = thread(s, p.id); val klar = text.substringBefore('#').trim(); t.frage = text.substringAfter('#', "").let { if (it == "meinung") "meinung:${s.themen.indices.maxBy { i -> s.themen[i] }}" else it }; t.frageTag = s.tag
        t.neu(s.tag, false, klar, hinweis); t.ungelesen++; t.archiviert = false; t.optionen = optionen ?: standardoptionen(s, p); t.auftrag = null
    }

    fun standardoptionen(s: Spielstand, p: Person): List<ChatOption> { val vor = Gespraech.optionen(s, p); return if (p.beziehung?.streit != null) vor else (vor + grundoptionen(s, p)).distinctBy { it.text }.take(6) }
    private fun grundoptionen(s: Spielstand, p: Person): List<ChatOption> {
        val b = p.beziehung?.gesamt ?: 20; val o = mutableListOf<ChatOption>(); if (s.threads[p.id]?.frage.isNullOrEmpty()) o += ChatOption("Wie läuft es bei dir?", "smalltalk", "freundlich")
        if (p.real) return if (Netzwerk.stufe(p) < Netzwerk.BERUFLICH) listOf(ChatOption("Position der Partei erfragen", "position"), ChatOption("Um einen Termin bitten", "termin"), ChatOption("Dank für den Austausch", "dank", "freundlich")) else listOf(ChatOption("Wie läuft es bei dir?", "smalltalk", "freundlich"), ChatOption("Über ein Thema sprechen", "thema"), ChatOption("Ein Treffen vorschlagen", "treffen", "freundlich"), ChatOption("Dank für den Austausch", "dank", "freundlich"))
        val ps = s.ich.partnerschaft?.takeIf { it.person == p.id }
        if (ps != null) { o += ChatOption("Ich denke an dich.", "zuneigung", "herzlich"); o += ChatOption("Hast du heute Abend Zeit?", "treffen", "herzlich"); if (ps.zufrieden < 55) o += ChatOption("Es tut mir leid, ich war wenig da.", "entschuldigung", "herzlich"); o += ChatOption("Wie war dein Tag?", "alltag", "freundlich"); return o }
        when (p.kreis) {
            Kreis.POLITIK -> { o += ChatOption("Was hältst du von unserem Kurs?", "position"); o += ChatOption("Kannst du mich unterstützen?", "unterstuetzung"); if (b < 35) o += ChatOption("Lass uns Differenzen klären.", "entschuldigung") else o += ChatOption("Hast du einen Rat für mich?", "rat"); o += ChatOption("Wollen wir uns treffen?", "treffen") }
            Kreis.MEDIEN -> { o += ChatOption("Ich hätte ein Thema für Sie.", "presse"); o += ChatOption("Zu einem Bericht Stellung nehmen", "kritik") }
            Kreis.STAB -> { o += ChatOption("Was steht an?", "lage"); o += ChatOption("Danke für deinen Einsatz.", "dank", "freundlich"); o += ChatOption("Bereite bitte den nächsten Termin vor.", "auftrag") }
            else -> { o += ChatOption("Lust auf ein Treffen?", "treffen", "freundlich"); if (Gespraech.erlebnis(s, p) != null) o += ChatOption("Weißt du noch, neulich?", "erinnerung", "herzlich"); o += ChatOption("Was machst du gern in deiner Freizeit?", "hobby", "freundlich"); o += ChatOption("Hast du einen Rat für mich?", "rat"); o += ChatOption("Danke für alles.", "dank", "herzlich") }
        }
        return o
    }

    // ------------------------------------------------------- Freitext und Antwort
    /** `zustimmung`: 1 ja, -1 nein. `stimmung`: 1 gut, -1 schlecht. Beides zählt vor allem bei offenen Rückfragen. */
    class Absicht(val art: String, val ton: String, val feld: Int?, val sicherheit: Int, val zustimmung: Int = if (art == "ja") 1 else if (art == "nein") -1 else 0, val stimmung: Int = if (art == "freude" || art == "wohl") 1 else if (art == "kummer") -1 else 0)
    fun deute(text: String): Absicht = Gespraech.deute(text)

    const val NOTFALL = "Das klingt ernst, und eine Spielfigur kann dabei nicht helfen. Wenn es dir selbst so geht: Die TelefonSeelsorge ist rund um die Uhr kostenlos erreichbar unter 0800 111 0 111 oder 116 123. In akuter Gefahr wähle 112."
    fun schreibe(s: Spielstand, id: String, text: String, absicht: Absicht): String {
        val p = s.personen[id] ?: return "Diese Person ist nicht mehr erreichbar."; val t = thread(s, id); if (t.heute != s.tag) { t.heute = s.tag; t.heuteAnzahl = 0 }
        t.neu(s.tag, true, text.take(400)); t.ungelesen = 0; t.heuteAnzahl++; t.auftrag = null
        if (absicht.art == "notfall") { t.neu(s.tag, false, NOTFALL, true); return "" }
        if (absicht.art == "echt") { t.neu(s.tag, false, if (p.real) "Das ist ein Spiel. ${p.name} schreibt hier nicht." else "${p.vor} ist eine erfundene Figur in diesem Spiel.", true); return "" }
        val b = p.beziehung ?: if (p.kreis == Kreis.POLITIK) Netzwerk.neu(s, p) else Personal.kenne(s, p, 40, 34); if (!p.real) { if (b.stufe == 0) { b.stufe = Netzwerk.BEKANNT; b.seit = s.tag; b.begegnungen++ }; p.zuletzt = s.tag }
        if (p.real) { if (t.heuteAnzahl > 5) { t.neu(s.tag, false, "Für heute ist der Austausch beendet.", true); return "" }; oeffentlich(s, p, t, absicht); return "" }
        Gespraech.merksatz(text)?.let { x -> if (b.gemerkt.none { it.text.equals(x, true) }) { b.gemerkt.add(0, Erinnerung(s.tag, x, 1)); while (b.gemerkt.size > 8) b.gemerkt.removeAt(b.gemerkt.lastIndex) } }
        if (p.kreis == Kreis.POLITIK && t.heuteAnzahl == 1 && t.frage.isEmpty() && !s.chance(erreichbarkeit(s, p) / 100.0)) { s.story.ketten += "antwort:$id:${absicht.art}:${absicht.ton}:${absicht.feld ?: -1}:${absicht.sicherheit}" to s.tag + s.zwischen(1, 3); return "Noch keine Antwort. ${p.vor} ist beschäftigt." }
        antworte(s, p, if (absicht.art in setOf("position", "thema", "frage", "wfrage", "erzaehlt", "offen", "wahl", "kritik", "lob")) neutral(s, text)?.let { Absicht(it, absicht.ton, null, 95) } ?: absicht else absicht, text); return ""
    }
    /** Erfundene Figuren urteilen nicht über reale Personen und geben keine Wahlempfehlung für Parteien. */
    private fun neutral(s: Spielstand, text: String): String? {
        fun hat(w: String) = Regex("(?<![\\p{L}])${Regex.escape(w)}(?![\\p{L}])").containsMatchIn(text)
        if (s.personen.values.any { it.real && it.id != ICH && (hat(it.name) || s.aemterVon(it.id).any { a -> a.typ.rang >= 60 } && it.nach.length > 3 && it.nach !in Regie.ALLTAG && hat(it.nach)) }) return "politiker"
        return if (text.contains("?") && s.parteien.values.any { it.id != "son" && it.id != s.spieler.partei && (hat(it.kurz) || hat(it.name)) }) "parteifrage" else null
    }
    private fun Beziehung.aend(sy: Int = 0, ve: Int = 0, re: Int = 0, ri: Int = 0, lo: Int = 0) { sympathie = (sympathie + sy).coerceIn(0, 100); vertrauen = (vertrauen + ve).coerceIn(0, 100); respekt = (respekt + re).coerceIn(0, 100); rivalitaet = (rivalitaet + ri).coerceIn(0, 100); loyalitaet = (loyalitaet + lo).coerceIn(0, 100) }
    /** Das Spiel entscheidet hier über Wirkung, Zusage und Inhalt. Ein Sprachmodell darf danach höchstens den Wortlaut ändern. */
    fun antworte(s: Spielstand, p: Person, a: Absicht, gesagt: String = "") {
        val t = thread(s, p.id); val b = p.beziehung ?: Personal.kenne(s, p); val offen = t.frage; t.frage = ""; val f = if (t.heuteAnzahl <= 3) 1 else 0
        val (art, z) = streitlage(s, p, a) ?: (if (offen.isNotEmpty() && s.tag - t.frageTag <= 21) aufFrage(s, p, offen, a, gesagt, f) else null) ?: wirkung(s, p, a, gesagt, f)
        var zug = if (art == "partnertag") Gespraech.Zug(partnertag(s)) else Gespraech.antwort(s, p, art, z)
        if (art.startsWith("frage:tag") && Regex("und (bei )?(dir|euch|selbst)").containsMatchIn(gesagt.lowercase())) Gespraech.baustein(s, p, "smalltalk")?.let { zug = Gespraech.Zug(zug.text.substringBefore('#') + " " + it.text, it.frage) }
        val n = t.neu(s.tag, false, zug.text); t.frage = zug.frage; t.frageTag = s.tag; t.optionen = standardoptionen(s, p); t.auftrag = Regie.antwort(s, p, gesagt, art, z, zug, n.nr)
        if (art == "schritt" && s.ich.partnerschaft?.person == p.id) t.neu(s.tag, false, "Solche Schritte gehst du im Profil unter „Wie es weitergeht“.", true)
        Netzwerk.pruefeStufe(s, p); Leben.abgleich(s)
    }
    /** Solange ein Streit offen ist, geht es zuerst darum. Trost und Hilfe bleiben möglich. */
    private fun streitlage(s: Spielstand, p: Person, a: Absicht): Pair<String, String>? {
        val b = p.beziehung!!; if (b.streit == null || p.real) return null
        return when (a.art) {
            "entschuldigung" -> if (Bindung.versoehne(s, p, false)) "versoehnt" to "" else "versoehnt" to "nein"
            "erklaerung" -> "versoehnt" to if (Bindung.versoehne(s, p, false, malus = 18)) "" else "nein"
            "treffen", "termin" -> if (s.termine.any { it.status == "offen" && p.id in it.personen }) "treffen" to "schon" else { val d = s.tag + 1 + s.wurf("aussp${p.id}").bis(3); s.termine += Termin(s.neu("t"), d, 2, "Aussprache mit ${p.name}", "Spaziergang", "kontakt", listOf(p.id), privat = true, ref = "aussprache"); "treffen" to "ja:${WOCHENTAGE[d.wochentag]}" }
            "angriff", "kummer", "grenze" -> null
            else -> "streit" to ""
        }
    }
    private fun verabrede(s: Spielstand, p: Person, sicher: Boolean = false): String {
        val b = p.beziehung!!; val ps = s.ich.partnerschaft?.takeIf { it.person == p.id }
        if (s.termine.any { it.status == "offen" && p.id in it.personen }) return "schon"
        if (!sicher && b.gesamt + (if (ps != null) 20 else 0) + s.normal() * 8 <= (if (p.kreis == Kreis.POLITIK) 33 else 26)) return "nein"
        var d = s.tag + 1 + s.zufall(4); if (ps != null) d = Leben.partnerAbend(s, d) ?: return "nein" else { if (p.kreis != Kreis.POLITIK) while (d.wochentag < 4 && s.chance(0.5)) d++; while (s.termine.any { it.status == "offen" && it.tag == d && it.zeit == 2 }) d++ }
        s.termine += Termin(s.neu("t"), d, 2, "Treffen mit ${p.name}", s.waehle(listOf("Café am Markt", "Wirtshaus", "Stadtpark", "Bei dir")), if (ps != null) "partner" else "treffen", listOf(p.id), privat = p.kreis != Kreis.POLITIK); return "ja:${WOCHENTAGE[d.wochentag]}"
    }
    /** Antwort auf eine Rückfrage der Figur. Gibt null zurück, wenn die Nachricht das Thema wechselt. */
    private fun aufFrage(s: Spielstand, p: Person, offen: String, a: Absicht, gesagt: String, f: Int): Pair<String, String>? {
        if (a.art in setOf("angriff", "grenze", "entschuldigung", "unterstuetzung", "presse", "auftrag", "geheimnis", "faden", "zuneigung", "rat", "erinnerung", "beziehung", "sauer", "schritt", "hobby", "abschied", "gruss", "echt")) return null
        val b = p.beziehung!!; val ps = s.ich.partnerschaft?.takeIf { it.person == p.id }; val q = offen.substringBefore(':'); val fragt = gesagt.contains("?") && !Regex("und (bei )?(dir|euch|selbst)").containsMatchIn(gesagt.lowercase())
        val sinn = if (a.zustimmung != 0) a.zustimmung else if (a.art in setOf("freude", "wohl", "ja", "dank", "lob")) 1 else if (a.art in setOf("nein", "kummer", "kritik")) -1 else a.stimmung; val zeichen = if (sinn > 0) "+" else if (sinn < 0) "-" else "*"
        // Eine Zusage oder Absage zählt nur, wenn sie wirklich ausgesprochen wird.
        val klar = if (a.zustimmung != 0) a.zustimmung else if (a.art in setOf("ja", "dank", "freude", "lob")) 1 else if (a.art == "nein") -1 else 0
        return when (q) {
            "tag" -> if (fragt || a.art in setOf("treffen", "termin", "hilfe", "position")) null else { val g = if (a.stimmung != 0) a.stimmung else sinn; b.aend(sy = f, ve = if (g < 0) 2 * f else f); if (g < 0) s.ich.stress = (s.ich.stress - 2 * f).coerceAtLeast(0); "frage:tag${if (g > 0) "+" else if (g < 0) "-" else "*"}" to "" }
            "erzaehl" -> if (fragt || a.art in setOf("smalltalk", "witz", "essen", "wetter")) null else { b.aend(sy = f, ve = 3 * f); s.ich.stress = (s.ich.stress - 3 * f).coerceAtLeast(0); ps?.let { it.naehe = (it.naehe + 2 * f).coerceAtMost(100) }; "frage:erzaehl*" to "" }
            "ablenkung" -> { b.aend(sy = f, ve = f); s.ich.stress = (s.ich.stress - 2 * f).coerceAtLeast(0); "frage:ablenkung$zeichen" to "" }
            "treffen" -> if (klar > 0 || a.art == "treffen") "treffen" to verabrede(s, p, sicher = true) else if (klar < 0) { b.aend(sy = -1); "frage:treffen-" to "" } else null
            "hilfe" -> if (klar > 0 || a.art == "hilfe") hilf(s, p) else if (klar < 0) { b.aend(ve = -1); "frage:hilfe-" to "" } else null
            "rat" -> if (fragt) null else { b.faden?.let { if (sinn != 0) it.hilfe++ }; b.aend(ve = 2 * f, re = f); "frage:rat$zeichen" to "" }
            "zeit" -> if (a.art !in setOf("ja", "nein", "treffen", "termin", "wohl", "dank")) null else { val sinn = if (a.art in setOf("treffen", "termin")) 1 else sinn; val zeichen = if (sinn > 0) "+" else if (sinn < 0) "-" else "*"; ps?.let { it.zufrieden = (it.zufrieden + if (sinn > 0) 5 else if (sinn < 0) -4 else 1).coerceIn(0, 100) }; if (sinn > 0 && s.termine.none { it.status == "offen" && p.id in it.personen }) Leben.partnerAbend(s, s.tag)?.let { d -> s.termine += Termin(s.neu("t"), d, 2, "Zeit mit ${p.vor}", "Zuhause", "partner", listOf(p.id), privat = true) }; "frage:zeit$zeichen" to "" }
            "infostand" -> if (klar > 0) { val d = (s.tag + 1).naechster(5); if (s.termine.none { it.tag == d && it.zeit == 0 && it.status == "offen" }) s.termine += Termin(s.neu("t"), d, 0, "Infostand mit ${p.name}", "Marktplatz", "infostand", listOf(p.id)); b.aend(sy = 2 * f, lo = 2 * f); "frage:infostand+" to "" } else if (klar < 0) "frage:infostand-" to "" else null
            "vorliebe", "ziel" -> if (fragt || a.art in setOf("kummer", "wohl", "smalltalk", "witz", "dank", "alltag", "termin", "treffen", "hilfe") || gesagt.isBlank() && a.art != "ja") null else { val x = gesagt.trim().trimEnd('.', '!').take(70); if (x.length > 3 && b.gemerkt.none { it.text.equals(x, true) }) b.gemerkt.add(0, Erinnerung(s.tag, x, 1)); b.aend(sy = f, ve = f); "frage:$q*" to "" }
            "meinung" -> if (fragt || a.art !in setOf("thema", "position", "offen", "erzaehlt", "ja", "nein", "freude", "wohl", "kritik", "kummer", "lob", "smalltalk")) null else { val i = a.feld ?: offen.substringAfter(':', "").toIntOrNull()?.coerceIn(0, 13) ?: s.themen.indices.maxBy { s.themen[it] }; val d = kotlin.math.abs(p.pos[i] - s.spieler.pos[i]); b.aend(sy = if (d < 35) f else 0, re = 2 * f, ve = f); "frage:meinung" to "$i" }
            else -> null
        }
    }
    private fun hilf(s: Spielstand, p: Person): Pair<String, String> { val b = p.beziehung!!; val x = b.faden ?: return "hilfe" to "nichts"; if (x.hilfe >= 3) return "hilfe" to "schon"; if (s.termine.any { it.status == "offen" && it.art == "helfen" && p.id in it.personen }) return "hilfe" to "schon"
        val d = s.tag + 1 + s.wurf("hilf${p.id}").bis(4); s.termine += Termin(s.neu("t"), d, 2, "${Bindung.FAEDEN.getValue(x.art).hilfe} (${p.vor})", "", "helfen", listOf(p.id), privat = true); b.aend(sy = 2, ve = 2); return "hilfe" to "ja:${WOCHENTAGE[d.wochentag]}" }
    private fun wirkung(s: Spielstand, p: Person, a: Absicht, gesagt: String, f: Int): Pair<String, String> {
        val b = p.beziehung!!; val emp = s.spieler.attr[Attr.EMPATHIE.ordinal]; var z = ""; val ps = s.ich.partnerschaft?.takeIf { it.person == p.id }; var art = a.art
        when (a.art) {
            "smalltalk", "alltag", "offen", "frage", "wfrage", "erzaehlt", "sauer", "gruss", "beruf", "hobby", "wetter", "essen", "geld", "kind", "wahl", "witz", "ja", "nein", "erklaerung" -> { b.aend(sy = f * (1 + emp / 60)); ps?.let { it.naehe = (it.naehe + f).coerceAtMost(100) }
                if (a.art == "hobby" && ps == null) Bindung.wesen(s, p).hobbys.first().let { h -> if ("mag $h" !in b.wissen && p.kreis != Kreis.FAMILIE) b.wissen += "mag $h" }; if (a.art == "erklaerung") art = "verstanden"; if (a.art == "alltag" && ps != null && s.wurf("pt${p.id}${s.threads[p.id]?.nr}").zahl() < 0.5) art = "partnertag"; if (a.art == "kind" && s.ich.kinder.isEmpty()) art = "offen" }
            "kummer" -> { b.aend(sy = f, ve = 2 * f); s.ich.stress = (s.ich.stress - 3 * f).coerceAtLeast(0); ps?.let { it.naehe = (it.naehe + 2 * f).coerceAtMost(100) } }
            "wohl" -> { b.aend(sy = f); ps?.let { it.naehe = (it.naehe + f).coerceAtMost(100) } }
            "freude" -> { b.aend(sy = 2 * f, ve = f); s.ich.zufrieden = (s.ich.zufrieden + f).coerceAtMost(100) }
            "erinnerung" -> { if (Gespraech.erlebnis(s, p) == null) art = "erinnerung_leer"; b.aend(sy = 2 * f, ve = f); ps?.let { it.naehe = (it.naehe + f).coerceAtMost(100) } }
            "faden" -> if (b.faden == null) { art = "faden_leer"; b.aend(sy = f) } else { val x = b.faden!!; if (s.tag - x.gefragt > 7) { x.gefragt = s.tag; b.aend(sy = 2, ve = 3) } }
            "hilfe" -> return hilf(s, p)
            "geheimnis" -> { b.aend(ve = 2 * f) }
            "beziehung" -> b.aend(sy = f, ve = f)
            "grenze" -> b.aend(sy = -2, ve = -2)
            "zuneigung" -> if (ps != null && ps.naehe > 40) { b.aend(sy = 2 * f, ve = f); ps.naehe = (ps.naehe + 2 * f).coerceAtMost(100); ps.zufrieden = (ps.zufrieden + 2 * f).coerceAtMost(100) } else if (p.kreis == Kreis.FAMILIE) { b.aend(sy = f); art = "dank" } else b.aend(sy = -1)
            "dank", "lob" -> b.aend(sy = 2 * f, lo = f, re = f); "abschied" -> b.aend(sy = f)
            "entschuldigung" -> { b.aend(sy = 2 * f, ve = 2 * f, ri = -4 * f); ps?.let { it.zufrieden = (it.zufrieden + 4 * f).coerceAtMost(100) } }
            "kritik" -> { b.aend(sy = -2, re = if (b.vertrauen > 50) 2 else -1); p.merke(s.tag, "Hat offene Kritik von dir gehört", -4) }
            "angriff" -> { b.aend(sy = -12, ve = -8, re = -6, ri = 10); p.merke(s.tag, "Schroffe Nachricht von dir", -14); ps?.let { it.zufrieden = (it.zufrieden - 12).coerceAtLeast(0) }; if (Bindung.nah(s, p)) Bindung.streite(s, p, "Deine Nachricht war verletzend", 30) }
            "thema", "position" -> { val feld = a.feld ?: (0 until 14).maxBy { kotlin.math.abs(p.pos[it]) }; val d = kotlin.math.abs(p.pos[feld] - s.spieler.pos[feld]); b.aend(sy = if (d < 35) f else if (p.kreis == Kreis.POLITIK) -f else 0, re = f, ve = if (d < 25) f else 0); z = feld.toString() }
            "unterstuetzung" -> { val k = s.kandidaturen.firstOrNull { it.status == "angemeldet" }; if (k == null) z = "nichts" else if (p.partei != s.spieler.partei) z = "partei" else { val w = b.gesamt * 0.6 + uebereinstimmung(s, p) * 0.3 + s.spieler.attr[Attr.VERHANDLUNG.ordinal] * 0.2 - 34 + s.normal() * 8; val m = "zusage:${p.id}:${k.id}"; if (m in s.story.marken) z = "schon" else if (w > 14) { s.story.marken[m] = s.tag; k.werbung += 2 + (s.hauptamt(p.id)?.typ?.rang ?: 5) / 20; b.aend(lo = 3); p.merke(s.tag, "Hat dir Unterstützung zugesagt", 8); z = "ja" } else { s.story.marken[m] = -1; z = "nein" } } }
            "treffen", "termin" -> z = verabrede(s, p)
            "auftrag" -> { s.termine.filter { it.status == "offen" && it.tag > s.tag }.minByOrNull { it.tag }?.let { it.vorbereitung = (it.vorbereitung + 2).coerceAtMost(6); z = it.titel }; b.aend(re = f) }
            "presse" -> if (p.kreis != Kreis.MEDIEN) { art = "offen"; b.aend(sy = f) } else if (s.chance(0.25 + b.gesamt / 150.0 + s.ich.bekannt / 200)) { s.termine += Termin(s.neu("t"), s.tag + s.zwischen(1, 5), 1, "Interview: ${p.beruf.substringAfter("„").substringBefore("“")}", "Redaktion", "interview", listOf(p.id)); z = "ja" } else z = "nein"
        }
        return art to z
    }
    private fun partnertag(s: Spielstand): String { val plan = Leben.partnerPlan(s); val arbeit = if ("Arbeit" in plan) "Heute steht Arbeit an." else "Heute habe ich frei von der Arbeit."
        val abend = when { plan.getOrNull(2)?.startsWith("Termin: ") == true -> "Heute Abend sind wir ja verabredet."; plan.getOrNull(2) != "Frei" -> "Am Abend habe ich schon etwas vor: ${plan.getOrNull(2)}."; s.ich.belegt and 4 != 0 -> "Schade, dass dein Abend schon belegt ist."; else -> "Heute Abend hätten wir beide Zeit, wenn du magst." }; return "$arbeit $abend" }
    fun fuelle(s: Spielstand, p: Person?, t: String, z: String = ""): String {
        val feld = z.toIntOrNull() ?: s.themen.indices.maxBy { s.themen[it] }; val v = p?.pos?.getOrNull(feld) ?: 0; val f = Feld.entries[feld.coerceIn(0, 13)]
        val thema = s.meinePartei?.kurz ?: "die Partei"
        return t.replace("{vor}", s.spieler.vor).replace("{name}", p?.name ?: "Jemand").replace("{nvor}", p?.vor ?: "Jemand").replace("{feld}", f.titel).replace("{linie}", if (v < -25) f.links else if (v > 25) f.rechts else "ein ausgewogener Weg").replace("{ort}", s.gemeinden[s.ich.gemeinde]?.name ?: "der Stadt").replace("{land}", landname(s.spieler.land)).replace("{partei}", thema)
            .replace("{tag}", z.substringAfter(":", "bald")).replace("{termin}", z).replace("{beruf}", p?.beruf ?: "").replace("{partner}", s.ich.partnerschaft?.let { s.personen[it.person]?.vor } ?: "jemand").replace("{kind}", s.ich.kinder.firstOrNull()?.vor ?: "das Kind").replace("{amt}", s.titel(ICH).substringBefore(" ·")).replace("{hobby}", s.ich.hobbys.firstOrNull() ?: "Sport")
    }
    /** Reale Personen: keine erfundene wörtliche Rede. Ohne Kontakt antwortet ein Büro, danach beschreibt eine Notiz den simulierten Austausch. */
    private fun oeffentlich(s: Spielstand, p: Person, t: Thread, a: Absicht) {
        val b = p.beziehung!!; val f = if (t.heuteAnzahl <= 2) 1 else 0; val feld = a.feld?.let { Feld.entries[it] }
        val x = if (b.stufe < Netzwerk.BEKANNT) when {
            a.art == "angriff" -> { b.sympathie = (b.sympathie - 8).coerceAtLeast(0); "Das Büro nimmt Hinweise gern entgegen, bittet aber um einen sachlichen Ton." }
            a.art in setOf("termin", "treffen") -> "Das Büro bittet um eine kurze Vorstellung. Nutze dafür „Kontakt aufnehmen“ im Profil."
            a.art in setOf("thema", "position", "frage") -> "Das Büro verweist auf die öffentlich zugänglichen Beschlüsse und das Programm${feld?.let { ". Deine Anregung geht an das Fachreferat ${it.titel}" } ?: ""}."
            a.art == "unterstuetzung" -> "Das Büro bittet um Verständnis: Zu innerparteilichen Bewerbungen gibt es keine Empfehlungen."
            else -> "Das Büro bestätigt den Eingang deiner Nachricht."
        } else when (a.art) {
            "angriff" -> { b.sympathie = (b.sympathie - 12).coerceAtLeast(0); b.vertrauen = (b.vertrauen - 9).coerceAtLeast(0); b.rivalitaet = (b.rivalitaet + 10).coerceAtMost(100); p.merke(s.tag, "Schroffe Nachricht von dir", -14); "${p.name} reagiert zurückhaltend auf den Ton deiner Nachricht." }
            "termin", "treffen" -> { val art = Netzwerk.NACH_ID.getValue(if (b.stufe >= Netzwerk.VERTRAUT) "spaziergang" else if (b.stufe >= Netzwerk.BERUFLICH) "kaffee" else "arbeitstermin"); val r = Netzwerk.kontakt(s, p, art); if (r.ok) return; t.neu(s.tag, false, "(Simulation) ${r.text}", hinweis = true); return }
            "thema", "position", "frage" -> { val i = a.feld ?: s.themen.indices.maxBy { s.themen[it] }; val d = kotlin.math.abs(p.pos[i] - s.spieler.pos[i]); b.respekt = (b.respekt + f).coerceAtMost(100); if (d < 35) b.sympathie = (b.sympathie + f).coerceAtMost(100); "Ihr tauscht euch über ${Feld.entries[i].titel} aus. " + if (d < 35) "In vielem liegt ihr nah beieinander." else "Ihr seht es verschieden, bleibt aber im Gespräch." }
            "dank", "lob" -> { b.sympathie = (b.sympathie + f).coerceAtMost(100); "${p.name} freut sich über die Rückmeldung." }
            "entschuldigung" -> { b.vertrauen = (b.vertrauen + 2 * f).coerceAtMost(100); b.rivalitaet = (b.rivalitaet - 4 * f).coerceAtLeast(0); "${p.name} nimmt die Entschuldigung an." }
            "unterstuetzung" -> "${p.name} hält sich bei Bewerbungen heraus. Freundschaft und Ämter bleiben getrennt."
            "zuneigung", "grenze" -> "Ihr bleibt freundlich und beim Politischen. Romantische Geschichten erzählt das Spiel nur mit erfundenen Figuren."
            "kritik" -> { b.respekt = (b.respekt + if (b.vertrauen > 50) f else -f).coerceIn(0, 100); "${p.name} nimmt die Kritik zur Kenntnis." }
            else -> { b.sympathie = (b.sympathie + f).coerceAtMost(100); s.waehle(listOf("Ein kurzer, freundlicher Austausch mit ${p.name}.", "${p.name} erkundigt sich nach deiner Arbeit.", "Ihr schreibt ein paar Zeilen hin und her.") + (if (b.stufe >= Netzwerk.BERUFLICH) listOf("Aus ein paar Zeilen wird ein längerer Austausch über die Woche.", "${p.name} schickt dir eine Leseempfehlung zu ${Feld.entries[s.themen.indices.maxBy { s.themen[it] }].titel}.", "Ihr vergleicht eure Kalender und müsst beide schmunzeln.") else emptyList()) + (if (b.stufe >= Netzwerk.VERTRAUT) listOf("Ihr schreibt noch, als die Sitzung längst begonnen hat.", "${p.name} fragt nach, wie dein letzter Termin gelaufen ist.", "Ein Austausch ohne Tagesordnung. So etwas ist selten geworden.") else emptyList())) }
        }
        t.neu(s.tag, false, if (b.stufe < Netzwerk.BEKANNT) x else "(Simulation) $x", hinweis = true); t.optionen = standardoptionen(s, p)
    }
    fun begruessung(s: Spielstand) {
        s.personen.values.firstOrNull { it.kreis == Kreis.PRIVAT && it.id != s.ich.partnerschaft?.person && it.beziehung != null }?.let { nachrichtVon(s, it, fuelle(s, it, if (s.tag.datum.dayOfYear < 15) "Frohes neues Jahr, {vor}! Was hast du dir vorgenommen?#ziel" else "Na, {vor}? Lange nichts gehört. Was hast du dir vorgenommen?#ziel")) }
        if (s.spieler.partei != null) { val a = Parteiwesen.ansprechpartner(s); nachrichtVon(s, a, fuelle(s, a, if (s.meinePartei?.eigene == true) "Am {ort} liegt es nicht. Wir haben ein Programm und acht Leute, die daran glauben. Bereitest du die Gründungsversammlung vor?" else "Hallo {vor}, nächste Woche ist Ortsversammlung. Komm vorbei, ich stelle dir ein paar Leute vor.").replace("Am ${s.gemeinden[s.ich.gemeinde]?.name} liegt es nicht. ", "")); if (s.meinePartei?.eigene != true) s.termine += Termin(s.neu("t"), (s.tag + 7).naechster(2), 2, "Ortsversammlung", s.gemeinden[s.ich.gemeinde]?.name ?: "", "versammlung", listOf(a.id), serie = 14) }
        s.ich.partnerschaft?.let { ps -> s.personen[ps.person]?.let { p -> nachrichtVon(s, p, if (ps.stufe in Leben.PAARSTUFEN) (if (s.tag.datum.dayOfYear < 15) "Schön, dass wir den Jahresanfang zusammen haben. " else "") + "Freitagabend gehört uns, ja?#zeit" else "Hey, hier ist ${p.vor}. Schön, dass wir Nummern getauscht haben.") } }
    }
    fun partnerNachricht(s: Spielstand, ps: Partnerschaft, p: Person) { val a = if (ps.stufe !in Leben.PAARSTUFEN) "von_kennenlernen" else if (ps.zufrieden < 35) "von_partner_kritisch" else if (s.ich.stress > 62) "von_partner_sorge" else "von_partner"; Inhalt.chat.filter { it.absicht == a }.flatMap { it.texte }.map { fuelle(s, p, it) }.let { l -> if (l.isNotEmpty()) nachrichtVon(s, p, frisch(s, l)) } }

    /** Wählt einen Text, den zuletzt niemand geschickt hat. */
    private fun frisch(s: Spielstand, l: List<String>): String { val alt = s.threads.values.flatMap { it.nachrichten.takeLast(6) }.filter { !it.ich && s.tag - it.tag < 240 }.map { it.text }.toSet(); return s.waehle(l.filter { it.substringBefore('#').trim() !in alt }.ifEmpty { l }) }

    /** Eigene Initiative von NPCs: Einladungen, Kritik, Glückwünsche, Bitten. */
    fun woche(s: Spielstand) {
        val bek = s.personen.values.filter { it.beziehung != null && it.aktiv && !it.real && it.id != ICH && it.id != s.ich.partnerschaft?.person && it.beziehung?.streit == null }
        for (p in bek) { val b = p.beziehung!!; p.woche = wochenplan(s, p); if (b.rivalitaet > 0 && s.chance(0.2)) b.rivalitaet--
            // NPCs reagieren auch untereinander.
            if (p.kreis == Kreis.POLITIK && s.chance(0.12)) { val o = bek.filter { it.partei == p.partei && it.id != p.id && it.kreis == Kreis.POLITIK }; if (o.isNotEmpty()) { val q = s.waehle(o); val nah = 100 - (0..13).sumOf { kotlin.math.abs(p.pos[it] - q.pos[it]) } / 14; val v = ((p.netz[q.id] ?: 50) + (nah - 82) / 4 + s.zwischen(-3, 3)).coerceIn(0, 100); p.netz[q.id] = v; q.netz[p.id] = v; if (p.netz.size > 14) p.netz.remove(p.netz.keys.first()) } } }
        val w = bek.filter { (s.threads[it.id]?.ungelesen ?: 0) == 0 && s.tag - it.zuletzt > 9 }.sortedByDescending { it.beziehung!!.gesamt + s.zufall(50) }.take(if (s.chance(0.55)) 1 else if (s.chance(0.3)) 2 else 0)
        for (p in w) { val b = p.beziehung!!; val art = when { p.kreis == Kreis.POLITIK && b.rivalitaet > 45 -> "von_rivale"; p.kreis == Kreis.POLITIK && b.gesamt < 28 -> "von_kritik"; p.kreis == Kreis.POLITIK -> if (s.chance(0.5)) "von_partei" else "von_thema"; p.kreis == Kreis.STAB -> "von_stab"; p.kreis == Kreis.MEDIEN -> "von_medien"; p.kreis == Kreis.FAMILIE -> "von_familie"; p.kreis == Kreis.BERUF -> "von_beruf"; else -> "von_freund" }
            Inhalt.chat.filter { it.absicht == art }.flatMap { it.texte }.map { fuelle(s, p, it) }.let { l -> if (l.isNotEmpty()) nachrichtVon(s, p, frisch(s, l)) }; p.zuletzt = s.tag }
    }
    private fun wochenplan(s: Spielstand, p: Person): String = when (p.kreis) { Kreis.POLITIK -> s.waehle(listOf("Sitzungen und Telefonate", "Infostand am Samstag", "Arbeitskreis vorbereiten", "Gespräche für die nächste Wahl", "Fachtagung in der Landeshauptstadt", "Wahlkreistermine")); Kreis.MEDIEN -> s.waehle(listOf("Recherche", "Redaktionsschluss am Donnerstag", "Reportage")); Kreis.STAB -> s.waehle(listOf("Terminplanung", "Vermerke schreiben", "Presseübersicht")); else -> s.waehle(listOf("viel Arbeit", "Sport am Dienstag", "Besuch am Wochenende", "Umzug planen", "Zeit für die Familie", "Fortbildung")) }

    /** Generationenwechsel und Entwicklung aller Personen. */
    fun monat(s: Spielstand) {
        val nachPerson = s.aemter.groupBy { it.person }
        for (p in s.personen.values.toList()) {
            if (p.id == ICH || !p.aktiv) continue; val alter = s.tag.datum.year - p.geb.datum.year; val a = nachPerson[p.id].orEmpty()
            if (p.kreis == Kreis.POLITIK) {
                if (s.chance(0.15)) { val i = s.zufall(10); if (alter < 58) p.attr[i] = (p.attr[i] + 1).coerceAtMost(92) }; p.bekannt = (p.bekannt + (((a.maxOfOrNull { it.typ.rang } ?: 0) * 0.75 - p.bekannt) * 0.03).toInt()).coerceIn(1, 95); p.wohl = (p.wohl + s.zwischen(-3, 3)).coerceIn(15, 96)
                val geht = if (alter >= 72) 0.05 else if (alter >= 67) 0.016 else 0.0006; if (s.chance(geht) && s.kanzler()?.id != p.id) zurueckziehen(s, p)
            } else if (p.kreis == Kreis.FAMILIE && alter > 88 && s.chance(0.006)) { p.aktiv = false; s.chronik.add(0, Chronik(s.tag, "Privat", "Abschied von ${p.name}", "Die Familie nimmt Abschied. ${p.vor} wurde $alter Jahre alt.", privat = true)); s.ich.zufrieden = (s.ich.zufrieden - 15).coerceAtLeast(5) }
        }
        // Aufräumen: unbekannte Hintergrundpersonen ohne Amt entfallen.
        val amt = s.aemter.map { it.person }.toSet(); val weg = s.personen.values.filter { it.id != ICH && !it.real && it.beziehung == null && it.id !in amt && it.kreis == Kreis.POLITIK }; val ref = s.wahlen.take(6).flatMap { it.personen.keys }.toSet() + s.kandidaturen.flatMap { it.gegner } + s.bildungen.map { it.kandidat }
        if (weg.size > 60) weg.sortedBy { it.bekannt + it.ambition }.take(weg.size - 60).forEach { if (it.id !in ref) s.personen.remove(it.id) }
        s.personen.values.filter { !it.aktiv && !it.real && it.beziehung == null && it.id !in amt }.forEach { s.personen.remove(it.id) }
        if (s.threads.size > 70) s.threads.values.filter { it.ungelesen == 0 }.sortedBy { it.nachrichten.lastOrNull()?.tag ?: 0 }.take(s.threads.size - 70).forEach { s.threads.remove(it.person) }
        s.threads.keys.filter { it !in s.personen }.forEach { s.threads.remove(it) }
    }
    fun zurueckziehen(s: Spielstand, p: Person) {
        val a = s.aemterVon(p.id); if (a.any { it.typ == AmtTyp.KANZLER || it.typ == AmtTyp.BUNDESPRAESIDENT }) return
        p.aktiv = false; s.aemter.removeAll(a.toSet()); for (x in a) ersatz(s, x, p)
        if (a.any { it.typ.rang >= 72 } || p.beziehung != null) Medien.bericht(s, if (a.any { it.typ.rang >= 60 }) "Bund" else landname(p.land), "${p.name} zieht sich zurück", "Nach langer Zeit in der Politik endet diese Laufbahn. Die Nachfolge wird geregelt.", if (a.any { it.typ.rang >= 72 }) 3 else 1, "presse")
    }
    private fun ersatz(s: Spielstand, a: Amt, alt: Person) {
        val pa = alt.partei; when (a.typ) {
            AmtTyp.MINISTER -> pa?.let { Regieren.ernenne(s, a.ref, Regieren.besterMinister(s, a.ref, it).id, still = true) }
            AmtTyp.VIZEKANZLER -> Regieren.kabinettFuellen(s)
            AmtTyp.MP, AmtTyp.LANDESMINISTER, AmtTyp.LANDESVORSITZ, AmtTyp.PARTEIVORSITZ, AmtTyp.GENERALSEKRETAER, AmtTyp.BUNDESVORSTAND, AmtTyp.FRAKTIONSVORSITZ, AmtTyp.BUERGERMEISTER, AmtTyp.PGF, AmtTyp.FRAKTIONSVORSTAND -> if (pa != null) { val n = s.personen.values.filter { it.partei == pa && it.id != ICH && it.aktiv && it.alter(s.tag) < 60 && s.aemterVon(it.id).none { x -> x.typ.rang >= 45 } && (it.land == alt.land || a.typ.rang >= 60) }.maxByOrNull { it.attr[Attr.FUEHRUNG.ordinal] + it.ambition } ?: Personal.fiktiv(s, pa, alt.land, 36..56, guete = 54); s.aemter += Amt(a.typ, a.ref, n.id, s.tag); if (a.typ == AmtTyp.FRAKTIONSVORSITZ && a.ref.startsWith("BT") && !s.hat(AmtTyp.MDB, "BT", n.id)) s.aemter += Amt(AmtTyp.MDB, "BT", n.id, s.tag) }
            AmtTyp.BVERFGPRAESIDENT, AmtTyp.EUKOMMISSION, AmtTyp.BUNDESBANK, AmtTyp.BTPRAESIDENT, AmtTyp.BUNDESRATSPRAESIDENT, AmtTyp.BTVIZE -> s.aemter += Amt(a.typ, a.ref, Personal.fiktiv(s, if (a.typ == AmtTyp.BVERFGPRAESIDENT || a.typ == AmtTyp.BUNDESBANK) null else pa, "BE", 46..60, guete = 66).id, s.tag)
            else -> Unit
        }
    }
}
