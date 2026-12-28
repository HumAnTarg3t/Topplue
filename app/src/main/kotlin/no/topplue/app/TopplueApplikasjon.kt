package no.topplue.app

import android.app.Application
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.io.File
import java.io.IOException
import java.time.LocalDate
import no.topplue.oppgaver.Hendelse
import no.topplue.oppgaver.Historikk
import no.topplue.oppgaver.Historikkfil
import no.topplue.oppgaver.Merke
import no.topplue.oppgaver.Paafunn
import no.topplue.oppgaver.medNyeMerker
import no.topplue.oppgaver.medPaafunn

class TopplueApplikasjon : Application() {
    val historikklager by lazy { Historikklager(Historikkfil(File(filesDir, "historikk.txt"))) }
}

val Application.historikklager: Historikklager get() = (this as TopplueApplikasjon).historikklager

/** Holder på historikken mens appen er åpen, og lagrer alt nytt på telefonen med en gang. */
class Historikklager(private val fil: Historikkfil) {
    var historikk by mutableStateOf(fil.les())
        private set

    /** Merkene eleven fikk da den siste runden, øvelsene eller sudokubrettet var ferdig. */
    var nyeMerker by mutableStateOf(emptyList<Merke>())
        private set

    fun leggTil(ny: Hendelse) {
        oppdater { it + ny }
    }

    /** Kalles når noe er ferdig, aldri midt i en oppgave. */
    fun meldMerker() {
        nyeMerker = oppdater { it.medNyeMerker(LocalDate.now()) }.map { (it as Hendelse.NyttMerke).merke }
    }

    fun nysgjerrig() {
        oppdater { it.medPaafunn(Paafunn.NYSGJERRIG, LocalDate.now()) }
        meldMerker()
    }

    /** [endring] kan bare legge til hendelser. Gir tilbake de nye. */
    fun oppdater(endring: (Historikk) -> Historikk): List<Hendelse> {
        val foer = historikk.hendelser.size
        historikk = endring(historikk)
        val nye = historikk.hendelser.drop(foer)
        try {
            fil.leggTil(nye)
        } catch (e: IOException) {
            // Full telefon skal ikke stoppe eleven midt i en oppgave.
            Log.w("Topplue", "Kunne ikke lagre historikken", e)
        }
        return nye
    }
}
