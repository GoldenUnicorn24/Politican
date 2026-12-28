package de.politican.sim

/** Nachrichten, Beziehungen und eigenständige Personen. Antworten entstehen lokal aus Zustand und Vorlagen. */
object Kontakte {
    private fun thread(s: Spielstand, id: String) = s.threads.getOrPut(id) { Thread(id) }
    fun erreichbarkeit(s: Spielstand, p: Person): Int { if (p.kreis == Kreis.POLITIK) return Netzwerk.chance(Netzwerk.zugang(s, p)); val r = s.hauptamt(p.id)?.typ?.rang ?: 0; val ich = s.hauptamt(ICH)?.typ?.rang ?: 0; return (92 - (r - ich).coerceAtLeast(0) * 0.9 + (p.beziehung?.gesamt ?: 15) * 0.45 + s.ich.bekannt * 0.12).toInt().coerceIn(6, 98) }
    fun uebereinstimmung(s: Spielstand, p: Person): Int = (100 - p.pos.indices.sumOf { kotlin.math.abs(p.pos[it] - s.spieler.pos[it]) } / 14.0 * 1.35).toInt().coerceIn(0, 100)

    fun nachrichtVon(s: Spielstand, p: Person, text: String, optionen: List<ChatOption>? = null, hinweis: Boolean = false) {
        val t = thread(s, p.id); t.nachrichten += Nachricht(s.tag, false, text, hinweis); t.ungelesen++; t.archiviert = false; t.optionen = optionen ?: standardoptionen(s, p); kuerze(t)
    }
    private fun kuerze(t: Thread) { while (t.nachrichten.size > 80) t.nachrichten.removeAt(0) }

    fun standardoptionen(s: Spielstand, p: Person): List<ChatOption> {
        val b = p.beziehung?.gesamt ?: 20; val o = mutableListOf(ChatOption("Wie läuft es bei dir?", "smalltalk", "freundlich"))
        if (p.real) return if (Netzwerk.stufe(p) < Netzwerk.BERUFLICH) listOf(ChatOption("Position der Partei erfragen", "position"), ChatOption("Um einen Termin bitten", "termin"), ChatOption("Dank für den Austausch", "dank", "freundlich")) else listOf(ChatOption("Wie läuft es bei dir?", "smalltalk", "freundlich"), ChatOption("Über ein Thema sprechen", "thema"), ChatOption("Ein Treffen vorschlagen", "treffen", "freundlich"), ChatOption("Dank für den Austausch", "dank", "freundlich"))
        val ps = s.ich.partnerschaft?.takeIf { it.person == p.id }
        if (ps != null) { o += ChatOption("Ich denke an dich.", "zuneigung", "herzlich"); o += ChatOption("Hast du heute Abend Zeit?", "treffen", "herzlich"); if (ps.zufrieden < 55) o += ChatOption("Es tut mir leid, ich war wenig da.", "entschuldigung", "herzlich"); o += ChatOption("Wie war dein Tag?", "alltag", "freundlich"); return o }
        when (p.kreis) {
            Kreis.POLITIK -> { o += ChatOption("Was hältst du von unserem Kurs?", "position"); o += ChatOption("Kannst du mich unterstützen?", "unterstuetzung"); if (b < 35) o += ChatOption("Lass uns Differenzen klären.", "entschuldigung") else o += ChatOption("Hast du einen Rat für mich?", "rat"); o += ChatOption("Wollen wir uns treffen?", "treffen") }
            Kreis.MEDIEN -> { o += ChatOption("Ich hätte ein Thema für Sie.", "presse"); o += ChatOption("Zu einem Bericht Stellung nehmen", "kritik") }
            Kreis.STAB -> { o += ChatOption("Was steht an?", "lage"); o += ChatOption("Danke für deinen Einsatz.", "dank", "freundlich"); o += ChatOption("Bereite bitte den nächsten Termin vor.", "auftrag") }
            else -> { o += ChatOption("Lust auf ein Treffen?", "treffen", "freundlich"); o += ChatOption("Hast du einen Rat für mich?", "rat"); o += ChatOption("Danke für alles.", "dank", "herzlich") }
        }
        return o
    }

