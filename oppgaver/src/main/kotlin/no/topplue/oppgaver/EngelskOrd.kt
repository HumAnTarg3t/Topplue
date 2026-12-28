package no.topplue.oppgaver

// Ordene i engelskoppgavene. De er kontrollert mot ordlister og Wiktionary med verktoy/kontroller_engelsk.py.
// Skriptet leser tabellene her, så hold på formatet: én rad per linje, og felt skilt med « | ».

/** Tema, norsk ord, engelsk ord (andre riktige ord etter skråstrek), setning der det engelske ordet mangler. */
internal val ENGELSKE_ORD = tabell("""
    hjemme | hus | house | We live in a small ___.
    hjemme | dør | door | Please close the ___.
    hjemme | vindu | window | Look out of the ___.
    hjemme | stol | chair | Sit down on this ___.
    hjemme | bord | table | Dinner is on the ___.
    hjemme | seng | bed | I sleep in my ___.
    hjemme | nøkkel | key | You need a ___ to open this door.
    hjemme | speil | mirror | Look at yourself in the ___.
    hjemme | kjøkken | kitchen | We cook in the ___.
    mat | brød | bread | I eat ___ for breakfast.
    mat | melk | milk | Cows give us ___.
    mat | ost | cheese | There is ___ on the pizza.
    mat | eple | apple | An ___ grows on a tree.
    mat | smør | butter | Put some ___ on the bread.
    mat | kake | cake | We eat ___ on birthdays.
    mat | vann | water | Fish live in ___.
    mat | kylling | chicken | We had fried ___ for dinner.
    mat | jordbær | strawberry | This red berry is a ___.
    dyr | hund | dog | The ___ barks at everyone.
    dyr | katt | cat | The ___ chases the mouse.
    dyr | hest | horse | She rides a ___.
    dyr | ku | cow | We get milk from the ___.
    dyr | gris | pig | The ___ rolls in the mud.
    dyr | sau | sheep | We get wool from a ___.
    dyr | fugl | bird | The ___ sings in the tree.
    dyr | fisk | fish | A ___ lives in water.
    dyr | bjørn | bear | The ___ sleeps all winter.
    kroppen | hode | head | I have a hat on my ___.
    kroppen | øye | eye | Close one ___.
    kroppen | øre | ear | She whispered in my ___.
    kroppen | nese | nose | The clown has a red ___.
    kroppen | munn | mouth | The dentist told me to open my ___.
    kroppen | hår | hair | She brushes her ___.
    kroppen | fot | foot | The shoe is too big for my ___.
    kroppen | tann | tooth | The dentist pulled out a ___.
    kroppen | kne | knee | I fell and hurt my ___.
    natur | sol | sun | The ___ is shining.
    natur | måne | moon | The ___ is full tonight.
    natur | stjerne | star | I can see a ___ in the sky.
    natur | snø | snow | In winter we play in the ___.
    natur | regn | rain | You get wet in the ___.
    natur | fjell | mountain | Mount Everest is a high ___.
    natur | blomst | flower | A rose is a ___.
    natur | skog | forest/wood/woods | Many trees grow in the ___.
    natur | øy | island | There is water all around an ___.
    folk | mor | mother/mum/mom | My ___ and father are at work.
    folk | far | father/dad | My mother and ___ are at work.
    folk | bror | brother | He is my big ___.
    folk | søster | sister | She is my little ___.
    folk | venn | friend | You are my best ___.
    folk | jente | girl | The ___ is called Emma.
    folk | gutt | boy | The ___ is called Oliver.
    folk | barn | child/kid | The ___ is only three years old.
    folk | lærer | teacher | The ___ helps us at school.
    farger | rød | red | Tomatoes are ___.
    farger | blå | blue | The sky is ___.
    farger | grønn | green | Grass is ___.
    farger | gul | yellow | Bananas are ___.
    farger | svart | black | Coal is ___.
    farger | hvit | white | Snow is ___.
    farger | brun | brown | Chocolate is often ___.
    farger | grå | grey/gray | An elephant is ___.
    farger | rosa | pink | Flamingos are ___.
    ting vi gjør | spise | eat | We ___ dinner at five.
    ting vi gjør | drikke | drink | I ___ water when I am thirsty.
    ting vi gjør | sove | sleep | Bats ___ during the day.
    ting vi gjør | lese | read | I ___ a book every week.
    ting vi gjør | skrive | write | Please ___ your name here.
    ting vi gjør | løpe | run | I ___ to catch the bus.
    ting vi gjør | svømme | swim | Fish can ___.
    ting vi gjør | synge | sing | The birds ___ in the morning.
    ting vi gjør | kjøpe | buy | I want to ___ a new bike.
    tid | dag | day | There are 24 hours in a ___.
    tid | natt | night | Owls fly at ___.
    tid | uke | week | There are seven days in a ___.
    tid | måned | month | May is a ___.
    tid | år | year | There are twelve months in a ___.
    tid | time | hour | An ___ has sixty minutes.
    tid | morgen | morning | I wake up in the ___.
    tid | kveld | evening | We watch films in the ___.
    tid | sommer | summer | We go swimming in the ___.
""")

