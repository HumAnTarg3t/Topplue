package no.topplue.oppgaver

import kotlin.random.Random

internal val engelsk: Map<Nivaa, List<Oppgavelager>> = mapOf(
    Nivaa.EN to listOf(::oversettTilEngelsk, ::oversettTilNorsk),
    Nivaa.TO to listOf(::engelskStaving, ::engelskFlertall, ::aEllerAn),
    Nivaa.TRE to listOf(::engelskUregelrett, ::engelskFortid, ::falskeVenner),
)

private const val HULL = "___"
private val TALLORD = listOf("null", "én", "to", "tre", "fire", "fem", "seks", "sju", "åtte", "ni", "ti", "elleve", "tolv")

/** En oppgave der eleven skriver ett engelsk ord. */
private fun skriveoppgave(
    type: String,
    nivaa: Nivaa,
    instruks: String,
    sporsmal: String,
    svar: String,
    kjenteFeil: List<KjentFeil>,
    losning: Losning,
    /** Det engelske ordet oppgaven handler om. */
    ord: String,
    ogsaaRiktig: List<String> = emptyList(),
    /** Resten av det som er på engelsk, så skjermleseren uttaler det riktig. */
    engelsk: List<String> = emptyList(),
) = Oppgave(
    type = type,
    nivaa = nivaa,
    sporsmal = sporsmal,
    svar = svar,
    form = Svarform.Tekst(ogsaaRiktig),
    losning = losning,
    andreMaater = emptyList(),
    sjekk = null,
    kjenteFeil = kjenteFeil.filter { it.svar != svar && it.svar !in ogsaaRiktig }.distinctBy { it.svar },
    instruks = instruks,
    oppslag = wiktionary(ord),
    engelsk = paaEngelsk(engelsk + ogsaaRiktig + svar + ord),
)

private fun paaEngelsk(tekster: List<String>) = tekster.map { it.lowercase() }.toSet()

/** Det norske ordet, hvis det kan skrives med de engelske bokstavene. */
private fun norskOrd(norsk: String) = listOf(norsk).filter { ord -> ord.all { it in 'a'..'z' } }.map { KjentFeil(it, "Det er det norske ordet.") }

/** Hvor mye av ordet hint 2 viser: omtrent halvparten, men aldri mer enn at det er noe igjen å finne ut. */
private fun starten(ord: String) = ord.take((ord.length / 2).coerceAtLeast(1))

private fun antallBokstaver(ord: String) = "${TALLORD[ord.length]} bokstaver"

// Oversette

private fun oversettTilEngelsk(random: Random): Oppgave {
    val (_, norsk, godkjente, setning) = ENGELSKE_ORD.random(random)
    val riktige = godkjente.split("/")
    val svar = riktige.first()
    return skriveoppgave(
        "oversettTilEngelsk", Nivaa.EN, "Skriv ordet på engelsk", norsk, svar, norskOrd(norsk),
        Losning(
            navn = "Finn ordet i en setning",
            hint1 = "Hvilket ord mangler i «$setning»?",
            hint2 = "Ordet begynner på «${starten(svar)}» og har ${antallBokstaver(svar)}.",
            linjer = listOf(Linje("$norsk → ${riktige.joinToString(" eller ")}", "«${setning.replace(HULL, svar)}»")),
        ),
        ord = svar,
        ogsaaRiktig = riktige.drop(1),
        engelsk = listOf(setning, setning.replace(HULL, svar)),
    )
}

private fun oversettTilNorsk(random: Random): Oppgave {
    val (tema, norsk, godkjente, setning) = ENGELSKE_ORD.random(random)
    val ord = godkjente.substringBefore("/")
    val andre = ENGELSKE_ORD.filter { it[0] == tema && it[1] != norsk }.shuffled(random).take(3)
    val gale = andre.map { (_, galt, engelsk) -> KjentFeil(galt, "«${storForbokstav(galt)}» heter «${engelsk.substringBefore("/")}» på engelsk.") }
    return ordvalg(
        "oversettTilNorsk", Nivaa.EN, "Hva betyr ordet?", ord, norsk, gale,
        Losning(
            navn = "Se på setningen rundt",
            hint1 = "Hva kan ordet bety i «${setning.replace(HULL, ord)}»?",
            hint2 = "Vi kan stryke ett av svarene. ${gale.first().forklaring}",
            linjer = listOf(Linje("$ord → $norsk", "«${setning.replace(HULL, ord)}»")),
        ),
        random,
        oppslag = wiktionary(ord),
    ).copy(engelsk = paaEngelsk(andre.map { it[2].substringBefore("/") } + ord + setning.replace(HULL, ord)))
}

