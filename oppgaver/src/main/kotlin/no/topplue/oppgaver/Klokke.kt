package no.topplue.oppgaver

import java.math.BigDecimal
import kotlin.random.Random
import no.topplue.oppgaver.Farge.ASFALT
import no.topplue.oppgaver.Farge.FORSTE
import no.topplue.oppgaver.Farge.HVIT
import no.topplue.oppgaver.Farge.SVART
import no.topplue.oppgaver.Lag.Flate
import no.topplue.oppgaver.Lag.Skrift
import no.topplue.oppgaver.Lag.Strek

private const val I_TIMEN = 60
private const val I_DOEGNET = 24 * I_TIMEN
private val TIMETALL = listOf("tolv", "ett", "to", "tre", "fire", "fem", "seks", "sju", "åtte", "ni", "ti", "elleve")

/** Et klokkeslett, som antall minutter etter midnatt. */
internal data class Klokkeslett(val minutter: Int) {
    constructor(time: Int, minutt: Int) : this((time * I_TIMEN + minutt).mod(I_DOEGNET))

    val time: Int get() = minutter / I_TIMEN
    val minutt: Int get() = minutter % I_TIMEN

    /** Timen på en klokke med visere, fra 1 til 12. */
    val paaSkiva: Int get() = (time + 11) % 12 + 1
    private val timeord: String get() = TIMETALL[time % 12]
    private val nesteTimeord: String get() = TIMETALL[(time + 1) % 12]

    /** «20.05». Punktum og fire sifre er den vanligste skrivemåten på norsk. */
    fun digitalt(): String = "$time".padStart(2, '0') + "." + "$minutt".padStart(2, '0')

    /** Som [digitalt], men uten null foran. Slik sier vi det når det ikke spiller noen rolle om det er morgen eller kveld. */
    fun kort(): String = "$paaSkiva." + "$minutt".padStart(2, '0')

    operator fun plus(antall: Int) = Klokkeslett((minutter + antall).mod(I_DOEGNET))

    /** Slik vi sier det: «ti på halv ni». Bare for hele fem minutter. */
    fun medOrd(): String = when (minutt) {
        0 -> timeord
        5 -> "fem over $timeord"
        10 -> "ti over $timeord"
        15 -> "kvart over $timeord"
        20 -> "ti på halv $nesteTimeord"
        25 -> "fem på halv $nesteTimeord"
        30 -> "halv $nesteTimeord"
        35 -> "fem over halv $nesteTimeord"
        40 -> "ti over halv $nesteTimeord"
        45 -> "kvart på $nesteTimeord"
        50 -> "ti på $nesteTimeord"
        55 -> "fem på $nesteTimeord"
        else -> error("Vi sier ikke $minutt minutter med ord")
    }

    /** Hvorfor vi sier det slik. */
    fun hvorfor(): String = when (minutt) {
        0 -> "Den lange viseren på 12 betyr hel time."
        5, 10 -> "Det er $minutt minutter siden klokka var $timeord."
        15 -> "Et kvarter er 15 minutter, og det er et kvarter siden klokka var $timeord."
        20, 25 -> "Halv $nesteTimeord er kl. ${copy(minutter = minutter - minutt + 30).kort()}, og det er ${30 - minutt} minutter til."
        30 -> "Halv $nesteTimeord er en halv time før $nesteTimeord, ikke en halv time etter."
        35, 40 -> "Halv $nesteTimeord er kl. ${copy(minutter = minutter - minutt + 30).kort()}, og det er ${minutt - 30} minutter siden."
        45 -> "Et kvarter er 15 minutter, og det er et kvarter til klokka er $nesteTimeord."
        else -> "Det er ${I_TIMEN - minutt} minutter til klokka er $nesteTimeord."
    }

    /** Hvor den korte viseren peker. */
    fun kortViser(): String {
        val neste = paaSkiva % 12 + 1
        return when {
            minutt == 0 -> "på $paaSkiva"
            minutt == 30 -> "midt mellom $paaSkiva og $neste"
            else -> "mellom $paaSkiva og $neste, nærmest ${if (minutt < 30) paaSkiva else neste}"
        }
    }

