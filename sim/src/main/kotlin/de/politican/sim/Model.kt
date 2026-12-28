package de.politican.sim

import kotlinx.serialization.Serializable
import java.time.LocalDate

/** Tage seit 1970-01-01. Kleinste Zeiteinheit der Simulation. */
typealias Tag = Int

fun tag(j: Int, m: Int, t: Int): Tag = LocalDate.of(j, m, t).toEpochDay().toInt()
fun tag(iso: String): Tag = LocalDate.parse(iso).toEpochDay().toInt()
val Tag.datum: LocalDate get() = LocalDate.ofEpochDay(toLong())

enum class Feld(val titel: String, val links: String, val rechts: String) {
    WIRTSCHAFT("Wirtschaft", "staatliche Steuerung", "freier Markt"),
    SOZIALES("Sozialpolitik", "Leistungen ausbauen", "Eigenverantwortung"),
    STEUERN("Steuern", "stärker umverteilen", "Abgaben senken"),
    ENERGIE("Energie", "nur Erneuerbare", "alle Energieträger"),
    BILDUNG("Bildung", "gemeinsames Lernen", "gegliedertes System"),
    MIGRATION("Migration und Integration", "offener", "restriktiver"),
    SICHERHEIT("Innere Sicherheit", "Freiheitsrechte zuerst", "mehr Befugnisse"),
    DIGITALES("Digitales", "Regeln und Datenschutz", "Tempo und Innovation"),
    EUROPA("Europa", "vertiefen", "nationale Hoheit"),
    VERTEIDIGUNG("Verteidigung", "abrüsten", "aufrüsten"),
    UMWELT("Umwelt", "strenger Schutz", "Wirtschaft zuerst"),
    BUERGERRECHTE("Bürgerrechte", "Rechte ausweiten", "Bewahrendes Leitbild"),
    FOEDERALISMUS("Föderalismus", "Bund stärken", "Länder stärken"),
    INFRASTRUKTUR("Infrastruktur", "Schiene und ÖPNV", "Straße und Auto");
}
val FELDER = Feld.entries.size

enum class Attr(val titel: String) {
    RHETORIK("Rhetorik"), FACHWISSEN("Fachwissen"), VERHANDLUNG("Verhandlung"), ORGANISATION("Organisation"),
    EMPATHIE("Empathie"), BELASTBARKEIT("Belastbarkeit"), GLAUBWUERDIGKEIT("Glaubwürdigkeit"),
    STRATEGIE("Strategie"), FUEHRUNG("Führung"), MEDIEN("Medienkompetenz");
}

enum class Ebene(val titel: String) { KOMMUNE("Kommune"), LAND("Land"), BUND("Bund"), EU("Europa") }

enum class Geschlecht(val titel: String) { W("weiblich"), M("männlich"), D("divers") }

enum class Kreis(val titel: String) { POLITIK("Politik"), PRIVAT("Freunde"), FAMILIE("Familie"), BERUF("Beruf"), STAB("Team"), MEDIEN("Medien") }

/** Gesellschaftliche Zustandsgrößen, Skala 0..100. */
enum class Ind(val titel: String, val ressort: String) {
    WOHNEN("Wohnen", "bauen"), BILDUNG("Bildung", "bildung"), GESUNDHEIT("Gesundheit", "gesundheit"),
    SICHERHEIT("Innere Sicherheit", "inneres"), INFRASTRUKTUR("Infrastruktur", "verkehr"), DIGITAL("Digitalisierung", "verkehr"),
    KLIMA("Klimaschutz", "umwelt"), INTEGRATION("Integration", "inneres"), SOZIALES("Soziale Absicherung", "arbeit"),
    INNOVATION("Forschung", "bildung"), VERWALTUNG("Verwaltung", "kanzleramt"), ENERGIE("Energieversorgung", "wirtschaft"),
    FAMILIE("Familie und Betreuung", "familie"), JUSTIZ("Rechtsstaat", "justiz"), LAND("Ländlicher Raum", "landwirtschaft");
}

