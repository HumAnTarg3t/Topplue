package no.topplue.oppgaver

import java.io.File

/** Historikken i en tekstfil med én hendelse på hver linje. Nye hendelser legges bare til, så gamle kan ikke bli skadet. */
class Historikkfil(private val fil: File) {
    fun les(): Historikk = Historikk(if (fil.exists()) fil.readLines().mapNotNull(::lesHendelse) else emptyList())

    fun leggTil(nye: List<Hendelse>) {
        if (nye.isEmpty()) return
        // Ble telefonen slått av midt i en linje, må den nye begynne på en egen linje.
        val foran = if (sluttMangler()) "\n" else ""
        fil.appendText(foran + nye.joinToString("") { it.tilLinje() + "\n" })
    }

    private fun sluttMangler(): Boolean = fil.length() > 0 && fil.inputStream().use {
        it.skip(fil.length() - 1)
        it.read() != '\n'.code
    }
}
