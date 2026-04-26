"""Clip a single inspiration URL into the database.

Given any public URL (a Pinterest pin, an Instagram post, an ArchDaily
article, a designer's portfolio page, a Houzz India project), fetch the
HTML, parse OpenGraph / Twitter Card meta tags, and store the entry.

This is the same thing every link-preview / Slack-unfurl / iMessage-card
does — we read the meta tags the publisher chose to expose. We never log
into the site, never bypass auth, never download anything but the page's
chosen preview image.
"""

from __future__ import annotations

import logging
import re
from urllib.parse import urlparse
from urllib.request import Request, urlopen

from .feeds import classify

log = logging.getLogger(__name__)

_META_RE = re.compile(
    r'<meta[^>]+(?:property|name)=["\']([^"\']+)["\'][^>]+content=["\']([^"\']*)["\']',
    re.I,
)
_META_RE_ALT = re.compile(
    r'<meta[^>]+content=["\']([^"\']*)["\'][^>]+(?:property|name)=["\']([^"\']+)["\']',
    re.I,
)


def _fetch(url: str, ua: str) -> str:
    req = Request(url, headers={
        "User-Agent": ua,
        "Accept": "text/html,application/xhtml+xml",
    })
    with urlopen(req, timeout=30) as resp:
        body = resp.read()
        # Best-effort decode
        for enc in ("utf-8", "latin-1"):
            try:
                return body.decode(enc)
            except UnicodeDecodeError:
                continue
        return body.decode("utf-8", errors="replace")


def _parse_meta(html: str) -> dict[str, str]:
    out: dict[str, str] = {}
    for m in _META_RE.finditer(html):
        out[m.group(1).lower()] = m.group(2)
    for m in _META_RE_ALT.finditer(html):
        out.setdefault(m.group(2).lower(), m.group(1))
    return out


def clip(url: str, category: str | None = None,
         ua: str = "InteriorDesignScraper/0.1 (+personal mood board)") -> dict:
    """Fetch a URL and return a row ready for db.upsert()."""
    html = _fetch(url, ua)
    meta = _parse_meta(html)

    title = (meta.get("og:title") or meta.get("twitter:title")
             or _title_tag(html) or url)
    desc = (meta.get("og:description") or meta.get("twitter:description")
            or meta.get("description") or "")
    image = (meta.get("og:image") or meta.get("twitter:image")
             or meta.get("twitter:image:src") or "")
    site = meta.get("og:site_name") or urlparse(url).netloc
    author = meta.get("author") or meta.get("article:author") or site

    if not image:
        log.warning("No og:image found at %s — entry skipped", url)
        return {}

    cat = category or classify(f"{title} {desc} {url}")
    sid = re.sub(r"[^a-z0-9]+", "_", url.lower())[:160]

    return {
        "source": "clip",
        "source_id": sid,
        "category": cat,
        "query": "manual_clip",
        "title": title,
        "description": desc[:500],
        "photographer": author,
        "photographer_url": url,
        "source_url": url,
        "image_url": image,
        "local_path": "",
        "width": 0,
        "height": 0,
        "likes": 0,
        "downloads": 0,
        "license": f"Editorial — {site} (clipped for personal reference)",
        "license_url": url,
        "tags": "clip,manual",
    }


def _title_tag(html: str) -> str:
    m = re.search(r"<title>([^<]+)</title>", html, re.I)
    return m.group(1).strip() if m else ""
