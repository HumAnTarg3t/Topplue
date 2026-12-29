package no.topplue.oppgaver

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.MonthDay
import kotlin.math.abs
import kotlin.random.Random

/** 1. påskedag i årene som brukes i kalenderen. De andre bevegelige dagene regnes ut fra den. */
internal val PAASKEDAG: Map<Int, LocalDate> = listOf(
    "2024-03-31", "2025-04-20", "2026-04-05", "2027-03-28", "2028-04-16", "2029-04-01",
    "2030-04-21", "2031-04-13", "2032-03-28", "2033-04-17", "2034-04-09", "2035-03-25",
).map(LocalDate::parse).associateBy { it.year }

private sealed interface Merkedag {
    val navn: String
    fun dato(aar: Int): LocalDate
}

private class Fast(override val navn: String, val maaned: Int, val dag: Int, val hvorfor: String) : Merkedag {
    override fun dato(aar: Int): LocalDate = MonthDay.of(maaned, dag).atYear(aar)
    val datoen: String get() = dato(2025).kort()
}

/** Følger påsken. [etterPaaske] er dager etter 1. påskedag. */
private class Bevegelig(override val navn: String, val etterPaaske: Int, val rod: Boolean = true) : Merkedag {
    override fun dato(aar: Int): LocalDate = PAASKEDAG.getValue(aar).plusDays(etterPaaske.toLong())
    val ukedag: DayOfWeek get() = DayOfWeek.SUNDAY.plus(etterPaaske.toLong())
    val hoytid: String get() = if (etterPaaske < 10) "påsken" else "pinsen"
}

/** Den eneste dagen med stor forbokstav, fordi Kristi er et navn. */
internal const val HIMMELFART = "Kristi himmelfartsdag"
private const val HOYTIDSDAG = "og den er en offentlig høytidsdag."

private val NYTTAARSDAG = Fast("nyttårsdag", 1, 1, "Den er 1. januar, og den er en helligdag.")
private val JULEDAG = Fast("1. juledag", 12, 25, "Den er 25. desember, og den er en helligdag.")
private val ANDRE_JULEDAG = Fast("2. juledag", 12, 26, "Den er 26. desember, og den er en helligdag.")

/** De røde dagene som har samme dato hvert år. */
private val FASTE = listOf(
    NYTTAARSDAG, Fast("1. mai", 5, 1, "Det er arbeidernes dag, $HOYTIDSDAG"), Fast("17. mai", 5, 17, "Det er grunnlovsdagen, $HOYTIDSDAG"), JULEDAG, ANDRE_JULEDAG,
)

/** Dagene som følger påsken, i rekkefølge. */
private val BEVEGELIGE = listOf(
    Bevegelig("skjærtorsdag", -3), Bevegelig("langfredag", -2), Bevegelig("påskeaften", -1, rod = false), Bevegelig("1. påskedag", 0), Bevegelig("2. påskedag", 1),
    Bevegelig(HIMMELFART, 39), Bevegelig("pinseaften", 48, rod = false), Bevegelig("1. pinsedag", 49), Bevegelig("2. pinsedag", 50),
)

private val RODE: List<Merkedag> = FASTE + BEVEGELIGE.filter { it.rod }

/** Om dagen er rød i en norsk kalender. Det er søndagene, helligdagene og de to høytidsdagene i mai. */
internal val LocalDate.erRod: Boolean get() = dayOfWeek == DayOfWeek.SUNDAY || RODE.any { it.dato(year) == this }

private const val BARE_SONDAG = "bare rød når den er på en søndag."

