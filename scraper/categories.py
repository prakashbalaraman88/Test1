"""Interior design categories with a Bangalore-first lexicon.

Stock photo libraries default to European / US imagery. To make results
relevant to a Bangalore audience we include:

  * Apartment-scale terms (2BHK, 3BHK, builder floor, compact)
  * Indian-specific room types (pooja / mandir, utility, servant area)
  * Indian materials & motifs (jaali, athangudi, terrazzo, brass, teak,
    Chettinad, Kota stone, IPS flooring)
  * Trending Bangalore styles (Indo-Japandi, tropical modern, biophilic,
    Indo-Scandinavian, indo-contemporary)
  * Local realities (chimney + hob, monsoon balcony, pigeon grille,
    vastu, bay window)

Generic Western terms are kept as a *fallback* in `GLOBAL_FALLBACK` so we
don't lose volume — but they always run after the India-specific queries
so duplicate IDs prefer the Indian-tagged record.
"""

# Style modifiers that pair with almost any room
INDIAN_STYLES = [
    "indian", "indo contemporary", "indo scandinavian", "indo japandi",
    "tropical modern india", "bangalore apartment", "mumbai apartment",
    "chennai apartment", "indian modern", "vastu",
]

# Material / motif modifiers that signal Indian design
INDIAN_MATERIALS = [
    "teak wood", "rosewood sheesham", "brass accents", "terrazzo",
    "jaali screen", "cnc jaali", "athangudi tile", "chettinad",
    "kota stone", "ips flooring", "bidri", "marble inlay",
]


def _expand(base: str, modifiers: list[str]) -> list[str]:
    return [f"{m} {base}" for m in modifiers] + [base]


