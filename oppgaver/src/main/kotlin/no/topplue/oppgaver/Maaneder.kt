package no.topplue.oppgaver

import kotlin.math.abs
import kotlin.random.Random

val MAANEDER: List<String> = listOf(
    "januar", "februar", "mars", "april", "mai", "juni",
    "juli", "august", "september", "oktober", "november", "desember",
)

internal val maaneder: Map<Nivaa, List<Oppgavelager>> = mapOf(
    Nivaa.EN to listOf(::rettEtter, ::rettFoer),
    Nivaa.TO to listOf(::framoverSammeAar),
    Nivaa.TRE to listOf(::bakover, ::framoverForbiNyttaar),
)

private fun maaned(nr: Int): String = MAANEDER[nr.mod(12)]

private fun String.storForbokstav() = replaceFirstChar { it.uppercase() }

internal fun antallMaaneder(antall: Int) = if (antall == 1) "1 måned" else "$antall måneder"

private fun rettEtter(random: Random): Oppgave = rettVedSiden(random, steg = 1)

private fun rettFoer(random: Random): Oppgave = rettVedSiden(random, steg = -1)

private fun rettVedSiden(random: Random, steg: Int): Oppgave {
    val start = random.nextInt(12)
    val retning = if (steg > 0) "etter" else "før"
    val utsnitt = (-2..2).map { if (it == steg) "___" else maaned(start + it) }
    val aarsskifte = when {
        steg > 0 && start == 11 -> " Etter desember begynner vi på januar igjen."
        steg < 0 && start == 0 -> " Før januar kommer desember fra året før."
        else -> ""
    }
    return maanedsoppgave(
        type = if (steg > 0) "rettEtter" else "rettFoer",
        nivaa = Nivaa.EN,
        sporsmal = "Hvilken måned kommer rett $retning ${maaned(start)}?",
        start = start,
        steg = steg,
        losninger = listOf(
            Losning(
                navn = "Si månedene i rekkefølge",
                hint1 = "Kan du si alle månedene i rekkefølge?",
                hint2 = "Hva mangler her: ${utsnitt.joinToString(SKILLETEGN)}?",
                linjer = listOf(
                    if (steg > 0) {
                        Linje("${maaned(start)} → ${maaned(start + 1)}", "${maaned(start + 1).storForbokstav()} kommer rett etter ${maaned(start)}.$aarsskifte")
                    } else {
                        Linje("${maaned(start - 1)} → ${maaned(start)}", "${maaned(start - 1).storForbokstav()} kommer rett før ${maaned(start)}.$aarsskifte")
                    },
                ),
            ),
        ),
        sjekk = null,
        avstander = listOf(-steg, 2 * steg, -2 * steg, 3 * steg, -3 * steg),
        random = random,
    )
}

private fun framoverSammeAar(random: Random): Oppgave {
    val steg = random.nextInt(2, 6)
    return flereSteg("framoverSammeAar", Nivaa.TO, random.nextInt(12 - steg), steg, random)
}

private fun framoverForbiNyttaar(random: Random): Oppgave {
    val steg = random.nextInt(2, 8)
    return flereSteg("framoverForbiNyttaar", Nivaa.TRE, random.nextInt(12 - steg, 12), steg, random)
}

private fun bakover(random: Random): Oppgave = flereSteg("bakover", Nivaa.TRE, random.nextInt(12), -random.nextInt(2, 7), random)

