package de.politican.sim

/** Alle Veränderungen durch die Spielfigur laufen über Befehle. [Spiel.fuehreAus] prüft jede Befugnis selbst. */
sealed interface Befehl {
    data class Tun(val id: String, val arg: String = "") : Befehl
    data class Entscheide(val id: String, val option: Int) : Befehl
    data class Delegiere(val id: String) : Befehl
    data class Schreibe(val person: String, val text: String, val absicht: String? = null, val ton: String = "sachlich", val feld: Int? = null) : Befehl
    /** Ersetzt nur den Wortlaut einer Antwort; Inhalt und Wirkung hat das Spiel bereits festgelegt. */
    data class Formuliere(val person: String, val nr: Int, val text: String, val rueckfrage: String = "") : Befehl
    data class Kontakt(val person: String, val art: String) : Befehl
    data class ErledigeAufgabe(val id: String) : Befehl
    data class DelegiereAufgabe(val id: String) : Befehl
    data class WaehleAusschuss(val id: String) : Befehl
    data class Aenderungsantrag(val vorlage: String, val mehr: Boolean) : Befehl
    data class Parteitagsantrag(val feld: Int, val richtung: Int) : Befehl
    data class Landeshaushalt(val faktoren: Map<String, Double>) : Befehl
    data class Favorit(val person: String, val an: Boolean) : Befehl
    data class Gelesen(val person: String) : Befehl
    data class Archiviere(val person: String, val an: Boolean) : Befehl
    data class TerminAntwort(val id: String, val zusage: Boolean) : Befehl
    data class TerminVerschieben(val id: String) : Befehl
    data class TerminVorbereiten(val id: String) : Befehl
    data class TerminAnlegen(val titel: String, val tag: Tag, val zeit: Int, val privat: Boolean) : Befehl
    data class Beitreten(val partei: String) : Befehl
    data object Austreten : Befehl
    class Gruenden(val entwurf: ParteiEntwurf) : Befehl
    data class BewerbeAmt(val typ: AmtTyp) : Befehl
    data class Kandidiere(val wahltermin: String, val wk: Int = 0) : Befehl
    data class ZieheZurueck(val id: String) : Befehl
    data class KampagnenBudget(val betrag: Double) : Befehl
    data class KampagnenThemen(val themen: List<Int>) : Befehl
    data class ParteiStellen(val delta: Int) : Befehl
    data class ParteiBeitrag(val euro: Int) : Befehl
    data class ParteiPosition(val feld: Int, val wert: Int) : Befehl
    data class Fusioniere(val partei: String) : Befehl
    data object Kanzlerkandidatur : Befehl
    data class BringeEin(val massnahmen: String, val ebene: Ebene, val skala: Int, val titel: String = "", val laufzeit: Int = 0) : Befehl
    data class HaushaltEinbringen(val ausgaben: Map<String, Double>, val nachtrag: Boolean = false) : Befehl
    data class KoalitionPartner(val parlament: String, val partner: List<String>) : Befehl
    data class KoalitionPunkt(val parlament: String, val feld: Int, val haltung: Int) : Befehl
    data class KoalitionRessort(val parlament: String, val ressort: String, val partei: String) : Befehl
    data class KoalitionVorlegen(val parlament: String) : Befehl
    data class Ernenne(val ressort: String, val person: String) : Befehl
    data object Kabinettssitzung : Befehl
    data object Vertrauensfrage : Befehl
    data class Misstrauensvotum(val nachfolge: String) : Befehl
    data class TrittZurueck(val typ: AmtTyp, val ref: String) : Befehl
    data class Diplomatie(val iso: String, val aktion: String) : Befehl
    data class Beschaffe(val projekt: String) : Befehl
    data class BeantrageEinsatz(val iso: String, val art: String) : Befehl
    data class BeendeEinsatz(val id: String) : Befehl
    data class Kommunalprojekt(val art: String) : Befehl
    class PartnerErstellen(val entwurf: PartnerEntwurf) : Befehl
    data class MitPartner(val aktion: String) : Befehl
    data class Beziehungsschritt(val id: String) : Befehl
    data class Romantik(val an: Boolean) : Befehl
    /** Freier Modus: Fähigkeiten und Wissen jederzeit selbst festlegen, ohne Punktegrenze. */
    data class FreierModus(val an: Boolean) : Befehl
    data class SetzeFaehigkeiten(val attr: Map<Int, Int> = emptyMap(), val wissen: Map<Int, Int> = emptyMap()) : Befehl
    data class Umziehen(val typ: String, val gemeinde: String, val kauf: Boolean) : Befehl
    data class Kaufe(val was: String) : Befehl
    data class Spare(val betrag: Double) : Befehl
    data class Kredit(val betrag: Double) : Befehl
    data class WechsleBeruf(val id: String) : Befehl
    data object FreierTag : Befehl
    data object Ruhestand : Befehl
    data class Delegation(val was: String, val an: Boolean) : Befehl
    data object StabErweitern : Befehl
    data class Foto(val person: String, val pfad: String?) : Befehl
    data class ParteiLogo(val pfad: String?) : Befehl
    data class ErinnerungsFoto(val pfad: String, val an: Boolean) : Befehl
    data class Tagebuch(val text: String) : Befehl
    data class ArtikelGelesen(val id: String) : Befehl
    class NeuerLebenslauf(val vor: String, val nach: String, val geb: Tag, val geschlecht: Geschlecht, val look: Int) : Befehl
}

class Ergebnis(val ok: Boolean, val text: String, val faktoren: List<Faktor> = emptyList())
class Vorlauf(val tage: Int, val grund: String, val ereignisse: List<Chronik>, val wahl: String = "")

class Spiel(val s: Spielstand) {
    private fun ok(t: String, f: List<Faktor> = emptyList()) = Ergebnis(true, t, f)
    private fun nein(t: String) = Ergebnis(false, t)
    private inline fun mit(r: Recht, ref: String = "", f: () -> Ergebnis): Ergebnis = if (s.darf(r, ref)) f() else nein(r.begruendung)
    private fun zeit(slots: Int, energie: Int, f: () -> Ergebnis): Ergebnis { if (Aktionen.frei(s) < slots) return nein("Heute ist nicht genug Zeit frei."); if (s.ich.energie < energie) return nein("Dir fehlt heute die Energie dafür."); val e = f(); if (e.ok || slots > 0 && e.text.isNotEmpty() && !e.text.startsWith("!")) { Aktionen.belege(s, slots); s.ich.energie -= energie }; return if (e.text.startsWith("!")) nein(e.text.drop(1)) else e }

