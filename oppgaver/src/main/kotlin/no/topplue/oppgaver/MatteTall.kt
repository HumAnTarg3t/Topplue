package no.topplue.oppgaver

import kotlin.math.abs
import kotlin.random.Random

// Negative tall

private val medMinus = Svarform.Tall(Ekstratast.MINUS)

internal fun negativeTall(random: Random): Oppgave {
    val a = random.nextInt(2, 13)
    val b = random.tall(2..12) { it != a }
    return when (random.nextInt(7)) {
        0 -> tallUnderNull(minOf(a, b), maxOf(a, b))
        1 -> fraNegativtOppover(a, b)
        2 -> fraNegativtNedover(a, b)
        3 -> minusNegativt(a, b)
        4 -> plussNegativt(a, b)
        5 -> gangeMedFortegn(random.nextInt(2, 10), random.nextInt(2, 10), random)
        else -> deleMedFortegn(random.nextInt(2, 10), random.nextInt(2, 10), random)
    }
}

private fun negativOppgave(sporsmal: String, svar: Int, losning: Losning, sjekk: Linje?, vararg feil: KjentFeil) =
    oppgave("negativeTall", Nivaa.EN, sporsmal, svar.norsk(), listOf(losning), sjekk, feil.toList(), form = medMinus)

/** Går fra [start] til svaret på tallinja, med stopp på 0 når vi passerer det. */
private fun paaTallinja(start: Int, steg: Int): List<Linje> {
    val slutt = start + steg
    val retning = if (steg < 0) "venstre" else "høyre"
    if (start == 0 || slutt == 0 || (start < 0) == (slutt < 0)) {
        return listOf(Linje("${start.norsk()}${ledd(steg)} = ${slutt.norsk()}", "Vi går ${abs(steg)} til $retning på tallinja."))
    }
    return listOf(
        Linje("${start.norsk()}${ledd(-start)} = 0", "Først går vi til 0."),
        Linje("0${ledd(slutt)} = ${slutt.norsk()}", "Så går vi resten, ${abs(slutt)} til $retning."),
    )
}

/** 5 − 9 */
private fun tallUnderNull(a: Int, b: Int): Oppgave = negativOppgave(
    "$a $MINUS $b", a - b,
    Losning(
        "Gå på tallinja", "Hvor havner du på tallinja når du går $b til venstre fra $a?",
        "Gå $a til venstre først. Da er du på 0. Hvor mye er igjen av $b?", paaTallinja(a, -b),
    ),
    Linje("${(a - b).norsk()} + $b = $a", "Sjekk med motsatt regneart."),
    feil(b - a, "Det ser ut som du regnet $b $MINUS $a. Her trekker vi fra mer enn vi har, så svaret blir under 0."),
    feil(a + b, "Det ser ut som du la sammen. Her står det minus."),
)

/** −3 + 8 */
private fun fraNegativtOppover(a: Int, b: Int): Oppgave = negativOppgave(
    "$MINUS$a + $b", b - a,
    Losning(
        "Gå på tallinja", "Hvilken vei går du på tallinja når du legger til?",
        "Start på $MINUS$a og gå $b til høyre.", paaTallinja(-a, b),
    ),
    Linje("${(b - a).norsk()} $MINUS $b = $MINUS$a", "Sjekk med motsatt regneart."),
    feil(-(a + b), "Det ser ut som du gikk til venstre. Når vi legger til, går vi til høyre på tallinja."),
    feil(a - b, "Tallet er riktig uten fortegn, men fortegnet er feil. Se hvilken side av 0 du havner på."),
    feil(a + b, "Det ser ut som du startet på $a. Oppgaven starter på $MINUS$a."),
)