enum class AmtTyp(val titel: String, val art: String, val rang: Int) {
    ORTSVORSTAND("Ortsvorstand", "partei", 10), KREISVORSITZ("Kreisvorsitz", "partei", 20),
    LANDESVORSTAND("Landesvorstand", "partei", 30), LANDESVORSITZ("Landesvorsitz", "partei", 45),
    BUNDESVORSTAND("Bundesvorstand", "partei", 50), GENERALSEKRETAER("Generalsekretariat", "partei", 60),
    PARTEIVORSITZ("Parteivorsitz", "partei", 80),
    GEMEINDERAT("Kommunales Mandat", "mandat", 15), MDL("Landtagsmandat", "mandat", 40),
    MDB("Bundestagsmandat", "mandat", 55), MDEP("Europamandat", "mandat", 50),
    SPRECHER("Fachsprecher/in", "fraktion", 57), AUSSCHUSSVORSITZ("Ausschussvorsitz", "fraktion", 60),
    PGF("Parlamentarische Geschäftsführung", "fraktion", 64), FRAKTIONSVORSTAND("Fraktionsvorstand", "fraktion", 62),
    FRAKTIONSVORSITZ("Fraktionsvorsitz", "fraktion", 72), BTVIZE("Vizepräsidium des Bundestages", "fraktion", 70),
    BTPRAESIDENT("Präsidium des Bundestages", "fraktion", 78),
    BUERGERMEISTER("Bürgermeisteramt", "regierung", 42), STAATSSEKRETAER("Parlamentarische/r Staatssekretär/in", "regierung", 65),
    LANDESMINISTER("Landesministerium", "regierung", 58), MP("Regierungschef/in des Landes", "regierung", 75),
    MINISTER("Bundesministerium", "regierung", 82), VIZEKANZLER("Vizekanzleramt", "regierung", 86),
    KANZLER("Bundeskanzleramt", "regierung", 100), BUNDESPRAESIDENT("Bundespräsidialamt", "staat", 95),
    BUNDESRATSPRAESIDENT("Präsidium des Bundesrates", "staat", 76),
    BVERFGPRAESIDENT("Präsidium des Bundesverfassungsgerichts", "institution", 70),
    EUKOMMISSION("Präsidium der EU-Kommission", "institution", 85), BUNDESBANK("Präsidium der Bundesbank", "institution", 60);
}

@Serializable
class Beziehung(
    var sympathie: Int = 40, var vertrauen: Int = 35, var respekt: Int = 40,
    var rivalitaet: Int = 5, var loyalitaet: Int = 20, var einfluss: Int = 10,
    /** Ab Schema 2: Arbeitsbeziehung, politische Übereinstimmung, Stufe 0..4 und Verlauf der simulierten Begegnungen. */
    var arbeit: Int = 0, var einig: Int = -1, var stufe: Int = 0, var seit: Tag = 0, var begegnungen: Int = 0, var persoenlich: Int = 0, val gemeinsam: MutableMap<String, Int> = mutableMapOf(),
    val zuletztJe: MutableMap<String, Tag> = mutableMapOf(), val verlauf: MutableList<Erinnerung> = mutableListOf(), var distanz: Boolean = false, var favorit: Boolean = false, var absagen: Int = 0, var meldung: Tag = 0, val startbekannt: Boolean = false,
    /** Ab 1.2: was die Person gerade beschäftigt, was zwischen euch steht, was vertraulich ist und was man voneinander weiß. */
    var faden: Faden? = null, val faeden: MutableList<String> = mutableListOf(), var streit: Streit? = null, val vertraulich: MutableList<Vertrauliches> = mutableListOf(),
    val wissen: MutableList<String> = mutableListOf(), val gemerkt: MutableList<Erinnerung> = mutableListOf(),
) {
    val gesamt: Int get() = ((sympathie * 3 + vertrauen * 3 + respekt * 2 + loyalitaet - rivalitaet * 2) / 9).coerceIn(0, 100)
}

@Serializable class Erinnerung(val tag: Tag, val text: String, val wert: Int)
/** Ein Lebensfaden einer erfundenen Figur: Umzug, Prüfung, Stellensuche. Hilfe verändert den Ausgang. */
@Serializable class Faden(val art: String, val seit: Tag, var phase: Int = 0, var naechste: Tag = 0, var hilfe: Int = 0, var gefragt: Tag = 0)
@Serializable class Streit(val grund: String, val seit: Tag, var schwere: Int, var versuche: Int = 0, var letzter: Tag = 0)
/** `eigen`: Die Spielfigur hat sich anvertraut. `stand`: offen, gehalten, erzaehlt. */
@Serializable class Vertrauliches(val art: String, val tag: Tag, val eigen: Boolean, var stand: String = "offen")

