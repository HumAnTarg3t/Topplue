package no.topplue.oppgaver

import kotlin.math.abs
import kotlin.random.Random

const val ALFABETET = "ABCDEFGHIJKLMNOPQRSTUVWXYZÆØÅ"

internal val alfabet: Map<Nivaa, List<Oppgavelager>> = mapOf(
    Nivaa.EN to listOf(::bokstavEtter, ::bokstavFoer),
    Nivaa.TO to listOf(::bokstavFlereFram, ::sorterTreOrd),
    Nivaa.TRE to listOf(::bokstavFlereTilbake, ::sorterMedNorskeBokstaver),
)

// Alle ordene er kontrollert mot Bokmålsordboka i Norsk ordbank (utgaven fra 15.09.2026).

internal val VANLIGE_ORD: List<String> = (
    "ball bil blomst bok brød buss dag dør elg eple fisk fjell fugl gutt hest hund hus is jakke jente katt klokke " +
        "konge lampe leke melk mus nese ost penn radio ring saft sol stol sykkel tann tog tre ulv vann vei vind vinter"
    ).split(" ")

/** Ord som starter på en av de siste bokstavene i alfabetet. */
internal val ORD_SIST_I_ALFABETET: List<String> =
    "ulv vann vinter yoga ære ærlig øks øre øye ånd åker åpen".split(" ")

/** Ord med samme forbokstav, der æ, ø eller å avgjør rekkefølgen. */
internal val ORD_MED_SAMME_START: List<List<String>> = listOf(
    "bad bær bør båt", "far fæl før får", "lam lær løk lås", "tak tær tøy tåke", "hav hær høst hånd",
    "sand sær søt sår", "nabo nær nød nål", "dag døgn dør dåp", "var vers vær vår", "gate gull gøy gås",
    "mat mur mør mål", "rad ris rød råd", "park post prøve påske",
).map { it.split(" ") }

private fun bokstavEtter(random: Random) = bokstavoppgave("bokstavEtter", Nivaa.EN, random.nextInt(0, 28), 1, random)

private fun bokstavFoer(random: Random) = bokstavoppgave("bokstavFoer", Nivaa.EN, random.nextInt(1, 29), -1, random)

private fun bokstavFlereFram(random: Random): Oppgave {
    val steg = random.nextInt(2, 6)
    return bokstavoppgave("bokstavFlereFram", Nivaa.TO, random.nextInt(0, 29 - steg), steg, random)
}

private fun bokstavFlereTilbake(random: Random): Oppgave {
    val steg = random.nextInt(2, 6)
    return bokstavoppgave("bokstavFlereTilbake", Nivaa.TRE, random.nextInt(steg, 29), -steg, random)
}

private fun plasser(antall: Int) = if (antall == 1) "1 plass" else "$antall plasser"

private fun bokstavoppgave(type: String, nivaa: Nivaa, start: Int, steg: Int, random: Random): Oppgave {
    val antall = abs(steg)
    val vei = if (steg > 0) 1 else -1
    val retning = if (steg > 0) "etter" else "før"
    val fra = ALFABETET[start]
    val svar = ALFABETET[start + steg]

    val losning = if (antall == 1) {
        val utsnitt = (start - 2..start + 2).filter { it in ALFABETET.indices }
            .joinToString(SKILLETEGN) { if (it == start + steg) "___" else ALFABETET[it].toString() }
        Losning(
            navn = "Si alfabetet i rekkefølge",
            hint1 = "Kan du si alfabetet fram til $fra?",
            hint2 = "Hva mangler her: $utsnitt?",
            linjer = listOf(
                if (steg > 0) Linje("$fra → $svar", "$svar kommer rett etter $fra.") else Linje("$svar → $fra", "$svar kommer rett før $fra."),
            ),
        )
    } else {
        val utsnitt = (minOf(start, start + steg) - 1..maxOf(start, start + steg) + 1).filter { it in ALFABETET.indices }
        Losning(
            navn = "Tell én bokstav om gangen",
            hint1 = "Hvilken bokstav kommer rett $retning $fra?",
            hint2 = "${ALFABETET[start + vei]} er 1 plass $retning $fra. Fortsett ${if (steg > 0) "framover" else "bakover"} til du har telt $antall.",
            linjer = List(antall) { nr ->
                Linje("${ALFABETET[start + nr * vei]} → ${ALFABETET[start + (nr + 1) * vei]}", "${plasser(nr + 1)} $retning $fra.")
            },
            figur = Figur.Alfabetutsnitt(ALFABETET.slice(utsnitt), fra),
        )
    }

    val gale = (listOf(steg - vei, -steg, steg + vei) + listOf(steg + 2, steg - 2, steg + 3, steg - 3, steg + 4, steg - 4))
        .distinct()
        .filter { it != 0 && it != steg && start + it in ALFABETET.indices }
        .take(5)
        .shuffled(random)
        .take(3)
    return Oppgave(
        type = type,
        nivaa = nivaa,
        sporsmal = if (antall == 1) "Hvilken bokstav kommer rett $retning $fra?" else "Hvilken bokstav kommer $antall plasser $retning $fra?",
        svar = svar.toString(),
        form = Svarform.Valg((gale + steg).map { ALFABETET[start + it].toString() }.shuffled(random)),
        losning = losning,
        andreMaater = emptyList(),
        sjekk = if (antall == 1) null else Linje("$antall plasser ${if (steg > 0) "før" else "etter"} $svar er $fra", "Sjekk ved å telle tilbake."),
        kjenteFeil = gale.map { KjentFeil(ALFABETET[start + it].toString(), galBokstav(start, steg, it)) },
    )
}

