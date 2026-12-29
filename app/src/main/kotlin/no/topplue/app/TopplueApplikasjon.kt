package no.topplue.app

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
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
    val versjonssjekk by lazy { Versjonssjekk(this) }

    override fun onCreate() {
        super.onCreate()
        val standard = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { traad, feil ->
            // Krasjer appen på en oppgave, skal den ikke krasje på den samme hver gang den åpnes.
            lagretRunde.edit(commit = true) { clear() }
            standard?.uncaughtException(traad, feil)
        }
    }
}

val Application.historikklager: Historikklager get() = (this as TopplueApplikasjon).historikklager

val Application.versjonssjekk: Versjonssjekk get() = (this as TopplueApplikasjon).versjonssjekk

val Application.lagretRunde: SharedPreferences get() = getSharedPreferences("runde", Context.MODE_PRIVATE)

/** Holder på historikken mens appen er åpen, og lagrer alt nytt på telefonen med en gang. */
class Historikklager(private val fil: Historikkfil) {
    var historikk by mutableStateOf(fil.les())
        private set

    /** Merkene eleven fikk da den siste runden, øvelsene eller sudokubrettet var ferdig. */
    var nyeMerker by mutableStateOf(emptyList<Merke>())
        private set

    /** Det som ikke er lagret fordi telefonen var full. */
    private var ulagret by mutableStateOf(emptyList<Hendelse>())
    val lagringFeilet: Boolean get() = ulagret.isNotEmpty()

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

    /** Bytter ut alt eleven har gjort, med det som sto i en fil. */
    @Throws(IOException::class)
    fun erstatt(ny: Historikk) {
        fil.erstatt(ny)
        historikk = ny
        ulagret = emptyList()
        nyeMerker = emptyList()
    }

    /** [endring] kan bare legge til hendelser. Gir tilbake de nye. */
    fun oppdater(endring: (Historikk) -> Historikk): List<Hendelse> {
        val foer = historikk.hendelser.size
        historikk = endring(historikk)
        val nye = historikk.hendelser.drop(foer)
        lagre(nye)
        return nye
    }

    /** Lagrer [nye] og det som ikke gikk sist. Kalles også når eleven kommer tilbake, for da kan det være ryddet plass. */
    fun lagre(nye: List<Hendelse> = emptyList()) {
        val alle = ulagret + nye
        ulagret = try {
            fil.leggTil(alle)
            emptyList()
        } catch (e: IOException) {
            // Full telefon skal ikke stoppe eleven midt i en oppgave.
            Log.w("Topplue", "Kunne ikke lagre historikken", e)
            alle
        }
    }
}
