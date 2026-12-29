package no.topplue.oppgaver

import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.random.Random
import no.topplue.oppgaver.Lag.Flate
import no.topplue.oppgaver.Lag.Skrift
import no.topplue.oppgaver.Lag.Strek

internal val funksjoner: Map<Nivaa, List<Oppgavelager>> = mapOf(
    Nivaa.EN to listOf(::koordinater, ::funksjonsverdi, ::leseGraf),
    Nivaa.TO to listOf(::leddeneIFormelen, ::stigningIGraf, ::finnXIFunksjon, ::formelFraTekst),
    Nivaa.TRE to listOf(::stigningToPunkter, ::nullpunkt, ::skjaeringspunkt, ::grafTilFormel),
)

/** Den lineære funksjonen y = ax + b. */
private data class Linjefunksjon(val a: Int, val b: Int) {
    operator fun invoke(x: Int): Int = a * x + b

    /** «2 · 4 + 3», eller bare «4 + 3» når stigningstallet er 1. */
    fun innsatt(x: Int): String = (when (a) { 1 -> ""; -1 -> "$MINUS"; else -> "${a.norsk()} · " }) + (if (a == 1) x.norsk() else iParentes(x)) + ledd(b)

    /** «2x + 3» */
    override fun toString(): String = medX(a) + if (b == 0) "" else ledd(b)
}

private fun medX(a: Int): String = when (a) { 1 -> "x"; -1 -> "${MINUS}x"; else -> "${a.norsk()}x" }

private data class Koordinat(val x: Int, val y: Int) {
    override fun toString(): String = "(${x.norsk()}, ${y.norsk()})"
}

private fun Random.utenNull(omraade: IntRange): Int = omraade.filter { it != 0 }.random(this)

private fun omFortegn(svar: Int) = feil(-svar, "Tallet er riktig uten fortegn, men fortegnet er feil.")

// Tegningen

private const val RUTE = 18.0
private const val KANT = 10.0

/** Plass til tallene når aksene ligger helt i kanten av rutenettet. */
private const val TALLKANT = 18.0

/** Så langt fra linja må midten av et tall være for at linja ikke skal gå gjennom det. */
private const val LUFT_TIL_LINJA = 5.0
private const val HALV_TALLHOYDE = 2.3

/** Et tall på en av aksene, med midten i ([x], [y]). */
private class Aksetall(val verdi: Int, val x: Double, val y: Double, val bredde: Double)