// Staving

private fun engelskStaving(random: Random): Oppgave {
    val (norsk, svar, setning, huskeregel) = STAVEORD.random(random)
    return skriveoppgave(
        "engelskStaving", Nivaa.TO, "Skriv på engelsk. Ordet begynner på «${svar.first()}» og har ${antallBokstaver(svar)}.", norsk, svar, norskOrd(norsk),
        Losning(
            navn = "Se for deg ordet i en setning",
            hint1 = "Hvilket ord mangler i «$setning»?",
            hint2 = "Ordet begynner på «${starten(svar)}». Tenk på bokstaver som vi ikke hører.",
            linjer = listOf(Linje("$norsk → $svar", huskeregel)),
        ),
        ord = svar,
        engelsk = listOf(setning),
    )
}

// Flertall

/** Hvordan ordet skrives i flertall, spørsmålet som leder dit, og regelen. */
internal class Flertallsregel(val flertall: String, val hint: String, val regel: String)

private val O_ORD = setOf("potato", "tomato", "hero")

internal fun flertallsregel(ord: String): Flertallsregel {
    val siste = ord.last()
    val nestSiste = ord[ord.length - 2]
    return when {
        ord.endsWith("f") || ord.endsWith("fe") -> Flertallsregel(
            ord.removeSuffix("e").dropLast(1) + "ves", "Noen få ord på f og fe bytter ut f-en med en annen bokstav i flertall.", "I dette ordet blir f til v, og det slutter på «ves».",
        )
        siste == 'y' && nestSiste !in "aeiou" -> Flertallsregel(
            ord.dropLast(1) + "ies", "Det står en konsonant, «$nestSiste», foran y-en. Da endrer y-en seg.", "Etter en konsonant blir y til «ies».",
        )
        siste == 'y' -> Flertallsregel(ord + "s", "Det står en vokal, «$nestSiste», foran y-en. Da endrer ikke y-en seg.", "Etter en vokal beholder vi y-en og legger til «s».")
        ord in O_ORD -> Flertallsregel(ord + "es", "De fleste ord på o får «s», men noen få får «es». Dette er ett av dem.", "«${storForbokstav(ord)}» er ett av de få ordene på o som får «es».")
        ord.endsWith("ch") || ord.endsWith("sh") || siste in "sx" -> Flertallsregel(
            ord + "es", "Ordet slutter på en s-lyd. Er det lett å si med bare en s til?", "Etter s, x, ch og sh legger vi til «es».",
        )
        else -> Flertallsregel(ord + "s", "Ordet følger hovedregelen. Hva legger vi til i de fleste ord?", "De fleste ord får bare «s».")
    }
}

private fun engelskFlertall(random: Random): Oppgave {
    val ord = REGELRETT_FLERTALL.random(random)
    val regel = flertallsregel(ord)
    val feil = listOf(
        KjentFeil(ord, ENTALL),
        KjentFeil(ord + "s", "Bare «s» er ikke nok her. ${regel.regel}"),
        KjentFeil(ord + "es", regel.regel),
        KjentFeil(ord.dropLast(1) + "ies", regel.regel),
    ).filter { it.svar != ord.dropLast(1) + "ies" || ord.endsWith("y") }
    return skriveoppgave(
        "engelskFlertall", Nivaa.TO, SKRIV_FLERTALL, "one $ord, two $HULL", regel.flertall, feil,
        Losning(
            navn = "Se på slutten av ordet",
            hint1 = "Hvilke bokstaver slutter «$ord» på?",
            hint2 = regel.hint,
            linjer = listOf(Linje("one $ord → two ${regel.flertall}", regel.regel)),
        ),
        ord = ord,
        engelsk = flertallsuttrykk(ord, regel.flertall),
    )
}