/** Dager mange kjenner, men som ikke er røde av seg selv. */
private val IKKE_RODE = mapOf(
    "lille julaften" to "Lille julaften er 23. desember. Den er $BARE_SONDAG",
    "julaften" to "Julaften er 24. desember. Mange har fri, men den er $BARE_SONDAG",
    "nyttårsaften" to "Nyttårsaften er 31. desember. Den er $BARE_SONDAG",
    "påskeaften" to "Påskeaften er alltid en lørdag. Den er ikke rød, selv om dagene rundt er det.",
    "pinseaften" to "Pinseaften er alltid en lørdag. Den er ikke rød, men de to neste dagene er det.",
    "sankthansaften" to "Sankthansaften er 23. juni. Bålet er rødt, men dagen er $BARE_SONDAG",
    "halloween" to "Halloween er 31. oktober. Den er mest oransje, og $BARE_SONDAG",
    "kvinnedagen" to "Kvinnedagen er 8. mars. Den er $BARE_SONDAG",
    "frigjøringsdagen" to "Frigjøringsdagen er 8. mai. Da flagger vi, men det gjør ikke dagen rød.",
    "samefolkets dag" to "Samefolkets dag er 6. februar. Da flagger vi, men det gjør ikke dagen rød.",
)

// Nivå 1

internal fun rodeDager(random: Random): Oppgave = when (random.nextInt(3)) {
    0 -> hvilkenErRod(random)
    1 -> hvilkenErIkkeRod(random)
    else -> hvilkenFastDato(random)
}

private val Merkedag.hvorforRod: String
    get() = when (this) {
        is Fast -> hvorfor
        is Bevegelig -> "Den følger påsken, og den er en helligdag."
    }

private fun rodLosning(linje: Linje) = Losning(
    navn = "Helligdag eller høytidsdag",
    hint1 = "Hvilke av dagene er helligdager eller offentlige høytidsdager?",
    hint2 = "En aften er dagen før en helligdag, og den er vanligvis ikke rød. En flaggdag trenger heller ikke å være rød.",
    linjer = listOf(linje, Linje("5 + 7 = 12", "Vi har 5 røde dager med fast dato og 7 som følger påsken. I tillegg er alle søndager røde.")),
)

private fun hvilkenErRod(random: Random): Oppgave {
    val svar = RODE.random(random)
    return flervalg(
        type = "rodeDager",
        nivaa = Nivaa.EN,
        sporsmal = "Hvilken av disse dagene er rød i kalenderen hvert år?",
        svar = svar.navn,
        gale = IKKE_RODE.entries.shuffled(random).take(3).map { KjentFeil(it.key, it.value) },
        losning = rodLosning(Linje("${storForbokstav(svar.navn)} er en rød dag", svar.hvorforRod)),
        random = random,
    )
}

private fun hvilkenErIkkeRod(random: Random): Oppgave {
    val (svar, hvorfor) = IKKE_RODE.entries.random(random)
    return flervalg(
        type = "rodeDager",
        nivaa = Nivaa.EN,
        sporsmal = "Hvilken av disse dagene er vanligvis ikke rød i kalenderen?",
        svar = svar,
        gale = RODE.shuffled(random).take(3).map { KjentFeil(it.navn, "${storForbokstav(it.navn)} er en rød dag. ${it.hvorforRod}") },
        losning = rodLosning(Linje("${storForbokstav(svar)} er vanligvis ikke rød", hvorfor)),
        random = random,
    )
}

private class Datosporsmal(val navn: String, val dato: String, val hint1: String, val hint2: String, val hvorfor: String, val gale: Map<String, String>)

