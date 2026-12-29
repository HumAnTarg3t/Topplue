package no.topplue.oppgaver

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.Month
import java.time.Year
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import kotlin.random.Random
import no.topplue.oppgaver.Lag.Flate
import no.topplue.oppgaver.Lag.Skrift

internal val kalender: Map<Nivaa, List<Oppgavelager>> = mapOf(
    Nivaa.EN to listOf(::dagerIMaaned, ::datoMedTall, ::kalenderblad, ::rodeDager, ::fridager),
    Nivaa.TO to listOf(::ukerOgDager, ::datoFram, ::skuddaar, ::ukedagIMaaned, ::ukenummer, ::rodeDagerFlytter, ::inneklemt),
    Nivaa.TRE to listOf(::dagerMellom, ::ukeEn, ::ukedagNesteAar, ::skuddaarHundre, ::fraPaasken),
)

private val UKEDAGER = listOf("mandag", "tirsdag", "onsdag", "torsdag", "fredag", "lørdag", "søndag")

/** Årene i oppgavene. De er faste, så oppgavene er de samme uansett når man åpner appen. */
private val AAR = 2024..2035

internal val DayOfWeek.navn: String get() = UKEDAGER[value - 1]
internal val Month.navn: String get() = MAANEDER[value - 1]
private val LocalDate.ukedag: String get() = dayOfWeek.navn

/** «17. mai» */
internal fun LocalDate.kort(): String = "$dayOfMonth. ${month.navn}"

/** «17. mai 2026» */
internal fun LocalDate.langt(): String = "${kort()} $year"

/** «17.05.2026» */
private fun LocalDate.medTall(): String = "$dayOfMonth".padStart(2, '0') + "." + "$monthValue".padStart(2, '0') + ".$year"

internal fun antallDager(antall: Int) = if (antall == 1) "1 dag" else "$antall dager"
internal fun antallUker(antall: Int) = if (antall == 1) "1 uke" else "$antall uker"

private fun Random.dato(aar: IntRange = AAR): LocalDate = LocalDate.ofYearDay(aar.random(this), nextInt(1, 366))

// Nivå 1

private val MED_30 = setOf(Month.APRIL, Month.JUNE, Month.SEPTEMBER, Month.NOVEMBER)

private fun dagerIMaaned(random: Random): Oppgave {
    val maaned = Month.entries.random(random)
    val skuddaar = random.nextBoolean()
    val svar = maaned.length(skuddaar)
    val stor = storForbokstav(maaned.navn)
    val februar = maaned == Month.FEBRUARY
    val hvorfor = when (maaned) {
        Month.FEBRUARY -> if (skuddaar) "Februar er den eneste måneden som er kortere enn 30 dager. I et skuddår får den en ekstra dag." else "Februar er den eneste måneden som er kortere enn 30 dager."
        in MED_30 -> "$stor havner mellom to knoker, så den er kort."
        Month.AUGUST -> "Juli er på den siste knoken, og august er på den første når du begynner på nytt. Derfor er begge lange."
        else -> "$stor havner på en knoke, så den er lang."
    }
    return oppgave(
        type = "dagerIMaaned",
        nivaa = Nivaa.EN,
        sporsmal = "Hvor mange dager har ${maaned.navn}" + if (!februar) "?" else if (skuddaar) " i et skuddår?" else " i et vanlig år?",
        svar = "$svar",
        losninger = listOf(
            Losning(
                navn = "Tell på knokene",
                hint1 = if (februar) "Hvilken måned er den korteste i året?" else "Kan du telle månedene på knokene?",
                hint2 = if (februar) {
                    "Februar er den korteste måneden. Hvert fjerde år får den én dag ekstra."
                } else {
                    "Begynn med januar på den første knoken. Månedene på en knoke er lange, og de mellom knokene er korte. " +
                        (if (maaned > Month.JULY) "Juli er på den siste knoken, så da begynner du på nytt på den første. " else "") + "Hvor havner ${maaned.navn}?"
                },
                linjer = listOf(Linje("$stor har $svar dager", hvorfor)),
            ),
        ),
        sjekk = null,
        kjenteFeil = when {
            februar && skuddaar -> listOf(feil(28, "Det er i et vanlig år. I et skuddår får februar én dag til."), feil(30, "Så lang blir februar aldri."))
            februar -> listOf(feil(29, "Det er bare i skuddår."), feil(30, "Så lang blir februar aldri."))
            svar == 30 -> listOf(feil(31, "$stor er en av de fire månedene som har én dag mindre: april, juni, september og november."))
            else -> listOf(feil(30, "Bare april, juni, september og november har 30 dager."))
        },
        form = Svarform.Tall(bak = " dager"),
    )
}

