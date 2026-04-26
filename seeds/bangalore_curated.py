"""Seed the database with curated Bangalore-relevant design references.

These were collected via web search across the major Indian design
publications and aggregator sites: Livspace, DesignCafe, HomeLane,
Beautiful Homes (Asian Paints). Each entry is stored as a `clip` row —
the title, source URL, and snippet are populated; image_url is left
empty and the gallery renders these as text tiles linking to the source.

This is the curated starter library. Add to it with WebSearch + this
script, or with `python3 -m scraper.cli clip <url>` for any one-off URL.
"""

from __future__ import annotations

import re
import sys
from pathlib import Path
from urllib.parse import urlparse

# Make sure we can import scraper/ when run as a script.
sys.path.insert(0, str(Path(__file__).resolve().parent.parent))

from scraper.db import Database
from scraper.feeds import classify

ENTRIES = [
    # category, title, url, snippet
    ("living_room",
     "Designed Under ₹11 Lakhs, This Elegant 850 Sq. Ft. Bangalore 2BHK Has Ample Storage",
     "https://www.livspace.com/in/magazine/hometour-2-bhk-flat-in-bangalore",
     "An 850 sq. ft. 2BHK at Prestige Song of the South, Bangalore. Cool neutrals; steel-finish laminate crockery unit; mirror panels make the dining feel larger."),
    ("living_room",
     "3BHK Apartment Interior Designed in Bangalore",
     "https://www.designcafe.com/blog/dc-home-tours/3bhk-apartments-interior-designers-in-bangalore/",
     "A Bangalore 3BHK for a family of four. Earthy tones with pops of colour; nature brought indoors; stone-finish 3D laminate entertainment unit doubles as a living/dining partition."),
    ("living_room",
     "Interior Design for Prestige Royale Gardens in Bangalore",
     "https://www.livspace.com/in/magazine/hometour-2bhk-interior-design-for-prestige-royale-gardens-bangalore",
     "Bangalore 2BHK at Prestige Royale Gardens — modular wardrobe, neutral palette, modular kitchen with integrated appliances."),
    ("living_room",
     "2BHK Interior Design Under ₹8 Lakh in Bangalore",
     "https://www.livspace.com/in/magazine/hometour-2bhk-interior-design-under-8-lakh-in-bangalore",
     "Vibrant, modern, cosy Bangalore 2BHK; warm earthy tones; old-world charm with traditional decor elements on a modest budget."),
    ("living_room",
     "Luxe 3BHK Apartment Home Tour in Bengaluru",
     "https://www.designcafe.com/blog/dc-home-tours/3bhk-home-in-bangalore/",
     "Luxurious European-themed 3BHK in Bangalore designed for a couple — emphasis on comfort and family bonds."),
    ("living_room",
     "Inside an Upscale Bangalore Apartment — Cosy Retreat",
     "https://www.homelane.com/design-ideas/interiors-by-homelane/this-upscale-bangalore-apartment-is-wrapped-in-warmth-and-cosy-comfort/",
     "Upscale Bangalore apartment wrapped in warmth and cosy comfort — a HomeLane home tour."),
    ("living_room",
     "10 Inspirational Ideas for Indian Living Room Designs",
     "https://www.homelane.com/design-ideas/living-room-design/indian-living-room-designs/",
     "Traditional, bohemian, minimal and modern colonial Indian living room styles. Wooden brackets, Indian wall art; small-space tactics with light colours and multi-functional furniture."),
    ("living_room",
     "Interior Design Ideas For Small Indian Homes",
     "https://www.designcafe.com/blog/home-interiors/interior-design-idea-small-indian-home/",
     "Compact-space tactics for Indian homes — multi-functional furniture, monochrome palettes, smart storage."),

    # ---- KITCHEN ----
    ("kitchen",
     "A Fresh and Functional Bangalore Kitchen Renovation",
     "https://www.livspace.com/in/magazine/fresh-functional-bangalore-kitchen-renovation",
     "Bangalore kitchen renovation with modular storage, tall units and Blum corner drawers; lights under the chimney for task illumination."),
    ("kitchen",
     "Modular Kitchen Chimney Designs",
     "https://www.designcafe.com/blog/modular-kitchen-interiors/kitchen-chimney-designs/",
     "Chimney design guide — 1200 m³/hr suction recommended for Indian cooking; baffle filter; black angular chimneys popular for compact apartments."),
    ("kitchen",
     "Kitchen Hobs Designs for Your Home",
     "https://www.designcafe.com/blog/modular-kitchen-interiors/kitchen-hobs-in-india/",
     "3- and 4-burner brass hobs for Indian cooking; pairing with auto-clean chimneys; layout considerations."),
    ("kitchen",
     "Top 10 Indian Kitchen Design Ideas for Modern Homes",
     "https://www.designcafe.com/blog/modular-kitchen-interiors/top-10-indian-kitchen-design-ideas/",
     "Indian-cooking-friendly modular kitchens — pull-out tall units, masala storage, ventilation, durable laminates."),
    ("kitchen",
     "Best Modular Kitchen Designs in Bangalore",
     "https://www.designcafe.com/interior-design/modular-kitchen-design/city/bangalore/",
     "DesignCafe's Bangalore-specific modular kitchen catalog — L-shape, U-shape, parallel and island layouts for local apartment plans."),
    ("kitchen",
     "Best Modular Kitchens in Bangalore — Designer Picks",
     "https://www.designcafe.com/blog/modular-kitchen-interiors/kitchen-interior-designers-in-bangalore/",
     "Bangalore modular kitchen showcase from DesignCafe — chimney + hob layouts, Indian cooking storage, panelled shutters and brass accents."),
    ("kitchen",
     "Modular Kitchen Interior Designs in Bangalore",
     "https://www.homelane.com/interior-design/modular-kitchen-design/bangalore",
     "HomeLane Bangalore-specific modular kitchen options with package pricing."),
    ("kitchen",
     "Open Kitchen Ideas with Dining Space",
     "https://www.designcafe.com/blog/modular-kitchen-interiors/indian-open-kitchen-with-dining-room/",
     "Open-plan kitchen + dining concepts for Indian apartments — breakfast counters, island layouts, sightlines into the living."),
    ("kitchen",
     "Beautiful & Functional Delhi Kitchen Interior Design",
     "https://www.livspace.com/in/magazine/warm-notes-run-through-this-dreamy-delhi-kitchen",
     "Warm-toned modular kitchen — useful Indo-contemporary kitchen reference even outside Bangalore."),

    # ---- POOJA ROOM ----
    ("pooja_room",
     "750+ Latest Pooja Room & Mandir Designs for Home",
     "https://www.livspace.com/in/design-ideas/pooja-room",
     "Livspace's full pooja room catalog — open mandirs, cabinet mandirs, glass-door units, jaali screens, marble backdrops."),
    ("pooja_room",
     "35+ Space-Saving Ideas for Small Pooja Room Designs in Apartments",
     "https://www.livspace.com/in/magazine/mandir-designs-small-flats",
     "Compact apartment-scale pooja rooms — wall niches, console-mounted mandirs, foldaway doors. Trends: laser-cut jaali, brass accents, marble."),
    ("pooja_room",
     "Popular Pooja Room Designs for Indian Homes",
     "https://www.beautifulhomes.asianpaints.com/blogs/popular-pooja-room-designs-for-indian-homes.html",
     "Asian Paints' Beautiful Homes survey of pooja room styles — traditional carved teak, contemporary minimalist, glass-front, jaali-screened."),
    ("pooja_room",
     "Wooden Pooja Mandir Design for Home",
     "https://www.beautifulhomes.asianpaints.com/blogs/wooden-pooja-mandir-design.html",
     "Wooden mandir guide — teak, sheesham, oak; jali doors; floating wall mandirs for compact apartments."),
    ("pooja_room",
     "Traditional Pooja Room Designs",
     "https://www.designcafe.com/blog/home-interiors/traditional-pooja-room-designs/",
     "Traditional carved-wood mandirs with intricate jaali, dome motifs and brass accents."),
    ("pooja_room",
     "Modern Pooja Room Designs",
     "https://www.designcafe.com/blog/home-interiors/modern-pooja-room-designs/",
     "Contemporary mandir design — sleek, compact units that fit a corner of a 2BHK living/dining."),
    ("pooja_room",
     "Pooja Room Designs at HomeLane",
     "https://www.homelane.com/interior-design/pooja-room-design",
     "HomeLane's modular pooja unit catalog with custom finishes and standard sizes."),
    ("pooja_room",
     "40+ Stunning Home Temple Design Ideas",
     "https://www.livspace.com/in/magazine/pooja-home-temple",
     "Pooja / home-temple inspiration — vastu placement (north-east); standalone vs niche; lighting and storage."),
    ("pooja_room",
     "115+ Pooja Room & Mandir Designs",
     "https://www.beautifulhomes.asianpaints.com/interior-design-ideas/pooja-room.html",
     "Beautiful Homes pooja room idea archive across styles, sizes and apartment formats."),

    # ---- WARDROBE ----
    ("wardrobe",
     "1550+ Best Designer Wardrobe Interior Designs for Bedroom",
     "https://www.livspace.com/in/design-ideas/wardrobe-designs",
     "Livspace wardrobe catalog — sliding, hinged, walk-in; mirrored, lacquered, veneered finishes."),
    ("wardrobe",
     "1500+ Wardrobe Designs at HomeLane",
     "https://www.homelane.com/interior-design/wardrobe-design",
     "HomeLane wardrobe catalog with package pricing and material options."),
    ("wardrobe",
     "Best Wardrobe Designs in Bangalore",
     "https://www.homelane.com/interior-design/wardrobe-design/bangalore",
     "Bangalore-specific wardrobe options at HomeLane — climate-considered finishes, sliding doors for compact rooms."),
    ("wardrobe",
     "2026 Bedroom Wardrobe Interior Design Trends",
     "https://www.homelane.com/design-ideas/wardrobe-design/simple-bedroom-wardrobe-design-with-mirror-for-small-rooms/",
     "2026 wardrobe trends for Indian homes — fluted shutters, sage greens, brass profiles, mirror-fronted compact wardrobes."),
    ("wardrobe",
     "Modern Wardrobe Design Ideas to Organize Stylish Bedrooms",
     "https://www.designcafe.com/blog/bedroom-interiors/wardrobe-design-for-bedroom/",
     "Clean-lined uncluttered wardrobe styles — sliding-door, wall-to-wall, floor-to-ceiling layouts for Indian bedrooms."),
    ("wardrobe",
     "Almirah Design Ideas for Smart and Stylish Bedrooms in India",
     "https://www.designcafe.com/blog/bedroom-interiors/almirah-designs-for-indian-bedroom/",
     "Almirah / wardrobe design guide for Indian bedrooms — locker provision, dressing-unit combos, compact-room tactics."),
    ("wardrobe",
     "50+ Wardrobe Designs",
     "https://www.designcafe.com/interior-design/wardrobe-design/",
     "DesignCafe's wardrobe catalog — sliding, hinged, walk-in; finishes."),

    # ---- BEDROOM ----
    ("bedroom",
     "10 Middle Class Indian Bedroom Design Ideas",
     "https://www.designcafe.com/blog/bedroom-interiors/middle-class-indian-bedroom-design-ideas/",
     "Practical Indian bedroom ideas at sensible budgets — multipurpose furniture, integrated study, fluted headboard walls."),
    ("bedroom",
     "Simple Indian Bedroom Interior Design Ideas for Every Home",
     "https://www.homelane.com/design-ideas/bedroom-design/simple-bedroom-decorating-ideas-small-bedroom-interior-design-india/",
     "Simple Indian bedroom decor — small-room layouts, neutral palettes, storage beds, modular wardrobe pairing."),

    # ---- BATHROOM ----
    ("bathroom",
     "6 Indian Bathroom Designs You Must Steal Now",
     "https://www.designcafe.com/blog/bathroom-interiors/indian-bathroom-design-ideas/",
     "Indian bathroom design ideas — floating vanities, mirror cabinets, anti-skid tiles, dado tile combinations."),
    ("bathroom",
     "30+ Easy Small Bathroom Ideas on a Budget",
     "https://www.livspace.com/in/magazine/pillar-bathroom-design-india",
     "Compact Indian apartment bathroom hacks — wall-mounted fittings, sliding doors, niche shelves, white palettes for perceived size."),
    ("bathroom",
     "Chic and Functional Simple Bathroom Designs",
     "https://www.designcafe.com/blog/bathroom-interiors/simple-bathroom-designs/",
     "Simple, functional Indian bathroom layouts — exhaust ventilation, waterproof panels, rust-resistant fixtures."),
    ("bathroom",
     "Bathroom Designs at HomeLane",
     "https://www.homelane.com/interior-design/bathroom-design",
     "HomeLane's bathroom design service catalog with package pricing."),

    # ---- DINING ----
    ("dining_room",
     "Dining Room Design at DesignCafe",
     "https://www.designcafe.com/interior-design/dining-room-design/",
     "DesignCafe dining catalog — round/square compact tables, expandable formats, open-plan living-dining for Indian apartments."),

    # ---- BALCONY ----
    ("balcony",
     "Balcony Design Ideas for Indian Homes",
     "https://www.designcafe.com/blog/home-interiors/balcony-design-ideas-for-indian-homes/",
     "Indian apartment balcony ideas — potted plants, swings/jhulas, compact seating; pigeon-grille and monsoon considerations."),
    ("balcony",
     "Apartment Balcony Design Ideas",
     "https://www.beautifulhomes.asianpaints.com/blogs/apartment-balcony-design-ideas.html",
     "Apartment balcony decor — vertical gardens, swing seats, wood-deck flooring, railing planters."),
    ("balcony",
     "25+ Trendy Small Balcony Design Ideas for Mumbai Homes",
     "https://www.livspace.com/in/magazine/gallery-balcony-design-ideas",
     "Small-balcony ideas applicable to Bangalore — bar-counter, coffee corner, plant wall, mini home-office on the balcony."),
    ("balcony",
     "Balcony Interior Designs at DesignCafe",
     "https://www.designcafe.com/interior-design/balcony-design/",
     "DesignCafe's balcony design catalog — seating + planter combinations, weatherproof finishes."),
    ("balcony",
     "Apartment Balcony Decor Ideas for Indian Homes",
     "https://www.designcafe.com/blog/home-decor/apartment-balcony-decor-ideas/",
     "Indian apartment balcony decor — jhula installations, hanging planters, compact dining."),
    ("balcony",
     "100+ Modern Balcony Design Ideas",
     "https://www.livspace.com/in/design-ideas/balcony",
     "Modern balcony ideas — railings, deck flooring, planters, lighting."),

    # ---- FOYER ----
    ("foyer",
     "Foyer Designs That Make Your Home Entrance Stylish",
     "https://www.homelane.com/design-ideas/home-decor/foyer-designs-for-indian-home/",
     "Indian-home foyer ideas — shoe racks, console + mirror combos, jaali partitions and pooja niches near the entry."),
    ("foyer",
     "950+ Foyer Design Ideas for Home Entrance",
     "https://www.livspace.com/in/design-ideas/foyer-room",
     "Livspace foyer idea archive across compact apartment formats and large duplex entries."),

    # ---- TV UNIT ----
    ("tv_unit",
     "Sleek Modern TV Unit Design Ideas for Stylish Indian Interiors",
     "https://www.designcafe.com/blog/home-interiors/modern-tv-unit-design-ideas/",
     "Modern Indian TV unit styles — wall-mounted, gypsum-panelled, fluted-back, integrated WFH desks and mini bars."),
    ("tv_unit",
     "Modern TV Unit Designs for a Stylish Living Room",
     "https://www.designcafe.com/blog/living-room-interiors/tv-unit-design-ideas-for-living-room/",
     "Living-room TV unit references — L-shaped extensions, floating shelves, glass-front display cabinets."),
    ("tv_unit",
     "Latest TV Unit Designs for Indian Homes",
     "https://www.homelane.com/design-ideas/home-decor/latest-tv-unit-design/",
     "2026 TV unit looks for Indian homes — sleek profiles, laminate + wood, concealed wiring, matte textures, integrated lighting."),
    ("tv_unit",
     "65+ Elegant TV Unit Design Ideas",
     "https://www.livspace.com/in/magazine/gallery-modern-tv-unit-design",
     "Trendy 2025-26 TV unit ideas across Indian apartment formats."),
    ("tv_unit",
     "15+ TV Unit Designs With Mandir for Small Living Rooms",
     "https://www.livspace.com/in/magazine/tv-unit-with-mandir-designs",
     "Combined TV unit + mandir — uniquely Indian apartment combo, saves a wall in compact 2BHKs."),
    ("tv_unit",
     "TV Cabinet Designs for Stylish and Compact Indian Homes",
     "https://www.homelane.com/design-ideas/living-room-design/tv-cabinet-design/",
     "Compact TV cabinet ideas for Indian apartments — wall-mount, with storage, with WFH desk."),
    ("tv_unit",
     "225+ Latest TV Unit Design Ideas",
     "https://www.beautifulhomes.asianpaints.com/interior-design-ideas/tv-unit-design.html",
     "Beautiful Homes TV unit idea archive."),

    # ---- HOME OFFICE / STUDY ----
    ("home_office",
     "Balcony as Home Office",
     "https://www.beautifulhomes.asianpaints.com/blogs/apartment-balcony-design-ideas.html",
     "Convert an enclosed balcony into a WFH desk + open-shelf office — a popular Bangalore apartment hack."),

    # ---- KIDS ROOM ----
    ("kids_room",
     "TV Unit Designs With Study Table for Kids Rooms",
     "https://www.designcafe.com/blog/living-room-interiors/tv-unit-design-ideas-for-living-room/",
     "Vastu-friendly TV-unit + study-desk combos for kids' bedrooms in Indian apartments."),
]


