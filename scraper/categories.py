"""Interior design categories and search queries.

Queries are tuned for the Bangalore audience: compact 2/3BHK apartments,
modular kitchens with chimney, pooja rooms, monsoon-friendly balconies,
work-from-home setups, and a mix of contemporary Indian + global styles.
"""

CATEGORIES = {
    "kitchen": {
        "description": "Modular and Indian-style kitchens",
        "queries": [
            "modular kitchen design",
            "indian kitchen design",
            "small kitchen apartment",
            "L-shaped kitchen",
            "U-shaped kitchen",
            "open kitchen living room",
            "kitchen with chimney hood",
            "minimalist kitchen white",
            "kitchen island design",
            "scandinavian kitchen",
            "wooden kitchen cabinets",
            "kitchen backsplash tile",
        ],
    },
    "wardrobe": {
        "description": "Wardrobes and closet systems",
        "queries": [
            "modern wardrobe design",
            "sliding door wardrobe",
            "walk in closet",
            "built in wardrobe bedroom",
            "minimalist wardrobe",
            "mirror wardrobe bedroom",
            "wooden wardrobe design",
            "small bedroom wardrobe",
            "wardrobe with dressing table",
        ],
    },
    "living_room": {
        "description": "Living rooms and lounges",
        "queries": [
            "modern living room",
            "indian living room design",
            "minimalist living room",
            "scandinavian living room",
            "small living room apartment",
            "living room with tv unit",
            "cozy living room",
            "contemporary living room",
            "living room sofa design",
            "living room lighting",
            "living room with bookshelf",
            "indo contemporary living room",
        ],
    },
    "bedroom": {
        "description": "Master and guest bedrooms",
        "queries": [
            "modern bedroom design",
            "master bedroom interior",
            "minimalist bedroom",
            "small bedroom design",
            "bedroom with study table",
            "kids bedroom design",
            "wooden bedroom interior",
            "bedroom headboard design",
            "scandinavian bedroom",
            "bedroom lighting design",
        ],
    },
    "bathroom": {
        "description": "Bathrooms and powder rooms",
        "queries": [
            "modern bathroom design",
            "small bathroom apartment",
            "minimalist bathroom",
            "bathroom tile design",
            "luxury bathroom",
            "bathroom vanity design",
            "walk in shower bathroom",
            "scandinavian bathroom",
        ],
    },
    "dining_room": {
        "description": "Dining areas",
        "queries": [
            "modern dining room",
            "small dining table apartment",
            "open plan dining living",
            "wooden dining table design",
            "dining room lighting pendant",
            "indian dining room",
            "minimalist dining area",
        ],
    },
    "home_office": {
        "description": "Work from home setups",
        "queries": [
            "home office design",
            "small home office",
            "work from home setup",
            "minimalist desk setup",
            "study room design",
            "home office bedroom corner",
            "scandinavian home office",
        ],
    },
    "pooja_room": {
        "description": "Pooja / mandir rooms (India-specific)",
        "queries": [
            "pooja room design",
            "mandir design home",
            "pooja unit apartment",
            "modern pooja room",
            "wooden pooja mandir",
        ],
    },
    "balcony": {
        "description": "Balconies and small outdoor spaces",
        "queries": [
            "apartment balcony design",
            "small balcony garden",
            "balcony seating area",
            "balcony plants design",
            "indian balcony design",
            "balcony with swing jhula",
        ],
    },
    "foyer": {
        "description": "Entryways and foyers",
        "queries": [
            "foyer design home",
            "entryway apartment",
            "shoe rack entryway",
            "console table foyer",
        ],
    },
    "kids_room": {
        "description": "Kids and nursery rooms",
        "queries": [
            "kids bedroom design",
            "nursery room design",
            "kids study room",
            "bunk bed kids room",
            "playful kids room",
        ],
    },
    "tv_unit": {
        "description": "TV units and media walls",
        "queries": [
            "tv unit design living room",
            "modern tv wall",
            "tv panel design",
            "tv unit wooden",
            "tv unit with storage",
        ],
    },
}


def all_queries():
    """Yield (category, query) pairs across every category."""
    for cat, meta in CATEGORIES.items():
        for q in meta["queries"]:
            yield cat, q