/** Dag og måned er begge under 13, så det går an å bytte dem om. */
private fun datoMedTall(random: Random): Oppgave {
    val dag = random.nextInt(1, 13)
    val maaned = (1..12).filter { it != dag }.random(random)
    val aar = AAR.random(random)
    val dato = LocalDate.of(aar, maaned, dag)
    fun ved(nr: Int) = listOf(nr - 1, nr + 1).filter { it in 1..12 }.random(random)
    val byttet = LocalDate.of(aar, dag, maaned)
    val galMaaned = LocalDate.of(aar, ved(maaned), dag)
    val begge = LocalDate.of(aar, ved(dag), maaned)
    val tilTall = random.nextBoolean()
    fun LocalDate.vis() = if (tilTall) medTall() else langt()
    return flervalg(
        type = "datoMedTall",
        nivaa = Nivaa.EN,
        sporsmal = if (tilTall) "Hvordan skriver vi ${dato.langt()} med tall?" else "Hvilken dato er ${dato.medTall()}?",
        svar = dato.vis(),
        gale = listOf(
            KjentFeil(byttet.vis(), "Da har du byttet om dag og måned. På norsk står dagen først."),
            KjentFeil(galMaaned.vis(), "${storForbokstav(galMaaned.month.navn)} er måned nummer ${galMaaned.monthValue}, ikke $maaned."),
            KjentFeil(begge.vis(), "Da har du byttet om dag og måned. På norsk står dagen først, og så måneden."),
        ),
        losning = Losning(
            navn = "Dag, måned, år",
            hint1 = "Hva kommer først når vi skriver en dato på norsk?",
            hint2 = "Rekkefølgen er dag, måned og år. " + if (tilTall) "Hvilket nummer har ${dato.month.navn}?" else "Hvilken måned er nummer $maaned?",
            linjer = listOf(
                Linje("Dagen er $dag", "Dagen står først."),
                Linje("Måned nummer $maaned er ${dato.month.navn}", "Måneden står i midten, og året til slutt."),
                Linje(if (tilTall) dato.medTall() else dato.langt()),
            ),
        ),
        random = random,
    )
}

private const val KOLONNE = 32.0
private const val RAD = 23.0

/** Kalenderen for måneden til [dag], med mandag først og alle de røde dagene, slik norske kalendere er. */
private fun kalenderbilde(dag: LocalDate): Bilde {
    val forste = dag.withDayOfMonth(1)
    val bredde = 7 * KOLONNE + 16
    fun x(ukedag: Int) = 8 + KOLONNE * (ukedag - 0.5)
    val lag = buildList {
        add(Flate(rektangel(0.0, 0.0, bredde, 200.0, 10.0), Farge.HVIT))
        add(Flate(rektangel(0.0, 0.0, bredde, 28.0, 10.0), Farge.BLAA))
        add(Flate(rektangel(0.0, 14.0, bredde, 14.0), Farge.BLAA))
        add(Skrift("${storForbokstav(dag.month.navn)} ${dag.year}", bredde / 2, 19.5, 11.0, Farge.HVIT, 200.0))
        for (nr in 1..7) add(Skrift(UKEDAGER[nr - 1].take(2), x(nr), 45.0, 8.5, if (nr == 7) Farge.ROED else Farge.ASFALT, KOLONNE))
        for (nr in 1..forste.lengthOfMonth()) {
            val plass = nr + forste.dayOfWeek.value - 2
            add(Skrift("$nr", x(plass % 7 + 1), 66.0 + RAD * (plass / 7), 10.0, if (forste.withDayOfMonth(nr).erRod) Farge.ROED else Farge.SVART, KOLONNE))
        }
    }
    val rode = (1..forste.lengthOfMonth()).map(forste::withDayOfMonth).filter { it.erRod && it.dayOfWeek != DayOfWeek.SUNDAY }.map { "${it.dayOfMonth}." }
    return Bilde(
        "Kalenderen for ${dag.month.navn} ${dag.year}. ${storForbokstav(forste.ukedag)} er den første dagen, og måneden har ${forste.lengthOfMonth()} dager. " +
            if (rode.isEmpty()) "Søndagene er røde." else "Søndagene er røde, og det er ${ramseOpp(rode)} ${dag.month.navn} også.",
        Vektortegning(bredde, 200.0, lag),
    )
}

