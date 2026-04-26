"""Command-line entry point."""

from __future__ import annotations

import argparse
import json
import logging
import os
import sys
from pathlib import Path

from .categories import CATEGORIES
from .clipper import clip
from .db import Database
from .gallery import build as build_gallery
from .runner import run


def _load_dotenv(path: Path) -> None:
    if not path.exists():
        return
    for line in path.read_text().splitlines():
        line = line.strip()
        if not line or line.startswith("#") or "=" not in line:
            continue
        k, v = line.split("=", 1)
        os.environ.setdefault(k.strip(), v.strip().strip('"').strip("'"))


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(
        prog="interior-scraper",
        description="Build a Bangalore-relevant interior design library.",
    )
    sub = parser.add_subparsers(dest="cmd")

    # default: scrape
    parser.add_argument("--db-root", default="database")
    parser.add_argument("--categories", nargs="*", default=None,
                        help=f"Subset of: {', '.join(CATEGORIES)}. Default: all.")
    parser.add_argument("--pages", type=int, default=1)
    parser.add_argument("--per-page", type=int, default=30)
    parser.add_argument("--no-download", action="store_true")
    parser.add_argument("--sleep", type=float, default=0.5)
    parser.add_argument("--feeds-only", action="store_true",
                        help="Only ingest Indian publication + Pinterest feeds, skip stock APIs.")
    parser.add_argument("--skip-feeds", action="store_true",
                        help="Skip RSS feeds, only use stock + image-search APIs.")
    parser.add_argument("--min-bangalore-score", type=int, default=0,
                        help="Minimum Bangalore-relevance score for feed entries (0 = keep all).")
    parser.add_argument("--list-categories", action="store_true")
    parser.add_argument("--top", type=int, default=0)
    parser.add_argument("--top-category", default=None)
    parser.add_argument("--env-file", default=".env")
    parser.add_argument("--verbose", "-v", action="store_true")

    # clip subcommand
    p_clip = sub.add_parser("clip", help="Clip a single inspiration URL into the DB.")
    p_clip.add_argument("url")
    p_clip.add_argument("--category", default=None,
                        help=f"Force into one of: {', '.join(CATEGORIES)}")
    p_clip.add_argument("--db-root", default="database")
    p_clip.add_argument("--env-file", default=".env")

    # gallery subcommand
    p_gal = sub.add_parser("gallery", help="Build a static HTML gallery from the DB.")
    p_gal.add_argument("--db-root", default="database")

    args = parser.parse_args(argv)

    logging.basicConfig(
        level=logging.DEBUG if getattr(args, "verbose", False) else logging.INFO,
        format="%(asctime)s %(levelname)s %(message)s",
    )

    _load_dotenv(Path(getattr(args, "env_file", ".env")))

    if args.cmd == "gallery":
        result = build_gallery(Path(args.db_root))
        print(json.dumps(result, indent=2))
        print(f"Open: file://{Path(result['index']).resolve()}")
        return 0

    if args.cmd == "clip":
        row = clip(args.url, category=args.category)
        if not row:
            print(json.dumps({"clipped": False, "reason": "no og:image found"}))
            return 1
        db = Database(Path(args.db_root) / "designs.sqlite")
        new = db.upsert(row)
        print(json.dumps({"clipped": True, "new": new, "category": row["category"],
                          "title": row["title"], "image_url": row["image_url"]}, indent=2))
        return 0

    if args.list_categories:
        for cat, meta in CATEGORIES.items():
            print(f"{cat}: {meta['description']} ({len(meta['queries'])} queries)")
        return 0

    if args.top:
        db = Database(Path(args.db_root) / "designs.sqlite")
        rows = db.top_by_likes(category=args.top_category, limit=args.top)
        print(json.dumps(rows, indent=2, default=str))
        return 0

    stats = run(
        Path(args.db_root),
        categories=args.categories,
        pages=args.pages,
        per_page=args.per_page,
        download=not args.no_download,
        sleep_between=args.sleep,
        feeds_only=args.feeds_only,
        skip_feeds=args.skip_feeds,
        min_bangalore_score=args.min_bangalore_score,
    )
    print(json.dumps(stats, indent=2))
    return 0


if __name__ == "__main__":
    sys.exit(main())
