package no.topplue.oppgaver

import java.math.BigDecimal
import kotlin.random.Random

/** Måleenheter og tid etter kapittel 16 i docs/metodeguide.md. Klokka står i Klokke.kt. */
internal val maalOgTid: Map<Nivaa, List<Oppgavelager>> = mapOf(
    Nivaa.EN to listOf(::lengde, ::masseOgVolum, ::klokka, ::timerOgMinutter),
    Nivaa.TO to listOf(::lengdeMedKomma, ::masseOgVolumMedKomma, ::digitalklokke, ::viserTilDigital, ::digitalTilViser, ::tidFram),
    Nivaa.TRE to listOf(::toEnheter, ::timerMedKomma, ::tidMellom),
)

/** [kort] er symbolet, som «cm», og [navn] er likt i entall og flertall. */
private enum class Enhet(val kort: String, val navn: String) {
    MIL("mil", "mil"), KM("km", "kilometer"), M("m", "meter"), DM("dm", "desimeter"), CM("cm", "centimeter"), MM("mm", "millimeter"),
    KG("kg", "kilogram"), HG("hg", "hektogram"), G("g", "gram"),
    L("l", "liter"), DL("dl", "desiliter"), CL("cl", "centiliter"), ML("ml", "milliliter"),
}

/** Det går [faktor] av [liten] på én [stor]. [huskeregel] sier hvorfor. */
private class Omgjoring(val stor: Enhet, val liten: Enhet, val faktor: Int, val huskeregel: String) {
    val regel get() = Linje("1 ${stor.kort} = $faktor ${liten.kort}", huskeregel)
}

private const val KILO = "Kilo betyr tusen."
private const val HEKTO = "Hekto betyr hundre."
private const val DESI = "Desi betyr tidel."
private const val CENTI = "Centi betyr hundredel."
private const val MILLI = "Milli betyr tusendel."

private val lengder = listOf(
    Omgjoring(Enhet.MIL, Enhet.KM, 10, "En norsk mil er 10 kilometer."),
    Omgjoring(Enhet.KM, Enhet.M, 1000, KILO),
    Omgjoring(Enhet.M, Enhet.DM, 10, DESI),
    Omgjoring(Enhet.M, Enhet.CM, 100, CENTI),
    Omgjoring(Enhet.M, Enhet.MM, 1000, MILLI),
    Omgjoring(Enhet.DM, Enhet.CM, 10, "En desimeter er en tidel av en meter, og en centimeter er en hundredel."),
    Omgjoring(Enhet.CM, Enhet.MM, 10, "En centimeter er en hundredel av en meter, og en millimeter er en tusendel."),
)

private val masserOgVolumer = listOf(
    Omgjoring(Enhet.KG, Enhet.G, 1000, KILO),
    Omgjoring(Enhet.KG, Enhet.HG, 10, "Kilo betyr tusen, og hekto betyr hundre."),
    Omgjoring(Enhet.HG, Enhet.G, 100, HEKTO),
    Omgjoring(Enhet.L, Enhet.DL, 10, DESI),
    Omgjoring(Enhet.L, Enhet.CL, 100, CENTI),
    Omgjoring(Enhet.L, Enhet.ML, 1000, MILLI),
    Omgjoring(Enhet.DL, Enhet.ML, 100, "En desiliter er en tidel av en liter, og en milliliter er en tusendel."),
)

private fun lengde(random: Random) = heltall("lengde", lengder, random)

private fun masseOgVolum(random: Random) = heltall("masseOgVolum", masserOgVolumer, random)

private fun heltall(type: String, enheter: List<Omgjoring>, random: Random): Oppgave {
    val om = enheter.random(random)
    // 10 mil er 100 km, men da er svaret på den motsatte oppgaven det samme som regelen i hintet.
    return gjoerOm(type, Nivaa.EN, om, random.tall(2..12) { it != om.faktor }.toBigDecimal(), tilMindre = random.nextInt(3) > 0)
}

private fun lengdeMedKomma(random: Random) = desimaltall("lengdeMedKomma", lengder, random)

private fun masseOgVolumMedKomma(random: Random) = desimaltall("masseOgVolumMedKomma", masserOgVolumer, random)

/** Så mange desimaler at det blir et helt tall av den minste enheten. */
private fun desimaltall(type: String, enheter: List<Omgjoring>, random: Random): Oppgave {
    val om = enheter.random(random)
    val antall = if (om.faktor > 10 && random.nextBoolean()) {
        BigDecimal.valueOf(random.tall(5..295) { it % 5 == 0 && it % 10 != 0 }.toLong(), 2)
    } else {
        tideler(random.tall(1..59) { it % 10 != 0 })
    }
    return gjoerOm(type, Nivaa.TO, om, antall, tilMindre = random.nextBoolean())
}