private val NUMMER = listOf("første", "andre", "tredje", "fjerde")

private fun kalenderblad(random: Random): Oppgave {
    val dag = random.dato()
    return when (random.nextInt(3)) {
        0 -> hvilkenUkedag(dag, random)
        1 -> hvilkenDato(dag.withDayOfMonth(1), random)
        else -> hvorMange(dag.withDayOfMonth(1), random)
    }.copy(bilde = kalenderbilde(dag))
}

private fun hvilkenUkedag(dag: LocalDate, random: Random): Oppgave = flervalg(
    type = "kalenderblad",
    nivaa = Nivaa.EN,
    sporsmal = "Hvilken ukedag er ${dag.kort()}?",
    svar = dag.ukedag,
    gale = listOf(-2L, -1L, 1L, 2L, 3L).shuffled(random).take(3).map { flytt ->
        KjentFeil(dag.plusDays(flytt).ukedag, "Se en gang til i kolonnen der ${dag.dayOfMonth} står. Du er ${antallDager(abs(flytt).toInt())} unna.")
    },
    losning = Losning(
        navn = "Følg kolonnen",
        hint1 = "Hvor i kalenderen står ${dag.dayOfMonth}?",
        hint2 = "Finn ${dag.dayOfMonth}, og følg kolonnen helt opp. Der står de to første bokstavene i ukedagen.",
        linjer = listOf(Linje("${dag.langt()} er en ${dag.ukedag}", "${dag.dayOfMonth} står i kolonnen merket «${dag.ukedag.take(2)}».")),
    ),
    random = random,
)

private fun LocalDate.forste(ukedag: DayOfWeek): LocalDate = generateSequence(withDayOfMonth(1)) { it.plusDays(1) }.first { it.dayOfWeek == ukedag }

private fun hvilkenDato(maaned: LocalDate, random: Random): Oppgave {
    val ukedag = DayOfWeek.entries.random(random)
    val nr = random.nextInt(1, 4)
    val forste = maaned.forste(ukedag)
    val svar = forste.dayOfMonth + 7 * nr
    val navn = maaned.month.navn
    return oppgave(
        type = "kalenderblad",
        nivaa = Nivaa.EN,
        sporsmal = "Hvilken dato er den ${NUMMER[nr]} ${ukedag.navn}en i $navn?",
        svar = "$svar",
        losninger = listOf(
            Losning(
                navn = "Tell nedover i kolonnen",
                hint1 = "Hvilken kolonne står alle ${ukedag.navn}ene i?",
                hint2 = "Den første ${ukedag.navn}en er ${forste.kort()}. Gå nedover i kolonnen derfra.",
                linjer = List(nr) { Linje("${forste.dayOfMonth + 7 * it} + 7 = ${forste.dayOfMonth + 7 * (it + 1)}", "Den ${NUMMER[it + 1]} ${ukedag.navn}en er 7 dager senere.") },
            ),
        ),
        sjekk = null,
        kjenteFeil = listOfNotNull(
            feil(svar - 7, "Det er den ${NUMMER[nr - 1]} ${ukedag.navn}en. Tell bare radene der det står en dato i kolonnen."),
            if (svar + 7 <= maaned.lengthOfMonth()) feil(svar + 7, "Det er én uke for sent.") else null,
        ),
        form = Svarform.Tall(bak = ". $navn"),
    )
}

