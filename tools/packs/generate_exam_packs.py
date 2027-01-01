#!/usr/bin/env python3
"""Deterministically builds/expands 9 dictionary-verified exam & vocab pack CSVs under tools/packs/.

Keeps yds_ortak_cekirdek.csv, yokdil_saglik.csv, and yokdil_fen.csv intact; expands
yokdil_sosyal.csv and writes 8 new packs verified against app/src/main/assets/snapword_dict.db.bin.
"""

from __future__ import annotations

import csv
import gzip
import sqlite3
import tempfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
DICT_BIN = ROOT / "app/src/main/assets/snapword_dict.db.bin"
FREQ_FILE = ROOT / "tools/dictionary/sik_ingilizce.txt"
PACKS_DIR = Path(__file__).resolve().parent

BAD_WORDS = {
    "a", "an", "the", "i", "is", "are", "was", "were", "be", "been", "being",
    "am", "do", "does", "did", "have", "has", "had", "to", "of", "in", "on",
    "at", "by", "for", "with", "as", "it", "he", "she", "we", "they", "you",
    "me", "him", "her", "us", "them", "my", "your", "his", "our", "their",
    "this", "that", "these", "those", "and", "or", "but", "if", "so", "not",
    "george", "michael", "gonna", "don", "questions",
    "no", "yes", "up", "out", "off", "ok", "okay", "oh", "ah", "um", "uh",
}

def load_dict() -> tuple[dict[str, tuple[str, str, str, str]], dict[str, set[str]], list[str]]:
    raw = gzip.open(DICT_BIN, "rb").read()
    with tempfile.NamedTemporaryFile(suffix=".db", delete=False) as tf:
        tf.write(raw)
        tmp_path = Path(tf.name)
    try:
        con = sqlite3.connect(str(tmp_path))
        cur = con.cursor()
        entries: dict[str, tuple[str, str, str, str]] = {}
        for wl, w, tr, ex_en, ex_tr in cur.execute(
            "SELECT word_lower, word, turkish, example_en, example_tr FROM entries"
        ):
            tr_clean = (tr or "").strip()
            if not tr_clean:
                continue
            entries[wl] = ((w or wl).strip(), tr_clean, (ex_en or "").strip(), (ex_tr or "").strip())
        fields: dict[str, set[str]] = {}
        for wl, fld in cur.execute("SELECT word_lower, field FROM word_fields"):
            fields.setdefault(fld, set()).add(wl)
        con.close()
    finally:
        tmp_path.unlink(missing_ok=True)

    freq: list[str] = []
    if FREQ_FILE.exists():
        for line in FREQ_FILE.read_text(encoding="utf-8", errors="ignore").splitlines():
            w = line.strip().lower().split()[0] if line.strip() else ""
            if w and w.isascii() and w.isalpha() and w not in BAD_WORDS and w in entries:
                freq.append(w)
    return entries, fields, freq


def is_clean_word(w: str, entries: dict[str, tuple[str, str, str, str]]) -> bool:
    wl = w.lower()
    if wl not in entries or wl in BAD_WORDS:
        return False
    if not all(c.isalpha() or c in " -'" for c in wl):
        return False
    tr = entries[wl][1]
    if not tr or len(tr) > 120:
        return False
    return True


def short_tr(tr: str) -> str:
    parts = [p.strip() for p in tr.replace(";", ",").split(",") if p.strip()]
    return ", ".join(parts[:3]) if parts else tr.strip()


def write_pack(path: Path, words: list[str], entries: dict[str, tuple[str, str, str, str]], existing: list[dict[str, str]] | None = None) -> int:
    rows: list[dict[str, str]] = []
    seen: set[str] = set()
    if existing:
        for r in existing:
            w = (r.get("word") or "").strip()
            m = (r.get("turkish") or "").strip()
            if not w or not m:
                continue
            key = w.lower()
            if key in seen:
                continue
            seen.add(key)
            rows.append({
                "word": w,
                "turkish": m,
                "example": (r.get("example") or "").strip(),
                "exampleMeaning": (r.get("exampleMeaning") or "").strip(),
            })

    for w in words:
        key = w.strip().lower()
        if not key or key in seen or not is_clean_word(key, entries):
            continue
        seen.add(key)
        ew, tr, ex_en, ex_tr = entries[key]
        rows.append({
            "word": ew,
            "turkish": short_tr(tr),
            "example": ex_en,
            "exampleMeaning": ex_tr,
        })

    with path.open("w", encoding="utf-8", newline="") as f:
        writer = csv.DictWriter(f, fieldnames=["word", "turkish", "example", "exampleMeaning"])
        writer.writeheader()
        writer.writerows(rows)
    return len(rows)