private val DATOSPORSMAL = listOf(
    Datosporsmal(
        "nyttårsdag", "1. januar", "Hvilken dag kommer rett før nyttårsdag?", "Nyttårsaften er den siste dagen i året. Nyttårsdag er dagen etter.", "Det er den første dagen i året.",
        mapOf("31. desember" to "Det er nyttårsaften. Nyttårsdag er dagen etter.", "2. januar" to "Det er dagen etter nyttårsdag.", "26. desember" to "Det er 2. juledag."),
    ),
    Datosporsmal(
        "arbeidernes dag", "1. mai", "Hvilken måned har to røde dager med fast dato?", "Mai har to røde dager med fast dato. Arbeidernes dag er den første av dem.", "Det er en rød dag, og mange går i tog.",
        mapOf("8. mars" to "Det er kvinnedagen.", "8. mai" to "Det er frigjøringsdagen.", "17. mai" to "Det er grunnlovsdagen. Den er også rød."),
    ),
    Datosporsmal(
        "grunnlovsdagen", "17. mai", "Hvilken dag går barnetoget?", "Grunnloven ble til på Eidsvoll våren 1814. Dagen er midt i en måned.", "Vi feirer Grunnloven fra 1814.",
        mapOf("1. mai" to "Det er arbeidernes dag. Den er også rød.", "8. mai" to "Det er frigjøringsdagen.", "7. juni" to "Det er dagen da unionen med Sverige ble oppløst, i 1905."),
    ),
    Datosporsmal(
        "1. juledag", "25. desember", "Hvilken dato er julaften?", "Julaften er 24. desember. 1. juledag er dagen etter.", "Det er dagen etter julaften.",
        mapOf("23. desember" to "Det er lille julaften.", "24. desember" to "Det er julaften. 1. juledag er dagen etter.", "26. desember" to "Det er 2. juledag."),
    ),
    Datosporsmal(
        "2. juledag", "26. desember", "Hvilken dato er julaften?", "Julaften er 24. desember. Så kommer 1. juledag, og så 2. juledag.", "Det er to dager etter julaften.",
        mapOf("24. desember" to "Det er julaften. Den kommer to dager før.", "25. desember" to "Det er 1. juledag. 2. juledag er dagen etter.", "27. desember" to "Det er dagen etter 2. juledag."),
    ),
)

private fun hvilkenFastDato(random: Random): Oppgave {
    val dag = DATOSPORSMAL.random(random)
    return flervalg(
        type = "rodeDager",
        nivaa = Nivaa.EN,
        sporsmal = "Hvilken dato er ${dag.navn}?",
        svar = dag.dato,
        gale = dag.gale.map { (dato, forklaring) -> KjentFeil(dato, forklaring) },
        losning = Losning("Samme dato hvert år", dag.hint1, dag.hint2, listOf(Linje("${storForbokstav(dag.navn)} er ${dag.dato}", dag.hvorfor))),
        random = random,
    )
}

// Nivå 2

internal fun rodeDagerFlytter(random: Random): Oppgave = when (random.nextInt(3)) {
    0 -> alltidPaaUkedag(random)
    1 -> dagenVedSiden(random)
    else -> sammeEllerUlikDato(random)
}

/** Skjærtorsdag og langfredag er ikke med, for der står ukedagen i navnet. */
private fun alltidPaaUkedag(random: Random): Oppgave {
    val nr = (2..BEVEGELIGE.lastIndex).random(random)
    val dag = BEVEGELIGE[nr]
    val stor = storForbokstav(dag.navn)
    fun nabo(naar: String, nabo: Bevegelig) = "Dagen $naar er ${nabo.navn}, og den er alltid en ${nabo.ukedag.navn}."
    val (hint1, hint2) = when (dag.ukedag) {
        DayOfWeek.THURSDAY -> "Hvilken dag er ofte inneklemt etter ${dag.navn}?" to "Dagen etter er en fredag. Den er inneklemt mellom en rød dag og helga."
        DayOfWeek.MONDAY -> "Hvilken ukedag er ${BEVEGELIGE[nr - 1].navn}?" to nabo("før", BEVEGELIGE[nr - 1])
        else -> "Hvilken ukedag er ${BEVEGELIGE[nr + 1].navn}?" to nabo("etter", BEVEGELIGE[nr + 1])
    }
    return flervalg(
        type = "rodeDagerFlytter",
        nivaa = Nivaa.TO,
        sporsmal = "Hvilken ukedag er ${dag.navn} alltid på?",
        svar = dag.ukedag.navn,
        gale = (DayOfWeek.entries - dag.ukedag).shuffled(random).take(3).map { KjentFeil(it.navn, hint2) },
        losning = Losning("Gå ut fra dagen ved siden av", hint1, hint2, listOf(Linje("$stor er alltid en ${dag.ukedag.navn}", if (dag.navn == HIMMELFART) "Det er den sjette torsdagen etter 1. påskedag." else hint2))),
        random = random,
    )
}