@Serializable
class Person(
    val id: String, var vor: String, var nach: String, var geb: Tag, var geschlecht: Geschlecht, val real: Boolean,
    var beruf: String, var partei: String?, var land: String,
    val attr: IntArray, val pos: IntArray, var ambition: Int, var loyal: Int, var wohl: Int, val look: Int,
    var kreis: Kreis = Kreis.POLITIK, var ziel: String = "", var foto: String? = null, var beziehung: Beziehung? = null,
    val gedaechtnis: MutableList<Erinnerung> = mutableListOf(), val netz: MutableMap<String, Int> = mutableMapOf(),
    var aktiv: Boolean = true, var zuletzt: Tag = 0, var fluegel: Int = 0, var bekannt: Int = 10, var gemeinde: String? = null,
    var ressource: Int = 50, var woche: String = "",
) {
    val name get() = "$vor $nach"
    val berufText get() = berufstitel(geschlecht, beruf)
    fun alter(t: Tag): Int = java.time.Period.between(geb.datum, t.datum).years
    fun merke(t: Tag, text: String, wert: Int) {
        gedaechtnis.add(0, Erinnerung(t, text, wert))
        // Zusammenfassen statt unbegrenzt sammeln: unwichtigste ältere Erinnerung fällt weg.
        if (gedaechtnis.size > 12) gedaechtnis.remove(gedaechtnis.drop(4).minBy { kotlin.math.abs(it.wert) })
    }
}

/** `titel` trägt die amtliche Bezeichnung realer Landesressorts; leer bedeutet: Titel aus Typ und Ressort ableiten. */
@Serializable class Amt(val typ: AmtTyp, val ref: String, var person: String, val seit: Tag, val titel: String = "")

@Serializable
class Partei(
    val id: String, var kurz: String, var name: String, var farbe: Long, val gruendung: Tag,
    var mitglieder: Int, var kasse: Double, val pos: IntArray, var profil: String, val fluegel: List<String>,
    val basis: MutableMap<String, Double> = mutableMapOf(), val dynLand: MutableMap<String, Double> = mutableMapOf(),
    var dyn: Double = 0.0, var geschlossen: Int = 65, val orga: MutableMap<String, Int> = mutableMapOf(),
    val eigene: Boolean = false, var logo: String? = null, var slogan: String = "", var prioritaeten: MutableList<Int> = mutableListOf(),
    var aktiv: Boolean = true, var hauptsitz: String = "", var beitrag: Int = 10, var satzung: Satzung = Satzung(),
    val zugelassen: MutableSet<String> = mutableSetOf(), val unterschriften: MutableMap<String, Int> = mutableMapOf(),
    var naechsterParteitag: Tag = 0, var personalstellen: Int = 0, val ausschluss: MutableSet<String> = mutableSetOf(), var wappen: Int = 0,
    val trend: MutableList<Int> = mutableListOf(), val anker: MutableMap<String, Double> = mutableMapOf(),
)

@Serializable class Satzung(var delegierte: Boolean = true, var amtszeitJahre: Int = 2, var quote: Boolean = false, var mitgliederentscheid: Boolean = false)

@Serializable
class Parlament(
    val id: String, val name: String, val ebene: Ebene, val land: String?, var sitze: MutableMap<String, Int>, var gewaehlt: Tag,
    var naechste: Tag, val periode: Int, var groesse: Int, var aufgeloest: Boolean = false,
) { val gesamt get() = sitze.values.sum(); val mehrheit get() = gesamt / 2 + 1 }

@Serializable class Koalitionsziel(val feld: Int, val linie: Int, val text: String, var erfuellt: Boolean = false)

@Serializable
class Regierung(
    val id: String, var parteien: MutableList<String>, var seit: Tag, val vertrauen: MutableMap<String, Int> = mutableMapOf(),
    var zustimmung: Double = 45.0, var geschaeftsfuehrend: Boolean = false, val ziele: MutableList<Koalitionsziel> = mutableListOf(),
    var geplantAb: Tag = 0, var geplant: List<String> = emptyList(), var vertragsname: String = "",
)

@Serializable
class Wahlrecht(var sitze: Int = 630, var huerde: Double = 5.0, var grundmandate: Int = 3, var grundmandatAktiv: Boolean = true, var stand: String = "")

@Serializable class WkErgebnis(val nr: Int, val erst: Map<String, Double>, val zweit: Map<String, Double>, val sieger: String, var mandat: Boolean, val vorsprung: Double, var person: String? = null)
@Serializable class Stufe(val name: String, val zeit: String, val prozent: Map<String, Double>)
@Serializable class IchErgebnis(val gewaehlt: Boolean, val weg: String, val stimmen: Double, val listenplatz: Int, val text: String)