/** −3 − 5 */
private fun fraNegativtNedover(a: Int, b: Int): Oppgave = negativOppgave(
    "$MINUS$a $MINUS $b", -(a + b),
    Losning(
        "Gå på tallinja", "Hvilken vei går du på tallinja når du trekker fra?",
        "Start på $MINUS$a og gå $b til venstre.", paaTallinja(-a, -b),
    ),
    Linje("${(-(a + b)).norsk()} + $b = $MINUS$a", "Sjekk med motsatt regneart."),
    feil(b - a, "Det ser ut som du gikk til høyre. Når vi trekker fra, går vi til venstre på tallinja."),
    feil(a + b, "Det ser ut som du gjorde om til pluss. Det gjelder bare når vi trekker fra et negativt tall. Her trekker vi fra $b."),
    feil(a - b, "Det ser ut som du startet på $a. Oppgaven starter på $MINUS$a."),
)

/** 5 − (−3) */
private fun minusNegativt(a: Int, b: Int): Oppgave = negativOppgave(
    "$a $MINUS ($MINUS$b)", a + b,
    Losning(
        "Gjør om til pluss", "Hva skjer når du trekker fra et negativt tall?",
        "Minus et negativt tall blir pluss. Skriv om til $a + $b.",
        listOf(
            Linje("$a $MINUS ($MINUS$b) = $a + $b", "Minus et negativt tall blir pluss."),
            Linje("$a + $b = ${a + b}"),
        ),
    ),
    Linje("${a + b} + ($MINUS$b) = $a", "Sjekk med motsatt regneart."),
    feil(a - b, "Det ser ut som du regnet $a $MINUS $b. Men her trekker vi fra et negativt tall, og da blir det pluss."),
    feil(-(a + b), "Tallet er riktig uten fortegn, men svaret skal være positivt."),
)

/** 5 + (−8) */
private fun plussNegativt(a: Int, b: Int): Oppgave = negativOppgave(
    "$a + ($MINUS$b)", a - b,
    Losning(
        "Gjør om til minus", "Hva skjer når du legger til et negativt tall?",
        "Å legge til $MINUS$b er det samme som å trekke fra $b.",
        listOf(Linje("$a + ($MINUS$b) = $a $MINUS $b", "Pluss et negativt tall blir minus.")) + paaTallinja(a, -b),
    ),
    Linje("${(a - b).norsk()} + $b = $a", "Sjekk: Legger vi til $b igjen, er vi tilbake på $a."),
    feil(a + b, "Det ser ut som du la til $b. Men tallet er $MINUS$b, så svaret skal bli mindre enn $a."),
    feil(b - a, "Tallet er riktig uten fortegn, men fortegnet er feil. Se hvilken side av 0 du havner på."),
    feil(-(a + b), "Det ser ut som du startet på $MINUS$a. Oppgaven starter på $a."),
)

/** Fortegnene til de to tallene, der minst ett er negativt. */
private fun Random.fortegn(): Pair<Int, Int> = listOf(-1 to 1, 1 to -1, -1 to -1).random(this)

private fun fortegnslosning(like: Boolean, uten: String, medFortegn: String) = Losning(
    "Regn først uten fortegn", "Er fortegnene like eller ulike?",
    if (like) "Begge tallene er negative. To negative gir positivt svar." else "Det ene tallet er negativt. Ulike fortegn gir negativt svar.",
    listOf(
        Linje(uten, "Vi regner først uten fortegn."),
        Linje(medFortegn, if (like) "To negative gir positivt svar." else "Ulike fortegn gir negativt svar."),
    ),
)

private fun fortegnsfeil(svar: Int, like: Boolean) = feil(
    -svar,
    if (like) "Fortegnet er feil. Når begge tallene er negative, blir svaret positivt." else "Fortegnet er feil. Når bare ett av tallene er negativt, blir svaret negativt.",
)