/** Et rutenett der hver rute er 1, med tall på aksene. Linja er klippet til rutenettet. */
private fun koordinatsystem(omraade: IntRange, beskrivelse: String, linje: Linjefunksjon? = null, punkter: Map<String, Koordinat> = emptyMap()): Bilde {
    val storrelse = (omraade.last - omraade.first) * RUTE
    val start = if (omraade.first == 0) TALLKANT else KANT
    val side = storrelse + start + KANT
    fun x(verdi: Double) = start + (verdi - omraade.first) * RUTE
    fun y(verdi: Double) = side - x(verdi)
    fun strek(x1: Double, y1: Double, x2: Double, y2: Double) = "M${tall(x(x1))} ${tall(y(y1))} L${tall(x(x2))} ${tall(y(y2))}"
    val (fra, til) = omraade.first.toDouble() to omraade.last.toDouble()

    /** Hvor langt det er fra linja til et tall. Uten negative tall på aksene står tallene utenfor rutenettet, og der er det ingen linje. */
    fun avstand(t: Aksetall) = if (linje == null || omraade.first == 0) Double.MAX_VALUE else abs(linje.a * (t.x - x(0.0)) + t.y - y(linje.b.toDouble())) / hypot(linje.a.toDouble(), 1.0)

    // Tallene står til venstre for y-aksen og under x-aksen. Går linja gjennom et tall, flytter vi det over på den andre siden
    // av aksen, eller litt bort til siden når linja krysser aksen akkurat der.
    val tallene = omraade.filter { it != 0 && it != omraade.last }.flatMap { v ->
        val bredde = if (v < 0) 11.0 else 6.5
        val ut = 2.4 + bredde / 2
        fun paaX(bort: Double, ned: Double) = Aksetall(v, x(v.toDouble()) + bort, y(0.0) + ned, bredde)
        fun paaY(bort: Double, ned: Double) = Aksetall(v, x(0.0) + bort, y(v.toDouble()) + ned, bredde)
        listOf(listOf(paaX(0.0, 7.0), paaX(0.0, -6.0), paaX(6.0, 7.0), paaX(-6.0, 7.0)), listOf(paaY(-ut, 0.0), paaY(ut, 0.0), paaY(-ut, 5.0), paaY(-ut, -5.0)))
            .map { plasser -> plasser.firstOrNull { avstand(it) >= LUFT_TIL_LINJA } ?: plasser.maxBy { avstand(it).roundToInt() } }
    }
    val lag = buildList {
        add(Flate(rektangel(0.0, 0.0, side, side, 8.0), Farge.HVIT))
        for (v in omraade) if (v != 0) {
            add(Strek(strek(v.toDouble(), fra, v.toDouble(), til), Farge.FORTAU, 0.8))
            add(Strek(strek(fra, v.toDouble(), til, v.toDouble()), Farge.FORTAU, 0.8))
        }
        add(Strek(strek(fra, 0.0, til, 0.0), Farge.SVART, 1.4))
        add(Strek(strek(0.0, fra, 0.0, til), Farge.SVART, 1.4))
        add(Flate("M${tall(x(til) + 6)} ${tall(y(0.0))} l-6 -3.5 v7 Z", Farge.SVART))
        add(Flate("M${tall(x(0.0))} ${tall(y(til) - 6)} l-3.5 6 h7 Z", Farge.SVART))
        // Den hvite bunnen skjuler rutene bak tallene. Den ligger under linja, så linja alltid er hel.
        for (t in tallene) add(Flate(rektangel(t.x - t.bredde / 2, t.y - 4.1, t.bredde, 8.2), Farge.HVIT))
        if (linje != null) {
            // Der linja går ut av rutenettet, enten i siden eller oppe og nede.
            val ender = listOf(fra, til).map { kant -> kant to linje.a * kant + linje.b } + listOf(fra, til).map { kant -> (kant - linje.b) / linje.a to kant }
            val (start, slutt) = ender.filter { (a, b) -> a in fra..til && b in fra..til }.distinct().sortedBy { it.first }.let { it.first() to it.last() }
            add(Strek(strek(start.first, start.second, slutt.first, slutt.second), Farge.FORSTE, 2.6))
        }
        for (t in tallene) add(Skrift(t.verdi.norsk(), t.x, t.y + HALV_TALLHOYDE, 6.2, Farge.ASFALT, 11.0))
        add(Skrift("x", x(til) - 1, y(0.0) + 10, 7.5, Farge.SVART, RUTE))
        add(Skrift("y", x(0.0) - 8, y(til) + 4, 7.5, Farge.SVART, RUTE))
        for ((navn, p) in punkter) {
            add(Flate(sirkel(x(p.x.toDouble()), y(p.y.toDouble()), 3.6), Farge.ROED))
            add(Skrift(navn, x(p.x.toDouble()) + 8, y(p.y.toDouble()) - 4, 8.0, Farge.ROED, RUTE))
        }
    }
    return Bilde(beskrivelse, Vektortegning(side, side, lag))
}

private fun gaarGjennom(en: Koordinat, to: Koordinat) = "Et koordinatsystem med en rett linje. Linja går gjennom punktene $en og $to."

/** En linje som er lett å lese av der x er 0 og 1. */
private fun Random.linjeIGraf(): Linjefunksjon = generateSequence { Linjefunksjon(utenNull(-3..3), nextInt(-3, 4)) }.first { it(1) in -4..4 }

private fun Linjefunksjon.graf() = koordinatsystem(-5..5, gaarGjennom(Koordinat(0, b), Koordinat(1, this(1))), this)

// Nivå 1