/** Norsk ord, engelsk ord, setning der det mangler, og det som er lurt å huske om skrivemåten. */
internal val STAVEORD = tabell("""
    fordi | because | I stay in bed ___ I am ill. | Midt i ordet står «cau».
    vakker | beautiful | The sunset is ___. | Ordet begynner med «beau», som er lånt fra fransk.
    forskjellig | different | The two brothers are very ___. | Ordet har to f-er, og en e etter dem som mange ikke sier.
    i morgen | tomorrow | See you ___. | Ordet har én m og to r-er.
    i går | yesterday | It rained ___. | Ordet slutter på «day», som betyr dag.
    bibliotek | library | I borrow books at the ___. | Ordet har to r-er, selv om mange bare sier den ene.
    frokost | breakfast | I eat ___ at seven. | Ordet er satt sammen av «break» og «fast». Du bryter fasten.
    gjennom | through | The train goes ___ a tunnel. | Ordet slutter på «gh», som er stumt.
    nok | enough | Stop, that is ___. | Ordet slutter på «gh», som her uttales som f.
    datter | daughter | The queen has a son and a ___. | Midt i ordet står «gh», som er stumt.
    naturfag | science | We do experiments in ___. | Ordet begynner med «sc», men vi hører bare en s-lyd.
    språk | language | English is a ___. | Ordet slutter på «uage».
    vær | weather | The ___ is cold and wet. | Ordet skrives med «ea». «Whether» betyr «om».
    tro | believe | I ___ you. | Her står i foran e.
    motta | receive | Did you ___ my letter? | Etter c står e foran i.
    svar | answer | What is the ___ to this question? | Det står en stum w etter s.
    lytte | listen | We ___ to music. | Det står en stum t etter s.
    slott | castle | The king lives in a ___. | Det står en stum t etter s.
    feil | wrong | Two plus two is five? That is ___. | Ordet begynner med en stum w.
    kniv | knife | Cut the bread with a ___. | Ordet begynner med en stum k.
    vite | know | I ___ the answer. | Ordet begynner med en stum k.
    bygning | building | The school is a big ___. | Det står «ui», men vi hører bare en i-lyd.
    grønnsak | vegetable | A carrot is a ___. | Det står en e etter g, som mange ikke sier.
    farlig | dangerous | Sharks can be ___. | Ordet er satt sammen av «danger» og «ous».
    kostbar | expensive | The ring is very ___. | Ordet slutter på «sive», med s.
    vanskelig | difficult | The test was ___. | Ordet har to f-er.
    viktig | important | Water is ___ for all life. | Ordet slutter på «ant», akkurat som «elephant».
    nødvendig | necessary | Sleep is ___. | Ordet har én c og to s-er.
    interessant | interesting | The book is ___. | Ordet har bare én s, mens det norske har to.
    saks | scissors | You can cut paper with ___. | Ordet begynner med «sc» og har to s-er i midten.
    overraskelse | surprise | The party was a ___. | Det står en r både før og etter p.
    adresse | address | What is your ___? | Ordet har to d-er og to s-er, men ingen e til slutt.
    onkel | uncle | The brother of my father is my ___. | Ordet slutter på «cle».
    muskel | muscle | The heart is a ___. | Det står en stum c etter s.
    spøkelse | ghost | There is a ___ in the old house. | Det står en stum h etter g.
    tunge | tongue | The dog licked me with its ___. | Ordet slutter på «ue», som er stumt.
    åtte | eight | An octopus has ___ arms. | Det står «gh» foran t, og det er stumt.
    førti | forty | Four times ten is ___. | «Four» har en u, men det har ikke «forty».
    tolvte | twelfth | December is the ___ month. | Det står en f i ordet, fordi v-en i «twelve» blir til f.
    regjering | government | The ___ runs the country. | Ordet er satt sammen av «govern» og «ment», så det står en n foran m.
""")