    fun fuehreAus(b: Befehl): Ergebnis {
        if (s.beendet && b !is Befehl.NeuerLebenslauf) return nein("Diese Karriere ist abgeschlossen.")
        val i = s.ich
        return when (b) {
            is Befehl.Tun -> Aktionen.ausfuehren(s, b.id, b.arg).let { Ergebnis(it.first, it.second) }
            is Befehl.Entscheide -> entscheide(b.id, b.option)
            is Befehl.Delegiere -> s.entscheidungen.firstOrNull { it.id == b.id }?.let { d -> if (d.art in setOf("koalition", "minister", "elternzeit")) nein("Diese Entscheidung kannst du nur selbst treffen.") else if (i.stab.isEmpty() && s.rangstufe() < 3) nein("Zum Delegieren fehlt dir ein Team.") else { val r = entscheide(d.id, d.vorgabe); ok("Dein Team entscheidet: ${d.optionen[d.vorgabe].text}. ${r.text}") } } ?: nein("Schon erledigt.")
            is Befehl.Formuliere -> { val t = s.threads[b.person]; val n = t?.nachrichten?.firstOrNull { it.nr == b.nr && !it.ich && !it.hinweis }; if (n == null || s.personen[b.person]?.real != false) nein("") else { n.text = b.text.take(600); n.ki = true; t.auftrag = null; if (t.nachrichten.last() === n) { t.frage = b.rueckfrage; t.optionen = Kontakte.standardoptionen(s, s.personen.getValue(b.person)) }; ok("") } }
            is Befehl.Schreibe -> { val a = if (b.absicht != null) Kontakte.Absicht(b.absicht, b.ton, b.feld, 100) else Kontakte.deute(b.text); val t = Kontakte.schreibe(s, b.person, b.text, a); ok(t) }
            is Befehl.Kontakt -> { val a = Netzwerk.NACH_ID[b.art]; val p = Katalog.hole(s, b.person); if (a == null || p == null) nein("Diese Person ist nicht erreichbar.") else if (i.krankBis > s.tag && a.slots > 0) nein("Du bist krank und solltest dich ausruhen.") else Netzwerk.kontakt(s, p, a) }
            is Befehl.ErledigeAufgabe -> Arbeitsplatz.erledige(s, b.id)
            is Befehl.DelegiereAufgabe -> Arbeitsplatz.delegiere(s, b.id)
            is Befehl.WaehleAusschuss -> Arbeitsplatz.waehleAusschuss(s, b.id)
            is Befehl.Aenderungsantrag -> Arbeitsplatz.aendere(s, b.vorlage, b.mehr)
            is Befehl.Parteitagsantrag -> Arbeitsplatz.stelleAntrag(s, b.feld, b.richtung)
            is Befehl.Landeshaushalt -> Arbeitsplatz.landeshaushalt(s, b.faktoren)
            is Befehl.Favorit -> Katalog.hole(s, b.person)?.let { p -> Netzwerk.neu(s, p).favorit = b.an; ok(if (b.an) "Als Favorit gemerkt." else "Aus den Favoriten entfernt.") } ?: nein("Unbekannte Person.")
            is Befehl.Gelesen -> { s.threads[b.person]?.ungelesen = 0; ok("") }
            is Befehl.Archiviere -> { s.threads[b.person]?.archiviert = b.an; ok(if (b.an) "Archiviert." else "Zurückgeholt.") }
            is Befehl.TerminAntwort -> s.termine.firstOrNull { it.id == b.id && it.status == "offen" }?.let { t -> if (b.zusage) nimmWahr(t) else { t.status = "abgesagt"; absage(t); ok("Abgesagt: ${t.titel}") } } ?: nein("Dieser Termin ist vorbei.")
            is Befehl.TerminVerschieben -> s.termine.firstOrNull { it.id == b.id && it.status == "offen" }?.let { t -> if (t.pflicht) nein("Dieser Termin steht fest.") else if (t.wieOft >= 2) nein("Ein drittes Mal lässt sich das nicht verschieben.") else { var neuTag = t.tag + 3; while (s.termine.any { it.id != t.id && it.status == "offen" && it.tag == neuTag && it.zeit == t.zeit }) neuTag++; t.tag = neuTag; t.wieOft++; t.personen.forEach { p -> s.personen[p]?.beziehung?.let { it.vertrauen = (it.vertrauen - 1).coerceAtLeast(0) } }; ok("Verschoben auf ${t.tag.mitWochentag()}.") } } ?: nein("Dieser Termin ist vorbei.")
            is Befehl.TerminVorbereiten -> s.termine.firstOrNull { it.id == b.id && it.status == "offen" }?.let { t -> zeit(1, 7) { t.vorbereitung = (t.vorbereitung + 2).coerceAtMost(6); ok("Gut vorbereitet: ${t.titel}.") } } ?: nein("Dieser Termin ist vorbei.")
            is Befehl.TerminAnlegen -> if (b.tag < s.tag || b.titel.isBlank()) nein("Bitte Titel und ein Datum ab heute wählen.") else { s.termine += Termin(s.neu("t"), b.tag, b.zeit.coerceIn(0, 2), b.titel.take(60), "", if (b.privat) "privat" else "eigen", privat = b.privat); ok("Eingetragen: ${b.titel}") }
            is Befehl.Beitreten -> Parteiwesen.beitreten(s, b.partei).let { Ergebnis(it.startsWith("Mitgliedsantrag"), it) }
            Befehl.Austreten -> if (s.spieler.partei == null) nein("Du gehörst keiner Partei an.") else { val n = s.meinePartei?.kurz; Parteiwesen.austreten(s); ok("Du hast $n verlassen. Mandate und Kontakte bleiben dir erhalten.") }
            is Befehl.Gruenden -> if (b.entwurf.name.isBlank() || b.entwurf.kurz.isBlank()) nein("Name und Kürzel fehlen.") else { val p = Parteiwesen.gruenden(s, b.entwurf); ok("Einladung zur Gründungsversammlung der ${p.kurz} verschickt.") }
            is Befehl.BewerbeAmt -> Parteiwesen.kannBewerben(s, b.typ)?.let(::nein) ?: Parteiwesen.bewerben(s, b.typ).let { ok("Bewerbung eingereicht. Gewählt wird am ${it.entscheidung.kurz()}.") }
            is Befehl.Kandidiere -> s.wahltermine.firstOrNull { it.id == b.wahltermin }?.let { w -> Wahlen.kannKandidieren(s, w)?.let(::nein) ?: Wahlen.anmelden(s, w, b.wk).let { ok("Bewerbung für ${w.titel} eingereicht. Über die Aufstellung wird am ${it.entscheidung.kurz()} entschieden.") } } ?: nein("Unbekannte Wahl.")
            is Befehl.ZieheZurueck -> s.kandidaturen.firstOrNull { it.id == b.id && it.status in setOf("angemeldet", "aufgestellt") }?.let { k -> k.status = "zurückgezogen"; s.termine.filter { it.ref == k.id && it.status == "offen" }.forEach { it.status = "abgesagt" }; if (s.kampagne?.wahltermin == k.wahltermin) { s.meinePartei?.let { it.kasse += s.kampagne!!.budget }; s.kampagne = null }; i.ansehen = (i.ansehen - 2).coerceAtLeast(0.0); ok("Bewerbung zurückgezogen.") } ?: nein("Keine offene Bewerbung.")
            is Befehl.KampagnenBudget -> { val k = s.kampagne; val p = s.meinePartei; if (k == null || p == null) nein("Es läuft kein Wahlkampf.") else { val max = if (p.eigene) p.kasse.coerceAtLeast(0.0) else (8000 + i.ansehen * 900 + s.rangstufe() * 14000 - k.ausgegeben - k.budget).coerceAtLeast(0.0); if (b.betrag > max) nein("So viel gibt die Partei nicht frei (höchstens ${max.euro()}).") else { p.kasse -= b.betrag; k.budget += b.betrag; ok("${b.betrag.euro()} für den Wahlkampf bereitgestellt.") } } }
            is Befehl.KampagnenThemen -> s.kampagne?.let { k -> k.themen = b.themen.take(3).toMutableList(); s.spieler.partei?.let { p -> val passung = b.themen.take(3).map { f -> s.themen[f] * (if (kotlin.math.abs(s.parteien.getValue(p).pos[f] - s.spieler.pos[f]) < 40) 1.0 else 0.4) }.average(); if ("themen:${k.wahltermin}" !in s.story.marken) { s.story.marken["themen:${k.wahltermin}"] = s.tag; Aktionen.werben(s, (passung - 0.7) * 0.05, "Themenwahl im Wahlkampf") } }; ok("Schwerpunkte gesetzt.") } ?: nein("Es läuft kein Wahlkampf.")
            is Befehl.ParteiStellen -> mit(Recht.PARTEI_FUEHREN) { val p = s.meinePartei!!; if (!p.eigene) nein("Über Stellen entscheidet die Bundesgeschäftsstelle.") else if (b.delta > 0 && p.kasse < 9000) nein("Für eine weitere Stelle sollte die Kasse mindestens 9.000 € enthalten.") else { p.personalstellen = (p.personalstellen + b.delta).coerceIn(0, 60); ok("Hauptamtliche Stellen: ${p.personalstellen}") } }
            is Befehl.ParteiBeitrag -> mit(Recht.PARTEI_FUEHREN) { val p = s.meinePartei!!; val alt = p.beitrag; p.beitrag = b.euro.coerceIn(0, 60); if (p.eigene && p.beitrag > alt) p.mitglieder = (p.mitglieder * (1 - (p.beitrag - alt) * 0.006)).toInt().coerceAtLeast(7); ok("Monatsbeitrag: ${p.beitrag} €") }
            is Befehl.ParteiPosition -> mit(Recht.PARTEI_FUEHREN) { val p = s.meinePartei!!; val m = "pos:${b.feld}"; val letzte = s.story.marken[m]; if (letzte != null && s.tag - letzte < (if (p.eigene) 20 else 150)) nein("Der Parteitag hat dieses Thema erst kürzlich beraten.") else { val max = if (p.eigene) 30 else 12; val neu = b.wert.coerceIn(p.pos[b.feld] - max, p.pos[b.feld] + max).coerceIn(-100, 100); val d = kotlin.math.abs(neu - p.pos[b.feld]); p.pos[b.feld] = neu; s.story.marken[m] = s.tag; p.geschlossen = (p.geschlossen - d / 3).coerceAtLeast(15); if (d > 15) i.glaub = (i.glaub - 1.5).coerceAtLeast(0.0); Waehler.aktualisiere(s); ok("Neue Linie bei ${Feld.entries[b.feld].titel} beschlossen. Geschlossenheit jetzt ${p.geschlossen}.") } }
            is Befehl.Fusioniere -> Parteiwesen.fusion(s, b.partei).let { Ergebnis(it.startsWith("Zusammenschluss"), it) }
            Befehl.Kanzlerkandidatur -> { val p = s.meinePartei; if (p == null) nein("Dafür brauchst du eine Partei.") else if (i.kanzlerkandidat) nein("Du bist bereits nominiert.") else if (s.parlamente.getValue("BT").naechste - s.tag > 420) nein("Die Partei entscheidet erst im Jahr vor der Wahl.") else if (!p.eigene && !s.hat(AmtTyp.PARTEIVORSITZ) && s.aemterVon(ICH).none { it.typ.rang >= 48 && s.tag - it.seit > 540 }) nein("Die Gremien erwarten anderthalb Jahre Erfahrung in einem Mandat oder Amt auf Landes- oder Bundesebene.") else if ((s.stand["BT"]?.get(p.id) ?: 0.0) < 10) nein("Mit Umfragewerten unter 10 % benennt die Partei Spitzenkandidaten, aber keine Kanzlerkandidatur.") else { val f = Parteiwesen.rueckhalt(s, ICH, Ebene.BUND); val x = f.sumOf { it.wert } + (if (s.hat(AmtTyp.PARTEIVORSITZ)) 25 else 0) + s.normal() * 4; val z = 62 * s.szenario.schwierigkeit.ki * (if (p.eigene) 0.5 else 1.0); if (x > z) { i.kanzlerkandidat = true; Waehler.impuls(s, p.id, (i.bekannt - 45) / 700, "Kanzlerkandidatur"); Medien.bericht(s, "Bund", "${p.kurz}: ${s.spieler.name} führt in die Bundestagswahl", "Die Gremien haben die Kanzlerkandidatur beschlossen.", 5, "kongress"); Ergebnis(true, "Die Gremien nominieren dich.", f) } else Ergebnis(false, "Die Gremien entscheiden sich gegen dich. Dir fehlt Rückhalt (${x.toInt()} von ${z.toInt()}).", f) } }
            is Befehl.BringeEin -> einbringen(b)
            is Befehl.HaushaltEinbringen -> mit(Recht.HAUSHALT_BUND) {
                val j = s.tag.datum.year + if (b.nachtrag) 0 else 1
                val e = if (b.nachtrag) Oekonomie.nachtragsentwurf(s) else Oekonomie.entwurf(s, j)
                val titel = if (b.nachtrag) "Nachtragshaushalt $j" else "Bundeshaushalt $j"
                if (e.jahr != j) nein("Für dieses Jahr liegt kein laufender Haushalt vor.")
                else if (s.vorlagen.any { it.haushalt?.jahr == j && (!it.stufe.beendet || (!b.nachtrag && it.stufe == VorlagenStufe.IN_KRAFT)) }) nein("Ein Haushaltsentwurf $j ist bereits im Verfahren oder beschlossen.")
                else if (b.ausgaben.any { (r, v) -> r !in e.ausgaben || !v.isFinite() || v < 0 }) nein("Ungültige Ressortansätze.")
                else {
                    for ((r, v) in b.ausgaben) e.ausgaben[r] = v.coerceIn(e.ausgaben.getValue(r) * 0.6, e.ausgaben.getValue(r) * 1.6)
                    e.nka = (-e.saldo).r1(); val rahmen = Oekonomie.kreditrahmen(s)
                    if (e.nka > rahmen + 0.6) nein("Die Nettokreditaufnahme (${e.nka.zahl()} Mrd. €) überschreitet den Rahmen der Schuldenregel (${rahmen.zahl()} Mrd. €).")
                    else {
                        Parlamente.einbringen(s, "haushalt", Ebene.BUND, "BT", 100, "", ICH, s.spieler.partei ?: "", titel, haushalt = e)
                        if (!b.nachtrag) s.entscheidungen.removeAll { it.art == "haushalt" }
                        ok("$titel eingebracht.")
                    }
                }
            }
            is Befehl.KoalitionPartner -> bildung(b.parlament) { g -> Regieren.setzePartner(s, g, b.partner.filter { it != g.fuehrung }); g.phase = "verhandlung"; ok("Gespräche aufgenommen.") }
            is Befehl.KoalitionPunkt -> bildung(b.parlament) { g -> g.punkte.firstOrNull { it.feld == b.feld }?.haltung = b.haltung.coerceIn(0, 2); ok("") }
            is Befehl.KoalitionRessort -> bildung(b.parlament) { g -> if (b.ressort == "kanzleramt") nein("Das Kanzleramt bleibt bei der führenden Partei.") else if (b.partei != g.fuehrung && b.partei !in g.partner) nein("Diese Partei verhandelt nicht mit.") else { g.ressorts[b.ressort] = b.partei; ok("") } }
            is Befehl.KoalitionVorlegen -> bildung(b.parlament) { g -> Regieren.vorlegen(s, g).let { Ergebnis(it.first, it.second) } }
            is Befehl.Ernenne -> mit(Recht.MINISTER_BERUFEN) { val p = s.personen[b.person]; val alt = s.inhaber(AmtTyp.MINISTER, b.ressort); val r = s.regierungen.getValue("BT"); if (p == null || b.ressort !in s.bundesressorts) nein("Unbekannte Person.") else if (p.partei !in r.parteien) nein("Diese Person gehört keiner Regierungspartei an.") else { if (alt != null && alt.partei != p.partei && alt.partei != null) { r.vertrauen[alt.partei!!] = ((r.vertrauen[alt.partei!!] ?: 50) - 18).coerceAtLeast(0) } else if (alt != null && alt.partei != s.spieler.partei) r.vertrauen[alt.partei!!] = ((r.vertrauen[alt.partei!!] ?: 50) - 7).coerceAtLeast(0); alt?.merke(s.tag, "Aus dem Kabinett entlassen", -18); Regieren.ernenne(s, b.ressort, b.person); Regieren.kabinettFuellen(s); ok("${p.name} übernimmt ${s.bundesressorts[b.ressort]}.") } }
            Befehl.Kabinettssitzung -> mit(Recht.KABINETT) { zeit(1, 12) { val r = s.regierungen.getValue("BT"); if (s.tag - (s.story.marken["kabinett"] ?: -99) < 6 && "kabinett" in s.story.marken) ok("!Das Kabinett hat erst in dieser Woche getagt.") else { s.story.marken["kabinett"] = s.tag; r.parteien.forEach { r.vertrauen[it] = ((r.vertrauen[it] ?: 55) + 2).coerceAtMost(100) }; val v = s.vorlagen.filter { it.stufe == VorlagenStufe.KABINETT }; v.forEach { it.naechste = s.tag + 1 }; Leben.lerne(s, Attr.FUEHRUNG, 6); val a = s.wirtschaft.ind.minBy { it.value }; ok("Das Kabinett berät ${v.size} Vorlagen. Schwachpunkt laut Lagebericht: ${Ind.valueOf(a.key).titel}.") } } }
            Befehl.Vertrauensfrage -> mit(Recht.VERTRAUENSFRAGE) { if (s.parlamente.getValue("BT").aufgeloest) nein("Der Bundestag ist bereits aufgelöst.") else { val (g, a) = Regieren.vertrauensfrage(s); Ergebnis(g, if (g) "Der Bundestag spricht dir das Vertrauen aus (${a.ja.values.sum()} Stimmen)." else "Keine Mehrheit (${a.ja.values.sum()} von ${a.noetig}). Es kommt zur Neuwahl.") } }
            is Befehl.Misstrauensvotum -> mit(Recht.MISSTRAUEN) { if (s.parlamente.getValue("BT").aufgeloest) nein("Der Bundestag ist bereits aufgelöst.") else if (s.tag - (s.story.marken["misstrauen"] ?: -999) < 120 && "misstrauen" in s.story.marken) nein("Ein erneuter Antrag so kurz danach wäre aussichtslos.") else { s.story.marken["misstrauen"] = s.tag; Regieren.misstrauensvotum(s, b.nachfolge).let { Ergebnis(it.first, it.second) } } }
            is Befehl.TrittZurueck -> s.aemter.firstOrNull { it.person == ICH && it.typ == b.typ && it.ref == b.ref }?.let { a -> Karriere.verliere(s, a, "Rücktritt"); if (a.typ == AmtTyp.KANZLER) Regieren.starteBildung(s, "BT") else if (a.typ == AmtTyp.MP) Regieren.starteBildung(s, "LT-${a.ref}") else if (a.typ == AmtTyp.MINISTER) Regieren.kabinettFuellen(s) else if (a.typ == AmtTyp.PARTEIVORSITZ || a.typ == AmtTyp.LANDESVORSITZ) s.aemter += Amt(a.typ, a.ref, (s.personen.values.filter { it.partei == s.spieler.partei && it.id != ICH && it.aktiv && !it.real }.maxByOrNull { it.ambition } ?: Personal.fiktiv(s, s.spieler.partei, s.spieler.land)).id, s.tag); if (a.typ.rang >= 60) Medien.bericht(s, "Bund", "${s.spieler.name} tritt zurück", "Der Schritt kommt für viele überraschend.", 4, "presse"); ok("Du hast das Amt niedergelegt.") } ?: nein("Dieses Amt hast du nicht.")
            is Befehl.Diplomatie -> { val a = Aussen.AKTIONEN.firstOrNull { it.id == b.aktion } ?: return nein("Unbekannte Maßnahme."); mit(a.recht) { val l = s.welt.staaten[b.iso] ?: return@mit nein("Unbekanntes Land."); if (s.tag - l.letzteAktion < 5 && l.letzteAktion > 0) nein("Lass den Gesprächspartnern ein paar Tage Zeit.") else zeit(a.slots, a.energie) { val r = Aussen.ausfuehren(s, b.iso, a); Leben.lerne(s, Attr.VERHANDLUNG, 5); Ergebnis(r.first, r.second) } } }
            is Befehl.Beschaffe -> mit(Recht.WEHR_PLANEN) { val p = Wehrwesen.PROJEKTE.firstOrNull { it.id == b.projekt } ?: return@mit nein("Unbekanntes Vorhaben."); Wehrwesen.beschaffen(s, p)?.let(::nein) ?: ok("Vorlage über ${p.mrd.zahl()} Mrd. € geht an den Bundestag.") }
            is Befehl.BeantrageEinsatz -> mit(Recht.EINSATZ_BEANTRAGEN) { val d = Inhalt.weltNachIso[b.iso] ?: return@mit nein("Unbekanntes Land."); if (s.wehr.einsaetze.count { it.aktiv } >= 6) nein("Die Kräfte sind ausgelastet.") else { val (t, n, k) = when (b.art) { "Hilfe" -> Triple("Humanitäre Unterstützung", 220, 60.0); "Frieden" -> Triple("Friedensmission unter UN-Mandat", 480, 140.0); else -> Triple("Ausbildungsmission", 160, 45.0) }; val e = Einsatz(s.neu("ei"), "$t: ${d.name}", b.iso, n, k, s.tag, s.tag + 365, false, b.art); s.wehr.einsaetze.add(0, e); Parlamente.einbringen(s, "einsatz", Ebene.BUND, "BT", 100, "", ICH, s.regierungen.getValue("BT").parteien.first(), "Mandat: ${e.titel}", einsatz = e.id); ok("Der Antrag liegt dem Bundestag vor. Ohne Zustimmung findet kein Einsatz statt.") } }
            is Befehl.BeendeEinsatz -> mit(Recht.EINSATZ_BEANTRAGEN) { s.wehr.einsaetze.firstOrNull { it.id == b.id && it.aktiv }?.let { it.aktiv = false; ok("Geordneter Abzug eingeleitet.") } ?: nein("Dieser Einsatz läuft nicht.") }
            is Befehl.Kommunalprojekt -> mit(Recht.BUERGERMEISTER) { val g = s.gemeinden.getValue(i.gemeinde); val p = KOMMUNAL.firstOrNull { it.first == b.art } ?: return@mit nein("Unbekanntes Projekt."); val k = g.ew * p.third.first; if (g.projekte.count { !it.abgeschlossen } >= 4) nein("Die Verwaltung kann höchstens vier Projekte gleichzeitig steuern.") else if (g.kasse < k * 0.4) nein("Die Stadtkasse gibt das nicht her (${k.euro()}).") else { g.kasse -= k * 0.6; g.schulden += k * 0.4; g.projekte.add(0, Projekt(s.neu("pr"), p.second, k, s.tag + 420, p.third.second, 4.5)); ok("${p.second} beschlossen, Fertigstellung in rund 14 Monaten.") } }
            is Befehl.PartnerErstellen -> if (!i.romantik) nein("Romantische Beziehungen sind ausgeschaltet.") else if (i.partnerschaft != null) nein("Du triffst dich bereits mit jemandem.") else if (b.entwurf.geb.plusJahre(18) > s.tag) nein("Partnerinnen und Partner müssen mindestens 18 Jahre alt sein.") else if (b.entwurf.vor.isBlank()) nein("Bitte einen Namen eingeben.") else Leben.partnerAnlegen(s, b.entwurf).let { ok("${it.vor} ist nun Teil deiner Geschichte.") }
            is Befehl.MitPartner -> { val a = Leben.PARTNERAKTIONEN.firstOrNull { it.id == b.aktion } ?: return nein("Unbekannt."); val ps = i.partnerschaft; if (ps == null) nein("Derzeit gibt es niemanden, mit dem du das planen kannst.") else if (ps.naehe < a.abNaehe) nein("Dafür kennt ihr euch noch nicht gut genug.") else if (a.nurPaar && ps.stufe !in Leben.PAARSTUFEN) nein("Das passt erst in einer Beziehung.") else if (a.kosten > i.konto) nein("Dein Konto reicht nicht (${a.kosten.euro()}).") else if (i.energie < a.energie) nein("Dir fehlt heute die Energie dafür.") else {
                val maske = Leben.partnerZeit(s, a.slots)
                    ?: return nein("Heute habt ihr nicht genug gemeinsame freie Zeit. Prüfe den Tagesplan oder wähle einen anderen Tag.")
                val text = Leben.mitPartner(s, a)
                i.konto -= a.kosten; i.energie -= a.energie; i.belegt = i.belegt or maske
                ok(text)
            } }
            is Befehl.Beziehungsschritt -> ok(Leben.schritt(s, b.id))
            is Befehl.FreierModus -> { s.freierModus = b.an; ok(if (b.an) "Freier Modus an. Du verteilst Fähigkeiten und Wissen ohne Grenze." else "Freier Modus aus. Deine Werte bleiben, weiter geht es mit Übung und Kursen.") }
            is Befehl.SetzeFaehigkeiten -> if (!s.freierModus) nein("Das geht nur im freien Modus.") else if (b.attr.any { (k, v) -> k !in s.spieler.attr.indices || v !in 0..100 } || b.wissen.any { (k, v) -> k !in 0 until FELDER || v !in 0..100 }) nein("Werte liegen zwischen 0 und 100.") else { b.attr.forEach { (k, v) -> s.spieler.attr[k] = v }; b.wissen.forEach { (k, v) -> if (v == 0) i.fachgebiete.remove(k) else i.fachgebiete[k] = v }; ok("Übernommen.") }
            is Befehl.Romantik -> { i.romantik = b.an; ok(if (b.an) "Romantische Begegnungen sind möglich." else "Romantische Begegnungen sind ausgeschaltet.") }
            is Befehl.Umziehen -> umziehen(b)
            is Befehl.Kaufe -> kaufe(b.was)
            is Befehl.Spare -> if (b.betrag >= 0 && b.betrag > i.konto || b.betrag < 0 && -b.betrag > i.erspartes) nein("So viel Geld ist nicht vorhanden.") else { i.konto -= b.betrag; i.erspartes += b.betrag; ok(if (b.betrag >= 0) "${b.betrag.euro()} zurückgelegt." else "${(-b.betrag).euro()} vom Ersparten entnommen.") }
            is Befehl.Kredit -> if (b.betrag > 0) { val max = (Leben.monatsrechnung(s).filter { it.betrag > 0 }.sumOf { it.betrag } * 9 - i.schulden).coerceAtLeast(0.0); if (b.betrag > max) nein("Die Bank gewährt höchstens ${max.euro()}.") else { i.schulden += b.betrag * 1.01; i.konto += b.betrag; ok("Kredit über ${b.betrag.euro()} aufgenommen.") } } else { val x = minOf(-b.betrag, i.schulden, i.konto); if (x <= 0) nein("Es gibt nichts zu tilgen.") else { i.schulden -= x; i.konto -= x; ok("${x.euro()} getilgt.") } }
            is Befehl.WechsleBeruf -> { val n = BERUFE.firstOrNull { it.id == b.id } ?: return nein("Unbekannter Beruf."); if (i.beruf == "politik") nein("Während deines Mandats ruht der Beruf.") else if (i.ruhestand) nein("Du bist im Ruhestand.") else if (s.tag - (s.story.marken["beruf"] ?: -999) < 180 && "beruf" in s.story.marken) nein("Ein erneuter Wechsel ist erst nach einem halben Jahr sinnvoll.") else if (n.id == "mitarbeit" && s.spieler.partei == null) nein("Dafür brauchst du eine Partei.") else { s.story.marken["beruf"] = s.tag; i.beruf = n.id; i.gehalt = n.gehalt * s.wirtschaft.preisniveau / 100; i.arbeitszeit = n.stunden; s.spieler.beruf = n.titel; i.werdegang += Chronik(s.tag, "Beruf", n.titel); i.stress = (i.stress + 5).coerceAtMost(100); ok("Neue Stelle: ${n.titel}.") } }
            Befehl.FreierTag -> { val j = "urlaub:${s.tag.datum.year}"; val n = s.story.marken[j] ?: 0; if (!s.tag.arbeitstag || i.arbeitszeit == 0) nein("Heute hast du ohnehin frei.") else if (n >= 28) nein("Dein Urlaub für dieses Jahr ist aufgebraucht.") else if ("frei:${s.tag}" in s.story.marken) nein("Heute hast du bereits frei genommen.") else { s.story.marken[j] = n + 1; s.story.marken.keys.filter { it.startsWith("frei:") }.forEach { s.story.marken.remove(it) }; s.story.marken["frei:${s.tag}"] = 1; i.belegt = i.belegt and (if (i.arbeitszeit == 2) 4 else 6); i.energie = (i.energie + if (i.arbeitszeit == 2) 14 else 6).coerceAtMost(100); ok("Du nimmst dir heute frei (${n + 1} von 28 Tagen).") } }
            Befehl.Ruhestand -> ruhestand()
            is Befehl.Delegation -> { if (b.an && b.was != "termine" && i.stab.isEmpty() && s.rangstufe() < 3) nein("Dafür brauchst du ein Team. Das kommt mit einem größeren Mandat.") else { if (b.an) i.delegation += b.was else i.delegation -= b.was; ok(if (b.an) "Übernimmt dein Team." else "Entscheidest du selbst.") } }
            Befehl.StabErweitern -> { val max = when (s.rangstufe()) { 0, 1, 2 -> 0; 3 -> 2; 4 -> 4; 5 -> 8; else -> 12 }; if (i.stab.size >= max) nein(if (max == 0) "Ein eigenes Team bekommst du mit einem Landtags- oder Bundestagsmandat." else "Mehr als $max Stellen sind in deinem Amt nicht vorgesehen.") else { Leben.stabEinstellen(s, 1); ok("${s.personen[i.stab.last()]?.name} verstärkt dein Team.") } }
            is Befehl.Foto -> { s.personen[b.person]?.foto = b.pfad; ok("Bild gespeichert.") }
            is Befehl.ParteiLogo -> if (s.meinePartei?.eigene != true) nein("Nur bei der eigenen Partei möglich.") else { s.meinePartei!!.logo = b.pfad; ok("Logo gespeichert.") }
            is Befehl.ErinnerungsFoto -> { i.partnerschaft?.fotos?.let { if (b.an) it.add(0, b.pfad) else it.remove(b.pfad) }; ok("") }
            is Befehl.Tagebuch -> if (b.text.isBlank()) nein("Schreib zuerst etwas.") else { s.chronik.add(0, Chronik(s.tag, "Tagebuch", "Eigener Eintrag", b.text.take(800), privat = true)); ok("Eintrag gespeichert.") }
            is Befehl.ArtikelGelesen -> { s.news.firstOrNull { it.id == b.id }?.gelesen = true; ok("") }
            is Befehl.NeuerLebenslauf -> neuerLebenslauf(b)
        }
    }