    // ------------------------------------------------------- Freitext: lokaler Intent-Parser
    class Absicht(val art: String, val ton: String, val feld: Int?, val sicherheit: Int)
    private val WORTE = listOf(
        "treffen" to listOf("treffen", "kaffee", "essen gehen", "verabred", "zeit für", "hast du zeit", "vorbeikommen", "spazieren", "sehen uns"), "termin" to listOf("termin", "gespräch vereinbaren", "sprechstunde"), "unterstuetzung" to listOf("unterstütz", "stimme für", "hilfst du", "rückendeckung", "wähl mich", "empfehl"),
        "entschuldigung" to listOf("entschuldig", "tut mir leid", "sorry", "verzeih", "mein fehler"), "dank" to listOf("danke", "dank dir", "vielen dank"), "rat" to listOf("rat", "tipp", "was würdest du", "was soll ich", "empfiehlst"), "zuneigung" to listOf("liebe dich", "vermisse", "denke an dich", "hab dich lieb", "freue mich auf dich"),
        "kritik" to listOf("kritik", "falsch", "enttäuscht", "ärgert", "schlecht", "nicht einverstanden", "unmöglich", "problem mit"), "lob" to listOf("super", "klasse", "großartig", "toll gemacht", "respekt", "stark", "glückwunsch", "gratul"), "alltag" to listOf("dein tag", "wie war", "arbeit", "müde", "wochenende"), "abschied" to listOf("tschüss", "bis dann", "bis bald", "gute nacht", "mach's gut"),
        "position" to listOf("was hältst", "was denkst", "meinung", "position", "wie stehst", "unser kurs"), "lage" to listOf("was steht an", "lage", "überblick", "termine"), "presse" to listOf("interview", "bericht", "artikel", "zitat"), "smalltalk" to listOf("hallo", "hi", "moin", "wie geht", "alles gut", "na", "guten morgen", "guten tag"),
    )
    private val THEMEN = mapOf(0 to listOf("wirtschaft", "betrieb", "markt", "industrie"), 1 to listOf("sozial", "rente", "bürgergeld", "armut", "miete", "wohnung", "wohnen"), 2 to listOf("steuer", "abgaben"), 3 to listOf("energie", "strom", "windrad", "solar", "heizung", "atom"), 4 to listOf("schule", "bildung", "kita", "lehr", "uni"), 5 to listOf("migration", "asyl", "integration", "zuwander"), 6 to listOf("polizei", "sicherheit", "kriminal"), 7 to listOf("digital", "internet", "ki ", "glasfaser"), 8 to listOf("europa", "eu "), 9 to listOf("bundeswehr", "verteidigung", "wehr"), 10 to listOf("klima", "umwelt", "natur"), 11 to listOf("bürgerrecht", "freiheit", "gleichstell"), 12 to listOf("länder", "kommune", "gemeinde"), 13 to listOf("bahn", "straße", "verkehr", "bus", "radweg", "brücke"))
    fun deute(text: String): Absicht {
        val t = " " + text.lowercase() + " "; val tr = WORTE.map { (a, w) -> a to w.count { x -> if (x.length <= 3) t.contains(Regex("[^a-zäöüß]${Regex.escape(x.trim())}[^a-zäöüß]")) else t.contains(x) } }.filter { it.second > 0 }.sortedByDescending { it.second }
        val f = THEMEN.entries.firstOrNull { (_, w) -> w.any { t.contains(it) } }?.key
        val ton = when { listOf("idiot", "dumm", "lüg", "versager", "unfähig", "schäm", "halt den").any { t.contains(it) } -> "schroff"; listOf("bitte", "danke", "lieb", "freu", "gern", "herzlich").any { t.contains(it) } -> "herzlich"; t.count { it == '!' } > 1 -> "drängend"; else -> "sachlich" }
        val art = if (ton == "schroff") "angriff" else tr.firstOrNull()?.first ?: if (f != null) "thema" else if (t.contains("?")) "frage" else "offen"
        return Absicht(if (art in setOf("smalltalk", "position", "offen") && f != null) "thema" else art, ton, f, if (tr.isEmpty() && f == null) 25 else (60 + (tr.firstOrNull()?.second ?: 1) * 15).coerceAtMost(95))
    }

