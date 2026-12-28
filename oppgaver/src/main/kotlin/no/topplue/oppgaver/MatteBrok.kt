package no.topplue.oppgaver

import kotlin.random.Random

private val medBrok = Svarform.Tall(Ekstratast.BROK)

private const val REGN_UT = "Regn ut. Forkort svaret hvis du kan."

/** Siste steg: forkort hvis det går. */
private fun forkort(teller: Int, nevner: Int): List<Linje> {
    val faktor = storsteFellesFaktor(teller, nevner)
    return when {
        faktor == 1 -> emptyList()
        faktor == nevner -> listOf(Linje("$teller/$nevner = ${teller / nevner}", "$teller : $nevner = ${teller / nevner}."))
        else -> listOf(Linje("$teller/$nevner = ${teller / faktor}/${nevner / faktor}", "Vi forkorter med $faktor."))
    }
}

/** En tilfeldig brøk mellom 0 og 1 som ikke kan forkortes. */
private fun Random.brok(nevnere: IntRange): Pair<Int, Int> {
    val nevner = nevnere.random(this)
    return tall(1 until nevner) { storsteFellesFaktor(it, nevner) == 1 } to nevner
}

private fun brokoppgave(type: String, nivaa: Nivaa, sporsmal: String, svar: Brok, losninger: List<Losning>, sjekk: Linje, feil: List<KjentFeil>) =
    oppgave(type, nivaa, sporsmal, svar.toString(), losninger, sjekk, feil, REGN_UT, medBrok)

/** Oppgaven med et ark der eleven kan skrive utregningen linje for linje. */
private fun Oppgave.medArk() = copy(ark = brokark(sporsmal, kjenteFeil))

private const val MOTSATT = "Sjekk med motsatt regneart."

internal fun brokLikNevner(random: Random): Oppgave {
    val n = random.nextInt(4, 13)
    val pluss = random.nextBoolean()
    val stor = random.nextInt(3, n)
    val b = random.tall(1 until stor) { 2 * it != stor || !pluss }
    // Ved pluss er «stor» summen, og ved minus er den tallet vi trekker fra.
    val a = if (pluss) stor - b else stor
    val svar = if (pluss) a + b else a - b
    val tegn = if (pluss) '+' else MINUS
    val sporsmal = "$a/$n $tegn $b/$n"
    return brokoppgave(
        "brokLikNevner", Nivaa.EN, sporsmal, Brok.av(svar, n),
        listOf(
            Losning(
                "Regn med tellerne", "Hva kan du si om nevnerne?", "Nevnerne er like. Behold nevneren $n, og regn $a $tegn $b.",
                listOf(Linje("$sporsmal = $svar/$n", "Nevnerne er like, så vi ${if (pluss) "legger sammen tellerne" else "trekker tellerne fra hverandre"}.")) +
                    forkort(svar, n),
            ),
        ),
        Linje("$svar/$n ${if (pluss) MINUS else '+'} $b/$n = $a/$n", MOTSATT),
        listOfNotNull(
            if (pluss) KjentFeil("$svar/${2 * n}", "Det ser ut som du la sammen nevnerne også. Nevneren sier hvor store delene er, og den endrer seg ikke.") else null,
            if (pluss) null else KjentFeil("${a + b}/$n", "Det ser ut som du la sammen. Her står det minus."),
            KjentFeil("$svar", "$svar er telleren. Svaret må også ha nevneren $n."),
        ),
    )
}

internal fun brokUlikNevner(random: Random): Oppgave {
    while (true) {
        val (a, b) = random.brok(2..12)
        val (c, d) = random.brok(2..12)
        val felles = minsteFellesnevner(b, d)
        if (b == d || felles > 40) continue
        val pluss = random.nextBoolean()
        if (!pluss && a * d <= c * b) continue
        return brokUlikNevner(a, b, c, d, felles, pluss)
    }
}

