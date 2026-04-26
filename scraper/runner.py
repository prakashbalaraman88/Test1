"""Orchestrates fetching from every configured source for every category."""

from __future__ import annotations

import logging
import os
import time
from dataclasses import asdict
from pathlib import Path
from urllib.request import Request, urlopen

from .categories import CATEGORIES
from .db import Database
from .feeds import INDIAN_FEEDS, PINTEREST_BOARDS, ingest as ingest_feeds
from .sources import (
    FlickrClient,
    GoogleCSEClient,
    ImageRecord,
    OpenverseClient,
    PexelsClient,
    PixabayClient,
    UnsplashClient,
    WikimediaCommonsClient,
)

log = logging.getLogger(__name__)


def _download(url: str, dest: Path, ua: str) -> bool:
    if dest.exists():
        return True
    dest.parent.mkdir(parents=True, exist_ok=True)
    try:
        req = Request(url, headers={"User-Agent": ua})
        with urlopen(req, timeout=60) as resp, open(dest, "wb") as f:
            f.write(resp.read())
        return True
    except Exception as e:
        log.warning("Download failed for %s: %s", url, e)
        return False


def _store(db: Database, db_root: Path, category: str, query: str,
           rec: ImageRecord, download: bool, ua: str) -> bool:
    ext = rec.image_url.split("?")[0].rsplit(".", 1)[-1].lower()
    if ext not in {"jpg", "jpeg", "png", "webp"}:
        ext = "jpg"
    rel = Path("images") / category / f"{rec.source}_{rec.source_id}.{ext}"
    abs_path = db_root / rel

    local_path = ""
    if download and _download(rec.image_url, abs_path, ua):
        local_path = str(rel)

    row = asdict(rec)
    row["category"] = category
    row["query"] = query
    row["local_path"] = local_path
    return db.upsert(row)


def _build_clients() -> list[tuple[str, object]]:
    clients: list[tuple[str, object]] = []
    if k := os.environ.get("UNSPLASH_ACCESS_KEY"):
        clients.append(("unsplash", UnsplashClient(k)))
    else:
        log.warning("UNSPLASH_ACCESS_KEY not set — skipping Unsplash")
    if k := os.environ.get("PEXELS_API_KEY"):
        clients.append(("pexels", PexelsClient(k)))
    else:
        log.warning("PEXELS_API_KEY not set — skipping Pexels")
    if k := os.environ.get("PIXABAY_API_KEY"):
        clients.append(("pixabay", PixabayClient(k)))
    else:
        log.warning("PIXABAY_API_KEY not set — skipping Pixabay")
    if (k := os.environ.get("GOOGLE_CSE_API_KEY")) and (cx := os.environ.get("GOOGLE_CSE_ENGINE_ID")):
        clients.append(("google_cse", GoogleCSEClient(k, cx)))
    else:
        log.warning("GOOGLE_CSE_API_KEY / GOOGLE_CSE_ENGINE_ID not both set — skipping Google CSE")
    if k := os.environ.get("FLICKR_API_KEY"):
        clients.append(("flickr", FlickrClient(k)))
    else:
        log.warning("FLICKR_API_KEY not set — skipping Flickr")
    # Wikimedia Commons + Openverse need no key — always on.
    clients.append(("wikimedia", WikimediaCommonsClient()))
    clients.append(("openverse", OpenverseClient(os.environ.get("OPENVERSE_TOKEN"))))
    return clients


def _ingest_feeds_into_db(db: Database, db_root: Path, ua: str,
                          download: bool, min_score: int) -> dict:
    rows = ingest_feeds(INDIAN_FEEDS + PINTEREST_BOARDS, min_bangalore_score=min_score)
    stats = {"new": 0, "duplicate": 0}
    for row in rows:
        if download and row.get("image_url"):
            ext = row["image_url"].split("?")[0].rsplit(".", 1)[-1].lower()
            if ext not in {"jpg", "jpeg", "png", "webp"}:
                ext = "jpg"
            rel = Path("images") / row["category"] / f"{row['source'].replace(':', '_')}_{row['source_id']}.{ext}"
            if _download(row["image_url"], db_root / rel, ua):
                row["local_path"] = str(rel)
        if db.upsert(row):
            stats["new"] += 1
        else:
            stats["duplicate"] += 1
    return stats


def run(
    db_root: Path,
    *,
    categories: list[str] | None = None,
    pages: int = 1,
    per_page: int = 30,
    download: bool = True,
    sleep_between: float = 0.5,
    feeds_only: bool = False,
    skip_feeds: bool = False,
    min_bangalore_score: int = 0,
) -> dict:
    """Fetch images for the given categories and persist to DB.

    Reads API keys from env: UNSPLASH_ACCESS_KEY, PEXELS_API_KEY,
    PIXABAY_API_KEY, GOOGLE_CSE_API_KEY+GOOGLE_CSE_ENGINE_ID, FLICKR_API_KEY.
    Any missing key disables that provider with a warning.

    Feeds (Indian publications + Pinterest boards) are pulled by default
    and require no API keys.
    """
    db_root = Path(db_root)
    db_root.mkdir(parents=True, exist_ok=True)
    db = Database(db_root / "designs.sqlite")
    ua = "InteriorDesignScraper/0.1 (+personal mood board)"

    stats = {"new": 0, "duplicate": 0, "errors": 0, "by_source": {}}

    if not skip_feeds:
        log.info("Ingesting %d Indian publication feeds + %d Pinterest boards",
                 len(INDIAN_FEEDS), len(PINTEREST_BOARDS))
        feed_stats = _ingest_feeds_into_db(db, db_root, ua, download, min_bangalore_score)
        stats["new"] += feed_stats["new"]
        stats["duplicate"] += feed_stats["duplicate"]
        stats["by_source"]["feeds"] = feed_stats["new"] + feed_stats["duplicate"]

    if feeds_only:
        stats["totals_by_category"] = db.count_by_category()
        stats["grand_total"] = db.total()
        return stats

    clients = _build_clients()
    if not clients:
        log.warning("No API clients configured; only feeds were ingested.")
        stats["totals_by_category"] = db.count_by_category()
        stats["grand_total"] = db.total()
        return stats

    selected = categories or list(CATEGORIES.keys())
    for cat in selected:
        if cat not in CATEGORIES:
            log.warning("Unknown category: %s", cat)
            continue
        for query in CATEGORIES[cat]["queries"]:
            for src_name, client in clients:
                for page in range(1, pages + 1):
                    try:
                        for rec in client.search(query, per_page=per_page, page=page):
                            if _store(db, db_root, cat, query, rec, download, ua):
                                stats["new"] += 1
                            else:
                                stats["duplicate"] += 1
                            stats["by_source"][src_name] = stats["by_source"].get(src_name, 0) + 1
                    except Exception as e:
                        log.error("[%s/%s/%s p%d] %s", src_name, cat, query, page, e)
                        stats["errors"] += 1
                    time.sleep(sleep_between)
            log.info("[%s] '%s' done (running total: %d)", cat, query, db.total())

    stats["totals_by_category"] = db.count_by_category()
    stats["grand_total"] = db.total()
    return stats
