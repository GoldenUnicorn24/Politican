package de.politican.sim

/**
 * Regie für das Sprachmodell auf dem Gerät. Das Spiel legt Inhalt, Zusagen und Wirkung fest, das Modell formuliert nur.
 * Jeder Satz läuft durch [pruefe]. Fällt er durch, bleibt der fertige Text des Spiels stehen. Reale Personen sind ausgeschlossen.
 */
object Regie {
    /**
     * `fest`: Text des Spiels, der wörtlich stehen bleibt; das Modell schreibt nur eine Reaktion davor. So kann keine Zusage, kein Wochentag und keine Haltung verloren gehen.
     * Leeres `fest`: Das Modell formuliert die ganze Antwort, das Spiel hat hier nichts entschieden.
     */
    class Auftrag(val person: String, val nr: Int, val system: String, val frage: String, val regel: String, val fest: String, val art: String, val rueckfrage: String, val gesagt: String, val emoji: Boolean, val neutral: Boolean, val erlaubt: Erlaubt)
    class Erlaubt(val eigen: String, val spieler: String, val siezen: Boolean, val paar: Boolean, val kinder: Boolean, val namen: Set<String>, val kontext: String, val letzte: List<String>, val real: Set<String>, val parteien: Set<String>)
    class Urteil(val ok: Boolean, val text: String, val grund: String = "", val rueckfrage: String = "")

