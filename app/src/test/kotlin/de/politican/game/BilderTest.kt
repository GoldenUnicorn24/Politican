package de.politican.game

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import de.politican.game.design.synchronLaden
import de.politican.game.ui.*
import de.politican.sim.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Fertige Spielstände für Oberflächentests, einmal je JVM berechnet. */
object Lagen {
    val anfang by lazy { Speicher.schreibe(Neu.spiel(7, partner = null, ds = 202612).s) }
    val laufbahn by lazy { val b = Bot(Neu.spiel(3, partei = "spd")); b.jahre(6); Speicher.schreibe(b.s) }
    val kanzler by lazy { val b = Bot(Neu.spiel(5, partei = "cdu", modus = Modus.SANDBOX, startamt = "KANZLER", ds = 202612)); b.jahre(1); Speicher.schreibe(b.s) }
    fun spiel(b: ByteArray) = Spiel(Speicher.lies(b))
}

@RunWith(RobolectricTestRunner::class)
class BilderTest {
    @get:Rule val regel = createAndroidComposeRule<MainActivity>()
    private val ordner = System.getProperty("politican.bilder") ?: "build/bilder"
    @Before fun vor() { synchronLaden = true; politikTab = 0; weltTab = 0; kontakteTab = 0; editorZuruecksetzen() }

    @OptIn(ExperimentalRoborazziApi::class)
    private fun bild(name: String) { regel.waitForIdle(); regel.onRoot().captureRoboImage("$ordner/$name.png", RoborazziOptions()) }
    private fun zeige(g: Spiel, vararg z: Ziel, text: Float = 1f, modus: String = "hell") { regel.runOnUiThread { val m = regel.activity.modell; m.zeigeOptionen(Optionen(modus, text, true, false, true, gesehen = setOf("start"))); m.uebernimm(g, z.toList()) }; regel.waitForIdle() }