/** Ord med regelrett flertall. Reglene står i [flertallsregel]. */
internal val REGELRETT_FLERTALL = ord("""
    book car girl boat tree house apple window flower
    day boy key toy monkey photo piano radio
    box fox class glass dress watch church sandwich match beach dish brush wish potato tomato hero
    city baby country family party story lady puppy berry cherry
    knife wife life leaf wolf half shelf thief calf
""")

/** Entall, flertall (og eventuelt en annen form som godtas), og gruppe: ny vokal, egen form eller samme form. */
internal val UREGELRETT_FLERTALL = tabell("""
    man | men | vokal
    woman | women | vokal
    snowman | snowmen | vokal
    fireman | firemen | vokal
    policeman | policemen | vokal
    foot | feet | vokal
    tooth | teeth | vokal
    goose | geese | vokal
    mouse | mice | vokal
    louse | lice | vokal
    child | children | egen
    grandchild | grandchildren | egen
    person | people/persons | egen
    ox | oxen | egen
    sheep | sheep | samme
    deer | deer | samme
    salmon | salmon/salmons | samme
    trout | trout/trouts | samme
    aircraft | aircraft | samme
    spacecraft | spacecraft | samme
    series | series | samme
    species | species | samme
""")

/** Ordet eller uttrykket, og den første lyden: vokal, konsonant, stum h, j-lyd eller w-lyd. */
internal val A_ELLER_AN = tabell("""
    apple | vokal
    egg | vokal
    elephant | vokal
    orange | vokal
    umbrella | vokal
    island | vokal
    idea | vokal
    uncle | vokal
    onion | vokal
    angel | vokal
    engine | vokal
    octopus | vokal
    hour | stum h
    honest answer | stum h
    hourglass | stum h
    dog | konsonant
    house | konsonant
    banana | konsonant
    teacher | konsonant
    horse | konsonant
    monster | konsonant
    hat | konsonant
    big apple | konsonant
    university | j-lyd
    uniform | j-lyd
    unicorn | j-lyd
    useful tool | j-lyd
    European city | j-lyd
    one-eyed pirate | w-lyd
    one-way street | w-lyd
""")

