package no.topplue.oppgaver

import java.math.BigDecimal

const val MINUS = '−'
private const val HARDT_MELLOMROM = '\u00A0'

/** Skriver tallet på norsk: desimalkomma, ekte minustegn og mellomrom i tall med fem sifre eller mer. */
fun BigDecimal.norsk(): String {
    val tekst = stripTrailingZeros().abs().toPlainString()
    val hele = tekst.substringBefore('.')
    val desimaler = tekst.substringAfter('.', "")
    return buildString {
        if (signum() < 0) append(MINUS)
        append(if (hele.length >= 5) grupper(hele) else hele)
        if (desimaler.isNotEmpty()) append(',').append(desimaler)
    }
}

fun Int.norsk(): String = toBigDecimal().norsk()

private fun grupper(hele: String): String =
    hele.reversed().chunked(3).joinToString(HARDT_MELLOMROM.toString()).reversed()

private val gyldigTall = Regex("""-?\d+(\.\d+)?""")

/** Leser et tall slik eleven skriver det. Gir null hvis teksten ikke er et helt tall eller desimaltall. */
fun lesTall(tekst: String): BigDecimal? {
    val renset = tekst.filterNot { it.isWhitespace() || it == HARDT_MELLOMROM }
        .replace(MINUS, '-')
        .replace(',', '.')
    return if (gyldigTall.matches(renset)) renset.toBigDecimal() else null
}

/** Lager et desimaltall av tideler: 38 blir 3,8. */
internal fun tideler(antall: Int): BigDecimal = BigDecimal.valueOf(antall.toLong(), 1)
