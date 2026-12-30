package no.topplue.oppgaver

import kotlin.random.Random

/**
 * Et spørsmål med fast svar i muskler og kosthold. [kilde] er siden der svaret står, og [forklaring] sier hvorfor det er riktig.
 * Hvert galt svar i [gale] har sin egen forklaring. Handler svaret om noe i kroppen, er det [viser], og da er det bilde i forklaringen.
 */
internal class Faktasporsmal(
    val sporsmal: String,
    val svar: String,
    val forklaring: String,
    val hint1: String,
    val hint2: String,
    val kilde: Kilde,
    vararg val gale: Pair<String, String>,
    val viser: Kroppsdel? = null,
) {
    fun oppgave(type: String, nivaa: Nivaa, random: Random): Oppgave = flervalg(
        type, nivaa, sporsmal, svar, gale.map { (galt, forklaring) -> KjentFeil(galt, forklaring, viser?.let { forklaringsbilde(it, valgt = KROPPSDELER[galt]) }) },
        Losning(navn = "Forklaringen", hint1 = hint1, hint2 = hint2, linjer = listOf(Linje(storForbokstav(svar), forklaring))), random,
    ).copy(oppslag = kilde)
}