private fun gangeMedFortegn(a: Int, b: Int, random: Random): Oppgave {
    val (fa, fb) = random.fortegn()
    val svar = fa * a * fb * b
    val sporsmal = "${(fa * a).norsk()} · ${iParentes(fb * b)}"
    return negativOppgave(
        sporsmal, svar, fortegnslosning(fa == fb, "$a · $b = ${a * b}", "$sporsmal = ${svar.norsk()}"),
        Linje("${svar.norsk()} : ${iParentes(fb * b)} = ${(fa * a).norsk()}", "Sjekk med motsatt regneart."),
        fortegnsfeil(svar, fa == fb),
        feil(fa * a + fb * b, "Det ser ut som du la sammen. Her skal vi gange."),
    )
}

private fun deleMedFortegn(svarUten: Int, deler: Int, random: Random): Oppgave {
    val (fa, fb) = random.fortegn()
    val delt = svarUten * deler
    val svar = fa * fb * svarUten
    val sporsmal = "${(fa * delt).norsk()} : ${iParentes(fb * deler)}"
    return negativOppgave(
        sporsmal, svar, fortegnslosning(fa == fb, "$delt : $deler = $svarUten", "$sporsmal = ${svar.norsk()}"),
        Linje("${svar.norsk()} · ${iParentes(fb * deler)} = ${(fa * delt).norsk()}", "Sjekk med motsatt regneart."),
        fortegnsfeil(svar, fa == fb),
    )
}

// Regnerekkefølge

internal fun regnerekkefolge(random: Random): Oppgave {
    val slag = random.nextInt(6)
    while (true) {
        val a = random.nextInt(2, 13)
        val b = random.nextInt(2, 10)
        val c = random.nextInt(2, 10)
        val d = random.nextInt(2, 10)
        val valg = when (slag) {
            0 -> plussOgGange(a, b, c)
            1 -> minusOgDele(a + 10, b * c, c)
            // Produktene skal huskes og legges sammen i hodet.
            2 -> random.nextInt(2, 10).let { e -> if (b * c + d * e <= 100) toProdukter(b, c, d, e) else null }
            // Etter parentesen skal det være et stykke fra gangetabellen.
            3 -> if (a + b <= 10) parentesOgGange(a, b, c) else null
            4 -> minusParentes(a + b + c, b, c)
            else -> fraVenstre(a + b + c, b, c)
        }
        // Er et mellomsvar likt svaret, ville hint 2 røpe det.
        if (valg != null) return valg
    }
}

private const val HVA_FOERST = "Hva skal regnes ut først?"

private fun rekkefolge(sporsmal: String, svar: Int, mellomsvar: Int, losning: Losning, vararg feil: KjentFeil): Oppgave? {
    val oppgave = oppgave("regnerekkefolge", Nivaa.EN, sporsmal, svar.norsk(), listOf(losning), null, feil.toList())
    return oppgave.takeIf { svar > 0 && svar != mellomsvar && it.kjenteFeil.isNotEmpty() }
}

private fun plussOgGange(a: Int, b: Int, c: Int) = rekkefolge(
    "$a + $b · $c", a + b * c, b * c,
    Losning(
        "Gange før pluss", HVA_FOERST, "Vi ganger først: $b · $c = ${b * c}.",
        listOf(Linje("$a + $b · $c = $a + ${b * c}", "Vi ganger først."), Linje("$a + ${b * c} = ${a + b * c}", "Så legger vi sammen.")),
    ),
    feil((a + b) * c, "Det ser ut som du regnet fra venstre: $a + $b først. Vi ganger før vi legger sammen."),
    feil(a + b + c, "Det ser ut som du la sammen alle tallene. Mellom $b og $c står det gange."),
)

private fun minusOgDele(a: Int, b: Int, c: Int) = rekkefolge(
    "$a $MINUS $b : $c", a - b / c, b / c,
    Losning(
        "Dele før minus", HVA_FOERST, "Vi deler først: $b : $c = ${b / c}.",
        listOf(Linje("$a $MINUS $b : $c = $a $MINUS ${b / c}", "Vi deler først."), Linje("$a $MINUS ${b / c} = ${a - b / c}", "Så trekker vi fra.")),
    ),
    *listOfNotNull(
        if (a > b && (a - b) % c == 0) feil((a - b) / c, "Det ser ut som du regnet fra venstre: $a $MINUS $b først. Vi deler før vi trekker fra.") else null,
        feil(a - b, "Det ser ut som du glemte å dele på $c."),
        feil(b / c, "Du har regnet ut $b : $c. Nå må du trekke det fra $a."),
    ).toTypedArray(),
)

