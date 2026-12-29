package no.topplue.oppgaver

import kotlin.random.Random

/**
 * Huskeoppgaver etter kapittel 19 i docs/metodeguide.md. De bruker svaret på en oppgave eleven hadde tidligere i dagens økt,
 * så de finnes bare der. Lagerne her finner på den tidligere oppgaven selv, og er for testene og heftet til gjennomlesing.
 */
internal val hukommelse: Map<Nivaa, List<Oppgavelager>> = mapOf(
    Nivaa.EN to listOf(frittstaaende("huskPluss"), frittstaaende("huskMinus")),
    Nivaa.TO to listOf(frittstaaende("huskDobbelt"), frittstaaende("huskTilHundre")),
    Nivaa.TRE to listOf(frittstaaende("huskSum"), frittstaaende("huskToSteg")),
)

/** Så store tall ber vi noen om å huske. Alle tallrekkene gir svar som er med her, så hver økt har minst ett. */
private val KAN_HUSKES = 2..400

/** Tall over dette er tyngre å regne videre med, og brukes bare når økta ikke har noe annet. */
internal const val LETT_AA_HUSKE = 100

/** Svaret på en tidligere oppgave i økta. [nummer] er det eleven ser: «Oppgave 2 av 15». */
internal data class Husketall(val nummer: Int, val oppgave: Oppgave) {
    val tall: Int = checkNotNull(oppgave.husketall)

    /** Spørsmålet slik det sto, uten tallet eleven skal hente fram. */
    val sporsmal: String get() = listOfNotNull(oppgave.instruks, oppgave.sporsmal).joinToString(" ").let { "Oppgave $nummer var: «$it»" + if (it.last() in "?.") "" else "." }
}

/** Svaret som et tall å huske, eller null når oppgaven ikke passer. Man skal kunne finne svaret på nytt uten ark og bilde. */
internal val Oppgave.husketall: Int?
    get() = if (form is Svarform.Tall && ark == null && bilde == null && husker.isEmpty()) svar.toIntOrNull()?.takeIf { it in KAN_HUSKES } else null

private fun frittstaaende(id: String): Oppgavelager = { random ->
    val type = Oppgavetype.med(id)!!
    val lagere = listOf(Kategori.HODEREGNING, Kategori.TALLREKKER).flatMap { it.lagere(type.nivaa) }
    generateSequence(0) { it + 1 }.firstNotNullOf {
        val tall = List(2) { generateSequence { lagere.random(random)(random) }.first { it.husketall != null } }
        val foerste = random.nextInt(1, 6)
        huskeoppgave(type, tall.mapIndexed { nr, o -> Husketall(foerste + 2 * nr, o) }, random)
    }
}

/** Null når tallene ikke passer til [type]. Trenger oppgaven bare ett tall, bruker den det første. */
internal fun huskeoppgave(type: Oppgavetype, tall: List<Husketall>, random: Random): Oppgave? {
    val husket = tall.firstOrNull() ?: return null
    val forslag = when (type.id) {
        "huskPluss" -> (2..9).shuffled(random).asSequence().map { pluss(husket, it) }
        "huskMinus" -> (2..9).filter { it < husket.tall }.shuffled(random).asSequence().map { minus(husket, it) }
        "huskDobbelt" -> sequenceOf(dobbelt(husket))
        "huskTilHundre" -> if (husket.tall % 100 == 0) emptySequence() else sequenceOf(tilHundre(husket))
        "huskSum" -> tall.take(2).takeIf { it.size == 2 && it.all { t -> t.tall <= 2 * LETT_AA_HUSKE } }?.let { sequenceOf(sum(it.sortedBy(Husketall::nummer))) }.orEmpty()
        "huskToSteg" -> generateSequence { toSteg(husket, random) }.take(20)
        else -> error("Ukjent huskeoppgave: ${type.id}")
    }
    return forslag.firstOrNull { !it.roperSvaret() }
}

/** Spørsmålet i den tidligere oppgaven kan ha det samme tallet som svaret her. Da ville hint 2 røpet det. */
private fun Oppgave.roperSvaret(): Boolean =
    listOfNotNull(instruks, sporsmal, losning.hint1, losning.hint2).any { Regex("(?<!\\d)$svar(?!\\d)").containsMatchIn(it) }