    val langViser: Int get() = (minutt / 5 + 11) % 12 + 1
}

private fun Random.minutt(fra: Int = 0) = 5 * nextInt(fra / 5, 12)

/** Tre andre klokkeslett, der de vanligste feilene kommer først. */
private fun andreKlokkeslett(tid: Klokkeslett, random: Random, erLik: (Klokkeslett) -> Any): List<Klokkeslett> {
    val speilet = tid + (I_TIMEN - 2 * tid.minutt)
    val byttetVisere = Klokkeslett(if (tid.time >= 12) tid.langViser + 12 else tid.langViser, tid.paaSkiva % 12 * 5)
    val halv = tid + if (tid.minutt < 30) 30 else -30
    val (enTime, annenTime) = listOf(tid + I_TIMEN, tid + -I_TIMEN).shuffled(random)
    return listOf(byttetVisere, enTime, speilet, halv, annenTime)
        .distinctBy(erLik).filter { erLik(it) != erLik(tid) }.take(3)
}

internal fun klokka(random: Random): Oppgave {
    val tid = Klokkeslett(random.nextInt(1, 13) % 12, random.minutt())
    fun feil(galt: Klokkeslett) = KjentFeil(
        galt.medOrd(), "${storForbokstav(galt.medOrd())} er kl. ${galt.kort()}. Da peker den korte viseren ${galt.kortViser()}, og den lange viseren peker på ${galt.langViser}.",
    )
    val minutter = if (tid.minutt == 0) "Den lange viseren peker på 12. Da er det hel time." else "Den lange viseren peker på ${tid.langViser}. Det er 5 minutter mellom tallene, så det er ${tid.minutt} minutter over hel time."
    return flervalg(
        "klokka", Nivaa.EN, "Hva er klokka?", tid.medOrd(), andreKlokkeslett(tid, random) { it.medOrd() }.map(::feil),
        Losning(
            "Se på den lange viseren først", "Hvor peker den lange viseren?", "$minutter Hvor peker den korte?",
            tid.avlesning() + listOf(
                Linje("kl. ${tid.kort()}", "Vi sier «${tid.medOrd()}». ${tid.hvorfor()}"),
            ),
        ),
        random,
    ).copy(bilde = tid.bilde())
}

/** Hvordan man leser av viserne, først minuttene og så timen. */
private fun Klokkeslett.avlesning(): List<Linje> = listOf(
    Linje("Den lange viseren: $langViser", if (minutt == 0) "Det er hel time." else "$langViser · 5 = $minutt, så det er $minutt minutter over hel time."),
    Linje("Den korte viseren: $paaSkiva", if (minutt == 0) "Den peker rett på $paaSkiva." else "Den er på vei fra $paaSkiva til ${paaSkiva % 12 + 1}, så timen er fortsatt $paaSkiva."),
)

/** En klokke med visere. Beskrivelsen sier hvor viserne peker, så den som ikke ser bildet, får den samme oppgaven. */
private fun Klokkeslett.bilde(): Bilde {
    fun strek(fra: Double, til: Double, grader: Double): String {
        val (x1, y1) = paaSirkel(100.0, 100.0, fra, grader)
        val (x2, y2) = paaSirkel(100.0, 100.0, til, grader)
        return "M${tall(x1)} ${tall(y1)} L${tall(x2)} ${tall(y2)}"
    }
    val lag = buildList {
        add(Flate(sirkel(100.0, 100.0, 97.0), ASFALT))
        add(Flate(sirkel(100.0, 100.0, 91.0), HVIT))
        for (minutt in 0 until I_TIMEN) add(Strek(strek(if (minutt % 5 == 0) 80.0 else 85.0, 88.0, minutt * 6.0), SVART, if (minutt % 5 == 0) 2.5 else 1.0))
        add(Strek(strek(0.0, 42.0, paaSkiva * 30.0 + minutt / 2.0), SVART, 8.0))
        add(Strek(strek(0.0, 74.0, minutt * 6.0), FORSTE, 4.5))
        add(Flate(sirkel(100.0, 100.0, 6.0), SVART))
        // Tallene kommer til slutt, så den lange viseren ikke dekker det den peker på.
        for (time in 1..12) {
            val (x, y) = paaSirkel(100.0, 100.0, 66.0, time * 30.0)
            add(Skrift("$time", x, y + 7.0, 14.0, SVART, 30.0))
        }
    }
    return Bilde("En klokke med visere. Den korte viseren peker ${kortViser()}. Den lange viseren peker på $langViser.", Vektortegning(200.0, 200.0, lag))
}

