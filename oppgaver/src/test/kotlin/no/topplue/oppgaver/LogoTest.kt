package no.topplue.oppgaver

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Hodet med lua er tegnet både i appen og i logoen. Endrer vi det ene stedet, må det andre følge med. */
class LogoTest {
    private val tegninger = File("../app/src/main/res/drawable")

    private fun streker(navn: String) =
        Regex("""android:pathData="([^"]+)"""").findAll(File(tegninger, "$navn.xml").readText()).map { it.groupValues[1] }.toList()

    @Test
    fun `logoen og appen har samme hode og lue`() {
        val figur = listOf("ic_hodeform", "ic_hode", "ic_lue").flatMap(::streker)
        assertEquals(8, figur.size)
        for (fil in listOf("topplue-logo.svg", "topplue-ikon.svg")) {
            val iLogoen = Regex("""<path d="([^"]+)"""").findAll(File("../docs/logo/$fil").readText()).map { it.groupValues[1] }.toList()
            assertEquals(figur, iLogoen, fil)
        }
    }

    @Test
    fun `appikonet og forsiden bruker den samme lua`() {
        val ikon = File(tegninger, "ic_launcher_forgrunn.xml").readText()
        assertEquals(listOf("ic_hodeform", "ic_hode", "ic_lue"), Regex("""@drawable/(\w+)""").findAll(ikon).map { it.groupValues[1] }.toList())
        assertTrue("R.drawable.ic_lue)" in File("../app/src/main/kotlin/no/topplue/app/Lue.kt").readText())
        // Det ensfargede ikonet har plusstegn som hull, så bare dusken og ansiktet er helt like.
        val ensfarget = streker("ic_launcher_ensfarget")
        assertTrue(ensfarget.containsAll(streker("ic_hode") + streker("ic_lue").first()))
    }
}
