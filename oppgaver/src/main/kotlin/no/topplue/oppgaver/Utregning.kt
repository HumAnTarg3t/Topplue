package no.topplue.oppgaver

/** En rute i rutearket, talt fra øverst til venstre. */
data class Rute(val rad: Int, val kolonne: Int)

const val HINT_PER_STEG = 2

/** Kan ikke være et mellomrom, for «7 9» leses som 79. */
private const val HULL = '_'

/** Ett steg i utregningen, slik det skal stå på papiret. */
class Steg(
    /** Der det riktige svaret skal stå. */
    val ruter: List<Rute>,
    val svar: Int,
    /** Hint 1: spørsmålet steget svarer på. */
    val sporsmal: String,
    /** Hint 2: hjelp til å regne ut steget. */
    val tips: String,
    /** Rutene spørsmålet handler om. */
    val uthevet: List<Rute>,
    /** Finner rutene eleven har brukt til dette steget. Tom når de mangler, eller når vi ikke er sikre på hva eleven mente. */
    val finn: (Map<Rute, Char>) -> List<Rute>,
    /** Forklarer hva som er galt med et svar. Kalles bare med gale svar. */
    val forklar: (Int) -> String,
)

/** Et ark eleven kan regne på. [faste] står der fra starten, og resten av rutene er frie. */
class Ruteark(
    val faste: Map<Rute, Char>,
    val rader: Int,
    val kolonner: Int,
    val svarruter: List<Rute>,
    /** Rader som får strek under seg når det står noe i dem, og kolonnene streken kan dekke. */
    val strekrader: Set<Int>,
    val strekkolonner: IntRange,
    val steg: List<Steg>,
)

/** Den første feilen i en utregning: rutene den står i, og hva som er galt. */
data class Regnefeil(val ruter: List<Rute>, val forklaring: String)

/**
 * Det eleven har skrevet på rutearket. Uforanderlig, som [Runde].
 * Ingenting her sier fra om noe er riktig eller galt før eleven ber om et hint eller sjekker svaret.
 */
data class Utregning(
    val ark: Ruteark,
    val skrevet: Map<Rute, Char> = emptyMap(),
    /** Ruta neste siffer havner i. */
    val markor: Rute = ark.svarruter.first(),
    val antallHint: Int = 0,
    /** Steget hintet gjelder. Null når det ikke vises noe hint, eller når alle stegene er på plass. */
    val hintsteg: Steg? = null,
    val brukteHjelp: Boolean = false,
) {
    /** Sifrene i svaret. En tom rute midt i svaret blir [HULL], så svaret regnes som uferdig. */
    val svar: String get() = ark.svarruter.map { skrevet[it] ?: HULL }.joinToString("").trim(HULL)

    /** Sann når eleven har skrevet noe mer enn svaret. */
    val harMellomregning: Boolean get() = skrevet.keys.any { it !in ark.svarruter }

    /** Den første feilen i det eleven har skrevet, i den rekkefølgen man regner. */
    val feil: Regnefeil?
        get() = ark.steg.firstNotNullOfOrNull { steg ->
            les(steg)?.takeIf { it != steg.svar }?.let { Regnefeil(steg.finn(skrevet), steg.forklar(it)) }
        }

    /** Strekene under radene i [Ruteark.strekrader], så langt de er fylt ut. */
    val streker: Map<Int, IntRange>
        get() = ark.strekrader.mapNotNull { rad ->
            val her = kolonner(rad)
            if (her.isEmpty()) null else rad to minOf(her.min(), kolonner(rad - 1).minOrNull() ?: her.min())..her.max()
        }.toMap()

    fun kanSkriveI(rute: Rute): Boolean = rute.rad in 0 until ark.rader && rute.kolonne in 0 until ark.kolonner && rute !in ark.faste

    fun flytt(rute: Rute): Utregning = if (kanSkriveI(rute)) copy(markor = rute) else this

    /** Skriver i ruta og går én til høyre. Hintet blir stående til steget det gjelder, er skrevet ferdig. */
    fun tast(siffer: Char): Utregning {
        if (siffer !in '0'..'9') return this
        val ferdigMedHint = hintsteg == null || markor == hintsteg.ruter.last()
        return copy(
            skrevet = skrevet + (markor to siffer),
            antallHint = if (ferdigMedHint) 0 else antallHint,
            hintsteg = if (ferdigMedHint) null else hintsteg,
        ).flytt(markor.ved(1))
    }

    /** Sletter sifferet i ruta, eller i ruta til venstre når denne er tom. */
    fun slett(): Utregning {
        val rute = if (markor in skrevet) markor else markor.ved(-1)
        return if (kanSkriveI(rute)) copy(skrevet = skrevet - rute, markor = rute) else this
    }

    fun visHint(): Utregning {
        if (antallHint > 0) return copy(antallHint = HINT_PER_STEG)
        val steg = nesteSteg()
        return copy(
            antallHint = if (steg == null) HINT_PER_STEG else 1,
            hintsteg = steg,
            markor = steg?.ruter?.first() ?: markor,
            brukteHjelp = true,
        )
    }

    /** Det første gale steget. Er alt riktig så langt, er det steget etter det siste eleven har skrevet. */
    private fun nesteSteg(): Steg? {
        val lest = ark.steg.map { it to les(it) }
        return lest.firstOrNull { (steg, tall) -> tall != null && tall != steg.svar }?.first
            ?: lest.getOrNull(lest.indexOfLast { it.second != null } + 1)?.first
            ?: lest.firstOrNull { (steg, tall) -> tall == null && steg.ruter.first() in ark.svarruter }?.first
    }

    private fun les(steg: Steg): Int? =
        steg.finn(skrevet).takeIf { it.isNotEmpty() }?.map { skrevet.getValue(it) }?.joinToString("")?.toInt()

    private fun kolonner(rad: Int): List<Int> =
        (skrevet.keys + ark.faste.keys).filter { it.rad == rad && it.kolonne in ark.strekkolonner }.map { it.kolonne }

    private fun Rute.ved(steg: Int) = copy(kolonne = kolonne + steg)
}