@Serializable
class Wahlergebnis(
    val id: String, val parlament: String, val titel: String, val tag: Tag, val stimmen: Map<String, Long>, val prozent: Map<String, Double>,
    val sitze: Map<String, Int>, val vorProzent: Map<String, Double>, val vorSitze: Map<String, Int>, val beteiligung: Double,
    val laender: Map<String, Map<String, Double>> = emptyMap(), var wahlkreise: List<WkErgebnis> = emptyList(),
    val direkt: Map<String, Int> = emptyMap(), val stufen: List<Stufe> = emptyList(), var ich: IchErgebnis? = null,
    val hinweis: String = "", val real: Boolean = false, val stichwahl: Map<String, Double> = emptyMap(), val personen: Map<String, String> = emptyMap(),
)

@Serializable class Umfrage(val tag: Tag, val institut: String, val werte: Map<String, Double>, val n: Int, val ebene: String = "BT")
@Serializable class Faktor(val name: String, val wert: Int)

enum class VorlagenStufe(val titel: String) {
    ENTWURF("Entwurf und Kostenschätzung"), KABINETT("Kabinettsbeschluss"), ERSTE_LESUNG("Erste Lesung"), AUSSCHUSS("Ausschuss und Anhörung"),
    SCHLUSS("Zweite und dritte Lesung"), BUNDESRAT("Bundesrat"), VERMITTLUNG("Vermittlungsausschuss"), EINSPRUCH("Zurückweisung des Einspruchs"), AUSFERTIGUNG("Ausfertigung"),
    IN_KRAFT("In Kraft"), GESCHEITERT("Gescheitert"), GERICHT("Verfassungsgericht"), AUFGEHOBEN("Aufgehoben");
    val beendet get() = this == IN_KRAFT || this == GESCHEITERT || this == AUFGEHOBEN
}

@Serializable class Abstimmung(val tag: Tag, val gremium: String, val ja: Map<String, Int>, val nein: Map<String, Int>, val enth: Map<String, Int>, val abw: Map<String, Int>, val noetig: Int, val angenommen: Boolean, var ich: String = "")

@Serializable
class Vorlage(
    val id: String, val massnahme: String, val titel: String, val ebene: Ebene, val parlament: String, val initiator: String, val partei: String,
    var skala: Int, val finanzierung: String, val eingebracht: Tag, var stufe: VorlagenStufe = VorlagenStufe.ENTWURF, var naechste: Tag = 0,
    var zustimmungspflichtig: Boolean = false, val verlauf: MutableList<String> = mutableListOf(), val abstimmungen: MutableList<Abstimmung> = mutableListOf(),
    var wirksamAb: Tag = 0, var haushalt: Haushalt? = null, var ich: Boolean = false, var werbung: Int = 0, var geaendert: Boolean = false, var geprueft: Boolean = false,
    val budget: Double = 0.0, val einsatz: String? = null, var bilanz: String = "", val freierText: String = "", val laufzeitJahre: Int = 0,
)

/** Jahreshaushalt des Bundes in Mrd. EUR. */
@Serializable
class Haushalt(val jahr: Int, val ausgaben: MutableMap<String, Double>, var zinsen: Double, var steuern: Double, var sonstige: Double, var nka: Double) {
    val summeAusgaben get() = ausgaben.values.sum() + zinsen
    val saldo get() = steuern + sonstige - summeAusgaben
}

@Serializable class Messpunkt(val tag: Tag, val werte: Map<String, Double>)

@Serializable
class Wirtschaft(
    var bipNominal: Double, var bipReal: Double, var wachstum: Double, var potenzial: Double, var luecke: Double, var inflation: Double,
    var preisniveau: Double, var arbeitslosigkeit: Double, var beschaeftigte: Double, var lohnwachstum: Double, var produktivitaet: Double,
    var konsum: Double, var investition: Double, var export: Double, var import: Double, var leitzins: Double, var energiepreis: Double,
    var schuldenBund: Double, var schuldenGesamt: Double, var zinssatz: Double, var bevoelkerung: Double, var alterUeber65: Double,
    var zuwanderung: Double, var weltnachfrage: Double, val sektoren: MutableMap<String, Double>, val ind: MutableMap<String, Double>,
    var haushalt: Haushalt, val sondervermoegen: MutableMap<String, Double> = mutableMapOf(), var schock: Double = 0.0, var schockText: String = "", var schockBis: Tag = 0,
    val verlauf: MutableList<Messpunkt> = mutableListOf(), val steuersatz: MutableMap<String, Double> = mutableMapOf(), var ungleichheit: Double = 50.0,
    var vertrauen: Double = 45.0, var haushaltsstatus: String = "beschlossen", var verlustvortrag: Double = 0.0, var ausgegeben: Double = 0.0, var eingenommen: Double = 0.0,
    val strukturell: MutableMap<String, Double> = mutableMapOf(),
)

