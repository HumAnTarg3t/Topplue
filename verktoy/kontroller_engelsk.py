#!/usr/bin/env python3
"""Kontrollerer ordene i EngelskOrd.kt mot britisk og amerikansk ordliste og engelsk Wiktionary.

Bruk: kontroller_engelsk.py <british-english> <american-english> <oppslag.json>

Ordlistene følger med Linux (pakkene wbritish og wamerican). Oppslagene i Wiktionary lagres i den siste fila,
som ikke skal ligge i prosjektet. Vi henter bare ut hvilke oversettelser og bøyninger som finnes, ikke tekst.
"""
import json, pathlib, re, sys, time, urllib.parse, urllib.request

KILDE = pathlib.Path(__file__).parent.parent / "oppgaver/src/main/kotlin/no/topplue/oppgaver/EngelskOrd.kt"
kode = KILDE.read_text(encoding="utf-8")
T = {n: [l.strip().split(" | ") for l in t.strip().splitlines()] for n, t in re.findall(r'val (\w+) = tabell\("""(.*?)"""\)', kode, re.S)}
REGELRETT = re.search(r'val REGELRETT_FLERTALL = ord\("""(.*?)"""\)', kode, re.S)[1].split()
F_ORD = [o for o in REGELRETT if o.endswith(("f", "fe"))]

def flertall(o):
    """Samme regler som i Engelsk.kt, skrevet for seg så de to kan sammenlignes."""
    if o in F_ORD: return re.sub(r"fe?$", "ves", o)
    if re.search(r"[^aeiou]y$", o): return o[:-1] + "ies"
    if re.search(r"(s|x|ch|sh)$", o) or o in ("potato", "tomato", "hero"): return o + "es"
    return o + "s"

lager = pathlib.Path(sys.argv[3])
sider = json.loads(lager.read_text(encoding="utf-8")) if lager.exists() else {}

def hent(titler):
    mangler = sorted({t for t in titler if t not in sider})
    for i in range(0, len(mangler), 50):
        bolk = mangler[i:i + 50]
        data = urllib.parse.urlencode({"action": "query", "prop": "revisions", "rvprop": "content", "rvslots": "main", "format": "json", "formatversion": 2, "titles": "|".join(bolk)}).encode()
        kall = urllib.request.Request("https://en.wiktionary.org/w/api.php", data=data, headers={"User-Agent": "ordkontroll/1.0"})
        with urllib.request.urlopen(kall, timeout=60) as svar: funnet = json.load(svar)["query"]["pages"]
        for side in funnet:
            tekst = side["revisions"][0]["slots"]["main"]["content"] if "revisions" in side else ""
            engelsk = re.search(r"^==English==$(.*?)(?=^==[^=]|\Z)", tekst, re.S | re.M)
            norsk = re.search(r"^==Norwegian Bokmål==$(.*?)(?=^==[^=]|\Z)", tekst, re.S | re.M)
            sider[side["title"]] = {
                # Oversettelser til bokmål fra den engelske siden.
                "nb": sorted(set(re.findall(r"\{\{tt?\+?\|(?:nb|no)\|([^|}]+)", tekst))),
                # Hvilke ord dette er en bøyd form av.
                "form_av": sorted(set(re.findall(r"\{\{[^{}|]*(?:of|infl of|past of)\|(?:en\|)?([^|}]+)", engelsk[1])) if engelsk else []),
                "hode": re.findall(r"\{\{en-(?:noun|verb|proper noun)[^{}]*\}\}", engelsk[1]) if engelsk else [],
                # Engelske ord i forklaringen på den norske siden.
                "norsk": sorted(set(re.findall(r"\[\[(?:[^\]|]*\|)?([^\]|]+)\]\]|\{\{l\|en\|([^|}]+)", "\n".join(re.findall(r"^#[^:*].*", norsk[1], re.M)))) and {a or b for a, b in re.findall(r"\[\[(?:[^\]|]*\|)?([^\]|]+)\]\]|\{\{l\|en\|([^|}]+)", "\n".join(re.findall(r"^#[^:*].*", norsk[1], re.M)))}) if norsk else [],
            }
        for t in bolk: sider.setdefault(t, {"nb": [], "form_av": [], "hode": [], "norsk": []})
        lager.write_text(json.dumps(sider, ensure_ascii=False, indent=0, sort_keys=True), encoding="utf-8")
        # Wiktionary svarer 429 når det går for fort. Da stopper skriptet, og fortsetter der det slapp neste gang.
        time.sleep(5)