private fun koordinater(random: Random): Oppgave {
    val p = generateSequence { Koordinat(random.utenNull(-4..4), random.utenNull(-4..4)) }.first { abs(it.x) != abs(it.y) }
    val byttet = Koordinat(p.y, p.x)
    val speilet = if (random.nextBoolean()) Koordinat(-p.x, p.y) else Koordinat(p.x, -p.y)
    val begge = Koordinat(speilet.y, speilet.x)
    val bort = "${abs(p.x)} til ${if (p.x > 0) "høyre" else "venstre"}"
    val opp = "${abs(p.y)} ${if (p.y > 0) "opp" else "ned"}"
    val losning = Losning(
        navn = "Først bortover, så opp eller ned",
        hint1 = "Hvilken vei går x-aksen, og hvilken vei går y-aksen?",
        hint2 = "Start der aksene møtes. Det første tallet sier hvor langt du går til siden, og det andre hvor langt du går opp eller ned.",
        linjer = listOf(Linje("$bort, og $opp", "Til venstre og nedover er tallene negative."), Linje("Punktet er $p", "x-koordinaten står først, og y-koordinaten står sist.")),
    )
    if (random.nextBoolean()) {
        return flervalg(
            "koordinater", Nivaa.EN, "Hvilke koordinater har punktet A?", "$p",
            listOf(
                KjentFeil("$byttet", "Du har byttet om tallene. x-koordinaten står først."),
                KjentFeil("$speilet", "Se på fortegnet. Punktet ligger $bort og $opp."),
                KjentFeil("$begge", "Du har byttet om tallene, og ett av fortegnene er feil."),
            ),
            losning, random,
        ).copy(bilde = koordinatsystem(-5..5, "Et koordinatsystem. Punktet A ligger $bort og $opp fra der aksene møtes.", punkter = mapOf("A" to p)))
    }
    val plasser = listOf(p, byttet, speilet, begge).shuffled(random)
    val navn = listOf("A", "B", "C", "D")
    val punkter = navn.zip(plasser).toMap()
    return flervalg(
        "koordinater", Nivaa.EN, "Hvilket punkt har koordinatene $p?", navn[plasser.indexOf(p)],
        punkter.filterValues { it != p }.map { (n, q) ->
            KjentFeil(n, "$n har koordinatene $q. " + if (q == speilet) "Se på fortegnet." else "Det første tallet er x, og det sier hvor langt du går til siden.")
        },
        losning, random,
    ).copy(
        form = Svarform.Valg(navn),
        bilde = koordinatsystem(
            -5..5,
            "Et koordinatsystem med fire punkter. " + punkter.map { (n, q) ->
                "$n ligger ${abs(q.x)} til ${if (q.x > 0) "høyre" else "venstre"} og ${abs(q.y)} ${if (q.y > 0) "opp" else "ned"}."
            }.joinToString(" "),
            punkter = punkter,
        ),
    )
}

private fun funksjonsverdi(random: Random): Oppgave {
    val x = random.nextInt(2, 8)
    val f = generateSequence { Linjefunksjon(random.nextInt(2, 8), random.utenNull(-9..9)) }.first { it(x) > 0 }
    return oppgave(
        type = "funksjonsverdi",
        nivaa = Nivaa.EN,
        sporsmal = "f(x) = $f. Hva er f($x)?",
        svar = "${f(x)}",
        losninger = listOf(
            Losning(
                navn = "Sett inn tallet for x",
                hint1 = "Hva skal stå der det står x i formelen?",
                hint2 = "f($x) betyr at x er $x. ${f.a}x er ${f.a} · x, så bytt ut x med $x.",
                linjer = listOf(
                    Linje("f($x) = ${f.a} · $x${ledd(f.b)}", "Vi bytter ut x med $x."),
                    Linje("f($x) = ${f.a * x}${ledd(f.b)}", "Vi ganger før vi legger sammen eller trekker fra."),
                    Linje("f($x) = ${f(x)}"),
                ),
            ),
        ),
        sjekk = null,
        kjenteFeil = listOf(
            feil(f.a * x, "Husk resten av formelen. ${if (f.b > 0) "Du må legge til ${f.b}." else "Du må trekke fra ${-f.b}."}"),
            feil(f.a * 10 + x + f.b, "${f.a}x betyr ${f.a} · $x, ikke tallet ${f.a}$x."),
            feil(f.a + x + f.b, "${f.a}x betyr ${f.a} · $x, ikke ${f.a} + $x."),
            feil(f.a * (x + f.b), "Du må gange ${f.a} med $x før du gjør resten."),
        ),
        form = Svarform.Tall(foran = "f($x) = "),
    )
}

