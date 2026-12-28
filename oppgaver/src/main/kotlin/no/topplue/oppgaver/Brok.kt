package no.topplue.oppgaver

import java.math.BigInteger

/** En brøk som alltid er forkortet, med positiv nevner. To like store tall er derfor alltid like. */
class Brok private constructor(val teller: BigInteger, val nevner: BigInteger) {
    operator fun plus(b: Brok) = av(teller * b.nevner + b.teller * nevner, nevner * b.nevner)

    operator fun minus(b: Brok) = av(teller * b.nevner - b.teller * nevner, nevner * b.nevner)

    operator fun times(b: Brok) = av(teller * b.teller, nevner * b.nevner)

    /** Null når [b] er 0. */
    fun delt(b: Brok): Brok? = if (b.teller.signum() == 0) null else av(teller * b.nevner, nevner * b.teller)

    operator fun unaryMinus() = Brok(-teller, nevner)

    operator fun compareTo(b: Brok) = (teller * b.nevner).compareTo(b.teller * nevner)

    val fortegn: Int get() = teller.signum()
    val erNull: Boolean get() = fortegn == 0
    val erHeltall: Boolean get() = nevner == BigInteger.ONE
    val abs: Brok get() = if (fortegn < 0) -this else this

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

private val gyldigBrok = Regex("""\(?(−?\d+)\)?/(\d+)""")

/** Leser et helt tall, et desimaltall eller en brøk. Gir null hvis svaret ikke er skrevet ferdig. */
fun lesBrok(tekst: String): Brok? {
    gyldigBrok.matchEntire(tekst.trim())?.let { treff ->
        val (teller, nevner) = treff.destructured
        return if (nevner.toBigInteger().signum() == 0) null else Brok.av(teller.replace(MINUS, '-').toBigInteger(), nevner.toBigInteger())
    }
    val tall = lesTall(tekst) ?: return null
    return Brok.av(tall.unscaledValue(), BigInteger.TEN.pow(tall.scale()))
}

internal fun storsteFellesFaktor(a: Int, b: Int): Int = if (b == 0) a else storsteFellesFaktor(b, a % b)

internal fun minsteFellesnevner(a: Int, b: Int): Int = a / storsteFellesFaktor(a, b) * b