private fun flertallsuttrykk(ord: String, flertall: String) = listOf("one $ord, two $HULL", "one $ord", "two $flertall")

private const val SKRIV_FLERTALL = "Skriv ordet i flertall"
private const val ENTALL = "Det er entall. Etter «two» må ordet stå i flertall."

private fun engelskUregelrett(random: Random): Oppgave {
    val (ord, godkjente, gruppe) = UREGELRETT_FLERTALL.random(random)
    val riktige = godkjente.split("/")
    val flertall = riktige.first()
    val regelrett = flertallsregel(ord).flertall
    val (hint, regel) = when (gruppe) {
        "vokal" -> "En vokal inni ordet endrer seg." to "Vokalen inni ordet endrer seg, og ordet får ikke «s»."
        "egen" -> "Ordet får en helt egen form, uten «s» til slutt." to "Ordet har en egen form som vi må huske."
        else -> "Noen dyr, fartøy og ord på «ies» trenger ingen ending i flertall." to "Ordet er likt i entall og flertall."
    }
    return skriveoppgave(
        "engelskUregelrett", Nivaa.TRE, SKRIV_FLERTALL, "one $ord, two $HULL", flertall,
        listOf(KjentFeil(regelrett, "Dette ordet følger ikke hovedregelen. $regel"), KjentFeil(ord, ENTALL), KjentFeil(flertall + "s", "Ordet står alt i flertall, så det skal ikke ha «s» i tillegg.")),
        Losning(
            navn = "Finn ut hva slags unntak det er",
            hint1 = "Får ordet ny vokal, helt egen form eller ingen endring?",
            hint2 = hint,
            linjer = listOf(Linje("one $ord → two $flertall", regel)),
        ),
        ord = ord,
        ogsaaRiktig = riktige.drop(1),
        engelsk = flertallsuttrykk(ord, flertall),
    )
}

// A eller an

private fun aEllerAn(random: Random): Oppgave {
    val svar = if (random.nextBoolean()) "an" else "a"
    val (ord, lyd) = A_ELLER_AN.filter { (it[1] == "vokal" || it[1] == "stum h") == (svar == "an") }.random(random)
    val lyden = when (lyd) {
        "vokal" -> "Ordet begynner med en vokallyd."
        "stum h" -> "H-en er stum, så det første vi hører, er en vokallyd."
        "j-lyd" -> "Vi hører en j-lyd først, som i «you». Det er en konsonantlyd."
        "w-lyd" -> "«One» uttales med w-lyd først, som i «won». Det er en konsonantlyd."
        else -> "Ordet begynner med en konsonantlyd."
    }
    val regel = if (svar == "an") "Foran en vokallyd skriver vi «an»." else "Foran en konsonantlyd skriver vi «a»."
    return ordvalg(
        "aEllerAn", Nivaa.TO, "Hva skal stå foran ordet?", "$HULL $ord", svar,
        listOf(KjentFeil(if (svar == "an") "a" else "an", "$lyden $regel")),
        Losning(
            navn = "Hør på den første lyden",
            hint1 = "Hvilken lyd hører du først når du sier «$ord»?",
            hint2 = "Det er lyden som teller, ikke bokstaven. Er den første lyden en vokal eller en konsonant?",
            linjer = listOf(Linje("$svar $ord", "$lyden $regel")),
        ),
        random,
        oppslag = wiktionary(ord.substringBefore(' ')),
    ).copy(engelsk = paaEngelsk(listOf(ord, "$HULL $ord", "$svar $ord", "a", "an", "you", "one", "won")))
}

// Verb i fortid