private fun hvorMange(maaned: LocalDate, random: Random): Oppgave {
    val ukedag = DayOfWeek.entries.random(random)
    val forste = maaned.forste(ukedag)
    val datoer = (forste.dayOfMonth..maaned.lengthOfMonth() step 7).toList()
    val svar = datoer.size
    return oppgave(
        type = "kalenderblad",
        nivaa = Nivaa.EN,
        sporsmal = "Hvor mange ${ukedag.navn}er er det i ${maaned.month.navn} ${maaned.year}?",
        svar = "$svar",
        losninger = listOf(
            Losning(
                navn = "Tell datoene i kolonnen",
                hint1 = "Hvor mange datoer står det i den kolonnen?",
                hint2 = "Den første ${ukedag.navn}en er ${forste.kort()}. Tell nedover til måneden er slutt.",
                linjer = listOf(Linje("${ramseOpp(datoer)}", "Det er datoene i kolonnen, altså $svar ${ukedag.navn}er.")),
            ),
        ),
        sjekk = null,
        kjenteFeil = listOf(
            if (svar == 5) feil(4, "Det er det vanlige, men denne måneden er det en til. Se på den nederste raden.") else feil(5, "Tell bare radene der det står en dato i kolonnen."),
        ),
    )
}

// Nivå 2

private fun ukerOgDager(random: Random): Oppgave = if (random.nextBoolean()) ukerTilDager(random) else dagerTilUker(random)

private fun ukerTilDager(random: Random): Oppgave {
    val uker = random.nextInt(2, 11)
    val dager = random.nextInt(1, 7)
    val iUkene = uker * 7
    val svar = iUkene + dager
    return oppgave(
        type = "ukerOgDager",
        nivaa = Nivaa.TO,
        sporsmal = "Hvor mange dager er $uker uker og ${antallDager(dager)}?",
        svar = "$svar",
        losninger = listOf(
            Losning(
                navn = "Gjør om ukene først",
                hint1 = "Hvor mange dager er det i én uke?",
                hint2 = "Regn ut $uker · 7 først.",
                linjer = listOf(Linje("$uker · 7 = $iUkene", "Hver uke har 7 dager."), Linje("$iUkene + $dager = $svar", "Så legger vi til ${antallDager(dager)}.")),
            ),
        ),
        sjekk = null,
        kjenteFeil = listOf(
            feil(iUkene, "Det er bare ukene. Legg til ${antallDager(dager)} også."),
            feil(uker + dager, "Du la sammen uker og dager. Gjør om ukene til dager først."),
            feil(uker * 5 + dager, "Regnet du med 5 dager i uka? Helga teller også."),
            feil(uker * 10 + dager, "Regnet du med 10 dager i uka? Det er 7."),
        ),
        form = Svarform.Tall(bak = " dager"),
    )
}

private fun dagerTilUker(random: Random): Oppgave {
    val svar = random.nextInt(2, 11)
    val rest = random.nextInt(1, 7)
    val dager = svar * 7 + rest
    return oppgave(
        type = "ukerOgDager",
        nivaa = Nivaa.TO,
        sporsmal = "Hvor mange hele uker er det i $dager dager?",
        svar = "$svar",
        losninger = listOf(
            Losning(
                navn = "Bruk 7-gangen",
                hint1 = "Hvilket tall i 7-gangen er nærmest $dager, uten å gå over?",
                hint2 = "En uke er 7 dager. Hvor mange ganger går 7 opp i $dager?",
                linjer = listOf(Linje("$svar · 7 = ${svar * 7}", "Så mange dager er det i $svar uker."), Linje("$dager $MINUS ${svar * 7} = $rest", "${storForbokstav(antallDager(rest))} blir til overs, og det er ikke nok til en uke til.")),
            ),
        ),
        sjekk = null,
        kjenteFeil = listOf(
            feil(svar + 1, "Så mange dager er det ikke. ${svar + 1} uker er ${(svar + 1) * 7} dager."),
            feil(svar - 1, "Det er plass til en uke til. $svar uker er ${svar * 7} dager."),
            feil(rest, "Det er dagene som blir til overs."),
        ),
        form = Svarform.Tall(bak = " uker"),
    )
}