private fun pluss(husket: Husketall, b: Int): Oppgave {
    val a = husket.tall
    return huske(
        "huskPluss", Nivaa.EN, listOf(husket), "Legg til $b. Hva får du?", a + b,
        listOf(Linje("$a + $b = ${a + b}", "Så legger vi til $b.")),
        Linje("${a + b} $MINUS $b = $a", MOTSATT),
        listOfNotNull(
            feil(a, "Det er tallet du skulle huske. Du må også legge til $b."),
            feil(a - b, "Det ser ut som du trakk fra $b. Her skal du legge til."),
            if (a % 10 + b >= 10) feil(a + b - 10, "Det ser ut som du mistet en tier. ${a % 10} + $b = ${a % 10 + b}, og tieren må også være med.") else null,
        ),
    )
}

private fun minus(husket: Husketall, b: Int): Oppgave {
    val a = husket.tall
    return huske(
        "huskMinus", Nivaa.EN, listOf(husket), "Trekk fra $b. Hva får du?", a - b,
        listOf(Linje("$a $MINUS $b = ${a - b}", "Så trekker vi fra $b.")),
        Linje("${a - b} + $b = $a", MOTSATT),
        listOfNotNull(
            feil(a, "Det er tallet du skulle huske. Du må også trekke fra $b."),
            feil(a + b, "Det ser ut som du la til $b. Her skal du trekke fra."),
            if (a % 10 < b) feil(a - b + 10, "Det ser ut som du har en tier for mye. Du måtte veksle en tier for å trekke fra $b.") else null,
        ),
    )
}

private fun dobbelt(husket: Husketall): Oppgave {
    val a = husket.tall
    return huske(
        "huskDobbelt", Nivaa.TO, listOf(husket), "Hva er det dobbelte av tallet?", 2 * a,
        listOf(Linje("2 · $a = ${2 * a}", "Det dobbelte er to ganger så mye.")),
        Linje("${2 * a} : 2 = $a", MOTSATT),
        listOfNotNull(
            feil(a, "Det er tallet du skulle huske. Du må også doble det."),
            feil(a + 2, "Det ser ut som du la til 2. Det dobbelte er to ganger så mye."),
            if (a % 2 == 0) feil(a / 2, "Det er halvparten. Det dobbelte er to ganger så mye.") else null,
        ),
    )
}

private fun tilHundre(husket: Husketall): Oppgave {
    val a = husket.tall
    val hundre = (a / 100 + 1) * 100
    val svar = hundre - a
    val tier = (a + 9) / 10 * 10
    val linjer = if (tier == a || tier == hundre) {
        listOf(Linje("$a + $svar = $hundre", "Vi teller opp fra $a til $hundre."))
    } else {
        listOf(
            Linje("$a + ${tier - a} = $tier", "Først opp til en hel tier."),
            Linje("$tier + ${hundre - tier} = $hundre", "Så opp til $hundre."),
            Linje("${tier - a} + ${hundre - tier} = $svar", "Til sammen mangler det $svar."),
        )
    }
    return huske(
        "huskTilHundre", Nivaa.TO, listOf(husket), "Hvor mye må du legge til for å få $hundre?", svar, linjer,
        Linje("$hundre $MINUS $a = $svar", "Sjekk ved å trekke fra."),
        listOfNotNull(
            if (tier == a) null else feil(svar + 10, "Det ser ut som du har en tier for mye. Enerne lager også en tier når de blir fylt opp."),
            feil(a, "Det er tallet du skulle huske. Hvor mye mangler det på $hundre?"),
            feil(hundre + a, "Det ser ut som du la sammen $hundre og $a. Finn heller hvor langt det er mellom dem."),
        ),
    )
}