CATEGORIES = {
    "kitchen": {
        "description": "Modular kitchens for Indian cooking (chimney + hob, gas, masala storage)",
        "queries": [
            "indian modular kitchen",
            "modular kitchen apartment india",
            "small kitchen 2bhk",
            "L shaped indian kitchen",
            "U shaped modular kitchen india",
            "parallel kitchen design india",
            "kitchen with chimney hob india",
            "indian kitchen with crockery unit",
            "indo scandinavian kitchen",
            "open kitchen with breakfast counter india",
            "kitchen tall unit pull out india",
            "indian kitchen quartz countertop",
            "wooden modular kitchen teak",
            "white modular kitchen india",
            "kitchen backsplash indian apartment",
            "fluted panel kitchen india",
            "sage green kitchen india",
            "arch kitchen pass through",
            "indian kitchen with pantry",
        ],
    },
    "wardrobe": {
        "description": "Sliding and hinged wardrobes for Indian apartments",
        "queries": [
            "indian wardrobe design",
            "sliding wardrobe 2bhk bedroom",
            "loft wardrobe indian apartment",
            "walk in wardrobe india",
            "wardrobe with locker india",
            "wardrobe with dressing unit india",
            "wooden wardrobe teak veneer",
            "white laminate wardrobe india",
            "wardrobe mirror panel india",
            "modular wardrobe master bedroom india",
        ],
    },
    "living_room": {
        "description": "Living rooms tuned for Indian apartments and joint-family use",
        "queries": [
            "indo contemporary living room",
            "indian living room apartment",
            "2bhk living room design bangalore",
            "indo japandi living room",
            "tropical modern living room india",
            "living room with swing jhula",
            "living room jaali partition",
            "biophilic living room india",
            "living room brass accents india",
            "indo scandinavian living room",
            "small living room indian apartment",
            "living dining combined india",
            "living room terrazzo flooring",
            "living room teak wood india",
            "indian living room earthy tones",
            "fluted panel feature wall india",
            "curved sofa indian living room",
            "cane furniture indian living room",
            "arch niche living room india",
            "quiet luxury living room india",
            "ips flooring living room",
        ],
    },
    "bedroom": {
        "description": "Master, guest, and parents' bedrooms",
        "queries": [
            "indian master bedroom design",
            "bedroom with study india",
            "indo contemporary bedroom",
            "small bedroom 2bhk india",
            "bedroom with pooja niche india",
            "bedroom wooden headboard teak",
            "indian guest bedroom",
            "parents bedroom indian apartment",
            "indo japandi bedroom",
            "bedroom with bay window india",
            "fluted wall behind bed india",
            "boucle bed cane headboard india",
            "muted earthy bedroom india",
            "arch headboard niche india",
        ],
    },
    "bathroom": {
        "description": "Bathrooms for Indian apartments (compact, dado tiles, geyser)",
        "queries": [
            "indian apartment bathroom",
            "small bathroom 2bhk india",
            "dado tile bathroom india",
            "modern indian bathroom",
            "compact bathroom design india",
            "bathroom shower partition india",
            "indian washroom vanity",
            "indo scandinavian bathroom",
            "luxury bathroom india",
        ],
    },
    "dining_room": {
        "description": "Dining areas — often combined with living in 2/3BHK",
        "queries": [
            "indian dining room design",
            "compact dining 2bhk",
            "open dining living india",
            "wooden dining table teak india",
            "dining with crockery unit india",
            "dining pendant light india",
            "indo contemporary dining",
            "dining nook indian apartment",
        ],
    },
    "home_office": {
        "description": "Work-from-home setups in Indian apartments",
        "queries": [
            "home office indian apartment",
            "study table bedroom corner india",
            "wfh setup small apartment india",
            "compact home office 2bhk",
            "indo scandinavian study",
            "kids study desk india",
            "home office with bookshelf india",
        ],
    },
    "pooja_room": {
        "description": "Pooja and mandir rooms (India-specific, no Western analogue)",
        "queries": [
            "pooja room design",
            "mandir design home apartment",
            "wooden pooja unit india",
            "modern pooja room",
            "pooja room jaali screen",
            "pooja niche living room",
            "compact mandir 2bhk apartment",
            "marble inlay pooja room",
            "south indian pooja room",
            "pooja room with storage",
        ],
    },
    "balcony": {
        "description": "Balconies with grilles, plants, monsoon-friendly seating",
        "queries": [
            "indian apartment balcony",
            "small balcony garden india",
            "balcony with swing jhula india",
            "monsoon balcony plants india",
            "balcony pigeon grille design",
            "balcony seating bangalore",
            "biophilic balcony india",
            "balcony bar counter india",
            "vertical garden balcony india",
        ],
    },
    "foyer": {
        "description": "Entry foyers with shoe racks and pooja niche",
        "queries": [
            "indian apartment foyer",
            "foyer shoe rack india",
            "console table foyer indian home",
            "foyer with pooja niche",
            "jaali partition foyer india",
            "indo contemporary entryway",
        ],
    },
    "kids_room": {
        "description": "Kids' bedrooms and study rooms",
        "queries": [
            "kids bedroom india",
            "kids study room indian apartment",
            "bunk bed kids india",
            "nursery room indian home",
            "boy bedroom india",
            "girl bedroom india",
            "kids room with storage india",
        ],
    },
    "tv_unit": {
        "description": "TV units and media walls",
        "queries": [
            "tv unit design india",
            "tv panel living room india",
            "wall mounted tv unit indian apartment",
            "tv unit with storage india",
            "wooden tv unit teak veneer",
            "tv unit with jaali backdrop",
            "indo contemporary tv wall",
        ],
    },
    "utility": {
        "description": "Utility / wash areas (very Indian — washing machine + drying)",
        "queries": [
            "utility area indian apartment",
            "wash area apartment india",
            "balcony utility design india",
            "washing machine utility cabinet india",
            "compact utility 2bhk",
        ],
    },
}


# Generic queries used as a low-priority fallback to boost volume.
GLOBAL_FALLBACK = {
    "kitchen": ["modular kitchen design", "minimalist kitchen"],
    "living_room": ["modern living room", "scandinavian living room"],
    "bedroom": ["modern bedroom", "minimalist bedroom"],
    "bathroom": ["modern bathroom", "minimalist bathroom"],
    "dining_room": ["modern dining room"],
    "home_office": ["home office setup"],
    "kids_room": ["kids bedroom design"],
    "tv_unit": ["tv unit design"],
    "wardrobe": ["modern wardrobe design"],
    "balcony": ["apartment balcony design"],
    "foyer": ["foyer design"],
}


def all_queries(include_fallback: bool = False):
    """Yield (category, query) pairs across every category."""
    for cat, meta in CATEGORIES.items():
        for q in meta["queries"]:
            yield cat, q
        if include_fallback:
            for q in GLOBAL_FALLBACK.get(cat, []):
                yield cat, q