private fun flereSteg(type: String, nivaa: Nivaa, start: Int, steg: Int, random: Random): Oppgave {
    val antall = abs(steg)
    val vei = if (steg > 0) 1 else -1
    val retning = if (steg > 0) "etter" else "før"
    val motsatt = if (steg > 0) "før" else "etter"
    val svar = maaned(start + steg)
    val telling = List(antall) { nr ->
        val fra = start + nr * vei
        val krysser = maaned(fra) == if (steg > 0) "desember" else "januar"
        val nyttaar = if (!krysser) "" else if (steg > 0) " Etter desember kommer januar." else " Før januar kommer desember."
        Linje("${maaned(fra)} → ${maaned(fra + vei)}", "${antallMaaneder(nr + 1)} $retning ${maaned(start)}.$nyttaar")
    }
    return maanedsoppgave(
        type = type,
        nivaa = nivaa,
        sporsmal = "Hvilken måned kommer $antall måneder $retning ${maaned(start)}?",
        start = start,
        steg = steg,
        losninger = listOf(
            Losning(
                navn = "Tell én måned om gangen",
                hint1 = "Hvilken måned kommer rett $retning ${maaned(start)}?",
                hint2 = "${maaned(start + vei).storForbokstav()} er 1 måned $retning ${maaned(start)}. Fortsett ${if (steg > 0) "framover" else "bakover"} til du har telt $antall.",
                linjer = telling,
                figur = Figur.Maanedssirkel(start),
            ),
            medMaanedsnummer(start, steg),
        ),
        sjekk = Linje("$antall måneder $motsatt $svar er ${maaned(start)}", "Sjekk ved å telle tilbake."),
        avstander = listOf(steg - vei, -steg, steg + vei, steg - 2 * vei, steg + 2 * vei),
        random = random,
    )
}

private fun medMaanedsnummer(start: Int, steg: Int): Losning {
    val fra = start + 1
    val sum = fra + steg
    val nummer = (sum - 1).mod(12) + 1
    val linjer = buildList {
        val forklaring = "${maaned(start).storForbokstav()} er måned nummer $fra."
        when {
            steg > 0 -> {
                add(Linje("$fra + $steg = $sum", forklaring))
                if (sum > 12) add(Linje("$sum $MINUS 12 = $nummer", "Året har 12 måneder, så vi trekker fra 12."))
            }
            sum >= 1 -> add(Linje("$fra $MINUS ${-steg} = $sum", forklaring))
            else -> {
                add(Linje("$fra + 12 = ${fra + 12}", "$forklaring Vi legger til et helt år, 12 måneder, for å kunne trekke fra."))
                add(Linje("${fra + 12} $MINUS ${-steg} = $nummer"))
            }
        }
        add(Linje("Måned nummer $nummer er ${maaned(nummer - 1)}"))
    }
    return Losning(
        navn = "Regn med månedsnummer",
        hint1 = "Hvilket nummer har ${maaned(start)} i året?",
        hint2 = "${maaned(start).storForbokstav()} er måned nummer $fra.",
        linjer = linjer,
    )
}

/** [avstander] er mulige gale alternativer, regnet i måneder fra [start]. Tre av dem trekkes, så eleven ikke kan se mønsteret i alternativene. */
private fun maanedsoppgave(
    type: String,
    nivaa: Nivaa,
    sporsmal: String,
    start: Int,
    steg: Int,
    losninger: List<Losning>,
    sjekk: Linje?,
    avstander: List<Int>,
    random: Random,
): Oppgave {
    val svar = maaned(start + steg)
    val gale = avstander.distinctBy { maaned(start + it) }
        .filter { it.mod(12) != 0 && maaned(start + it) != svar }
        .shuffled(random)
        .take(3)
    return Oppgave(
        type = type,
        nivaa = nivaa,
        sporsmal = sporsmal,
        svar = svar,
        form = Svarform.Valg((gale.map { maaned(start + it) } + svar).shuffled(random)),
        losning = losninger.first(),
        andreMaater = losninger.drop(1),
        sjekk = sjekk,
        kjenteFeil = gale.map { KjentFeil(maaned(start + it), galMaaned(start, steg, it)) },
    )
}

private fun galMaaned(start: Int, steg: Int, valgt: Int): String {
    val riktigRetning = if (steg > 0) "etter" else "før"
    val valgtRetning = if (valgt > 0) "etter" else "før"
    val fakta = "${maaned(start + valgt).storForbokstav()} er ${antallMaaneder(abs(valgt))} $valgtRetning ${maaned(start)}."
    val rad = when {
        steg * valgt < 0 -> "«${riktigRetning.storForbokstav()}» betyr at du skal ${if (steg > 0) "framover" else "bakover"}."
        abs(valgt) == abs(steg) - 1 -> "Det ser ut som du telte med ${maaned(start)}. Begynn å telle på måneden rett $riktigRetning."
        abs(valgt) > abs(steg) -> "Du gikk for langt. Det skal være ${antallMaaneder(abs(steg))}."
        else -> "Det skal være ${antallMaaneder(abs(steg))}."
    }
    return "$fakta $rad"
}