/** Alltid inn i neste måned. Februar er ikke med, for da må man vite om det er skuddår. */
private fun datoFram(random: Random): Oppgave {
    val maaned = (Month.entries - Month.FEBRUARY).random(random)
    val lengde = maaned.length(false)
    val antall = random.nextInt(5, 21)
    val dag = random.nextInt(maxOf(1, lengde - antall + 1), lengde)
    // Et vanlig år. Bare dag og måned vises.
    val fra = LocalDate.of(2025, maaned, dag)
    val svar = fra.plusDays(antall.toLong())
    val igjen = lengde - dag
    val stor = storForbokstav(maaned.navn)
    return flervalg(
        type = "datoFram",
        nivaa = Nivaa.TO,
        sporsmal = "Hvilken dato er $antall dager etter ${fra.kort()}?",
        svar = svar.kort(),
        gale = listOf(
            KjentFeil(svar.minusDays(1).kort(), "Det er én dag for lite. Dagen etter ${fra.kort()} er dag nummer 1, og ${maaned.navn} har $lengde dager."),
            KjentFeil(svar.plusDays(1).kort(), "Det er én dag for mye. $stor har $lengde dager."),
            KjentFeil(svar.plusMonths(1).kort(), "Måneden er feil. Etter ${maaned.navn} kommer ${svar.month.navn}."),
        ),
        losning = Losning(
            navn = "Gå til månedsskiftet først",
            hint1 = "Hvor mange dager er det igjen av ${maaned.navn}?",
            hint2 = "$stor har $lengde dager. Hvor mange dager er det fra $dag. til $lengde. ${maaned.navn}?",
            linjer = listOf(
                Linje("$lengde $MINUS $dag = $igjen", "Så mange dager er det til måneden er slutt."),
                Linje("$antall $MINUS $igjen = ${svar.dayOfMonth}", "Resten av dagene tar vi i ${svar.month.navn}."),
                Linje("$antall dager etter ${fra.kort()} er ${svar.kort()}"),
            ),
        ),
        random = random,
        sjekk = Linje("$antall dager før ${svar.kort()} er ${fra.kort()}", "Sjekk ved å telle tilbake."),
    )
}

private fun skuddaar(random: Random): Oppgave {
    val svar = (2004..2096 step 4).toList().random(random)
    // Ett oddetall og to partall, så det ikke holder å se etter et partall.
    val gale = listOf(svar - 2, svar + 2, svar + if (random.nextBoolean()) 1 else -1)
    return flervalg(
        type = "skuddaar",
        nivaa = Nivaa.TO,
        sporsmal = "Hvilket av disse årene er et skuddår?",
        svar = "$svar",
        gale = gale.map { KjentFeil("$it", if (it % 2 == 0) "Et skuddår må kunne deles på 4, og det kan ikke $it. Det holder ikke at det er et partall." else "$it er et oddetall, og kan ikke deles på 4.") },
        losning = Losning(
            navn = "Se på de to siste sifrene",
            hint1 = "Hvor ofte er det skuddår?",
            hint2 = "Det er skuddår hvert fjerde år. Da kan årstallet deles på 4. Det holder å prøve med de to siste sifrene.",
            linjer = listOf(Linje("${svar % 100} : 4 = ${svar % 100 / 4}", "Det går opp, så $svar er et skuddår.")),
        ),
        random = random,
    )
}