    private inline fun bildung(id: String, f: (Regierungsbildung) -> Ergebnis): Ergebnis { val g = s.bildungen.firstOrNull { it.parlament == id } ?: return nein("Derzeit finden keine Verhandlungen statt."); if (g.fuehrung != s.spieler.partei || !s.darf(Recht.KOALITION, id)) return nein(Recht.KOALITION.begruendung); if (g.phase == "wahl") return nein("Der Vertrag ist bereits geschlossen."); return f(g) }

    private fun einbringen(b: Befehl.BringeEin): Ergebnis {
        val ms = Parlamente.module(b.massnahmen); if (ms.isEmpty() || ms.size > 3) return nein("Wähle ein bis drei Bausteine.")
        if (ms.any { b.ebene !in it.ebenen }) return nein("Mindestens ein Baustein liegt außerhalb der Zuständigkeit dieser Ebene.")
        val (recht, parl) = when (b.ebene) { Ebene.KOMMUNE -> Recht.ANTRAG_KOMMUNE to "KO-${s.ich.gemeinde}"; Ebene.LAND -> Recht.GESETZ_LAND to "LT-${s.spieler.land}"; else -> Recht.GESETZ_BUND to "BT" }
        return mit(recht) {
            if (s.parlamente[parl]?.aufgeloest == true) return@mit nein("Das Parlament ist aufgelöst. Neue Vorlagen sind erst nach der Wahl möglich.")
            if (s.parlamente[parl] == null) return@mit nein("Hier gibt es keinen Rat.")
            if (s.vorlagen.count { it.ich && !it.stufe.beendet } >= (if (s.hat(AmtTyp.KANZLER)) 4 else if (s.rangstufe() >= 5) 2 else 1)) return@mit nein("Du hast bereits so viele Vorlagen im Verfahren, wie dein Büro betreuen kann.")
            if (s.vorlagen.any { it.massnahme == b.massnahmen && it.parlament == parl && s.tag - it.eingebracht < 360 && it.stufe != VorlagenStufe.AUFGEHOBEN }) return@mit nein("Über diese Vorlage wurde vor Kurzem beraten.")
            if (ms.all { Parlamente.giltBereits(s, it.id, b.ebene, parl, b.skala.coerceIn(10, 150)) }) return@mit nein(if (ms.size == 1) "„${ms[0].titel}“ gilt hier bereits in diesem Umfang. Ändere den Umfang oder wähle ein anderes Vorhaben." else "Alle Bausteine gelten hier bereits in diesem Umfang.")
            if (b.ebene != Ebene.KOMMUNE && s.tag - (s.story.marken["einbringen"] ?: -999) < (if (s.rangstufe() >= 5) 21 else 60) && "einbringen" in s.story.marken) return@mit nein("Fachleute und Fraktion brauchen noch Zeit für deine letzte Vorlage.")
            zeit(1, 14) { s.story.marken["einbringen"] = s.tag; val reg = b.ebene == Ebene.BUND && (s.hat(AmtTyp.KANZLER) || s.hat(AmtTyp.MINISTER)); val v = Parlamente.einbringen(s, b.massnahmen, b.ebene, parl, b.skala.coerceIn(10, 150), "haushalt", ICH, s.spieler.partei ?: "", b.titel.ifBlank { null }?.take(70), b.laufzeit, regierung = reg); Leben.lerne(s, Attr.FACHWISSEN, 7); Leben.lerne(s, Attr.STRATEGIE, 5); ms.flatMap { it.linien.keys }.forEach { s.ich.fachgebiete.merge(it, 4, Int::plus) }; ok("„${v.titel}“ eingebracht. ${v.stufe.titel}.") }
        }
    }

