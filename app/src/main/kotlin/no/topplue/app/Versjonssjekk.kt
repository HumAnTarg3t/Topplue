package no.topplue.app

import android.app.Application
import android.content.Context
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import no.topplue.oppgaver.SISTE_UTGAVE
import no.topplue.oppgaver.erNyere
import no.topplue.oppgaver.versjonI

private const val NYESTE = "nyeste"
private const val SJEKKET = "sjekket"

/** Spør GitHub om det finnes en nyere versjon. Det er det eneste appen bruker internett til. */
class Versjonssjekk(app: Application) {
    private val lager = app.getSharedPreferences("versjon", Context.MODE_PRIVATE)
    val installert: String = app.packageManager.getPackageInfo(app.packageName, 0).versionName.orEmpty()

    /** Den nyeste versjonen vi vet om. Den huskes, så knappen også er der uten nett. */
    private var nyeste by mutableStateOf(lager.getString(NYESTE, null))
    val nyVersjon: String? get() = nyeste?.takeIf { erNyere(it, enn = installert) }

    /** Om vi fikk svar sist. Null til den første sjekken er ferdig. */
    var fikkSvar by mutableStateOf<Boolean?>(null)
        private set

    /** Får vi ikke svar, prøver vi igjen neste gang appen åpnes. */
    suspend fun sjekkEnGangOmDagen(idag: LocalDate) {
        if (lager.getString(SJEKKET, null) != idag.toString()) sjekk(idag)
    }

    suspend fun sjekk(idag: LocalDate) {
        val svar = withContext(Dispatchers.IO) { hentNyeste() }
        fikkSvar = svar != null
        if (svar == null) return
        nyeste = svar
        lager.edit { putString(NYESTE, svar).putString(SJEKKET, idag.toString()) }
    }
}

private fun hentNyeste(): String? {
    val kobling = URL(SISTE_UTGAVE).openConnection() as HttpURLConnection
    return try {
        // Vi trenger bare å vite hvor GitHub sender oss, ikke selve siden.
        kobling.requestMethod = "HEAD"
        kobling.instanceFollowRedirects = false
        kobling.connectTimeout = 10_000
        kobling.readTimeout = 10_000
        // Ellers forteller Android hvilken telefon det er.
        kobling.setRequestProperty("User-Agent", "Topplue")
        kobling.responseCode
        versjonI(kobling.getHeaderField("Location"))
    } catch (_: IOException) {
        null
    } catch (_: SecurityException) {
        // På noen telefoner kan eieren nekte appen å bruke nettet.
        null
    } finally {
        kobling.disconnect()
    }
}

@Composable
fun NyVersjon(versjon: String, installert: String) = Boks(MaterialTheme.colorScheme.secondaryContainer) {
    val nettleser = LocalUriHandler.current
    var manglerNettleser by rememberSaveable { mutableStateOf(false) }
    Bokstittel("Topplue $versjon er ute")
    Text("Du har $installert. Last ned den nye fila fra GitHub og åpne den. Svarene og merkene dine blir værende.", style = MaterialTheme.typography.bodyLarge)
    Button(
        {
            manglerNettleser = try {
                nettleser.openUri(SISTE_UTGAVE)
                false
            } catch (_: IllegalArgumentException) {
                true
            }
        },
        Modifier.fillMaxWidth().heightIn(min = 48.dp),
    ) { Text("Oppdater") }
    if (manglerNettleser) Beskjed("Vi fant ingen nettleser. Du finner den nye versjonen på ${SISTE_UTGAVE.removePrefix("https://")}", MaterialTheme.colorScheme.error)
}