private fun ukedagIMaaned(random: Random): Oppgave {
    val maaned = Month.entries.random(random)
    val dag = random.nextInt(1, 8)
    val til = random.nextInt(dag + 8, minOf(dag + 24, maaned.length(false)) + 1)
    val ukedag = DayOfWeek.entries.random(random)
    val dager = til - dag
    val uker = dager / 7
    val rest = dager % 7
    val svar = ukedag.plus(rest.toLong())
    return flervalg(
        type = "ukedagIMaaned",
        nivaa = Nivaa.TO,
        sporsmal = "$dag. ${maaned.navn} er en ${ukedag.navn}. Hvilken ukedag er $til. ${maaned.navn}?",
        svar = svar.navn,
        gale = listOf(-2, -1, 1, 2).shuffled(random).take(3).map { flytt ->
            KjentFeil(svar.plus(flytt.toLong()).navn, "Du er ${antallDager(abs(flytt))} ${if (flytt > 0) "for langt fram" else "for langt tilbake"}. Etter ${antallUker(uker)} er ${if (rest == 0) "du framme" else "det ${antallDager(rest)} igjen å telle"}.")
        },
        losning = Losning(
            navn = "Hopp hele uker",
            hint1 = "Hvor mange dager er det mellom de to datoene?",
            hint2 = "Det er $dager dager. Etter 7, 14 og 21 dager er det samme ukedag igjen. Hvor mange dager er det da igjen å telle?",
            linjer = buildList {
                add(Linje("$til $MINUS $dag = $dager", "Så mange dager er det mellom datoene."))
                add(Linje("$dager $MINUS ${uker * 7} = $rest", "${storForbokstav(antallUker(uker))} er ${uker * 7} dager, og da er det ${ukedag.navn} igjen."))
                add(if (rest == 0) Linje("$til. ${maaned.navn} er en ${svar.navn}", "Det går akkurat opp i hele uker.") else Linje((0..rest).joinToString(" → ") { ukedag.plus(it.toLong()).navn }, "Så teller vi ${antallDager(rest)} til."))
            },
        ),
        random = random,
    )
}

private fun ukenummer(random: Random): Oppgave {
    val mandag = generateSequence { random.dato().let { it.minusDays(it.dayOfWeek.value - 1L) } }.first { it.dayOfMonth <= 14 && it.uke < 48 && it.monthValue > 1 }
    val til = mandag.plusDays(random.nextInt(9, mandag.lengthOfMonth() - mandag.dayOfMonth + 1).toLong())
    val dager = (til.dayOfMonth - mandag.dayOfMonth)
    val uker = dager / 7
    val svar = mandag.uke + uker
    return oppgave(
        type = "ukenummer",
        nivaa = Nivaa.TO,
        sporsmal = "Mandag ${mandag.kort()} ${mandag.year} er i uke ${mandag.uke}. Hvilken uke er ${til.kort()} i?",
        svar = "$svar",
        losninger = listOf(
            Losning(
                navn = "Hopp fra mandag til mandag",
                hint1 = "Hvilken dato er det neste mandag?",
                hint2 = "Mandag ${mandag.plusDays(7).kort()} begynner uke ${mandag.uke + 1}.".takeIf { uker > 1 } ?: "Uka går fra mandag til søndag. Hvilken dato begynner den neste uka?",
                linjer = List(uker) { nr ->
                    val fra = mandag.dayOfMonth + 7 * nr
                    Linje("$fra + 7 = ${fra + 7}", "Mandag ${fra + 7}. ${mandag.month.navn} begynner uke ${mandag.uke + nr + 1}.")
                } + Linje("${storForbokstav(til.kort())} er i uke $svar", if (dager % 7 == 0) "Det er en mandag, og da begynner uka." else "Det er en ${til.ukedag}, før neste mandag."),
            ),
        ),
        sjekk = null,
        kjenteFeil = listOf(
            feil(svar + 1, "Den uka begynner først mandag ${mandag.plusDays(7L * (uker + 1)).kort()}."),
            feil(svar - 1, "Den uka slutter søndag ${mandag.plusDays(7L * uker - 1).kort()}."),
            feil(uker, "Så mange uker er det fram. Legg det til uke ${mandag.uke}."),
        ),
        form = Svarform.Tall(foran = "uke "),
    )
}

/** Uke 1 er den første uka med minst fire dager i det nye året, altså den med årets første torsdag. */
internal val LocalDate.uke: Int
    get() {
        val torsdag = plusDays(4L - dayOfWeek.value)
        return (torsdag.dayOfYear - 1) / 7 + 1
    }

// Nivå 3