    @Test @Config(qualifiers = "w393dp-h852dp-xhdpi") fun vorspann() {
        val m = regel.activity.modell; bild("01_start")
        regel.runOnUiThread { m.zeigeOptionen(Optionen("hell", 1f, true)); m.zu(Ziel.Neu) }; bild("02_szenario")
        val e = editorFuerTest(); regel.runOnUiThread { e.vor = "Mara"; e.nach = "Lindholm"; e.schritt = 1 }; bild("03_figur"); regel.runOnUiThread { e.schritt = 2 }; bild("04_partei")
        regel.runOnUiThread { e.weg = "gruendung"; e.pe.name = "Neue Mitte Deutschland"; e.pe.kurz = "NMD"; e.pe.slogan = "Machen statt meinen"; e.pe.wappen = 3 }; bild("05_gruendung")
        regel.runOnUiThread { e.beziehung = "partner"; e.part.vor = "Jonas"; e.schritt = 3 }; bild("06_partner"); regel.runOnUiThread { e.schritt = 4 }; bild("07_summe")
        for ((n, z) in listOf("08_quellen" to Ziel.Quellen, "09_glossar" to Ziel.Glossar, "10_optionen" to Ziel.Optionen, "11_staende" to Ziel.Staende, "12_datenstand" to Ziel.Datenstand)) { regel.runOnUiThread { m.zu(z) }; bild(n) }
    }
    @Test @Config(qualifiers = "w393dp-h852dp-xhdpi") fun anfang() { val g = Lagen.spiel(Lagen.anfang)
        for (t in 0..4) { zeige(g, Ziel.Haupt(t)); bild("20_haupt$t") }
        for (t in 0..4) { regel.runOnUiThread { politikTab = t }; zeige(g, Ziel.Haupt(1)); bild("21_politik$t") }
        for (t in 0..4) { regel.runOnUiThread { weltTab = t }; zeige(g, Ziel.Haupt(2)); bild("22_welt$t") }
        for ((n, z) in listOf("aktionen" to Ziel.Aktionen, "kalender" to Ziel.Kalender, "gremien" to Ziel.Gremien, "medien" to Ziel.Medien, "parteiz" to Ziel.ParteiZ("gru"), "land" to Ziel.Land("FRA"), "bundesland" to Ziel.Bundesland("HH"), "partnerneu" to Ziel.PartnerNeu, "finanzen" to Ziel.Finanzen, "wohnen" to Ziel.Wohnen, "entwicklung" to Ziel.Entwicklung, "umfragen" to Ziel.Umfragen, "haushalt" to Ziel.Haushalt, "gesetz" to Ziel.GesetzNeu(Ebene.BUND), "br" to Ziel.ParlamentZ("BR"), "archiv" to Ziel.Wahlarchiv, "chat" to Ziel.Chat(g.s.threads.keys.first()), "person" to Ziel.PersonZ(g.s.kanzler()!!.id), "lebenslauf" to Ziel.Lebenslauf, "buero" to Ziel.Buero, "zeitstrahl" to Ziel.Zeitstrahl, "siegmund" to Ziel.PersonZ("r_siegmund"), "weidel" to Ziel.PersonZ("r_weidel"), "landesetat" to Ziel.Landesetat)) { zeige(g, z); bild("23_$n") }
    }
    @Test @Config(qualifiers = "w393dp-h852dp-xhdpi") fun freierModus() {
        val g = Neu.spiel(9, "afd", "erfahren", ds = 2025, ort = "NW-köln", modus = Modus.SANDBOX, startamt = "PARTEIVORSITZ"); g.fuehreAus(Befehl.FreierModus(true)); g.fuehreAus(Befehl.SetzeFaehigkeiten(Attr.entries.associate { it.ordinal to 100 }, mapOf(0 to 100, 5 to 80))); zeige(g, Ziel.Entwicklung); bild("61_frei")
        g.fuehreAus(Befehl.Kandidiere(g.s.wahltermine.filter { !it.erledigt && it.art == "BT" }.minBy { it.tag }.id)); while (g.s.kampagne == null) { g.s.entscheidungen.clear(); g.vorlauf() }; zeige(g, Ziel.Kampagne); bild("62_wahlkampf")
    }
    /** Netzwerk nach echtem Spielverlauf: Kontakte in allen Stufen, Suche, Profil und Chat. */
    @Test @Config(qualifiers = "w393dp-h852dp-xhdpi") fun netzwerk() {
        val g = Spiel(Start.neu(NeuesSpiel(Szenario(Modus.SANDBOX, Daten.lagen.first().stichtag, 202612), 4, "Mara", "Lindholm", tag(1988, 5, 4), Geschlecht.W, "HH-hamburgaltona", partei = "spd", startweg = "kommunal", bekannte = listOf("r_siegmund", "r_weidel", "r_klingbeil", "r_reichinnek", "r_merz")))); val s = g.s
        repeat(520) { s.ich.krankBis = 0; s.termine.filter { it.tag == s.tag && it.art == "kontakt" }.forEach { g.fuehreAus(Befehl.TerminAntwort(it.id, true)) }; s.entscheidungen.filter { it.art == "einladung" }.forEach { g.fuehreAus(Befehl.Entscheide(it.id, 0)) }; for (p in Netzwerk.wichtigste(s).filter { it.real }) for (a in Netzwerk.ARTEN.asReversed()) if (a.id != "widerspruch" && Netzwerk.hindernis(s, p, a) == null) { g.fuehreAus(Befehl.Kontakt(p.id, a.id)); break }; if (s.tag % 12 == 0) g.fuehreAus(Befehl.Tun("empfang")); s.entscheidungen.filter { it.wichtig }.forEach { g.fuehreAus(Befehl.Entscheide(it.id, it.vorgabe)) }; g.tagBeenden() }
        val beste = Netzwerk.wichtigste(s).first { it.real }.id; g.fuehreAus(Befehl.Favorit(beste, true))
        for (t in 0..2) { regel.runOnUiThread { kontakteTab = t }; zeige(g, Ziel.Haupt(3)); bild("25_kontakte$t") }; regel.runOnUiThread { kontakteTab = 0 }
        zeige(g, Ziel.PersonZ(beste)); bild("26_freund"); zeige(g, Ziel.Chat(beste)); bild("26_chat"); zeige(g, Ziel.PersonZ(beste), modus = "dunkel", text = 1.3f); bild("26_freund_gross"); zeige(g, Ziel.Haupt(0)); bild("26_heute"); zeige(g, Ziel.Zeitstrahl); bild("26_zeitstrahl")
        zeige(g, Ziel.PersonZ(Netzwerk.suche(s, gruppe = "bt", max = 900).first { it.person == null }.id)); bild("26_katalog")
    }
    /** Partnerfigur, enge Freundschaft, Streit, Gespräch und Sprachmodell. */
    @Test @Config(qualifiers = "w393dp-h1400dp-xhdpi") fun beziehungen() {
        val g = Neu.spiel(21, ds = 202612, partner = PartnerEntwurf("Jette", "Marquardt", tag(2005, 3, 3), Geschlecht.W, "Studiert Architektur", listOf("herzlich", "neugierig"), listOf("Wandern", "Kochen"), listOf("Toleranz"), "bekannt")); val s = g.s; val ps = s.ich.partnerschaft!!; val j = s.personen.getValue(ps.person)
        s.tag = s.tag.naechster(5); s.ich.belegt = 0; s.ich.energie = 90; Bindung.beginne(s, j, Bindung.FAEDEN.getValue("pruefung")); g.fuehreAus(Befehl.MitPartner("spaziergang")); s.entscheidungen.clear(); zeige(g, Ziel.PersonZ(j.id)); bild("70_partner")
        for (x in listOf("Ja, sehr gern!", "Ich habe heute zum ersten Mal vor hundert Leuten geredet.", "Es war gut, aber ich war furchtbar nervös.", "Was machst du gern in deiner Freizeit?")) g.fuehreAus(Befehl.Schreibe(j.id, x)); zeige(g, Ziel.Chat(j.id)); bild("71_chat")
        val p = s.personen.values.first { it.kreis == Kreis.PRIVAT && it.beziehung != null && it.id != j.id }; val b = p.beziehung!!; b.sympathie = 84; b.vertrauen = 83; b.begegnungen = 20; b.persoenlich = 9; b.wissen += listOf("humorvoll", "mag Schach"); b.gemerkt += Erinnerung(s.tag, "ich liebe alte Krimis", 1); b.vertraulich += Vertrauliches("ausland", s.tag, false); Bindung.beginne(s, p, Bindung.FAEDEN.getValue("cafe")); zeige(g, Ziel.PersonZ(p.id)); bild("72_freund")
        Bindung.streite(s, p, "Du hast mich mehrmals versetzt", 34); zeige(g, Ziel.PersonZ(p.id), modus = "dunkel"); bild("73_streit"); zeige(g, Ziel.Chat(p.id), text = 1.3f); bild("74_streitchat"); zeige(g, Ziel.Haupt(4)); bild("75_privat"); regel.activity.modell.ki.ersatz = { _, _ -> null }; zeige(g, Ziel.Ki); bild("76_ki"); regel.activity.modell.ki.ersatz = null; zeige(g, Ziel.PersonZ(j.id), text = 1.3f); bild("77_partner_gross")
        zeige(g, Ziel.Chat(j.id)); regel.onNodeWithContentDescription("Gemeinsam etwas tun").performClick(); ganz("78_zusammen")
    }
    @Test @Config(qualifiers = "w393dp-h852dp-xhdpi") fun spaeter() { val g = Lagen.spiel(Lagen.laufbahn); val k = Lagen.spiel(Lagen.kanzler)
        for (t in 0..4) { zeige(g, Ziel.Haupt(t), modus = "dunkel"); bild("30_haupt$t") }
        g.s.wahlen.firstOrNull { !it.real && it.parlament == "BT" }?.let { zeige(g, Ziel.Wahlabend(it.id)); bild("31_abend"); zeige(g, Ziel.Wahl(it.id)); bild("31_wahl") }
        g.s.news.firstOrNull { it.prio >= 3 }?.let { zeige(g, Ziel.ArtikelZ(it.id)); bild("31_artikel") }
        for (t in 0..4) { zeige(k, Ziel.Haupt(t)); bild("32_haupt$t") }
        for (t in 0..4) { regel.runOnUiThread { politikTab = t }; zeige(k, Ziel.Haupt(1), modus = "dunkel"); bild("33_politik$t") }
        for ((n, z) in listOf("kabinett" to Ziel.Kabinett, "haushalt" to Ziel.Haushalt, "bilanz" to Ziel.Bilanz, "entscheidungen" to Ziel.Entscheidungen, "aufbau" to Ziel.ParteiAufbau) + (k.s.vorlagen.firstOrNull { it.abstimmungen.isNotEmpty() }?.let { listOf("vorlage" to Ziel.VorlageZ(it.id)) } ?: emptyList())) { zeige(k, z); bild("34_$n") }
    }