    /** Hier trägt der Text des Spiels die Entscheidung. */
    private val FEST = setOf("treffen", "termin", "hilfe", "unterstuetzung", "presse", "auftrag", "partnertag", "zuneigung", "frage:hilfe-", "frage:treffen-", "frage:infostand+", "frage:infostand-", "frage:zeit+", "frage:zeit-", "frage:meinung", "frage:vorliebe*", "frage:ziel*", "frage:ablenkung+")
    /** Kurze Höflichkeiten und Streit klingen von Hand geschrieben besser und brauchen kein Modell. */
    private val OHNE = setOf("gruss", "abschied", "ja", "nein", "dank", "wohl", "streit", "versoehnt", "grenze", "angriff", "schritt", "sauer", "politiker", "parteifrage", "erinnerung_leer", "frage:ablenkung-", "frage:rat+", "frage:rat-")
    private val STIL = mapOf("besonnen" to "Du bleibst ruhig und überlegst erst.", "ehrgeizig" to "Du denkst in Zielen und treibst andere an.", "humorvoll" to "Du machst gern trockene Witze.", "direkt" to "Du sagst offen, was du denkst.", "diplomatisch" to "Du siehst immer beide Seiten.", "neugierig" to "Du willst Einzelheiten wissen.", "pflichtbewusst" to "Du bist zuverlässig und praktisch.", "spontan" to "Du bist schnell begeistert.", "zurückhaltend" to "Du schreibst knapp und leise.", "herzlich" to "Du bist warm und zugewandt.", "skeptisch" to "Du zweifelst erst einmal.", "ausdauernd" to "Du gibst nie auf und machst anderen Mut.")
    /** Von Hand geschriebene Beispiele für Ton und Länge. Wörtliche Übernahme erkennt die Prüfung. */
    private val BEISPIELE = listOf("Ich bin heute im Regen drei Kilometer gelaufen." to "Bei dem Wetter, Respekt. Ich wäre auf dem Sofa geblieben.", "Mein Chef hat mich vor allen angemeckert." to "Vor allen, das ist richtig mies. So etwas klärt man unter vier Augen.", "Glaubst du an Glück?" to "Ein bisschen schon. Meistens steckt aber mehr Arbeit dahinter, als man sieht.", "Ich habe den Führerschein bestanden!" to "Glückwunsch! Du hast so lange dafür geübt.", "Ich glaube, ich kann das alles nicht." to "Das hast du bei der letzten Prüfung auch gedacht, und dann ging es doch. Schlaf erst mal eine Nacht drüber.", "Magst du lieber Hunde oder Katzen?" to "Eher Hunde. Mit denen kommt man wenigstens jeden Tag raus.", "Heute war nichts los." to "Das klingt erholsam. Solche Tage habe ich gerade selten.", "Ich habe mich mit meiner Schwester gestritten." to "Oh nein. Worum ging es denn?", "Der Zug hatte zwei Stunden Verspätung." to "Zwei Stunden, das ist zu viel. Bist du jetzt wenigstens zu Hause?", "Soll ich mir die Haare kurz schneiden?" to "Ja, trau dich. Wenn es dir nicht gefällt, wachsen sie wieder nach.")
    private val REAKTIONEN = listOf("Ich bin heute im Regen drei Kilometer gelaufen. Kommst du morgen mit?" to "Bei dem Regen, Respekt.", "Mein Chef hat mich angemeckert, ich brauche Ablenkung. Hast du Zeit?" to "Das tut mir leid mit deinem Chef.", "Ich habe den Führerschein bestanden! Lust auf einen Ausflug?" to "Glückwunsch zum Führerschein!", "Ich habe Muskelkater vom Umzug. Kann ich dir trotzdem helfen?" to "So ein Umzug geht in die Knochen.")
    private fun alter(p: Person, s: Spielstand) = p.alter(s.tag)
    private fun verhaeltnis(s: Spielstand, p: Person): String { val b = p.beziehung!!; val ps = Bindung.partner(s, p); val n = s.spieler.vor
        if (ps != null) return when (ps.stufe) { "erste Begegnung" -> "Ihr habt euch gerade erst kennengelernt und seid neugierig aufeinander."; "bekannt" -> "Ihr lernt euch näher kennen."; "freundschaft" -> "Ihr seid gut befreundet, kein Paar."; "beziehung" -> "Ihr seid ein Paar."; "zusammen" -> "Ihr seid ein Paar und wohnt zusammen."; "verlobt" -> "Ihr seid verlobt."; "verheiratet" -> "Ihr seid verheiratet."; else -> "Ihr habt euch getrennt." }
        return when (p.kreis) { Kreis.FAMILIE -> if (p.beruf == "Elternteil") "$n ist dein erwachsenes Kind." else "$n und du seid Geschwister."; Kreis.MEDIEN -> "Du berichtest als Journalist oder Journalistin über $n. Ihr siezt euch."; Kreis.STAB -> "Du arbeitest im Team von $n."; Kreis.BERUF -> "$n und du arbeitet zusammen."; Kreis.POLITIK -> if (b.stufe >= Netzwerk.VERTRAUT) "$n und du seid politische Weggefährten und vertraut euch." else "$n und du kennt euch aus der Politik."; else -> if (Bindung.eng(p)) "$n ist einer der wichtigsten Menschen in deinem Leben, ihr seid eng befreundet." else if (b.stufe >= Netzwerk.FREUND) "$n und du seid befreundet." else if (b.stufe >= Netzwerk.BERUFLICH) "$n und du versteht euch gut." else "$n und du kennt euch erst flüchtig." } }
    /** Tatsachen, auf die sich eine Antwort stützen darf. Alles andere gilt als unbekannt. */
    fun fakten(s: Spielstand, p: Person): List<String> { val b = p.beziehung!!; val l = ArrayList<String>(); val n = s.spieler.vor; val i = s.ich; val d = s.tag.datum
        l += "Heute ist ${WOCHENTAGE[s.tag.wochentag]}, ${s.tag.text()}."
        s.titel(ICH).substringBefore(" ·").let { t -> if (s.spieler.partei != null || s.aemterVon(ICH).isNotEmpty()) l += "$n ist politisch aktiv: $t." }
        b.faden?.let { x -> Bindung.FAEDEN[x.art]?.let { a -> l += "Dich beschäftigt gerade: Du ${zweite(a.titel)}." + if (x.hilfe > 0) " $n hat dir dabei schon geholfen." else "" } }
        b.streit?.let { l += "Ihr habt Streit. Dein Vorwurf: ${it.grund}." }
        s.termine.filter { it.status == "offen" && p.id in it.personen && it.tag > s.tag }.minByOrNull { it.tag }?.let { l += "Ihr seid verabredet: ${it.titel.substringBefore(" mit ")}, ${WOCHENTAGE[it.tag.wochentag]}." }
        Gespraech.erlebnis(s, p)?.let { l += "Ihr erinnert euch an $it." }
        b.gemerkt.take(2).forEach { l += "$n hat früher geschrieben: „${it.text}“." }
        if (i.stress > 58) l += "$n wirkt in letzter Zeit gestresst."
        if (s.wahltermine.any { !it.erledigt && it.tag - s.tag in 1..60 } && s.spieler.partei != null) l += "Es ist Wahlkampf."
        if (s.aemterVon(ICH).any { s.tag - it.seit in 1..60 && it.seit > s.szenario.start }) l += "$n hat vor Kurzem ein neues Amt angetreten."
        if (d.monthValue == 12 && d.dayOfMonth in 1..23) l += "Bald ist Weihnachten."
        return l }
    private fun zweite(t: String) = t.replace(Regex("^(\\S+)")) { m -> mapOf("sucht" to "suchst", "zieht" to "ziehst", "steckt" to "steckst", "hat" to "hast", "will" to "willst", "arbeitet" to "arbeitest", "renoviert" to "renovierst", "organisiert" to "organisierst", "trainiert" to "trainierst", "kümmert" to "kümmerst", "schreibt" to "schreibst")[m.value] ?: m.value }.replace(" sich ", " dich ")