private fun dagenVedSiden(random: Random): Oppgave {
    val (fra, svar) = BEVEGELIGE.flatMap { a -> BEVEGELIGE.filter { b -> abs(a.etterPaaske - b.etterPaaske) == 1 }.map { a to it } }.random(random)
    val etter = svar.etterPaaske > fra.etterPaaske
    val stor = storForbokstav(fra.navn)
    return flervalg(
        type = "rodeDagerFlytter",
        nivaa = Nivaa.TO,
        sporsmal = "Hvilken dag kommer rett ${if (etter) "etter" else "før"} ${fra.navn}?",
        svar = svar.navn,
        gale = (BEVEGELIGE - fra - svar).sortedBy { abs(it.etterPaaske - fra.etterPaaske) }.take(3).map {
            val dager = it.etterPaaske - fra.etterPaaske
            KjentFeil(it.navn, "${storForbokstav(it.navn)} er ${antallDager(abs(dager))} ${if (dager > 0) "etter" else "før"} ${fra.navn}.")
        },
        losning = Losning(
            navn = "Dagene i rekkefølge",
            hint1 = "Hvilken ukedag er ${fra.navn}?",
            hint2 = "$stor er alltid en ${fra.ukedag.navn}. Hva heter ${svar.ukedag.navn}en i ${fra.hoytid}?",
            linjer = listOf(Linje(BEVEGELIGE.filter { it.hoytid == fra.hoytid && it.navn != HIMMELFART }.joinToString(" → ") { it.navn }, "Slik er rekkefølgen i ${fra.hoytid}.")),
        ),
        random = random,
    )
}

/** 1. og 17. mai er ikke med, for der står datoen i navnet. */
private val SAMME_DATO = listOf(NYTTAARSDAG, Fast("grunnlovsdagen", 5, 17, ""), Fast("julaften", 12, 24, ""), JULEDAG, ANDRE_JULEDAG)

private fun sammeEllerUlikDato(random: Random): Oppgave {
    val samme = random.nextBoolean()
    val svar = (if (samme) SAMME_DATO else BEVEGELIGE).random(random)
    fun forklaring(dag: Merkedag) = when (dag) {
        is Fast -> "${storForbokstav(dag.navn)} er ${dag.datoen} hvert år."
        is Bevegelig -> "${storForbokstav(dag.navn)} følger påsken, og den flytter seg fra år til år."
    }
    return flervalg(
        type = "rodeDagerFlytter",
        nivaa = Nivaa.TO,
        sporsmal = "Hvilken av disse dagene har ${if (samme) "samme dato hvert år" else "ulik dato fra år til år"}?",
        svar = svar.navn,
        gale = (if (samme) BEVEGELIGE else SAMME_DATO).shuffled(random).take(3).map { KjentFeil(it.navn, forklaring(it)) },
        losning = Losning(
            navn = "Følger dagen påsken?",
            hint1 = "Hvilke av dagene regnes ut fra påsken?",
            hint2 = "Påsken er ikke på samme dato hvert år, og pinsen følger etter den. Jula og nyttår står stille.",
            linjer = listOf(
                when (svar) {
                    is Fast -> Linje("${storForbokstav(svar.navn)} er ${svar.datoen}", "Den har samme dato hvert år.")
                    is Bevegelig -> Linje("${storForbokstav(svar.navn)} er ${svar.dato(2026).langt()} og ${svar.dato(2027).langt()}", "Den følger 1. påskedag, som er den første søndagen etter den første fullmånen fra og med 21. mars.")
                },
            ),
        ),
        random = random,
    )
}

