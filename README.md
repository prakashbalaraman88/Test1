# Interior Design Library — Bangalore-relevant

A small Python scraper that builds a categorised library of high-quality
interior design photos from license-friendly providers (Unsplash, Pexels,
Pixabay) and stores them under `database/` with full attribution and
license metadata.

Categories and search queries are tuned for the Bangalore audience:
modular kitchens with chimney, compact 2/3BHK living rooms, sliding
wardrobes, pooja rooms, balcony gardens, work-from-home corners, etc.

## Layout

```
database/
  designs.sqlite          # metadata + attribution for every image
  images/<category>/...   # downloaded image files
scraper/
  categories.py           # 12 categories, ~70 search queries
  sources.py              # Unsplash / Pexels / Pixabay clients
  db.py                   # SQLite store
  runner.py               # orchestration
  cli.py                  # command-line entry
```

## Setup

1. Get free API keys (all three are free for personal/research use):
   - Unsplash: <https://unsplash.com/developers>
   - Pexels: <https://www.pexels.com/api/>
   - Pixabay: <https://pixabay.com/api/docs/>
2. Copy the example env file and fill in keys:
   ```
   cp .env.example .env
   # edit .env
   ```

You only need one key to run; the others will be skipped with a warning.

## Usage

List the categories:
```
python3 -m scraper.cli --list-categories
```

Fetch one page per query for every category and download images:
```
python3 -m scraper.cli
```

Just one or two categories, deeper:
```
python3 -m scraper.cli --categories kitchen pooja_room --pages 3
```

Metadata only (no image download — useful for big sweeps):
```
python3 -m scraper.cli --no-download --pages 5
```

Show the most-liked kitchens already in the DB:
```
python3 -m scraper.cli --top 10 --top-category kitchen
```

## Database schema

`images` table (see `scraper/db.py` for full DDL):

- `source`, `source_id` — provider + provider's id (UNIQUE together)
- `category`, `query` — what bucket and search term it came from
- `title`, `description`, `tags`
- `photographer`, `photographer_url` — for attribution
- `source_url`, `image_url`, `local_path`
- `width`, `height`, `likes`, `downloads`
- `license`, `license_url`
- `fetched_at`

## Categories

kitchen, wardrobe, living_room, bedroom, bathroom, dining_room,
home_office, pooja_room, balcony, foyer, kids_room, tv_unit.

Every record carries the photographer credit and license URL so you can
cite or display attribution alongside the image — required by all three
providers' licenses.

## What this does NOT do

- It does not scrape Pinterest, Instagram, Houzz, Google Images, or any
  site whose Terms of Service prohibit scraping or whose images are
  generally copyrighted. Adding those would mean ignoring the platforms'
  rules and the photographers' rights — see the project notes.
- It does not bypass robots.txt, CAPTCHAs, or rate limits.