    private fun umziehen(b: Befehl.Umziehen): Ergebnis {
        val w = Leben.WOHNUNGEN.firstOrNull { it.id == b.typ } ?: return nein("Unbekannte Wohnung."); val g = Inhalt.gemeinden.firstOrNull { it.id == b.gemeinde } ?: return nein("Unbekannter Ort."); val i = s.ich; val pn = s.wirtschaft.preisniveau / 100
        val neuland = g.land != s.spieler.land; if (neuland && (s.hat(AmtTyp.MDL) || s.hat(AmtTyp.LANDESMINISTER) || s.hat(AmtTyp.MP))) return nein("Mit einem Landesmandat musst du im Land wohnen bleiben.")
        val kosten = if (b.kauf) w.kauf * pn * 0.22 + 4000 else 1500 + w.miete * pn * 2; if (b.kauf && w.kauf == 0.0) return nein("Diese Wohnform gibt es nur zur Miete.")
        if (i.konto + i.erspartes < kosten) return nein("Dafür brauchst du ${kosten.euro()} Eigenmittel.")
        val erl = if (i.wohnung.eigentum) i.wohnung.wert * 0.95 else 0.0; var r = kosten - erl; if (r < 0) { i.konto += -r; r = 0.0 }; val vomKonto = minOf(i.konto, r); i.konto -= vomKonto; i.erspartes -= r - vomKonto; if (b.kauf) i.schulden += w.kauf * pn * 0.78
        val alt = Leben.wohnung(b.typ, g.name, b.kauf); i.wohnung = Wohnung(alt.typ, alt.titel, alt.gemeinde, alt.miete * pn, alt.eigentum, alt.wert * pn, alt.komfort)
        if (g.id != i.gemeinde) { s.aemter.filter { it.person == ICH && (it.typ in setOf(AmtTyp.GEMEINDERAT, AmtTyp.BUERGERMEISTER, AmtTyp.ORTSVORSTAND, AmtTyp.KREISVORSITZ) || neuland && it.typ in setOf(AmtTyp.LANDESVORSITZ, AmtTyp.LANDESVORSTAND)) }.forEach { Karriere.verliere(s, it, "Umzug") }; i.gemeinde = g.id; s.spieler.land = g.land; s.spieler.gemeinde = g.id; if (neuland && s.spieler.partei == "cdu" && g.land == "BY") s.spieler.partei = "csu" else if (neuland && s.spieler.partei == "csu") s.spieler.partei = "cdu"; val gm = s.gemeinden.getValue(g.id); if ("KO-${g.id}" !in s.parlamente) Wahlen.kommunalparlament(s, gm, generateSequence(g.wahl) { it.plusJahre(5) }.first { it > s.tag + 60 }.naechsterSonntag()); Parteiwesen.ortsverband(s); s.wahltermine.removeAll { !it.erledigt && (it.art == "KO" && it.ref != "KO-${g.id}" || it.art == "BM" && it.ref != g.id) } }
        i.werdegang += Chronik(s.tag, "Privat", "Umzug: ${alt.titel} in ${g.name}"); i.stress = (i.stress + 8).coerceAtMost(100); return ok("Neue Adresse: ${alt.titel} in ${g.name}.")
    }
    private fun kaufe(w: String): Ergebnis {
        val i = s.ich; val pn = s.wirtschaft.preisniveau / 100
        Leben.FAHRZEUGE.firstOrNull { it.first == w }?.let { f -> if (f.second * pn > i.konto + i.erspartes) return nein("Dafür fehlen dir ${(f.second * pn - i.konto - i.erspartes).euro()}."); val k = minOf(i.konto, f.second * pn); i.konto -= k; i.erspartes -= f.second * pn - k; i.fahrzeug = f.first; return ok("Gekauft: ${f.first}.") }
        Leben.ANSCHAFFUNGEN.firstOrNull { it.first == w }?.let { a -> if (w in i.anschaffungen) return nein("Das besitzt du schon."); if (a.second * pn > i.konto) return nein("Dafür reicht dein Konto nicht."); i.konto -= a.second * pn; i.anschaffungen += a.first; i.zufrieden = (i.zufrieden + a.third).coerceAtMost(100); return ok("Gekauft: ${a.first}. Zufriedenheit +${a.third}.") }
        return nein("Das gibt es hier nicht.")
    }

