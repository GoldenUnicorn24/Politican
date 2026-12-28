package de.politican.game

import de.politican.sim.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/** Speichern, Wiederherstellen und Übertragen gegen echte Dateien. */
class AblageTest {
    @get:Rule val tmp = TemporaryFolder()
    private fun ablage() = Ablage(File(tmp.root, "staende"))

    @Test fun mehrereStaendeBleibenGetrennt() {
        val a = ablage(); val l = (1L..6L).map { Neu.spiel(it).s }; l.forEachIndexed { i, s -> s.titel = "Stand $i"; a.speichere(s) }
        assertEquals(6, a.liste().size); assertEquals(6, l.map { it.uuid }.toSet().size)
        a.loesche(l[2].uuid); assertEquals(5, a.liste().size); l.filter { it !== l[2] }.forEach { assertEquals(it.titel, a.lade(it.uuid).stand.titel) }
    }
    @Test fun weiterspielenNachLadenIstIdentisch() {
        val a = ablage(); val b = Bot(Neu.spiel(11)); b.jahre(1); a.speichere(b.s); val g = Spiel(a.lade(b.s.uuid).stand); val h = Spiel(a.lade(b.s.uuid).stand)
        repeat(60) { for (x in listOf(g, h)) { x.s.entscheidungen.toList().forEach { d -> x.fuehreAus(Befehl.Entscheide(d.id, 0)) }; x.tagBeenden() } }
        assertArrayEquals(Speicher.schreibe(g.s), Speicher.schreibe(h.s))
    }
    @Test fun beschaedigteDateiFaelltAufVorgaengerZurueck() {
        val a = ablage(); val g = Neu.spiel(5); a.speichere(g.s); val t1 = g.s.tag; g.tagBeenden(); a.speichere(g.s)
        val d = File(tmp.root, "staende/${g.s.uuid}/stand.dat"); val by = d.readBytes(); d.writeBytes(by.copyOf(by.size / 2))
        val r = a.lade(g.s.uuid); assertTrue(r.wiederhergestellt); assertEquals(t1, r.stand.tag)
        d.writeBytes(by.also { it[by.size / 2] = (it[by.size / 2] + 1).toByte() }); assertTrue(a.lade(g.s.uuid).wiederhergestellt)
    }
    @Test fun abbruchVorUmbenennenVerliertNichts() {
        val a = ablage(); val g = Neu.spiel(5); a.speichere(g.s); File(tmp.root, "staende/${g.s.uuid}/stand.neu").writeBytes(byteArrayOf(1, 2, 3))
        val r = a.lade(g.s.uuid); assertFalse(r.wiederhergestellt); assertEquals(g.s.tag, r.stand.tag)
    }
    @Test fun kopieUndUmbenennen() {
        val a = ablage(); val s = Neu.spiel(6).s; a.speichere(s); val n = a.dupliziere(s.uuid); a.benenne(n, "Zweiter Versuch"); assertNotEquals(s.uuid, n)
        assertEquals("Zweiter Versuch", a.lade(n).stand.titel); assertNotEquals("Zweiter Versuch", a.lade(s.uuid).stand.titel); assertEquals(a.lade(s.uuid).stand.tag, a.lade(n).stand.tag)
    }
    @Test fun alterStandBleibtVorDerUmstellungErhalten() {
        val a = ablage(); val roh = File("../sim/src/test/resources/saves/v102_kanzler.politican").readBytes(); assertEquals(1, Speicher.version(roh)); val id = Speicher.lies(roh).uuid
        val d = File(tmp.root, "staende/$id").apply { mkdirs() }; File(d, "stand.dat").writeBytes(roh); val g = Spiel(a.lade(id).stand); g.tagBeenden(); a.speichere(g.s); g.tagBeenden(); a.speichere(g.s); a.lade(id)
        assertArrayEquals(roh, a.original(id)); assertEquals(SCHEMA, Speicher.version(a.roh(id))); assertEquals(g.s.tag, a.lade(id).stand.tag)
        val n = Neu.spiel(5).s; a.speichere(n); a.lade(n.uuid); assertFalse(a.hatOriginal(n.uuid))
    }
    @Test fun fremdeDateiWirdAbgelehnt() { try { Speicher.lies("kein Spielstand".toByteArray()); fail() } catch (e: Speicher.Fehler) { assertTrue(e.message!!.isNotBlank()) } }
    @Test fun messwerteSpeichernUndLaden() {
        val a = ablage(); val s = Speicher.lies(Lagen.laufbahn); a.speichere(s); a.lade(s.uuid)
        fun ms(n: Int, b: () -> Unit): Double { val t = System.nanoTime(); repeat(n) { b() }; return (System.nanoTime() - t) / 1e6 / n }
        val sp = ms(20) { a.speichere(s) }; val la = ms(20) { a.lade(s.uuid) }; println("MESSUNG Stand nach 6 Jahren: ${a.roh(s.uuid).size / 1024} KB, Speichern ${"%.1f".format(sp)} ms, Laden ${"%.1f".format(la)} ms (JVM)")
        assertTrue(sp < 2000 && la < 2000)
    }
}
