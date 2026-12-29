package no.topplue.oppgaver

// Ordene i norskoppgavene. De er kontrollert mot Norsk ordbank og NB Uttale med verktoy/kontroller_norsk.py.
// Skriptet leser tabellene her, så hold på formatet: én rad per linje, og felt skilt med « | ».

internal fun ord(tekst: String): List<String> = tekst.trimIndent().split(Regex("\\s+"))

internal fun tabell(tekst: String): List<List<String>> = tekst.trimIndent().lines().map { it.split(" | ") }

/** Ord med én til fire stavelser. */
internal val STAVELSESORD = ord("""
    bil katt hai vei snø båt fjell sau øy skog venn brød strand tau mai stein røyk ost tann tre
    eple banan jente sykkel vinter nøkkel gitar kanin vindu blomster genser pause papir gutten søndag håndball vaffel tiger fotball måned
    appelsin telefon tomater radio leilighet sommerfugl elefant september museum ananas skolesekk regnbue paraply fødselsdag eventyr spagetti kalender oktober butikken røykvarsler
    sjokolade familie pannekake datamaskin bibliotek trampoline krokodille marmelade temperatur termometer matematikk geografi helikopter ambulanse vaskemaskin fargeblyant fotballbane leiligheten fødselsdagen eventyrbok
""")

/** Setning, riktig ord, galt ord og eventuelt hva det gale ordet betyr. */
internal val KONSONANTER = tabell("""
    Han tok på seg en varm ___. | hatt | hat | «Hat» er å mislike noen veldig sterkt.
    Husk å si ___ for maten. | takk | tak | «Tak» er det øverste på et hus.
    Kan jeg låne en ___ å skrive med? | penn | pen | «Pen» betyr fin å se på.
    Det er kaldt, så ta på deg en ___. | jakke | jake
    Jeg har mistet en ___ til døra. | nøkkel | nøkel
    Vi leide en ___ i fjellet. | hytte | hyte
    Vi har en ___ dør. | grønn | grøn
    De ___ hjem etter skolen. | gikk | gik
    Vi fant en grønn ___ i skogen. | bille | bile | «Bile» er å kjøre bil.
    Han slo inn spikeren med en ___. | hammer | hamer
    De skal ___ et nytt hus. | bygge | byge | «Byge» er en kort regnskur.
    Boka ___ på bordet. | ligger | liger
    Sola ___ i dag. | skinner | skiner
    Han har hull i ___. | sokken | soken
    Kan du ___ døra? | lukke | luke | «Luke» er å ta bort ugress.
    Postbudet kom med en ___. | pakke | pake
    Kniven ligger i en ___. | skuff | skuf
    Du må ___ til middag. | komme | kome
    Hun ser dårlig uten ___. | briller | briler
    Huset har en bratt ___. | trapp | trap
    Jeg fryser på ___. | føttene | føtene
    Hun har mistet en ___. | vott | vot
    Han ___ gitar i et band. | spiller | spiler | «Spiler» er tynne pinner, som i en paraply.
    Regnet trommer på ___. | taket | takket | «Takket» kommer av å takke.
    Vi kjøpte ___ i butikken. | mat | matt | «Matt» betyr uten glans.
    Vi gikk tur i ___. | skogen | skoggen
    Hun bærer varene i en ___. | pose | posse
    Det var en ___ dag på stranda. | fin | finn | «Finn» kommer av å finne.
    Barna ___ i snøen. | leker | lekker | «Lekker» er det et rør gjør når vannet renner ut.
    Hun ___ en spennende bok. | leser | lesser | «Lesser» er å laste noe på en bil.
    Vi la en hvit ___ på bordet. | duk | dukk | «Dukk» kommer av å dukke under vann.
    Vi reiste med ___ til øya. | båt | bått
    De bor i et gult ___. | hus | huss
    Hunden har fire ___. | poter | potter | «Potter» er noe vi planter blomster i.
    Uka har sju ___. | dager | dagger
    Toget går om en ___. | time | timme
    Musa er ___. | liten | litten
    Jeg ___ ikke hva hun heter. | vet | vett | «Vett» er å være klok.
    Vi kokte ___ til middag. | ris | riss | «Riss» er en enkel tegning.
    Klovnen har rød ___. | nese | nesse
""")