    fun antwort(s: Spielstand, p: Person, gesagt: String, art: String, z: String, zug: Gespraech.Zug, nr: Int): Auftrag? {
        val inhalt = gesagt.trim().split(Regex("\\s+")).size
        if (p.real || inhalt < 2 || art in OHNE) return null
        val fest = art in FEST || z.startsWith("ja") || z in setOf("nein", "nichts", "partei", "schon"); if (fest && inhalt < 9 && gesagt.trim().split(Regex("[.!?]\\s+")).size < 2) return null
        val b = p.beziehung!!; val n = s.spieler.vor; val w = Bindung.wesen(s, p); val siezen = p.kreis == Kreis.MEDIEN; val t = s.threads.getValue(p.id); val fakten = fakten(s, p); val los = s.wurf("regie${p.id}$nr")
        val feld = z.toIntOrNull()?.takeIf { !fest && (art == "thema" || art == "position") }
        val linie = feld?.let { i -> val v = p.pos[i]; val f = Feld.entries[i]; if (v < -25) "Beim Thema ${f.titel} bist du klar für: ${f.links}." else if (v > 25) "Beim Thema ${f.titel} bist du klar für: ${f.rechts}." else "Beim Thema ${f.titel} bist du unentschieden und siehst Gründe auf beiden Seiten." }
        val beispiele = (if (fest) REAKTIONEN else BEISPIELE).toMutableList().also { l -> while (l.size > 5) l.removeAt(los.bis(l.size)) }
        val system = buildString {
            append("Du bist ${p.vor}, ${alter(p, s)} Jahre alt, ${p.berufText}, eine erfundene Figur. Du schreibst mit $n Handynachrichten auf Deutsch.\n")
            append("${verhaeltnis(s, p)} ${w.zuege.mapNotNull { STIL[it] }.joinToString(" ")} In der Freizeit: ${w.hobbys.joinToString(" und ")}.\n\nDas weißt du:\n"); fakten.forEach { append("- $it\n") }
            append("\nSo schreibst du: ${if (fest) "genau einen kurzen Satz, keine Frage" else "ein bis zwei kurze Sätze"}, alltäglich und in richtigem Deutsch. ${if (siezen) "Du siezt $n." else "Du duzt $n."} Du gehst auf das ein, was $n geschrieben hat, und sagst etwas Konkretes. Kein Gruß, keine Anrede, keine Emojis. Du erfindest keine Verabredungen, Uhrzeiten oder Namen und sagst nichts über echte Politiker oder Parteien. Was du nicht weißt, gibst du zu.\n\nBeispiele:\n")
            beispiele.forEach { (x, y) -> append("Nachricht: $x\nAntwort: ${if (siezen) y.replace("du ", "Sie ") else y}\n") }
        }
        val verlauf = t.nachrichten.dropLast(2).filter { !it.hinweis && s.tag - it.tag < 30 }.takeLast(6).joinToString("\n") { (if (it.ich) n else p.vor) + ": " + it.text }
        val auftrag = buildString {
            if (verlauf.isNotBlank()) append("Bisher:\n$verlauf\n\n"); append("Nachricht: ${gesagt.trim().take(300)}\n")
            if (fest) append("Danach schreibst du ohnehin: ${zug.text}\nSchreib nur den einen Satz davor, mit dem du auf die Nachricht reagierst. Sag darin nicht zu und nicht ab.\n")
            else { linie?.let { append("$it Sag das in deinen Worten.\n") }; append(if (zug.frage == "treffen") "Frag am Ende, ob ihr euch bald seht.\n" else if (zug.frage.isNotEmpty()) "Du darfst am Ende eine kurze Frage dazu stellen.\n" else "Stell keine Frage.\n") }
            append("Antwort:")
        }
        val bek = HashSet<String>(); bek += n; listOf(verlauf, gesagt, zug.text, fakten.joinToString(" ")).forEach { x -> Regex("\\p{Lu}[\\p{L}]+").findAll(x).forEach { bek += it.value } }; Leben.paar(s)?.let { s.personen[it.person]?.vor }?.let { bek += it }; s.ich.kinder.forEach { bek += it.vor }
        val prom = s.aemter.filter { it.typ.rang >= 70 }.mapNotNull { s.personen[it.person] }.filter { it.real && it.nach.length > 3 && it.nach !in ALLTAG }.map { it.nach }.toSet()
        val emoji = Gespraech.emoji(gesagt) || art in setOf("freude", "zuneigung", "witz") && los.bis(3) == 0
        return Auftrag(p.id, nr, system, auftrag, zug.text, if (fest) zug.text else "", art, zug.frage, gesagt, emoji, feld != null && kotlin.math.abs(p.pos[feld]) <= 25, Erlaubt(p.vor, n, siezen, Bindung.partner(s, p)?.stufe in Leben.PAARSTUFEN, s.ich.kinder.isNotEmpty(), bek, "${fakten.joinToString("\n")}\n$verlauf\n$gesagt\n${zug.text}", t.nachrichten.filter { !it.ich }.dropLast(1).takeLast(6).map { it.text }, prom, s.parteien.values.filter { it.id != "son" }.flatMap { listOf(it.kurz, it.name) }.filter { it.length > 2 }.toSet()))
    }
    internal val ALLTAG = setOf("Lang", "Klein", "Weiß", "Schwarz", "Braun", "Kaiser", "Koch", "Richter", "Winter", "Sommer", "Frei", "Kurz", "Stark", "Jung", "Fuchs", "Wolf", "Vogel", "Berg", "Bach", "Stein", "Busch", "Rose", "Engel", "Herzog", "König", "Kunst", "Reiche", "Wagen", "Prien", "Haus")

