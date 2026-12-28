package no.topplue.oppgaver

import kotlin.math.abs
import kotlin.random.Random

private val medX = Svarform.Tall(Ekstratast.MINUS, foran = "x = ")

private const val LOES_LIKNINGEN = "Løs likningen"

private fun Random.ikkeNull(omraade: IntRange) = tall(omraade) { it != 0 }

/** Hva vi gjør på begge sider for å bli kvitt leddet. */
private fun fjern(tall: Int): String = if (tall > 0) "Vi trekker fra $tall på begge sider." else "Vi legger til ${-tall} på begge sider."

private fun likning(type: String, nivaa: Nivaa, sporsmal: String, x: Int, losninger: List<Losning>, sjekk: Linje, feil: List<KjentFeil>) =
    oppgave(type, nivaa, sporsmal, x.norsk(), losninger, sjekk, feil, LOES_LIKNINGEN, medX)
        .let { it.copy(ark = Likningsark(sporsmal, it.kjenteFeil)) }

/** 3x + 5 = 20 */
internal fun likningEnSide(random: Random): Oppgave {
    val a = random.nextInt(2, 10)
    val b = random.ikkeNull(-15..15)
    val x = random.ikkeNull(-5..12)
    val c = a * x + b
    val sporsmal = "${a}x${ledd(b)} = ${c.norsk()}"
    return likning(
        "likningEnSide", Nivaa.TO, sporsmal, x,
        listOf(
            Losning(
                "Gjør det samme på begge sider", "Hva må bort for at ${a}x skal stå alene?",
                if (b > 0) "Trekk fra $b på begge sider." else "Legg til ${-b} på begge sider.",
                listOf(
                    Linje("${a}x${ledd(b)}${ledd(-b)} = ${c.norsk()}${ledd(-b)}", fjern(b)),
                    Linje("${a}x = ${(c - b).norsk()}", "Vi trekker sammen."),
                    Linje("${a}x/$a = ${iParentes(c - b)}/$a", "Vi deler på $a på begge sider."),
                    Linje("x = ${x.norsk()}"),
                ),
            ),
        ),
        Linje("$a · ${iParentes(x)}${ledd(b)} = ${c.norsk()}", "Vi setter inn ${x.norsk()} for x. Det stemmer."),
        listOfNotNull(
            feil(c - b, "Du har funnet ${a}x. Nå må du dele på $a."),
            if ((c + b) % a == 0) {
                feil((c + b) / a, if (b > 0) "Det ser ut som du la til $b på høyre side i stedet for å trekke fra." else "Det ser ut som du trakk fra ${-b} på høyre side i stedet for å legge til.")
            } else {
                null
            },
            feil(-x, "Tallet er riktig uten fortegn, men fortegnet er feil. Sett svaret inn i likningen og se om det stemmer."),
        ),
    )
}

/** 5x − 4 = 2x + 8 */
internal fun likningBeggeSider(random: Random): Oppgave {
    val c = random.nextInt(2, 6)
    val a = c + random.nextInt(2, 6)
    val b = random.ikkeNull(-12..12)
    val x = random.ikkeNull(-5..9)
    val d = (a - c) * x + b
    if (d == 0) return likningBeggeSider(random)
    val diff = a - c
    val sum = d - b
    val hoyre = c * x + d
    return likning(
        "likningBeggeSider", Nivaa.TRE, "${a}x${ledd(b)} = ${c}x${ledd(d)}", x,
        listOf(
            Losning(
                "Samle x på den ene siden", "Hvordan kan du få alle leddene med x på samme side?", "Trekk fra ${c}x på begge sider.",
                listOf(
                    Linje("${a}x${ledd(b)} $MINUS ${c}x = ${c}x${ledd(d)} $MINUS ${c}x", "Vi trekker fra ${c}x på begge sider."),
                    Linje("${diff}x${ledd(b)} = ${d.norsk()}", "Vi trekker sammen."),
                    Linje("${diff}x${ledd(b)}${ledd(-b)} = ${d.norsk()}${ledd(-b)}", fjern(b)),
                    Linje("${diff}x = ${sum.norsk()}", "Vi trekker sammen."),
                    Linje("${diff}x/$diff = ${iParentes(sum)}/$diff", "Vi deler på $diff på begge sider."),
                    Linje("x = ${x.norsk()}"),
                ),
            ),
        ),
        Linje("$a · ${iParentes(x)}${ledd(b)} = $c · ${iParentes(x)}${ledd(d)}", "Vi setter inn ${x.norsk()} for x. Begge sidene blir ${hoyre.norsk()}."),
        listOfNotNull(
            feil(sum, "Du har funnet ${diff}x. Nå må du dele på $diff."),
            if (sum % (a + c) == 0) feil(sum / (a + c), "Det ser ut som du la sammen ${a}x og ${c}x. Vi må trekke fra ${c}x på begge sider.") else null,
            if ((d + b) % diff == 0) feil((d + b) / diff, "Det ser ut som du regnet feil vei med ${abs(b)}. ${fjern(b)}") else null,
            feil(-x, "Tallet er riktig uten fortegn, men fortegnet er feil. Sett svaret inn i likningen og se om det stemmer."),
        ),
    )
}