@Serializable
class LandStand(val id: String, val name: String, val hauptstadt: String, val stimmen: Int, var ew: Double, var bip: Double, var alq: Double, val ind: MutableMap<String, Double>, var schulden: Double, val sensibel: Map<String, Double>, var kasse: Double = 0.0, val etat: MutableMap<String, Double> = mutableMapOf(), var etatJahr: Int = 0)

@Serializable class Gemeinde(val id: String, val land: String, val name: String, val ew: Int, val wk: Int, var kasse: Double, var schulden: Double, val ind: MutableMap<String, Double>, val projekte: MutableList<Projekt> = mutableListOf())
@Serializable class Projekt(val id: String, val titel: String, val kosten: Double, var fertig: Tag, val ind: String, val wirkung: Double, var abgeschlossen: Boolean = false)

@Serializable
class Staat(
    val iso: String, var spitze: String, var beziehung: Double, var vertrauen: Double, var stabil: Double, var bip: Double, var wachstum: Double,
    var ausrichtung: Int, var naechsteWahl: Tag, val vertraege: MutableList<String> = mutableListOf(), var sanktion: Boolean = false, var konflikt: String = "",
    var handel: Double = 0.0, var letzteAktion: Tag = 0, var eu: Boolean = false, var nato: Boolean = false, val verlauf: MutableList<Int> = mutableListOf(),
    var ziel: String = "", val beziehungen: MutableMap<String, Int> = mutableMapOf(), var ruestung: Double = 1.5,
)

@Serializable class EuVorhaben(val id: String, val titel: String, val feld: Int, val linie: Int, val frist: Tag, var position: Int = 0, var einstimmig: Boolean = false, var ergebnis: String = "")
@Serializable class WeltKrise(val id: String, val titel: String, val iso: String, var schwere: Double, val seit: Tag, var phase: String, val fiktiv: Boolean = true, var hilfe: Double = 0.0, var ende: Tag = 0)

@Serializable
class Welt(val staaten: MutableMap<String, Staat>, var spannung: Double, var welthandel: Double, val euVorhaben: MutableList<EuVorhaben> = mutableListOf(), val krisen: MutableList<WeltKrise> = mutableListOf(), var ansehen: Double = 62.0, val protokoll: MutableList<String> = mutableListOf(), var klimaabkommen: Double = 40.0)

@Serializable class Teilstreitkraft(val id: String, val name: String, var personal: Double, var bereitschaft: Double, var material: Double, var ausbildung: Double, var moral: Double)
@Serializable class Beschaffung(val id: String, val titel: String, val kosten: Double, var bezahlt: Double, val start: Tag, var liefer: Tag, val zweig: String, val wirkung: Double, var fertig: Boolean = false, var verzug: Int = 0)
@Serializable class Einsatz(val id: String, val titel: String, val iso: String, val personal: Int, val kostenMio: Double, val seit: Tag, var bis: Tag, var aktiv: Boolean, val art: String)

@Serializable
class Wehr(
    val zweige: MutableList<Teilstreitkraft>, var reserve: Double, var logistik: Double, var kontrolle: Double, var ruf: Double, var ersatzteile: Double,
    val beschaffungen: MutableList<Beschaffung> = mutableListOf(), val einsaetze: MutableList<Einsatz> = mutableListOf(), var dienstmodell: String = "freiwillig",
    val verlauf: MutableList<Int> = mutableListOf(), var zivilschutz: Double = 38.0,
) { val personal get() = zweige.sumOf { it.personal }; val bereitschaft get() = zweige.sumOf { it.bereitschaft * it.personal } / personal.coerceAtLeast(1.0) }

enum class Zeit(val titel: String) { MORGEN("Vormittag"), NACHMITTAG("Nachmittag"), ABEND("Abend") }

@Serializable
class Termin(
    val id: String, var tag: Tag, var zeit: Int, val titel: String, val ort: String, val art: String, val personen: List<String> = emptyList(),
    val pflicht: Boolean = false, val privat: Boolean = false, var serie: Int = 0, var status: String = "offen", val ref: String = "", var vorbereitung: Int = 0, var wieOft: Int = 0,
)

@Serializable class Wahltermin(val id: String, val art: String, val ref: String, val tag: Tag, val titel: String, var aufstellung: Tag, var erledigt: Boolean = false)