/** Setning og de to delene av et sammensatt ord. */
internal val SAMMENSATTE = tabell("""
    Vi spiste ___ til dessert. | sjokolade | kake
    Hun har en ny ___ på ryggen. | skole | sekk
    Jeg trenger en ny ___. | tann | børste
    Vi så en ___ på TV. | fotball | kamp
    Vi skal ha ___ til middag. | kylling | filet
    Valpen sover i et ___. | hunde | hus
    Vi kjøpte ___ på bakeriet. | kanel | boller
    Vi fant en ledig ___ til bilen. | parkerings | plass
    Jeg drikker ___ til frokost. | appelsin | juice
    Barna møttes på ___. | leke | plassen
    Det henger en ___ over bordet. | tak | lampe
    Vi feiret henne med en stor ___. | bursdags | kake
    Han tok på seg en blå ___. | regn | jakke
    Hele skolen er ___. | røyk | fri
    Moren min jobber på et ___. | syke | hus
    Vi stekte ___ på stranda. | grill | pølser
    Vi skal på ___ i helga. | hytte | tur
    Jeg har mistet en ___. | hus | nøkkel
    Sykkelen står i et ___. | sykkel | stativ
    Han leser en ___ hver kveld. | tegne | serie
""")

/** Setning, riktig skrivemåte, gal skrivemåte og uttrykk som skrives på samme måte. */
internal val FASTE_UTTRYKK = tabell("""
    Skal vi gå på kino ___? | i dag | idag | «i går» og «i fjor»
    Vi ses ___. | i morgen | imorgen | «i dag» og «i går»
    Vi flyttet hit ___. | i fjor | ifjor | «i dag» og «i år»
    Alle elevene var ___ i timen. | til stede | tilstede | «til bords» og «til fots»
    Det ble varmere ___. | etter hvert | etterhvert | «etter at»
    Stolen er gammel, men ___ i god stand. | for øvrig | forøvrig | «for alltid» og «for lengst»
    Jeg kommer ___ på lørdag. | i hvert fall | ihvertfall | «i beste fall» og «i verste fall»
    Toget har gått ___. | for lengst | forlengst | «for øvrig» og «for alltid»
    Det kan regne, og ___ blir vi hjemme. | i så fall | isåfall | «i beste fall» og «i verste fall»
    Det regnet, men vi gikk tur ___. | like fullt | likefullt | «like godt» og «like gjerne»
    Alle passasjerene er ___ i båten. | om bord | ombord | «over bord» og «til bords»
    Det er ___ fem kilometer til byen. | om lag | omlag | «om bord» og «om igjen»
    Hatten blåste ___. | over bord | overbord | «om bord» og «til bords»
    Vi er fem søsken ___. | til sammen | tilsammen | «til dels» og «til stede»
    Vi dro hjem ___ kampen var slutt. | etter at | etterat | «etter hvert»
    De løp ___ i full fart. | av gårde | avgårde | «av sted» og «av og til»
    Hunden spiste opp ___. | alt sammen | altsammen | «alle sammen»
    Veien var ___ dekket av snø. | til dels | tildels | «til sammen» og «til stede»
    Jeg vil ___ være med. | så klart | såklart | «så vidt» og «så lenge»
    Vi gikk ___ skogen. | igjennom | i gjennom | «gjennom» og «imellom»
    Vi spiser først og leker ___. | etterpå | etter på | «etterkant» og «ettermiddag»
    Det regnet, men vi badet ___. | likevel | like vel | «likeså» og «likedan»
    Vi stoppet for å spise ___. | underveis | under veis | «undertiden»
""")

