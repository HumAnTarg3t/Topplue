package no.topplue.oppgaver

import java.math.BigInteger

/** Et eksakt tall som en forkortet brøk. Egen klasse i testene, så de ikke lener seg på koden de tester. */
data class Verdi(val t: BigInteger, val n: BigInteger) {
    operator fun plus(o: Verdi) = verdi(t * o.n + o.t * n, n * o.n)
    operator fun minus(o: Verdi) = verdi(t * o.n - o.t * n, n * o.n)
    operator fun times(o: Verdi) = verdi(t * o.t, n * o.n)
    operator fun div(o: Verdi) = verdi(t * o.n, n * o.t)
    operator fun compareTo(o: Verdi) = (t * o.n).compareTo(o.t * n)
}

fun verdi(t: BigInteger, n: BigInteger): Verdi {
    require(n.signum() != 0) { "Deling på 0" }
    val g = t.gcd(n) * n.signum().toBigInteger()
    return Verdi(t / g, n / g)
}

fun verdi(t: Int, n: Int = 1) = verdi(t.toBigInteger(), n.toBigInteger())

/**
 * Regner ut et uttrykk slik det står i appen, for eksempel «6 · 40 − 6 · 1», «(2 · 9)/(3 · 10)»,
 * «√(9 + 16)» eller «3x + 5». Kjenner ikke til generatorene, og er derfor en uavhengig kontroll.
 */
fun regnUt(uttrykk: String, x: Verdi? = null): Verdi = Regner(uttrykk.filterNot { it == ' ' || it == '\u00A0' }.replace("kr", ""), x).alt()

/** Alt måles i mm, g, ml eller sekunder. Tabellen er skrevet for hånd, og ikke hentet fra appen. */
val ENHETER: Map<String, Verdi> = mapOf(
    "mm" to 1, "cm" to 10, "dm" to 100, "m" to 1000, "km" to 1_000_000, "mil" to 10_000_000,
    "g" to 1, "hg" to 100, "kg" to 1000,
    "ml" to 1, "cl" to 10, "dl" to 100, "l" to 1000,
    "s" to 1, "min" to 60, "minutt" to 60, "time" to 3600, "timer" to 3600, "døgn" to 86_400,
).mapValues { verdi(it.value) }
private val enhet = Regex("(${ENHETER.keys.sortedByDescending { it.length }.joinToString("|")})(?![\\p{L}²³])")

private const val HEVET = "⁰¹²³⁴⁵⁶⁷⁸⁹"

private class Regner(private val s: String, private val x: Verdi?) {
    private var i = 0

    private fun naa() = s.getOrNull(i)
    private fun ta(c: Char) = (naa() == c).also { if (it) i++ }

    fun alt(): Verdi = sum().also { require(i == s.length) { "Ugyldig uttrykk: $s ved plass $i" } }

    private fun sum(): Verdi {
        var v = produkt()
        while (true) v = if (ta('+')) v + produkt() else if (ta('−')) v - produkt() else return v
    }

    private fun produkt(): Verdi {
        var v = fortegn()
        while (true) v = if (ta('·')) v * fortegn() else if (ta(':')) v / fortegn() else return v
    }

    private fun fortegn(): Verdi = if (ta('−')) verdi(0) - fortegn() else brok()

    private fun brok(): Verdi = potens().let { if (ta('/')) it / potens() else it }

    private fun potens(): Verdi {
        val grunntall = if (ta('√')) rot(potens()) else atom()
        val e = buildString { while (naa() != null && naa()!! in HEVET) append(HEVET.indexOf(s[i++])) }
        val v = if (e.isEmpty()) grunntall else (1..e.toInt()).fold(verdi(1)) { p, _ -> p * grunntall }
        return if (ta('%')) v / verdi(100) else v
    }

    private fun rot(v: Verdi): Verdi {
        val r = v.t.sqrt()
        require(v.n == BigInteger.ONE && r * r == v.t) { "Ikke et kvadrattall: $v" }
        return verdi(r, BigInteger.ONE)
    }

    private fun atom(): Verdi {
        if (ta('(')) return sum().also { require(ta(')')) { "Mangler ) i $s" } }
        if (ta('x')) return requireNotNull(x) { "Ukjent x i $s" }
        val tall = Regex("""\d+(,\d+)?""").matchAt(s, i)?.value ?: error("Ikke et norsk tall ved plass $i i $s")
        i += tall.length
        val desimaler = tall.substringAfter(',', "").length
        val v = verdi(tall.replace(",", "").toBigInteger(), BigInteger.TEN.pow(desimaler))
        enhet.matchAt(s, i)?.value?.let { i += it.length; return v * ENHETER.getValue(it) }
        return if (ta('x')) v * requireNotNull(x) { "Ukjent x i $s" } else v
    }
}