private fun brokUlikNevner(a: Int, b: Int, c: Int, d: Int, felles: Int, pluss: Boolean): Oppgave {
    val tegn = if (pluss) '+' else MINUS
    val a2 = a * felles / b
    val c2 = c * felles / d
    val svar = if (pluss) a2 + c2 else a2 - c2
    val sporsmal = "$a/$b $tegn $c/$d"
    val utvid = listOf(Triple(a, b, a2), Triple(c, d, c2)).filter { it.second != felles }.map { (teller, nevner, ny) ->
        Linje("$teller/$nevner = $ny/$felles", "Vi utvider med ${felles / nevner}: ganger teller og nevner med ${felles / nevner}.")
    }
    val slutt = utvid + Linje("$a2/$felles $tegn $c2/$felles = $svar/$felles", "Nå er nevnerne like, så vi regner med tellerne.") + forkort(svar, felles)
    val losninger = buildList {
        add(
            Losning(
                "Finn fellesnevneren", "Hvilket tall går både $b og $d opp i?", "Fellesnevneren er $felles. Utvid brøkene så begge får nevneren $felles.",
                listOf(Linje("Fellesnevneren er $felles", "$felles er det minste tallet som både $b og $d går opp i.")) + slutt,
            ),
        )
        val faktorerB = primfaktorer(b)
        val faktorerD = primfaktorer(d)
        if (faktorerB.size > 1 && faktorerD.size > 1 && felles != b && felles != d) {
            add(
                Losning(
                    "Finn fellesnevneren med primtall", "Hvilke primtall kan du dele opp $b og $d i?",
                    "$b = ${faktorerB.joinToString(" · ")} og $d = ${faktorerD.joinToString(" · ")}.",
                    listOf(
                        Linje("$b = ${faktorerB.joinToString(" · ")}"),
                        Linje("$d = ${faktorerD.joinToString(" · ")}"),
                        Linje("${primfaktorer(felles).joinToString(" · ")} = $felles", "Fellesnevneren må ha med alle faktorene fra begge nevnerne."),
                    ) + slutt,
                ),
            )
        }
    }
    val sammen = if (pluss) a + c else a - c
    return brokoppgave(
        "brokUlikNevner", Nivaa.TO, sporsmal, Brok.av(svar, felles), losninger,
        Linje("$svar/$felles ${if (pluss) MINUS else '+'} $c2/$felles = $a2/$felles", MOTSATT),
        listOfNotNull(
            if (pluss) KjentFeil("${a + c}/${b + d}", "Det ser ut som du la sammen nevnerne også. Vi må finne fellesnevneren først.") else null,
            if (!pluss && a > c && b > d) KjentFeil("${a - c}/${b - d}", "Det ser ut som du trakk nevnerne fra hverandre også. Vi må finne fellesnevneren først.") else null,
            if (sammen > 0) KjentFeil("$sammen/$felles", "Det ser ut som du brukte fellesnevneren $felles uten å utvide tellerne. Vi må gange teller og nevner med det samme tallet.") else null,
            if (!pluss) KjentFeil("${a2 + c2}/$felles", "Det ser ut som du la sammen. Her står det minus.") else null,
        ),
    ).medArk()
}

internal fun brokGange(random: Random): Oppgave {
    val (a, b) = random.brok(2..9)
    val (c, d) = random.brok(2..10)
    val teller = a * c
    val nevner = b * d
    val sporsmal = "$a/$b · $c/$d"
    return brokoppgave(
        "brokGange", Nivaa.TO, sporsmal, Brok.av(teller, nevner),
        listOf(
            Losning(
                "Teller gange teller, nevner gange nevner", "Hva gjør du med tellerne, og hva gjør du med nevnerne, når du ganger brøker?",
                "Teller gange teller: $a · $c. Nevner gange nevner: $b · $d.",
                listOf(
                    Linje("$sporsmal = ($a · $c)/($b · $d)", "Teller gange teller og nevner gange nevner."),
                    Linje("($a · $c)/($b · $d) = $teller/$nevner"),
                ) + forkort(teller, nevner),
            ),
        ),
        Linje("$teller/$nevner : $c/$d = $a/$b", MOTSATT),
        listOfNotNull(
            KjentFeil("${a * d}/${b * c}", "Det ser ut som du snudde den andre brøken. Det gjør vi bare når vi deler."),
            if (b == d) KjentFeil("$teller/$b", "Det ser ut som du beholdt nevneren. Det gjør vi i pluss og minus. I gange ganger vi nevnerne også.") else null,
            KjentFeil("$teller/${b + d}", "Det ser ut som du la sammen nevnerne. De skal ganges: $b · $d = $nevner."),
            KjentFeil("${a + c}/${b + d}", "Det ser ut som du la sammen. Her skal vi gange."),
        ),
    ).medArk()
}

internal fun brokDele(random: Random): Oppgave {
    val (a, b) = random.brok(2..9)
    val (c, d) = generateSequence { random.brok(2..9) }.first { it != a to b }
    val teller = a * d
    val nevner = b * c
    val sporsmal = "$a/$b : $c/$d"
    return brokoppgave(
        "brokDele", Nivaa.TO, sporsmal, Brok.av(teller, nevner),
        listOf(
            Losning(
                "Snu den andre brøken og gang", "Hvordan kan du gjøre om delingen til gange?", "Snu den andre brøken: $c/$d blir $d/$c. Så ganger du.",
                listOf(
                    Linje("$sporsmal = $a/$b · $d/$c", "Vi snur den andre brøken og ganger."),
                    Linje("$a/$b · $d/$c = $teller/$nevner", "Teller gange teller og nevner gange nevner."),
                ) + forkort(teller, nevner),
            ),
        ),
        Linje("$teller/$nevner · $c/$d = $a/$b", MOTSATT),
        listOf(
            KjentFeil("${a * c}/${b * d}", "Det ser ut som du ganget uten å snu den andre brøken."),
            KjentFeil("$nevner/$teller", "Det ser ut som du snudde den første brøken. Det er den andre som skal snus."),
        ),
    ).medArk()
}