/** Er februar med, står årstallet i oppgaven, for da har det noe å si om det er skuddår. */
private fun dagerMellom(random: Random): Oppgave {
    val fra = generateSequence { random.dato() }.first { it.dayOfMonth in 5..it.lengthOfMonth() - 2 && it.monthValue < 11 }
    val hele = if (random.nextInt(3) == 0) listOf(fra.plusMonths(1)) else emptyList()
    val til = fra.withDayOfMonth(1).plusMonths(1L + hele.size).let { it.withDayOfMonth(random.nextInt(2, 29)) }
    val medAar = fra.monthValue <= 2
    val svar = ChronoUnit.DAYS.between(fra, til).toInt()
    val igjen = fra.lengthOfMonth() - fra.dayOfMonth
    val skudd = if (fra.isLeapYear) "${fra.year} er et skuddår" else "${fra.year} er ikke et skuddår"
    fun lengde(maaned: LocalDate) = "${storForbokstav(maaned.month.navn)} har ${maaned.lengthOfMonth()} dager" + if (maaned.month == Month.FEBRUARY) ", for $skudd." else "."
    return oppgave(
        type = "dagerMellom",
        nivaa = Nivaa.TRE,
        sporsmal = "Hvor mange dager er det fra ${fra.kort()} til ${if (medAar) til.langt() else til.kort()}?",
        svar = "$svar",
        losninger = listOf(
            Losning(
                navn = "Gå til månedsskiftet først",
                hint1 = "Hvor mange dager er det igjen av ${fra.month.navn}?",
                hint2 = "${lengde(fra)} Begynn med dagene fra ${fra.dayOfMonth}. til ${fra.lengthOfMonth()}. ${fra.month.navn}.",
                linjer = buildList {
                    add(Linje("${fra.lengthOfMonth()} $MINUS ${fra.dayOfMonth} = $igjen", "Så mange dager er det igjen av ${fra.month.navn}. ${lengde(fra)}"))
                    var sum = igjen
                    for (maaned in hele) add(Linje("$sum + ${maaned.lengthOfMonth()} = ${sum + maaned.lengthOfMonth()}", "Så hele ${maaned.month.navn}. ${lengde(maaned)}")).also { sum += maaned.lengthOfMonth() }
                    add(Linje("$sum + ${til.dayOfMonth} = $svar", "Til slutt dagene i ${til.month.navn}."))
                },
            ),
        ),
        sjekk = null,
        kjenteFeil = listOf(
            feil(svar + 1, "Det er én for mye. Vi teller ikke med dagen vi begynner på. Sjekk også hvor mange dager månedene har."),
            feil(svar - 1, "Det er én for lite. Den siste dagen teller med. Sjekk også hvor mange dager månedene har."),
            feil(igjen, "Det er bare dagene som er igjen av ${fra.month.navn}."),
            feil(abs(fra.dayOfMonth - til.dayOfMonth).coerceAtLeast(1), "Du trakk datoene fra hverandre, men de er ikke i samme måned."),
        ),
        form = Svarform.Tall(bak = " dager"),
    )
}

private fun ukeEn(random: Random): Oppgave {
    val nyttaar = LocalDate.of((2001..2099).random(random), 1, 1)
    val torsdag = nyttaar.forste(DayOfWeek.THURSDAY)
    val svar = torsdag.minusDays(3)
    // Er 1. januar en mandag, er det selve svaret.
    val gale = listOf(svar.minusDays(7), svar.plusDays(7), if (svar == nyttaar) svar.plusDays(1) else nyttaar)
    return flervalg(
        type = "ukeEn",
        nivaa = Nivaa.TRE,
        sporsmal = "1. januar ${nyttaar.year} er en ${nyttaar.ukedag}. Hvilken dato er mandag i uke 1?",
        svar = svar.kort(),
        gale = gale.map {
            KjentFeil(
                it.kort(),
                when {
                    it.dayOfWeek != DayOfWeek.MONDAY -> "Den dagen er en ${it.ukedag}. Uka begynner alltid på en mandag."
                    it < svar -> "Den uka har for få dager i januar. Uke 1 må ha minst fire."
                    else -> "Det er uke 2. Uka før har også minst fire dager i det nye året."
                },
            )
        },
        losning = Losning(
            navn = "Finn den første torsdagen",
            hint1 = "Hvilken dag er midt i uka?",
            hint2 = "Uke 1 er den uka som har årets første torsdag. Hvilken dato er den?",
            linjer = listOf(
                Linje("Den første torsdagen er ${torsdag.kort()}", "1. januar er en ${nyttaar.ukedag}. Uka med den første torsdagen har minst fire dager i det nye året."),
                Linje("Mandagen i den uka er ${svar.kort()}", "Mandag er 3 dager før torsdag." + if (svar.year < nyttaar.year) " Uke 1 kan altså begynne i desember." else ""),
            ),
        ),
        random = random,
    )
}

