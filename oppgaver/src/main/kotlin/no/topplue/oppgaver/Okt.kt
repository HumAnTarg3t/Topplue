package no.topplue.oppgaver

import java.time.LocalDate
import kotlin.random.Random

private val VANLIG_OKT: Map<Kategori, Int> = linkedMapOf(
    Kategori.MATTE to 2,
    Kategori.HODEREGNING to 1,
    Kategori.TALLREKKER to 1,
    Kategori.MAAL to 1,
    Kategori.NORSK to 2,
    Kategori.ENGELSK to 1,
    Kategori.MAANEDER to 1,
    Kategori.ALFABET to 1,
)

private val OKT_MED_TRAFIKK = VANLIG_OKT + mapOf(Kategori.MATTE to 1, Kategori.TRAFIKK to 1)

/**
 * Hvor mange oppgaver dagens økt har fra hver kategori. Trafikkregler er for den som kjører eller skal ta førerkort,
 * så dem må man velge selv. De tar plassen til én oppgave i matte, og økta er like lang.
 */
fun oktfordeling(medTrafikk: Boolean): Map<Kategori, Int> = if (medTrafikk) OKT_MED_TRAFIKK else VANLIG_OKT

/** Øvelsen kommer når så mange oppgaver er besvart. */
const val PAUSE_ETTER = OPPGAVER_PER_RUNDE / 2

/**
 * Blandede oppgaver på det nivået eleven er på i hver kategori. Typer eleven har bommet på og som skal
 * repeteres nå, kommer først. De må være på elevens nivå eller lavere, så økta ikke blir for vanskelig.
 */
fun dagensOkt(historikk: Historikk, dag: LocalDate, random: Random = Random.Default, medTrafikk: Boolean = false): Runde {
    val repetisjoner = historikk.repetisjoner(medTrafikk).filter { it.neste <= dag }.map { it.type }
    val typer = oktfordeling(medTrafikk).flatMap { (kategori, antall) ->
        val nivaa = historikk.nivaa(kategori)
        val igjen = repetisjoner.filter { it.kategori == kategori && it.nivaa <= nivaa }
        val nye = historikk.lengstSiden(kategori, nivaa) - igjen.toSet()
        // Har nivået færre typer enn økta trenger, kommer noen av dem to ganger.
        val rekke = igjen + nye
        List(antall) { rekke[it % rekke.size] }
    }
    val brukt = mutableSetOf<String>()
    val lost = historikk.losteOppgaver()
    val oppgaver = typer.map { it.trekk(random, brukt, lost[it].orEmpty()) }
    return Runde(kategori = null, nivaa = null, oppgaver = blandet(oppgaver, random))
}

/** Stokker til to oppgaver fra samme kategori ikke kommer rett etter hverandre. */
private fun blandet(oppgaver: List<Oppgave>, random: Random): List<Oppgave> =
    generateSequence { oppgaver.shuffled(random) }.first { rekke ->
        rekke.zipWithNext().none { (a, b) -> a.oppgavetype.kategori == b.oppgavetype.kategori }
    }