def fill_to_target(
    seeds: list[str],
    fallback_pool: list[str],
    target: int,
    entries: dict[str, tuple[str, str, str, str]],
    exclude: set[str] | None = None,
) -> list[str]:
    excl = exclude or set()
    out: list[str] = []
    seen: set[str] = set()
    for w in seeds:
        wl = w.strip().lower()
        if wl and wl not in seen and wl not in excl and is_clean_word(wl, entries):
            seen.add(wl)
            out.append(wl)
    for w in fallback_pool:
        if len(out) >= target:
            break
        wl = w.strip().lower()
        if wl and wl not in seen and wl not in excl and is_clean_word(wl, entries):
            seen.add(wl)
            out.append(wl)
    return out


def polish_csv(path: Path, entries: dict[str, tuple[str, str, str, str]], fixes: dict[str, str]) -> int:
    """Elle yazılan anlamları uygular ve örneği olmayan kelimeye sözlükteki örneği ekler."""
    rows = read_existing_csv(path)
    with path.open("w", encoding="utf-8", newline="") as f:
        writer = csv.DictWriter(f, fieldnames=["word", "turkish", "example", "exampleMeaning"], lineterminator="\n")
        writer.writeheader()
        for r in rows:
            key = r["word"].strip().lower()
            _, _, ex_en, ex_tr = entries.get(key, ("", "", "", ""))
            example, meaning = (r.get("example") or "").strip(), (r.get("exampleMeaning") or "").strip()
            if not example and ex_en and ex_tr:
                example, meaning = ex_en, ex_tr
            writer.writerow({"word": r["word"], "turkish": fixes.get(key, r["turkish"]), "example": example, "exampleMeaning": meaning})
    return len(rows)


def read_existing_csv(path: Path) -> list[dict[str, str]]:
    if not path.exists():
        return []
    with path.open("r", encoding="utf-8-sig", newline="") as f:
        return list(csv.DictReader(f))