    // ----------------------------------------------------------- Termine
    private fun absage(t: Termin) { for (p in t.personen) { val x = s.personen[p] ?: continue; if (t.privat && t.personen.size == 1 && t.tag <= s.tag) { if (t.art == "geburtstag") Bindung.geburtstagVergessen(s, x) else Bindung.versetzt(s, x) }; x.beziehung?.let { it.vertrauen = (it.vertrauen - 3).coerceAtLeast(0) }; if (p == s.ich.partnerschaft?.person) s.ich.partnerschaft!!.let { it.zufrieden = (it.zufrieden - if (t.vorbereitung > 0) 12 else 6).coerceAtLeast(0) } }; if (t.art == "versammlung") s.ich.ansehen = (s.ich.ansehen - 0.4).coerceAtLeast(0.0) }
    fun nimmWahr(t: Termin): Ergebnis {
        if (t.tag != s.tag) return nein("Der Termin ist am ${t.tag.kurz()}.")
        if (s.ich.belegt shr t.zeit and 1 == 1) { if (Aktionen.frei(s) == 0) return nein("Zu dieser Zeit bist du bereits belegt.") }
        if (s.ich.energie < 5) return nein("Du bist zu erschöpft."); Aktionen.belege(s, 1, t.zeit); s.ich.energie = (s.ich.energie - if (t.privat) 4 else 9).coerceAtLeast(0); t.status = "erledigt"
        val v = t.vorbereitung; for (p in t.personen) { val x = s.personen[p] ?: continue; if (x.id == s.ich.partnerschaft?.person) { Personal.kenne(s, x).let { it.sympathie = (it.sympathie + 4 + v).coerceAtMost(100); it.vertrauen = (it.vertrauen + 3).coerceAtMost(100); it.respekt = (it.respekt + v).coerceAtMost(100) }; x.zuletzt = s.tag; if (t.ref != "aussprache" && t.art != "helfen") { val b = x.beziehung!!; val art = if (t.titel.startsWith("Abendessen")) "essen" else if (t.titel.startsWith("Filmabend")) "kino" else "treffen"; b.begegnungen++; b.persoenlich++; b.zuletztJe["erlebt:$art"] = s.tag; b.verlauf.add(0, Erinnerung(s.tag, t.titel, 5)); while (b.verlauf.size > 24) b.verlauf.removeAt(b.verlauf.lastIndex) } } else { Personal.kenne(s, x); if (t.ref != "aussprache" && t.art != "helfen") Netzwerk.begegnung(s, x, if (t.art == "kontakt") t.ref else if (t.art == "versammlung") "parteiarbeit" else if (t.art in setOf("treffen", "arbeitsgespraech", "geburtstag", "infostand")) t.art else "arbeitstermin", v) } }
        val text = when (t.art) {
            "versammlung" -> { s.ich.ansehen = (s.ich.ansehen + 0.9 + v * 0.3).coerceAtMost(100.0); s.ich.netzwerk = (s.ich.netzwerk + 0.5).coerceAtMost(100.0); Leben.lerne(s, Attr.VERHANDLUNG, 3); s.personen.values.filter { it.partei == s.spieler.partei && it.gemeinde == s.ich.gemeinde && it.beziehung == null && it.id != ICH }.take(2).forEach { Personal.kenne(s, it) }; "Lebhafte Diskussion, neue Gesichter kennengelernt." }
            "gruendung" -> { Parteiwesen.gruendungsversammlung(s, t.ref); "Die Gründung ist beschlossen." }
            "partner", "feier" -> { s.ich.partnerschaft?.let { it.naehe = (it.naehe + 5 + v).coerceAtMost(100); it.zufrieden = (it.zufrieden + 8 + v).coerceAtMost(100); it.letzteZeit = s.tag; if (t.titel.startsWith("Jahrestag") || t.titel.startsWith("Geburtstag")) it.meilensteine.add(0, Erinnerung(s.tag, t.titel, 6)) }; s.ich.stress = (s.ich.stress - 9).coerceAtLeast(0); s.ich.zufrieden = (s.ich.zufrieden + 5).coerceAtMost(100); "Ein Abend nur für euch." }
            "helfen" -> s.personen[t.personen.firstOrNull()]?.let { Bindung.helfen(s, it) } ?: "Der Termin fällt aus."
            "infostand" -> { s.ich.ansehen = (s.ich.ansehen + 0.7).coerceAtMost(100.0); s.ich.bekannt = (s.ich.bekannt + 0.3).coerceAtMost(100.0); Leben.lerne(s, Attr.EMPATHIE, 4); "Zwei Stunden Gespräche, kalte Finger und ein paar Menschen, die wirklich zugehört haben." }
            "treffen", "privat", "geburtstag" -> { s.ich.partnerschaft?.takeIf { it.person in t.personen }?.let { it.naehe = (it.naehe + 7).coerceAtMost(100); it.letzteZeit = s.tag }; s.ich.stress = (s.ich.stress - 5).coerceAtLeast(0); s.ich.zufrieden = (s.ich.zufrieden + 3).coerceAtMost(100); s.personen[t.personen.firstOrNull()]?.let { x -> if (x.real) "Gutes Gespräch, ihr versteht euch besser." else { val art = if (t.art == "geburtstag") "geburtstag" else "treffen"; Bindung.szene(s, x, art).also { Bindung.danach(s, x, art) } + Bindung.entdecke(s, x) } } ?: "Zeit für dich." }
            "interview" -> { val g = s.chance((0.45 + s.spieler.attr[Attr.MEDIEN.ordinal] / 150.0 + v * 0.06).coerceAtMost(0.96)); s.ich.bekannt = (s.ich.bekannt + if (g) 1.6 else 0.7).coerceAtMost(100.0); Leben.lerne(s, Attr.MEDIEN, 7); if (g) "Ein gelungenes Interview." else { s.ich.glaub = (s.ich.glaub - 1).coerceAtLeast(0.0); "Du verhaspelst dich bei einer Zahl." } }
            "arbeitsgespraech" -> { s.ich.netzwerk = (s.ich.netzwerk + 1.5).coerceAtMost(100.0); s.ich.ansehen = (s.ich.ansehen + 1 + v * 0.4).coerceAtMost(100.0); "Ein sachliches Gespräch mit dem Büro. Man kennt nun deinen Namen." }
            "kontakt" -> kontakttermin(t)
            "parteitag" -> { val l = Netzwerk.treffeAuf(s, "parteitag", 3) { it.partei == s.spieler.partei && s.aemterVon(it.id).any { a -> a.typ.rang >= 48 } }; s.ich.ansehen = (s.ich.ansehen + 0.8 + v * 0.3).coerceAtMost(100.0); Leben.lerne(s, Attr.STRATEGIE, 5); if (l.isEmpty()) "Ein langer Tag mit vielen Abstimmungen." else "Zwischen den Abstimmungen sprichst du mit ${l.joinToString(", ") { it.name }}." }
            "aufstellung", "parteiwahl" -> { s.kandidaturen.firstOrNull { it.id == t.ref }?.let { it.werbung += v + 2 }; "Du hältst deine Bewerbungsrede. Am Abend wird ausgezählt." }
            else -> "Termin wahrgenommen."
        }
        if (t.serie > 0) s.termine += Termin(s.neu("t"), t.tag + t.serie, t.zeit, t.titel, t.ort, t.art, t.personen, serie = t.serie)
        Leben.abgleich(s); return ok(text)
    }