    /** Schmale und breite Geräte, große Schrift, lange Namen. */
    private fun breiten(kurz: String, text: Float, modus: String) { val g = Lagen.spiel(Lagen.laufbahn); val k = Lagen.spiel(Lagen.kanzler); g.s.spieler.vor = "Alexandra-Katharina"; g.s.spieler.nach = "von Hohenstein-Wittgenau"
        for ((n, z) in listOf("haupt" to Ziel.Haupt(0), "politik" to Ziel.Haupt(1), "privat" to Ziel.Haupt(4), "finanzen" to Ziel.Finanzen, "aktionen" to Ziel.Aktionen, "buero" to Ziel.Buero, "person" to Ziel.PersonZ(g.s.kanzler()!!.id), "wahl" to Ziel.Wahl(g.s.wahlen.first { !it.real && it.parlament == "BT" }.id), "abend" to Ziel.Wahlabend(g.s.wahlen.first { !it.real && it.parlament == "BT" }.id))) { zeige(g, z, text = text, modus = modus); bild("${kurz}_$n") }
        regel.runOnUiThread { weltTab = 1 }; zeige(k, Ziel.Haupt(2), text = text, modus = modus); bild("${kurz}_wirtschaft"); zeige(k, Ziel.Haushalt, text = text, modus = modus); bild("${kurz}_haushalt") }
    @Test @Config(qualifiers = "w360dp-h740dp-xhdpi") fun schmal() = breiten("40_360", 1.3f, "hell")
    @Test @Config(qualifiers = "w412dp-h915dp-xhdpi") fun mittel() = breiten("41_412", 1f, "dunkel")
    @Test @Config(qualifiers = "w480dp-h1000dp-xhdpi") fun breit() = breiten("42_480", 1.15f, "hell")
    /** Dialogblätter liegen in einem eigenen Fenster und werden deshalb als ganzer Bildschirm aufgenommen. */
    @OptIn(ExperimentalRoborazziApi::class)
    private fun ganz(name: String) { regel.waitForIdle(); captureScreenRoboImage("$ordner/$name.png", RoborazziOptions()) }
    private fun tippe(t: String) { regel.onAllNodesWithText(t).onFirst().performScrollTo().performClick(); regel.waitForIdle() }
    @Test @Config(qualifiers = "w393dp-h852dp-xhdpi") fun vorgaenge() {
        val g = Lagen.spiel(Lagen.anfang); regel.runOnUiThread { politikTab = 3 }; zeige(g, Ziel.Haupt(1)); regel.onAllNodesWithText("Kommunalwahl Bezirksversammlung Altona").onFirst().performClick(); ganz("50_bewerbung")
        zeige(g, Ziel.Gremien); regel.onAllNodesWithText("Ortsvorstand").onFirst().performClick(); ganz("51_amt")
        zeige(g, Ziel.Haupt(0)); regel.onNodeWithContentDescription("Weiter vorspulen").performClick(); ganz("52_vorspulen")
        val k = Lagen.spiel(Lagen.kanzler); zeige(k, Ziel.Haushalt); if (k.s.vorlagen.none { it.haushalt?.jahr == k.s.tag.datum.year + 1 }) { tippe("Haushalt ${k.s.tag.datum.year + 1} aufstellen"); bild("53_haushaltsplan") }
        zeige(k, Ziel.GesetzNeu(Ebene.BUND)); for (n in 0..1) regel.onAllNodesWithText(Inhalt.massnahmen.filter { Ebene.BUND in it.ebenen }.sortedByDescending { it.naehe(k.s.meinePartei!!.pos) }[n].titel).onFirst().performClick(); regel.onNodeWithText("Entwurf prüfen (2)").performClick(); bild("54_entwurf")
        zeige(k, Ziel.Kabinett); regel.onNodeWithContentDescription("Finanzen neu besetzen").performClick(); ganz("55_besetzen")
        // Koalitionsverhandlung nach regulärem Rücktritt der Regierung.
        k.fuehreAus(Befehl.TrittZurueck(AmtTyp.KANZLER, "")); val b = k.s.bildungen.first { it.parlament == "BT" }; Regieren.setzePartner(k.s, b, Regieren.koalitionen(k.s, k.s.parlamente.getValue("BT")).first { b.fuehrung in it.first }.first.filter { it != b.fuehrung }); b.phase = "verhandlung"; zeige(k, Ziel.Koalition("BT")); bild("56_koalition")
        zeige(g, Ziel.Rathaus); bild("57_rathaus"); val c = Lagen.spiel(Lagen.laufbahn); zeige(c, Ziel.PersonZ(c.s.threads.keys.first())); bild("58_person")
        val e = Bot(Neu.spiel(12, partei = null, weg = "gruendung", eigene = ParteiEntwurf("Neue Mitte Deutschland", "NMD", "Machen statt meinen", 0xFF2A7F62, IntArray(14), listOf(4, 7, 13), 8, Satzung(), "Hamburg", null, 3, "", emptyList()))); e.jahre(1); zeige(e.g, Ziel.ParteiAufbau); bild("59_aufbau"); regel.runOnUiThread { politikTab = 0 }; zeige(e.g, Ziel.Haupt(1)); bild("60_eigene")
    }
}