def main() -> int:
    entries, fields, freq = load_dict()
    print(f"[gen_packs] Loaded {len(entries)} dict entries, {len(freq)} freq words")

    existing_yds = {r["word"].lower() for r in read_existing_csv(PACKS_DIR / "yds_ortak_cekirdek.csv") if r.get("word")}

    # Curated seed lists for each exam / category
    lgs_seeds = """
    accept refuse invite excuse apology honest loyal generous jealous stubborn
    support rely trust secret promise argument relationship buddy classmate mate
    adventure extreme courage thrill danger risk helmet wetsuit paddle cliff
    hiking camping cycling kayaking rafting paragliding caving scuba diving bungee
    challenging exciting amusing frightening fascinating disappointing exhausting boring
    teen routine habit prefer fond keen interested crazy ridiculous unbearable
    energetic impressive trendy casual formal traditional classical pop jazz folk
    recipe ingredient boil fry bake grill roast steam chop slice
    peel mix stir mash whisk pour squeeze spread dice drain
    bitter salty spicy sour sweet tasty delicious fatty greasy crispy
    dessert starter beverage dish meal kitchen spoon fork knife pan
    phone call dial answer hang engaged hold voicemail text message
    appointment reservation complaint confirm contact extension memo available
    internet browser search engine download upload attachment password account comment
    online offline wireless connection website social media update delete register
    tourism ancient castle palace museum monument temple square bridge harbor
    accommodation resort hostel souvenir luggage flight ticket passport visa journey
    countryside coast climate location attraction traditional cuisine architecture
    chore tidy iron vacuum mop dust sweep laundry dishwashing garbage
    grocery responsibility respect obey rule promise task duty neat messy
    science invention discovery experiment laboratory microscope vaccine battery gravity
    scientist genius inventor develop explore design cure achieve cell energy
    disaster earthquake flood drought hurricane tornado tsunami landslide avalanche
    volcano eruption storm lightning thunder damage destroy rescue survive victim
    predict prevent warn shelter emergency supply global warming pollution recycle
    environment nature waste plastic solar wind energy protect save future
    """.split()

    ydt_seeds = """
    abandon abstract abundant accelerate accommodate accomplish accurate acknowledge acquire adapt
    adequate adjust advocate affect afford aggregate aggressive allocate alter ambiguous
    amend ample analyze anticipate apparent appeal appreciate approach appropriate approximate
    arbitrary argue arise aspect assert assess assign assist assume assure
    attach attain attempt attribute authority available aware benefit bias boost
    bound brief capable capacity capture category cease challenge channel characteristic
    cite clarify coherent coincide collapse colleague combine comfort commence commit
    commodity communicate community comparable compel compensate compile complement complex component
    compose comprehensive comprise conceal concede conceive concentrate concept conclude concurrent
    conduct confer confine confirm conflict conform confront confuse conscious consensus
    consequence conservative considerable consistent consolidate constitute constrain construct consult consume
    contaminate contemplate contemporary contend context contradict contrary contrast contribute controversy
    convenient conventional convert convince cooperate coordinate core corporate correspond corrupt
    crucial cultivate debate decade deceive decline deduce defect defend defer
    deficiency define definite degrade deliberate delicate demonstrate denote dense deny
    depend depict deploy deprive derive descend describe deserve designate despite
    detect deteriorate determine devastate device devise devote diminish discard discern
    discipline disclose discourage discrete discriminate dismiss disorder display dispose dispute
    disrupt distinct distinguish distort distract distribute diverse divert dominant donate
    draft dramatic drastic durable dynamic eager economy elaborate eliminate embrace
    emerge emphasis empire enable encounter enforce engage enhance enormous ensure
    entire environment equip equivalent erode error establish estimate evaluate eventual
    evident evolve exaggerate exceed exclude execute exempt exert exhaust exhibit
    expand expect expend explicit exploit explore expose extend extract extraordinary
    facilitate factor fade feature federal fluctuate focus forbid forecast formulate
    foster fragile framework frequent fulfill function fundamental generate generous genuine
    global gradually grant guarantee guideline harness hazard heritage hesitate hierarchy
    highlight hinder hostile hypothesis identical identify ignore illustrate immense immune
    impact impair implement implicate implicit imply impose impress incentive incident
    incline include incorporate incredible incur indicate indispensable induce inevitable infer
    infinite influence inform inherent inhibit initial initiate inject injure innovate
    input inquire insight inspect inspire install instance instinct institute instruct
    integral integrate integrity intelligence intense interact interfere internal interpret interrupt
    intervene intimate intricate intrinsic invade invent invest investigate invoke involve
    isolate issue joint justify keen label lack launch layer legislation
    legitimate leisure liable liberal likely limit link locate logic maintain
    major manipulate manual margin mature maximize measure mechanism mediate medium
    mental merge merit migrate military minimal minimize minor mobile moderate
    modify monitor motive mutual narrow navigate neglect negotiate neutral nevertheless
    notion nuclear numerous object objective oblige obscure observe obstacle obtain
    obvious occupy occur odd offense offset omit ongoing operate opinion
    opponent opportunity oppose option ordinary organic orient origin outcome outline
    output overcome overlook overseas overwhelm ownership pace participate particular passive
    patent pause peak perceive perform permanent permit persist perspective persuade
    phase phenomenon philosophy physical pioneer plunge policy portion pose positive
    possess potential poverty practical praise precede precise predict predominant prefer
    prejudice preliminary premise preserve presume prevail prevent previous primary prime
    principal principle prior priority privacy proceed process produce profession profit
    profound progress prohibit project prominent promote prompt prone proportion propose
    prospect prosper protect protest prove provide provoke pursue qualify quote
    radical random range rapid rare rational react realize reasonable recall
    receive recent recognize recommend recover recruit reduce refer refine reflect
    reform refuse refute regard region register regret regular regulate reinforce
    reject relate relax release relevant reliable relief reluctant rely remain
    remark remedy remind remote remove render renew repair repeat replace
    represent reproduce require rescue research resemble reserve reside resign resist
    resolve resource respect respond restore restrain restrict result retain reveal
    revenue reverse review revise revive revolution reward rigid rival role
    """.split()

    prof_seeds = """
    ability abroad absolute academic accept access accident accommodate accompany accomplish
    account accurate accuse achieve acknowledge acquire across act active actual
    adapt add adequate adjust admire admit adopt advance advantage adventure
    advertise advice advise affair affect afford afraid agency agenda agree
    agreement ahead aim allow almost alone along already alter alternative
    although always amaze ambition amount analyze ancient anger angle announce
    annoy annual answer anxious apart apologize apparent appeal appear apply
    appoint appreciate approach appropriate approve argue arise arrange arrest arrival
    arrive article artist ashamed aside aspect assert assess assign assist
    associate assume assure attach attack attempt attend attitude attract audience
    author authority available average avoid await awake aware awful background
    balance barrier basic basis battle bear beat beauty become behavior
    behind belief believe belong below beneath benefit beside besides beyond
    blame blind block blow board boast border borrow bother boundary
    branch brave breath breathe bridge brief bright brilliant broad broadcast
    budget build burden burst business busy calculate calm campaign cancel
    candidate capable capacity capital capture career careful careless carry case
    category cause caution celebrate central century certain chain challenge chance
    change chapter character charge charity cheap cheat check cheerful chemical
    choice choose circle circumstance citizen claim clarify classic clean clear
    clever client climate climb close cloth cloud coach coast code
    collapse colleague collect college combine comfort command comment commerce commit
    common communicate community company compare compete complain complete complex component
    compose concentrate concept concern conclude condition conduct confirm conflict confuse
    connect conscious consequence consider consist constant construct consult consume contact
    contain contemporary content contest context continue contract contrast contribute control
    convenient conversation convert convince cook cooperate copy core corner correct
    cost cottage council count counter country couple courage course court
    cover crash create creature credit crime crisis critical crop cross
    crowd crucial cruel culture curious current curtain curve custom customer
    """.split()

    toefl_seeds = """
    abundance accelerate accessible accommodate accomplish accumulate accurate achieve acknowledge acquire
    adaptation adequate adjacent adjust administration adolescence advocate aesthetic affiliate aggregate
    agriculture albeit algorithm alleviate allocate alloy alter alternative altitude ambiguous
    amendment analogy ancestor ancient anecdote anomaly anticipate apparatus apparent appeal
    appendix appetite applaud apply appreciate approach appropriate approximate aquatic arbitrary
    archaeology architecture archive arena arid arise artifact artificial ascend aspect
    assemble assert assess asset assign assimilate assist assume assurance astonish
    astronomy atmosphere atom attach attain attempt attenuate attribute authentic authority
    autonomy available avalanche avenue average aviation avoid aware axis bacteria
    balance bandwidth barren barrier baseline basin battery bearing bedrock behavior
    beneficial benefit bias biodiversity biography biology biome biosphere bizarre blend
    blossom blueprint blur bolster bond boom border botanist boundary branch
    breadth breakthrough breed breeze brief brilliant brittle broadcast bronze browse
    bubble budget buffer bulk bundle buoyancy burden bureaucracy buried bypass
    caliber calibrate calm calorie campaign canal cancel candidate canopy canyon
    capability capable capacity capillary capital caption capture carbon career cargo
    carnivore carve cascade catalyst catastrophe category cause caution cavity cease
    ceiling celebrate cell cellular cement census center century ceramic ceremony
    certain certify chain chamber champion channel chaos chapter characteristic charge
    chart charter chemical cherish chief chord chronic chronology circuit circulate
    circumference circumstance citation cite citizen civic civilize claim clamp clarify
    clarity clash classic classify clause clay clean clear cliff climate
    clinical clip cloak clock clockwise clog clone close cluster coalition
    coarse coast coating cobalt code coefficient coerce cognitive coherence cohort
    coincide collaborate collapse collar colleague collect collision colony color colossal
    column combat combine combustion comedy comfort command commence comment commerce
    commission commit committee commodity common communicate community compact companion comparable
    comparative compare compass compel compensate compete competence compile complement complex
    complexity compliance complicate component compose composite composition compound comprehend comprehensive
    comprise compromise compulsory compute concave conceal concede conceive concentrate concept
    conception concern concert concise conclude conclusion concrete concur condemn condense
    condition conduct cone confer confess confide confidence confidential configuration confine
    confirm conflict conform confront confuse congestion congress congruent conjunction connect
    conquer conscience conscious consecutive consensus consent consequence conservation conservative consider
    considerable consist consistent consolidate consonant conspicuous constant constellation constitute constrain
    constraint construct consult consume consumer consumption contact contagion contain contaminate
    contemplate contemporary contempt contend content contention contest context continent contingency
    continue continuity continuous contour contract contradict contrary contrast contribute contribution
    control controversy convene convenient convention conventional converge conversation converse conversion
    convert convey convict convince cooperate coordinate cope copper coral core
    correlate correspond corroborate corrode corrupt cosmic cosmopolitan council counsel counterpart
    counterbalance country couple course court coverage craft crag crater crawl
    crease create creature credential credit creed creep crescent crew crisis
    criteria criterion critic critical critique crop cross crucial crude cruel
    """.split()

    ielts_seeds = """
    affluent aging agriculture allocate ambitious amenity analysis ancestor anonymous urban
    rural sprawl commute congestion infrastructure pedestrian sustainable renewable emission fossil
    deforestation habitat ecosystem endangered biodiversity conservation pollution landfill recycle compost
    curriculum literacy tuition scholarship vocational discipline academic postgraduate mentor graduate
    obesity nutrition sedentary longevity healthcare chronic therapy symptom diagnosis prevention
    globalization migration diversity heritage tradition folklore artifact museum tourism souvenir
    automation artificial innovation breakthrough productivity entrepreneur startup investment inflation recession
    subsidy tariff export import revenue deficit surplus expenditure taxation welfare
    legislation regulation policy authority enforcement penalty tribunal verdict jury witness
    equality discrimination stereotype prejudice minority tolerance cohesion harmony empathy solidarity
    media broadcast journalism censorship propaganda privacy surveillance algorithm bandwidth platform
    architecture skyscraper renovation landmark preservation housing mortgage tenant landlord utility
    psychology anxiety depression resilience motivation ambition perception attitude behavior habit
    leisure recreation hobby festival gallery sculpture exhibition concert cinema literature
    climate drought famine flooding hurricane glacier polar ozone drought irrigation
    transport freight aviation railway vessel harbor detour traffic accident safety
    employment salary career promotion redundancy retirement pension internship freelance remote
    consumer retail demand supply brand advertisement bargain luxury necessity affordability
    ethics morality integrity transparency accountability corruption bribery fraud negligence responsibility
    statistic trend plateau surge plummet fluctuate peak trough proportion majority
    minority steady gradual sharp dramatic moderate negligible substantial significant considerable
    illustrate highlight indicate demonstrate reveal imply suggest emphasize underscore argue
    counterclaim refute concede acknowledge justify evaluate assess prioritize implement enforce
    mitigate alleviate curb tackle foster cultivate boost spur stimulate hinder
    impede obstruct exacerbate worsen undermine jeopardize threaten endure sustain thrive
    prosper flourish decline deteriorate stagnate collapse recover rebound stabilize transform
    shift evolve adapt innovate customize streamline simplify integrate consolidate expand
    """.split()

    academic_seeds = """
    abstract abundant academic accelerate accept accompany accumulate accurate achieve acknowledge
    acquire adapt adequate adjacent adjust administer adopt adult advocate affect
    aggregate aid albeit allocate alter alternative ambiguous amend analogy analyze
    annual anticipate apparent append appreciate approach appropriate approximate arbitrary area
    aspect assemble assess assign assist assume assure attach attain attitude
    attribute author authority automate available aware behalf benefit bias bond
    brief bulk capable capacity category cease challenge channel chapter chart
    chemical circumstance cite civil clarify classic clause code coherent coincide
    collapse colleague commence comment commission commit commodity communicate community compatible
    compensate compile complement complex component compound comprehensive comprise compute conceive
    concentrate concept conclude concurrent conduct confer confine confirm conflict conform
    consent consequent considerable consist constant constitute constrain construct consult consume
    contact contemporary context contract contradict contrary contrast contribute controversy convene
    converse convert convince cooperate coordinate core corporate correspond couple create
    credit criteria crucial culture currency cycle data debate decade decline
    deduce define definite demonstrate denote deny depress derive design despite
    detect deviate device devote differentiate dimension diminish discrete discriminate displace
    display dispose distinct distort distribute diverse document domain domestic dominate
    draft drama duration dynamic economy edit element eliminate emerge emphasis
    empirical enable encounter energy enforce enhance enormous ensure entity environment
    equate equip equivalent erode error establish estate estimate ethic ethnic
    evaluate eventual evident evolve exceed exclude exhibit expand expert explicit
    exploit export expose external extract facilitate factor feature federal fee
    file final finance finite flexible fluctuate focus format formula forthcoming
    foundation founded framework function fund fundamental furthermore gender generate generation
    globe goal grade grant guarantee guideline hence hierarchy highlight hypothesis
    identical identify ideology ignorant illustrate image immigrate impact implement implicate
    implicit imply impose incentive incidence incline income incorporate index indicate
    individual induce inevitable infer infrastructure inherent inhibit initial initiate injure
    innovate input insert insight inspect instance institute instruct integral integrate
    integrity intelligence intense interact intermediate internal interpret interval intervene intrinsic
    invest investigate invoke involve isolate issue item job journal justify
    label labor layer lecture legal legislate levy liberal license likewise
    link locate logic maintain major manipulate manual margin mature maximize
    mechanism media mediate medical medium mental method migrate military minimal
    minimize minimum ministry minor mode modify monitor motive mutual negate
    network neutral nevertheless nonetheless norm normal notion notwithstanding nuclear objective
    obtain obvious occupy occur odd offset ongoing option orient outcome
    output overall overlap overseas panel paradigm paragraph parallel parameter participate
    partner passive perceive percent period persist perspective phase phenomenon philosophy
    physical plus policy portion pose positive potential practitioner precede precise
    predict predominant preliminary presume previous primary prime principal principle prior
    priority proceed process professional prohibit project promote proportion prospect protocol
    psychology publication publish purchase pursue qualitative quote radical random range
    ratio rational react recover refine regime region register regulate reinforce
    reject relax release relevant reluctance rely remove require research reside
    resolve resource respond restore restrain restrict retain reveal revenue reverse
    revise revolution rigid role route scenario schedule scheme scope section
    sector secure seek select sequence series shift significant similar simulate
    site so-called sole somewhat source specific specify sphere stable statistic
    status straightforward strategy stress structure style submit subordinate subsequent subsidy
    substitute successor sufficient sum summary supplement survey survive suspend sustain
    symbol tape target task team technical technique technology temporary tense
    terminate text theme theory thereby thesis topic trace tradition transfer
    transform transit transmit transport trend trigger ultimate undergo underlie undertake
    uniform unify unique utilize valid vary vehicle version via violate
    virtual visible vision visual volume voluntary welfare whereas whereby widespread
    """.split()

    daily_seeds = """
    ability able abroad accept accident across act action activity actor
    actually add address admit adult advice afford afraid after afternoon
    again against age agree ahead air airport alarm album alive
    allow almost alone along already also always amazing amount angry
    animal announce another answer anxious anyone anything anyway apart apartment
    apologize appear apple apply appointment appreciate area argue arm around
    arrange arrive art article artist asleep assistant assume attention attitude
    attract aunt author autumn available average avoid awake away awful
    baby back bag bake balance balcony ball banana band bank
    bar bargain bath beach bean bear beat beautiful beauty bed
    bedroom beef beer before begin behavior behind believe bell belong
    below belt bench benefit beside best better between bicycle big
    bike bill bird birthday biscuit bite bitter black blame blanket
    blind block blood blue board boat body boil bone book
    boot border boring borrow boss both bother bottle bottom bowl
    box boy brain branch brave bread break breakfast breathe bridge
    bright bring broad brother brown brush bucket build building burn
    burst bus bush business busy butter button buy cabin cafe
    cake calendar calm camera camp cancel candle candy cap capital
    car card care careful careless carpet carrot carry cart case
    cash castle cat catch cause ceiling celebrate center century cereal
    certain chair chance change cheap cheat check cheek cheese chef
    chicken child childhood chimney chin choice choose church cinema circle
    city claim clap class clean clear clever click client cliff
    climb clock close cloth cloud club coach coast coat coffee
    coin cold collar collect college color comb come comfortable common
    company compare complain complete computer concert condition confuse congratulate connect
    consider contact contain continue control convenient conversation cook cookie cool
    copy corner correct cost cotton cough count country couple courage
    course cousin cover cow cozy crack crash crazy cream create
    credit crew crime cross crowd cruel cry cup cupboard curious
    curly curtain curve cushion custom customer cut cute cycling dad
    daily damage dance danger dangerous dark date daughter dawn day
    dead deal dear debate debt decide decision deep deer defend
    definitely degree delay delicious deliver demand dentist deny depend describe
    desert deserve design desk dessert destroy detail develop diary dictionary
    die diet difference different difficult dig dinner direction dirty disagree
    disappear disappoint disaster discover discuss dish dishwasher dislike distance divide
    doctor dog doll dollar dolphin door double doubt down downstairs
    dozen drag draw drawer dream dress drink drive driver drop
    drug drum dry duck due dull during dust duty eager
    ear early earn earth earthquake east easy eat edge educate
    effect effort egg eight either elbow elder electric elephant elevator
    else email embarrassed emergency emotion empty encourage end enemy energy
    engine engineer enjoy enough enter entertain entire entrance envelope environment
    equal equipment error escape especially evening event ever every everybody
    everyday everyone everything everywhere exact exam example excellent except exchange
    excite excited exciting excuse exercise exhausted exist exit expect expensive
    experience explain explode explore express extra extremely eye eyebrow face
    fact factory fail fair fall false familiar family famous fan
    fancy far farm farmer fashion fast fat father fault favor
    favorite fear feather feed feel feeling fence festival fever few
    field fight figure fill film final find fine finger finish
    fire first fish fit fix flag flame flat flavor flight
    float flood floor flour flow flower fluent fly fog fold
    follow food fool foot football forbid force forehead foreign forest
    forget forgive fork form formal former forward found fox fragile
    frame free freeze fresh fridge friend friendly friendship frightened frog
    front frost fruit fry full fun funny furniture future gain
    """.split()

    biz_tech_seeds = """
    account acquisition agile algorithm analytics api asset audit automation bandwidth
    benchmark billing blockchain boardroom bonus bottleneck brand browser budget bug
    burnout business byte cache campaign candidate capacity capital cashflow CEO
    chart checkout cloud cluster code collaboration commerce commission commodity compliance
    component compression compute conference configuration consultant consumer contract conversion copyright
    corporate cost coupon crash credential cryptocurrency currency customer cybersecurity dashboard
    data database deadline debug deficit delegation delivery demand demo deployment
    depreciation design desktop developer device digital discount distribution dividend domain
    downtime ecommerce economy efficiency email employee encryption endpoint enterprise entrepreneur
    equity error escalation estimate ethics evaluation exchange executive expense export
    feature feedback finance firewall firmware forecast framework fraud freelance funding
    gateway governance growth hardware hosting hybrid import incentive income incubator
    index indicator inflation infrastructure innovation input insight inspection install insurance
    integration interface internet inventory investment invoice iteration keyboard keyword launch
    layout leadership lease ledger legacy leverage liability license liquidity loan
    logistics logo loss maintenance malware management margin market marketing marketplace
    meeting mentor merger metadata metric microservice middleware migration milestone mobile
    model moderation monetization monitor mortgage negotiation network node notebook notification
    onboarding open-source operation optimization option outage output outsource overhead ownership
    package parameter partner partnership password patch patent payload payment payroll
    penalty pension performance permission phishing pipeline pitch platform plugin podcast
    policy portfolio portal position poverty pricing privacy procedure process procurement
    product productivity profit program project promotion prompt proposal prototype proxy
    purchase quality query quota ransomware rate ratio recession recruitment redundancy
    refund regulation release reliability remote renewal report repository reputation request
    requirement research reseller resolution resource response retail retention return revenue
    review risk roadmap ROI router salary sales scalability schedule schema
    scope script search security segment semiconductor server service session shareholder
    shipment shortcut signature simulation software solution source spam specification spreadsheet
    sprint stack stakeholder standard startup statement stock storage strategy stream
    subscription subsidy supplier supply support surplus survey sustainability sync syntax
    system tablet talent tariff task tax team template tenant terminal
    testing thread threshold ticket timeout token tool trade trademark traffic
    transaction transcript transfer trend trial turnover UI UX upgrade upload
    uptime usage user utility valuation variable vendor venture version video
    virtual virus volatility wallet warehouse warranty web webhook website workflow
    """.split()

    soc_seeds = """
    society culture history philosophy ethics religion ritual heritage tradition folklore
    civilization empire colony dynasty revolution democracy monarchy republic constitution parliament
    election vote campaign citizen citizenship sovereignty treaty diplomacy alliance warfare
    economy trade commerce guild merchant currency wealth poverty inequality class
    gender family kinship marriage divorce household urban rural migration diaspora
    refugee minority majority diversity identity ethnicity prejudice stereotype discrimination equality
    justice law court crime prison punishment rights freedom liberty censorship
    education literacy academy scholar university library archive manuscript literature poetry
    drama theater music painting sculpture architecture monument museum artifact archaeology
    excavation fossil myth legend ideology Marxism liberalism conservatism socialism nationalism
    capitalism globalization modernity postmodernism secularism humanism renaissance enlightenment reform movement
    psychology emotion cognition perception memory behavior personality trauma therapy consciousness
    anthropology sociology linguistics syntax semantics dialect slang narrative metaphor irony
    media journalism press broadcast cinema propaganda audience public opinion debate
    consensus conflict protest strike riot activism charity welfare philanthropy volunteer
    """ + " ".join(sorted(fields.get("hukuk", set()) | fields.get("ekonomi", set())))
    soc_list = soc_seeds.split()

    # Fallback pools from dictionary fields & frequency
    academic_pool = [w for w in freq[400:4500] if len(w) >= 6]
    sci_biz_pool = sorted(fields.get("bilişim", set()) | fields.get("ekonomi", set()) | fields.get("mühendislik", set()) | fields.get("hukuk", set()))
    daily_pool = [w for w in freq[:2200] if 3 <= len(w) <= 8]
    lgs_pool = [w for w in freq[:1500] if 3 <= len(w) <= 9]
    prof_pool = [w for w in freq[300:3500] if len(w) >= 5]

    # Expand yokdil_sosyal.csv preserving existing rows
    soc_path = PACKS_DIR / "yokdil_sosyal.csv"
    existing_soc = read_existing_csv(soc_path)
    soc_existing_keys = {r["word"].lower() for r in existing_soc if r.get("word")}
    soc_extra = fill_to_target(soc_list, academic_pool, 360 - len(existing_soc), entries, exclude=soc_existing_keys)
    n_soc = write_pack(soc_path, soc_extra, entries, existing=existing_soc)
    print(f"[gen_packs] yokdil_sosyal.csv: {n_soc} words (kept {len(existing_soc)} existing)")

    new_packs = [
        ("lgs_8_ingilizce.csv", fill_to_target(lgs_seeds, lgs_pool, 280, entries)),
        ("ydt_yks_dil.csv", fill_to_target(ydt_seeds, academic_pool, 420, entries, exclude=set())),
        ("uni_hazirlik_proficiency.csv", fill_to_target(prof_seeds, prof_pool, 380, entries)),
        ("toefl_ibt_academic.csv", fill_to_target(toefl_seeds, academic_pool, 380, entries)),
        ("ielts_academic.csv", fill_to_target(ielts_seeds, academic_pool, 360, entries)),
        ("akademik_lisansustu.csv", fill_to_target(academic_seeds, academic_pool, 340, entries, exclude=existing_yds)),
        ("gunluk_ingilizce_a2_b1.csv", fill_to_target(daily_seeds, daily_pool, 350, entries)),
        ("is_teknoloji_ingilizcesi.csv", fill_to_target(biz_tech_seeds, sci_biz_pool + academic_pool, 320, entries)),
    ]

    for fname, words in new_packs:
        n = write_pack(PACKS_DIR / fname, words, entries)
        print(f"[gen_packs] {fname}: {n} words")
    fixes = {r["word"].strip().lower(): r["turkish"].strip() for r in read_existing_csv(ROOT / "tools/dictionary/boltfolio_duzeltmeler.csv")}
    for path in sorted(PACKS_DIR.glob("*.csv")):
        polish_csv(path, entries, fixes)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