private val FORSTE_KVADRANT = 0..9

/** Bare første kvadrant, og enten y når vi kjenner x, eller omvendt. */
private fun leseGraf(random: Random): Oppgave {
    val f = generateSequence { Linjefunksjon(listOf(-2, -1, 1, 2).random(random), random.nextInt(0, 10)) }
        .first { g -> g != Linjefunksjon(1, 0) && FORSTE_KVADRANT.count { g(it) in FORSTE_KVADRANT } >= 4 }
    val punkter = FORSTE_KVADRANT.map { Koordinat(it, f(it)) }.filter { it.y in FORSTE_KVADRANT }
    val p = punkter.filter { it.x in 1..8 && it.y in 1..8 }.random(random)
    val (en, to) = (punkter - p).let { it.first() to it.last() }
    val finnY = random.nextBoolean()
    val (kjent, ukjent) = if (finnY) "x" to "y" else "y" to "x"
    val (kjentTall, svar) = if (finnY) p.x to p.y else p.y to p.x
    // Leser man fra feil akse, får man tallet som hører til den andre veien.
    val feilVei = punkter.firstOrNull { (if (finnY) it.y else it.x) == kjentTall }?.let { if (finnY) it.x else it.y }
    return oppgave(
        type = "leseGraf",
        nivaa = Nivaa.EN,
        sporsmal = "Hva er $ukjent når $kjent er $kjentTall?",
        svar = "$svar",
        losninger = listOf(
            Losning(
                navn = "Gå til linja, og så til den andre aksen",
                hint1 = "Hvor finner du $kjentTall på $kjent-aksen?",
                hint2 = if (finnY) "Gå rett opp fra $kjentTall på x-aksen til du treffer linja. Gå så rett bort til y-aksen." else "Gå rett bort fra $kjentTall på y-aksen til du treffer linja. Gå så rett ned til x-aksen.",
                linjer = listOf(Linje("Linja går gjennom $p", "Det første tallet er x, og det andre er y."), Linje("Når $kjent er $kjentTall, er $ukjent $svar")),
            ),
        ),
        sjekk = null,
        kjenteFeil = listOfNotNull(
            feilVei?.let { feil(it, "Du har lest av $kjent når $ukjent er $kjentTall. Begynn på $kjent-aksen.") },
            feil(svar + 1, "Du er nesten der. Følg rutene nøye fra linja til $ukjent-aksen."),
            feil(svar - 1, "Du er nesten der. Følg rutene nøye fra linja til $ukjent-aksen."),
        ),
        form = Svarform.Tall(foran = "$ukjent = "),
    ).copy(bilde = koordinatsystem(FORSTE_KVADRANT, gaarGjennom(en, to), f))
}

// Nivå 2

