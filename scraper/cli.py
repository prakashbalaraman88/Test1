"""Command-line entry point."""

from __future__ import annotations

import argparse
import json
import logging
import os
import sys
from pathlib import Path

from .categories import CATEGORIES
from .db import Database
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
        description="Scrape interior design images from license-friendly providers.",
    )
    parser.add_argument("--db-root", default="database",
                        help="Root folder for the SQLite DB and downloaded images.")
    parser.add_argument("--categories", nargs="*", default=None,
                        help=f"Subset of: {', '.join(CATEGORIES)}. Default: all.")
    parser.add_argument("--pages", type=int, default=1,
                        help="Pages of results to fetch per query per source.")
    parser.add_argument("--per-page", type=int, default=30)
    parser.add_argument("--no-download", action="store_true",
                        help="Only store metadata, skip downloading image files.")
    parser.add_argument("--sleep", type=float, default=0.5,
                        help="Seconds to sleep between API calls.")
    parser.add_argument("--list-categories", action="store_true")
    parser.add_argument("--top", type=int, default=0,
                        help="Print the top-N most-liked images and exit.")
    parser.add_argument("--top-category", default=None)
    parser.add_argument("--env-file", default=".env")
    parser.add_argument("--verbose", "-v", action="store_true")
    args = parser.parse_args(argv)

    logging.basicConfig(
        level=logging.DEBUG if args.verbose else logging.INFO,
        format="%(asctime)s %(levelname)s %(message)s",
    )

    _load_dotenv(Path(args.env_file))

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
    )
    print(json.dumps(stats, indent=2))
    return 0


if __name__ == "__main__":
    sys.exit(main())
