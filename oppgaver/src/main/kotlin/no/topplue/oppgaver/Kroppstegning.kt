package no.topplue.oppgaver

private typealias Punkter = List<Pair<Double, Double>>

private fun punkter(vararg tall: Number): Punkter = tall.map { it.toDouble() }.chunked(2) { (x, y) -> x to y }

/** En myk, lukket form gjennom alle punktene. */
private fun myk(p: Punkter): String {
    fun punkt(nr: Int) = p[nr.mod(p.size)]
    // Hver bue får retning fra naboene, så overgangen mellom to buer blir jevn.
    val buer = p.indices.joinToString(" ") { nr ->
        val (foer, fra) = punkt(nr - 1) to punkt(nr)
        val (til, etter) = punkt(nr + 1) to punkt(nr + 2)
        "C" + listOf(
            fra.first + (til.first - foer.first) / 6, fra.second + (til.second - foer.second) / 6,
            til.first - (etter.first - fra.first) / 6, til.second - (etter.second - fra.second) / 6, til.first, til.second,
        ).joinToString(" ") { tall(it) }
    }
    return "M${tall(p[0].first)} ${tall(p[0].second)} $buer Z"
}

/** Formen på begge sider av kroppen. Midten er x = 0, og tallene gjelder den ene siden. */
private fun beggeSider(p: Punkter): List<String> = listOf(myk(p), myk(p.map { (x, y) -> -x to y }))

private val OMRISS: List<String> = listOf(sirkel(0.0, 10.5, 9.5), rektangel(-5.0, 16.0, 10.0, 14.0)) +
    beggeSider(punkter(-1, 24, 5, 25, 12, 28, 19, 30, 22, 36, 18, 47, 15.5, 58, 14, 68, 15.5, 78, 18, 87, 9, 95, -1, 95)) +
    beggeSider(punkter(17, 30, 23, 31, 26.5, 37, 28, 46, 30, 56, 32.5, 64, 34, 75, 34, 85, 36, 93, 33, 98, 29.5, 93, 29, 85, 27, 76, 24, 67, 22, 58, 19.5, 48, 16, 40)) +
    beggeSider(punkter(0.6, 90, 9, 84, 18, 86, 18.5, 97, 17, 110, 15, 122, 16, 133, 15, 145, 12.5, 157, 12.5, 164, 16, 169, 11, 171, 6, 169, 6.5, 156, 4.5, 145, 3.4, 133, 4, 122, 2.2, 109, 0.8, 98))

/** Muskler som er med på tegningen, men som vi ikke spør om. */
private val ANDRE_FORAN: List<String> = listOf(
    punkter(9.8, 49, 15.5, 49, 14, 59, 12.8, 68, 14.5, 78, 9.5, 84, 9, 70),
    punkter(24, 62, 29.5, 61, 32, 69, 32, 78, 30.5, 84, 27.6, 76, 25, 69),
    punkter(10.5, 128, 14.6, 131, 13.8, 142, 11.2, 154, 9.6, 142),
    punkter(5, 129, 8.6, 128, 8.4, 143, 7, 150, 5, 141),
).flatMap(::beggeSider)

private val ANDRE_BAK: List<String> = listOf(
    punkter(12.6, 36.5, 17, 34, 20.5, 38.5, 16.5, 41, 12, 41),
    punkter(24, 62, 29.5, 61, 32, 69, 32, 78, 30.5, 84, 27.6, 76, 25, 69),
).flatMap(::beggeSider)

