package no.topplue.oppgaver

import java.math.BigDecimal
import kotlin.random.Random

private val kroner = Svarform.Tall(bak = " kr")

private val varer = listOf("genser", "jakke", "sekk", "lampe", "klokke", "hjelm")

/** 15 blir 0,15. */
private fun hundredeler(prosent: Int): String = BigDecimal.valueOf(prosent.toLong(), 2).norsk()

/** Tall det er lett å finne prosenten av i hodet. */
private val enkleTall = (20..120 step 10) + (200..900 step 100)

private fun erEnkelProsent(p: Int, hele: Int): Boolean = when (p) {
    5 -> hele % 20 == 0
    15 -> hele % 20 == 0 && 15 * hele / 100 <= 100
    25 -> hele % 4 == 0 && (hele <= 400 || hele % 200 == 0)
    75 -> hele % 4 == 0 && (hele <= 120 || hele in listOf(200, 400, 800))
    else -> true
}

internal fun prosentAvTall(random: Random): Oppgave {
    val p = listOf(5, 10, 15, 20, 25, 30, 50, 75).random(random)
    val hele = enkleTall.filter { erEnkelProsent(p, it) }.random(random)
    val svar = p * hele / 100
    val des = hundredeler(p)
    val ti = hele / 10
    return oppgave(
        "prosentAvTall", Nivaa.EN, "$p % av $hele", svar.norsk(),
        listOf(
            prosentIHodet(p, hele),
            Losning(
                "Regn med hundredeler", "Prosent betyr hundredel. Hvordan skriver du $p % som brøk?", "$p % er $p/100, altså $des. Gang det med $hele.",
                listOf(
                    Linje("$p % = $p/100", "Prosent betyr hundredel."),
                    Linje("$p/100 · $hele = $des · $hele"),
                    Linje("$des · $hele = $svar"),
                ),
            ),
        ),
        sjekk = null,
        kjenteFeil = listOfNotNull(
            when (p) {
                5 -> feil(ti, "Du har funnet 10 %. 5 % er halvparten av det.")
                15 -> feil(ti, "Du har funnet 10 %. Nå må du legge til 5 %.")
                20, 30 -> feil(ti, "Du har funnet 10 %. $p % er ${p / 10} ganger så mye.")
                75 -> feil(hele / 4, "Du har funnet 25 %. 75 % er 3 ganger så mye.")
                else -> null
            },
            if (p == 15) feil(ti / 2, "Du har funnet 5 %. Nå må du legge til 10 %.") else null,
            if (p != 10 && hele % p == 0) feil(hele / p, "Det ser ut som du delte $hele på $p. $p % betyr $p hundredeler av tallet.") else null,
            feil(hele - svar, "Det er det som er igjen når vi tar bort $p %. Her skal du finne $p % av tallet."),
            KjentFeil(BigDecimal.valueOf(10L * svar), "Sifrene er riktige, men kommaet har havnet på feil plass."),
            KjentFeil(BigDecimal.valueOf(svar.toLong(), 1), "Sifrene er riktige, men kommaet har havnet på feil plass."),
        ),
    )
}

/** Går via 10 %, 25 % eller 50 %, som er enkle brøkdeler. */
private fun prosentIHodet(p: Int, hele: Int): Losning {
    fun av(prosent: Int) = BigDecimal.valueOf(prosent.toLong() * hele, 2).norsk()
    val ti = Linje("$hele : 10 = ${av(10)}", "10 % er en tidel.")
    val fire = Linje("$hele : 4 = ${av(25)}", "25 % er en firedel.")
    val fem = Linje("${av(10)} : 2 = ${av(5)}", "5 % er halvparten av 10 %.")
    val (hint, linjer) = when (p) {
        5 -> "Hvor mye er 10 %?" to listOf(ti, fem)
        10 -> "Hvilken brøkdel er 10 %?" to listOf(ti)
        15 -> "Hvor mye er 10 %, og hvor mye er 5 %?" to listOf(ti, fem, Linje("${av(10)} + ${av(5)} = ${av(15)}", "10 % og 5 % er 15 % til sammen."))
        20, 30, 40 -> "Hvor mye er 10 %?" to listOf(ti, Linje("${p / 10} · ${av(10)} = ${av(p)}", "$p % er ${p / 10} ganger så mye som 10 %."))
        25 -> "Hvilken brøkdel er 25 %?" to listOf(fire)
        50 -> "Hvilken brøkdel er 50 %?" to listOf(Linje("$hele : 2 = ${av(50)}", "50 % er halvparten."))
        75 -> "Hvor mye er 25 %?" to listOf(fire, Linje("3 · ${av(25)} = ${av(75)}", "75 % er 3 ganger så mye som 25 %."))
        else -> error("$p % har ingen enkel vei")
    }
    val (foerste, forklaring) = linjer.first()
    return Losning("Regn i hodet", hint, "$forklaring Del $hele på ${foerste.substringAfter(" : ").substringBefore(" ")}.", linjer)
}

