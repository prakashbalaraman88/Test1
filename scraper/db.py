"""SQLite store for scraped interior design images.

Stores attribution and license info alongside each image. We never copy
binary image data into the DB — only metadata and the local file path.
"""

from __future__ import annotations

import sqlite3
from contextlib import contextmanager
from pathlib import Path
from typing import Iterator

SCHEMA = """
CREATE TABLE IF NOT EXISTS images (
    id              INTEGER PRIMARY KEY AUTOINCREMENT,
    source          TEXT NOT NULL,           -- unsplash | pexels | pixabay
    source_id       TEXT NOT NULL,           -- provider's image id
    category        TEXT NOT NULL,           -- kitchen, wardrobe, ...
    query           TEXT NOT NULL,           -- search term that found it
    title           TEXT,
    description     TEXT,
    photographer    TEXT,
    photographer_url TEXT,
    source_url      TEXT NOT NULL,           -- canonical page on provider
    image_url       TEXT NOT NULL,           -- direct CDN url
    local_path      TEXT,                    -- relative path under database/
    width           INTEGER,
    height          INTEGER,
    likes           INTEGER DEFAULT 0,       -- popularity proxy
    downloads       INTEGER DEFAULT 0,
    license         TEXT NOT NULL,           -- e.g. Unsplash, Pexels, Pixabay
    license_url     TEXT,
    tags            TEXT,                    -- comma-separated
    fetched_at      TEXT DEFAULT (datetime('now')),
    UNIQUE(source, source_id)
);

CREATE INDEX IF NOT EXISTS idx_images_category ON images(category);
CREATE INDEX IF NOT EXISTS idx_images_source ON images(source);
CREATE INDEX IF NOT EXISTS idx_images_likes ON images(likes DESC);
"""


class Database:
    def __init__(self, path: Path):
        self.path = Path(path)
        self.path.parent.mkdir(parents=True, exist_ok=True)
        with self._conn() as c:
            c.executescript(SCHEMA)

    @contextmanager
    def _conn(self) -> Iterator[sqlite3.Connection]:
        conn = sqlite3.connect(self.path)
        conn.row_factory = sqlite3.Row
        try:
            yield conn
            conn.commit()
        finally:
            conn.close()

    def upsert(self, row: dict) -> bool:
        """Insert image; return True if newly inserted, False if duplicate."""
        cols = ",".join(row.keys())
        placeholders = ",".join(["?"] * len(row))
        sql = (
            f"INSERT OR IGNORE INTO images ({cols}) VALUES ({placeholders})"
        )
        with self._conn() as c:
            cur = c.execute(sql, list(row.values()))
            return cur.rowcount > 0

    def count_by_category(self) -> dict[str, int]:
        with self._conn() as c:
            rows = c.execute(
                "SELECT category, COUNT(*) AS n FROM images GROUP BY category"
            ).fetchall()
        return {r["category"]: r["n"] for r in rows}

    def total(self) -> int:
        with self._conn() as c:
            return c.execute("SELECT COUNT(*) FROM images").fetchone()[0]

    def top_by_likes(self, category: str | None = None, limit: int = 20):
        sql = "SELECT * FROM images"
        params: list = []
        if category:
            sql += " WHERE category = ?"
            params.append(category)
        sql += " ORDER BY likes DESC, downloads DESC LIMIT ?"
        params.append(limit)
        with self._conn() as c:
            return [dict(r) for r in c.execute(sql, params).fetchall()]
