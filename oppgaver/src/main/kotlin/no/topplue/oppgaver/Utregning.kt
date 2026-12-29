package no.topplue.oppgaver

/** Noe eleven kan regne på, på skjermen i stedet for på papir. */
sealed interface Ark {
    /** Regnestykket på én linje. */
    val stykke: String

    /** Kort om hvordan man bruker arket. */
    val veiledning: String

    fun tomt(): Utregning

    /** Leser det [Utregning.tilTekst] ga. */
    fun hentFram(tekst: String): Utregning
}

/**
 * Det eleven har skrevet på et ark. Uforanderlig, som [Runde].
 * Ingenting her sier fra om noe er riktig eller galt før eleven ber om et hint eller sjekker svaret.
 */
sealed interface Utregning {
    val ark: Ark

    /** Svaret slik det står på arket. Er noe ikke skrevet ferdig, kan det ikke leses som et tall. */
    val svar: String

    /** Sann når eleven har skrevet noe mer enn svaret. */
    val harMellomregning: Boolean

    /** Den første feilen i det eleven har skrevet, i den rekkefølgen man regner. */
    val feil: Regnefeil?
    val antallHint: Int
    val brukteHjelp: Boolean

    fun tast(tegn: Char): Utregning

    fun slett(): Utregning

    fun visHint(): Utregning

    /** Det eleven har skrevet, som tekst. Et hint som vises, blir ikke med, men det gjør det at eleven har fått hjelp. */
    fun tilTekst(): String
}

/** Den første feilen i en utregning: hvor den står, og hva som er galt. På et linjeark er raden nummeret på linja. */
data class Regnefeil(val ruter: List<Rute>, val forklaring: String)

/** En rute i rutearket, talt fra øverst til venstre. */
data class Rute(val rad: Int, val kolonne: Int)

const val HINT_PER_STEG = 2

/** Kan ikke være et mellomrom, for «7 9» leses som 79. */
private const val HULL = "_"

/** Ett steg i utregningen, slik det skal stå på papiret. */
class Steg(
    /** Der det riktige svaret skal stå, i den rekkefølgen man skriver. */
    val ruter: List<Rute>,
    val svar: Int,
    /** Hint 1: spørsmålet steget svarer på. */
    val sporsmal: String,
    /** Hint 2: hjelp til å regne ut steget. */
    val tips: String,
    /** Rutene spørsmålet handler om. */
    val uthevet: List<Rute>,
    /** Finner rutene eleven har brukt til dette steget. Tom når de mangler, eller når vi ikke er sikre på hva eleven mente. */
    val finn: (Map<Rute, String>) -> List<Rute>,
    /** Sann når det er like riktig å la rutene stå tomme. Da hopper hintene over steget. */
    val valgfri: Boolean = false,
    /** Forklarer hva som er galt med et svar. Kalles bare med gale svar. */
    val forklar: (Int) -> String,
)

/** Et ark med ruter til oppstilling av pluss, minus, gange og deling. */
class Ruteark(
    override val stykke: String,
    /** Tall og tegn som står der fra starten. */
    val faste: Map<Rute, Char>,
    val rader: Int,
    val kolonner: Int,
    /** Rutene eleven kan skrive i, med navnet på hver av dem. */
    val navn: Map<Rute, String>,
    val svarruter: List<Rute>,
    /** Ruta eleven begynner i. */
    val start: Rute,
    /** Når vi regner fra enerne, skriver vi også mot venstre. */
    val motVenstre: Boolean,
    override val veiledning: String,
    val steg: List<Steg>,
    /** Små ruter til mente og veksling, med hvor mange sifre det er plass til. */
    val smaa: Map<Rute, Int> = emptyMap(),
    /** Sifre eleven kan stryke over, med navnet på hvert av dem. */
    val strykbare: Map<Rute, String> = emptyMap(),
    /** Rader som alltid har en strek under seg, og kolonnene streken dekker. */
    val fasteStreker: Map<Int, IntRange> = emptyMap(),
    /** Rader som får strek under seg når det står noe i dem, og kolonnene streken kan dekke. */
    val strekrader: Set<Int> = emptySet(),
    val strekkolonner: IntRange = IntRange.EMPTY,
) : Ark {
    val smaarader: Set<Int> = smaa.keys.map { it.rad }.toSet()

    override fun tomt() = Arkutregning(this)

    override fun hentFram(tekst: String): Arkutregning {
        fun rute(s: String) = s.split(",").let { (rad, kolonne) -> Rute(rad.toInt(), kolonne.toInt()) }
        val (skrevet, strok, markor, tilbake, hjelp) = tekst.split(";")
        return Arkutregning(
            this,
            skrevet = skrevet.split(" ").filter { it.isNotEmpty() }.associate { s -> rute(s.substringBefore("=")) to s.substringAfter("=") }.filterKeys { it in navn },
            strok = strok.split(" ").filter { it.isNotEmpty() }.map(::rute).filter { it in strykbare }.toSet(),
            markor = rute(markor).takeIf { it in navn } ?: start,
            tilbake = tilbake.ifEmpty { null }?.let(::rute)?.takeIf { it in navn },
            brukteHjelp = hjelp.toBooleanStrict(),
        )
    }
}