internal fun likningMedBrok(random: Random): Oppgave = if (random.nextBoolean()) enBrok(random) else toBroker(random)

/** x/3 + 2 = 5 */
private fun enBrok(random: Random): Oppgave {
    val n = random.nextInt(2, 8)
    val k = random.ikkeNull(-4..9)
    val b = random.ikkeNull(-9..9)
    val x = n * k
    val c = k + b
    return likning(
        "likningMedBrok", Nivaa.TRE, "x/$n${ledd(b)} = ${c.norsk()}", x,
        listOf(
            Losning(
                "Gjør det samme på begge sider", "Hva må bort for at x/$n skal stå alene?",
                if (b > 0) "Trekk fra $b på begge sider." else "Legg til ${-b} på begge sider.",
                listOf(
                    Linje("x/$n${ledd(b)}${ledd(-b)} = ${c.norsk()}${ledd(-b)}", fjern(b)),
                    Linje("x/$n = ${k.norsk()}", "Vi trekker sammen."),
                    Linje("x/$n · $n = ${k.norsk()} · $n", "Vi ganger med $n på begge sider."),
                    Linje("x = ${x.norsk()}"),
                ),
            ),
            Losning(
                "Gang alle ledd med nevneren", "Hva kan du gange med for å bli kvitt brøken?", "Gang alle ledd med $n.",
                listOf(
                    Linje("$n · x/$n${if (b > 0) " +" else " $MINUS"} $n · ${abs(b)} = $n · ${iParentes(c)}", "Vi ganger alle ledd med $n."),
                    Linje("x${ledd(n * b)} = ${(n * c).norsk()}"),
                    Linje("x${ledd(n * b)}${ledd(-n * b)} = ${(n * c).norsk()}${ledd(-n * b)}", fjern(n * b)),
                    Linje("x = ${x.norsk()}"),
                ),
            ),
        ),
        Linje("${if (x < 0) "($MINUS${-x})" else "$x"}/$n${ledd(b)} = ${c.norsk()}", "Vi setter inn ${x.norsk()} for x. Det stemmer."),
        listOfNotNull(
            feil(k, "Du har funnet x/$n. Nå må du gange med $n."),
            feil(n * c - b, "Det ser ut som du ganget ${iParentes(c)} med $n, men ikke ${abs(b)}. Alle leddene må ganges."),
            if (k % n == 0) feil(k / n, "Det ser ut som du delte på $n. x er delt på $n, så vi må gange med $n.") else null,
            feil(-x, "Tallet er riktig uten fortegn, men fortegnet er feil. Sett svaret inn i likningen og se om det stemmer."),
        ),
    )
}

/** x/2 + x/3 = 5 */
private fun toBroker(random: Random): Oppgave {
    val (m, n) = listOf(2 to 3, 2 to 4, 2 to 6, 3 to 4, 3 to 6, 4 to 6, 2 to 5, 3 to 5).random(random)
    val felles = minsteFellesnevner(m, n)
    val x = felles * random.nextInt(1, 5)
    val c = x / m + x / n
    val fm = felles / m
    val fn = felles / n
    val sum = fm + fn
    fun antallX(antall: Int) = if (antall == 1) "x" else "${antall}x"
    return likning(
        "likningMedBrok", Nivaa.TRE, "x/$m + x/$n = $c", x,
        listOf(
            Losning(
                "Gang alle ledd med fellesnevneren", "Hva kan du gange med for å bli kvitt brøkene?", "Fellesnevneren er $felles. Gang alle ledd med $felles.",
                listOf(
                    Linje("$felles · x/$m + $felles · x/$n = $felles · $c", "Vi ganger alle ledd med fellesnevneren $felles."),
                    Linje("${antallX(fm)} + ${antallX(fn)} = ${felles * c}", "Vi forkorter brøkene."),
                    Linje("${sum}x = ${felles * c}", "Vi trekker sammen."),
                    Linje("${sum}x/$sum = ${felles * c}/$sum", "Vi deler på $sum på begge sider."),
                    Linje("x = $x"),
                ),
            ),
        ),
        Linje("$x/$m + $x/$n = $c", "Vi setter inn $x for x. Det stemmer."),
        listOfNotNull(
            if (c % sum == 0) feil(c / sum, "Det ser ut som du ganget bare venstre side med $felles. Høyre side må også ganges med $felles.") else null,
            feil(felles * c, "Du har funnet ${sum}x. Nå må du dele på $sum."),
            if (c * (m + n) % 2 == 0) feil(c * (m + n) / 2, "Det ser ut som du la sammen nevnerne. Vi må gange alle ledd med fellesnevneren $felles.") else null,
        ),
    )
}

