package no.topplue.oppgaver

import java.math.BigDecimal
import kotlin.random.Random

enum class Nivaa(val nummer: Int) { EN(1), TO(2), TRE(3) }

/** Hvordan eleven svarer. Svaret er alltid en tekst, slik den skal vises på norsk. */
sealed interface Svarform {
    /** [foran] og [bak] vises sammen med svaret, for eksempel «x = 5» og «204 kr». */
    data class Tall(val ekstratast: Ekstratast = Ekstratast.KOMMA, val foran: String = "", val bak: String = "") : Svarform {
        /** Tallet slik det skal vises, for eksempel «x = 3», «14 dager» og «1 dag». */
        fun vis(tall: String): String = foran + tall + if (tall == "1") ENTALL[bak] ?: bak else bak
    }

    /** Er svaret et ord vi snakker om, som «takk», settes det i hermetegn med [hermetegn]. */
    data class Valg(val alternativer: List<String>, val hermetegn: Boolean = false) : Svarform

    /** Svaret er en ulikhet som «x < 3», og skrives på et linjeark. */
    data object Ulikhet : Svarform

    /** Svaret er ett engelsk ord, skrevet med små bokstaver. [ogsaaRiktig] er andre ord som godtas. */
    data class Tekst(val ogsaaRiktig: List<String> = emptyList()) : Svarform

    /** Svaret er ordene i riktig rekkefølge, satt sammen med [SKILLETEGN]. */
    data class Rekkefolge(val ord: List<String>) : Svarform
}

/** Tasten til venstre for 0. Den følger oppgavetypen, så den ikke røper om akkurat dette svaret er negativt. */
enum class Ekstratast(val tegn: Char) { KOMMA(','), MINUS(no.topplue.oppgaver.MINUS), BROK('/') }

const val SKILLETEGN = ", "

/** Noe å se på sammen med hint 2. */
sealed interface Figur {
    /** Månedene i en sirkel, med [start] (0 er januar) uthevet. */
    data class Maanedssirkel(val start: Int) : Figur

    /** Et utsnitt av alfabetet, med [start] uthevet. */
    data class Alfabetutsnitt(val bokstaver: String, val start: Char) : Figur
}

/** Én linje i en løsning. Er [regning] en likhet, skal den alltid være sann. */
data class Linje(val regning: String, val forklaring: String? = null)

/**
 * En måte å løse oppgaven på. Hint 1 er et spørsmål som peker mot metoden, hint 2 er første steg,
 * og hint 3 er hele løsningen i [linjer].
 */
data class Losning(
    val navn: String,
    val hint1: String,
    val hint2: String,
    val linjer: List<Linje>,
    val figur: Figur? = null,
    /** Skriftlig oppstilling, rad for rad. En rad med bare «-» og mellomrom er en strek. */
    val oppstilling: List<String> = emptyList(),
)

/** Et bilde til forklaringen på et galt svar. [tekst] sier hva fargene er, med én linje til hver. */
data class Forklaringsbilde(val bilde: Bilde, val tekst: List<String>)

/** Et galt svar vi kjenner igjen, med forklaring på hva som er galt eller trolig skjedde. */
data class KjentFeil(val svar: String, val forklaring: String, val bilde: Forklaringsbilde? = null) {
    constructor(svar: BigDecimal, forklaring: String) : this(svar.norsk(), forklaring)
}

/** Enhetene som er ord, og som bøyes når det bare er én. */
private val ENTALL = mapOf(" sekunder" to " sekund", " minutter" to " minutt", " timer" to " time", " dager" to " dag", " uker" to " uke", " arbeidsdager" to " arbeidsdag")

data class Oppgave(
    val type: String,
    val nivaa: Nivaa,
    val sporsmal: String,
    val svar: String,
    val form: Svarform,
    val losning: Losning,
    val andreMaater: List<Losning>,
    val sjekk: Linje?,
    val kjenteFeil: List<KjentFeil>,
    /** Kort beskjed over spørsmålet når det ikke forklarer seg selv. */
    val instruks: String? = null,
    /** Arket eleven regner på når oppgaven er for stor for hodet. */
    val ark: Ark? = null,
    /** Ordboka på det ordet oppgaven handler om, eller paragrafen svaret bygger på. */
    val oppslag: Kilde? = null,
    /** Skiltet eller krysset spørsmålet handler om. */
    val bilde: Bilde? = null,
    /** Bildene man velger mellom, når svarene er bilder og ikke tekst. Teksten sier det samme som bildet. */
    val valgbilder: Map<String, Bilde> = emptyMap(),
    /** Engelske ord og setninger i oppgaven, med små bokstaver. Tom utenfor engelsk. Se [engelskeDeler]. */
    internal val engelsk: Set<String> = emptySet(),
    /** Numrene på oppgavene tidligere i økta som denne trenger svaret fra. Tom utenfor hukommelse. */
    internal val husker: List<Int> = emptyList(),
) {
    /** Skiller oppgaver fra hverandre, også når spørsmålet er likt og bare alternativene eller bildet er ulike. */
    internal val noekkel: String get() = "$sporsmal $svar ${bilde?.beskrivelse.orEmpty()}"

    /** Et svar slik det skal vises, med «x =», enhet eller hermetegn. */
    fun vis(svar: String): String = when {
        form is Svarform.Tall -> form.vis(svar)
        form is Svarform.Tekst || form is Svarform.Valg && form.hermetegn -> "«$svar»"
        else -> svar
    }
}