/** Hvor viserne peker, kort nok til et svar. */
private fun Klokkeslett.visere(): String = "den korte viseren ${if (minutt == 0) "på $paaSkiva" else "mellom $paaSkiva og ${paaSkiva % 12 + 1}"}, og den lange på $langViser"

private fun delAvDoegnet(time: Int) = when (time) {
    in 0..5 -> "om natta"
    in 6..8 -> "om morgenen"
    in 9..11 -> "om formiddagen"
    in 12..17 -> "om ettermiddagen"
    else -> "om kvelden"
}

internal fun digitalklokke(random: Random): Oppgave {
    val tid = Klokkeslett(tydeligeTimer.random(random), random.minutt(fra = 5))
    val naar = delAvDoegnet(tid.time)
    val timen = tid.paaSkiva
    val tillegg = tid.tillegg()
    if (random.nextBoolean()) {
        val tolvUnna = tid + I_DOEGNET / 2
        val gale = listOf(tolvUnna) + andreKlokkeslett(tid, random) { it.digitalt() }.take(2)
        return flervalg(
            "digitalklokke", Nivaa.TO, "Klokka er ${tid.medOrd()} $naar. Hva viser en digital klokke?", tid.digitalt(),
            gale.map { galt ->
                KjentFeil(
                    galt.digitalt(),
                    if (galt == tolvUnna) "Kl. ${galt.digitalt()} er ${galt.medOrd()} ${delAvDoegnet(galt.time)}, og ikke $naar." else "Kl. ${galt.digitalt()} er ${galt.medOrd()}, og ikke ${tid.medOrd()}.",
                )
            },
            Losning(
                "Finn klokkeslettet, og så delen av døgnet", "Hvor mange minutter har gått siden forrige hele time?",
                if (tillegg == null) "Timen er $timen. Tell minuttene fram fra hel time." else "${storForbokstav(tid.medOrd())} er kl. ${tid.kort()}. $naar legger du til 12 timer.".replace(". om", ". Om"),
                listOfNotNull(Linje("kl. ${tid.kort()}", "Slik er «${tid.medOrd()}» med tall. ${tid.hvorfor()}"), tillegg, Linje("kl. ${tid.digitalt()}", if (tillegg == null) "Før klokka 12 på dagen er det ingenting å legge til." else null)),
            ),
            random,
        )
    }
    return flervalg(
        "digitalklokke", Nivaa.TO, "En digital klokke viser ${tid.digitalt()}. Hva er klokka?", tid.medOrd(),
        andreKlokkeslett(tid, random) { it.medOrd() }.map { KjentFeil(it.medOrd(), "${storForbokstav(it.medOrd())} er kl. ${it.digitalt()}.") },
        Losning(
            "Finn timen, og så minuttene", if (tillegg == null) "Hvilken time er den på vei mot?" else "Hvilken time er ${tid.time} på en klokke med visere?",
            (if (tillegg == null) "" else "${tid.time} $MINUS 12 = $timen. ") + "Klokka er mellom $timen og ${timen % 12 + 1}, og det er ${tid.minutt} minutter siden den var $timen.",
            listOfNotNull(
                if (tillegg == null) null else Linje("${tid.time} $MINUS 12 = $timen", "Etter klokka 12 på dagen trekker vi fra 12 timer."),
                Linje("kl. ${tid.kort()}", "Vi sier «${tid.medOrd()}». ${tid.hvorfor()}"),
            ),
        ),
        random,
    )
}

