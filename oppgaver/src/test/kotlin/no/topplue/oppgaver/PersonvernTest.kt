package no.topplue.oppgaver

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Personvernteksten lover noe om appen. Her sjekker vi at løftene holder. */
class PersonvernTest {
    private val app = File("../app")

    @Test
    fun `appen ber bare om internett, og ingenting blir sikkerhetskopiert`() {
        val manifest = File(app, "src/main/AndroidManifest.xml").readText()
        assertEquals(listOf("android.permission.INTERNET"), Regex("""uses-permission[^>]*android:name="([^"]*)""").findAll(manifest).map { it.groupValues[1] }.toList())
        assertTrue("android:allowBackup=\"false\"" in manifest)
        val regler = File(app, "src/main/res/xml/data_extraction_rules.xml").readText()
        for (del in listOf("cloud-backup", "device-transfer")) {
            val innhold = regler.substringAfter("<$del>").substringBefore("</$del>")
            for (sted in listOf("root", "file", "database", "sharedpref", "external")) assertTrue("""<exclude domain="$sted" />""" in innhold, "$del $sted")
        }
    }

    @Test
    fun `internett brukes bare til aa spoerre GitHub om det finnes en ny versjon`() {
        val nett = Regex("""java\.net\.(?!URLEncoder|URLDecoder)|javax\.net|android\.net\.(http|Network|Connectivity|wifi)|android\.webkit|openConnection|DownloadManager|Socket""")
        val filer = listOf(File(app, "src/main"), File("src/main")).flatMap { it.walkTopDown().filter { fil -> fil.extension in listOf("kt", "java") } }
        assertTrue(filer.size > 50)
        assertEquals(listOf("Versjonssjekk.kt"), filer.filter { nett.containsMatchIn(it.readText()) }.map { it.name })
        val sjekk = filer.single { it.name == "Versjonssjekk.kt" }.readText()
        // Én adresse, bare spørsmålet, og ingen opplysninger om telefonen.
        assertEquals(listOf("URL(SISTE_UTGAVE).openConnection()"), Regex("""\bURL\(.*?\)\.\w+\(\)""").findAll(sjekk).map { it.value }.toList())
        assertTrue("requestMethod = \"HEAD\"" in sjekk && "outputStream" !in sjekk)
        assertEquals(listOf("\"User-Agent\", \"Topplue\""), Regex("""RequestProperty\((.*)\)""").findAll(sjekk).map { it.groupValues[1] }.toList())
        assertTrue(SISTE_UTGAVE.startsWith("https://github.com/HumAnTarg3t/Topplue/"))
    }

    @Test
    fun `appen bruker bare bibliotekene til Android og Compose`() {
        val avhengigheter = Regex("""implementation\((.*)\)""").findAll(File(app, "build.gradle.kts").readText()).map { it.groupValues[1] }.toList()
        assertTrue(avhengigheter.isNotEmpty())
        for (a in avhengigheter) assertTrue(a.startsWith("project(\":oppgaver\"") || listOf("libs.compose", "platform(libs.compose", "libs.activity", "libs.lifecycle").any(a::startsWith), a)
    }
}
