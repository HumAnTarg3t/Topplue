package no.topplue.oppgaver

import java.io.File
import java.io.IOException
import java.io.RandomAccessFile
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/** Historikken i en tekstfil med én hendelse på hver linje. Nye hendelser legges bare til, så gamle kan ikke bli skadet. */
class Historikkfil(private val fil: File) {
    fun les(): Historikk = Historikk(if (fil.exists()) fil.readLines().mapNotNull(::lesHendelse) else emptyList())

    fun leggTil(nye: List<Hendelse>) {
        if (nye.isEmpty()) return
        // Ble telefonen slått av midt i en linje, må den nye begynne på en egen linje.
        val foran = if (sluttMangler()) "\n" else ""
        val lengde = fil.length()
        try {
            fil.appendText(foran + nye.joinToString("") { it.tilLinje() + "\n" })
        } catch (e: IOException) {
            // Ble telefonen full midt i, tar vi bort det som kom med, så ingenting står to ganger når vi prøver igjen.
            try {
                RandomAccessFile(fil, "rw").use { it.setLength(lengde) }
            } catch (ogsaa: IOException) {
                e.addSuppressed(ogsaa)
            }
            throw e
        }
    }

    /** Bytter ut alt. Går noe galt underveis, er den gamle filen urørt. */
    fun erstatt(historikk: Historikk) {
        val ny = File(fil.path + ".ny")
        ny.writeText(historikk.hendelser.joinToString("") { it.tilLinje() + "\n" })
        Files.move(ny.toPath(), fil.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
    }

    private fun sluttMangler(): Boolean = fil.length() > 0 && fil.inputStream().use {
        it.skip(fil.length() - 1)
        it.read() != '\n'.code
    }
}