/** Setning, riktig ord og tre gale skrivemåter. Ingen av de gale er ord på bokmål. */
internal val KJ_OG_SJ = tabell("""
    Hun har en blå ___. | kjole | sjole | skjole | tjole
    Vi spiser ikke ___ på fredager. | kjøtt | sjøtt | skøtt | tjøtt
    Vil du ha en ___? | kjeks | sjeks | skjeks | tjeks
    Vi lager mat på ___. | kjøkkenet | sjøkkenet | skjøkkenet | tjøkkenet
    Melka står i ___. | kjøleskapet | sjøleskapet | skjøleskapet | tjøleskapet
    Eventyret handler om en ___. | kjempe | sjempe | skjempe | tjempe
    Vi må ___ melk. | kjøpe | sjøpe | skjøpe | tjøpe
    Filmen var ___. | kjedelig | sjedelig | skjedelig | tjedelig
    Vi så en film på ___. | kino | kjino | sjino | skino
    Han fikk et ___ på kinnet. | kyss | kjyss | sjyss | tjyss
    Jeg kjøpte en ___ epler. | kilo | kjilo | sjilo | skilo
    Vi grillet ___ til middag. | kylling | kjylling | sjylling | tjylling
    De giftet seg i en ___. | kirke | kjirke | sjirke | skirke
    Skatten lå i en ___. | kiste | kjiste | sjiste | skiste
    Bestefar bor ved ___. | kysten | kjysten | sjysten | skysten
    Hun drikker varm ___. | sjokolade | skjokolade | kjokolade | tjokolade
    Moren hans er ___ på jobben. | sjef | skjef | kjef | tjef
    Vi spiller ___ på skolen. | sjakk | skjakk | kjakk | tjakk
    Dette er en god ___. | sjanse | skjanse | kjanse | tjanse
    Bussen har en ny ___. | sjåfør | skjåfør | kjåfør | tjåfør
    Jeg vasker håret med ___. | sjampo | skjampo | kjampo | tjampo
    Hun prøvde å ___ gaven. | skjule | sjule | kjule | tjule
    Bestefar har langt ___. | skjegg | sjegg | kjegg | tjegg
    Det er kaldt, så ta på deg et ___. | skjerf | sjerf | kjerf | tjerf
    Vi fant et fint ___ på stranda. | skjell | sjell | kjell | tjell
    Vi så et ___ på museet. | skjelett | sjelett | kjelett | tjelett
    Hun er flink til å stå på ___. | ski | sji | skji | kji
    Det er ikke en ___ på himmelen. | sky | skjy | kjy | tjy
    Sola begynte å ___. | skinne | sjinne | skjinne | kjinne
    Vi satt i ___ under treet. | skyggen | sjyggen | skjyggen | kjyggen
    Jeg vil ha en ___ med ost. | skive | sjive | skjive | kjive
    Det henger et ___ på døra. | skilt | sjilt | skjilt | kjilt
""")

internal val INTETKJONN = ord("eple hus barn tog vindu hjul glass brev brød telt speil fjell teppe språk kjøkken skap ansikt hjerte øye bilde")
internal val HANKJONN = ord("bil skole stol hund katt sykkel nøkkel banan båt vinter")
internal val HUNKJONN = ord("jente bok dør klokke avis lampe tann elv hånd hytte")

/** Setning og riktig ord. Bytter vi ut «får» med «fikk», blir det fortsatt en setning. Med «for» blir det tull. */
internal val FOR_ELLER_FAAR = tabell("""
    Hun ___ ny sykkel. | får
    Jeg ___ ikke sove. | får
    Vi ___ besøk av bestemor. | får
    Han ___ god hjelp av læreren. | får
    Du ___ en klem. | får
    De ___ tvillinger. | får
    Katten ___ mat to ganger om dagen. | får
    Jeg ___ vondt i hodet av bråket. | får
    Hun ___ lov til å være oppe lenge. | får
    Vi ___ pizza til middag. | får
    Han ___ ikke opp døra. | får
    Barna ___ is på stranda. | får
    Læreren ___ mange spørsmål. | får
    Planten ___ nye blader. | får
    Du ___ svar på brevet. | får
    Hunden ___ gå uten bånd. | får
    Vi ___ snø hver vinter. | får
    Jeg ___ lyst på kakao. | får
    Laget ___ straffespark. | får
    Hun ___ gode karakterer. | får
    Han ___ skylda hver gang. | får
    De ___ det ikke til. | får
    Takk ___ maten. | for
    Skoene er ___ små. | for
    Hun er redd ___ hunder. | for
    Han la seg, ___ han var trøtt. | for
    Vi sparer ___ å reise. | for
    De flyttet hit ___ to år siden. | for
    Boka passer ___ alle. | for
    Det er ___ kaldt til å bade. | for
    Hva er det ___ noe? | for
    Jeg kom ___ sent til timen. | for
    Hun jobber ___ kommunen. | for
    Han har ansvar ___ maten. | for
    Vi heier på dem, ___ de er flinke. | for
    Jeg betalte hundre kroner ___ lua. | for
    Hun trakk ___ gardinene. | for
    Han vant ___ første gang. | for
    Vi tok bussen i stedet ___ toget. | for
    Det skjedde ___ lenge siden. | for
    Hun snakket ___ fort. | for
    Han er kjent ___ vaflene sine. | for
    Hun stemte ___ forslaget. | for
    Turen er bra ___ helsa. | for
""")