    fun schreibe(s: Spielstand, id: String, text: String, absicht: Absicht): String {
        val p = s.personen[id] ?: return "Diese Person ist nicht mehr erreichbar."; val t = thread(s, id); if (t.heute != s.tag) { t.heute = s.tag; t.heuteAnzahl = 0 }
        t.nachrichten += Nachricht(s.tag, true, text.take(400)); t.ungelesen = 0; t.heuteAnzahl++; kuerze(t)
        val b = p.beziehung ?: if (p.kreis == Kreis.POLITIK) Netzwerk.neu(s, p) else Personal.kenne(s, p, 40, 34); if (!p.real) { if (b.stufe == 0) { b.stufe = Netzwerk.BEKANNT; b.seit = s.tag; b.begegnungen++ }; p.zuletzt = s.tag }
        if (t.heuteAnzahl > 5) { t.nachrichten += Nachricht(s.tag, false, if (p.real) "Für heute ist der Austausch beendet." else "Lass uns morgen weiterreden, ich muss jetzt los.", hinweis = p.real); return "" }
        if (p.real) { oeffentlich(s, p, t, absicht); return "" }
        if (!s.chance(erreichbarkeit(s, p) / 100.0) && t.heuteAnzahl == 1 && p.kreis == Kreis.POLITIK) { s.story.ketten += "antwort:$id:${absicht.art}:${absicht.ton}:${absicht.feld ?: -1}:${absicht.sicherheit}" to s.tag + s.zwischen(1, 3); return "Noch keine Antwort. ${p.vor} ist beschäftigt." }
        antworte(s, p, absicht); return ""
    }
    fun antworte(s: Spielstand, p: Person, a: Absicht) {
        val t = thread(s, p.id); val b = p.beziehung ?: Personal.kenne(s, p); val emp = s.spieler.attr[Attr.EMPATHIE.ordinal]; val f = if (t.heuteAnzahl <= 2) 1 else 0; var zusatz = ""
        val ps = s.ich.partnerschaft?.takeIf { it.person == p.id }
        fun aend(sy: Int = 0, ve: Int = 0, re: Int = 0, ri: Int = 0, lo: Int = 0) { b.sympathie = (b.sympathie + sy).coerceIn(0, 100); b.vertrauen = (b.vertrauen + ve).coerceIn(0, 100); b.respekt = (b.respekt + re).coerceIn(0, 100); b.rivalitaet = (b.rivalitaet + ri).coerceIn(0, 100); b.loyalitaet = (b.loyalitaet + lo).coerceIn(0, 100) }
        when (a.art) {
            "smalltalk", "alltag", "offen", "frage" -> { aend(sy = f * (1 + emp / 60)); ps?.let { it.naehe = (it.naehe + f).coerceAtMost(100) } }
            "zuneigung" -> if (ps != null && ps.naehe > 40) { aend(sy = 2 * f, ve = f); ps.naehe = (ps.naehe + 2 * f).coerceAtMost(100); ps.zufrieden = (ps.zufrieden + 2 * f).coerceAtMost(100) } else aend(sy = -1)
            "dank", "lob" -> aend(sy = 2 * f, lo = f, re = f); "abschied" -> aend(sy = f)
            "entschuldigung" -> { aend(sy = 2 * f, ve = 2 * f, ri = -4 * f); ps?.let { it.zufrieden = (it.zufrieden + 4 * f).coerceAtMost(100) } }
            "kritik" -> { aend(sy = -2, re = if (b.vertrauen > 50) 2 else -1); p.merke(s.tag, "Hat dich offen kritisiert", -4) }
            "angriff" -> { aend(sy = -12, ve = -8, re = -6, ri = 10); p.merke(s.tag, "Schroffe Nachricht von dir", -14); ps?.let { it.zufrieden = (it.zufrieden - 12).coerceAtLeast(0) } }
            "thema", "position" -> { val feld = a.feld ?: (0 until 14).maxBy { kotlin.math.abs(p.pos[it]) }; val d = kotlin.math.abs(p.pos[feld] - s.spieler.pos[feld]); aend(sy = if (d < 35) f else -f, re = f, ve = if (d < 25) f else 0); zusatz = feld.toString() }
            "unterstuetzung" -> { val k = s.kandidaturen.firstOrNull { it.status == "angemeldet" }; if (k == null) zusatz = "nichts" else if (p.partei != s.spieler.partei) zusatz = "partei" else { val w = b.gesamt * 0.6 + uebereinstimmung(s, p) * 0.3 + s.spieler.attr[Attr.VERHANDLUNG.ordinal] * 0.2 - 34 + s.normal() * 8; val m = "zusage:${p.id}:${k.id}"; if (m in s.story.marken) zusatz = "schon" else if (w > 14) { s.story.marken[m] = s.tag; k.werbung += 2 + (s.hauptamt(p.id)?.typ?.rang ?: 5) / 20; aend(lo = 3); p.merke(s.tag, "Hat dir Unterstützung zugesagt", 8); zusatz = "ja" } else { s.story.marken[m] = -1; zusatz = "nein" } } }
            "treffen", "termin" -> {
                if (s.termine.any { it.status == "offen" && p.id in it.personen }) zusatz = "schon"
                else if (b.gesamt + (if (ps != null) 20 else 0) + s.normal() * 8 > (if (p.kreis == Kreis.POLITIK) 33 else 26)) {
                    var d = s.tag + 1 + s.zufall(4)
                    val gemeinsamerTag = if (ps != null) Leben.partnerAbend(s, d) else d
                    if (gemeinsamerTag == null) zusatz = "nein"
                    else {
                        d = gemeinsamerTag
                        if (ps == null && p.kreis != Kreis.POLITIK) while (d.wochentag < 4 && s.chance(0.5)) d++
                        s.termine += Termin(s.neu("t"), d, 2, "Treffen mit ${p.vor} ${p.nach}", s.waehle(listOf("Café am Markt", "Wirtshaus", "Stadtpark", "Büro")), if (ps != null) "partner" else "treffen", listOf(p.id), privat = p.kreis != Kreis.POLITIK)
                        zusatz = "ja:${WOCHENTAGE[d.wochentag]}"
                    }
                } else zusatz = "nein"
            }
            "auftrag" -> { s.termine.filter { it.status == "offen" && it.tag > s.tag }.minByOrNull { it.tag }?.let { it.vorbereitung = (it.vorbereitung + 2).coerceAtMost(6); zusatz = it.titel }; aend(re = f) }
            "presse" -> { if (s.chance(0.25 + b.gesamt / 150.0 + s.ich.bekannt / 200)) { s.termine += Termin(s.neu("t"), s.tag + s.zwischen(1, 5), 1, "Interview: ${p.beruf.substringAfter("„").substringBefore("“")}", "Redaktion", "interview", listOf(p.id)); zusatz = "ja" } else zusatz = "nein" }
        }
        val text = formuliere(s, p, a, zusatz, b); t.nachrichten += Nachricht(s.tag, false, text); t.optionen = standardoptionen(s, p); kuerze(t)
    }
    private fun formuliere(s: Spielstand, p: Person, a: Absicht, z: String, b: Beziehung): String {
        val ps = s.ich.partnerschaft?.takeIf { it.person == p.id }
        if (ps != null && a.art == "alltag") {
            val plan = Leben.partnerPlan(s)
            val arbeit = if ("Arbeit" in plan) "Heute steht Arbeit an." else "Heute habe ich frei von der Arbeit."
            val abend = when {
                plan.getOrNull(2) != "Frei" -> "Am Abend habe ich schon etwas vor: ${plan.getOrNull(2)}."
                s.ich.belegt and 4 != 0 -> "Schade, dass dein Abend schon belegt ist."
                else -> "Heute Abend hätten wir beide Zeit, wenn du magst."
            }
            return "$arbeit $abend"
        }
        val kreis = if (s.ich.partnerschaft?.person == p.id && s.ich.partnerschaft?.stufe in Leben.PAARSTUFEN) "PARTNER" else p.kreis.name; val schl = if (z.startsWith("ja")) a.art + "+" else if (z in setOf("nein", "nichts", "partei", "schon")) a.art + "-" + z else a.art
        val erinnerung = p.gedaechtnis.firstOrNull { kotlin.math.abs(it.wert) >= 8 && s.tag - it.tag < 500 }
        val c = Inhalt.chat.filter { it.absicht == schl && (it.kreis == "*" || it.kreis == kreis) && b.gesamt in it.min..it.max }.ifEmpty { Inhalt.chat.filter { it.absicht == schl && it.kreis == "*" } }.ifEmpty { Inhalt.chat.filter { it.absicht == "offen" } }
        val letzte = s.threads[p.id]?.nachrichten?.filter { !it.ich }?.takeLast(4)?.map { it.text }.orEmpty()
        val alle = c.sortedByDescending { it.kreis == kreis }.let { l -> l.filter { it.kreis == l[0].kreis } }.flatMap { it.texte }; val roh = alle.map { fuelle(s, p, it, z) }; var text = s.waehle(roh.filter { it !in letzte }.ifEmpty { roh })
        if (erinnerung != null && a.art in setOf("smalltalk", "offen", "rat", "treffen") && s.chance(0.35)) text += if (erinnerung.wert > 0) " Ich habe nicht vergessen, was du für mich getan hast." else " Übrigens: Die Sache vom ${erinnerung.tag.kurz()} beschäftigt mich noch."
        return text
    }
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
            "termin", "treffen" -> { val art = Netzwerk.NACH_ID.getValue(if (b.stufe >= Netzwerk.VERTRAUT) "spaziergang" else if (b.stufe >= Netzwerk.BERUFLICH) "kaffee" else "arbeitstermin"); val r = Netzwerk.kontakt(s, p, art); if (r.ok) return; t.nachrichten += Nachricht(s.tag, false, "(Simulation) ${r.text}", hinweis = true); return }
            "thema", "position", "frage" -> { val i = a.feld ?: s.themen.indices.maxBy { s.themen[it] }; val d = kotlin.math.abs(p.pos[i] - s.spieler.pos[i]); b.respekt = (b.respekt + f).coerceAtMost(100); if (d < 35) b.sympathie = (b.sympathie + f).coerceAtMost(100); "Ihr tauscht euch über ${Feld.entries[i].titel} aus. " + if (d < 35) "In vielem liegt ihr nah beieinander." else "Ihr seht es verschieden, bleibt aber im Gespräch." }
            "dank", "lob" -> { b.sympathie = (b.sympathie + f).coerceAtMost(100); "${p.name} freut sich über die Rückmeldung." }
            "entschuldigung" -> { b.vertrauen = (b.vertrauen + 2 * f).coerceAtMost(100); b.rivalitaet = (b.rivalitaet - 4 * f).coerceAtLeast(0); "${p.name} nimmt die Entschuldigung an." }
            "unterstuetzung" -> "${p.name} hält sich bei Bewerbungen heraus. Freundschaft und Ämter bleiben getrennt."
            "zuneigung" -> "Ihr bleibt freundlich und beim Politischen. Romantische Geschichten erzählt das Spiel nur mit erfundenen Figuren."
            "kritik" -> { b.respekt = (b.respekt + if (b.vertrauen > 50) f else -f).coerceIn(0, 100); "${p.name} nimmt die Kritik zur Kenntnis." }
            else -> { b.sympathie = (b.sympathie + f).coerceAtMost(100); s.waehle(listOf("Ein kurzer, freundlicher Austausch mit ${p.name}.", "${p.name} erkundigt sich nach deiner Arbeit.", "Ihr schreibt ein paar Zeilen hin und her.")) }
        }
        t.nachrichten += Nachricht(s.tag, false, if (b.stufe < Netzwerk.BEKANNT) x else "(Simulation) $x", hinweis = true); t.optionen = standardoptionen(s, p); kuerze(t)
    }
    fun begruessung(s: Spielstand) {
        s.personen.values.firstOrNull { it.kreis == Kreis.PRIVAT && it.id != s.ich.partnerschaft?.person && it.beziehung != null }?.let { nachrichtVon(s, it, fuelle(s, it, if (s.tag.datum.dayOfYear < 15) "Frohes neues Jahr, {vor}! Was hast du dir vorgenommen?" else "Na, {vor}? Lange nichts gehört. Was hast du dir vorgenommen?")) }
        if (s.spieler.partei != null) { val a = Parteiwesen.ansprechpartner(s); nachrichtVon(s, a, fuelle(s, a, if (s.meinePartei?.eigene == true) "Am {ort} liegt es nicht. Wir haben ein Programm und acht Leute, die daran glauben. Bereitest du die Gründungsversammlung vor?" else "Hallo {vor}, nächste Woche ist Ortsversammlung. Komm vorbei, ich stelle dir ein paar Leute vor.").replace("Am ${s.gemeinden[s.ich.gemeinde]?.name} liegt es nicht. ", "")); if (s.meinePartei?.eigene != true) s.termine += Termin(s.neu("t"), (s.tag + 7).naechster(2), 2, "Ortsversammlung", s.gemeinden[s.ich.gemeinde]?.name ?: "", "versammlung", listOf(a.id), serie = 14) }
        s.ich.partnerschaft?.let { ps -> s.personen[ps.person]?.let { p -> nachrichtVon(s, p, if (ps.stufe in Leben.PAARSTUFEN) (if (s.tag.datum.dayOfYear < 15) "Schön, dass wir den Jahresanfang zusammen haben. " else "") + "Freitagabend gehört uns, ja?" else "Hey, hier ist ${p.vor}. Schön, dass wir Nummern getauscht haben.") } }
    }
    fun partnerNachricht(s: Spielstand, ps: Partnerschaft, p: Person) { val a = if (ps.stufe !in Leben.PAARSTUFEN) "von_kennenlernen" else if (ps.zufrieden < 35) "von_partner_kritisch" else if (s.ich.stress > 62) "von_partner_sorge" else "von_partner"; Inhalt.chat.filter { it.absicht == a }.flatMap { it.texte }.map { fuelle(s, p, it) }.let { l -> if (l.isNotEmpty()) nachrichtVon(s, p, frisch(s, l)) } }

    /** Wählt einen Text, den zuletzt niemand geschickt hat. */
    private fun frisch(s: Spielstand, l: List<String>): String { val alt = s.threads.values.flatMap { it.nachrichten.takeLast(6) }.filter { !it.ich && s.tag - it.tag < 240 }.map { it.text }.toSet(); return s.waehle(l.filter { it !in alt }.ifEmpty { l }) }

    /** Eigene Initiative von NPCs: Einladungen, Kritik, Glückwünsche, Bitten. */
    fun woche(s: Spielstand) {
        val bek = s.personen.values.filter { it.beziehung != null && it.aktiv && !it.real && it.id != ICH && it.id != s.ich.partnerschaft?.person }
        for (p in bek) { val b = p.beziehung!!; p.woche = wochenplan(s, p); if (b.rivalitaet > 0 && s.chance(0.2)) b.rivalitaet--
            // NPCs reagieren auch untereinander.
            if (p.kreis == Kreis.POLITIK && s.chance(0.12)) { val o = bek.filter { it.partei == p.partei && it.id != p.id && it.kreis == Kreis.POLITIK }; if (o.isNotEmpty()) { val q = s.waehle(o); val nah = 100 - (0..13).sumOf { kotlin.math.abs(p.pos[it] - q.pos[it]) } / 14; val v = ((p.netz[q.id] ?: 50) + (nah - 82) / 4 + s.zwischen(-3, 3)).coerceIn(0, 100); p.netz[q.id] = v; q.netz[p.id] = v; if (p.netz.size > 14) p.netz.remove(p.netz.keys.first()) } } }
        val w = bek.filter { (s.threads[it.id]?.ungelesen ?: 0) == 0 && s.tag - it.zuletzt > 9 }.sortedByDescending { it.beziehung!!.gesamt + s.zufall(50) }.take(if (s.chance(0.55)) 1 else if (s.chance(0.3)) 2 else 0)
        for (p in w) { val b = p.beziehung!!; val art = when { p.kreis == Kreis.POLITIK && b.rivalitaet > 45 -> "von_rivale"; p.kreis == Kreis.POLITIK && b.gesamt < 28 -> "von_kritik"; p.kreis == Kreis.POLITIK -> if (s.chance(0.5)) "von_partei" else "von_thema"; p.kreis == Kreis.STAB -> "von_stab"; p.kreis == Kreis.MEDIEN -> "von_medien"; p.kreis == Kreis.FAMILIE -> "von_familie"; else -> "von_freund" }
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
