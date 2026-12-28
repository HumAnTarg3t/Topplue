package no.topplue.oppgaver

import java.math.BigDecimal

/**
 * Regner ut et uttrykk slik det står i appen, for eksempel «6 · 40 − 6 · 1». Kjenner ikke til
 * generatorene, og brukes derfor som en uavhengig kontroll av svar og utregninger.
 */
fun regnUt(uttrykk: String): BigDecimal {
    val deler = uttrykk.trim().split(" ")
    require(deler.size % 2 == 1) { "Ugyldig uttrykk: $uttrykk" }
    var sum = BigDecimal.ZERO
    var ledd = tall(deler[0])
    for (i in 1 until deler.size step 2) {
        val neste = tall(deler[i + 1])
        when (deler[i]) {
            "·" -> ledd *= neste
            ":" -> ledd = ledd.divide(neste)
            "+" -> { sum += ledd; ledd = neste }
            "−" -> { sum += ledd; ledd = neste.negate() }
            else -> error("Ukjent regnetegn i: $uttrykk")
        }
    }
    return sum + ledd
}

private fun tall(tekst: String): BigDecimal {
    require(Regex("""\d+(,\d+)?""").matches(tekst)) { "Ikke et norsk tall: $tekst" }
    return tekst.replace(',', '.').toBigDecimal()
}