// Nivå 3

/** Regner fra 1. påskedag til Kristi himmelfartsdag eller pinsen, uke for uke og så over månedsskiftene. */
internal fun fraPaasken(random: Random): Oppgave {
    val paaske = PAASKEDAG.values.random(random)
    val dag = BEVEGELIGE.filter { it.rod && it.etterPaaske > 1 }.random(random)
    val dager = dag.etterPaaske
    val svar = dag.dato(paaske.year)
    fun galt(antall: Int, forklaring: String) = KjentFeil(paaske.plusDays(antall.toLong()).kort(), forklaring)
    val maaned = paaske.month.navn
    return flervalg(
        type = "fraPaasken",
        nivaa = Nivaa.TRE,
        sporsmal = "1. påskedag er ${paaske.langt()}. Hvilken dato er ${dag.navn}?",
        svar = svar.kort(),
        gale = when (dager) {
            39 -> listOf(
                galt(40, "Det er én dag for mye. Når vi sier 40 dager, er 1. påskedag dag nummer 1."),
                galt(32, "Det er den femte torsdagen etter påske. Det skal være den sjette."),
                galt(46, "Det er den sjuende torsdagen etter påske. Det skal være den sjette."),
            )
            49 -> listOf(galt(50, "Det er 2. pinsedag. 1. pinsedag er dagen før."), galt(42, "Det er bare 6 uker etter påske. Det skal være 7."), galt(56, "Det er 8 uker etter påske. Det skal være 7."))
            else -> listOf(galt(49, "Det er 1. pinsedag. 2. pinsedag er dagen etter."), galt(43, "Det er én uke for tidlig. Pinsen kommer 7 uker etter påske."), galt(57, "Det er én uke for sent. Pinsen kommer 7 uker etter påske."))
        },
        losning = Losning(
            navn = "Tell uker fra påske",
            hint1 = if (dager == 39) "Hvilken ukedag er ${dag.navn}?" else "Hvor mange uker er det fra påske til pinse?",
            hint2 = when (dager) {
                39 -> "Det er den sjette torsdagen etter 1. påskedag. Den første torsdagen kommer 4 dager etter 1. påskedag."
                49 -> "1. pinsedag er den sjuende søndagen etter 1. påskedag. Hvor mange dager er 7 uker?"
                else -> "1. pinsedag er den sjuende søndagen etter 1. påskedag, og 2. pinsedag er dagen etter. Hvor mange dager blir det?"
            },
            linjer = buildList {
                add(
                    when (dager) {
                        39 -> Linje("5 · 7 + 4 = 39", "Den første torsdagen kommer 4 dager etter 1. påskedag. Den sjette kommer 5 uker etter den.")
                        49 -> Linje("7 · 7 = 49", "1. pinsedag kommer 7 uker etter 1. påskedag.")
                        else -> Linje("7 · 7 + 1 = 50", "1. pinsedag kommer 7 uker etter 1. påskedag, og 2. pinsedag er dagen etter.")
                    },
                )
                val igjen = paaske.lengthOfMonth() - paaske.dayOfMonth
                var rest = dager - igjen
                if (igjen > 0) {
                    add(Linje("${paaske.lengthOfMonth()} $MINUS ${paaske.dayOfMonth} = $igjen", "Så mange dager er det igjen av $maaned."))
                    add(Linje("$dager $MINUS $igjen = $rest", "Så mange dager er det igjen å telle når $maaned er slutt."))
                }
                var neste = paaske.withDayOfMonth(1).plusMonths(1)
                while (neste.month != svar.month) {
                    val lengde = neste.lengthOfMonth()
                    val hele = "Så hele ${neste.month.navn}, som har $lengde dager."
                    add(Linje("$rest $MINUS $lengde = ${rest - lengde}", if (igjen == 0) "${storForbokstav(paaske.kort())} er den siste dagen i måneden. $hele" else hele))
                    rest -= lengde
                    neste = neste.plusMonths(1)
                }
                add(Linje("${storForbokstav(dag.navn)} er ${svar.langt()}", "Resten av dagene tar vi i ${svar.month.navn}."))
            },
        ),
        random = random,
    )
}