private fun galBokstav(start: Int, steg: Int, valgt: Int): String {
    val fra = ALFABETET[start]
    val riktigRetning = if (steg > 0) "etter" else "før"
    val fakta = "${ALFABETET[start + valgt]} er ${plasser(abs(valgt))} ${if (valgt > 0) "etter" else "før"} $fra."
    val rad = when {
        // Æ, Ø og Å er de tre siste. Her er det rekkefølgen som er vanskelig, ikke tellingen.
        start + steg >= 26 && start + valgt >= 26 -> "Husk at alfabetet slutter på Æ, Ø, Å."
        steg * valgt < 0 -> "«${if (steg > 0) "Etter" else "Før"}» betyr at du skal ${if (steg > 0) "framover" else "bakover"}."
        abs(valgt) == abs(steg) - 1 -> "Det ser ut som du telte med $fra. Begynn å telle på bokstaven rett $riktigRetning."
        abs(valgt) > abs(steg) -> "Du gikk for langt. Det skal være ${plasser(abs(steg))}."
        else -> "Det skal være ${plasser(abs(steg))}."
    }
    return "$fakta $rad"
}

// Sortering

private val alfabetisk: Comparator<String> = Comparator { a, b ->
    val i = foersteUlike(a, b)
    if (i < minOf(a.length, b.length)) plass(a[i]).compareTo(plass(b[i])) else a.length.compareTo(b.length)
}

private fun plass(bokstav: Char) = ALFABETET.indexOf(bokstav.uppercaseChar())

private fun foersteUlike(a: String, b: String): Int = a.zip(b).takeWhile { (x, y) -> x == y }.size

private fun sorterTreOrd(random: Random): Oppgave {
    // To av ordene har samme forbokstav, slik at eleven må se på neste bokstav.
    val par = VANLIGE_ORD.groupBy { it.first() }.values.filter { it.size > 1 }.random(random).shuffled(random).take(2)
    val tredje = VANLIGE_ORD.filter { it.first() != par[0].first() }.random(random)
    return sortering("sorterTreOrd", Nivaa.TO, par + tredje, random)
}

private fun sorterMedNorskeBokstaver(random: Random): Oppgave {
    val ord = if (random.nextBoolean()) {
        ORD_MED_SAMME_START.random(random)
    } else {
        val norske = listOf('æ', 'ø', 'å').map { bokstav -> ORD_SIST_I_ALFABETET.filter { it.first() == bokstav }.random(random) }
        norske + ORD_SIST_I_ALFABETET.filter { it.first() !in "æøå" }.random(random)
    }
    return sortering("sorterMedNorskeBokstaver", Nivaa.TRE, ord, random)
}

private fun sortering(type: String, nivaa: Nivaa, ord: List<String>, random: Random): Oppgave {
    val riktig = ord.sortedWith(alfabetisk)
    val stokket = generateSequence { ord.shuffled(random) }.first { it != riktig }
    val likStart = riktig.map { it.first() }.toSet().size == 1
    val harNorske = ord.any { o -> o.any { it in "æøå" } }
    val losning = Losning(
        navn = "Sammenlign bokstav for bokstav",
        hint1 = if (likStart) "Alle ordene begynner på samme bokstav. Hvilken bokstav må du se på da?" else "Hvilken forbokstav kommer først i alfabetet?",
        hint2 = "«${riktig.first()}» kommer først." + if (harNorske) " Husk at alfabetet slutter på æ, ø, å." else "",
        linjer = begrunnelser(riktig),
    )
    return Oppgave(
        type = type,
        nivaa = nivaa,
        sporsmal = "Sett ordene i alfabetisk rekkefølge",
        svar = riktig.joinToString(SKILLETEGN),
        form = Svarform.Rekkefolge(stokket),
        losning = losning,
        andreMaater = emptyList(),
        sjekk = null,
        kjenteFeil = permutasjoner(riktig).filter { it != riktig }.map { KjentFeil(it.joinToString(SKILLETEGN), foersteFeil(it)) },
    )
}

private const val SLUTTEN = " Alfabetet slutter på æ, ø, å."

/** Påminnelsen om slutten av alfabetet står bare på den siste linja som trenger den. */
private fun begrunnelser(riktig: List<String>): List<Linje> {
    val linjer = riktig.zipWithNext { a, b -> Linje("$a → $b", hvorforFoer(a, b)) }
    val siste = linjer.indexOfLast { it.forklaring.orEmpty().endsWith(SLUTTEN) }
    return linjer.mapIndexed { nr, linje -> if (nr == siste) linje else linje.copy(forklaring = linje.forklaring?.removeSuffix(SLUTTEN)) }
}

private fun hvorforFoer(a: String, b: String): String {
    val i = foersteUlike(a, b)
    if (i == minOf(a.length, b.length)) return "Ordene er like så langt «$a» rekker. Da kommer det korteste ordet først."
    val slutt = if (plass(b[i]) >= 26) SLUTTEN else ""
    return if (i == 0) {
        "${a[i].uppercaseChar()} kommer før ${b[i].uppercaseChar()} i alfabetet.$slutt"
    } else {
        "Begge begynner på «${a.take(i)}», så vi ser på neste bokstav: ${a[i]} kommer før ${b[i]}.$slutt"
    }
}

/** Finner det første nabosparet som står feil. Det er alltid sant, så her trenger vi ikke gjette. */
private fun foersteFeil(gitt: List<String>): String {
    val (a, b) = gitt.zipWithNext().first { (a, b) -> alfabetisk.compare(a, b) > 0 }
    return "«$b» skal stå før «$a». ${hvorforFoer(b, a)}"
}

private fun <T> permutasjoner(liste: List<T>): List<List<T>> =
    if (liste.size <= 1) listOf(liste) else liste.flatMap { foerste -> permutasjoner(liste - foerste).map { listOf(foerste) + it } }