private fun toProdukter(a: Int, b: Int, c: Int, d: Int) = rekkefolge(
    "$a · $b + $c · $d", a * b + c * d, a * b,
    Losning(
        "Gange før pluss", HVA_FOERST, "Vi regner ut begge gangestykkene først. $a · $b = ${a * b}.",
        listOf(
            Linje("$a · $b + $c · $d = ${a * b} + ${c * d}", "Vi ganger først, på begge sider av plusstegnet."),
            Linje("${a * b} + ${c * d} = ${a * b + c * d}", "Så legger vi sammen."),
        ),
    ),
    feil((a * b + c) * d, "Det ser ut som du regnet fra venstre hele veien. $c · $d må regnes ut før vi legger sammen."),
)

private fun parentesOgGange(a: Int, b: Int, c: Int) = rekkefolge(
    "($a + $b) · $c", (a + b) * c, a + b,
    Losning(
        "Parentesen først", HVA_FOERST, "Vi regner ut parentesen først: $a + $b = ${a + b}.",
        listOf(Linje("($a + $b) · $c = ${a + b} · $c", "Vi regner ut parentesen først."), Linje("${a + b} · $c = ${(a + b) * c}", "Så ganger vi.")),
    ),
    feil(a + b * c, "Det ser ut som du ganget først. Parentesen skal regnes ut før vi ganger."),
)

private fun minusParentes(a: Int, b: Int, c: Int) = rekkefolge(
    "$a $MINUS ($b + $c)", a - (b + c), b + c,
    Losning(
        "Parentesen først", HVA_FOERST, "Vi regner ut parentesen først: $b + $c = ${b + c}.",
        listOf(
            Linje("$a $MINUS ($b + $c) = $a $MINUS ${b + c}", "Vi regner ut parentesen først."),
            Linje("$a $MINUS ${b + c} = ${a - b - c}", "Så trekker vi fra."),
        ),
    ),
    feil(a - b + c, "Det ser ut som du trakk fra $b og la til $c. Hele parentesen skal trekkes fra."),
)

private fun fraVenstre(a: Int, b: Int, c: Int) = rekkefolge(
    "$a $MINUS $b + $c", a - b + c, a - b,
    Losning(
        "Fra venstre mot høyre", "Her er det bare pluss og minus. Hvilken vei regner vi da?", "Vi regner fra venstre: $a $MINUS $b = ${a - b}.",
        listOf(
            Linje("$a $MINUS $b + $c = ${a - b} + $c", "Pluss og minus regnes fra venstre mot høyre."),
            Linje("${a - b} + $c = ${a - b + c}"),
        ),
    ),
    feil(a - (b + c), "Det ser ut som du regnet $b + $c først. Pluss og minus regnes fra venstre mot høyre."),
)

// Potenser og kvadratrøtter

internal fun potens(random: Random): Oppgave = if (random.nextInt(3) == 0) potensIUttrykk(random) else potensAlene(random)