/** Verb, fortid, formen etter «have», det norske verbet, og setning der fortidsformen mangler. */
internal val UREGELRETTE_VERB = tabell("""
    go | went | gone | gå | Yesterday we ___ to the beach.
    come | came | come | komme | My aunt ___ to visit us last week.
    see | saw | seen | se | I ___ a fox in the garden last night.
    eat | ate | eaten | spise | We ___ pizza yesterday.
    drink | drank | drunk | drikke | He ___ all the milk yesterday.
    run | ran | run | løpe | The dog ___ away last week.
    swim | swam | swum | svømme | We ___ in the lake last summer.
    sing | sang | sung | synge | They ___ for an hour yesterday.
    write | wrote | written | skrive | She ___ a long letter last night.
    buy | bought | bought | kjøpe | I ___ new shoes last Saturday.
    bring | brought | brought | ta med | She ___ a cake to the party yesterday.
    think | thought | thought | tro | Yesterday I ___ it was Friday.
    catch | caught | caught | fange | He ___ a big fish last summer.
    teach | taught | taught | undervise | She ___ me to swim last year.
    find | found | found | finne | I ___ some money in the street yesterday.
    give | gave | given | gi | They ___ me a present last year.
    take | took | taken | ta | We ___ the train yesterday.
    make | made | made | lage | I ___ dinner last night.
    say | said | said | si | She ___ goodbye and closed the door.
    tell | told | told | fortelle | He ___ us a funny story yesterday.
    know | knew | known | vite | I ___ the answer yesterday, but not today.
    fly | flew | flown | fly | We ___ to London last year.
    sleep | slept | slept | sove | I ___ for ten hours last night.
    feel | felt | felt | føle | I ___ sick yesterday.
    leave | left | left | dra | The bus ___ five minutes ago.
    meet | met | met | møte | We ___ in Oslo last year.
    sit | sat | sat | sitte | The cat ___ on my book last night.
    win | won | won | vinne | Norway ___ the match last night.
    begin | began | begun | begynne | The film ___ at eight last night.
    break | broke | broken | brekke | I ___ my arm last winter.
    speak | spoke | spoken | snakke | He ___ English all day yesterday.
    drive | drove | driven | kjøre | They ___ to Bergen last weekend.
    wear | wore | worn | ha på seg | She ___ a red dress yesterday.
    grow | grew | grown | vokse | The plant ___ a lot last summer.
    hear | heard | heard | høre | We ___ a strange noise last night.
    lose | lost | lost | miste | I ___ my phone yesterday.
    send | sent | sent | sende | She ___ me a postcard last summer.
    build | built | built | bygge | They ___ a snowman yesterday.
""")

/** Engelsk ord, hva det betyr, det norske ordet det ligner på, hva det heter på engelsk, og en setning med ordet. */
internal val FALSKE_VENNER = tabell("""
    eventually | til slutt | eventuelt | possibly | We waited for hours, and eventually the bus came.
    actually | faktisk | aktuelt | current | It sounds strange, but it is actually true.
    fabric | stoff | fabrikk | factory | The dress is made of soft fabric.
    chef | kokk | sjef | boss | The chef made us dinner.
    novel | roman | novelle | short story | She is reading a novel with 600 pages.
    sky | himmel | sky | cloud | There is not a cloud in the sky.
    barn | låve | barn | child | The cows sleep in the barn.
    gift | gave | gift | poison | She got a gift for her birthday.
    offer | tilbud | offer | victim | Two for one is a good offer.
    stool | krakk | stol | chair | He sat on a low stool without a back.
    fart | promp | fart | speed | Everybody laughed at the loud fart.
    trap | felle | trapp | stairs | The mouse was caught in a trap.
    map | kart | mappe | folder | We found the way with a map.
    art | kunst | art | species | The museum is full of modern art.
    bad | dårlig | bad | bathroom | The weather was so bad that we went home.
    brand | merke | brann | fire | Which brand of shoes do you like?
    time | tid | time | hour | I don't have time today.
    announce | kunngjøre | annonsere | advertise | The king will announce the news today.
    pest | skadedyr | pest | plague | Rats can be a pest.
    dress | kjole | dress | suit | She wore a long dress.
    slim | slank | slim | slime | The runner is tall and slim.
    fat | tykk | fat | dish | The cat eats too much, so it is fat.
    gang | gjeng | gang | hallway | A gang of thieves robbed the bank.
    kind | snill | kinn | cheek | The nurse was very kind to me.
    billion | milliard | billion | trillion | There are over eight billion people in the world.
    desert | ørken | dessert | dessert | Camels live in the desert.
""")
