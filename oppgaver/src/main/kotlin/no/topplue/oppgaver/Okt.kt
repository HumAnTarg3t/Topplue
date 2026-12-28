package no.topplue.oppgaver

import java.time.LocalDate
import kotlin.random.Random

/** Hvor mange oppgaver dagens økt har fra hver kategori. Trafikkregler er for den som kjører, så dem velger man selv. */
val OKTFORDELING: Map<Kategori, Int> = linkedMapOf(
    Kategori.MATTE to 2,
    Kategori.HODEREGNING to 2,
    Kategori.TALLREKKER to 1,
    Kategori.NORSK to 2,
    Kategori.ENGELSK to 1,
    Kategori.MAANEDER to 1,
    Kategori.ALFABET to 1,
)

/** Øvelsen kommer når så mange oppgaver er besvart. */
const val PAUSE_ETTER = OPPGAVER_PER_RUNDE / 2

/**
 * Blandede oppgaver på det nivået eleven er på i hver kategori. Typer eleven har bommet på og som skal
 * repeteres nå, kommer først. De må være på elevens nivå eller lavere, så økta ikke blir for vanskelig.
 */
fun dagensOkt(historikk: Historikk, dag: LocalDate, random: Random = Random.Default): Runde {
    val repetisjoner = historikk.repetisjoner().filter { it.neste <= dag }.map { it.type }
    val typer = OKTFORDELING.flatMap { (kategori, antall) ->
        val nivaa = historikk.nivaa(kategori)
        val igjen = repetisjoner.filter { it.kategori == kategori && it.nivaa <= nivaa }
        val nye = historikk.lengstSiden(kategori, nivaa) - igjen.toSet()
        // Har nivået færre typer enn økta trenger, kommer noen av dem to ganger.
        val rekke = igjen + nye
        List(antall) { rekke[it % rekke.size] }
    }
    val brukt = mutableSetOf<String>()
    val oppgaver = typer.map { type -> generateSequence { type.lager(random) }.first { brukt.add(it.noekkel) } }
    return Runde(kategori = null, nivaa = null, oppgaver = blandet(oppgaver, random))
}

/** Stokker til to oppgaver fra samme kategori ikke kommer rett etter hverandre. */
private fun blandet(oppgaver: List<Oppgave>, random: Random): List<Oppgave> =
    generateSequence { oppgaver.shuffled(random) }.first { rekke ->
        rekke.zipWithNext().none { (a, b) -> a.oppgavetype.kategori == b.oppgavetype.kategori }
    }
