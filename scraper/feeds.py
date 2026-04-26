"""RSS / Atom ingestion from Indian design publications.

Why this is the right move for a Bangalore-relevant library:

  * Stock photo libraries (Unsplash etc.) are global and skew Western.
  * The actual editorial coverage of Indian residential design lives on
    publication sites (AD India, ELLE Decor India, Beautiful Homes,
    Home Review, Stir World, ArchDaily India tag, etc.) and on Indian
    design firms' project portfolios.
  * Those publications expose RSS/Atom feeds. Feeds are a *machine-
    readable surface* — reading them is what feed readers, podcast apps
    and search engines do every day. We store URL + caption + source link
    only (never re-host the image), so each entry stays a pointer back to
    the publisher.

Categorisation: each entry is matched against a per-category keyword list
(reusing the lexicon in `categories.py`) so a Stir World article about a
Bangalore apartment kitchen lands in `kitchen`, not "uncategorised".
"""

from __future__ import annotations

import logging
import re
from dataclasses import dataclass
from urllib.request import Request, urlopen
from xml.etree import ElementTree as ET

from .categories import CATEGORIES

log = logging.getLogger(__name__)

# Curated list of Indian design publications with public RSS feeds.
# Add/remove freely — the runner just iterates over this list.
INDIAN_FEEDS = [
    ("AD India", "https://www.architecturaldigest.in/feed/"),
    ("ELLE Decor India", "https://elledecor.in/feed/"),
    ("GoodHomes India", "https://goodhomes.co.in/feed/"),
    ("Home Review", "https://www.homereviewindia.com/feed/"),
    ("Stir World", "https://www.stirworld.com/rss"),
    ("ArchDaily — Interior", "https://www.archdaily.com/category/interior-design/feed"),
    ("ArchDaily — Houses", "https://www.archdaily.com/category/houses/feed"),
    ("Beautiful Homes (Asian Paints)", "https://www.beautifulhomes.asianpaints.com/blog/feed"),
    ("The Design Story", "https://thedesignstory.com/feed/"),
]

# Pinterest exposes a public RSS feed for any public board:
#   <board_url>.rss   e.g. https://in.pinterest.com/USERNAME/BOARDNAME/.rss
# Curate this list with Bangalore / Indian-apartment boards. They're
# treated as just another set of feeds by ingest().
PINTEREST_BOARDS: list[tuple[str, str]] = [
    # Example (replace with your own boards):
    # ("Pinterest — Indian Apartments", "https://in.pinterest.com/SOMEUSER/indian-apartments/.rss"),
]


# Per-category keyword classifiers. Order matters — first hit wins, so the
# more India-specific categories (pooja_room) come before the generic ones.
_CLASSIFIER = [
    ("pooja_room", ["pooja", "mandir", "puja"]),
    ("utility", ["utility area", "wash area", "laundry"]),
    ("balcony", ["balcony", "terrace", "verandah"]),
    ("foyer", ["foyer", "entryway", "entry"]),
    ("kids_room", ["kids room", "nursery", "kids bedroom", "children"]),
    ("kitchen", ["kitchen", "modular kitchen", "chimney", "hob"]),
    ("wardrobe", ["wardrobe", "closet", "almirah"]),
    ("bathroom", ["bathroom", "washroom", "powder room", "bath"]),
    ("dining_room", ["dining"]),
    ("home_office", ["study", "home office", "wfh", "workspace"]),
    ("tv_unit", ["tv unit", "media wall", "tv panel"]),
    ("bedroom", ["bedroom", "master suite"]),
    ("living_room", ["living room", "lounge", "drawing room"]),
]


def classify(text: str) -> str:
    t = text.lower()
    for cat, keys in _CLASSIFIER:
        for k in keys:
            if k in t:
                return cat
    return "living_room"  # safe default — most editorial covers it


def _bangalore_score(text: str) -> int:
    """Heuristic: how Bangalore/India-relevant is this entry?"""
    t = text.lower()
    score = 0
    for kw in ("bangalore", "bengaluru", "whitefield", "indiranagar",
               "koramangala", "jayanagar", "hsr", "jp nagar"):
        if kw in t:
            score += 5
    for kw in ("india", "indian", "mumbai", "chennai", "delhi", "hyderabad",
               "pune", "kochi", "kolkata", "indo "):
        if kw in t:
            score += 2
    for kw in ("apartment", "2bhk", "3bhk", "flat", "builder floor"):
        if kw in t:
            score += 1
    return score