private fun ukedagNesteAar(random: Random): Oppgave {
    val dag = generateSequence { random.dato() }.first { !(it.monthValue == 2 && it.dayOfMonth == 29) }
    val neste = dag.plusYears(1)
    val dager = ChronoUnit.DAYS.between(dag, neste).toInt()
    val rest = dager - 364
    val skuddag = if (Year.isLeap(dag.year.toLong()) && dag.monthValue <= 2) dag.year else neste.year
    return flervalg(
        type = "ukedagNesteAar",
        nivaa = Nivaa.TRE,
        sporsmal = "${dag.langt()} er en ${dag.ukedag}. Hvilken ukedag er ${neste.langt()}?",
        svar = neste.ukedag,
        gale = listOf(
            KjentFeil(dag.ukedag, "Hele uker gir samme ukedag, men et år er litt mer enn 52 hele uker."),
            if (rest == 1) KjentFeil(neste.plusDays(1).ukedag, "Det ville vært riktig hvis 29. februar var imellom. Det er den ikke her.") else KjentFeil(neste.minusDays(1).ukedag, "Husk skuddagen. 29. februar $skuddag er imellom."),
            KjentFeil(dag.minusDays(1).ukedag, "Ukedagen flytter seg framover, ikke bakover."),
        ),
        losning = Losning(
            navn = "Del året i uker",
            hint1 = "Hvor mange hele uker er det i et år?",
            hint2 = "52 uker er 364 dager. Et år har 365 dager, eller 366 når 29. februar er imellom. Hvor mange dager er det igjen?",
            linjer = listOf(
                Linje("$dager $MINUS 364 = $rest", if (rest == 2) "29. februar $skuddag er imellom, så det er 366 dager." else "29. februar er ikke imellom, så det er 365 dager."),
                Linje((0..rest).joinToString(" → ") { dag.plusDays(it.toLong()).ukedag }, "Ukedagen flytter seg ${antallDager(rest)} framover."),
            ),
        ),
        random = random,
    )
}

private val SEKULAERE_SKUDDAAR = listOf(1600, 2000, 2400, 2800, 3200)
private val VANLIGE_HUNDREAAR = listOf(1700, 1800, 1900, 2100, 2200, 2300, 2500, 2600, 2700, 2900, 3000, 3100)

private fun skuddaarHundre(random: Random): Oppgave {
    val ikke = random.nextBoolean()
    val svar = if (ikke) VANLIGE_HUNDREAAR.random(random) else SEKULAERE_SKUDDAAR.random(random)
    val gale = if (ikke) {
        listOf(SEKULAERE_SKUDDAAR.random(random), svar - 4, svar + 4 * random.nextInt(1, 10))
    } else {
        VANLIGE_HUNDREAAR.shuffled(random).take(3)
    }
    fun hvorfor(aar: Int) = when {
        aar % 400 == 0 -> "$aar kan deles på 400, og er derfor et skuddår."
        aar % 100 == 0 -> "$aar kan deles på 100, men ikke på 400. Derfor er det ikke et skuddår."
        else -> "$aar kan deles på 4 og er ikke et helt hundreår. Derfor er det et skuddår."
    }
    return flervalg(
        type = "skuddaarHundre",
        nivaa = Nivaa.TRE,
        sporsmal = if (ikke) "Hvilket av disse årene er ikke et skuddår?" else "Hvilket av disse årene er et skuddår?",
        svar = "$svar",
        gale = gale.map { KjentFeil("$it", hvorfor(it)) },
        losning = Losning(
            navn = "Se på hundreårene for seg",
            hint1 = "Hvilken regel gjelder for år som slutter på 00?",
            hint2 = "År som kan deles på 100, er bare skuddår hvis de også kan deles på 400.",
            linjer = listOf(
                Linje(if (ikke) "${svar / 100} : 4 går ikke opp" else "${svar / 100} : 4 = ${svar / 400}", "Vi stryker 00 og prøver å dele på 4. ${hvorfor(svar)}"),
            ),
        ),
        random = random,
    )
}