@Serializable
class Kandidatur(
    val id: String, val art: String, val ref: String, val wahltermin: String, val angemeldet: Tag, val entscheidung: Tag, var status: String = "angemeldet",
    var listenplatz: Int = 0, var direkt: Boolean = false, var wk: Int = 0, var werbung: Int = 0, val gegner: MutableList<String> = mutableListOf(),
)

@Serializable class Kampagne(val wahltermin: String, var budget: Double = 0.0, var praesenz: Double = 0.0, var themen: MutableList<Int> = mutableListOf(), val laender: MutableMap<String, Double> = mutableMapOf(), var ausgegeben: Double = 0.0, var persoenlich: Double = 0.0, var schwerpunkt: String = "")

@Serializable class Option(val text: String, val effekt: String = "", val ergebnis: String = "", val probe: String = "", val fehl: String = "", val fehltext: String = "", val hinweis: String = "")
@Serializable
class Entscheidung(
    val id: String, val art: String, val titel: String, val text: String, val optionen: List<Option>, val frist: Tag, val wichtig: Boolean,
    val ref: String = "", val person: String? = null, val vorgabe: Int = 0, val seit: Tag = 0, val bild: String = "",
)

@Serializable class ChatOption(val text: String, val absicht: String, val ton: String = "sachlich")
/** `nr` ist je Unterhaltung eindeutig. `ki`: Der Wortlaut stammt vom Sprachmodell auf dem Gerät, der Inhalt vom Spiel. */
@Serializable class Nachricht(val tag: Tag, val ich: Boolean, var text: String, val hinweis: Boolean = false, val nr: Int = 0, var ki: Boolean = false)
@Serializable class Thread(val person: String, val nachrichten: MutableList<Nachricht> = mutableListOf(), var ungelesen: Int = 0, var offen: String = "", var archiviert: Boolean = false, var optionen: List<ChatOption> = emptyList(), var heute: Tag = 0, var heuteAnzahl: Int = 0,
    /** Offene Rückfrage der anderen Person, auf die sich die nächste Nachricht beziehen darf. */
    var frage: String = "", var frageTag: Tag = 0, var nr: Int = 0,
) {
    /** Vorgabe für das Sprachmodell zur jüngsten Nachricht. Nicht Teil des Spielstands. */
    @kotlinx.serialization.Transient var auftrag: Regie.Auftrag? = null
    fun neu(tag: Tag, ich: Boolean, text: String, hinweis: Boolean = false): Nachricht = Nachricht(tag, ich, text, hinweis, ++nr).also { nachrichten += it; while (nachrichten.size > 120) nachrichten.removeAt(0) }
}

@Serializable
class Artikel(val id: String, val tag: Tag, val rubrik: String, val titel: String, val text: String, val medium: String, val prio: Int, val bild: String = "", val ebene: Ebene = Ebene.BUND, val meinungen: List<Pair<String, String>> = emptyList(), var gelesen: Boolean = false)

@Serializable class Chronik(val tag: Tag, val art: String, val titel: String, val text: String = "", val faktoren: List<Faktor> = emptyList(), val privat: Boolean = false)

@Serializable class Verhandlungspunkt(val feld: Int, var haltung: Int = 1)

@Serializable
class Regierungsbildung(
    val parlament: String, val seit: Tag, var phase: String, var fuehrung: String, var partner: MutableList<String>, val punkte: MutableList<Verhandlungspunkt> = mutableListOf(),
    val ressorts: MutableMap<String, String> = mutableMapOf(), var naechste: Tag = 0, val gescheitert: MutableList<String> = mutableListOf(), var ich: Boolean = false,
    var runde: Int = 0, val zufrieden: MutableMap<String, Int> = mutableMapOf(), var kandidat: String = "", var wahlgang: Int = 0, val verlauf: MutableList<String> = mutableListOf(),
)

@Serializable class Wohnung(val typ: String, val titel: String, val gemeinde: String, val miete: Double, val eigentum: Boolean = false, val wert: Double = 0.0, val komfort: Int = 50)
@Serializable class Kind(val id: String, val vor: String, val geb: Tag, val geschlecht: Geschlecht, var bindung: Int = 70)

@Serializable
class Partnerschaft(
    val person: String, var stufe: String, var naehe: Int, var zufrieden: Int, var seit: Tag, var einkommen: Double, var wohntHier: Boolean = false,
    val meilensteine: MutableList<Erinnerung> = mutableListOf(), val fotos: MutableList<String> = mutableListOf(), var letzteZeit: Tag = 0, var kennenlernen: String = "",
    val hobbys: MutableList<String> = mutableListOf(), val zuege: MutableList<String> = mutableListOf(), var jahrestag: Tag = 0, var grenze: Int = 0, var karriere: String = "", var haltung: String = "unpolitisch",
    var eifersucht: Int = 0, var anlass: String = "",
)

