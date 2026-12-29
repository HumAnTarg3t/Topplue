package no.topplue.oppgaver

import kotlin.random.Random

internal val ordlogikk: Map<Nivaa, List<Oppgavelager>> = mapOf(
    Nivaa.EN to listOf(::passerIkke, ::fellesNavn),
    Nivaa.TO to listOf(::motsattOrd, ::nestenSamme),
    Nivaa.TRE to listOf(::ordpar, ::beggePlasser),
)

// Nivå 1: grupper

private class Gruppe(rad: List<String>) {
    val navn = rad[0]
    val enAvDem = rad[1]
    val flere = rad[2]
    val ord = rad[3].split(SKILLETEGN)
    val slekt = rad[4]
}

private val grupper = GRUPPER.map(::Gruppe)

private fun passerIkke(random: Random): Oppgave {
    val (navn, svar, hvorfor) = UTENFOR.random(random)
    val gruppe = grupper.single { it.navn == navn }
    val tre = gruppe.ord.shuffled(random).take(3)
    return ordvalg(
        "passerIkke", Nivaa.EN, "Tre av ordene hører sammen", "Hvilket ord passer ikke sammen med de andre?", svar,
        tre.map { KjentFeil(it, "${storForbokstav(it)} er ${gruppe.enAvDem}, og det er to av de andre ordene også.") },
        Losning(
            navn = "Finn det som er felles",
            hint1 = "Hva har tre av ordene til felles?",
            hint2 = "Tre av dem er ${gruppe.flere}. Hvilket er det ikke?",
            linjer = listOf(Linje("${storForbokstav(ramseOpp(tre))} er ${gruppe.flere}"), Linje("${storForbokstav(svar)} er det ikke", hvorfor)),
        ),
        random,
        oppslag = bokmaalsordboka(svar),
    )
}

/** Gull og sølv er også farger, og plomme og pære er også trær. */
private val KAN_FORVEKSLES = setOf(setOf("metall", "farge"), setOf("frukt", "tre"))

private fun fellesNavn(random: Random): Oppgave {
    val gruppe = grupper.random(random)
    val tre = gruppe.ord.shuffled(random).take(3)
    val (nare, fjerne) = grupper.filter { it != gruppe && setOf(it.navn, gruppe.navn) !in KAN_FORVEKSLES }.shuffled(random).partition { it.slekt == gruppe.slekt }
    val andre = nare.take(2) + fjerne.take(3 - minOf(nare.size, 2))
    return ordvalg(
        "fellesNavn", Nivaa.EN, "Hvilket ord passer på alle?", ramseOpp(tre), gruppe.navn,
        andre.map {
            KjentFeil(it.navn, "${storForbokstav(it.flere)} er for eksempel ${ramseOpp(it.ord.shuffled(random).take(2))}. ${storForbokstav(tre[0])} hører ikke hjemme der.")
        },
        Losning(
            navn = "Finn det som er felles",
            hint1 = "Hva har ordene til felles?",
            hint2 = "Begynn med «${tre[0]}». Hvilke av svarene passer på det? Prøv dem så på «${tre[1]}» og «${tre[2]}».",
            linjer = listOf(Linje("${storForbokstav(ramseOpp(tre))} er ${gruppe.flere}")),
        ),
        random,
        oppslag = bokmaalsordboka(gruppe.navn),
    )
}

// Nivå 2: betydninger

private class Treklover(rad: List<String>) {
    val klasse = rad[0]
    val temaer = rad[1].split(SKILLETEGN)
    val ord = rad[2]
    val nestenSamme = rad[3]
    val motsatt = rad[4]

    /** To andre i samme ordklasse, som ikke handler om noe av det samme. */
    fun toAndre(random: Random): List<Treklover> =
        ordtreklover.filter { it.klasse == klasse && it.temaer.none(temaer::contains) }.shuffled(random).take(2)
}

private val ordtreklover = ORDTREKLOVER.map(::Treklover)

private fun motsattOrd(random: Random): Oppgave {
    val rad = ordtreklover.random(random)
    val (ord, likt) = listOf(rad.ord, rad.nestenSamme).shuffled(random)
    return ordvalg(
        "motsattOrd", Nivaa.TO, "Hva er det motsatte?", ord, rad.motsatt,
        listOf(KjentFeil(likt, "«${storForbokstav(likt)}» betyr nesten det samme som «$ord». Du skulle finne det motsatte.")) +
            rad.toAndre(random).map { KjentFeil(it.motsatt, "«${storForbokstav(it.motsatt)}» er det motsatte av «${it.ord}».") },
        Losning(
            navn = "Snu betydningen",
            hint1 = "Hva betyr «$ord»?",
            hint2 = "Ett av svarene betyr nesten det samme som «$ord». Stryk det først, for du skal ha det helt omvendte.",
            linjer = listOf(Linje("$ord og ${rad.motsatt} er motsetninger"), Linje("$ord og $likt betyr nesten det samme")),
        ),
        random,
        oppslag = bokmaalsordboka(ord),
    )
}