// Fridager. Nivå 1: hva slags dag det er.

private enum class Dagslag(val tekst: String, val forklaring: String) {
    ROD("en rød dag", "Røde dager er søndager, helligdager og høytidsdagene 1. og 17. mai."),
    HALV("en halv fridag for mange", "Det er dager der mange går tidlig hjem, som julaften og nyttårsaften."),
    INNEKLEMT("en inneklemt dag", "En inneklemt dag ligger alene mellom en rød dag og helga."),
    VANLIG("en vanlig arbeidsdag", ""),
}

private const val IKKE_KRAV = "Mange tar fri da, men du har ikke krav på det."

private val DAGSLAG: List<Triple<String, Dagslag, String>> =
    RODE.filter { it !is Bevegelig || it.ukedag != DayOfWeek.SUNDAY }.map { Triple(it.navn, Dagslag.ROD, it.hvorforRod) } +
        listOf("kvinnedagen", "frigjøringsdagen", "samefolkets dag", "halloween", "sankthansaften").map { Triple(it, Dagslag.VANLIG, IKKE_RODE.getValue(it)) } +
        listOf(
            Triple("julaften", Dagslag.HALV, "Den er ikke en rød dag, men arbeidsmiljøloven gir vanligvis fri fra klokka 15."),
            Triple("nyttårsaften", Dagslag.HALV, "Den er ikke en rød dag, men mange går tidlig hjem."),
            Triple("fredagen etter $HIMMELFART", Dagslag.INNEKLEMT, "$HIMMELFART er alltid en torsdag, så fredagen ligger alene før helga. $IKKE_KRAV"),
            Triple("30. april når 1. mai er en tirsdag", Dagslag.INNEKLEMT, "Den er en mandag, og ligger alene mellom helga og 1. mai. $IKKE_KRAV"),
            Triple("2. mai når 1. mai er en torsdag", Dagslag.INNEKLEMT, "Den er en fredag, og ligger alene mellom 1. mai og helga. $IKKE_KRAV"),
            Triple("18. mai når 17. mai er en torsdag", Dagslag.INNEKLEMT, "Den er en fredag, og ligger alene mellom 17. mai og helga. $IKKE_KRAV"),
        )

internal fun fridager(random: Random): Oppgave {
    val slag = Dagslag.entries.random(random)
    val (navn, _, hvorfor) = DAGSLAG.filter { it.second == slag }.random(random)
    return flervalg(
        type = "fridager",
        nivaa = Nivaa.EN,
        sporsmal = "Hva slags dag er $navn?",
        svar = slag.tekst,
        gale = (Dagslag.entries - slag).map {
            KjentFeil(
                it.tekst,
                if (it != Dagslag.VANLIG) it.forklaring else when (slag) {
                    Dagslag.ROD -> "Den dagen er rød i kalenderen, så da har de fleste fri."
                    Dagslag.HALV -> "Nesten. Mange er på jobb, men de går tidlig hjem."
                    else -> "Nesten. Du må på jobb hvis du ikke har tatt fri, men en slik dag har et eget navn."
                },
            )
        },
        losning = Losning(
            navn = "Se på kalenderen rundt dagen",
            hint1 = "Er dagen en helligdag, eller ligger den bare ved siden av en?",
            hint2 = "Dagen før en helligdag slutter mange tidlig. Ligger dagen alene mellom noe rødt og helga, er den klemt inne. Flagg og feiring gir ikke fri i seg selv.",
            linjer = listOf(Linje("Det er ${slag.tekst}", hvorfor)),
        ),
        random = random,
        instruks = "Når dagen ikke er i en helg",
    )
}

// Nivå 2: finne den inneklemte dagen og telle arbeidsdager

