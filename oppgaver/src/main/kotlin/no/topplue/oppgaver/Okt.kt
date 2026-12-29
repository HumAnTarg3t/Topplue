package no.topplue.oppgaver

import java.time.LocalDate
import kotlin.random.Random

/** Økta har litt av alt, så den er lengre enn en vanlig runde. */
const val OPPGAVER_I_OKTA = 15

private val VANLIG_OKT: Map<Kategori, Int> = linkedMapOf(
    Kategori.MATTE to 2,
    Kategori.HODEREGNING to 1,
    Kategori.TALLREKKER to 1,
    Kategori.FUNKSJONER to 1,
    Kategori.MAAL to 1,
    Kategori.NORSK to 2,
    Kategori.ORDLOGIKK to 1,
    Kategori.ENGELSK to 1,
    Kategori.MAANEDER to 1,
    Kategori.KALENDER to 1,
    Kategori.ALFABET to 1,
    Kategori.MUSKLER to 1,
    Kategori.KOSTHOLD to 1,
    Kategori.HUKOMMELSE to 2,
)

/** Med alle hver gang ville økta blitt for lang, så disse bytter på: de to første i en økt, og de to andre i den neste. */
private val ANNENHVER = listOf(setOf(Kategori.MAANEDER, Kategori.MUSKLER), setOf(Kategori.ALFABET, Kategori.KOSTHOLD))

private val OKT_MED_TRAFIKK = VANLIG_OKT + mapOf(Kategori.MATTE to 1, Kategori.TRAFIKK to 1)

/**
 * Hvor mange oppgaver dagens økt har fra hver kategori når eleven har gjort ferdig [okter] økter før. Vi teller økter og ikke dager,
 * så den som øver annenhver dag, også får alle. Trafikkregler er for den som kjører eller skal ta førerkort, så dem må man velge selv.
 * De tar plassen til én oppgave i matte, og økta er like lang.
 */
fun oktfordeling(medTrafikk: Boolean, okter: Int): Map<Kategori, Int> = (if (medTrafikk) OKT_MED_TRAFIKK else VANLIG_OKT) - ANNENHVER[(okter + 1) % 2]

/** Alle kategoriene som kommer i økta, denne gangen eller den neste. */
fun oktkategorier(medTrafikk: Boolean): Set<Kategori> = if (medTrafikk) OKT_MED_TRAFIKK.keys else VANLIG_OKT.keys

/** Øvelsen kommer når så mange oppgaver er besvart. */
const val PAUSE_ETTER = OPPGAVER_I_OKTA / 2

/** Plassene huskeoppgavene kan få i økta, regnet fra 0. De ligger så langt fra hverandre at de aldri kommer rett etter hverandre. */
private val HUSKEPLASSER = listOf(5..8, 10..14)

/** Så mange oppgaver er det minst mellom et tall og oppgaven som trenger det. Ellers er det ikke noe å huske. */
internal const val MINST_IMELLOM = 3

/**
 * Blandede oppgaver på det nivået eleven er på i hver kategori. Typer eleven har bommet på og som skal
 * repeteres nå, kommer først. De må være på elevens nivå eller lavere, så økta ikke blir for vanskelig.
 */
fun dagensOkt(historikk: Historikk, dag: LocalDate, random: Random = Random.Default, medTrafikk: Boolean = false): Runde {
    val repetisjoner = historikk.repetisjoner(medTrafikk).filter { it.neste <= dag }.map { it.type }
    val typer = oktfordeling(medTrafikk, historikk.antallOkter).flatMap { (kategori, antall) ->
        val nivaa = historikk.nivaa(kategori)
        val igjen = repetisjoner.filter { it.kategori == kategori && it.nivaa <= nivaa }
        val nye = historikk.lengstSiden(kategori, nivaa) - igjen.toSet()
        // Har nivået færre typer enn økta trenger, kommer noen av dem to ganger.
        val rekke = igjen + nye
        List(antall) { rekke[it % rekke.size] }
    }
    val brukt = mutableSetOf<String>()
    val lost = historikk.losteOppgaver()
    val (husketyper, andre) = typer.partition { it.kategori == Kategori.HUKOMMELSE }
    val oppgaver = andre.map { it.trekk(random, brukt, lost[it].orEmpty()) }
    // Kommer tallene for sent i økta, stokker vi på nytt. Går det likevel ikke, bytter vi type. Tallrekkene gir alltid et tall å huske.
    val medHusk = generateSequence(1) { it + 1 }.firstNotNullOf { forsok ->
        medHuskeoppgaver(blandet(oppgaver, random), husketyper, kanBytte = forsok > FORSOK_FOER_BYTTE, random)
    }
    return Runde(kategori = null, nivaa = null, oppgaver = medHusk)
}

private const val FORSOK_FOER_BYTTE = 40

/**
 * Setter huskeoppgavene inn i økta, eller gir null når det ikke er noe å huske langt nok foran dem.
 * Med [kanBytte] kan en type bli byttet ut med en annen på samme nivå, når tallene i økta ikke passer til den.
 */
private fun medHuskeoppgaver(oppgaver: List<Oppgave>, typer: List<Oppgavetype>, kanBytte: Boolean, random: Random): List<Oppgave>? {
    val okt = oppgaver.toMutableList()
    val brukt = mutableSetOf<Int>()
    // Hvilken av typene som kommer først, er tilfeldig.
    for ((type, plasser) in typer.shuffled(random).zip(HUSKEPLASSER)) {
        val plass = plasser.random(random)
        val tall = okt.take(plass - MINST_IMELLOM).mapIndexedNotNull { nr, o -> if (o.husketall == null) null else Husketall(nr + 1, o) }
            .shuffled(random).sortedWith(compareBy({ it.nummer in brukt }, { it.tall > LETT_AA_HUSKE }))
        val mulige = listOf(type) + if (kanBytte) Oppgavetype.typer(type.kategori, type.nivaa) - type else emptyList()
        val oppgave = mulige.firstNotNullOfOrNull { huskeoppgave(it, tall, random) } ?: return null
        okt.add(plass, oppgave)
        brukt += oppgave.husker
    }
    return okt
}

/** Stokker til to oppgaver fra samme kategori ikke kommer rett etter hverandre. */
private fun blandet(oppgaver: List<Oppgave>, random: Random): List<Oppgave> =
    generateSequence { oppgaver.shuffled(random) }.first { rekke ->
        rekke.zipWithNext().none { (a, b) -> a.oppgavetype.kategori == b.oppgavetype.kategori }
    }