/** Om svarene man velger mellom, er hele setninger eller fraser med stor forbokstav, som «Du skal vike». */
val Oppgave.svarErSetning: Boolean get() = form is Svarform.Valg && form.alternativer.any { it.length > 1 && it.first().isUpperCase() && it != HIMMELFART }

/** Oppgaven med riktig svar, kort nok til en liste. */
fun Oppgave.medSvar(): Linje = when (form) {
    is Svarform.Tall -> when {
        vis(svar) != svar -> Linje(vis(svar), sporsmal)
        // «1, 4, 9, 16, ?» er en plass å fylle ut. «Hva er stigningstallet?» er et spørsmål.
        sporsmal.endsWith(" ?") -> Linje(sporsmal.dropLast(1) + svar)
        sporsmal.endsWith("?") -> Linje(svar, sporsmal)
        else -> Linje("$sporsmal = $svar")
    }
    is Svarform.Valg, is Svarform.Tekst, Svarform.Ulikhet -> Linje(svar, sporsmal)
    is Svarform.Rekkefolge -> Linje(svar, "Alfabetisk rekkefølge")
}

internal typealias Oppgavelager = (Random) -> Oppgave

/**
 * Lager en oppgave med tall eller brøk som svar. Fjerner kjente feil som er like det riktige svaret,
 * og beholder den første når to feil gir samme tall. Den mest sannsynlige feilen skal derfor stå først.
 */
internal fun oppgave(
    type: String,
    nivaa: Nivaa,
    sporsmal: String,
    svar: String,
    losninger: List<Losning>,
    sjekk: Linje?,
    kjenteFeil: List<KjentFeil>,
    instruks: String? = null,
    form: Svarform.Tall = Svarform.Tall(),
): Oppgave = Oppgave(
    type = type,
    nivaa = nivaa,
    sporsmal = sporsmal,
    svar = svar,
    form = form,
    losning = losninger.first(),
    andreMaater = losninger.drop(1),
    sjekk = sjekk,
    kjenteFeil = kjenteFeil
        // Uten minustast kan eleven ikke skrive negative svar.
        .filter { form.ekstratast == Ekstratast.MINUS || (it.svar != "0" && it.svar.first() != MINUS) }
        .filter { lesBrok(it.svar) != lesBrok(svar) }
        .distinctBy { lesBrok(it.svar) },
    instruks = instruks,
)

internal fun oppgave(
    type: String,
    nivaa: Nivaa,
    sporsmal: String,
    svar: BigDecimal,
    losninger: List<Losning>,
    sjekk: Linje,
    kjenteFeil: List<KjentFeil>,
    instruks: String? = null,
): Oppgave = oppgave(type, nivaa, sporsmal, svar.norsk(), losninger, sjekk, kjenteFeil, instruks, Svarform.Tall())

/** Lager en flervalgsoppgave av riktig svar og gale alternativer med forklaring. */
internal fun flervalg(
    type: String,
    nivaa: Nivaa,
    sporsmal: String,
    svar: String,
    gale: List<KjentFeil>,
    losning: Losning,
    random: Random,
    sjekk: Linje? = null,
    instruks: String? = null,
): Oppgave = Oppgave(
    type = type,
    nivaa = nivaa,
    sporsmal = sporsmal,
    svar = svar,
    form = Svarform.Valg((gale.map { it.svar } + svar).shuffled(random)),
    losning = losning,
    andreMaater = emptyList(),
    sjekk = sjekk,
    kjenteFeil = gale,
    instruks = instruks,
)

internal fun feil(svar: Int, forklaring: String) = KjentFeil(svar.norsk(), forklaring)

internal fun storForbokstav(tekst: String): String = tekst.replaceFirstChar { it.uppercaseChar() }

/** «1, 3 og 8» */
internal fun ramseOpp(deler: List<Any>): String =
    if (deler.size < 2) deler.joinToString("") else deler.dropLast(1).joinToString(SKILLETEGN) + " og " + deler.last()
