"""Generate a static HTML gallery from the SQLite database.

Output layout (under <db_root>/site/):
  index.html             — landing page with category cards + counts
  category/<cat>.html    — grid of all images in that category, ranked
  assets/style.css       — minimal stylesheet

Each thumbnail links to the original source page (source_url) with full
photographer attribution and license shown in the caption — required by
all the providers' licenses and the right thing to do anyway.
"""

from __future__ import annotations

import html
from collections import defaultdict
from pathlib import Path

from .categories import CATEGORIES
from .db import Database

CSS = """
*{box-sizing:border-box}
body{margin:0;font-family:-apple-system,BlinkMacSystemFont,"Segoe UI",sans-serif;background:#f7f5f2;color:#1c1c1c;line-height:1.45}
header{padding:32px 24px;border-bottom:1px solid #e5e0d8;background:#fff}
header h1{margin:0 0 4px;font-weight:600;font-size:28px}
header p{margin:0;color:#6b6b6b;font-size:14px}
nav{padding:12px 24px;background:#fff;border-bottom:1px solid #e5e0d8;font-size:13px}
nav a{margin-right:16px;color:#444;text-decoration:none}
nav a:hover{color:#000;text-decoration:underline}
.cards{display:grid;grid-template-columns:repeat(auto-fill,minmax(220px,1fr));gap:16px;padding:24px}
.card{background:#fff;border:1px solid #e5e0d8;border-radius:8px;padding:18px;text-decoration:none;color:inherit}
.card:hover{border-color:#999}
.card h3{margin:0 0 4px;font-size:16px}
.card .meta{color:#888;font-size:12px}
.grid{display:grid;grid-template-columns:repeat(auto-fill,minmax(280px,1fr));gap:14px;padding:24px}
.tile{background:#fff;border:1px solid #e5e0d8;border-radius:6px;overflow:hidden;display:flex;flex-direction:column}
.tile img{width:100%;height:200px;object-fit:cover;background:#eee;display:block}
.tile .textcard{display:flex;flex-direction:column;align-items:center;justify-content:center;height:200px;background:linear-gradient(135deg,#f3eee6,#ede5d6);text-decoration:none;color:#3a3a3a;padding:16px;text-align:center}
.tile .textcard .domain{font-weight:600;font-size:15px;letter-spacing:0.2px}
.tile .textcard .badge{margin-top:8px;font-size:11px;color:#888;text-transform:uppercase;letter-spacing:0.5px}
.tile .body{padding:10px 12px;font-size:12px;flex:1;display:flex;flex-direction:column;gap:4px}
.tile .snippet{color:#555;font-size:12px;line-height:1.4;display:-webkit-box;-webkit-line-clamp:3;-webkit-box-orient:vertical;overflow:hidden}
.tile .title{font-weight:500;color:#222;line-height:1.3;display:-webkit-box;-webkit-line-clamp:2;-webkit-box-orient:vertical;overflow:hidden}
.tile .source{color:#888}
.tile .source a{color:#666;text-decoration:none}
.tile .source a:hover{text-decoration:underline}
.tile .license{color:#aaa;font-size:11px;margin-top:auto}
footer{padding:24px;color:#888;font-size:12px;text-align:center}
"""


def _esc(s: object) -> str:
    return html.escape(str(s or ""), quote=True)


def _page(title: str, body: str, depth: int = 0) -> str:
    css_path = ("../" * depth) + "assets/style.css"
    home = ("../" * depth) + "index.html"
    return f"""<!doctype html>
<html lang="en">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1">
<title>{_esc(title)} — Bangalore Interior Library</title>
<link rel="stylesheet" href="{_esc(css_path)}">
</head>
<body>
<header>
  <h1>{_esc(title)}</h1>
  <p>Curated interior design references for the Bangalore audience</p>
</header>
<nav><a href="{_esc(home)}">← all categories</a></nav>
{body}
<footer>Built with scraper/. Image attribution &amp; licensing on each tile.</footer>
</body></html>"""


def _index(counts: dict[str, int], total: int) -> str:
    cards = []
    for cat, meta in CATEGORIES.items():
        n = counts.get(cat, 0)
        cards.append(
            f'<a class="card" href="category/{_esc(cat)}.html">'
            f'<h3>{_esc(cat.replace("_", " ").title())}</h3>'
            f'<div class="meta">{n} image{"s" if n != 1 else ""}'
            f' &middot; {_esc(meta["description"])}</div>'
            f'</a>'
        )
    body = (
        f'<header style="background:transparent;border:0;padding:8px 24px 0">'
        f'<p>{total} images across {len(CATEGORIES)} categories</p></header>'
        f'<div class="cards">{"".join(cards)}</div>'
    )
    return _page("All categories", body, depth=0)


def _category_page(cat: str, rows: list[dict]) -> str:
    tiles = []
    for r in rows:
        img = r.get("local_path") or r.get("image_url") or ""
        if r.get("local_path"):
            img = "../" + img
        # Pick visual: image tile if we have one, otherwise text-card.
        if img:
            visual = (
                f'<a href="{_esc(r.get("source_url") or r.get("image_url"))}" '
                f'target="_blank" rel="noopener">'
                f'<img src="{_esc(img)}" alt="{_esc(r.get("title") or "")}" loading="lazy">'
                '</a>'
            )
        else:
            domain = _esc(r.get("photographer") or _domain(r.get("source_url", "")))
            visual = (
                f'<a class="textcard" href="{_esc(r.get("source_url"))}" '
                f'target="_blank" rel="noopener">'
                f'<div class="domain">{domain}</div>'
                f'<div class="badge">click to view on source</div>'
                '</a>'
            )
        tile = (
            '<div class="tile">'
            f'{visual}'
            '<div class="body">'
            f'<div class="title">{_esc(r.get("title") or "(untitled)")}</div>'
            f'<div class="snippet">{_esc((r.get("description") or "")[:180])}</div>'
            f'<div class="source">'
            f'{_esc(r.get("source") or "")}'
            f' &middot; <a href="{_esc(r.get("photographer_url") or r.get("source_url"))}" '
            f'target="_blank" rel="noopener">{_esc(r.get("photographer") or "credit")}</a>'
            f'</div>'
            f'<div class="license">{_esc(r.get("license") or "")}</div>'
            '</div></div>'
        )
        tiles.append(tile)
    if tiles:
        body = f'<div class="grid">{"".join(tiles)}</div>'
    else:
        body = '<p style="padding:24px">No images yet — run the scraper.</p>'
    title = cat.replace("_", " ").title()
    return _page(title, body, depth=1)


def _domain(url: str) -> str:
    from urllib.parse import urlparse
    return urlparse(url).netloc.replace("www.", "")


def build(db_root: Path) -> dict:
    db_root = Path(db_root)
    db = Database(db_root / "designs.sqlite")
    site = db_root / "site"
    (site / "category").mkdir(parents=True, exist_ok=True)
    (site / "assets").mkdir(parents=True, exist_ok=True)

    (site / "assets" / "style.css").write_text(CSS)

    counts = db.count_by_category()
    total = db.total()
    (site / "index.html").write_text(_index(counts, total))

    pages = 0
    for cat in CATEGORIES:
        rows = db.top_by_likes(category=cat, limit=200)
        (site / "category" / f"{cat}.html").write_text(_category_page(cat, rows))
        pages += 1

    return {"index": str(site / "index.html"), "category_pages": pages,
            "total_images": total}
