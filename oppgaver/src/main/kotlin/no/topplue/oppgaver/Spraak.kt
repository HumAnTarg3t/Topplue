package no.topplue.oppgaver

private val hermetegn = Regex("«([^»]+)»")
private val skille = Regex(" → | eller ")

/** Engelske ord som bare er nevnt i en forklaring, og derfor ikke hører til én oppgave. */
private val NEVNT = setOf("two", "have", "day", "break", "fast", "whether", "four", "elephant")

private fun Oppgave.erEngelsk(tekst: String) = tekst.lowercase().let { it in engelsk || it in NEVNT }

/** Om eleven svarer på engelsk. Da leses alle svar likt, så uttalen ikke røper hvilket som er riktig. */
val Oppgave.svarPaaEngelsk: Boolean
    get() = engelsk.isNotEmpty() && (form is Svarform.Tekst || form is Svarform.Valg && form.alternativer.all { erEngelsk(it) })

/**
 * Delene av [tekst] som er engelske, så skjermleseren kan uttale dem riktig.
 * Inne i en norsk setning står engelsk alltid i hermetegn, men det gjør også norske ord.
 */
fun Oppgave.engelskeDeler(tekst: String): List<IntRange> {
    if (engelsk.isEmpty()) return emptyList()
    val sitater = hermetegn.findAll(tekst).toList()
    if (sitater.isEmpty()) {
        var start = 0
        return skille.split(tekst).mapNotNull { del ->
            val plass = tekst.indexOf(del, start)
            start = plass + del.length
            (plass until start).takeIf { erEngelsk(del) }
        }
    }
    return sitater.filter { m ->
        val foran = tekst.substring(0, m.range.first)
        val norsk = foran.endsWith("norske ") || tekst.startsWith(" heter «", m.range.last + 1) ||
            !svarPaaEngelsk && (foran.endsWith("Svaret er ") || foran.endsWith("svar er ") || foran.endsWith("Du svarte "))
        !norsk && erEngelsk(m.groupValues[1])
    }.map { it.groups[1]!!.range }
}
