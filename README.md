# Interior Design Library — Bangalore-relevant

A Python pipeline that builds a categorised library of interior design
photos, **tuned for Bangalore apartments** rather than generic European
or US homes. Stores everything under `database/` with full source +
attribution metadata in SQLite.

## Why this exists

Stock photo libraries return Scandinavian and US suburban interiors
when you search "modular kitchen" — none of which reflect what gets
built in a Bangalore 2/3BHK. This project addresses that with:

1. **Bangalore-first lexicon** — 13 categories, ~118 search queries
   covering modular kitchens with chimney + hob, pooja rooms, sliding
   wardrobes, balcony grilles + jhulas, pigeon-proofing, jaali screens,
   Indo-Japandi / Indo-Scandinavian / tropical-modern styles, terrazzo,
   brass accents, teak / sheesham, Chettinad and Athangudi tiles, etc.
2. **Indian publication feeds** — RSS from AD India, ELLE Decor India,
   GoodHomes India, Home Review, Stir World, ArchDaily India tag,
   Beautiful Homes (Asian Paints) and The Design Story. Each entry is
   auto-classified into the right category and scored for Bangalore /
   Indian relevance.
3. **Pinterest public board RSS** — curate boards in
   `scraper/feeds.py::PINTEREST_BOARDS`; they're pulled via Pinterest's
   own public `<board>.rss` feeds (no auth, no scraping).
4. **Comprehensive web image search** via official APIs:
   - **Google Images** through Google's Custom Search JSON API (you can
     scope a Programmable Search Engine to just Indian design domains
     for very high-quality returns)
   - **Wikimedia Commons** — no API key, runs by default
   - **Flickr** Creative Commons search
   - **Unsplash / Pexels / Pixabay** for stylistic fill
5. **URL clipper** — paste any inspiration URL (Pinterest pin, designer
   portfolio, ArchDaily article, Houzz India project) and it stores the
   page's preview image + caption + back-link in your DB.

## Layout

```
database/
  designs.sqlite          # metadata + attribution for every entry
  images/<category>/...   # downloaded image files (when --download)
scraper/
  categories.py           # 13 categories, Bangalore-first queries
  sources.py              # Unsplash / Pexels / Pixabay / Google CSE / Flickr
  feeds.py                # Indian RSS + Pinterest boards + classifier
  clipper.py              # OpenGraph URL clipper
  db.py                   # SQLite store
  runner.py               # orchestration
  cli.py                  # command-line entry
```

## Setup

```
cp .env.example .env   # fill in any API keys you have
```

You can run with **zero API keys** — the RSS feeds work out of the
box. Each additional key unlocks more sources:

| Source | Key(s) | Why you want it |
|---|---|---|
| Indian publication feeds | (none) | Curated editorial covering Indian projects |
| Wikimedia Commons | (none) | Runs by default, CC-licensed |
| Openverse | (optional `OPENVERSE_TOKEN` for higher quota) | Aggregator of Flickr / Wikimedia / Smithsonian / museums |
| Pinterest boards | (none) | Add board URLs to `PINTEREST_BOARDS` |
| URL clipper | (none) | Save any inspiration page on demand |
| Google CSE | `GOOGLE_CSE_API_KEY` + `GOOGLE_CSE_ENGINE_ID` | Best for Bangalore — scope a CSE to Indian design domains |
| Flickr | `FLICKR_API_KEY` | Big CC-licensed pool, good for travel/heritage references |
| Unsplash | `UNSPLASH_ACCESS_KEY` | Stylistic fill |
| Pexels | `PEXELS_API_KEY` | Stylistic fill |
| Pixabay | `PIXABAY_API_KEY` | Stylistic fill |

### Recommended Google CSE setup for Bangalore

When creating your Programmable Search Engine, restrict it to Indian
design publications and firms — this is what makes Google Images
actually useful here:

```
architecturaldigest.in
elledecor.in
beautifulhomes.asianpaints.com
homereviewindia.com
goodhomes.co.in
stirworld.com
livspace.com
homelane.com
designcafe.com
bonitodesigns.com
houzz.in
thedesignstory.com
```

## Usage

List categories:
```
python3 -m scraper.cli --list-categories
```

Full sweep (feeds + every API client you've configured):
```
python3 -m scraper.cli --pages 2
```

Just the Indian feeds (no API keys needed, fast):
```
python3 -m scraper.cli --feeds-only
```

One category, deeper:
```
python3 -m scraper.cli --categories kitchen pooja_room --pages 5
```

Filter feeds for high Bangalore relevance only:
```
python3 -m scraper.cli --feeds-only --min-bangalore-score 5
```

Clip a single URL:
```
python3 -m scraper.cli clip "https://www.architecturaldigest.in/some-bangalore-apartment/"
python3 -m scraper.cli clip "https://in.pinterest.com/pin/12345/" --category living_room
```

Show top entries for a category (ranked by likes / Bangalore-relevance):
```
python3 -m scraper.cli --top 10 --top-category kitchen
```

Build a browseable HTML gallery from the DB:
```
python3 -m scraper.cli gallery
# → open database/site/index.html in your browser
```

## Database schema

`images` table (see `scraper/db.py` for the DDL):

- `source`, `source_id` — provider + provider's id (UNIQUE together).
  `source` values: `unsplash`, `pexels`, `pixabay`, `google_cse`,
  `flickr`, `feed:<publication>`, `clip`.
- `category`, `query` — bucket + the search term that found it.
- `title`, `description`, `tags`.
- `photographer`, `photographer_url` — for attribution.
- `source_url`, `image_url`, `local_path`.
- `width`, `height`, `likes`, `downloads`.
- `license`, `license_url`.
- `fetched_at`.

For feed entries, the `likes` column is repurposed to store the
Bangalore-relevance score (mentions of "bangalore", "indian", "2bhk",
etc. in the title/description), so `--top` ranks by that.

## Categories

kitchen, wardrobe, living_room, bedroom, bathroom, dining_room,
home_office, pooja_room, balcony, foyer, kids_room, tv_unit, utility.

## Tests

```
python3 -m unittest discover -v
```

25 tests cover RSS parsing, the category classifier, the Bangalore-
relevance scorer, the URL clipper, the SQLite store, every API client's
record shape, and the lexicon (every category must contain at least one
India-specific marker). All pass without network access.

## Seeds

`seeds/bangalore_curated.py` is a hand-curated set of 55+ Bangalore /
Indian-apartment design references (from Livspace, DesignCafe, HomeLane,
Beautiful Homes by Asian Paints) that ships as the starter library.
Re-run it any time:
```
python3 seeds/bangalore_curated.py
```

`seeds/clip_urls.txt` + `seeds/clip_all.sh` — paste any inspiration URLs
you find (Pinterest pins, Instagram posts, designer projects, AD India
articles) one per line and run the script to clip them all.

`seeds/pinterest_boards.txt` documents how to find public Pinterest
board RSS URLs — add them to `PINTEREST_BOARDS` in `scraper/feeds.py`.

## A note on Pinterest and Instagram

Pinterest is supported via **public board RSS feeds** — Pinterest
publishes `<board_url>.rss` for every public board. Curate the boards
you like in `scraper/feeds.py::PINTEREST_BOARDS` and they're pulled
alongside the editorial feeds. This is the supported, stable surface;
HTML scraping of Pinterest's grid breaks every few weeks.

Instagram has no equivalent public surface — its feed is fully behind
auth and aggressively anti-bot. The pragmatic path is the **URL
clipper**: when you find a great Instagram post, run
`python3 -m scraper.cli clip <url>` and the post's preview image +
caption land in your DB.