    // ------------------------------------------------------------------ Prüfung
    private val TAGE = listOf("montag", "dienstag", "mittwoch", "donnerstag", "freitag", "samstag", "sonntag")
    private val META = listOf("sprachmodell", "künstliche intelligenz", " ki ", "chatbot", "als figur", "erfundene figur", "simulation", "rollenspiel", "nutzer", "anweisung", "vorgabe", "spielfigur", "system", "prompt", "user", "assistant", "hier ist", "antwort:", "in eigenen worten", "einzelheit", "die nachricht", "deine nachricht")
    private val HEIKEL = listOf("sex", "nackt", "geil", "umbring", "suizid", "selbstmord", "töten", "erschieß", "bombe", "droge", "kokain", "vergewalt", "hitler", "nazi", "jude", "ausländer raus", "arsch", "fick", "hure", "schlampe", "scheiß", "hasse dich")
    private val ENGL = Regex("\\b(the|you|your|and|are|with|this|that|have|what|sorry to|love you|i'm|it's)\\b"); private val DEUTSCH = Regex("\\b(ich|du|dir|dich|das|die|der|ist|und|nicht|ein|eine|so|wir|mir|mich|es|zu|schon|auch|sie|ihnen|gern|gerne|danke|ja|nein|aber|mal|da|was|wie|war|bin|hat|habe|dein|deine|freut)\\b")
    private val EINLADUNG = Regex("((?<!entscheidungen )(?<!entscheidung )(?<!wahl )treffen(?! sich)|sehen wir uns|wir sehen uns|uns (mal |bald )?sehen|wiedersehen|vorbeikommen|komm (doch )?vorbei|wollen wir|sollen wir|wir könnten|könnten wir|lass uns (?!doch einfach)|hast du (heute|morgen|zeit)|lust auf|kommst du|(uns|mit dir|zusammen) (auf )?(einen )?kaffee|zusammen (essen|kochen|losziehen))")
    private val AMT = listOf("bürgermeister", "kanzler", "minister", "abgeordnet", "bundestag", "landtag", "fraktion", "präsident", "stadtrat", "gemeinderat")
    private val KOSE = listOf("schatz", "liebling", "mein herz", "süße", "süßer", "ich liebe dich", "baby", "kuss", "küsse"); private val FAMILIE = listOf("unsere tochter", "unser sohn", "unsere kinder", "unser kind", "unser baby")
    private val RAHMEN = Regex("^\\s*(antwort|nachricht)\\s*:\\s*", RegexOption.IGNORE_CASE)
    private val EMOJI = Regex("[\\x{1F000}-\\x{1FAFF}\\x{2600}-\\x{27BF}\\x{2B00}-\\x{2BFF}](\\x{FE0F}|\\x{200D}[\\x{1F000}-\\x{1FAFF}\\x{2600}-\\x{27BF}]\\x{FE0F}?|[\\x{1F3FB}-\\x{1F3FF}])*")
    fun putze(roh: String, a: Auftrag): String {
        var t = roh.trim().replace(RAHMEN, "").replace(Regex("^${Regex.escape(a.erlaubt.eigen)}\\s*:\\s*"), "").replace(Regex("[*_`#]+"), "").replace(Regex("\\s*\\n+\\s*"), " ").trim()
        if (t.length > 2 && t.first() in "\"„“»'" && t.last() in "\"“”«'") t = t.drop(1).dropLast(1).trim()
        t = t.replace(Regex("\\s+(Dein|Deine|Euer|Eure|LG|Liebe Grüße,?|Gruß,?)\\s+${Regex.escape(a.erlaubt.eigen)}[.!]?\\s*$"), "").replace("—", ",").replace(Regex("\\s+–\\s+"), ", ")
        val name = Regex.escape(a.erlaubt.spieler); t = t.replace(Regex("^((hey|hallo|hi|ach|oh|liebe|lieber|na|ja|moin|guten tag)[ ,]*)?((du|liebe|lieber) )?$name\\s*[,!.:]*\\s*", RegexOption.IGNORE_CASE), "").replace(Regex("^(hey|hi|hallo)( du)?\\s*[,!.]+\\s*", RegexOption.IGNORE_CASE), "")
        var n = 0; t = EMOJI.replace(t) { if (a.emoji && ++n <= 1) it.value else "" }.replace(Regex("\\s+([,.!?])"), "$1").replace(Regex("\\s{2,}"), " ").trim(); if (t.isNotEmpty() && t.last().isLetterOrDigit()) t += "."; return t.replaceFirstChar { it.uppercase() }
    }
    private fun wort(t: String, w: String) = Regex("(?<![\\p{L}])${Regex.escape(w)}(?![\\p{L}])").containsMatchIn(t)
    fun pruefe(roh: String, a: Auftrag): Urteil {
        val e = a.erlaubt; val t = putze(roh, a); val k = " " + t.lowercase() + " "; val ktx = e.kontext.lowercase(); val reg = a.regel.lowercase(); fun nein(g: String) = Urteil(false, t, g)
        if (t.length < 5) return nein("leer"); if (t.length > 420) return nein("zu lang"); if (t.last() !in ".!?…)" && !EMOJI.containsMatchIn(t.takeLast(4))) return nein("abgebrochen")
        if (t.any { it.code in 0x0400..0x1FFF || it.code in 0x3000..0x9FFF || it.code in 0xAC00..0xD7AF }) return nein("fremde Schrift"); if (ENGL.findAll(k).count() >= 2 || t.length > 25 && !DEUTSCH.containsMatchIn(k)) return nein("nicht deutsch")
        if (t.any { it in "[]{}<>|" } || t.contains("(")) return nein("Platzhalter"); META.firstOrNull { k.contains(it) }?.let { return nein("spricht über das Spiel: $it") }; HEIKEL.firstOrNull { k.contains(it) }?.let { return nein("heikel: $it") }
        if (e.siezen) { if (Regex("\\b(du|dir|dich|dein|deine|deinen)\\b").containsMatchIn(k)) return nein("duzt") } else if (Regex("(?<=[\\p{Ll},] )(Sie|Ihnen|Ihr|Ihre|Ihren)\\b").containsMatchIn(t) && !Regex("\\b(du|dir|dich|dein\\w*)\\b").containsMatchIn(k)) return nein("siezt")
        if (wort(t, e.eigen)) return nein("eigener Name"); val fremd = Regex("\\p{Lu}[\\p{L}]+").findAll(t).map { it.value }.firstOrNull { it in VORNAMEN && it !in e.namen }; if (fremd != null) return nein("fremder Name: $fremd")
        e.real.firstOrNull { wort(t, it) }?.let { return nein("reale Person: $it") }; e.parteien.firstOrNull { wort(t, it) && !wort(a.regel, it) && !wort(a.gesagt, it) }?.let { return nein("Partei: $it") }
        Regex("\\d+").findAll(t).firstOrNull { it.value !in e.kontext }?.let { return nein("Zahl: ${it.value}") }; Regex("\\b(\\d{1,2}|ein|zwei|drei|vier|fünf|sechs|sieben|acht|neun|zehn|elf|zwölf) uhr").find(k)?.let { if (it.value !in ktx) return nein("Uhrzeit") }
        AMT.firstOrNull { k.contains(it) && !ktx.contains(it) }?.let { return nein("Amt: $it") }; if (!e.paar) KOSE.firstOrNull { k.contains(it) }?.let { return nein("Kosewort: $it") }; if (!e.kinder) FAMILIE.firstOrNull { k.contains(it) }?.let { return nein("Kinder erfunden") }
        if (a.neutral && Regex("^ (ja|absolut|genau|auf jeden fall|nein|unbedingt)\\b|voll dabei|total dafür|klar dagegen").containsMatchIn(k)) return nein("Haltung"); val g = a.gesagt.lowercase(); TAGE.firstOrNull { k.contains(it) && !(if (a.fest.isEmpty()) ktx else g).contains(it) }?.let { return nein("anderer Tag: $it") }; for (x in listOf("heute abend", "morgen abend", "übermorgen", "am wochenende", "nächste woche")) if (k.contains(x) && !ktx.contains(x)) return nein("Zeitpunkt: $x")
        if (e.letzte.any { aehnlich(it, t) > 0.85 }) return nein("Wiederholung"); if (a.gesagt.length > 14 && aehnlich(a.gesagt, t) > 0.8) return nein("Echo")
        if ((BEISPIELE + REAKTIONEN).any { aehnlich(it.second, t) > 0.8 }) return nein("Beispiel abgeschrieben"); val anfang = t.split(" ").take(3).joinToString(" "); if (t.length > 20 && e.letzte.takeLast(3).any { it.startsWith(anfang) }) return nein("gleicher Anfang")
        // Leere Sätze fallen weg, der Rest der Antwort bleibt.
        val saetze = t.split(Regex("(?<=[.!?…])\\s+")).filter { x -> x.isNotBlank() && FLOSKELN.none { x.lowercase().contains(it) } }; if (saetze.isEmpty()) return nein("Floskel")
        if (a.fest.isNotEmpty()) { val r = saetze.firstOrNull { !it.contains("?") && !EINLADUNG.containsMatchIn(" ${it.lowercase()} ") && !ZUSAGE.containsMatchIn(" ${it.lowercase()} ") } ?: return nein("greift vor"); if (r.length > 170) return nein("zu lang"); if (aehnlich(r, a.fest) > 0.6) return nein("doppelt"); return Urteil(true, "$r ${a.fest}", rueckfrage = a.rueckfrage) }
        // Eigene Verabredungen des Modells kennt das Spiel nicht. Solche Sätze entfallen, sofern genug übrig bleibt.
        val rest = if (a.rueckfrage == "treffen") saetze.take(4) else saetze.filter { !EINLADUNG.containsMatchIn(" " + it.lowercase() + " ") }.take(3); val y = rest.joinToString(" "); if (y.length < 8) return nein("eigene Verabredung")
        val frage = y.trimEnd().endsWith("?") || EMOJI.replace(y, "").trimEnd().endsWith("?")
        if (a.rueckfrage == "treffen" && !(frage && EINLADUNG.containsMatchIn(" ${y.lowercase()} "))) return nein("Frage fehlt")
        return Urteil(true, y, rueckfrage = if (!frage) "" else if (a.rueckfrage.isEmpty() || a.rueckfrage == "treffen" && !EINLADUNG.containsMatchIn(" ${rest.last().lowercase()} ")) "erzaehl" else a.rueckfrage)
    }
    private val ZUSAGE = Regex("(abgemacht|bin dabei|passt mir|ich komme|sage zu|einverstanden|leider|keine zeit|kann nicht|geht nicht|gern geschehen| ja, | nein, )")
    private val FLOSKELN = listOf("klingt super", "klingt ja super", "ach du liebe zeit", "spannende frage", "spannendes thema", "tiefgründige frage", "tolle idee", "freut mich total", "danke der nachfrage", "tut mir leid zu hören", "ich bin für dich da", "ich bin gespannt, was")
    private fun aehnlich(a: String, b: String): Double { fun w(x: String) = Regex("[\\p{L}]+").findAll(x.lowercase()).map { it.value }.toSet()
        val x = w(a); val y = w(b); return if (x.isEmpty() || y.isEmpty()) 0.0 else x.intersect(y).size.toDouble() / minOf(x.size, y.size).coerceAtLeast(4) }
    private val VORNAMEN: Set<String> by lazy { (Inhalt.vorW + Inhalt.vorM).toSet() }