    private fun kontakttermin(t: Termin): String {
        val p = s.personen[t.personen.firstOrNull()] ?: return "Der Termin fällt aus."; val a = Netzwerk.NACH_ID[t.ref]; val w = Netzwerk.wer(p)
        a?.kosten?.let { k -> s.ich.konto -= k }
        if (t.ref == "aussprache") { val gut = Bindung.versoehne(s, p, true); if (gut) Netzwerk.begegnung(s, p, "aussprache", 1); return if (gut) "Ihr redet lange und sagt euch auch das Unbequeme. Danach ist es wieder gut." else "Ihr redet, aber es sitzt noch zu tief. ${p.vor} braucht mehr Zeit." }
        if (a?.persoenlich == true) { s.ich.stress = (s.ich.stress - 6).coerceAtLeast(0); s.ich.zufrieden = (s.ich.zufrieden + 2).coerceAtMost(100) } else { s.ich.netzwerk = (s.ich.netzwerk + 0.8).coerceAtMost(100.0); Leben.lerne(s, Attr.VERHANDLUNG, 4) }
        val text = if (!p.real && t.ref in Bindung.SZENEN && p.kreis != Kreis.POLITIK) { Bindung.danach(s, p, t.ref); Bindung.szene(s, p, t.ref) + (if (t.ref == "runde") Bindung.rundeNachher(s, t.personen) else "") + Bindung.entdecke(s, p) } else when (t.ref) { "kino" -> "Ein schöner Abend mit $w, auf dem Heimweg redet ihr noch lange darüber."; "sport" -> "Du und $w seid beide außer Atem und gut gelaunt."; "kochen" -> "Du und $w kocht zusammen. Am Ende ist die Küche ein Schlachtfeld und das Essen gut."; "spieleabend" -> "Ein Spieleabend mit $w, bei dem niemand auf die Uhr schaut."; "tagesausflug" -> "Ein Tag draußen mit $w, ohne Termine und ohne Akten."; "projekt" -> { val fe = s.themen.indices.maxBy { s.themen[it] - kotlin.math.abs(p.pos[it] - s.spieler.pos[it]) / 90.0 }; s.ich.fachgebiete.merge(fe, 3, Int::plus); s.ich.ansehen = (s.ich.ansehen + 0.7).coerceAtMost(100.0); "Du und $w arbeitet einen gemeinsamen Vorschlag zu ${Feld.entries[fe].titel} aus." }; "arbeitstermin" -> "Ein sachliches Gespräch mit $w, beide nehmen Aufgaben mit."; "feier" -> "$w lernt deinen Freundeskreis kennen. Der Abend wird lang."; "spaziergang" -> "Ihr geht eine große Runde und redet auch über anderes als Politik."; else -> "Ein angenehmes Gespräch mit $w." }
        return text + (p.beziehung?.let { " Stand: ${Netzwerk.stufenname(p)}." } ?: "")
    }

    // ----------------------------------------------------------- Entscheidungen
    private fun entscheide(id: String, opt: Int): Ergebnis {
        val d = s.entscheidungen.firstOrNull { it.id == id } ?: return nein("Schon erledigt."); if (opt !in d.optionen.indices) return nein("Unbekannte Auswahl.")
        fun fertig(t: String) = ok(t).also { s.entscheidungen.remove(d) }
        val o = d.optionen[opt].text
        return when (d.art) {
            "bezirksamt" -> { val g = s.gemeinden.getValue(d.ref); val ja = opt == 0 && Wahlen.bezirksleitung(s, g, true); if (opt != 0) Wahlen.bezirksleitung(s, g); fertig(if (ja) "Die Mehrheit trägt dich. Du leitest nun das Bezirksamt." else if (opt == 0) "Die Mehrheit einigt sich auf eine andere Person." else "Du bleibst in der Bezirksversammlung.") }
            "laenderrunde" -> fertig(Arbeitsplatz.laenderrundeEntscheiden(s, d.ref, opt))
            "einladung" -> fertig(Netzwerk.einladung(s, d.ref, opt == 0))
            "bindung" -> { val text = Bindung.entscheide(s, d.ref, opt); s.chronik.add(0, Chronik(s.tag, "Privat", d.titel, "$o. $text", privat = true)); fertig(text) }
            "story" -> { val t = Story.waehle(s, d, opt); s.chronik.add(0, Chronik(s.tag, "Ereignis", d.titel, "$o. $t")); fertig(t) }
            "abstimmung" -> { s.story.marken["stimme:${d.ref}"] = opt; val v = s.vorlagen.firstOrNull { it.id == d.ref }; val l = v?.let { Parlamente.linie(s, it) } ?: ""; fertig("Du stimmst mit $o." + if (v != null && listOf("ja", "nein", "enthaltung")[opt] != l) " Das weicht von der Linie deiner Fraktion ab." else "") }
            "koalition" -> if (opt == 0) nein("Öffne die Verhandlungen unter Politik.") else { s.bildungen.firstOrNull { it.parlament == d.ref }?.let { b -> b.ich = false; b.naechste = s.tag + 5; val pl = s.parlamente.getValue(d.ref); Regieren.koalitionen(s, pl).firstOrNull { s.spieler.partei !in it.first }?.let { k -> b.fuehrung = k.first[0]; b.phase = "sondierung"; b.partner.clear() }; (listOf(s.spieler.partei!!)).forEach { p -> Regieren.koalitionen(s, pl, true).filter { p in it.first }.forEach { b.gescheitert += it.first.sorted().joinToString("+") } } }; fertig("Deine Partei geht in die Opposition.") }
            "koalitionspartner" -> { val b = s.bildungen.firstOrNull { it.parlament == d.ref }; if (b == null) fertig("Die Gespräche sind bereits beendet.") else when (opt) { 0 -> { b.punkte.take(3).forEach { it.haltung = 0 }; fertig("Ihr setzt eigene Themen durch und nehmt weniger Ressorts.") }; 1 -> { val f = b.ressorts.entries.firstOrNull { it.value == b.fuehrung && it.key in setOf("inneres", "finanzen", "wirtschaft", "aussen") }?.key; if (f != null) b.ressorts[f] = s.spieler.partei!!; b.punkte.take(3).forEach { it.haltung = 2 }; fertig("Ihr sichert euch ${f?.let { s.bundesressorts[it] ?: LANDESRESSORTS[it] } ?: "mehr Einfluss"}, gebt aber bei Themen nach.") }; else -> { b.gescheitert += (listOf(b.fuehrung) + b.partner).sorted().joinToString("+"); b.phase = "sondierung"; b.naechste = s.tag + 4; b.partner.clear(); fertig("Ihr sagt ab. Die andere Seite sucht neue Partner.") } } }
            "minister" -> { if (opt == 0) { if (s.inhaber(AmtTyp.MINISTER, d.ref)?.partei == s.spieler.partei || s.inhaber(AmtTyp.MINISTER, d.ref) == null) Regieren.ernenne(s, d.ref, ICH) else return fertig("Das Ressort wurde inzwischen anders vergeben.") }; fertig(if (opt == 0) "Du übernimmst ${s.bundesressorts[d.ref]}." else "Du bleibst bei deiner bisherigen Arbeit.") }
            "staatssekretaer" -> { if (opt == 0) Karriere.erhalte(s, AmtTyp.STAATSSEKRETAER, d.ref); fertig(if (opt == 0) "Du unterstützt künftig ${s.bundesressorts[d.ref]}." else "Du lehnst dankend ab.") }
            "landesminister" -> { if (opt == 0) { s.aemter.removeAll { it.typ == AmtTyp.LANDESMINISTER && it.ref == d.ref && it.person != ICH }; Karriere.erhalte(s, AmtTyp.LANDESMINISTER, d.ref) }; fertig(if (opt == 0) "Du gehörst nun der Landesregierung an." else "Du lehnst ab.") }
            "generalsekretaer" -> { if (opt == 0) { s.aemter.removeAll { it.typ == AmtTyp.GENERALSEKRETAER && it.ref == d.ref }; Karriere.erhalte(s, AmtTyp.GENERALSEKRETAER, d.ref) }; fertig(if (opt == 0) "Der Parteitag bestätigt dich." else "Du lehnst ab.") }
            "btpraesident" -> { if (opt == 0) { s.aemter.removeAll { it.typ == AmtTyp.BTPRAESIDENT }; Karriere.erhalte(s, AmtTyp.BTPRAESIDENT, "") }; fertig(if (opt == 0) "Der Bundestag wählt dich ins Präsidium." else "Du bleibst im Plenum.") }
            "fraktionsamt" -> { if (opt == 0) { val (t, r) = d.ref.split("|"); if (t == "FRAKTIONSVORSITZ") s.aemter.removeAll { it.typ == AmtTyp.FRAKTIONSVORSITZ && it.ref == r }; Karriere.erhalte(s, AmtTyp.valueOf(t), r) }; fertig(if (opt == 0) "Die Fraktion wählt dich." else "Du verzichtest.") }
            "haushalt" -> { val j = d.ref.toInt(); Parlamente.einbringen(s, "haushalt", Ebene.BUND, "BT", 100, "", ICH, s.spieler.partei ?: "", "Bundeshaushalt $j", haushalt = Oekonomie.entwurf(s, j)); fertig("Der Entwurf geht in den Bundestag.") }
            "kabinettsvorlage" -> { val (m, sk) = d.ref.split(":"); if (opt < 2) { val mi = s.inhaber(AmtTyp.MINISTER, Inhalt.massnahmeNachId.getValue(m).ressort); Parlamente.einbringen(s, m, Ebene.BUND, "BT", if (opt == 0) sk.toInt() else sk.toInt() / 2, "haushalt", mi?.id ?: ICH, mi?.partei ?: s.spieler.partei ?: "", regierung = true) } else s.inhaber(AmtTyp.MINISTER, Inhalt.massnahmeNachId.getValue(m).ressort)?.partei?.let { p -> s.regierungen.getValue("BT").vertrauen.merge(p, -2, Int::plus) }; fertig(listOf("Die Vorlage geht ins Kabinett.", "Eine kleinere Fassung geht ins Kabinett.", "Zurückgestellt.")[opt]) }
            "eu" -> { s.welt.euVorhaben.firstOrNull { it.id == d.ref }?.let { it.position = listOf(2, 0, -2)[opt] }; if (opt == 1) s.welt.ansehen += 0.3; fertig(listOf("Deutschland stimmt zu.", "Du verhandelst über Änderungen.", "Deutschland lehnt ab.")[opt]) }
            "regierungskrise" -> fertig(when (opt) { 0 -> { val (g, _) = Regieren.vertrauensfrage(s); if (g) "Überraschend spricht dir der Bundestag das Vertrauen aus." else "Der Bundestag wird aufgelöst." }; 1 -> "Du regierst ohne eigene Mehrheit weiter und suchst für jede Vorlage Partner."; else -> { Regieren.starteBildung(s, "BT"); "Du lotest eine neue Koalition aus." } })
            "elternzeit" -> { val i = s.ich; when (opt) { 0 -> { i.urlaubBis = s.tag + 60; i.ansehen = (i.ansehen - 1).coerceAtLeast(0.0); i.partnerschaft?.let { it.zufrieden = (it.zufrieden + 15).coerceAtMost(100) }; i.kinder.forEach { it.bindung = 90 } }; 1 -> { i.stress += 6; i.partnerschaft?.let { it.zufrieden = (it.zufrieden + 5).coerceAtMost(100) } }; else -> { i.stress += 10; i.partnerschaft?.let { it.zufrieden = (it.zufrieden - 10).coerceAtLeast(0) } } }; fertig(listOf("Zwei Monate gehören der Familie.", "Ihr teilt euch die Zeit.", "Der Terminkalender bleibt voll.")[opt]) }
            "ausfertigung" -> { val v = s.vorlagen.firstOrNull { it.id == d.ref }; if (v != null && opt == 1) { v.stufe = VorlagenStufe.GESCHEITERT; v.verlauf += "${s.tag.kurz()}: Das Bundespräsidialamt verweigert die Ausfertigung."; s.ich.glaub += 1; Medien.institution(s, "Bundespräsidialamt stoppt Gesetz: ${v.titel}", "Nach Prüfung bestehen offenkundige verfassungsrechtliche Mängel.") } else v?.naechste = s.tag + 1; fertig(if (opt == 0) "Unterschrieben." else "Du begründest die Entscheidung öffentlich.") }
            else -> fertig("Erledigt.")
        }
    }