private fun potensAlene(random: Random): Oppgave {
    val (g, e) = when (random.nextInt(4)) {
        0, 1 -> random.nextInt(3, 13) to 2
        2 -> random.nextInt(2, 7) to 3
        else -> listOf(2 to 5, 2 to 6, 3 to 4, 10 to 3, 10 to 4).random(random)
    }
    val p = potens(g, e)
    val svar = g.opphoydI(e)
    val faktorer = List(e) { g }.joinToString(" · ")
    val regning = (2..e).map { n -> Linje("${g.opphoydI(n - 1).norsk()} · $g = ${g.opphoydI(n).norsk()}") }
    return oppgave(
        "potens", Nivaa.TO, p, svar.norsk(),
        listOf(
            Losning(
                "Skriv ut faktorene", "Hva betyr $p?", "$p betyr $faktorer.",
                listOf(Linje("$p = $faktorer", "Grunntallet er $g, og eksponenten er $e. Da skal $g være faktor $e ganger.")) + regning,
            ),
        ),
        sjekk = null,
        kjenteFeil = listOfNotNull(
            feil(g * e, "Det ser ut som du regnet $g · $e. $p betyr $faktorer."),
            if (g < 10) feil(e.opphoydI(g), "Det ser ut som du byttet om grunntallet og eksponenten. $p betyr $faktorer.") else null,
            if (e > 2) feil(g.opphoydI(e - 1), "Du mangler én faktor. $g skal være faktor $e ganger.") else null,
            feil(g.opphoydI(e + 1), "Du har én faktor for mye. $g skal være faktor $e ganger."),
        ),
    )
}

private fun potensIUttrykk(random: Random): Oppgave {
    val a = random.nextInt(2, 13)
    val c = random.nextInt(2, 7)
    val kvadrat = c * c
    val b = random.tall(2..5) { it * kvadrat <= 100 }
    val svar = a + b * kvadrat
    val p = potens(c, 2)
    return oppgave(
        "potens", Nivaa.TO, "$a + $b · $p", svar.norsk(),
        listOf(
            Losning(
                "Potensen først", HVA_FOERST, "Vi regner ut potensen først: $p = $kvadrat.",
                listOf(
                    Linje("$a + $b · $p = $a + $b · $kvadrat", "Potenser regnes ut før gange."),
                    Linje("$a + $b · $kvadrat = $a + ${b * kvadrat}", "Vi ganger før vi legger sammen."),
                    Linje("$a + ${b * kvadrat} = $svar"),
                ),
            ),
        ),
        sjekk = null,
        kjenteFeil = listOf(
            feil(a + b * c * b * c, "Det ser ut som du regnet $b · $c før potensen. Eksponenten hører bare til $c."),
            feil(a + b * c * 2, "Det ser ut som du regnet $c · 2. $p betyr $c · $c."),
            feil((a + b) * kvadrat, "Det ser ut som du regnet $a + $b først. Vi ganger før vi legger sammen."),
        ),
    )
}

internal fun kvadratrot(random: Random): Oppgave =
    if (random.nextInt(3) == 0) rotAvSum(random) else rotAvTall(random.nextInt(4, 13))

private fun rotAvTall(rot: Int): Oppgave {
    val n = rot * rot
    return oppgave(
        "kvadratrot", Nivaa.TO, "√$n", rot.norsk(),
        listOf(
            Losning(
                "Finn tallet som er ganget med seg selv", "Hvilket positivt tall ganger du med seg selv for å få $n?",
                "${rot - 1} · ${rot - 1} = ${(rot - 1) * (rot - 1)}. Det er for lite.",
                listOf(Linje("$rot · $rot = $n"), Linje("√$n = $rot", "$rot er positivt, og $rot ganget med seg selv er $n.")),
            ),
        ),
        sjekk = null,
        kjenteFeil = listOfNotNull(
            if (n % 2 == 0) feil(n / 2, "Det ser ut som du delte på 2. Vi skal finne tallet som ganget med seg selv gir $n.") else null,
            feil(rot - 1, "${rot - 1} · ${rot - 1} = ${(rot - 1) * (rot - 1)}. Det er for lite."),
            feil(rot + 1, "${rot + 1} · ${rot + 1} = ${(rot + 1) * (rot + 1)}. Det er for mye."),
        ),
    )
}