private fun LocalDate.erHalv() = monthValue == 12 && dayOfMonth in setOf(24, 31)
private fun LocalDate.erHelg() = dayOfWeek >= DayOfWeek.SATURDAY
private fun LocalDate.pluss(dager: Int) = plusDays(dager.toLong())
private fun LocalDate.medUkedag() = "${dayOfWeek.navn} ${kort()}"

/** «17. mai 2033 er en tirsdag.» eller «Kristi himmelfartsdag er torsdag 6. mai 2027.» */
private fun Merkedag.omtale(aar: Int): String = dato(aar).let { d ->
    if (navn == d.kort()) "${d.langt()} er en ${d.dayOfWeek.navn}." else "${storForbokstav(navn)} er ${d.medUkedag()} $aar."
}

internal fun inneklemt(random: Random): Oppgave = if (random.nextBoolean()) inneklemtDag(random) else arbeidsdager(random)

private class Klem(val dag: Merkedag, val aar: Int, val inneklemt: LocalDate, val gale: List<LocalDate>)

/** Alle røde dager på en tirsdag eller torsdag der dagen mot helga er en vanlig dag, og ingen av de gale svarene er røde. */
private val KLEMTE: List<Klem> = PAASKEDAG.keys.flatMap { aar ->
    (FASTE + BEVEGELIGE.filter { it.navn == HIMMELFART }).mapNotNull { dag ->
        val d = dag.dato(aar)
        val vei = when (d.dayOfWeek) { DayOfWeek.TUESDAY -> -1; DayOfWeek.THURSDAY -> 1; else -> return@mapNotNull null }
        val gale = listOf(d.pluss(-vei), d.pluss(2 * vei), d.pluss(4 * vei))
        // I 2035 er 1. mai en tirsdag og Kristi himmelfartsdag torsdagen etter. Da er onsdagen klemt inne også.
        val flereKlemte = d.pluss(-2 * vei).erRod
        Klem(dag, aar, d.pluss(vei), gale).takeIf { k -> !flereKlemte && !k.inneklemt.erRod && !k.inneklemt.erHalv() && gale.none { it.erRod && it.dayOfWeek != DayOfWeek.SUNDAY } }
    }
}

private fun inneklemtDag(random: Random): Oppgave {
    val klem = KLEMTE.random(random)
    val rod = klem.dag.dato(klem.aar)
    val foer = klem.inneklemt < rod
    return flervalg(
        type = "inneklemt",
        nivaa = Nivaa.TO,
        sporsmal = "${klem.dag.omtale(klem.aar)} Hvilken dag er inneklemt?",
        svar = klem.inneklemt.medUkedag(),
        gale = klem.gale.map {
            KjentFeil(
                it.medUkedag(),
                when {
                    it.erHelg() -> "Det er i helga, og da er det fri fra før."
                    it.dayOfWeek == DayOfWeek.WEDNESDAY -> "Onsdagen ligger ved siden av den røde dagen, men ikke ved siden av helga."
                    else -> "Den ligger på den andre siden av helga, og ikke ved siden av den røde dagen."
                },
            )
        },
        losning = Losning(
            navn = "Finn dagen mellom rødt og helg",
            hint1 = "Hvilken dag ligger mellom den røde dagen og helga?",
            hint2 = "Helga er lørdag og søndag. Gå ${if (foer) "bakover" else "framover"} fra ${rod.dayOfWeek.navn} til du kommer til helga.",
            linjer = listOf(
                Linje(
                    (if (foer) listOf("søndag", "mandag", "tirsdag") else listOf("torsdag", "fredag", "lørdag")).joinToString(" → "),
                    "${storForbokstav(klem.inneklemt.dayOfWeek.navn)}en ligger alene mellom ${if (foer) "helga og den røde dagen" else "den røde dagen og helga"}.",
                ),
                Linje("${storForbokstav(klem.inneklemt.medUkedag())} er inneklemt", IKKE_KRAV),
            ),
        ),
        random = random,
    )
}