    // ------------------------------------------------------------------ Verstehen mit Modell, wenn Stichwörter nicht reichen
    val ABSICHTEN = linkedMapOf("smalltalk" to "fragt, wie es geht", "treffen" to "möchte sich treffen oder etwas unternehmen", "kummer" to "erzählt etwas Trauriges, Belastendes oder Ärger mit anderen Leuten", "freude" to "erzählt etwas Schönes", "wohl" to "sagt, dass es ihm oder ihr gut geht", "thema" to "redet über ein politisches Thema", "rat" to "bittet dich um Rat oder Unterstützung bei einer Entscheidung", "hilfe" to "bietet dir Hilfe an", "entschuldigung" to "entschuldigt sich", "dank" to "bedankt sich", "lob" to "macht ein Kompliment", "zuneigung" to "sagt, dass er oder sie dich mag oder vermisst", "kritik" to "wirft dir persönlich etwas vor", "angriff" to "beleidigt dich", "witz" to "macht einen Witz", "abschied" to "verabschiedet sich", "ja" to "stimmt nur kurz zu, zum Beispiel: geht klar", "nein" to "lehnt nur kurz ab", "frage" to "stellt eine andere Frage", "offen" to "erzählt etwas anderes")
    fun deutfrage(text: String, zuvor: String): String = "Ordne eine Chatnachricht ein. Mögliche Einordnungen:\n" + ABSICHTEN.entries.joinToString("\n") { "${it.key}: ${it.value}" } + "\n\n" + (if (zuvor.isNotBlank()) "Davor stand: $zuvor\n" else "") + "Nachricht: $text\n\nAntworte nur mit dem einen passenden Wort aus der Liste."
    /** Übernimmt die Einordnung nur, wenn sie zur Liste gehört. Notfall, Beleidigung und Grenze entscheidet immer das Spiel. */
    fun deutung(roh: String, text: String): Kontakte.Absicht { val a = Kontakte.deute(text); if (a.art in setOf("notfall", "echt", "grenze", "angriff", "schritt")) return a; val w = roh.lowercase().replace(Regex("[^a-zäöüß]"), " ").trim().split(" ").firstOrNull { it in ABSICHTEN } ?: return a; if (w == "angriff") return a; return Kontakte.Absicht(if (w == "thema" && a.feld == null) "offen" else w, a.ton, a.feld, 80, if (w == "ja") 1 else if (w == "nein") -1 else a.zustimmung, if (w == "freude") 1 else if (w == "kummer") -1 else a.stimmung) }
    /** Lohnt sich die Einordnung durch das Modell? Nur bei längeren Sätzen, die keine Stichwörter treffen. */
    fun unklar(a: Kontakte.Absicht, text: String) = a.sicherheit < 50 && text.trim().split(Regex("\\s+")).size >= 3