private fun rotAvSum(random: Random): Oppgave {
    val (x, y, rot) = listOf(Triple(3, 4, 5), Triple(6, 8, 10)).random(random)
    val (a, b) = listOf(x * x, y * y).shuffled(random)
    val n = a + b
    return oppgave(
        "kvadratrot", Nivaa.TO, "√($a + $b)", rot.norsk(),
        listOf(
            Losning(
                "Regn ut summen først", "Hva må du regne ut før du kan ta kvadratroten?", "Regn ut summen under rottegnet: $a + $b = $n.",
                listOf(
                    Linje("√($a + $b) = √$n", "Vi regner ut summen under rottegnet først."),
                    Linje("√$n = $rot", "$rot · $rot = $n, og $rot er positivt."),
                ),
            ),
        ),
        sjekk = null,
        kjenteFeil = listOf(
            feil(x + y, "Det ser ut som du tok kvadratroten av hvert tall og la sammen. Vi må regne ut summen først."),
            feil(n, "Du har regnet ut summen. Nå må du ta kvadratroten av $n."),
        ),
    )
}

/** 2³ · 2⁴ og 5⁶ : 5⁴ */
internal fun potensregel(random: Random): Oppgave = if (random.nextBoolean()) potenserGange(random) else potenserDele(random)

private const val EN_POTENS = "Skriv som én potens"

private fun potenserGange(random: Random): Oppgave {
    val g = random.nextInt(2, 10)
    val m = random.nextInt(2, 6)
    val n = random.tall(2..5) { it != m }
    val sporsmal = "${potens(g, m)} · ${potens(g, n)}"
    val riktig = "$m + $n = ${m + n}"
    return flervalg(
        "potensregel", Nivaa.TRE, sporsmal, potens(g, m + n),
        listOf(
            KjentFeil(potens(g, m * n), "Det ser ut som du ganget eksponentene. Vi legger dem sammen: $riktig."),
            KjentFeil(potens(g * g, m + n), "Eksponenten er riktig, men grunntallet skal fortsatt være $g."),
            KjentFeil(potens(g * g, m * n), "Grunntallet skal fortsatt være $g, og eksponentene skal legges sammen: $riktig."),
        ),
        Losning(
            "Legg sammen eksponentene", "Hva betyr ${potens(g, m)}, og hva betyr ${potens(g, n)}?",
            "Skriv ut faktorene. Hvor mange ganger er $g faktor til sammen?",
            listOf(
                Linje("$sporsmal = ${List(m + n) { g }.joinToString(" · ")}", "Først er $g faktor $m ganger, og så $n ganger til."),
                Linje(riktig, "Vi legger sammen eksponentene."),
                Linje("$sporsmal = ${potens(g, m + n)}"),
            ),
        ),
        random, instruks = EN_POTENS,
    )
}

private fun potenserDele(random: Random): Oppgave {
    val g = random.nextInt(2, 10)
    val n = random.nextInt(2, 5)
    // Er m = 2n, står svaret allerede i oppgaven, som i 4⁸ : 4⁴.
    val m = random.tall(n + 2..n + 4) { it != 2 * n }
    val sporsmal = "${potens(g, m)} : ${potens(g, n)}"
    val riktig = "$m $MINUS $n = ${m - n}"
    fun faktorer(antall: Int) = List(antall) { g }.joinToString(" · ")
    return flervalg(
        "potensregel", Nivaa.TRE, sporsmal, potens(g, m - n),
        listOf(
            KjentFeil(potens(g, m + n), "Det ser ut som du la sammen eksponentene. Det gjør vi når vi ganger. Her deler vi: $riktig."),
            KjentFeil(potens(1, m - n), "Eksponenten er riktig, men grunntallet skal fortsatt være $g."),
            KjentFeil(potens(g, m * n), "Det ser ut som du ganget eksponentene. Når vi deler, trekker vi dem fra hverandre: $riktig."),
        ),
        Losning(
            "Trekk eksponentene fra hverandre", "Hva betyr ${potens(g, m)}, og hva betyr ${potens(g, n)}?",
            "Skriv delingen som en brøk. Hvor mange faktorer kan du forkorte bort?",
            listOf(
                Linje("$sporsmal = (${faktorer(m)})/(${faktorer(n)})", "Vi skriver ut faktorene."),
                Linje(riktig, "Vi forkorter bort $n faktorer over og under brøkstreken."),
                Linje("$sporsmal = ${potens(g, m - n)}"),
            ),
        ),
        random, instruks = EN_POTENS,
    )
}

