package no.topplue.oppgaver

// Kildene til muskler og kosthold. De står for seg selv fordi Kilder.kt trenger kategoriene, og disse kategoriene trenger kildene.

internal fun sml(navn: String, side: String) = Kilde("Store medisinske leksikon: $navn", "https://sml.snl.no/$side")
internal fun lille(navn: String, side: String) = Kilde("Lille norske leksikon: $navn", "https://lille.snl.no/$side")
internal fun mattilsynet(navn: String, side: String) = Kilde("Mattilsynet: $navn", "https://www.mattilsynet.no/mat-og-drikke/merking-av-mat/$side")

internal val MUSKLENE = sml("Musklene", "musklene")
internal val LILLE_MUSKLENE = lille("Musklene", "musklene")
internal val DELTAMUSKELEN = Kilde("Store norske leksikon: Deltamuskelen", "https://snl.no/deltamuskelen")
internal val STOLHET = sml("Stølhet", "st%C3%B8lhet")
internal val ARMHEVINGER = Kilde("NHI: Armhevinger", "https://nhi.no/trening/aktivitet-og-helse/treningsrad-generelle/armhevinger-den-perfekte-ovelsen")

internal val NAERINGSSTOFFER = sml("Næringsstoffer", "n%C3%A6ringsstoffer")
internal val LILLE_PROTEINER = lille("Proteiner", "proteiner")
internal val LILLE_FETT = lille("Fett", "fett")
internal val LILLE_KARBOHYDRATER = lille("Karbohydrater", "karbohydrater")
internal val LILLE_VITAMINER = lille("Vitaminer", "vitaminer")
internal val KOSTFIBER = sml("Kostfiber", "kostfiber")
internal val VANN = sml("Vann i kroppen", "vann_-_i_kroppen")
internal val HOLDBARHET = mattilsynet("Holdbarhetsmerking på matvarer", "holdbarhetsmerking-pa-matvarer")
internal val INGREDIENSLISTE = mattilsynet("Ingrediensliste og mengdeangivelse", "ingrediensliste-og-mengdeangivelse")
internal val NAERINGSDEKLARASJON = mattilsynet("Næringsdeklarasjon for ferdigpakket mat", "naeringsdeklarasjon-for-ferdigpakket-mat")
internal val MATVARETABELLEN = Kilde("Matvaretabellen", "https://www.matvaretabellen.no/")

/** Matvaretabellen skal nevnes slik, og vi må si fra når tallene er endret. Tabellen får nye tall hver januar. */
internal const val MATVARETABELLEN_MERKNAD = "Tallene er fra Matvaretabellen 2026, Mattilsynet (CC BY 4.0). I tabellene er de rundet av."

internal val KALSIUM = sml("Kalsium", "kalsium_-_i_kroppen")
internal val JERN = sml("Jern", "jern_-_i_kroppen")
internal val JOD = sml("Jod", "jod_-_i_kroppen")
internal val C_VITAMIN = sml("C-vitamin", "C-vitamin")
internal val D_VITAMIN = sml("D-vitamin", "D-vitamin")
internal val ALLERGENER = mattilsynet("Slik skal allergenene merkes", "slik-skal-allergenene-merkes")
internal val OPPBEVARING = Kilde("Mattilsynet: Råd for oppbevaring av mat og drikke", "https://www.mattilsynet.no/mat-og-drikke/forbrukere/rad-for-oppbevaring-av-mat")
