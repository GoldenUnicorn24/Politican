package de.politican.sim

import org.junit.Assert.*
import org.junit.Test

class NachtragTest {
    @Test fun nachtragAendertLaufendesJahrErstBeiInkrafttreten() {
        val g = Neu.spiel(modus = Modus.SANDBOX, startamt = "KANZLER")
        val s = g.s
        val alt = s.wirtschaft.haushalt
        val plan = Oekonomie.nachtragsentwurf(s)
        assertEquals(alt.ausgaben, plan.ausgaben)
        val ansaetze = plan.ausgaben.mapValues { it.value * 0.7 }
        assertFalse(g.fuehreAus(Befehl.HaushaltEinbringen(mapOf("arbeit" to Double.NaN), true)).ok)
        assertTrue(g.fuehreAus(Befehl.HaushaltEinbringen(ansaetze, true)).ok)
        val v = s.vorlagen.last { it.haushalt != null }
        assertTrue(v.titel.startsWith("Nachtragshaushalt"))
        assertEquals(s.tag.datum.year, v.haushalt!!.jahr)
        assertSame(alt, s.wirtschaft.haushalt)
        assertFalse(g.fuehreAus(Befehl.HaushaltEinbringen(ansaetze, true)).ok)
        v.stufe = VorlagenStufe.AUSFERTIGUNG
        Parlamente.schritt(s, v)
        assertEquals(VorlagenStufe.IN_KRAFT, v.stufe)
        assertEquals(ansaetze, s.wirtschaft.haushalt.ausgaben)
        assertTrue(g.fuehreAus(Befehl.HaushaltEinbringen(s.wirtschaft.haushalt.ausgaben, true)).ok)
    }

    @Test fun alterNachtragUeberschreibtKeinNeuesHaushaltsjahr() {
        val g = Neu.spiel(modus = Modus.SANDBOX, startamt = "KANZLER")
        val s = g.s
        assertTrue(g.fuehreAus(Befehl.HaushaltEinbringen(s.wirtschaft.haushalt.ausgaben.mapValues { it.value * 0.7 }, true)).ok)
        val v = s.vorlagen.last { it.haushalt != null }
        s.tag = tag(v.haushalt!!.jahr + 1, 1, 1)
        val neu = Oekonomie.entwurf(s, s.tag.datum.year)
        s.wirtschaft.haushalt = neu
        v.stufe = VorlagenStufe.AUSFERTIGUNG
        Parlamente.schritt(s, v)
        assertSame(neu, s.wirtschaft.haushalt)
    }
}
