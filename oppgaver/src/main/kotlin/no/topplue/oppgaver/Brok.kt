package no.topplue.oppgaver

import java.math.BigInteger

/** En brøk som alltid er forkortet, med positiv nevner. To like store tall er derfor alltid like. */
class Brok private constructor(val teller: BigInteger, val nevner: BigInteger) {
    override fun equals(other: Any?) = other is Brok && teller == other.teller && nevner == other.nevner

    override fun hashCode() = 31 * teller.hashCode() + nevner.hashCode()

    override fun toString(): String =
        (if (teller.signum() < 0) "$MINUS" else "") + teller.abs() + if (nevner == BigInteger.ONE) "" else "/$nevner"

    companion object {
        fun av(teller: BigInteger, nevner: BigInteger): Brok {
            require(nevner.signum() != 0) { "Nevneren kan ikke være 0" }
            val deler = teller.gcd(nevner) * nevner.signum().toBigInteger()
            return Brok(teller / deler, nevner / deler)
        }

        fun av(teller: Int, nevner: Int) = av(teller.toBigInteger(), nevner.toBigInteger())
    }
}

private val gyldigBrok = Regex("""(\d+)/(\d+)""")

/** Leser et helt tall, et desimaltall eller en brøk. Gir null hvis svaret ikke er skrevet ferdig. */
fun lesBrok(tekst: String): Brok? {
    gyldigBrok.matchEntire(tekst.trim())?.let { treff ->
        val (teller, nevner) = treff.destructured
        return if (nevner.toBigInteger().signum() == 0) null else Brok.av(teller.toBigInteger(), nevner.toBigInteger())
    }
    val tall = lesTall(tekst) ?: return null
    return Brok.av(tall.unscaledValue(), BigInteger.TEN.pow(tall.scale()))
}

internal fun storsteFellesFaktor(a: Int, b: Int): Int = if (b == 0) a else storsteFellesFaktor(b, a % b)

internal fun minsteFellesnevner(a: Int, b: Int): Int = a / storsteFellesFaktor(a, b) * b