@Serializable
class Spieler(
    var staatsangehoerigkeit: String, var herkunft: String, var gemeinde: String, var beruf: String, var bildung: String, var arbeitszeit: Int, var gehalt: Double,
    val zuege: MutableList<String>, val interessen: MutableList<String>, val werte: MutableList<String>, val xp: IntArray = IntArray(10),
    var ansehen: Double = 20.0, var bekannt: Double = 2.0, var glaub: Double = 50.0, var netzwerk: Double = 5.0,
    var energie: Int = 85, var stress: Int = 20, var gesundheit: Int = 85, var zufrieden: Int = 65,
    var konto: Double = 6000.0, var erspartes: Double = 10000.0, var schulden: Double = 0.0, var wohnung: Wohnung, var fahrzeug: String = "",
    var parteistatus: String = "keine", var eintritt: Tag = 0, var antragsziel: String = "", var antragsfrist: Tag = 0,
    var partnerschaft: Partnerschaft? = null, val kinder: MutableList<Kind> = mutableListOf(), var romantik: Boolean = true, var kinderwunsch: Boolean = false, var geburtAm: Tag = 0,
    var belegt: Int = 0, val delegation: MutableSet<String> = mutableSetOf("termine"), val hobbys: MutableList<String> = mutableListOf(),
    var ruhestand: Boolean = false, val werdegang: MutableList<Chronik> = mutableListOf(), var urlaubBis: Tag = 0, var krankBis: Tag = 0,
    val statistik: MutableMap<String, Int> = mutableMapOf(), var lebenslauf: Int = 1, var fraktionstreue: Int = 70, var kanzlerkandidat: Boolean = false, val anschaffungen: MutableList<String> = mutableListOf(),
    val fachgebiete: MutableMap<Int, Int> = mutableMapOf(), val stab: MutableList<String> = mutableListOf(), var amtsprioritaet: String = "", var letzteUmfrageErklaert: Tag = 0, val buero: Buero = Buero(),
)

enum class Modus(val titel: String) { HISTORISCH("Deutschland-Karriere"), FIKTIV("Fiktive Welt"), SANDBOX("Sandbox"), EIGENES("Eigenes Szenario") }
enum class Schwierigkeit(val titel: String, val text: String, val knapp: Double, val ki: Double, val nachsicht: Double) {
    ENTSPANNT("Entspannt", "Mehr Energie, nachsichtige Gremien", 0.8, 0.85, 1.25), NORMAL("Normal", "Ausgewogene Bedingungen", 1.0, 1.0, 1.0),
    REALISTISCH("Realistisch", "Knappe Zeit, erfahrene Konkurrenz", 1.12, 1.12, 0.85), SCHWER("Schwer", "Wenig Mittel, harte Konkurrenz", 1.25, 1.25, 0.7)
}

@Serializable
class Szenario(
    val modus: Modus = Modus.HISTORISCH, val start: Tag = tag(2024, 1, 1), val datensatz: Int = 2024, val schwierigkeit: Schwierigkeit = Schwierigkeit.NORMAL,
    val hinweis: String = "", val wachstum: Double? = null, val inflation: Double? = null, val arbeitslosigkeit: Double? = null, val schulden: Double? = null,
    val krisen: Double = 1.0, val umfragen: Map<String, Double> = emptyMap(), val unvereinbarkeit: Boolean = true, val wahlziel: String = "", val startamt: String = "", val spannung: Double? = null,
)

@Serializable class StoryStand(val zuletzt: MutableMap<String, Int> = mutableMapOf(), val anzahl: MutableMap<String, Int> = mutableMapOf(), val marken: MutableMap<String, Int> = mutableMapOf(), val ketten: MutableList<Pair<String, Int>> = mutableListOf())

@Serializable class Gesetzeswirkung(val massnahme: String, val skala: Int, val ab: Tag, val ebene: Ebene, val land: String? = null, val titel: String = "", val vorlage: String = "", val bis: Tag = 0)

