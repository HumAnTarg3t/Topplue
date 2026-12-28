package no.topplue.oppgaver

import java.math.BigDecimal

enum class Nivaa(val nummer: Int) { EN(1), TO(2), TRE(3) }

/** Én linje i en utregning. [regning] er alltid en sann likhet, for eksempel «46 + 30 = 76». */
data class Linje(val regning: String, val forklaring: String? = null)

/**
 * En måte å løse oppgaven på. Hint 1 er et spørsmål som peker mot metoden, hint 2 er første steg,
 * og hint 3 er hele utregningen i [linjer].
 */
data class Losning(
    val navn: String,
    val hint1: String,
    val hint2: String,
    val linjer: List<Linje>,
)

/** Et galt svar vi kjenner igjen, med forklaring på hva som trolig skjedde. */
data class KjentFeil(val svar: BigDecimal, val forklaring: String)

data class Oppgave(
    val type: String,
    val nivaa: Nivaa,
    val sporsmal: String,
    val svar: BigDecimal,
    val losning: Losning,
    val andreMaater: List<Losning>,
    val sjekk: Linje,
    val kjenteFeil: List<KjentFeil>,
)

/**
 * Setter sammen en oppgave. Fjerner kjente feil som er like det riktige svaret, og beholder den
 * første når to feil gir samme tall. Derfor skal den mest sannsynlige feilen stå først.
 */
internal fun oppgave(
    type: String,
    nivaa: Nivaa,
    sporsmal: String,
    svar: BigDecimal,
    losninger: List<Losning>,
    sjekk: Linje,
    kjenteFeil: List<KjentFeil>,
): Oppgave = Oppgave(
    type = type,
    nivaa = nivaa,
    sporsmal = sporsmal,
    svar = svar,
    losning = losninger.first(),
    andreMaater = losninger.drop(1),
    sjekk = sjekk,
    kjenteFeil = kjenteFeil
        .filter { it.svar.compareTo(svar) != 0 && it.svar.signum() > 0 }
        .distinctBy { it.svar.stripTrailingZeros() },
)