/** Timer der alle er enige om hva vi kaller den delen av døgnet. */
private val tydeligeTimer = listOf(6, 7, 8, 13, 14, 15, 16, 18, 19, 20, 21, 22)

private fun Klokkeslett.tillegg() = if (time > 12) Linje("$paaSkiva + 12 = $time", "Etter klokka 12 på dagen legger vi til 12 timer, for døgnet har 24.") else null

internal fun viserTilDigital(random: Random): Oppgave {
    val tid = Klokkeslett(tydeligeTimer.random(random), random.minutt())
    val naar = delAvDoegnet(tid.time)
    val tolvUnna = tid + I_DOEGNET / 2
    val tillegg = tid.tillegg()
    return flervalg(
        "viserTilDigital", Nivaa.TO, "Bildet er tatt $naar. Hva viser en digital klokke da?", tid.digitalt(),
        (listOf(tolvUnna) + andreKlokkeslett(tid, random) { it.digitalt() }.take(2)).map { galt ->
            KjentFeil(
                galt.digitalt(),
                if (galt == tolvUnna) "Viserne står likt, men kl. ${galt.digitalt()} er ${delAvDoegnet(galt.time)}, og ikke $naar."
                else "Kl. ${galt.digitalt()} peker den korte viseren ${galt.kortViser()}, og den lange viseren peker på ${galt.langViser}.",
            )
        },
        Losning(
            "Les av viserne, og så delen av døgnet", "Hvor peker den korte viseren, og hvor peker den lange?",
            (if (tid.minutt == 0) "Den lange viseren peker på 12, så det er hel time." else "Den lange viseren peker på ${tid.langViser}, og ${tid.langViser} · 5 = ${tid.minutt}.") +
                if (tillegg == null) "" else " Husk at bildet er tatt $naar.",
            tid.avlesning() + listOfNotNull(
                tillegg,
                Linje("kl. ${tid.digitalt()}", if (tillegg == null) "Før klokka 12 på dagen er det ingenting å legge til." else null),
            ),
        ),
        random,
    ).copy(bilde = tid.bilde())
}

internal fun digitalTilViser(random: Random): Oppgave {
    val tid = Klokkeslett(random.nextInt(I_DOEGNET / I_TIMEN), random.minutt())
    val gale = andreKlokkeslett(tid, random) { it.visere() }
    // Kl. 00 er tolv på en klokke med visere.
    val trekkFra = if (tid.time > 12) Linje("${tid.time} $MINUS 12 = ${tid.paaSkiva}", "En klokke med visere har bare 12 timer.") else null
    return flervalg(
        "digitalTilViser", Nivaa.TO, "En digital klokke viser ${tid.digitalt()}. Hvilken klokke viser det samme?", tid.visere(),
        gale.map { KjentFeil(it.visere(), "Den klokka viser kl. ${it.kort()}, og det er ${it.medOrd()}.") },
        Losning(
            "Finn hvor viserne skal peke", if (trekkFra == null) "Hvor skal den lange viseren peke?" else "Hvilken time er ${tid.time} på en klokke med visere?",
            (if (trekkFra == null) "" else "${trekkFra.regning}. ") + if (tid.minutt == 0) "Det er hel time. Hvor peker den lange viseren da?" else "Det er 5 minutter mellom tallene på klokka. Hvor er ${tid.minutt} minutter?",
            listOfNotNull(
                trekkFra,
                Linje("Den korte viseren: ${tid.kortViser().removePrefix("på ")}", if (tid.minutt == 0) "Det er hel time, så den peker rett på ${tid.paaSkiva}." else "${if (tid.time == 0) "Time 0 er 12 på en klokke med visere" else "Timen er ${tid.paaSkiva}"}, og viseren er på vei mot ${tid.paaSkiva % 12 + 1}."),
                Linje("Den lange viseren: ${tid.langViser}", if (tid.minutt == 0) "Den peker på 12 når det er hel time." else "${tid.minutt} : 5 = ${tid.langViser}."),
            ),
        ),
        random,
    ).copy(valgbilder = (gale + tid).associate { it.visere() to it.bilde() })
}

