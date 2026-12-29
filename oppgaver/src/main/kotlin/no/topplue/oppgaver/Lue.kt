package no.topplue.oppgaver

import kotlin.random.Random

/**
 * Oppgaven man må løse for å få tilbake lua på forsiden. Den kommer fra en tilfeldig kategori, på nivået eleven har der,
 * og trafikkregler er bare med for den som har valgt det. Med én oppgave er det ingenting å huske fra før.
 */
fun lueoppgave(historikk: Historikk, medTrafikk: Boolean, random: Random = Random.Default): Runde {
    val kategori = oktfordeling(medTrafikk).keys.filterNot { it.bareIOkta }.random(random)
    val nivaa = historikk.nivaa(kategori)
    val type = Oppgavetype.typer(kategori, nivaa).random(random)
    return Runde(kategori, nivaa, listOf(type.trekk(random, mutableSetOf(), historikk.losteOppgaver()[type].orEmpty())), forLua = true)
}