private fun leddeneIFormelen(random: Random): Oppgave {
    val f = generateSequence { Linjefunksjon(random.utenNull(-9..9), random.utenNull(-9..9)) }.first { abs(it.a) != abs(it.b) && abs(it.a) > 1 }
    val snudd = random.nextBoolean()
    val formel = if (snudd) f.b.norsk() + (if (f.a > 0) " + " else " $MINUS ") + "${abs(f.a)}x" else "$f"
    val stigning = random.nextBoolean()
    val (navn, annet) = if (stigning) "stigningstallet" to "konstantleddet" else "konstantleddet" to "stigningstallet"
    val svar = if (stigning) f.a else f.b
    return oppgave(
        type = "leddeneIFormelen",
        nivaa = Nivaa.TO,
        sporsmal = "Hva er $navn i y = $formel?",
        svar = svar.norsk(),
        losninger = listOf(
            Losning(
                navn = "Se etter x",
                hint1 = if (stigning) "Hvilket tall er ganget med x?" else "Hvilket ledd er uten x?",
                hint2 = (if (stigning) "Stigningstallet er tallet foran x. Det sier hvor mye y øker når x øker med 1." else "Konstantleddet er det samme uansett hva x er. Det er der linja krysser y-aksen.") + " Husk fortegnet.",
                linjer = listOf(
                    Linje("y = $formel", if (snudd) "Rekkefølgen på leddene har ikke noe å si." else "Stigningstallet er tallet foran x. Konstantleddet står alene."),
                    Linje("${storForbokstav(navn)} er ${svar.norsk()}", if (svar < 0) "Minustegnet hører med til tallet." else null),
                ),
            ),
        ),
        sjekk = null,
        kjenteFeil = listOf(
            feil(if (stigning) f.b else f.a, "Det er $annet. " + if (stigning) "Stigningstallet står foran x." else "Konstantleddet står uten x."),
            feil(-svar, "Se på tegnet foran tallet. Det hører med."),
        ),
        form = Svarform.Tall(Ekstratast.MINUS),
    )
}

private fun stigningIGraf(random: Random): Oppgave {
    val f = random.linjeIGraf()
    val (en, to) = Koordinat(0, f.b) to Koordinat(1, f(1))
    return oppgave(
        type = "stigningIGraf",
        nivaa = Nivaa.TO,
        sporsmal = "Hva er stigningstallet til linja?",
        svar = f.a.norsk(),
        losninger = listOf(
            Losning(
                navn = "Gå én rute bortover",
                hint1 = "Hvor mye øker eller minker y når x øker med 1?",
                hint2 = "Begynn der linja krysser y-aksen, i $en. Gå én rute til høyre. Hvor mange ruter må du opp eller ned for å treffe linja igjen?",
                linjer = listOf(
                    Linje("Fra $en til $to", "x øker med 1."),
                    Linje("${f(1).norsk()} $MINUS ${iParentes(f.b)} = ${f.a.norsk()}", if (f.a > 0) "Så mye øker y, og det er stigningstallet." else "y minker, så stigningstallet er negativt."),
                ),
            ),
        ),
        sjekk = null,
        kjenteFeil = listOf(
            feil(-f.a, if (f.a > 0) "Linja går oppover mot høyre, så stigningstallet er positivt." else "Linja går nedover mot høyre, så stigningstallet er negativt."),
            feil(f.b, "Det er konstantleddet, altså der linja krysser y-aksen."),
            feil(f(1), "Det er y når x er 1. Stigningstallet er hvor mye y endrer seg."),
        ),
        form = Svarform.Tall(Ekstratast.MINUS),
    ).copy(bilde = f.graf())
}

/** Trinnene fra ax + b = c til x. */
private fun losLikning(f: Linjefunksjon, c: Int, forste: String): List<Linje> = buildList {
    val x = (c - f.b) / f.a
    add(Linje("$f = ${c.norsk()}", forste))
    add(Linje("${medX(f.a)} = ${(c - f.b).norsk()}", if (f.b > 0) "Vi trekker fra ${f.b} på begge sider." else "Vi legger til ${-f.b} på begge sider."))
    if (f.a != 1) add(Linje("x = ${x.norsk()}", "Vi deler på ${f.a.norsk()} på begge sider."))
}