private fun engelskFortid(random: Random): Oppgave {
    val (verb, fortid, etterHave, norsk, setning) = UREGELRETTE_VERB.random(random)
    val medEd = verb + if (verb.endsWith("e")) "d" else "ed"
    return skriveoppgave(
        "engelskFortid", Nivaa.TRE, "Skriv «$verb» i fortid", setning, fortid,
        listOf(
            KjentFeil(medEd, "«${storForbokstav(verb)}» er uregelrett, så vi kan ikke bare legge til «ed»."),
            KjentFeil(verb, "Det er nåtid. Setningen handler om noe som har skjedd."),
            KjentFeil(etterHave, "Den formen bruker vi etter «have». Her står det ikke noe «have»."),
        ),
        Losning(
            navn = "Husk de tre formene",
            hint1 = "Hva heter de tre formene av «$verb», det vil si «å $norsk»?",
            hint2 = if (etterHave == fortid) "De to siste formene er like. Hvilket ord mangler i «I have $HULL»?" else "De tre formene er «$verb, $HULL, $etterHave».",
            linjer = listOf(Linje("$verb, $fortid, $etterHave", "«${setning.replace(HULL, fortid)}»")),
        ),
        ord = verb,
        engelsk = listOf(setning, setning.replace(HULL, fortid), "$verb, $fortid, $etterHave", "$verb, $HULL, $etterHave", "I have $HULL", etterHave),
    )
}

// Ord som ligner på norske ord

private fun falskeVenner(random: Random): Oppgave {
    val (ord, betyr, ligner, lignerPaaEngelsk, setning) = FALSKE_VENNER.random(random)
    val andre = FALSKE_VENNER.filter { it[0] != ord && it[1] != ligner && it[2] != betyr && it[2] != ligner }.shuffled(random).take(2)
    return ordvalg(
        "falskeVenner", Nivaa.TRE, "Hva betyr ordet?", ord, betyr,
        listOf(KjentFeil(ligner, "Ordet ligner, men det norske «$ligner» heter «$lignerPaaEngelsk» på engelsk.")) +
            andre.map { KjentFeil(it[1], "«${storForbokstav(it[1])}» heter «${it[0]}» på engelsk.") },
        Losning(
            navn = "Stol på setningen, ikke på utseendet",
            hint1 = "Hva må ordet bety i «$setning»?",
            hint2 = "Ordet ligner på det norske «$ligner», men betyr noe annet.",
            linjer = listOf(Linje("$ord → $betyr", "«$setning»")),
        ),
        random,
        oppslag = wiktionary(ord),
    ).copy(engelsk = paaEngelsk(andre.map { it[0] } + ord + lignerPaaEngelsk + setning))
}

/**
 * Hva som skiller [skrevet] fra [ord] når bare én bokstav er feil, eller når bokstavene står i feil rekkefølge.
 * Null når det er mer enn det, for da skal appen ikke gjette på årsaken.
 */
internal fun stavefeil(skrevet: String, ord: String): String? {
    val likt = skrevet.commonPrefixWith(ord).length
    val restSkrevet = skrevet.drop(likt)
    val rest = ord.drop(likt)
    return when {
        skrevet == ord -> null
        rest.drop(1) == restSkrevet && likt > 0 && rest[0] == ord[likt - 1] -> "Nesten. I «$ord» skal «${rest[0]}» stå to ganger etter hverandre."
        rest.drop(1) == restSkrevet -> "Nesten. Det mangler en «${rest[0]}» i «$ord»."
        restSkrevet.drop(1) == rest -> "Nesten. Du har én «${restSkrevet[0]}» for mye."
        rest.drop(1) == restSkrevet.drop(1) ->
            if (likt == 0) "Nesten. Ordet begynner på «${rest[0]}», ikke «${restSkrevet[0]}»." else "Nesten. Etter «${ord.take(likt)}» kommer «${rest[0]}», ikke «${restSkrevet[0]}»."
        rest.length > 1 && restSkrevet == "${rest[1]}${rest[0]}${rest.drop(2)}" -> "Nesten. «${rest.take(2)}» har byttet plass og blitt «${restSkrevet.take(2)}»."
        skrevet.toList().sorted() == ord.toList().sorted() -> "Du har alle de riktige bokstavene, men ikke i riktig rekkefølge."
        else -> null
    }
}