/** «1 time og 5 minutter» */
private fun varighet(minutter: Int): String {
    val (timer, rest) = minutter / I_TIMEN to minutter % I_TIMEN
    return listOfNotNull(
        if (timer == 0) null else if (timer == 1) "1 time" else "$timer timer",
        if (rest == 0) null else "$rest minutter",
    ).joinToString(" og ")
}

/** Hva som begynner og varer, og hva vi spør om. */
private val varer = listOf(
    "Filmen begynner" to "varer i" to "Når er den ferdig?",
    "Foreldremøtet begynner" to "varer i" to "Når er det ferdig?",
    "Dugnaden begynner" to "varer i" to "Når er den ferdig?",
    "Toget går" to "bruker" to "Når er det framme?",
    "Bussen går" to "bruker" to "Når er den framme?",
)

/** Klokka passerer alltid en hel time, for det er da man må huske at timen har 60 minutter. */
internal fun tidFram(random: Random): Oppgave {
    val timer = random.nextInt(1, 4)
    val minutter = 5 * random.nextInt(3, 12)
    val start = Klokkeslett(random.nextInt(8, 19), random.tall(5..55) { it % 5 == 0 && it + minutter in I_TIMEN..95 })
    val slutt = start + (timer * I_TIMEN + minutter)
    val sum = start.minutt + minutter
    val rest = sum - I_TIMEN
    val (begynner, sporsmal) = varer.random(random)
    val etterTimene = start + timer * I_TIMEN
    val tilHelTime = I_TIMEN - start.minutt
    val helTime = etterTimene + tilHelTime
    val gale = listOf(
        KjentFeil("${start.time + timer}".padStart(2, '0') + ".$sum", "${if (rest == 0) "60 minutter er en hel time" else "$sum minutter er mer enn en time"}. Etter 59 minutter begynner klokka på en ny time."),
        KjentFeil((slutt + -I_TIMEN).digitalt(), "Du mangler en time. ${start.minutt} minutter og $minutter minutter er $sum minutter, og 60 minutter blir en time til."),
        if (timer == 1) {
            KjentFeil((slutt + I_TIMEN).digitalt(), "Det er en time for mye. Fra kl. ${start.digitalt()} til kl. ${(slutt + I_TIMEN).digitalt()} er det ${varighet((timer + 1) * I_TIMEN + minutter)}.")
        } else {
            KjentFeil((start + minutter).digitalt(), "Det ser ut som du bare la til de $minutter minuttene. Du må legge til $timer timer også.")
        },
    )
    return flervalg(
        "tidFram", Nivaa.TO, "${begynner.first} kl. ${start.digitalt()} og ${begynner.second} ${varighet(timer * I_TIMEN + minutter)}. $sporsmal", slutt.digitalt(), gale,
        Losning(
            "Gå i steg til neste hele time", "Hva er klokka når det har gått ${varighet(timer * I_TIMEN)}?", "Da er klokka ${etterTimene.digitalt()}. Hvor mange av de $minutter minuttene går med til neste hele time?",
            listOfNotNull(
                Linje("kl. ${start.digitalt()} → kl. ${etterTimene.digitalt()}", "Vi går ${varighet(timer * I_TIMEN)} fram."),
                Linje("kl. ${etterTimene.digitalt()} → kl. ${helTime.digitalt()}", "Vi går $tilHelTime minutter fram, til hel time."),
                if (rest == 0) null else Linje("kl. ${helTime.digitalt()} → kl. ${slutt.digitalt()}", "Vi går $rest minutter fram. $tilHelTime + $rest = $minutter, så nå er alle minuttene med."),
            ),
        ),
        random,
    ).copy(
        andreMaater = listOf(
            Losning(
                "Legg sammen minuttene for seg", "Hvor mange minutter blir det til sammen?", "${start.minutt} + $minutter = $sum. ${if (rest == 0) "Hvor mange timer er det?" else "Hvor mye er det mer enn en time?"}",
                listOf(
                    Linje("${start.minutt} min + $minutter min = $sum min", "Vi legger sammen minuttene."),
                    if (rest == 0) Linje("60 min = 1 time", "Det blir en time til, og ingen minutter igjen.") else Linje("$sum min $MINUS 60 min = $rest min", "60 minutter blir en time til."),
                    Linje("${start.time} + $timer + 1 = ${slutt.time}", "Vi legger sammen timene, med den ekstra."),
                    Linje("kl. ${slutt.digitalt()}"),
                ),
            ),
        ),
    )
}