private class Arbeidsperiode(val dag: Merkedag, val aar: Int, val uker: Int, val fra: LocalDate, val rode: List<Merkedag>) {
    val til: LocalDate = fra.pluss(7 * uker - 3)

    /** «mandag 3. til fredag 14. april» */
    val tekst: String = "mandag ${if (fra.month == til.month) "${fra.dayOfMonth}." else fra.kort()} til ${til.medUkedag()}"
}

/**
 * Hele arbeidsuker med røde dager. Oppgaven nevner bare én av dem, så det skal ikke være andre enn den, bortsett fra i påsken.
 * Uker med julaften og nyttårsaften på en hverdag er ikke med, for da er det ulikt hvor mye folk jobber. Perioden er i ett år.
 */
private val ARBEIDSPERIODER: List<Arbeidsperiode> = PAASKEDAG.keys.flatMap { aar ->
    (FASTE + BEVEGELIGE.filter { it.etterPaaske in setOf(0, 39, 50) }).flatMap { dag ->
        val d = dag.dato(aar)
        val mandag = d.pluss(1 - d.dayOfWeek.value)
        (1..3).flatMap { uker -> (0 until uker).map { uker to mandag.pluss(-7 * it) } }.mapNotNull { (uker, fra) ->
            val dager = (0 until 7 * uker - 2).map(fra::pluss).filter { !it.erHelg() }
            val rode = RODE.filter { it.dato(aar) in dager }
            val ventet = if (dag is Bevegelig && dag.etterPaaske == 0) BEVEGELIGE.filter { it.rod && it.etterPaaske in -3..1 } else listOf(dag)
            Arbeidsperiode(dag, aar, uker, fra, rode).takeIf { rode.isNotEmpty() && ventet.containsAll(rode) && dager.none { it.erHalv() } && dager.all { it.year == aar } }
        }
    }
}

private fun arbeidsdager(random: Random): Oppgave {
    val p = ARBEIDSPERIODER.random(random)
    val antall = p.rode.size
    val vanlig = 5 * p.uker
    val svar = vanlig - antall
    val navnene = ramseOpp(p.rode.map { it.navn })
    val erRode = "${storForbokstav(navnene)} er ${if (antall == 1) "en rød dag" else "røde dager"}."
    return oppgave(
        type = "inneklemt",
        nivaa = Nivaa.TO,
        sporsmal = "${p.dag.omtale(p.aar)} Hvor mange arbeidsdager er det fra ${p.tekst}?",
        svar = "$svar",
        losninger = listOf(
            Losning(
                navn = "Trekk de røde dagene fra",
                hint1 = "Hvor mange arbeidsdager er det i en vanlig uke?",
                hint2 = "Det er ${antallUker(p.uker)} med 5 arbeidsdager i ${if (p.uker == 1) "den" else "hver"}. Hvilke røde dager er ikke i helga?",
                linjer = listOfNotNull(
                    if (p.uker > 1) Linje("${p.uker} · 5 = $vanlig", "Det er ${p.uker} uker med 5 arbeidsdager i hver.") else null,
                    Linje("$vanlig $MINUS $antall = $svar", erRode),
                ),
            ),
        ),
        sjekk = null,
        kjenteFeil = listOfNotNull(
            feil(vanlig, "Du har glemt å trekke fra ${if (antall == 1) "den røde dagen" else "de røde dagene"}. $erRode"),
            if (antall > 1) feil(vanlig - 1, "Det er flere røde dager. $erRode") else feil(vanlig - 2, "Det er bare én rød dag i den tida."),
            if (p.uker > 1) feil(7 * p.uker - 2 - antall, "Da er helga med. Arbeidsuka er mandag til fredag.") else null,
        ),
        form = Svarform.Tall(bak = " arbeidsdager"),
        instruks = "Du jobber mandag til fredag og har fri på røde dager",
    )
}