    private fun ruhestand(): Ergebnis { val i = s.ich; s.aemter.filter { it.person == ICH }.toList().forEach { Karriere.verliere(s, it, "Rückzug aus der Politik") }; s.kandidaturen.filter { it.status in setOf("angemeldet", "aufgestellt") }.forEach { it.status = "zurückgezogen" }; s.beendet = true; i.werdegang += Chronik(s.tag, "Leben", "Abschluss der politischen Laufbahn"); return ok("Deine Laufbahn ist abgeschlossen. Sieh dir deine Bilanz an.") }
    private fun neuerLebenslauf(b: Befehl.NeuerLebenslauf): Ergebnis {
        if (b.vor.isBlank() || b.nach.isBlank()) return nein("Bitte einen Namen eingeben."); if (b.geb.plusJahre(18) > s.tag) return nein("Die neue Figur muss mindestens 18 Jahre alt sein.")
        val alt = s.spieler; s.alterego += "${alt.name} (${alt.geb.datum.year}): ${s.ich.werdegang.count { it.art == "Amt" }} Stationen, ${s.ich.statistik["gesetze"] ?: 0} Gesetze"
        val neuId = s.neu("n"); val a = Person(neuId, alt.vor, alt.nach, alt.geb, alt.geschlecht, false, "Ruhestand", alt.partei, alt.land, alt.attr, alt.pos, 10, 60, 70, alt.look, Kreis.PRIVAT, "", alt.foto, gemeinde = alt.gemeinde); s.personen[neuId] = a
        val p = Person(ICH, b.vor.trim(), b.nach.trim(), b.geb, b.geschlecht, false, "Verwaltung", null, alt.land, IntArray(10) { 45 }, alt.pos.copyOf(), 65, 60, 70, b.look, gemeinde = alt.gemeinde); s.personen[ICH] = p
        for (x in s.personen.values) { x.beziehung = null; x.gedaechtnis.clear() }; Personal.kenne(s, a, 60, 60); s.threads.clear(); s.entscheidungen.clear(); s.termine.clear(); s.kampagne = null
        val g = s.ich.gemeinde; val nr = s.ich.lebenslauf + 1; s.ich = Spieler("deutsch", "", g, "verwaltung", BILDUNGSWEGE[2], 2, 4100.0 * s.wirtschaft.preisniveau / 100, mutableListOf(), mutableListOf(), mutableListOf(), wohnung = Leben.wohnung("zwei", s.gemeinden[g]?.name ?: "").let { Wohnung(it.typ, it.titel, it.gemeinde, it.miete * s.wirtschaft.preisniveau / 100, komfort = it.komfort) }); s.ich.lebenslauf = nr
        s.ich.werdegang += Chronik(b.geb, "Leben", "Geboren"); s.beendet = false; Leben.umfeld(s); return ok("Ein neuer Lebenslauf beginnt: ${p.name}.")
    }

    // ----------------------------------------------------------- Zeit
    /** Offene wichtige Entscheidungen mit heutiger Frist halten die Zeit an. */
    fun blockiert(): Entscheidung? = s.entscheidungen.firstOrNull { it.wichtig && it.frist <= s.tag }

    fun vorlauf() { s.entscheidungen.clear(); tick(); s.entscheidungen.clear() }

    fun tagBeenden(): Vorlauf = weiter(1)
    /** Mehrere Tage: exakt dieselbe Tagesfolge wie einzelne Klicks. */
    fun weiter(tage: Int, bisTermin: Boolean = false, halten: Boolean = true, fortschritt: (Int) -> Boolean = { true }): Vorlauf {
        val von = s.tag; val neu = ArrayList<Chronik>(); var wahl = ""
        if (s.beendet) return Vorlauf(0, "Die Laufbahn ist beendet.", neu)
        for (n in 1..tage) {
            blockiert()?.let { return Vorlauf(s.tag - von, "Entscheidung nötig: ${it.titel}", neu) }
            val dvor = s.entscheidungen.filter { it.wichtig }.map { it.id }.toSet(); val c = s.chronik.firstOrNull(); s.letzteWahlnacht = ""
            tick(); s.chronik.takeWhile { it !== c }.asReversed().forEach { neu.add(it) }
            if (s.letzteWahlnacht.isNotEmpty()) { wahl = s.letzteWahlnacht; if (halten) return Vorlauf(s.tag - von, "Wahlabend: ${s.wahlen.first { it.id == wahl }.titel}", neu, wahl) }
            if (halten) s.entscheidungen.firstOrNull { it.wichtig && it.id !in dvor }?.let { return Vorlauf(s.tag - von, it.titel, neu) }
            if (bisTermin && s.termine.any { it.tag == s.tag && it.status == "offen" }) return Vorlauf(s.tag - von, "Heute: ${s.termine.first { it.tag == s.tag && it.status == "offen" }.titel}", neu)
            if (!fortschritt(n)) return Vorlauf(s.tag - von, "Angehalten.", neu)
        }
        return Vorlauf(s.tag - von, "", neu, wahl)
    }

