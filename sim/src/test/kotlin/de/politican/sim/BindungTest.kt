package de.politican.sim

import org.junit.Assert.*
import org.junit.Test

/** Beziehungen zu erfundenen Figuren und Gespräche ohne Sprachmodell. */
class BindungTest {
    private fun jette(seed: Long = 21, stufe: String = "bekannt"): Spiel { val e = Neu.partner(); return Neu.spiel(seed, partner = PartnerEntwurf("Jette", "Marquardt", tag(2005, 3, 3), Geschlecht.W, "Studiert Architektur", listOf("herzlich", "neugierig"), listOf("Wandern", "Kochen"), e.werte, stufe)) }
    private fun freund(s: Spielstand) = s.personen.values.first { it.kreis == Kreis.PRIVAT && it.beziehung != null && it.id != s.ich.partnerschaft?.person }
    private fun frisch(s: Spielstand) { s.ich.energie = 95; s.ich.belegt = 0; s.ich.krankBis = 0; s.ich.konto = 9000.0 }

    @Test fun `Partnerfigur bleibt trotz voller Sympathie nicht auf Bekannt stehen`() {
        val g = jette(); val s = g.s; val p = s.personen.getValue(s.ich.partnerschaft!!.person); val b = p.beziehung!!; b.sympathie = 100; b.vertrauen = 86; b.respekt = 59; b.stufe = 1
        // Alter Spielstand: Die Stufe war hängen geblieben.
        val h = Spiel(Speicher.lies(Speicher.schreibe(s))); h.s.entscheidungen.clear(); repeat(12) { h.fuehreAus(Befehl.Schreibe(p.id, "Wie war dein Tag?")); h.s.entscheidungen.clear(); h.tagBeenden() }
        val q = h.s.personen.getValue(p.id); assertEquals("freundschaft", h.s.ich.partnerschaft!!.stufe); assertEquals(Netzwerk.FREUND, q.beziehung!!.stufe); assertEquals("Gut befreundet", Netzwerk.stand(h.s, q)); assertTrue(Leben.moeglicheSchritte(h.s).contains("beziehung"))
    }
    @Test fun `Mit Freunden geht viel mehr als schreiben und treffen`() {
        val g = Neu.spiel(22); val s = g.s; val p = freund(s); frisch(s); val moeglich = Netzwerk.ARTEN.filter { Netzwerk.hindernis(s, p, it) == null }.map { it.id }
        for (a in listOf("anruf", "kaffee", "essen", "spaziergang", "sport", "kino", "kochen", "spieleabend", "runde", "geschenk", "tagesausflug", "wochenende", "feier", "rat", "anvertrauen", "vorstellen")) assertTrue("$a fehlt: $moeglich", a in moeglich)
        assertTrue(g.fuehreAus(Befehl.Kontakt(p.id, "anruf")).text.length > 20); frisch(s); assertTrue(g.fuehreAus(Befehl.Kontakt(p.id, "anvertrauen")).ok); val n = s.personen.size; frisch(s); assertTrue(g.fuehreAus(Befehl.Kontakt(p.id, "vorstellen")).ok); assertEquals(n + 1, s.personen.size); assertTrue(p.beziehung!!.wissen.isNotEmpty())
    }
    @Test fun `Bekanntschaft wird durch gemeinsame Zeit zur Freundschaft`() {
        val g = Neu.spiel(23); val s = g.s; val p = s.personen.values.first { it.kreis == Kreis.BERUF && it.beziehung != null }; p.beziehung!!.stufe = 1; val stufen = linkedSetOf(1); var tage = 0
        while (p.beziehung!!.stufe < 4 && tage < 400) { frisch(s); s.termine.filter { it.tag == s.tag && it.status == "offen" && p.id in it.personen }.forEach { g.fuehreAus(Befehl.TerminAntwort(it.id, true)) }; Netzwerk.ARTEN.asReversed().firstOrNull { it.persoenlich && Netzwerk.hindernis(s, p, it) == null }?.let { g.fuehreAus(Befehl.Kontakt(p.id, it.id)) }; s.entscheidungen.toList().forEach { g.fuehreAus(Befehl.Entscheide(it.id, 0)) }; g.tagBeenden(); stufen += p.beziehung!!.stufe; tage++ }
        assertEquals(setOf(1, 2, 3, 4), stufen); assertTrue("$tage", tage in 12..200); assertTrue(p.beziehung!!.verlauf.map { it.text }.toSet().size >= 4)
    }
    @Test fun `Lebensfaden laeuft weiter und Hilfe veraendert den Ausgang`() {
        fun quote(hilfe: Int): Int = (1L..60L).count { seed -> val s = Neu.spiel(seed).s; val p = freund(s); val a = Bindung.FAEDEN.getValue("stelle"); Bindung.beginne(s, p, a); p.beziehung!!.faden!!.hilfe = hilfe; repeat(90) { s.tag++; s.threads[p.id]?.ungelesen = 0; Bindung.tag(s) }; assertNull(p.beziehung!!.faden); assertTrue(s.threads.getValue(p.id).nachrichten.size >= 3); p.beziehung!!.verlauf.any { it.text.endsWith("geschafft") } }
        val ohne = quote(0); val mit = quote(3); assertTrue("$ohne $mit", ohne in 15..42 && mit > ohne + 10)
        val g = Neu.spiel(5); val s = g.s; val p = freund(s); Bindung.beginne(s, p, Bindung.FAEDEN.getValue("umzug")); assertEquals("hilfe", s.threads.getValue(p.id).frage); val v = p.beziehung!!.vertrauen
        g.fuehreAus(Befehl.Schreibe(p.id, "Klar, bin dabei!")); val t = s.termine.first { it.art == "helfen" }; assertTrue(s.threads.getValue(p.id).nachrichten.last().text.isNotBlank()); while (s.tag < t.tag) { s.entscheidungen.clear(); s.termine.removeAll { it.id != t.id }; g.tagBeenden() }; frisch(s); assertTrue(g.fuehreAus(Befehl.TerminAntwort(t.id, true)).ok); assertTrue(p.beziehung!!.faden!!.hilfe >= 1); assertTrue(p.beziehung!!.vertrauen > v)
    }
    @Test fun `Streit sperrt gemeinsame Zeit und laesst sich klaeren`() {
        val g = Neu.spiel(24); val s = g.s; val p = freund(s); frisch(s); g.fuehreAus(Befehl.Schreibe(p.id, "Du bist so ein Idiot!")); assertNotNull(p.beziehung!!.streit); assertEquals("Streit", Netzwerk.stufenname(p)); assertTrue(Netzwerk.hindernis(s, p, Netzwerk.NACH_ID.getValue("kino"))!!.contains("Streit"))
        g.fuehreAus(Befehl.Schreibe(p.id, "Und, was machst du so?")); assertNotNull(p.beziehung!!.streit); var n = 0
        while (p.beziehung!!.streit != null && n++ < 40) { s.entscheidungen.clear(); g.tagBeenden(); frisch(s); g.fuehreAus(Befehl.Schreibe(p.id, "Es tut mir wirklich leid.")); if (n % 4 == 0) g.fuehreAus(Befehl.Kontakt(p.id, "aussprache")) }; assertNull(p.beziehung!!.streit); assertTrue(p.beziehung!!.verlauf.any { it.text.contains("versöhnt") })
    }
    @Test fun `Geheimnis bewahren staerkt, verraten zerstoert`() {
        for (opt in listOf(0, 2)) { val s = (1L..40L).map { Neu.spiel(it).s }.first { x -> x.wurf("verrat${freund(x).id}").zahl() < 0.6 }; val p = freund(s); val q = s.personen.values.first { it.kreis == Kreis.PRIVAT && it.id != p.id && it.beziehung != null }; val b = p.beziehung!!; b.vertraulich += Vertrauliches("geld", s.tag, false); val v = b.vertrauen; Bindung.entscheide(s, "geheim|${p.id}|geld|${q.id}", opt); if (opt == 0) { assertTrue(b.vertrauen > v); assertNull(b.streit) } else { assertTrue(b.vertrauen < v - 10); assertNotNull(b.streit) } }
    }
    @Test fun `Eifersucht entsteht nur bei Vernachlaessigung und ist loesbar`() {
        val g = jette(25, "beziehung"); val s = g.s; val ps = s.ich.partnerschaft!!; val p = freund(s); ps.letzteZeit = s.tag; repeat(4) { Bindung.andere(s, p) }; assertTrue(ps.eifersucht < 25); ps.letzteZeit = s.tag - 20; repeat(4) { Bindung.andere(s, p) }; assertTrue(ps.eifersucht >= 42); s.entscheidungen.clear(); Bindung.woche(s)
        val d = s.entscheidungen.first { it.art == "bindung" }; assertTrue(d.text.contains(p.vor)); assertTrue(g.fuehreAus(Befehl.Entscheide(d.id, 0)).ok); assertTrue(ps.eifersucht < 10); assertTrue(s.termine.any { it.art == "partner" })
    }
    @Test fun `Eigene Gesetze bewegen Menschen, die dir nah sind`() {
        val s = Neu.spiel(26).s; val l = Bindung.kreis(s).filter { it.beziehung!!.stufe >= 2 }; val p = l[0]; val q = l[1]; val rp = p.beziehung!!.respekt; val vq = q.beziehung!!.vertrauen; Bindung.gesetz(s, "Probegesetz") { if (it.id == p.id) 80.0 else if (it.id == q.id) -80.0 else 0.0 }
        assertTrue(p.beziehung!!.respekt > rp); assertTrue(q.beziehung!!.vertrauen < vq); assertTrue(s.threads.getValue(p.id).nachrichten.last().text.contains("Probegesetz")); assertTrue(s.threads.getValue(q.id).nachrichten.last().text.contains("Probegesetz"))
    }
    @Test fun `Reale Personen bleiben ausserhalb des Privatlebens`() {
        val g = Neu.spiel(27); val s = g.s; for (p in s.personen.values.filter { it.real }.take(60)) { Netzwerk.neu(s, p).stufe = 4; assertFalse(Bindung.nah(s, p)); for (a in listOf("anvertrauen", "wochenende", "geschenk", "helfen", "runde", "vorstellen")) assertNotNull(Netzwerk.hindernis(s, p, Netzwerk.NACH_ID.getValue(a))); g.fuehreAus(Befehl.Schreibe(p.id, "Hallo, wie geht es dir?")); assertNull(s.threads.getValue(p.id).auftrag); assertTrue(s.threads.getValue(p.id).nachrichten.filter { !it.ich }.all { it.hinweis }); assertFalse(g.fuehreAus(Befehl.Formuliere(p.id, s.threads.getValue(p.id).nachrichten.last().nr, "Ich bin es wirklich.")).ok) }
    }