/** Det eleven har skrevet på rutearket. */
data class Arkutregning(
    override val ark: Ruteark,
    val skrevet: Map<Rute, String> = emptyMap(),
    /** Sifre eleven har strøket over. */
    val strok: Set<Rute> = emptySet(),
    /** Ruta neste siffer havner i. */
    val markor: Rute = ark.start,
    /** Ruta eleven kom fra da de gikk til en liten rute. Dit går markøren tilbake etterpå. */
    val tilbake: Rute? = null,
    override val antallHint: Int = 0,
    /** Steget hintet gjelder. Null når det ikke vises noe hint, eller når alle stegene er på plass. */
    val hintsteg: Steg? = null,
    override val brukteHjelp: Boolean = false,
) : Utregning {
    /** Sifrene i svaret. En tom rute i svaret blir [HULL], så svaret regnes som uferdig. */
    override val svar: String
        get() {
            val sifre = ark.svarruter.joinToString("") { skrevet[it] ?: HULL }.trimStart(HULL[0])
            // Skriver vi mot venstre, skal enerne stå helt til høyre.
            return if (ark.motVenstre) sifre else sifre.trimEnd(HULL[0])
        }

    override val harMellomregning: Boolean get() = skrevet.keys.any { it !in ark.svarruter }

    override val feil: Regnefeil?
        get() = ark.steg.firstNotNullOfOrNull { steg ->
            les(steg)?.takeIf { it != steg.svar }?.let { Regnefeil(steg.finn(skrevet), steg.forklar(it)) }
        }

    /** Strekene på arket: rad og kolonnene streken under den dekker. */
    val streker: Map<Int, IntRange>
        get() = ark.fasteStreker + ark.strekrader.mapNotNull { rad ->
            val her = kolonner(rad)
            if (her.isEmpty()) null else rad to minOf(her.min(), kolonner(rad - 1).minOrNull() ?: her.min())..her.max()
        }

    fun kanSkriveI(rute: Rute): Boolean = rute in ark.navn

    /** Et trykk på arket. Sifre som kan strykes, blir strøket eller får tilbake plassen sin. */
    fun trykk(rute: Rute): Arkutregning =
        if (rute in ark.strykbare) copy(strok = if (rute in strok) strok - rute else strok + rute) else flytt(rute)

    fun flytt(rute: Rute): Arkutregning = when {
        !kanSkriveI(rute) -> this
        rute !in ark.smaa -> copy(markor = rute, tilbake = null)
        else -> copy(markor = rute, tilbake = if (markor in ark.smaa) tilbake else markor)
    }

    /** Skriver i ruta og går videre. Hintet blir stående til steget det gjelder, er skrevet ferdig. */
    override fun tast(tegn: Char): Arkutregning {
        if (tegn !in '0'..'9') return this
        val plass = ark.smaa[markor]
        // Det eneste vi skriver med to sifre i samme rute, er 10 til 19.
        val nytt = if (plass == 2 && skrevet[markor] == "1") "1$tegn" else "$tegn"
        val ferdigMedHint = hintsteg == null || markor == hintsteg.ruter.last()
        val ny = copy(
            skrevet = skrevet + (markor to nytt),
            antallHint = if (ferdigMedHint) 0 else antallHint,
            hintsteg = if (ferdigMedHint) null else hintsteg,
        )
        return when {
            plass == null -> ny.flytt(ved(1))
            plass == 2 && nytt == "1" || tilbake == null -> ny
            else -> ny.flytt(tilbake)
        }
    }

    /** Sletter sifferet i ruta, eller i den forrige ruta når denne er tom. */
    override fun slett(): Arkutregning {
        val her = skrevet[markor]
        if (markor in ark.smaa) {
            return if (her == null) this else copy(skrevet = if (her.length > 1) skrevet + (markor to her.dropLast(1)) else skrevet - markor)
        }
        val rute = if (her != null) markor else ved(-1)
        return if (kanSkriveI(rute)) copy(skrevet = skrevet - rute, markor = rute) else this
    }

    override fun visHint(): Arkutregning {
        if (antallHint > 0) return copy(antallHint = HINT_PER_STEG)
        val steg = nesteSteg()
        return (if (steg == null) this else flytt(steg.ruter.first())).copy(
            antallHint = if (steg == null) HINT_PER_STEG else 1,
            hintsteg = steg,
            brukteHjelp = true,
        )
    }

    override fun tilTekst(): String {
        fun Rute.tekst() = "$rad,$kolonne"
        return listOf(
            skrevet.entries.joinToString(" ") { (rute, tekst) -> "${rute.tekst()}=$tekst" },
            strok.joinToString(" ") { it.tekst() },
            markor.tekst(),
            tilbake?.tekst().orEmpty(),
            brukteHjelp,
        ).joinToString(";")
    }

    /** Det første gale steget. Er alt riktig så langt, er det steget etter det siste eleven har skrevet. */
    private fun nesteSteg(): Steg? {
        val lest = ark.steg.map { it to les(it) }
        return lest.firstOrNull { (steg, tall) -> tall != null && tall != steg.svar }?.first
            ?: lest.drop(lest.indexOfLast { it.second != null } + 1).firstOrNull { (steg, _) -> !steg.valgfri }?.first
            ?: lest.firstOrNull { (steg, tall) -> tall == null && steg.ruter.first() in ark.svarruter }?.first
    }

    private fun les(steg: Steg): Int? =
        steg.finn(skrevet).takeIf { it.isNotEmpty() }?.joinToString("") { skrevet.getValue(it) }?.toInt()

    private fun kolonner(rad: Int): List<Int> =
        (skrevet.keys + ark.faste.keys).filter { it.rad == rad && it.kolonne in ark.strekkolonner }.map { it.kolonne }

    /** Ruta så mange [steg] videre i skriveretningen. */
    private fun ved(steg: Int) = markor.copy(kolonne = markor.kolonne + if (ark.motVenstre) -steg else steg)
}

/** Sifrene som henger sammen fra [fra] og mot venstre. */
internal fun Map<Rute, String>.motVenstreFra(fra: Rute): List<Rute> =
    generateSequence(fra) { it.copy(kolonne = it.kolonne - 1) }.takeWhile { it in this }.toList().reversed()