private fun finnXIFunksjon(random: Random): Oppgave {
    val f = Linjefunksjon(random.nextInt(2, 8), random.utenNull(-9..9))
    val x = random.utenNull(-4..9)
    val c = f(x)
    return oppgave(
        type = "finnXIFunksjon",
        nivaa = Nivaa.TO,
        sporsmal = "f(x) = $f. Hva er x når f(x) er ${c.norsk()}?",
        svar = x.norsk(),
        losninger = listOf(
            Losning(
                navn = "Lag en likning",
                hint1 = "Hvilken del av oppgaven er ${c.norsk()}, x eller hele f(x)?",
                hint2 = "f(x) er ${c.norsk()}, så $f skal bli ${c.norsk()}. Løs det som en likning.",
                linjer = losLikning(f, c, "Vi setter f(x) lik ${c.norsk()}."),
            ),
        ),
        sjekk = Linje("${f.a} · ${iParentes(x)}${ledd(f.b)} = ${c.norsk()}", "Vi setter inn ${x.norsk()} for x. Det stemmer."),
        kjenteFeil = listOf(
            feil(f(c), "Du satte inn ${c.norsk()} for x. Men ${c.norsk()} er svaret på hele formelen, og x er ukjent."),
            feil(c - f.b, "Du har funnet ${f.a}x. Nå må du dele på ${f.a}."),
            omFortegn(x),
        ).filter { it.svar.length <= 6 },
        form = Svarform.Tall(Ekstratast.MINUS, foran = "x = "),
    )
}

/** Teksten med a og b, hva x er, og hva som skjer for hver x. Blir det mindre for hver gang, er [ned] sann. */
private class Formelsituasjon(val tekst: (Int, Int) -> String, val a: IntProgression, val b: IntProgression, val fast: (Int) -> String, val perX: (Int) -> String, val ned: Boolean = false)

private val FORMELSITUASJONER = listOf(
    Formelsituasjon({ a, b -> "En drosjetur koster $b kr i startpris og $a kr per kilometer. Turen er x kilometer og koster y kr." }, 12..28 step 2, 50..120 step 10, { "Startprisen på $it kr betaler du uansett." }, { "$it kr for hver kilometer" }),
    Formelsituasjon({ a, b -> "Du har $b kr og sparer $a kr i uka. Etter x uker har du y kr." }, 50..150 step 10, 200..900 step 100, { "De $it kronene har du fra før." }, { "$it kr for hver uke" }),
    Formelsituasjon({ a, b -> "Å leie en sykkel koster $b kr, og så $a kr per time. I x timer koster det y kr." }, 20..45 step 5, 50..100 step 10, { "De $it kronene betaler du uansett." }, { "$it kr for hver time" }),
    Formelsituasjon({ a, b -> "I et badekar er det $b liter vann. Det renner inn $a liter i minuttet. Etter x minutter er det y liter." }, 8..15 step 1, 20..60 step 10, { "De $it literne er der fra før." }, { "$it liter for hvert minutt" }),
    Formelsituasjon({ a, b -> "Et tre er $b cm høyt og vokser $a cm i året. Etter x år er det y cm høyt." }, 15..40 step 5, 80..200 step 10, { "Treet er $it cm når vi begynner." }, { "$it cm for hvert år" }),
    Formelsituasjon({ a, b -> "Et stearinlys er $b cm høyt og blir $a cm kortere for hver time. Etter x timer er det y cm høyt." }, 2..4 step 1, 15..30 step 5, { "Lyset er $it cm når vi begynner." }, { "$it cm mindre for hver time" }, ned = true),
    Formelsituasjon({ a, b -> "Mobilen har $b % strøm og bruker $a % i timen. Etter x timer er det y % igjen." }, 4..12 step 1, 60..100 step 10, { "Vi begynner med $it %." }, { "$it % mindre for hver time" }, ned = true),
)