/** 5 − 2x < 11 */
internal fun ulikhet(random: Random): Oppgave {
    val negativ = random.nextInt(3) > 0
    val a = random.nextInt(2, 7) * if (negativ) -1 else 1
    val b = random.ikkeNull(-9..12).let { if (negativ) abs(it) else it }
    val grense = random.ikkeNull(-6..8)
    val c = a * grense + b
    val tegn = listOf('<', '>').random(random)
    val snudd = if (tegn == '<') '>' else '<'
    val riktig = if (negativ) snudd else tegn
    val galt = if (negativ) tegn else snudd
    val rest = c - b
    // Med negativt x-ledd skriver vi tallet først, som i 5 − 2x.
    fun venstre(x: String) = if (negativ) "$b $MINUS ${-a}$x" else "$a$x${ledd(b)}"
    val proeve = if (if (riktig == '<') 0 < grense else 0 > grense) 0 else if (riktig == '<') grense - 1 else grense + 1
    val verdi = a * proeve + b
    val regel = "Når vi deler på et negativt tall, må vi snu tegnet."
    val deling = "${rest.norsk()} : ${iParentes(a)} = ${grense.norsk()}"
    val sporsmal = "${venstre("x")} $tegn ${c.norsk()}"
    val kjenteFeil = listOf(
        KjentFeil(
            "x $galt ${grense.norsk()}",
            if (negativ) "Det ser ut som du glemte å snu tegnet. $regel" else "Det ser ut som du snudde tegnet. Det gjør vi bare når vi ganger eller deler med et negativt tall.",
        ),
        KjentFeil("x $riktig ${(-grense).norsk()}", "Tegnet er riktig, men sjekk fortegnet på tallet: $deling."),
        KjentFeil("x $galt ${(-grense).norsk()}", "Sjekk fortegnet på tallet: $deling. " + if (negativ) regel else "Vi deler på et positivt tall, så tegnet skal ikke snus."),
    )
    return Oppgave(
        type = "ulikhet",
        nivaa = Nivaa.TRE,
        sporsmal = sporsmal,
        svar = "x $riktig ${grense.norsk()}",
        form = Svarform.Ulikhet,
        losning = Losning(
            "Løs som en likning, men pass på tegnet",
            "Hva må bort for at ${a.norsk()}x skal stå alene?",
            (if (b > 0) "Trekk fra $b på begge sider." else "Legg til ${-b} på begge sider.") + " Pass på tegnet når du deler.",
            listOf(
                Linje("${venstre("x")}${ledd(-b)} $tegn ${c.norsk()}${ledd(-b)}", fjern(b)),
                Linje("${a.norsk()}x $tegn ${rest.norsk()}", "Vi trekker sammen."),
                Linje(
                    if (negativ) "(${a.norsk()}x)/(${a.norsk()}) $riktig ${iParentes(rest)}/(${a.norsk()})" else "${a}x/$a $riktig ${iParentes(rest)}/$a",
                    "Vi deler på ${a.norsk()} på begge sider. " + if (negativ) "Da må vi snu tegnet." else "$a er positivt, så vi snur ikke tegnet.",
                ),
                Linje("x $riktig ${grense.norsk()}"),
            ),
        ),
        andreMaater = emptyList(),
        sjekk = Linje("${venstre(" · ${iParentes(proeve)}")} $tegn ${c.norsk()}", "Sjekk med x = ${proeve.norsk()}, som passer i svaret: ${verdi.norsk()} $tegn ${c.norsk()} stemmer."),
        kjenteFeil = kjenteFeil,
        instruks = "Løs ulikheten",
        ark = Likningsark(sporsmal, kjenteFeil, Linjetaster.ULIKHET),
    )
}
