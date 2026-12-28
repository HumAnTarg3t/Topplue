package no.topplue.oppgaver

import kotlin.random.Random
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

const val ANTALL_PER_NIVAA = 10_000

/**
 * Kjører [sjekk] på mange tilfeldige oppgaver fra hvert nivå, likt fordelt på oppgavetypene.
 * Nivåene kjøres samtidig, så [sjekk] må tåle å bli kalt fra flere tråder.
 */
fun hverOppgave(vararg kategorier: Kategori, sjekk: (Oppgave) -> Unit) {
    kategorier.flatMap { kategori -> Nivaa.entries.map { kategori to it } }.parallelStream().forEach { (kategori, nivaa) ->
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

/** Skriver [tall] på arket fra [start] og mot høyre. */
fun Utregning.skriv(start: Rute, tall: String): Utregning = tall.fold(flytt(start), Utregning::tast)

/** Skriver det riktige svaret på hvert steg, der det skal stå. */
fun Utregning.fyllUt(steg: List<Steg> = ark.steg): Utregning = steg.fold(this) { u, s -> u.skriv(s.ruter.first(), "${s.svar}") }

fun Oppgave.losninger() = listOf(losning) + andreMaater

fun Oppgave.linjer() = losninger().flatMap { it.linjer } + listOfNotNull(sjekk)

/** All tekst eleven kan få se i oppgaven. */
fun Oppgave.tekster() = buildList {
    add(sporsmal); instruks?.let(::add)
    losninger().forEach { add(it.navn); add(it.hint1); add(it.hint2) }
    linjer().forEach { add(it.regning); it.forklaring?.let(::add) }
    kjenteFeil.forEach { add(it.forklaring) }
    ark?.steg?.forEach { add(it.sporsmal); add(it.tips) }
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

// Finner regnestykker i vanlig tekst. Er de en del av et større uttrykk, kontrolleres de på linja si.
private val likhet = """−?\d+(?:,\d+)?""".let { tall ->
    Regex("""(?<![\d,/)x²³−]|[+−·:(] )$tall(?: [+−·:] $tall)+ = $tall(?: [+−·:] $tall)*(?![\d/x²³⁴⁵⁶⁷⁸⁹]|,\d| [+−·:%])""")
}

private val brokstrek = Regex("""(\([^()]*\)|[\dx\u00A0]+)/(\([^()]*\)|\d+)""")
private val feilTegn = Regex("""[×÷*/]|\d\.\d|\d%| - |-\d| {2}|null| [+−·:] −|−brøk|− \)|\(−? """)

/** Alle regnestykker med svar i en tekst skal stemme. */
fun sjekkLikheter(tekst: String) {
    if (" = " in tekst) for (treff in likhet.findAll(tekst.replace("\u00A0", ""))) {
        val (venstre, hoyre) = treff.value.split(" = ")
        assertEquals(regnUt(venstre), regnUt(hoyre), "«${treff.value}» i: $tekst")
    }
}

/** Tekster skal bruke norske tegn, med riktige mellomrom. */
fun sjekkTegn(tekst: String) = assertTrue(!feilTegn.containsMatchIn(tekst.replace(brokstrek, "brøk")), tekst)