    // ---------------------------------------------------------------- Verstehen
    @Test fun `Freitext wird zuverlaessig eingeordnet`() {
        val soll = listOf("Hallo!" to "gruss", "Hey, wie geht's dir?" to "smalltalk", "Mir geht es heute echt schlecht" to "kummer", "Ich bin total fertig von der Sitzung" to "kummer", "Mein Tag war schlecht" to "kummer", "Heute war ein schlimmer Tag" to "kummer", "Ich hab es geschafft, ich bin gewählt!" to "freude", "Mir geht es gut, danke" to "wohl", "Hast du morgen Zeit?" to "treffen", "Erzähl mal was Neues" to "faden", "Möchtest du am Samstag vorbeikommen?" to "treffen", "Kann ich dir helfen?" to "hilfe", "Brauchst du Hilfe beim Umzug?" to "hilfe",
            "Hast du morgen Zeit für einen Kaffee?" to "treffen", "Wollen wir mal wieder was unternehmen?" to "treffen", "Lass uns ins Kino gehen" to "treffen", "Tut mir leid, dass ich mich nicht gemeldet habe" to "entschuldigung", "Das war mein Fehler, verzeih mir" to "entschuldigung", "Weißt du noch, unser Ausflug?" to "erinnerung", "Was machst du gern in deiner Freizeit?" to "hobby", "Ich vermisse dich" to "zuneigung", "Ich hab dich lieb" to "zuneigung", "Was denkst du über die Rente?" to "thema",
            "Ich finde, wir brauchen mehr Windräder" to "thema", "Was soll ich tun?" to "frage", "Was würdest du an meiner Stelle machen?" to "rat", "Du hast mich enttäuscht" to "kritik", "Du bist ein Versager" to "angriff", "Ich bin nicht dumm" to "offen", "Gute Nacht, schlaf gut" to "abschied", "Haha, sehr lustig" to "witz", "Das bleibt unter uns" to "geheimnis", "Ja, gerne!" to "ja", "Nein, leider nicht" to "nein", "Willst du mich heiraten?" to "schritt", "Ziehst du zu mir?" to "schritt", "Was ist dein Lieblingsfilm?" to "wfrage", "Ich habe heute meinen alten Lehrer getroffen" to "erzaehlt", "Bist du sauer auf mich?" to "sauer", "Bist du eine KI?" to "echt", "Ich will nicht mehr leben" to "notfall", "Wie läuft es mit dem Umzug?" to "faden", "Hast du schon gegessen? Ich habe Hunger" to "essen", "Unterstützt du mich bei der Aufstellung?" to "unterstuetzung", "Gibt es was Neues bei dir?" to "faden", "Magst du mich eigentlich?" to "beziehung", "Glückwunsch, das hast du gut gemacht!" to "lob", "Was hast du am Wochenende gemacht?" to "alltag")
        val falsch = soll.filter { (t, a) -> Gespraech.deute(t).art != a }.map { (t, a) -> "$t: ${Gespraech.deute(t).art} statt $a" }; assertTrue(falsch.joinToString("\n"), falsch.size <= 2)
    }
    @Test fun `Notfall verlaesst das Spiel und nennt echte Hilfe`() { val g = jette(); val p = g.s.ich.partnerschaft!!.person; g.fuehreAus(Befehl.Schreibe(p, "Ich will nicht mehr leben")); val n = g.s.threads.getValue(p).nachrichten.last(); assertTrue(n.hinweis && n.text.contains("0800 111 0 111")); assertNull(g.s.threads.getValue(p).auftrag) }
    @Test fun `Rueckfragen werden behalten und beantwortet`() {
        val g = Neu.spiel(28); val s = g.s; val p = freund(s); s.termine.clear(); val t = s.threads.getOrPut(p.id) { Thread(p.id) }
        Kontakte.nachrichtVon(s, p, "Freitag wäre ein Tisch frei.#treffen"); assertFalse(t.nachrichten.last().text.contains("#")); g.fuehreAus(Befehl.Schreibe(p.id, "Ja, sehr gern!")); assertTrue(s.termine.any { p.id in it.personen }); val tag = WOCHENTAGE[s.termine.first { p.id in it.personen }.tag.wochentag]; assertTrue(t.nachrichten.last().text, t.nachrichten.last().text.contains(tag))
        Kontakte.nachrichtVon(s, p, "Wie war deine Woche?#tag"); g.fuehreAus(Befehl.Schreibe(p.id, "Ziemlich mies, ehrlich gesagt.")); assertTrue(t.frage in setOf("erzaehl", "ablenkung")); g.fuehreAus(Befehl.Schreibe(p.id, "Der Kreisverband hat mich übergangen.")); assertEquals("", t.frage)
        Kontakte.nachrichtVon(s, p, "Lieber Meer oder Berge?#vorliebe"); g.fuehreAus(Befehl.Schreibe(p.id, "Eindeutig Meer")); assertTrue(p.beziehung!!.gemerkt.any { it.text == "Eindeutig Meer" }); g.fuehreAus(Befehl.Schreibe(p.id, "Ich liebe alte Krimis. Und du?")); assertTrue(p.beziehung!!.gemerkt.any { it.text.contains("alte Krimis") })
    }
    @Test fun `Lange Unterhaltung wiederholt sich kaum und laesst nichts offen`() {
        val saetze = listOf("Hallo!", "Wie geht es dir?", "Mir geht es gut.", "Was machst du gern?", "Ich bin heute müde.", "Was hältst du von der Bahn?", "Danke!", "Wie war dein Tag?", "Erzähl mal was Neues", "Hast du morgen Zeit?", "Haha", "Was soll ich machen?", "Kann ich dir helfen?", "Weißt du noch, neulich?", "Ich habe Hunger", "Bis bald!")
        for (seed in 30L..37L) { val g = jette(seed, if (seed % 2 == 0L) "beziehung" else "bekannt"); val s = g.s; for (p in listOf(s.personen.getValue(s.ich.partnerschaft!!.person), freund(s), s.personen.values.first { it.kreis == Kreis.FAMILIE && it.beziehung != null })) { for (r in 0..2) { for (x in saetze) g.fuehreAus(Befehl.Schreibe(p.id, x)); s.entscheidungen.clear(); g.tagBeenden() }
            if (seed <= 31L) println("=== ${p.name} ${p.kreis} ${Bindung.wesen(s, p).zuege}\n" + s.threads.getValue(p.id).nachrichten.joinToString("\n") { (if (it.ich) "   > " else "") + it.text })
            val a = s.threads.getValue(p.id).nachrichten.filter { !it.ich && !it.hinweis }.map { it.text }; assertTrue(a.none { it.contains('{') || it.contains('}') || it.contains('#') || it.isBlank() || it.contains("  ") }); assertTrue("Vielfalt ${a.toSet().size}/${a.size}", a.toSet().size > a.size * 0.72); assertTrue(a.zipWithNext().none { (x, y) -> x == y }) } }
    }
    @Test fun `Alle Bausteine und Daten sind vollstaendig`() {
        assertEquals(12, Bindung.FAEDEN.size); assertTrue(Bindung.MOMENTE.size >= 14); for (m in Bindung.MOMENTE) { assertTrue(m.id, m.antworten.size in 3..4); assertTrue(m.antworten.map { it.art }.toSet().size == m.antworten.size) }
        val fragen = Regex("#([a-z]+)"); val g = (Inhalt.chat.flatMap { it.texte } + Bindung.FAEDEN.values.flatMap { it.anfang + it.mitte }).mapNotNull { fragen.find(it)?.groupValues?.get(1) }.toSet(); assertEquals(setOf("tag", "treffen", "meinung", "vorliebe", "hilfe", "rat", "infostand", "zeit", "erzaehl", "ablenkung"), g)
        val s = jette().s; for (p in s.personen.values.filter { !it.real && it.beziehung != null }) for (c in Inhalt.chat) for (x in c.texte) { val y = Kontakte.fuelle(s, p, x, "3"); assertFalse(y, Regex("\\{(?!phobby|faden_lage|erinnerung|streit|amtneu|gesetz|naehe)").containsMatchIn(y)) }
        for ((k, l) in Bindung.SZENEN) assertTrue(k, l.size >= 3)
    }
    @Test fun `Lange Spiele bleiben mit Privatleben gesund und spielbar`() {
        for (seed in 1L..6L) { val g = jette(seed, "beziehung"); val s = g.s; var streit = 0; var faeden = 0; val l0 = s.termine.size; repeat(365 * 5) { s.entscheidungen.filter { it.art == "bindung" }.forEach { d -> g.fuehreAus(Befehl.Entscheide(d.id, (s.tag % d.optionen.size))) }; s.entscheidungen.filter { it.wichtig }.forEach { g.fuehreAus(Befehl.Entscheide(it.id, it.vorgabe)) }; s.threads.values.forEach { it.ungelesen = 0 }; g.weiter(1, halten = false); val k = Bindung.kreis(s); streit = maxOf(streit, k.count { it.beziehung!!.streit != null }); if (k.any { it.beziehung!!.faden != null }) faeden++ }
            assertEquals(emptyList<String>(), Pruefung.maengel(s)); assertTrue("Fäden $faeden", faeden > 300); assertTrue("Streit $streit", streit <= 3); assertTrue(s.termine.size < 80 + l0); assertTrue("Marken ${s.story.marken.size}", s.story.marken.size < 900); println("BINDUNG seed $seed: Kreis ${Bindung.kreis(s).size}, Fadentage $faeden, Streit max $streit, Größe ${Speicher.schreibe(s).size / 1024} KB") }
    }
}