private val FORAN: Map<Muskel, List<String>> = mapOf(
    Muskel.KAPPE to beggeSider(punkter(5.3, 22, 7, 25.4, 15, 28.6, 9, 29, 5.3, 27.6)),
    Muskel.DELTA to beggeSider(punkter(17, 31, 22, 31.6, 25.8, 36, 27, 45, 23.6, 43, 20, 37)),
    Muskel.BRYST to beggeSider(punkter(0.9, 33, 8, 31.4, 15.4, 32.4, 19.2, 38, 17, 44.5, 10.5, 47, 0.9, 44.6)),
    Muskel.BICEPS to beggeSider(punkter(20.3, 42.5, 24, 45.2, 27.4, 49, 28.8, 56, 27, 60, 23.6, 57, 21.2, 50)),
    Muskel.MAGE to listOf(0.8 to 6.6, -6.6 - 0.8 to 6.6).flatMap { (x, bredde) -> listOf(48.6 to 7.6, 57.4 to 7.6, 66.2 to 8.6, 76.0 to 11.0).map { (y, hoyde) -> rektangel(x, y, bredde, hoyde, 2.4) } },
    Muskel.QUADRICEPS to beggeSider(punkter(4, 97, 9, 90, 16.4, 91, 16.8, 101, 15, 113, 12.4, 120, 7, 120.5, 4.6, 113, 3, 105)),
)

private val BAK: Map<Muskel, List<String>> = mapOf(
    Muskel.KAPPE to beggeSider(punkter(0.5, 19, 4, 20.5, 5.6, 25.6, 16, 30.6, 11.5, 36.5, 7, 45, 0.5, 60)),
    Muskel.DELTA to beggeSider(punkter(18, 31.6, 22.5, 32, 25.8, 36, 27, 45, 23.8, 42, 20.4, 37.4)),
    Muskel.TRICEPS to beggeSider(punkter(20.3, 42, 24, 44.6, 27.8, 48.4, 29.2, 56, 27, 60, 23.4, 57, 20.8, 50)),
    Muskel.RYGG to beggeSider(punkter(8.4, 45, 12, 43, 18.4, 42.4, 17.4, 51, 14.6, 61, 12.6, 69, 5.6, 76, 0.8, 79, 0.8, 64)),
    Muskel.SETE to beggeSider(punkter(0.8, 83, 8, 78.6, 15, 81, 17.4, 89, 13.6, 97, 6, 98.6, 0.8, 95)),
    Muskel.HAMSTRINGS to beggeSider(punkter(2.8, 101, 9, 101.4, 16.6, 98, 16.6, 108, 14.4, 120, 11.6, 121, 9.4, 116, 7, 121.4, 4.8, 119, 3, 110)),
    Muskel.LEGG to beggeSider(punkter(4.4, 127.6, 9.4, 125.4, 15, 128, 15.4, 137, 12.8, 146, 9.4, 150, 6.2, 146, 3.9, 137)),
)

private const val BREDDE = 200.0
private const val HOYDE = 196.0

/** Den samme kroppen forfra og bakfra, med musklene til [this] i rødt. Beskrivelsen sier hvor det er rødt, og ikke hva musklene heter. */
internal fun Muskel.bilde(): Bilde {
    fun side(muskler: Map<Muskel, List<String>>, andre: List<String>, x: Double, tekst: String): List<Lag> = listOf(
        Lag.Gruppe(
            OMRISS.map { Lag.Flate(it, Farge.FORTAU) } + andre.map { Lag.Flate(it, Farge.GRAA) } +
                muskler.flatMap { (muskel, stier) -> stier.map { Lag.Flate(it, if (muskel == this) Farge.ROED else Farge.GRAA) } },
            x, 7.0,
        ),
        Lag.Skrift(tekst, x, 191.0, 7.0, Farge.SVART, 80.0),
    )
    return Bilde(
        "En kropp tegnet forfra og bakfra. De røde musklene sitter $sted.",
        Vektortegning(BREDDE, HOYDE, listOf(Lag.Flate(rektangel(0.0, 0.0, BREDDE, HOYDE, 12.0), Farge.HVIT)) + side(FORAN, ANDRE_FORAN, 52.0, "FORFRA") + side(BAK, ANDRE_BAK, 148.0, "BAKFRA")),
    )
}