private fun formelFraTekst(random: Random): Oppgave {
    val s = FORMELSITUASJONER.random(random)
    val a = s.a.toList().random(random)
    val b = s.b.toList().random(random)
    val riktig = if (s.ned) "y = $b $MINUS ${a}x" else "y = ${a}x + $b"
    val feilTegn = if (s.ned) "y = $b + ${a}x" else "y = ${a}x $MINUS $b"
    return flervalg(
        "formelFraTekst", Nivaa.TO, s.tekst(a, b), riktig,
        listOf(
            KjentFeil(if (s.ned) "y = $a $MINUS ${b}x" else "y = ${b}x + $a", "Du har byttet om tallene. Det er $a som skal ganges med x."),
            KjentFeil(feilTegn, if (s.ned) "Da blir y større og større. Her skal y bli mindre." else "Da trekker du fra $b. Her skal det legges til."),
            KjentFeil("y = ${if (s.ned) b - a else a + b}x", "Da ganger du $b med x også, men det tallet kommer bare én gang."),
        ),
        Losning(
            navn = "Finn det faste og det som følger x",
            hint1 = "Hvilket tall er det samme uansett hva x er?",
            hint2 = "Det andre tallet kommer én gang for hver x: ${s.perX(a)}. Det skal ganges med x.",
            linjer = listOf(Linje("${a}x", "${storForbokstav(s.perX(a))}."), Linje("$b", s.fast(b)), Linje(riktig)),
        ),
        random,
        instruks = "Hvilken formel passer?",
    )
}

// Nivå 3

private fun stigningToPunkter(random: Random): Oppgave {
    val f = Linjefunksjon(random.utenNull(-5..5), random.nextInt(-6, 7))
    val en = random.nextInt(-3, 4).let { Koordinat(it, f(it)) }
    val to = (en.x + random.nextInt(2, 6)).let { Koordinat(it, f(it)) }
    val dx = to.x - en.x
    val dy = to.y - en.y
    return oppgave(
        type = "stigningToPunkter",
        nivaa = Nivaa.TRE,
        sporsmal = "En rett linje går gjennom $en og $to. Hva er stigningstallet?",
        svar = f.a.norsk(),
        losninger = listOf(
            Losning(
                navn = "Endringen i y delt på endringen i x",
                hint1 = "Hvor mye øker x fra det første punktet til det andre?",
                hint2 = "x øker med $dx. Finn ut hvor mye y endrer seg, og del det på $dx.",
                linjer = listOf(
                    Linje("${to.x.norsk()} $MINUS ${iParentes(en.x)} = $dx", "Så mye øker x."),
                    Linje("${to.y.norsk()} $MINUS ${iParentes(en.y)} = ${dy.norsk()}", "Så mye ${if (dy > 0) "øker" else "minker"} y."),
                    Linje("${iParentes(dy)}/$dx = ${f.a.norsk()}", "Vi deler endringen i y på endringen i x."),
                ),
            ),
        ),
        sjekk = null,
        kjenteFeil = listOf(
            feil(-f.a, if (f.a > 0) "y øker når x øker, så stigningstallet er positivt." else "y minker når x øker, så stigningstallet er negativt."),
            feil(dy, "Det er hele endringen i y. Del den på endringen i x, som er $dx."),
            feil(dx, "Det er endringen i x. Du må også finne endringen i y."),
        ),
        form = Svarform.Tall(Ekstratast.MINUS),
    )
}

private fun nullpunkt(random: Random): Oppgave {
    val x = random.utenNull(-7..9)
    val a = random.utenNull(-6..6)
    val f = Linjefunksjon(a, -a * x)
    return oppgave(
        type = "nullpunkt",
        nivaa = Nivaa.TRE,
        sporsmal = "Hva er nullpunktet til f(x) = $f?",
        svar = x.norsk(),
        losninger = listOf(
            Losning(
                navn = "Sett f(x) lik 0",
                hint1 = "Hva er y der grafen krysser x-aksen?",
                hint2 = "I nullpunktet er f(x) lik 0. Løs likningen $f = 0.",
                linjer = losLikning(f, 0, "I nullpunktet er f(x) lik 0."),
            ),
        ),
        sjekk = Linje("${f.innsatt(x)} = 0", "Vi setter inn ${x.norsk()} for x. Det stemmer."),
        kjenteFeil = listOf(
            feil(f.b, "Det er konstantleddet, og der krysser grafen y-aksen. Nullpunktet er på x-aksen."),
            omFortegn(x),
            feil(-f.b, "Du har funnet ${medX(a)}. Nå må du dele på ${a.norsk()}."),
        ),
        form = Svarform.Tall(Ekstratast.MINUS, foran = "x = "),
    )
}