private val reiser = listOf(
    "Toget går kl. %s og er framme kl. %s. Hvor lang tid tar turen?",
    "Bussen går kl. %s og er framme kl. %s. Hvor lang tid tar turen?",
    "Kampen begynner kl. %s og er ferdig kl. %s. Hvor lenge varer den?",
    "Butikken åpner kl. %s og stenger kl. %s. Hvor lenge er den åpen?",
)

/** Det er alltid færre minutter i slutten enn i starten, så man ikke kan trekke fra timer og minutter hver for seg. */
internal fun tidMellom(random: Random): Oppgave {
    val fra = Klokkeslett(random.nextInt(7, 17), 5 * random.nextInt(5, 12))
    val til = Klokkeslett(fra.time + random.nextInt(2, 6), random.tall(5..(fra.minutt - 5)) { it % 5 == 0 })
    val svar = til.minutter - fra.minutter
    val tilHel = I_TIMEN - fra.minutt
    val foerst = fra + tilHel
    val hele = Klokkeslett(til.time, 0)
    val timer = til.time - fra.time
    val gale = listOf(
        KjentFeil(varighet(timer * I_TIMEN + fra.minutt - til.minutt), "Det ser ut som du trakk ${til.minutt} fra ${fra.minutt}. Minuttene skal telles fra kl. ${fra.digitalt()} og framover."),
        KjentFeil(varighet(svar + I_TIMEN), "Det er en time for mye. Fra kl. ${fra.digitalt()} går det bare $tilHel minutter før klokka er ${foerst.digitalt()}."),
        // «2 timer og 65 minutter» er det man får når man regner med tall i stedet for tid.
        KjentFeil("${varighet((svar / I_TIMEN) * I_TIMEN)} og ${svar % I_TIMEN + 40} minutter", "Det ser ut som du regnet med 100 minutter i en time. Det er 60."),
        KjentFeil(varighet(svar - I_TIMEN), "Du mangler en time. Fra kl. ${foerst.digitalt()} til kl. ${hele.digitalt()} er det ${varighet(hele.minutter - foerst.minutter)}."),
    ).distinctBy { it.svar }.filter { it.svar != varighet(svar) }.take(3)
    return flervalg(
        "tidMellom", Nivaa.TRE, reiser.random(random).format(fra.digitalt(), til.digitalt()), varighet(svar), gale,
        Losning(
            "Gå via hele timer", "Hvor lenge er det til neste hele time?", "Fra kl. ${fra.digitalt()} til kl. ${foerst.digitalt()} er det $tilHel minutter. Tell så hele timer.",
            listOf(
                Linje("kl. ${fra.digitalt()} → kl. ${foerst.digitalt()}", "Det tar $tilHel minutter til hel time."),
                Linje("kl. ${foerst.digitalt()} → kl. ${hele.digitalt()}", "Det tar ${varighet(hele.minutter - foerst.minutter)}."),
                Linje("kl. ${hele.digitalt()} → kl. ${til.digitalt()}", "Det tar ${til.minutt} minutter."),
                Linje("$tilHel min + ${til.minutt} min = ${tilHel + til.minutt} min", "Til sammen blir det ${varighet(svar)}."),
            ),
        ),
        random,
    )
}

