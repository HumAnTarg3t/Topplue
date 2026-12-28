package no.topplue.oppgaver

import kotlin.random.Random

/** Tallrekker etter kapittel 10 i docs/metodeguide.md. */
internal val tallrekker: Map<Nivaa, List<Oppgavelager>> = mapOf(
    Nivaa.EN to listOf(::fastHoppOpp, ::fastHoppNed),
    Nivaa.TO to listOf(::voksendeHopp, ::dobling),
    Nivaa.TRE to listOf(::kvadrattall, ::toRegler),
)

private const val HINT_1 = "Hva skjer fra ett tall til det neste?"

private fun rekke(type: String, nivaa: Nivaa, tall: List<Int>, svar: Int, losning: Losning, sjekk: Linje, feil: List<KjentFeil>) =
    oppgave(
        type, nivaa, tall.joinToString(SKILLETEGN) { it.norsk() } + ", ?", svar.toBigDecimal(), listOf(losning), sjekk, feil,
        instruks = "Hvilket tall kommer nå?",
    )

/** Viser forskjellen mellom hvert par av nabotall. */
private fun forskjeller(tall: List<Int>): List<Linje> =
    tall.zipWithNext { a, b -> Linje(if (b > a) "$b $MINUS $a = ${b - a}" else "$a $MINUS $b = ${a - b}") }

private fun ramse(tall: List<Int>) = tall.dropLast(1).joinToString(SKILLETEGN) + " og " + tall.last()

private fun fastHoppOpp(random: Random): Oppgave {
    val hopp = random.nextInt(3, 13)
    val start = random.nextInt(1, 31)
    val tall = List(4) { start + it * hopp }
    val siste = tall.last()
    val svar = siste + hopp
    val foer = start - hopp
    fun regel(n: String) = "$hopp · $n" + when {
        foer > 0 -> " + $foer"
        foer < 0 -> " $MINUS ${-foer}"
        else -> ""
    }
    return rekke(
        "fastHoppOpp", Nivaa.EN, tall, svar,
        Losning(
            "Like store hopp", HINT_1, "Fra ${tall[0]} til ${tall[1]} er det $hopp. Er hoppet like stort hver gang?",
            forskjeller(tall) + Linje("$siste + $hopp = $svar", "Hoppet er $hopp hver gang, så vi legger til $hopp."),
        ),
        Linje("${regel("5")} = $svar", "Sjekk med en regel: tall nummer n er ${regel("n")}. Her er n = 5."),
        listOf(
            feil(svar + hopp, "Det ser ut som du hoppet to ganger. Neste tall er bare ett hopp på $hopp unna."),
            feil(siste - hopp, "Det ser ut som du gikk nedover. Tallene øker med $hopp."),
            feil(hopp, "Du har funnet hoppet. Nå må du legge det til $siste."),
        ),
    )
}

private fun fastHoppNed(random: Random): Oppgave {
    val hopp = random.nextInt(3, 13)
    val svar = random.nextInt(2, 41)
    val tall = List(4) { svar + (4 - it) * hopp }
    val siste = tall.last()
    val foer = tall.first() + hopp
    return rekke(
        "fastHoppNed", Nivaa.EN, tall, svar,
        Losning(
            "Like store hopp", HINT_1, "Fra ${tall[0]} ned til ${tall[1]} er det $hopp. Er hoppet like stort hver gang?",
            forskjeller(tall) + Linje("$siste $MINUS $hopp = $svar", "Hoppet er $hopp hver gang, så vi trekker fra $hopp."),
        ),
        Linje("$foer $MINUS $hopp · 5 = $svar", "Sjekk med en regel: tall nummer n er $foer $MINUS $hopp · n. Her er n = 5."),
        listOf(
            feil(svar - hopp, "Det ser ut som du hoppet to ganger. Neste tall er bare ett hopp på $hopp unna."),
            feil(siste + hopp, "Det ser ut som du gikk oppover. Tallene minker med $hopp."),
            feil(hopp, "Du har funnet hoppet. Nå må du trekke det fra $siste."),
        ),
    )
}

private fun voksendeHopp(random: Random): Oppgave {
    val foerste = random.nextInt(1, 8)
    val vekst = random.nextInt(1, 5)
    // 2, 3, 5, 8 kan også fortsette med 13, som er summen av de to siste. Slike rekker har to gode svar.
    val start = random.tall(1..15) { !(foerste == vekst && it == 2 * vekst) }
    val hopp = List(4) { foerste + it * vekst }
    val tall = hopp.take(3).runningFold(start, Int::plus)
    val siste = tall.last()
    val svar = siste + hopp[3]
    return rekke(
        "voksendeHopp", Nivaa.TO, tall, svar,
        Losning(
            "Hopp som vokser", "$HINT_1 Er hoppet like stort hver gang?",
            "Hoppene er ${ramse(hopp.take(3))}. Hvor stort blir det neste?",
            forskjeller(tall) + listOf(
                Linje("${hopp[2]} + $vekst = ${hopp[3]}", "Hoppene øker med $vekst hver gang. Dette er neste hopp."),
                Linje("$siste + ${hopp[3]} = $svar", "Så legger vi hoppet til det siste tallet."),
            ),
        ),
        Linje("$svar $MINUS $siste = ${hopp[3]}", "Sjekk: hoppene er ${ramse(hopp)}. De øker med $vekst hver gang."),
        listOf(
            feil(siste + hopp[2], "Det ser ut som du brukte samme hopp som sist. Hoppene øker med $vekst hver gang."),
            feil(hopp[3], "Du har funnet neste hopp. Nå må du legge det til $siste."),
            feil(siste + vekst, "Det ser ut som du la til $vekst. Det er hoppene som øker med $vekst, ikke tallene."),
        ),
    )
}

