package no.topplue.oppgaver

/** Siden med den nyeste utgaven. GitHub sender oss videre til en adresse som slutter på versjonen. */
const val SISTE_UTGAVE = "https://github.com/HumAnTarg3t/Topplue/releases/latest"

private val utgaveadresse = Regex("""https://github\.com/HumAnTarg3t/Topplue/releases/tag/v(\d{1,4}\.\d{1,2}\.\d{1,2})""")

/** Versjonen i adressen til en utgave. Alt annet enn våre egne utgaver gir null. */
fun versjonI(adresse: String?): String? = adresse?.let(utgaveadresse::matchEntire)?.groupValues?.get(1)

/** Sammenligner tall for tall, så 0.10.0 er nyere enn 0.9.0. */
fun erNyere(versjon: String, enn: String): Boolean =
    versjon.split(".").zip(enn.split(".")) { a, b -> a.toInt().compareTo(b.toInt()) }.firstOrNull { it != 0 } == 1