private fun nestenSamme(random: Random): Oppgave {
    val rad = ordtreklover.random(random)
    val snudd = random.nextBoolean()
    fun Treklover.par() = if (snudd) nestenSamme to ord else ord to nestenSamme
    val (ord, svar) = rad.par()
    return ordvalg(
        "nestenSamme", Nivaa.TO, "Hvilket ord betyr nesten det samme?", ord, svar,
        listOf(KjentFeil(rad.motsatt, "«${storForbokstav(rad.motsatt)}» er det motsatte av «$ord».")) +
            rad.toAndre(random).map { it.par() }.map { (likt, galt) -> KjentFeil(galt, "«${storForbokstav(galt)}» betyr nesten det samme som «$likt».") },
        Losning(
            navn = "Bytt ut ordet",
            hint1 = "Hva betyr «$ord»?",
            hint2 = "Ett av svarene er det motsatte av «$ord». Stryk det først. Lag så en setning med «$ord», og prøv å bytte det ut med de andre.",
            linjer = listOf(Linje("$ord og $svar betyr nesten det samme"), Linje("$ord og ${rad.motsatt} er motsetninger")),
        ),
        random,
        oppslag = bokmaalsordboka(ord),
    )
}

// Nivå 3: ordpar og sammensatte ord

private class Ordpar(rad: List<String>) {
    val slag = rad[0]
    val forste = rad[1]
    val andre = rad[2]
    val setning = rad[3]
    val lurer = KjentFeil(rad[4], rad[5])
    val ikke = rad.getOrNull(6)?.removePrefix("ikke ")?.split(SKILLETEGN).orEmpty()
}

private val ordparene = ORDPAR.map(::Ordpar)

private fun ordpar(random: Random): Oppgave {
    val par = ordparene.random(random)
    val like = ordparene.filter { it.slag == par.slag && it != par }.shuffled(random)
    val eksempel = like.first()
    val gale = like.drop(1).filter { it.andre !in par.ikke }.take(2)
    return ordvalg(
        "ordpar", Nivaa.TRE, "Hvilket ord mangler?", "${storForbokstav(eksempel.forste)} er til ${eksempel.andre} som ${par.forste} er til ___.", par.andre,
        gale.map { KjentFeil(it.andre, "«${storForbokstav(it.andre)}» hører sammen med «${it.forste}». ${it.setning}") } + par.lurer,
        Losning(
            navn = "Si sammenhengen som en setning",
            hint1 = "Hvordan hører «${eksempel.forste}» og «${eksempel.andre}» sammen?",
            hint2 = "${eksempel.setning} Lag den samme setningen om «${par.forste}».",
            linjer = listOf(Linje("${eksempel.forste} → ${eksempel.andre}", eksempel.setning), Linje("${par.forste} → ${par.andre}", par.setning)),
        ),
        random,
        oppslag = bokmaalsordboka(par.andre),
    )
}

private fun beggePlasser(random: Random): Oppgave {
    val (foran, svar, bak, passerForst, passerSist) = BEGGE_PLASSER.random(random)
    fun galt(ord: String, finnes: String, finnesIkke: String) = KjentFeil(ord, "«${storForbokstav(finnes)}» er et ord, men «$finnesIkke» står ikke i ordboka.")
    return ordvalg(
        "beggePlasser", Nivaa.TRE, "Hvilket ord passer på begge plassene?", "${foran}___ og ___$bak", svar,
        passerForst.split(SKILLETEGN).map { galt(it, foran + it, it + bak) } + passerSist.split(SKILLETEGN).map { galt(it, it + bak, foran + it) },
        Losning(
            navn = "Prøv én plass om gangen",
            hint1 = "Hvilke av ordene kan stå bak «$foran»?",
            hint2 = "Prøv hvert svar bak «$foran» først. Ta med deg dem som ble et ord, og prøv dem foran «$bak».",
            linjer = listOf(Linje("$foran + $svar → $foran$svar"), Linje("$svar + $bak → $svar$bak")),
        ),
        random,
        oppslag = bokmaalsordboka(svar),
    )
}