private fun dobling(random: Random): Oppgave {
    val start = random.nextInt(2, 26)
    val tall = List(4) { start shl it }
    val siste = tall.last()
    val svar = 2 * siste
    val sisteHopp = siste - tall[2]
    return rekke(
        "dobling", Nivaa.TO, tall, svar,
        Losning(
            "Tall som dobles", "$HINT_1 Kan det være ganging?",
            "2 · ${tall[0]} = ${tall[1]}. Passer det for de neste tallene også?",
            tall.zipWithNext { a, b -> Linje("2 · $a = $b") } + Linje("2 · $siste = $svar", "Hvert tall er det dobbelte av tallet foran."),
        ),
        Linje("$svar : 2 = $siste", "Sjekk ved å halvere."),
        listOf(
            feil(siste + sisteHopp, "Det ser ut som du la til $sisteHopp, som i forrige hopp. Hoppene blir større fordi tallene dobles."),
            feil(2 * svar, "Det ser ut som du doblet to ganger."),
            feil(sisteHopp, "Du har funnet det forrige hoppet. Se om du kan gange i stedet."),
        ),
    )
}

private fun kvadrattall(random: Random): Oppgave {
    val foerste = random.nextInt(1, 10)
    val n = foerste + 4
    val tall = List(4) { (foerste + it) * (foerste + it) }
    val siste = tall.last()
    val svar = n * n
    val sisteHopp = siste - tall[2]
    return rekke(
        "kvadrattall", Nivaa.TRE, tall, svar,
        Losning(
            "Kvadrattall", "Kjenner du igjen noen av tallene fra gangetabellen?",
            "${tall[1]} er ${foerste + 1} · ${foerste + 1}, og ${tall[2]} er ${foerste + 2} · ${foerste + 2}. Hva blir det neste?",
            List(4) { Linje("${foerste + it} · ${foerste + it} = ${tall[it]}") } +
                Linje("$n · $n = $svar", "Tallene er kvadrattall: et tall ganget med seg selv."),
        ),
        Linje("$svar $MINUS $siste = ${sisteHopp + 2}", "Sjekk: hoppene er ${ramse((tall + svar).zipWithNext { a, b -> b - a })}. De øker med 2 hver gang."),
        listOf(
            feil(siste + sisteHopp, "Det ser ut som du brukte samme hopp som sist. Hoppene øker med 2 hver gang."),
            feil((n + 1) * (n + 1), "Det er ${n + 1} · ${n + 1}. Du hoppet over $n · $n."),
            feil(2 * n, "Det ser ut som du regnet 2 · $n. Et kvadrattall er tallet ganget med seg selv: $n · $n."),
        ),
    )
}

private fun toRegler(random: Random): Oppgave =
    if (random.nextBoolean()) plussOgDobling(random) else plussOgMinus(random)

private fun plussOgDobling(random: Random): Oppgave {
    val pluss = random.nextInt(1, 8)
    val a = random.nextInt(1, 9)
    val b = a + pluss
    val c = 2 * b
    val d = c + pluss
    val e = 2 * d
    val svar = e + pluss
    return rekke(
        "toRegler", Nivaa.TRE, listOf(a, b, c, d, e), svar,
        Losning(
            "To regler på skift", "Passer den samme regelen hver gang, eller er det to regler på skift?",
            "Først legger vi til $pluss, og så dobler vi. Hvilken regel er det sin tur nå?",
            listOf(
                Linje("$a + $pluss = $b", "Første regel: legg til $pluss."),
                Linje("2 · $b = $c", "Andre regel: doble."),
                Linje("$c + $pluss = $d"),
                Linje("2 · $d = $e"),
                Linje("$e + $pluss = $svar", "Nå er det første regel sin tur igjen."),
            ),
        ),
        Linje("$svar $MINUS $e = $pluss", "Sjekk: hoppet er $pluss, som de andre gangene vi la til."),
        listOf(
            feil(2 * e, "Det ser ut som du doblet. Det gjorde vi sist, så nå er det den andre regelen sin tur."),
            feil(2 * svar, "Det ser ut som du brukte begge reglene. Neste tall er bare ett steg unna."),
        ),
    )
}

private fun plussOgMinus(random: Random): Oppgave {
    val pluss = random.nextInt(5, 13)
    val minus = random.nextInt(2, pluss - 1)
    val a = random.nextInt(3, 31)
    val b = a + pluss
    val c = b - minus
    val d = c + pluss
    val e = d - minus
    val svar = e + pluss
    return rekke(
        "toRegler", Nivaa.TRE, listOf(a, b, c, d, e), svar,
        Losning(
            "To regler på skift", "Passer den samme regelen hver gang, eller er det to regler på skift?",
            "Først legger vi til $pluss, og så trekker vi fra $minus. Hvilken regel er det sin tur nå?",
            listOf(
                Linje("$a + $pluss = $b", "Første regel: legg til $pluss."),
                Linje("$b $MINUS $minus = $c", "Andre regel: trekk fra $minus."),
                Linje("$c + $pluss = $d"),
                Linje("$d $MINUS $minus = $e"),
                Linje("$e + $pluss = $svar", "Nå er det første regel sin tur igjen."),
            ),
        ),
        Linje("$svar $MINUS $e = $pluss", "Sjekk: hoppet er $pluss, som de andre gangene vi la til."),
        listOf(
            feil(e - minus, "Det ser ut som du trakk fra $minus. Det gjorde vi sist, så nå er det den andre regelen sin tur."),
            feil(svar - minus, "Det ser ut som du brukte begge reglene. Neste tall er bare ett steg unna."),
        ),
    )
}
