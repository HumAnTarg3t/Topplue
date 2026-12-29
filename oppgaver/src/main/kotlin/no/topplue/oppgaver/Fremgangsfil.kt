package no.topplue.oppgaver

/** Står først i filen, så vi kjenner den igjen. Er ikke en hendelse, så linjen er ikke med når vi leser dem. */
private const val FILHODE = "topplue;"
private const val FILUTGAVE = 1

/** Mange år med daglig bruk er langt under dette. En større fil er ikke vår, og kan fylle minnet. */
const val MAKS_FREMGANGSFIL = 20_000_000

/** Fremgangen fra en fil eleven har lagret selv. [ulesteLinjer] er de linjene vi ikke forsto. */
data class Fremgangsfil(val historikk: Historikk, val ulesteLinjer: Int)

/** Alt appen husker om eleven, som en fil man kan ta med til en ny telefon. */
fun Historikk.tilFremgangsfil(): String = (listOf("$FILHODE$FILUTGAVE") + hendelser.map { it.tilLinje() }).joinToString("\n", postfix = "\n")

/** Null når filen ikke kommer fra Topplue, eller når det ikke er noe i den. */
fun lesFremgangsfil(tekst: String): Fremgangsfil? {
    // Noen programmer legger et usynlig tegn først når de lagrer en tekstfil.
    val linjer = tekst.removePrefix("\uFEFF").lines().filter { it.isNotBlank() }
    if (linjer.firstOrNull()?.startsWith(FILHODE) != true) return null
    val hendelser = linjer.drop(1).mapNotNull(::lesHendelse)
    return if (hendelser.isEmpty()) null else Fremgangsfil(Historikk(hendelser), linjer.size - 1 - hendelser.size)
}

/** «423 svar og 12 merker, sist brukt 28. desember 2026» */
fun Historikk.sammendrag(): String {
    val merker = hendelser.count { it is Hendelse.NyttMerke }
    val sist = hendelser.maxOfOrNull { it.dag } ?: return "ingenting"
    return "$antallSvar svar og $merker ${if (merker == 1) "merke" else "merker"}, sist brukt ${sist.dayOfMonth}. ${MAANEDER[sist.monthValue - 1]} ${sist.year}"
}