/** Setning, riktig ord og setningen i fortid. */
internal val OG_ELLER_AA = tabell("""
    Hun sitter ___ leser. | og | Hun satt og leste.
    Han står ___ venter. | og | Han sto og ventet.
    Katten ligger ___ sover. | og | Katten lå og sov.
    De synger ___ danser. | og | De sang og danset.
    Vi spiser ___ drikker. | og | Vi spiste og drakk.
    Han går ___ nynner. | og | Han gikk og nynnet.
    Jeg pusser tennene ___ legger meg. | og | Jeg pusset tennene og la meg.
    Hun åpner døra ___ går inn. | og | Hun åpnet døra og gikk inn.
    Barna løper ___ leker. | og | Barna løp og lekte.
    Hunden bjeffer ___ logrer. | og | Hunden bjeffet og logret.
    Han ringer ___ spør. | og | Han ringte og spurte.
    Hun ler ___ smiler. | og | Hun lo og smilte.
    Jeg henter boka ___ leser høyt. | og | Jeg hentet boka og leste høyt.
    Han faller ___ slår seg. | og | Han falt og slo seg.
    Hun må spise ___ drikke. | og | Hun spiste og drakk.
    Vi skal synge ___ danse. | og | Vi sang og danset.
    Han kan lese ___ skrive. | og | Han leste og skrev.
    De vil bade ___ sole seg. | og | De badet og solte seg.
    Vi må vaske ___ rydde. | og | Vi vasket og ryddet.
    Du kan male ___ tegne. | og | Du malte og tegnet.
    Jeg liker ___ lese. | å | Jeg likte å lese.
    Hun begynner ___ gråte. | å | Hun begynte å gråte.
    Vi prøver ___ finne nøkkelen. | å | Vi prøvde å finne nøkkelen.
    Han klarer ___ svømme langt. | å | Han klarte å svømme langt.
    De trenger ___ hvile. | å | De trengte å hvile.
    Vi pleier ___ spise tidlig. | å | Vi pleide å spise tidlig.
    Han våger ___ hoppe. | å | Han våget å hoppe.
    Hunden nekter ___ gå ut. | å | Hunden nektet å gå ut.
    De fortsetter ___ spille. | å | De fortsatte å spille.
    Jeg ønsker ___ hjelpe. | å | Jeg ønsket å hjelpe.
    Hun er flink til ___ tegne. | å | Hun var flink til å tegne.
    Vi gleder oss til ___ reise. | å | Vi gledet oss til å reise.
    Han er redd for ___ falle. | å | Han var redd for å falle.
    Det er gøy ___ stå på ski. | å | Det var gøy å stå på ski.
    Stolen er god ___ sitte i. | å | Stolen var god å sitte i.
    Han sparer for ___ kjøpe sykkel. | å | Han sparte for å kjøpe sykkel.
    Han må lære ___ svømme. | å | Han lærte å svømme.
    Hun vil prøve ___ hoppe. | å | Hun prøvde å hoppe.
    Vi må huske ___ ringe. | å | Vi husket å ringe.
    Jeg skal begynne ___ trene. | å | Jeg begynte å trene.
""")

