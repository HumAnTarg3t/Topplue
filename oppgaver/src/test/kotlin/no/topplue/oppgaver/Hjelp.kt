package no.topplue.oppgaver

import kotlin.random.Random
import kotlin.test.assertIs
import kotlin.test.assertNotNull

const val ANTALL_PER_NIVAA = 10_000

/** Kjører [sjekk] på mange tilfeldige oppgaver fra hvert nivå, likt fordelt på oppgavetypene. */
fun hverOppgave(vararg kategorier: Kategori, sjekk: (Oppgave) -> Unit) {
    for (kategori in kategorier) for (nivaa in Nivaa.entries) {
        val lagere = kategori.lagere(nivaa)
        val random = Random(nivaa.nummer)
        repeat(ANTALL_PER_NIVAA) { nr ->
            val oppgave = lagere[nr % lagere.size](random)
            try {
                sjekk(oppgave)
            } catch (e: Throwable) {
                throw AssertionError("${oppgave.type}: ${oppgave.sporsmal} Svar: ${oppgave.svar}. ${e.message}", e)
            }
        }
    }
}

fun Oppgave.losninger() = listOf(losning) + andreMaater

fun Oppgave.linjer() = losninger().flatMap { it.linjer } + listOfNotNull(sjekk)

/** All tekst eleven kan få se i oppgaven. */
fun Oppgave.tekster() = buildList {
    add(sporsmal); instruks?.let(::add)
    losninger().forEach { add(it.navn); add(it.hint1); add(it.hint2) }
    linjer().forEach { add(it.regning); it.forklaring?.let(::add) }
    kjenteFeil.forEach { add(it.forklaring) }
}

fun finn(kategori: Kategori, nivaa: Nivaa, krav: (Oppgave) -> Boolean): Oppgave {
    val random = Random(1)
    return assertNotNull(
        generateSequence { kategori.lagere(nivaa).random(random)(random) }.take(500_000).firstOrNull(krav),
        "Fant ikke oppgaven",
    )
}

fun Oppgave.forklaringPaa(svar: String): String =
    assertNotNull(assertIs<Vurdering.Galt>(vurder(svar)).forklaring, "$sporsmal: $svar")