    private fun tick() {
        // Abend: offene Termine des Tages
        for (t in s.termine.filter { it.tag <= s.tag && it.status == "offen" }) {
            if (t.pflicht || "termine" in s.ich.delegation || t.art == "gruendung") { if (t.tag == s.tag && Aktionen.frei(s) > 0 && s.ich.energie >= 5 && s.ich.krankBis <= s.tag) { nimmWahr(t); continue } }
            t.status = "verpasst"; if (t.art == "gruendung") Parteiwesen.gruendungsversammlung(s, t.ref) else absage(t); if (t.serie > 0) s.termine += Termin(s.neu("t"), t.tag + t.serie, t.zeit, t.titel, t.ort, t.art, t.personen, serie = t.serie)
        }
        s.termine.removeAll { it.status != "offen" && s.tag - it.tag > 45 }
        // Abgelaufene, nicht wichtige Entscheidungen fallen auf die Vorgabe zurück.
        for (d in s.entscheidungen.filter { it.frist <= s.tag && !it.wichtig }) entscheide(d.id, d.vorgabe)
        s.tag++
        val d = s.tag.datum
        Leben.morgen(s)
        if (s.ich.antragsziel.isNotEmpty() && s.tag >= s.ich.antragsfrist) Parteiwesen.antragEntscheiden(s)
        for (p in s.parteien.values) { if (!p.aktiv && !p.eigene && p.gruendung == s.tag) { p.aktiv = true; Waehler.aktualisiere(s); Medien.partei(s, "${p.name} gegründet", "Die Partei tritt erstmals bei den kommenden Wahlen an.") }; if (p.aktiv && p.id != "son" && p.naechsterParteitag == s.tag) Parteiwesen.parteitag(s, p) }
        for (k in s.kandidaturen.filter { it.status == "angemeldet" && it.entscheidung <= s.tag }) if (k.art.startsWith("P:")) Parteiwesen.entscheide(s, k) else Wahlen.aufstellen(s, k)
        for (w in s.wahltermine.filter { !it.erledigt && it.tag <= s.tag }) { Waehler.aktualisiere(s); Wahlen.durchfuehren(s, w) }
        s.wahltermine.removeAll { it.erledigt && s.tag - it.tag > 40 }
        for (v in s.vorlagen.filter { !it.stufe.beendet && it.naechste <= s.tag }) Parlamente.schritt(s, v)
        Regieren.tick(s); Wahlen.bezirkstag(s)
        Arbeitsplatz.tag(s)
        if (s.tag.wochentag == 0) woche()
        if (d.dayOfMonth == 1) monat()
        Story.tag(s)
        while (s.chronik.size > 900) s.chronik.removeAt(s.chronik.lastIndex)
    }
    private fun woche() {
        s.ich.statistik.keys.filter { it.startsWith("w:") }.forEach { k -> s.ich.statistik.compute(k) { _, v -> ((v ?: 0) - 2).takeIf { it > 0 } } }
        for (p in s.parteien.values) if (p.aktiv && p.id != "son") p.dyn = (p.dyn + s.normal() * 0.013).coerceIn(-1.6, 1.6)
        autonomerWahlkampf(); Waehler.aktualisiere(s); Waehler.umfrage(s); if (d14()) Waehler.umfrage(s, s.spieler.land)
        Arbeitsplatz.woche(s); parteitagseinladung(); Kontakte.woche(s); Netzwerk.woche(s); Bindung.woche(s); Medien.woche(s)
        Karriere.woche(s); s.ich.bekannt = (s.ich.bekannt - s.ich.bekannt * 0.0025).coerceAtLeast(0.5); s.ich.glaub += (52 - s.ich.glaub) * 0.004; if (s.spieler.partei != null && s.rangstufe() < 2) s.ich.ansehen = (s.ich.ansehen - 0.06).coerceAtLeast(4.0)
        if (s.meinePartei?.eigene == false && s.ich.fraktionstreue < 15 && s.chance(0.06) && s.rangstufe() in 1..4) { s.chronik.add(0, Chronik(s.tag, "Partei", "Ausschlussverfahren", "Nach vielen abweichenden Abstimmungen beschließt das Schiedsgericht den Ausschluss.")); Parteiwesen.austreten(s, ausschluss = true); s.ich.fraktionstreue = 60 }
        fraktionsamt()
    }
    /** Wer im eigenen Verband etwas gilt, fährt als Delegierte oder Delegierter zum Bundesparteitag. */
    private fun parteitagseinladung() { val p = s.meinePartei ?: return; if (p.eigene || s.ich.parteistatus != "mitglied" || p.naechsterParteitag - s.tag !in 8..28 || s.rangstufe() < 2 && s.ich.ansehen < 24 || s.termine.any { it.art == "parteitag" && it.status == "offen" }) return; s.termine += Termin(s.neu("t"), p.naechsterParteitag, 0, "Bundesparteitag ${p.kurz}", "Kongresshalle", "parteitag") }
    private fun d14() = (s.tag / 7) % 2 == 0
    /** Konkurrenzparteien führen eigenständig Wahlkampf. */
    private fun autonomerWahlkampf() { for (w in s.wahltermine) if (!w.erledigt && w.tag - s.tag in 1..70 && w.art in setOf("BT", "LT", "EP")) for (p in s.parteien.values) if (p.aktiv && !p.eigene && p.id != "son") { val chef = s.inhaber(AmtTyp.PARTEIVORSITZ, p.id); val x = s.normal() * 0.016 + ((chef?.attr?.get(Attr.STRATEGIE.ordinal) ?: 50) - 55) * 0.0002 * s.szenario.schwierigkeit.ki; Waehler.impuls(s, p.id, x, "Wahlkampf", if (w.art == "LT") w.ref.drop(3) else null) } }
    private fun fraktionsamt() {
        if (!s.hat(AmtTyp.MDB) || s.chance(0.93) || s.entscheidungen.any { it.art == "fraktionsamt" }) return
        val f = s.fraktion(s.spieler.partei ?: return); val n = s.tag - (s.aemter.first { it.person == ICH && it.typ == AmtTyp.MDB }.seit); val treu = s.ich.fraktionstreue; val w = s.ich.ansehen + treu * 0.3; val top = s.ich.fachgebiete.maxByOrNull { it.value }
        val (t, ref, txt) = when { !s.hat(AmtTyp.SPRECHER) && n > 90 && w > 48 && top != null && s.aemterVon(ICH).none { it.typ.art == "regierung" } -> Triple(AmtTyp.SPRECHER, "${top.key}:${s.spieler.partei}", "Sprecher/in für ${Feld.entries[top.key].titel}"); s.hat(AmtTyp.SPRECHER) && !s.hat(AmtTyp.AUSSCHUSSVORSITZ) && n > 400 && w > 66 && s.aemter.none { it.typ == AmtTyp.AUSSCHUSSVORSITZ && it.ref == s.ich.buero.ausschuss.ifBlank { "haushalt" } } -> Triple(AmtTyp.AUSSCHUSSVORSITZ, s.ich.buero.ausschuss.ifBlank { "haushalt" }, "Vorsitz im Ausschuss ${Parlamente.AUSSCHUESSE[s.ich.buero.ausschuss.ifBlank { "haushalt" }]}"); s.hat(AmtTyp.SPRECHER) && !s.hat(AmtTyp.FRAKTIONSVORSTAND) && n > 500 && w > 72 -> Triple(AmtTyp.FRAKTIONSVORSTAND, "BT:$f", "Mitglied im Fraktionsvorstand"); s.hat(AmtTyp.FRAKTIONSVORSTAND) && !s.hat(AmtTyp.FRAKTIONSVORSITZ) && w > 92 && s.aemterVon(ICH).none { it.typ.art == "regierung" } && (s.inhaber(AmtTyp.FRAKTIONSVORSITZ, "BT:$f")?.let { it.alter(s.tag) > 62 || it.bekannt < s.ich.bekannt } ?: true) -> Triple(AmtTyp.FRAKTIONSVORSITZ, "BT:$f", "Fraktionsvorsitz"); else -> return }
        s.entscheidungen += Entscheidung(s.neu("d"), "fraktionsamt", "Fraktion: $txt", "Deine Fraktion schlägt dich für eine neue Aufgabe vor: $txt.", listOf(Option("Kandidieren"), Option("Verzichten")), s.tag + 8, true, ref = "$t|$ref", vorgabe = 1, seit = s.tag)
    }
    private fun monat() { val mo = s.tag.datum.monthValue; if (mo == 1) Arbeitsplatz.jahr(s); if (mo == 12) Arbeitsplatz.landesetats(s); if (mo in setOf(3, 6, 10, 12)) Arbeitsplatz.laenderrunde(s); Oekonomie.monat(s); Aussen.monat(s); Wehrwesen.monat(s); Regieren.monat(s); Parlamente.monat(s); Parteiwesen.monat(s); Kontakte.monat(s); Netzwerk.monat(s); Leben.monat(s); Bindung.monat(s); Waehler.aktualisiere(s); gericht() }
    /** Anhängiges Verfahren zum Wahlrecht im Szenario 2024: modellierter Ausgang im Sommer. */
    private fun gericht() { if (s.wahlrecht.stand.contains("anhängig") && s.tag - tag(s.szenario.start.datum.year, 1, 1) > 200 && s.chance(0.4)) { val klausel = s.chance(0.85); s.wahlrecht.grundmandatAktiv = klausel; s.wahlrecht.stand = if (klausel) "Nach modellierter Gerichtsentscheidung gilt die Grundmandatsklausel (drei Wahlkreissiege) fort." else "Gericht bestätigt das Gesetz: keine Grundmandatsklausel."; Medien.institution(s, if (klausel) "Gericht: Grundmandatsklausel gilt weiter" else "Gericht bestätigt neues Wahlrecht", "Die Entscheidung betrifft die Sitzverteilung bei der nächsten Bundestagswahl.") } }

    companion object {
        val KOMMUNAL = listOf(Triple("schule", "Neubau einer Grundschule", 42.0 to "BILDUNG"), Triple("wohnen", "Kommunaler Wohnungsbau", 55.0 to "WOHNEN"), Triple("bus", "Dichterer Bus- und Bahntakt", 30.0 to "INFRASTRUKTUR"), Triple("park", "Stadtpark und Spielplätze", 14.0 to "FAMILIE"), Triple("feuerwehr", "Neue Feuerwache", 22.0 to "SICHERHEIT"), Triple("digital", "Digitales Bürgeramt", 9.0 to "VERWALTUNG"), Triple("solar", "Solardächer auf städtischen Gebäuden", 12.0 to "KLIMA"), Triple("zentrum", "Begegnungszentrum", 16.0 to "INTEGRATION"))
    }
}