/** Ett ord, flere ord, hva de betyr, og en setning til hver. */
internal val TO_BETYDNINGER = tabell("""
    overalt | over alt | alle steder | mer enn alt annet | Vi lette ___ etter nøkkelen. | Han elsker henne ___ i verden.
    altfor | alt for | mye mer enn det som er bra | absolutt alt, til hjelp for noen | Suppa er ___ varm. | Hun gjør ___ barna sine.
    ifølge | i følge | det noen sier eller skriver | sammen med noen | Det blir regn, ___ værmeldingen. | Vi gikk ___ med naboen.
    ettersom | etter som | fordi | etter hvert som | Vi ble hjemme, ___ det regnet. | Det ble kaldere ___ kvelden gikk.
    engang | en gang | til og med, etter ordet ikke | én gang, eller for lenge siden | Han sa ikke ___ hei. | Det var ___ en konge.
    også | og så | i tillegg | og etterpå | Jeg vil ___ være med. | Vi spiste, ___ gikk vi hjem.
    kanskje | kan skje | det er mulig | noe kan hende | Vi reiser ___ på lørdag. | Ulykker ___ fort.
    ettermiddag | etter middag | en del av dagen | når middagen er spist | Vi møttes en ___ i mai. | Jeg tar oppvasken rett ___.
    småkaker | små kaker | en egen type kaker | kaker som er små | Vi baker sju slag ___ til jul. | Bakeren lagde én stor og to ___.
    blåbær | blå bær | en bestemt type bær | bær som har blå farge | Vi plukket ___ og tyttebær i skogen. | Busken hadde både hvite og ___.
    lammelår | lamme lår | kjøtt fra et lam | lår uten krefter | Vi spiste ___ i påsken. | Etter skituren hadde jeg helt ___.
    gulrot | gul rot | en grønnsak | en rot som har gul farge | Kaninen spiste en ___. | Planten har en lang, ___.
    hvitløk | hvit løk | en løk med sterk smak | en løk som har hvit farge | Det er ___ i tomatsausen. | Han kjøpte én rød og én ___.
    dyrlege | dyr lege | en lege for dyr | en lege som koster mye | Katten må til en ___. | Regningen var høy, for det var en ___.
""")