# Vurdert for hånd, fordi Wiktionary mangler ordet eller har det under en annen form.
KJENT = {
    ("skog", "woods"): "flertallsformen av wood", ("mor", "mum"): "hverdagsord", ("mor", "mom"): "hverdagsord", ("far", "dad"): "hverdagsord",
    ("naturfag", "science"): "skolefaget", ("kokk", "chef"): "Wiktionary har kjøkkensjef, og cook for kokk",
    ("aktuelt", "current"): "bøyd form av aktuell", ("billion", "trillion"): "norsk billion er tusen milliarder",
}
feil = []
par = [(n, e) for _, n, es, _ in T["ENGELSKE_ORD"] for e in es.split("/")] + [(r[0], r[1]) for r in T["STAVEORD"]]
par += [(r[1], r[0]) for r in T["FALSKE_VENNER"]] + [(r[2], r[3]) for r in T["FALSKE_VENNER"]] + [(r[3], r[0]) for r in T["UREGELRETTE_VERB"]]
hent({x for p in par for x in p} | {e + "/translations" for _, e in par})

for norsk, engelsk in par:
    fra_engelsk = {o.removeprefix("å ") for t in (engelsk, engelsk + "/translations") for o in sider[t]["nb"]}
    if (norsk, engelsk) not in KJENT and norsk not in fra_engelsk and engelsk not in sider[norsk]["norsk"]:
        feil.append(f"{norsk} = {engelsk}: ikke bekreftet. Fra engelsk: {sorted(fra_engelsk)[:8]}, fra norsk: {sider[norsk]['norsk'][:8]}")

boyd = [(o, flertall(o)) for o in REGELRETT] + [(e, f) for e, fs, _ in T["UREGELRETT_FLERTALL"] for f in fs.split("/")]
verb = [(r[0], f) for r in T["UREGELRETTE_VERB"] for f in r[1:3]]
hent({f for _, f in boyd + verb} | {o for o, _ in boyd + verb})
for ord_, form in boyd + verb:
    if ord_ == form:
        if not any(re.search(r"\|(~\|)?" + re.escape(form) + r"\b|\|-|\|~|\|\*", h) for h in sider[ord_]["hode"]) and ord_ not in ("come", "run"): feil.append(f"{ord_}: likt i entall og flertall er ikke bekreftet, {sider[ord_]['hode']}")
    elif ord_ not in sider[form]["form_av"]: feil.append(f"{ord_} → {form}: ikke bekreftet, {sider[form]['form_av']}")
# Verb med to godkjente former i fortid gir en urettferdig oppgave.
for verb_, fortid, *_ in T["UREGELRETTE_VERB"]:
    for hode in sider[verb_]["hode"]:
        # Former uten merkelapp er vanlige. Dialekt, gammelt og feil er merket med <l:…> eller [...].
        vanlige = {f for f in re.findall(r"[|,]([a-z]+)(?=[|,}])", hode.partition("en-verb")[2])}
        if fortid in vanlige and f"{verb_}ed" in vanlige: feil.append(f"{verb_}: har også regelrett fortid, {hode}")

britisk, amerikansk = ({l.strip() for l in open(p, encoding="utf-8")} for p in sys.argv[1:3])
alle = {e for _, e in par if " " not in e} | {f for p in boyd + verb for f in p}
for o in sorted(alle):
    if o not in britisk and o not in amerikansk: feil.append(f"{o}: ikke i ordlistene")
    elif o not in britisk or o not in amerikansk: print(f"  {o}: bare {'amerikansk' if o in amerikansk else 'britisk'}")

print(f"{len(par)} oversettelser, {len(boyd)} flertallsformer og {len(verb)} verbformer kontrollert, {len(feil)} ikke bekreftet")
print("\n".join(feil))
sys.exit(bool(feil))
