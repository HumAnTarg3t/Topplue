package no.topplue.oppgaver

import java.io.File
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Personvernteksten lover noe om appen. Her sjekker vi at løftene holder. */
class PersonvernTest {
    private val app = File("../app")

    @Test
    fun `appen ber ikke om noen tillatelser, og ingenting blir sikkerhetskopiert`() {
        val manifest = File(app, "src/main/AndroidManifest.xml").readText()
        assertFalse("uses-permission" in manifest)
        assertTrue("android:allowBackup=\"false\"" in manifest)
        val regler = File(app, "src/main/res/xml/data_extraction_rules.xml").readText()
        for (del in listOf("cloud-backup", "device-transfer")) {
            val innhold = regler.substringAfter("<$del>").substringBefore("</$del>")
            for (sted in listOf("root", "file", "database", "sharedpref", "external")) assertTrue("""<exclude domain="$sted" />""" in innhold, "$del $sted")
        }
    }

    @Test
    fun `appen bruker bare bibliotekene til Android og Compose`() {
        val avhengigheter = Regex("""implementation\((.*)\)""").findAll(File(app, "build.gradle.kts").readText()).map { it.groupValues[1] }.toList()
        assertTrue(avhengigheter.isNotEmpty())
        for (a in avhengigheter) assertTrue(a.startsWith("project(\":oppgaver\"") || listOf("libs.compose", "platform(libs.compose", "libs.activity", "libs.lifecycle").any(a::startsWith), a)
    }
}