/** Nye ord og slang som har festet seg: ordklasse, ord, hva det betyr, en setning med ordet, og hvordan ordet ble til. */
internal val NYE_ORD = tabell("""
    substantiv | selfie | bilde du tar av deg selv | Hun tok en selfie på toppen av fjellet. | Ordet er lånt fra engelsk, der «self» betyr «selv».
    substantiv | emneknagg | merkelapp som samler innlegg om samme tema | Bildet fikk en emneknagg, så andre kunne finne det. | Ordet er satt sammen av «emne» og «knagg». På engelsk heter det «hashtag».
    substantiv | nettroll | person som provoserer andre på internett | Et nettroll skrev stygge ting under bildet. | Ordet er satt sammen av «nett» og «troll». Når tre like konsonanter møtes, skriver vi bare to.
    substantiv | flyskam | dårlig samvittighet for en flyreise | Hun fikk flyskam og tok nattoget hjem. | Ordet er satt sammen av «fly» og «skam».
    substantiv | skjermtid | hvor lenge du ser på mobil eller nettbrett | Familien ble enig om én time skjermtid om dagen. Det gjaldt visst ikke pappa. | Ordet er satt sammen av «skjerm» og «tid».
    substantiv | nettvett | fornuftig oppførsel på internett | Klassen lærte nettvett før alle fikk nettbrett. | Ordet er satt sammen av «nett» og «vett», på samme måte som «fjellvett».
    substantiv | språkmodell | program som kan lage tekst | En språkmodell skrev talen på fire sekunder, og det hørtes alle. | Ordet er satt sammen av «språk» og «modell».
    substantiv | ledetekst | beskjed du skriver til et dataprogram | Etter en lang ledetekst fikk hun nesten det bildet hun ba om. | Ordet er satt sammen av «lede» og «tekst». På engelsk heter det «prompt».
    substantiv | ekkokammer | sted der alle mener det samme | Kommentarfeltet ble et ekkokammer. | Det er et gammelt ord med ny betydning. Fra før er det et rom som gir ekko.
    substantiv | influenser | person som fremmer produkter i sosiale medier | En influenser anbefalte tre hudkremer før frokost. | Ordet er lånt fra engelsk. På norsk kan vi også si «påvirker».
    substantiv | podkast | program du kan høre på når du vil | Han hørte en podkast om bjørner på bussen. | Ordet er lånt fra engelsk, men på norsk skriver vi det med k.
    substantiv | mem | bilde som folk kopierer og gjør om på nettet | Han sendte et mem med en sur katt. | Ordet er lånt fra engelsk, der det skrives «meme».
    substantiv | emoji | lite bilde i en melding | Bestemor svarer på alt med samme emoji. | Ordet kommer fra japansk, og vi har fått det gjennom engelsk.
    substantiv | hype | ekstra stor oppmerksomhet | Filmen fikk enorm hype, og så var den helt vanlig. | Ordet er lånt fra engelsk, og vi skriver det på samme måte.
    substantiv | prepper | person som gjør seg klar for kriser | Naboen er prepper og har nok hermetikk til 2041. | Ordet kommer av «preppe», som er en kortform av «preparere».
    substantiv | faktasjekk | kontroll av om noe er sant | Etter en faktasjekk var det ikke så mye igjen av talen. | Ordet er satt sammen av «fakta» og «sjekk».
    substantiv | krympflasjon | når varen blir mindre, men prisen er den samme | Sjokoladen ble lettere, men ikke billigere. Det kalles krympflasjon. | Ordet er laget av «krympe» og «inflasjon». Det vant en kåring hos Språkrådet i 2022.
    verb | strømme | spille av film eller lyd rett fra internett | Vi skal strømme en film i kveld. | Det er et gammelt ord med ny betydning. Elvene begynte først.
    verb | spoile | røpe hva som skjer i en film eller bok | Kan du la være å spoile slutten? | Ordet er lånt fra engelsk, der «spoil» betyr «ødelegge».
    verb | skrolle | flytte teksten opp eller ned på skjermen | Du må skrolle helt ned for å finne den lille skriften. | Ordet er lånt fra engelsk, der «scroll» betyr «rulle».
    verb | game | spille dataspill | Hun skal game med fire venner i kveld. | Ordet er lånt fra engelsk, der «game» betyr «spill».
    verb | tagge | merke noen i et innlegg | Kan du tagge meg i bildet? | Ordet er lånt fra engelsk, der «tag» betyr «merkelapp».
    verb | chatte | sende korte meldinger fram og tilbake på nettet | De satt i samme rom og valgte å chatte. | Ordet er lånt fra engelsk, der «chat» betyr «prate».
    verb | hacke | bryte seg inn i et datasystem | Noen klarte å hacke nettsiden, men rettet bare en skrivefeil. | Ordet er lånt fra engelsk, der «hack» betyr «hakke».
    adjektiv | viral | som sprer seg raskt på internett | Videoen av elgen i bassenget ble viral. | Det er et gammelt ord med ny betydning. Fra før handler det om virus.
    adjektiv | digg | svært god | Pizzaen var digg, selv om den var litt brent. | Ordet er slang. Det hører sammen med «å digge noe», som kommer fra engelsk.
    adjektiv | klein | pinlig | Det ble en klein stillhet etter vitsen hans. | Det er et gammelt ord med ny betydning. Fra før betyr det «syk» eller «skrøpelig».
    adjektiv | kjip | trist eller kjedelig | Det var en kjip dag å glemme regnjakka. | Ordet er slang. Det er lånt fra engelsk, der «cheap» betyr «billig».
    adjektiv | giret | spent og klar for noe | Laget var giret før finalen, og litt mindre etterpå. | Ordet er slang. Å gire opp noen er å hisse dem opp.
    adjektiv | serr | på alvor | Er du serr? Har du vasket hele huset? | Ordet er slang, og er en kortform av «seriøst».
    adjektiv | selvkjørende | som klarer seg uten sjåfør | En selvkjørende buss stoppet høflig for en plastpose. | Ordet er satt sammen av «selv» og «kjørende».
""")
