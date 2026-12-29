package no.topplue.app

import android.content.ActivityNotFoundException
import android.content.ContentResolver
import android.net.Uri
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.CreateDocument
import androidx.activity.result.contract.ActivityResultContracts.OpenDocument
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import no.topplue.oppgaver.Fremgangsfil
import no.topplue.oppgaver.MAKS_FREMGANGSFIL
import no.topplue.oppgaver.lesFremgangsfil
import no.topplue.oppgaver.sammendrag
import no.topplue.oppgaver.tilFremgangsfil

private const val INGEN_FILVELGER = "Vi fant ingen app som kan velge filer."

/** Beskjeden etter at eleven har lagret eller hentet noe. */
private data class Svar(val tekst: String, val gikkBra: Boolean = false)

/** Lagrer fremgangen i en fil der eleven vil ha den, og henter den igjen. Telefonens egen filvelger gjør at appen ikke trenger noen tillatelser. */
@Composable
fun TaVarePaaFremgangen(lager: Historikklager, idag: LocalDate) {
    val filer = LocalContext.current.contentResolver
    val oppgaver = rememberCoroutineScope()
    var svar by remember { mutableStateOf<Svar?>(null) }
    var hentet by remember { mutableStateOf<Fremgangsfil?>(null) }
    val lagre = rememberLauncherForActivityResult(CreateDocument("text/plain")) { sted ->
        if (sted != null) oppgaver.launch { svar = filer.lagre(sted, lager.historikk.tilFremgangsfil()) }
    }
    val hent = rememberLauncherForActivityResult(OpenDocument()) { sted ->
        if (sted != null) oppgaver.launch {
            filer.hent(sted).fold(
                onSuccess = { if (it == null) svar = Svar("Dette er ikke en fremgangsfil fra Topplue.") else hentet = it },
                onFailure = { svar = Svar("Vi fikk ikke lest filen.") },
            )
        }
    }
    // Når fremgangen er hentet, blir siden lengre over boksen. Da må vi rulle etter, så eleven ser beskjeden.
    val synlig = remember { BringIntoViewRequester() }
    LaunchedEffect(svar) {
        if (svar != null) {
            withFrameNanos {}
            synlig.bringIntoView()
        }
    }
    fun velgFil(start: () -> Unit) {
        svar = null
        try {
            start()
        } catch (_: ActivityNotFoundException) {
            svar = Svar(INGEN_FILVELGER)
        }
    }

    Boks(MaterialTheme.colorScheme.surface) {
        Bokstittel("Ta vare på fremgangen")
        Text(
            "Alt ligger bare på denne telefonen. Skal du bytte telefon eller slette appen, kan du lagre svarene, nivåene og merkene i en fil. Påbegynte sudokubrett blir ikke med.",
            style = MaterialTheme.typography.bodyLarge,
        )
        val knapp = Modifier.fillMaxWidth().heightIn(min = 48.dp)
        OutlinedButton({ velgFil { lagre.launch("topplue-$idag.txt") } }, knapp, enabled = lager.historikk.hendelser.isNotEmpty()) { Text("Lagre i en fil") }
        // Noen filbehandlere vet ikke at en .txt-fil er tekst.
        OutlinedButton({ velgFil { hent.launch(arrayOf("text/*", "application/octet-stream")) } }, knapp) { Text("Hent fra en fil") }
        svar?.let {
            Box(Modifier.bringIntoViewRequester(synlig)) { Beskjed(it.tekst, if (it.gikkBra) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.error) }
        }
    }
    hentet?.let { fil ->
        HentDialog(
            fil, naa = lager.historikk.sammendrag(), harNoe = lager.historikk.hendelser.isNotEmpty(),
            onHent = {
                hentet = null
                svar = try {
                    lager.erstatt(fil.historikk)
                    Svar("Fremgangen er hentet. Velkommen tilbake.", gikkBra = true)
                } catch (e: IOException) {
                    Log.w("Topplue", "Kunne ikke ta i bruk fremgangen", e)
                    Svar("Vi fikk ikke lagret fremgangen på telefonen. Den gamle er ikke endret.")
                }
            },
            onAvbryt = { hentet = null },
        )
    }
}

@Composable
private fun HentDialog(fil: Fremgangsfil, naa: String, harNoe: Boolean, onHent: () -> Unit, onAvbryt: () -> Unit) = AlertDialog(
    onDismissRequest = onAvbryt,
    title = { Text(if (harNoe) "Bytte ut fremgangen?" else "Hente fremgangen?") },
    text = {
        Text(
            listOfNotNull(
                "I filen: ${fil.historikk.sammendrag()}.",
                if (harNoe) "På telefonen: $naa. Dette blir borte." else null,
                if (fil.ulesteLinjer == 0) null else "Vi forsto ikke ${fil.ulesteLinjer} av linjene i filen. Kommer den fra en nyere utgave, bør du oppdatere appen først.",
            ).joinToString("\n\n"),
        )
    },
    confirmButton = { TextButton(onHent) { Text(if (harNoe) "Bytt ut" else "Hent") } },
    dismissButton = { TextButton(onAvbryt) { Text("Avbryt") } },
)

/** Filen kan ligge på nettet hos en annen app, så dette kan ta tid. */
private suspend fun ContentResolver.lagre(sted: Uri, tekst: String): Svar = withContext(Dispatchers.IO) {
    runCatching { checkNotNull(openOutputStream(sted, "wt")).use { it.write(tekst.toByteArray()) } }.fold(
        onSuccess = { Svar("Fremgangen er lagret. Husk hvor du la den.", gikkBra = true) },
        onFailure = {
            Log.w("Topplue", "Kunne ikke lagre fremgangen", it)
            Svar("Vi fikk ikke lagret filen. Prøv et annet sted.")
        },
    )
}

private suspend fun ContentResolver.hent(sted: Uri): Result<Fremgangsfil?> = withContext(Dispatchers.IO) {
    runCatching {
        checkNotNull(openInputStream(sted)).use { it.lesHoyst(MAKS_FREMGANGSFIL) }?.let(::lesFremgangsfil)
    }.onFailure { Log.w("Topplue", "Kunne ikke lese fremgangen", it) }
}

/** Null når det er mer enn [maks] byte. Da slutter vi å lese. */
private fun InputStream.lesHoyst(maks: Int): String? {
    val lest = ByteArrayOutputStream()
    val del = ByteArray(DEFAULT_BUFFER_SIZE)
    while (lest.size() <= maks) {
        val antall = read(del)
        if (antall < 0) return lest.toByteArray().decodeToString()
        lest.write(del, 0, antall)
    }
    return null
}