@dataclass
class FeedItem:
    title: str
    link: str
    description: str
    image_url: str
    published: str


_NS = {
    "media": "http://search.yahoo.com/mrss/",
    "content": "http://purl.org/rss/1.0/modules/content/",
    "atom": "http://www.w3.org/2005/Atom",
}


def _extract_image(item: ET.Element) -> str:
    # 1. <enclosure url="..." type="image/...">
    enc = item.find("enclosure")
    if enc is not None and enc.get("url") and "image" in (enc.get("type") or ""):
        return enc.get("url", "")
    # 2. <media:content url="..." medium="image">
    mc = item.find("media:content", _NS)
    if mc is not None and mc.get("url"):
        return mc.get("url", "")
    # 3. <media:thumbnail url="...">
    mt = item.find("media:thumbnail", _NS)
    if mt is not None and mt.get("url"):
        return mt.get("url", "")
    # 4. First <img> in <content:encoded> or <description>
    for tag in ("content:encoded", "description"):
        node = item.find(tag, _NS) if ":" in tag else item.find(tag)
        if node is not None and node.text:
            m = re.search(r'<img[^>]+src=["\']([^"\']+)["\']', node.text, re.I)
            if m:
                return m.group(1)
    return ""


def _strip_html(text: str) -> str:
    return re.sub(r"<[^>]+>", "", text or "").strip()


def fetch_feed(url: str, ua: str = "InteriorDesignScraper/0.1") -> list[FeedItem]:
    req = Request(url, headers={"User-Agent": ua, "Accept": "application/rss+xml, application/xml, */*"})
    with urlopen(req, timeout=30) as resp:
        body = resp.read()
    root = ET.fromstring(body)
    items: list[FeedItem] = []

    # RSS 2.0
    channel = root.find("channel")
    if channel is not None:
        for it in channel.findall("item"):
            items.append(FeedItem(
                title=_strip_html((it.findtext("title") or "")),
                link=(it.findtext("link") or "").strip(),
                description=_strip_html(it.findtext("description") or ""),
                image_url=_extract_image(it),
                published=(it.findtext("pubDate") or "").strip(),
            ))
        return items

    # Atom
    for it in root.findall("atom:entry", _NS):
        link = ""
        link_el = it.find("atom:link", _NS)
        if link_el is not None:
            link = link_el.get("href", "")
        items.append(FeedItem(
            title=_strip_html((it.findtext("atom:title", default="", namespaces=_NS) or "")),
            link=link,
            description=_strip_html(it.findtext("atom:summary", default="", namespaces=_NS) or ""),
            image_url=_extract_image(it),
            published=(it.findtext("atom:updated", default="", namespaces=_NS) or ""),
        ))
    return items


def ingest(feeds: list[tuple[str, str]] | None = None,
           min_bangalore_score: int = 0) -> list[dict]:
    """Pull all feeds, classify, score, return rows ready for db.upsert()."""
    feeds = feeds or INDIAN_FEEDS
    rows: list[dict] = []
    for source_name, url in feeds:
        try:
            items = fetch_feed(url)
        except Exception as e:
            log.warning("Feed failed %s: %s", url, e)
            continue
        for it in items:
            if not it.link or not it.image_url:
                continue
            blob = f"{it.title} {it.description} {it.link}"
            score = _bangalore_score(blob)
            if score < min_bangalore_score:
                continue
            cat = classify(blob)
            # source_id needs to be unique per source; use the canonical link.
            sid = re.sub(r"[^a-z0-9]+", "_", it.link.lower())[:120]
            rows.append({
                "source": f"feed:{source_name}",
                "source_id": sid,
                "category": cat,
                "query": "rss",
                "title": it.title,
                "description": it.description[:500],
                "photographer": source_name,
                "photographer_url": it.link,
                "source_url": it.link,
                "image_url": it.image_url,
                "local_path": "",
                "width": 0,
                "height": 0,
                "likes": score,  # store Bangalore-relevance as the "likes" proxy
                "downloads": 0,
                "license": f"Editorial — {source_name}",
                "license_url": it.link,
                "tags": "rss,india,editorial",
            })
    return rows