private fun skjaeringspunkt(random: Random): Oppgave {
    val x = random.utenNull(-4..7)
    val g = Linjefunksjon(random.utenNull(-3..4), random.utenNull(-9..9))
    val a = g.a + random.nextInt(1, 5)
    val f = Linjefunksjon(a, g(x) - a * x)
    if (f.a == 0 || f.b == 0 || abs(f.b) > 20) return skjaeringspunkt(random)
    val forskjell = Linjefunksjon(f.a - g.a, f.b)
    val y = f(x)
    return oppgave(
        type = "skjaeringspunkt",
        nivaa = Nivaa.TRE,
        sporsmal = "Linjene y = $f og y = $g krysser hverandre i ett punkt. Hva er x der?",
        svar = x.norsk(),
        losninger = listOf(
            Losning(
                navn = "Sett uttrykkene lik hverandre",
                hint1 = "Hva er likt for de to linjene i punktet der de krysser hverandre?",
                hint2 = "y er lik for begge i skjæringspunktet. Løs likningen $f = $g.",
                linjer = listOf(
                    Linje("$f = $g", "I skjæringspunktet er y lik for begge linjene."),
                    Linje("$forskjell = ${g.b.norsk()}", if (g.a > 0) "Vi trekker fra ${medX(g.a)} på begge sider." else "Vi legger til ${medX(-g.a)} på begge sider."),
                ) + losLikning(forskjell, g.b, "").drop(1),
            ),
        ),
        sjekk = Linje("${f.innsatt(x)} = ${g.innsatt(x)}", "Vi setter inn ${x.norsk()} for x. Begge gir ${y.norsk()}."),
        kjenteFeil = listOf(
            feil(y, "Det er y i skjæringspunktet. Oppgaven spør etter x."),
            omFortegn(x),
            feil(g.b - f.b, "Du har funnet ${medX(forskjell.a)}. Nå må du dele på ${forskjell.a}."),
        ),
        form = Svarform.Tall(Ekstratast.MINUS, foran = "x = "),
    )
}

private fun grafTilFormel(random: Random): Oppgave {
    val f = generateSequence { random.linjeIGraf() }.first { it.b != 0 && it.a != it.b }
    val byttet = Linjefunksjon(f.b, f.a)
    val gale = listOf(
        KjentFeil("y = $byttet", "Du har byttet om stigningstallet og konstantleddet. Linja krysser y-aksen i ${f.b.norsk()}."),
        KjentFeil("y = ${Linjefunksjon(-f.a, f.b)}", "Den linja går ${if (f.a > 0) "nedover" else "oppover"} mot høyre. Denne går ${if (f.a > 0) "oppover" else "nedover"}."),
        KjentFeil("y = ${Linjefunksjon(f.a, -f.b)}", "Den linja krysser y-aksen i ${(-f.b).norsk()}. Se på fortegnet."),
        KjentFeil("y = ${Linjefunksjon(-f.a, -f.b)}", "Både stigningstallet og konstantleddet har feil fortegn."),
    ).filter { it.svar != "y = $f" }.distinctBy { it.svar }.take(3)
    return flervalg(
        "grafTilFormel", Nivaa.TRE, "Hvilken formel hører til linja?", "y = $f", gale,
        Losning(
            navn = "Finn konstantleddet og stigningstallet",
            hint1 = "Hvor krysser linja y-aksen?",
            hint2 = "Linja krysser y-aksen i ${f.b.norsk()}, og det er konstantleddet. Hvor mye endrer y seg når x øker med 1?",
            linjer = listOf(
                Linje("Konstantleddet er ${f.b.norsk()}", "Der krysser linja y-aksen."),
                Linje("Stigningstallet er ${f.a.norsk()}", "Så mye ${if (f.a > 0) "øker" else "endrer"} y ${if (f.a > 0) "" else "seg "}når x øker med 1."),
                Linje("y = $f"),
            ),
        ),
        random,
    ).copy(bilde = f.graf())
}