def _source_id(url: str) -> str:
    return re.sub(r"[^a-z0-9]+", "_", url.lower())[:160]


def _domain(url: str) -> str:
    return urlparse(url).netloc.replace("www.", "")


def seed(db_root: Path = Path("database")) -> dict:
    db = Database(db_root / "designs.sqlite")
    new = dup = 0
    for cat, title, url, snippet in ENTRIES:
        # Auto-classify the snippet to double-check; trust the explicit
        # category when set, fall back to classifier otherwise.
        cat = cat or classify(f"{title} {snippet}")
        domain = _domain(url)
        row = {
            "source": "curated",
            "source_id": _source_id(url),
            "category": cat,
            "query": "bangalore_seed",
            "title": title,
            "description": snippet,
            "photographer": domain,
            "photographer_url": url,
            "source_url": url,
            "image_url": "",
            "local_path": "",
            "width": 0,
            "height": 0,
            "likes": 5,  # all are curated, treat as moderately ranked
            "downloads": 0,
            "license": f"Editorial — {domain} (clipped for personal reference)",
            "license_url": url,
            "tags": "curated,bangalore,india",
        }
        if db.upsert(row):
            new += 1
        else:
            dup += 1
    return {"new": new, "duplicate": dup, "total_in_seed": len(ENTRIES)}


if __name__ == "__main__":
    import json
    print(json.dumps(seed(), indent=2))