/** Tid i en minste enhet: [en] og [flere] er den store enheten i entall og flertall. */
private class Tidsenhet(val en: String, val flere: String, val liten: String, val kort: String, val antall: Int, val galt: Int, val forklaring: String)

private val tidsenheter = listOf(
    Tidsenhet("time", "timer", "minutter", "min", 60, 100, "Det ser ut som du regnet med 100 minutter i en time. Det er 60."),
    Tidsenhet("minutt", "minutter", "sekunder", "s", 60, 100, "Det ser ut som du regnet med 100 sekunder i ett minutt. Det er 60."),
    Tidsenhet("døgn", "døgn", "timer", "timer", 24, 12, "Det ser ut som du regnet med 12 timer i et døgn. Klokka går rundt to ganger, så det er 24."),
)

internal fun timerOgMinutter(random: Random): Oppgave {
    val e = if (random.nextInt(3) > 0) tidsenheter[0] else tidsenheter.random(random)
    val antall = random.nextInt(if (e.antall == 60) 1 else 2, 5)
    val ekstra = if (e.antall == 60 && (antall == 1 || random.nextBoolean())) 5 * random.nextInt(1, 12) else 0
    val hele = antall * e.antall
    val svar = hele + ekstra
    val stor = if (antall == 1) "1 ${e.en}" else "$antall ${e.flere}"
    val losning = Losning(
        "Gjør om de hele først", "Hvor mange ${e.liten} er det i ${if (e.en == "time") "en time" else "ett ${e.en}"}?",
        "Det er ${e.antall}. " + if (antall == 1) "Hva mangler du da?" else "Hvor mye blir $antall slike?",
        listOfNotNull(
            Linje("1 ${e.en} = ${e.antall} ${e.kort}"),
            if (antall == 1) null else Linje("$antall · ${e.antall} ${e.kort} = $hele ${e.kort}", "Så mye er $stor."),
            if (ekstra == 0) null else Linje("$hele ${e.kort} + $ekstra ${e.kort} = $svar ${e.kort}", "Så legger vi til de $ekstra."),
        ),
    )
    return oppgave(
        "timerOgMinutter", Nivaa.EN, "Hvor mange ${e.liten} er $stor${if (ekstra == 0) "" else " og $ekstra ${e.liten}"}?", "$svar", listOf(losning),
        Linje("$svar ${e.kort} $MINUS ${svar - e.antall} ${e.kort} = 1 ${e.en}", "Sjekk: Tar vi bort alt utenom ${if (e.en == "time") "en time" else "ett ${e.en}"}, er det ${e.antall} igjen."),
        listOf(
            feil(antall * e.galt + ekstra, e.forklaring),
            feil(hele, "Du mangler de $ekstra i tillegg."),
            feil(antall + ekstra, if (ekstra > 0) "Det ser ut som du la sammen $antall og $ekstra. Du må gjøre om til ${e.liten} først." else "Tallet er det samme, men du skal gjøre om til ${e.liten}."),
            feil(antall * 10 + ekstra, "Det ser ut som du ganget med 10. Du må gange med ${e.antall}."),
        ),
        form = Svarform.Tall(bak = " ${e.liten}"),
    )
}

/** Deler av en time som er lette å finne, i hundredeler. */
private val deler = listOf(10, 20, 25, 25, 30, 40, 50, 50, 60, 70, 75, 75, 80, 90)

private fun minutter(antall: Int) = if (antall == 1) "1 minutt" else "$antall minutter"

