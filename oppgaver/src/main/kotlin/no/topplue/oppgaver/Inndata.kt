package no.topplue.oppgaver

private const val MAKS_TEGN = 8
private const val MAKS_BOKSTAVER = 16

/** Svaret etter et trykk på en tast. Tegn som ikke passer inn, blir ikke med. */
fun Svarform.skriv(svar: String, tegn: Char): String = when {
    // Minus kan trykkes når som helst, og et trykk til tar det bort.
    tegn == MINUS -> if (svar.startsWith(MINUS)) svar.drop(1) else "$MINUS$svar"
    svar.length >= (if (this is Svarform.Tekst) MAKS_BOKSTAVER else MAKS_TEGN) -> svar
    tegn == '/' && (svar.trimStart(MINUS).isEmpty() || '/' in svar) -> svar
    tegn == ',' && ',' in svar -> svar
    tegn == ',' && svar.trimStart(MINUS).isEmpty() -> "${svar}0,"
    // Ingen tall begynner med en ekstra null.
    tegn.isDigit() && svar.trimStart(MINUS) == "0" -> svar.dropLast(1) + tegn
    else -> svar + tegn
}