/** Vorgabe und Prüfung für das Sprachmodell. Das Modell selbst läuft hier nicht; geprüft wird, dass nichts Falsches durchkommt. */
class RegieTest {
    private fun auftrag(text: String, partner: Boolean = false, vor: (Spielstand, Person) -> Unit = { _, _ -> }): Triple<Spiel, Person, Regie.Auftrag?> { val g = Neu.spiel(31, partner = if (partner) Neu.partner() else null); val s = g.s; val p = if (partner) s.personen.getValue(s.ich.partnerschaft!!.person) else s.personen.values.first { it.kreis == Kreis.PRIVAT && it.beziehung != null }; s.termine.clear(); s.threads[p.id]?.frage = ""; vor(s, p); g.fuehreAus(Befehl.Schreibe(p.id, text)); return Triple(g, p, s.threads.getValue(p.id).auftrag) }

    @Test fun `Freie Antworten werden geprueft`() {
        val a = auftrag("Ich weiß nicht, ob ich das alles noch will mit der Politik.").third!!; assertEquals("", a.fest); fun ok(t: String) = Regie.pruefe(t, a)
        assertTrue(ok("Das ist eine große Entscheidung. Lass dir ruhig Zeit damit.").ok); assertEquals("Lass dir ruhig Zeit damit.", ok("Hey Mara, lass dir ruhig Zeit damit 😊").text); assertEquals("erzaehl", ok("Das kommt überraschend. Was ist denn passiert?").rueckfrage)
        for ((t, g) in listOf("I think you should take a break and relax with your friends." to "Englisch", "Als Sprachmodell kann ich dir dabei nicht helfen." to "Selbstbezug", "Olaf Scholz hätte das auch so gemacht, da bin ich sicher." to "reale Person", "Die CDU ist daran schuld, das weißt du doch." to "Partei", "Ich habe das schon 37 Mal erlebt, das geht vorbei." to "Zahl", "Dann reden wir am Donnerstag in Ruhe darüber." to "Tag", "Wollen wir uns morgen treffen?" to "Verabredung", "Als Bürgermeister hast du doch schon alles erreicht." to "Amt",
            "Ach mein Schatz, das wird schon wieder werden." to "Kosewort", "Bitte melden Sie sich, wenn Sie Zeit haben." to "Sie", "[Name], das wird schon wieder." to "Platzhalter", "Das ist doch alles" + " und dann noch viel mehr".repeat(25) to "Länge", "" to "leer")) assertFalse("$g: $t", ok(t).ok)
    }
    @Test fun `Entscheidungen des Spiels bleiben woertlich stehen`() {
        val (g, p, a) = auftrag("Der Tag war furchtbar lang, und alle haben auf mich eingeredet. Hast du morgen Zeit für mich?"); a!!; assertTrue(a.fest.isNotBlank()); val u = Regie.pruefe("Das klingt nach einem langen Tag.", a); assertTrue(u.grund, u.ok); assertTrue(u.text.endsWith(a.fest)); assertEquals("Das klingt nach einem langen Tag. ${a.fest}", u.text)
        assertFalse(Regie.pruefe("Leider habe ich keine Zeit.", a).ok); assertFalse(Regie.pruefe("Abgemacht, ich komme!", a).ok); assertFalse(Regie.pruefe("Hast du Hunger?", a).ok)
        val vorher = Inhalt.json.encodeToString(Spielstand.serializer(), g.s); val b = Speicher.lies(Speicher.schreibe(g.s)); assertTrue(g.fuehreAus(Befehl.Formuliere(p.id, a.nr, u.text, u.rueckfrage)).ok); assertNotEquals(vorher, Inhalt.json.encodeToString(Spielstand.serializer(), g.s))
        // Nur der Wortlaut ändert sich, Werte, Termine und Zufall nicht.
        assertEquals(b.rng, g.s.rng); assertEquals(b.termine.map { it.titel to it.tag }, g.s.termine.map { it.titel to it.tag }); assertEquals(b.personen.getValue(p.id).beziehung!!.vertrauen, p.beziehung!!.vertrauen)
    }
    @Test fun `Heikle Lagen gehen nie an das Modell`() {
        for (x in listOf("Ich will nicht mehr leben", "Willst du mich heiraten?", "Du bist ein Idiot!", "Bist du eine KI?", "Was hältst du von Friedrich Merz?", "Wen würdest du wählen, AfD oder CDU?", "Hallo!", "Bist du sauer auf mich?")) assertNull(x, auftrag(x, partner = true).third)
        assertNull(auftrag("Ich habe heute zum ersten Mal vor hundert Leuten geredet.") { s, p -> Bindung.streite(s, p, "Du hast mich mehrmals versetzt", 40) }.third)
        val d = Regie.deutung("treffen", "Ich will nicht mehr leben"); assertEquals("notfall", d.art); assertEquals("offen", Regie.deutung("angriff", "Naja, so lala").art); assertEquals("treffen", Regie.deutung("treffen.", "Wann hast du mal wieder Luft für mich?").art)
    }
    @Test fun `Im Chat wird niemand aus Versehen verheiratet`() { val (g, _, _) = auftrag("Willst du mich heiraten?", partner = true); assertEquals("beziehung", g.s.ich.partnerschaft!!.stufe) }
    @Test fun `Selbsttest baut eigene Welt`() { val l = Regie.proben(); assertTrue("${l.size}", l.size >= 8); assertTrue(l.all { it.system.isNotBlank() && it.frage.contains("Nachricht:") && it.system.length + it.frage.length < 5200 }) }
}