internal fun timerMedKomma(random: Random): Oppgave {
    val hele = random.nextInt(0, 4)
    val del = deler.random(random)
    val minutter = del * I_TIMEN / 100
    val svar = hele * I_TIMEN + minutter
    val timer = BigDecimal.valueOf(100L * hele + del, 2).norsk()
    val deltall = BigDecimal.valueOf(del.toLong(), 2).norsk()
    val (hvorfor, slik) = when (del) {
        25 -> "0,25 er en firedel." to "60 : 4 = 15."
        50 -> "0,5 er en halv." to "60 : 2 = 30."
        75 -> "0,75 er tre firedeler." to "60 : 4 = 15, og 3 · 15 = 45."
        10 -> "0,1 er en tidel." to "60 : 10 = 6."
        else -> "0,1 timer er 6 minutter." to "${del / 10} · 6 = $minutter."
    }
    if (random.nextBoolean()) return oppgave(
        "timerMedKomma", Nivaa.TRE, "Hvor mange minutter er $timer timer?", "$svar",
        listOf(
            Losning(
                "Gjør om delen av timen for seg", if (hele == 0) "Hvor stor del av en time er $deltall?" else "Hvor mange minutter er $deltall timer?",
                "$hvorfor En time har 60 minutter." + if (hele == 0) "" else " Husk de hele timene også.",
                if (hele == 0) {
                    listOf(Linje("$deltall · 60 min = $minutter min", "$hvorfor $slik"))
                } else {
                    listOf(
                        Linje("$hele · 60 min = ${hele * I_TIMEN} min", "Først de hele timene."),
                        Linje("$deltall · 60 min = $minutter min", "$hvorfor $slik"),
                        Linje("${hele * I_TIMEN} min + $minutter min = $svar min", "Til slutt legger vi sammen."),
                    )
                },
            ),
        ),
        Linje("$svar : 60 = $timer", "Sjekk med motsatt regneart."),
        listOf(
            feil(hele * I_TIMEN + del, "Det ser ut som du leste $deltall timer som ${minutter(del)}. $hvorfor $slik"),
            feil(100 * hele + del, "Det ser ut som du regnet med 100 minutter i en time. Det er 60."),
            feil(hele * I_TIMEN + del / 10, "Det ser ut som du leste $deltall timer som ${minutter(del / 10)}. $hvorfor $slik"),
            feil(hele * I_TIMEN, "Du mangler $deltall timer."),
        ),
        form = Svarform.Tall(bak = " minutter"),
    )
    return oppgave(
        "timerMedKomma", Nivaa.TRE, "Hvor mange timer er $svar minutter?", timer,
        listOf(
            Losning(
                "Finn de hele timene først", if (hele == 0) "Hvor stor del av en time er $minutter minutter?" else "Hvor mange hele timer er det i $svar minutter?",
                if (hele == 0) "En time har 60 minutter. Del $minutter på 60." else "$svar $MINUS ${hele * I_TIMEN} = $minutter. Hvor stor del av en time er det?",
                listOfNotNull(
                    if (hele == 0) null else Linje("$svar min = ${hele * I_TIMEN} min + $minutter min", if (hele == 1) "60 minutter er en hel time." else "${hele * I_TIMEN} minutter er $hele hele timer."),
                    Linje("$minutter : 60 = $deltall", if (del in listOf(25, 50, 75)) "$slik $hvorfor" else "6 minutter er 0,1 timer, og $minutter : 6 = ${del / 10}."),
                    if (hele == 0) null else Linje("$hele + $deltall = $timer", "Til slutt legger vi sammen."),
                ),
            ),
        ),
        Linje("$timer · 60 min = $svar min", "Sjekk med motsatt regneart."),
        listOf(
            KjentFeil(BigDecimal.valueOf(100L * hele + minutter, 2), "Det ser ut som du skrev $minutter minutter som ${BigDecimal.valueOf(minutter.toLong(), 2).norsk()} timer. Timen har 60 minutter, ikke 100."),
            KjentFeil(BigDecimal.valueOf(10L * hele + minutter / 10, 1), "Det ser ut som du skrev $minutter minutter som ${tideler(minutter / 10).norsk()} timer. Del på 60 for å finne delen av en time."),
            KjentFeil(BigDecimal.valueOf(svar.toLong(), 2), "Det ser ut som du delte på 100. En time har 60 minutter."),
            feil(hele, "Du mangler $minutter minutter."),
        ),
        form = Svarform.Tall(bak = " timer"),
    )
}