// Primtall

private val primtallTil100 = (2..97).filter { n -> (2 until n).none { n % it == 0 } }

internal fun primfaktorer(tall: Int): List<Int> {
    val faktor = (2..tall).first { tall % it == 0 }
    return listOf(faktor) + if (faktor == tall) emptyList() else primfaktorer(tall / faktor)
}

internal fun primtall(random: Random): Oppgave = if (random.nextBoolean()) finnPrimtallet(random) else faktoriser(random)

private fun finnPrimtallet(random: Random): Oppgave {
    val svar = primtallTil100.filter { it > 10 }.random(random)
    // Partall og tall som slutter på 5 er lette å se, så det blir høyst ett av dem.
    val vanskelige = (21..99 step 2).filter { it !in primtallTil100 && it % 5 != 0 }.shuffled(random).take(2)
    val lett = (12..98).filter { it % 2 == 0 || it % 5 == 0 }.random(random)
    val gale = (vanskelige + lett).sorted()
    fun delt(tall: Int) = primfaktorer(tall).first().let { "$tall = $it · ${tall / it}" }
    return flervalg(
        "primtall", Nivaa.TO, "Hvilket av tallene er et primtall?", svar.norsk(),
        gale.map { KjentFeil(it.norsk(), "${delt(it)}. Tallet kan deles på mer enn 1 og seg selv, så det er ikke et primtall.") },
        Losning(
            "Prøv å dele på små primtall", "Hvilke av tallene kan deles på noe annet enn 1 og seg selv?",
            "Prøv å dele hvert tall på 2, 3, 5 og 7.",
            gale.map { Linje(delt(it), "Ikke et primtall.") } +
                Linje("$svar er et primtall", "Verken 2, 3, 5 eller 7 går opp i $svar. For tall under 100 er det nok å prøve disse."),
        ),
        random,
    )
}

private fun faktoriser(random: Random): Oppgave {
    val tall = (12..100).filter { primfaktorer(it).size in 3..5 && primfaktorer(it).toSet().size > 1 }.random(random)
    val faktorer = primfaktorer(tall)
    val svar = faktorer.joinToString(" · ")
    val ikkeFerdig = faktorer.indices.flatMap { i -> (i + 1 until faktorer.size).map { j -> i to j } }.map { (i, j) ->
        val sammen = faktorer[i] * faktorer[j]
        val rest = faktorer.filterIndexed { nr, _ -> nr != i && nr != j }
        KjentFeil(
            (rest + sammen).sorted().joinToString(" · "),
            "Produktet er $tall, men $sammen er ikke et primtall. $sammen = ${faktorer[i]} · ${faktorer[j]}.",
        )
    }
    val mangler = faktorer.distinct().map { f ->
        val rest = faktorer - f
        val uttrykk = rest.joinToString(" · ")
        KjentFeil(uttrykk, "Alle faktorene er primtall, men $uttrykk = ${tall / f}, ikke $tall.")
    }
    val gale = (ikkeFerdig.distinctBy { it.svar }.shuffled(random).take(2) + mangler.shuffled(random)).take(3)
    var igjen = tall
    val tre = faktorer.dropLast(1).map { f -> Linje("$igjen = $f · ${igjen / f}").also { igjen /= f } }
    return flervalg(
        "primtall", Nivaa.TO, "Skriv $tall som et produkt av primtall", svar, gale,
        Losning(
            "Del på primtall til bare primtall er igjen", "Hvilket primtall kan du dele $tall på?",
            "${tre.first().regning}. Kan ${tall / faktorer.first()} deles videre?",
            tre + Linje("$tall = $svar", "Nå er alle faktorene primtall."),
        ),
        random,
    )
}