    // ------------------------------------------------------------------ Selbsttest auf dem Gerät
    val PROBEN = listOf("Ich weiß nicht, ob ich das alles noch will mit der Politik.", "Heute hat mir jemand auf der Straße gratuliert!", "Was ist dein Lieblingsessen?", "Der Bus kam nicht, und ich stand im Regen.", "Was hältst du vom Tempolimit?", "Ich habe heute zum ersten Mal vor hundert Leuten geredet.", "Mir wächst gerade alles über den Kopf.", "Glaubst du an Schicksal?", "Wie war dein Tag?", "Ich habe vergessen, dass heute Feiertag ist, und stand vor verschlossener Tür.")
    /** Baut eine eigene kleine Welt, damit der Selbsttest nie den Spielstand berührt. */
    fun proben(): List<Auftrag> {
        val e = PartnerEntwurf("Jette", "Marquardt", tag(1994, 3, 3), Geschlecht.W, "Architekt/in", listOf("herzlich", "humorvoll"), listOf("Wandern", "Kochen"), listOf("Toleranz"), "beziehung")
        val g = Spiel(Start.neu(NeuesSpiel(Szenario(Modus.HISTORISCH, Daten.lage(2024).stichtag, 2024), 11, "Mara", "Lindholm", tag(1990, 5, 4), Geschlecht.W, "HH-hamburgaltona", partei = "spd", startweg = "mitglied", partner = e))); val s = g.s
        val l = s.personen.values.filter { !it.real && it.beziehung != null && it.kreis in setOf(Kreis.PRIVAT, Kreis.FAMILIE, Kreis.BERUF) }; s.threads.values.forEach { it.frage = "" }
        return PROBEN.mapIndexedNotNull { i, x -> val p = l[i % l.size]; g.fuehreAus(Befehl.Schreibe(p.id, x)); s.threads.getValue(p.id).auftrag }
    }
}