/** Priser der avslaget er lett å finne og trekke fra i hodet. */
private val enklePriser = ((100..400 step 20) + (150..350 step 100) + (500..1000 step 100)).sorted()

private fun erEnkeltAvslag(p: Int, pris: Int): Boolean {
    val kr = p * pris / 100
    return p * pris % 100 == 0 && (p != 15 || pris % 20 == 0) && (kr <= 50 || kr % 10 == 0 || (kr < 100 && kr % 5 == 0))
}

internal fun avslag(random: Random): Oppgave {
    val p = listOf(10, 15, 20, 25, 30, 40).random(random)
    val pris = enklePriser.filter { erEnkeltAvslag(p, it) }.random(random)
    val kr = p * pris / 100
    val svar = pris - kr
    val iHodet = prosentIHodet(p, pris)
    return oppgave(
        "avslag", Nivaa.TO, "En ${varer.random(random)} koster ${pris.norsk()} kr. Du får $p % avslag. Hva blir prisen?", svar.norsk(),
        listOf(
            Losning(
                "Finn avslaget og trekk fra", "Hvor mange kroner er avslaget?", iHodet.hint2,
                iHodet.linjer + Linje("$pris kr $MINUS $kr kr = $svar kr", "Vi trekker avslaget fra prisen."),
            ),
            Losning(
                "Finn hvor mange prosent du betaler", "Hvor mange prosent av prisen skal du betale?", "Hele prisen er 100 %. Trekk fra $p %.",
                listOf(
                    Linje("100 % $MINUS $p % = ${100 - p} %", "Så mye av prisen skal du betale."),
                    Linje("${hundredeler(100 - p)} · $pris kr = $svar kr"),
                ),
            ),
        ),
        Linje("$svar kr + $kr kr = $pris kr", "Sjekk: Ny pris og avslag er gammel pris til sammen."),
        listOfNotNull(
            feil(kr, "$kr kr er avslaget. Nå må du trekke det fra $pris kr."),
            feil(pris - p, "Det ser ut som du trakk fra $p kr. Avslaget er $p % av $pris kr."),
            if (p in listOf(15, 20, 30, 40)) feil(pris - pris / 10, "Det ser ut som du trakk fra 10 %. Avslaget er $p %.") else null,
            feil(pris + kr, "Det ser ut som du la til avslaget. Prisen skal bli lavere."),
        ),
        form = kroner,
    )
}

internal fun gammelPris(random: Random): Oppgave {
    val p = listOf(10, 15, 20, 25, 30, 40).random(random)
    val svar = 100 * random.nextInt(2, 13)
    val betaler = 100 - p
    val naa = svar * betaler / 100
    val ganget = (100 * naa).norsk()
    return oppgave(
        "gammelPris", Nivaa.TRE, "En ${varer.random(random)} koster $naa kr etter $p % avslag. Hva kostet den før?", svar.norsk(),
        listOf(
            Losning(
                "Lag en likning", "Hvilken pris er 100 %, den gamle eller den nye?", "Den gamle prisen er 100 %. Da er $naa kr det samme som $betaler % av den gamle prisen.",
                listOf(
                    Linje("100 % $MINUS $p % = $betaler %", "$naa kr er $betaler % av den gamle prisen."),
                    Linje("$betaler/100 · x = $naa", "Vi kaller den gamle prisen x."),
                    Linje("${betaler}x = $ganget", "Vi ganger med 100 på begge sider."),
                    Linje("${betaler}x/$betaler = $ganget/$betaler", "Vi deler på $betaler på begge sider."),
                    Linje("x = ${svar.norsk()}", "Den gamle prisen var ${svar.norsk()} kr."),
                ),
            ),
        ),
        Linje("${hundredeler(betaler)} · $svar kr = $naa kr", "Sjekk: $betaler % av den gamle prisen skal være den nye prisen."),
        listOf(
            KjentFeil(BigDecimal.valueOf(naa.toLong() * (100 + p), 2), "Det ser ut som du la til $p % av $naa kr. Men avslaget var $p % av den gamle prisen, ikke den nye."),
            feil(naa + p, "Det ser ut som du la til $p kr. Avslaget var $p % av den gamle prisen."),
            KjentFeil(BigDecimal.valueOf(naa.toLong() * betaler, 2), "Det ser ut som du trakk fra $p % en gang til. Den gamle prisen skal være høyere."),
        ),
        form = kroner,
    ).let { it.copy(ark = Prisark(it.sporsmal, p, naa, svar, it.kjenteFeil)) }
}
