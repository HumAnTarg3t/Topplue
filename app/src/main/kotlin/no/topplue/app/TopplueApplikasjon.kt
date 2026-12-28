package no.topplue.app

import android.app.Application
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.io.File
import java.io.IOException
import no.topplue.oppgaver.Hendelse
import no.topplue.oppgaver.Historikk
import no.topplue.oppgaver.Historikkfil

class TopplueApplikasjon : Application() {
    val historikklager by lazy { Historikklager(Historikkfil(File(filesDir, "historikk.txt"))) }
}

val Application.historikklager: Historikklager get() = (this as TopplueApplikasjon).historikklager

/** Holder på historikken mens appen er åpen, og lagrer alt nytt på telefonen med en gang. */
class Historikklager(private val fil: Historikkfil) {
    var historikk by mutableStateOf(fil.les())
        private set

    fun leggTil(ny: Hendelse) = oppdater { it + ny }

    /** [endring] kan bare legge til hendelser. */
    fun oppdater(endring: (Historikk) -> Historikk) {
        val foer = historikk.hendelser.size
        historikk = endring(historikk)
        try {
            fil.leggTil(historikk.hendelser.drop(foer))
        } catch (e: IOException) {
            // Full telefon skal ikke stoppe eleven midt i en oppgave.
            Log.w("Topplue", "Kunne ikke lagre historikken", e)
        }
    }
}