@Serializable
class Spielstand(
    val schema: Int = SCHEMA, val uuid: String, var titel: String, val szenario: Szenario, var tag: Tag, val seed: Long, var rng: Long, var nr: Int = 0,
    var ich: Spieler, val personen: MutableMap<String, Person>, val parteien: MutableMap<String, Partei>, val aemter: MutableList<Amt>,
    val parlamente: MutableMap<String, Parlament>, val regierungen: MutableMap<String, Regierung>, var wahlrecht: Wahlrecht,
    val wirtschaft: Wirtschaft, val laender: MutableMap<String, LandStand>, val gemeinden: MutableMap<String, Gemeinde>, val welt: Welt, val wehr: Wehr,
    val vorlagen: MutableList<Vorlage> = mutableListOf(), val wirkungen: MutableList<Gesetzeswirkung> = mutableListOf(), val wahlen: MutableList<Wahlergebnis> = mutableListOf(),
    val wahltermine: MutableList<Wahltermin> = mutableListOf(), val termine: MutableList<Termin> = mutableListOf(), val kandidaturen: MutableList<Kandidatur> = mutableListOf(),
    var kampagne: Kampagne? = null, val threads: MutableMap<String, Thread> = mutableMapOf(), val news: MutableList<Artikel> = mutableListOf(),
    val entscheidungen: MutableList<Entscheidung> = mutableListOf(), val chronik: MutableList<Chronik> = mutableListOf(), val umfragen: MutableList<Umfrage> = mutableListOf(),
    val bildungen: MutableList<Regierungsbildung> = mutableListOf(), val story: StoryStand = StoryStand(), val themen: DoubleArray = DoubleArray(14) { 1.0 },
    var stand: MutableMap<String, Map<String, Double>> = mutableMapOf(), val einflussfaktoren: MutableMap<String, MutableMap<String, Double>> = mutableMapOf(),
    var letzteWahlnacht: String = "", var beendet: Boolean = false, val alterego: MutableList<String> = mutableListOf(), val regionalbonus: MutableMap<String, Double> = mutableMapOf(),
    var freierModus: Boolean = false,
) {
    val spieler: Person get() = personen.getValue(ICH)
    val meinePartei: Partei? get() = spieler.partei?.let { parteien[it] }
    fun neu(prefix: String): String = "$prefix${++nr}"
}

const val ICH = "ich"
const val SCHEMA = 2

val RESSORTS: Map<String, String> = linkedMapOf(
    "kanzleramt" to "Bundeskanzleramt", "finanzen" to "Finanzen", "inneres" to "Inneres und Heimat", "aussen" to "Auswärtiges", "verteidigung" to "Verteidigung",
    "justiz" to "Justiz", "wirtschaft" to "Wirtschaft und Klimaschutz", "arbeit" to "Arbeit und Soziales", "gesundheit" to "Gesundheit",
    "verkehr" to "Digitales und Verkehr", "bildung" to "Bildung und Forschung", "familie" to "Familie", "landwirtschaft" to "Ernährung und Landwirtschaft",
    "umwelt" to "Umwelt", "bauen" to "Wohnen und Bauen", "entwicklung" to "Entwicklungszusammenarbeit",
)
/** Zuschnitt seit dem 6. Mai 2025. Kennungen bleiben gleich, damit Etats und Maßnahmen zugeordnet bleiben. */
val RESSORTS25: Map<String, String> = linkedMapOf(
    "kanzleramt" to "Bundeskanzleramt", "finanzen" to "Finanzen", "inneres" to "Inneres", "aussen" to "Auswärtiges", "verteidigung" to "Verteidigung", "wirtschaft" to "Wirtschaft und Energie",
    "bildung" to "Forschung, Technologie und Raumfahrt", "justiz" to "Justiz und Verbraucherschutz", "familie" to "Bildung, Familie, Senioren, Frauen und Jugend", "arbeit" to "Arbeit und Soziales",
    "digital" to "Digitales und Staatsmodernisierung", "verkehr" to "Verkehr", "umwelt" to "Umwelt, Klimaschutz und Naturschutz", "gesundheit" to "Gesundheit", "landwirtschaft" to "Landwirtschaft, Ernährung und Heimat",
    "entwicklung" to "Wirtschaftliche Zusammenarbeit", "bauen" to "Wohnen und Bauen",
)
val LANDESRESSORTS: Map<String, String> = linkedMapOf("finanzen" to "Finanzen", "inneres" to "Inneres", "bildung" to "Bildung und Kultur", "wirtschaft" to "Wirtschaft und Verkehr", "gesundheit" to "Gesundheit", "arbeit" to "Arbeit und Soziales", "umwelt" to "Umwelt und Landwirtschaft", "justiz" to "Justiz", "soziales" to "Soziales und Zusammenhalt")