private fun sum(tall: List<Husketall>): Oppgave {
    val (a, b) = tall.map { it.tall }
    return huske(
        "huskSum", Nivaa.TRE, tall, "Legg sammen de to tallene. Hva får du?", a + b,
        listOf(Linje("$a + $b = ${a + b}", "Så legger vi dem sammen.")),
        Linje("${a + b} $MINUS $b = $a", MOTSATT),
        listOfNotNull(
            feil(a, "Det er bare tallet fra oppgave ${tall[0].nummer}. Du skal legge til tallet fra oppgave ${tall[1].nummer}."),
            feil(b, "Det er bare tallet fra oppgave ${tall[1].nummer}. Du skal legge til tallet fra oppgave ${tall[0].nummer}."),
            if (a % 10 + b % 10 >= 10) feil(a + b - 10, "Det ser ut som du mistet en tier. ${a % 10} + ${b % 10} = ${a % 10 + b % 10}, og tieren må også være med.") else null,
            feil(maxOf(a, b) - minOf(a, b), "Det ser ut som du trakk fra. Her skal tallene legges sammen."),
        ),
    )
}

private fun toSteg(husket: Husketall, random: Random): Oppgave {
    val a = husket.tall
    val ganger = random.nextInt(2, if (a <= 20) 6 else if (a <= 33) 4 else 3)
    val b = random.nextInt(2, 10).let { if (it < ganger * a) it else 1 }
    val leggTil = random.nextBoolean()
    val produkt = ganger * a
    val svar = if (leggTil) produkt + b else produkt - b
    val tegn = if (leggTil) '+' else MINUS
    return huske(
        "huskToSteg", Nivaa.TRE, listOf(husket), "Gang tallet med $ganger, og ${if (leggTil) "legg så til" else "trekk så fra"} $b. Hva får du?", svar,
        listOf(Linje("$ganger · $a = $produkt", "Så ganger vi med $ganger."), Linje("$produkt $tegn $b = $svar", if (leggTil) "Til slutt legger vi til $b." else "Til slutt trekker vi fra $b.")),
        Linje("$svar ${if (leggTil) MINUS else '+'} $b = $produkt", MOTSATT),
        listOf(
            feil(produkt, "Du er nesten i mål. Du må også ${if (leggTil) "legge til" else "trekke fra"} $b."),
            feil(if (leggTil) produkt - b else produkt + b, if (leggTil) "Det ser ut som du trakk fra $b. Her skal du legge til." else "Det ser ut som du la til $b. Her skal du trekke fra."),
            feil(ganger * (if (leggTil) a + b else a - b), "Det ser ut som du ${if (leggTil) "la til" else "trakk fra"} $b før du ganget. Gang først."),
            feil(a, "Det er tallet du skulle huske. Du må også regne videre med det."),
        ),
    )
}

private const val MOTSATT = "Sjekk med motsatt regneart."

private fun huske(type: String, nivaa: Nivaa, tall: List<Husketall>, sporsmal: String, svar: Int, regning: List<Linje>, sjekk: Linje, feil: List<KjentFeil>): Oppgave {
    val numre = ramseOpp(tall.map { it.nummer })
    val ett = tall.size == 1
    return oppgave(
        type, nivaa, sporsmal, "$svar",
        listOf(
            Losning(
                navn = "Tenk tilbake",
                hint1 = "Hva handlet oppgave $numre om?",
                hint2 = tall.joinToString(" ") { it.sporsmal } + if (ett) " Finn svaret på nytt, så har du tallet." else " Finn svarene på nytt, så har du tallene.",
                linjer = tall.map { Linje("${it.tall}", "Dette er tallet fra oppgave ${it.nummer}.") } + regning,
            ),
        ),
        sjekk, feil,
        instruks = if (ett) "Husker du tallet fra oppgave $numre?" else "Husker du tallene fra oppgave $numre?",
    ).copy(husker = tall.map { it.nummer })
}

/** Beskjeden om at svaret på oppgaven eleven nettopp gjorde, må huskes. Null når det ikke trengs. */
val Runde.huskebeskjed: String?
    get() {
        val nummer = indeks + 1
        if (!besvart || oppgaver.drop(nummer).none { nummer in it.husker }) return null
        return "Husk tallet ${oppgave.svar} fra oppgave $nummer. Du får bruk for det senere i økta."
    }