/** [antall] av den største enheten, gjort om til den minste eller motsatt. */
private fun gjoerOm(type: String, nivaa: Nivaa, om: Omgjoring, antall: BigDecimal, tilMindre: Boolean): Oppgave {
    val (stor, liten) = om.stor to om.liten
    val f = om.faktor
    val faktor = f.toBigDecimal()
    val ganget = antall * faktor
    val (fra, til) = if (tilMindre) stor to liten else liten to stor
    val (gitt, svar) = if (tilMindre) antall to ganget else ganget to antall
    val (x, y) = gitt.norsk() to svar.norsk()
    val plasser = when (f) { 10 -> "én plass"; 100 -> "to plasser"; else -> "tre plasser" }
    val harKomma = antall.stripTrailingZeros().scale() > 0
    val hint1 = "Hvor mange ${liten.navn} er det i 1 ${stor.navn}?"
    val losninger = if (tilMindre) {
        listOfNotNull(
            Losning(
                "Gjør om til en mindre enhet", hint1, "${om.regel.regning}. ${if (harKomma) "Gang $x med $f." else "Hvor mye blir da $x slike?"}",
                listOf(om.regel, Linje("$x · $f ${liten.kort} = $y ${liten.kort}", if (harKomma) "Når vi ganger med $f, flytter vi kommaet $plasser til høyre." else "$x ${stor.kort} er $x slike.")),
            ),
            if (harKomma && antall > BigDecimal.ONE) delOpp(om, antall) else null,
        )
    } else {
        listOf(
            Losning(
                "Gjør om til en større enhet", hint1, "${om.regel.regning}. ${if (harKomma) "Del $x på $f." else "Hvor mange ganger går $f opp i $x?"}",
                listOf(om.regel, Linje("$x : $f = $y", if (harKomma) "Når vi deler på $f, flytter vi kommaet $plasser til venstre." else "Så mange ganger går $f opp i $x.")),
            ),
        )
    }
    val feil = listOf(10, 100, 1000).filter { it != f }.map {
        val galt = if (tilMindre) antall * it.toBigDecimal() else ganget.divide(it.toBigDecimal())
        KjentFeil(galt, "Det ser ut som du regnet med $it ${liten.kort} i 1 ${stor.kort}. Det er $f.")
    } + if (tilMindre) {
        KjentFeil(antall.divide(faktor), "Det ser ut som du delte. 1 ${liten.kort} er mindre enn 1 ${stor.kort}, så det må bli flere av dem.")
    } else {
        KjentFeil(ganget * faktor, "Det ser ut som du ganget. 1 ${stor.kort} er mer enn 1 ${liten.kort}, så det må bli færre av dem.")
    }
    return oppgave(
        type, nivaa, "Hvor mange ${til.navn} er $x ${fra.navn}?", y, losninger,
        Linje(if (tilMindre) "$y : $f = $x" else "$y · $f = $x", "Sjekk med motsatt regneart."),
        feil, form = Svarform.Tall(bak = " ${til.kort}"),
    )
}

/** 2,3 m er 2 m og 0,3 m. */
private fun delOpp(om: Omgjoring, antall: BigDecimal): Losning {
    val hele = antall.toBigInteger().toBigDecimal()
    val rest = antall - hele
    val faktor = om.faktor.toBigDecimal()
    val kort = om.liten.kort
    return Losning(
        "Ta de hele for seg", "Hvor mye er ${hele.norsk()} ${om.stor.navn}, og hvor mye er resten?",
        "${hele.norsk()} · ${om.faktor} = ${(hele * faktor).norsk()}. Så mangler ${rest.norsk()} ${om.stor.kort}.",
        listOf(
            Linje("${hele.norsk()} · ${om.faktor} $kort = ${(hele * faktor).norsk()} $kort", "Vi begynner med ${hele.norsk()} ${om.stor.kort}."),
            Linje("${rest.norsk()} · ${om.faktor} $kort = ${(rest * faktor).norsk()} $kort", "Så tar vi resten, som er ${rest.norsk()} ${om.stor.kort}."),
            Linje("${(hele * faktor).norsk()} $kort + ${(rest * faktor).norsk()} $kort = ${(antall * faktor).norsk()} $kort", "Til slutt legger vi sammen."),
        ),
    )
}

private fun toEnheter(random: Random): Oppgave {
    val om = (lengder + masserOgVolumer).random(random)
    val f = om.faktor
    val a = random.nextInt(1, 10)
    // Små tall gjør at det må stå en null i midten, og det er der det går galt.
    val b = when (f) {
        10 -> random.nextInt(1, 10)
        100 -> if (random.nextInt(3) > 0) random.nextInt(1, 10) else random.nextInt(11, 100)
        else -> if (random.nextInt(3) > 0) 5 * random.nextInt(1, 20) else 50 * random.nextInt(2, 20)
    }
    val (stor, liten) = om.stor to om.liten
    val hele = a * f
    val svar = hele + b
    val feil = listOf(
        feil("$a$b".toInt(), "Det ser ut som du satte tallene etter hverandre. $a ${stor.kort} er ${hele.norsk()} ${liten.kort}, og så kommer $b ${liten.kort} i tillegg."),
        feil(a + b, "Det ser ut som du la sammen $a og $b. De har ikke samme enhet, så du må gjøre om $a ${stor.kort} først."),
    ) + listOf(10, 100, 1000).filter { it != f }.map { feil(a * it + b, "Det ser ut som du regnet med $it ${liten.kort} i 1 ${stor.kort}. Det er $f.") } +
        feil(hele, "Du mangler $b ${liten.kort}.")
    return oppgave(
        "toEnheter", Nivaa.TRE, "Hvor mange ${liten.navn} er $a ${stor.kort} og $b ${liten.kort}?", svar.norsk(),
        listOf(
            Losning(
                "Gjør om til samme enhet først", "Hvor mange ${liten.navn} er $a ${stor.navn}?", "${om.regel.regning}. Gjør om $a ${stor.kort}, og legg til $b ${liten.kort}.",
                listOfNotNull(
                    om.regel,
                    if (a == 1) null else Linje("$a · $f ${liten.kort} = ${hele.norsk()} ${liten.kort}", "Så mye er $a ${stor.kort}."),
                    Linje("${hele.norsk()} ${liten.kort} + $b ${liten.kort} = ${svar.norsk()} ${liten.kort}", "Nå har de samme enhet, og da kan vi legge sammen."),
                ),
            ),
        ),
        Linje("${svar.norsk()} ${liten.kort} $MINUS $b ${liten.kort} = ${hele.norsk()} ${liten.kort}", "Sjekk: Resten skal være $a ${stor.kort}."),
        feil, form = Svarform.Tall(bak = " ${liten.kort}"),
    )
}
