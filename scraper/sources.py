"""API clients for image providers.

Stock libraries (good catalogs, license-friendly):
  * Unsplash      — free license
  * Pexels        — free license
  * Pixabay       — free license

Comprehensive web image search (official APIs, broader/Indian content):
  * Google CSE    — Google Custom Search image results, official JSON
                    API. Pair with a Custom Search Engine scoped to
                    Indian design publications for very high-quality
                    returns.
  * Flickr        — official API, restricted to CC-licensed photos by
                    default; large pool of Indian residential + travel
                    photography.

Pinterest is covered via public board RSS feeds (see scraper/feeds.py).
"""

from __future__ import annotations

import json
import logging
import re
import time
from dataclasses import dataclass
from typing import Iterable
from urllib.error import HTTPError, URLError
from urllib.parse import urlencode
from urllib.request import Request, urlopen

log = logging.getLogger(__name__)


@dataclass
class ImageRecord:
    source: str
    source_id: str
    title: str
    description: str
    photographer: str
    photographer_url: str
    source_url: str
    image_url: str
    width: int
    height: int
    likes: int
    downloads: int
    license: str
    license_url: str
    tags: str


def _get_json(url: str, headers: dict | None = None, retries: int = 3) -> dict:
    last_err: Exception | None = None
    for attempt in range(retries):
        try:
            req = Request(url, headers=headers or {})
            with urlopen(req, timeout=30) as resp:
                return json.loads(resp.read().decode("utf-8"))
        except HTTPError as e:
            if e.code == 429:  # rate limit
                wait = 2 ** attempt
                log.warning("Rate limited, sleeping %ss", wait)
                time.sleep(wait)
                last_err = e
                continue
            raise
        except URLError as e:
            last_err = e
            time.sleep(2 ** attempt)
    raise RuntimeError(f"Failed after {retries} retries: {last_err}")


class UnsplashClient:
    BASE = "https://api.unsplash.com"
    LICENSE = "Unsplash License"
    LICENSE_URL = "https://unsplash.com/license"

    def __init__(self, access_key: str):
        self.key = access_key

    def search(self, query: str, per_page: int = 30, page: int = 1) -> Iterable[ImageRecord]:
        params = {
            "query": query,
            "per_page": min(per_page, 30),
            "page": page,
            "orientation": "landscape",
            "content_filter": "high",
        }
        url = f"{self.BASE}/search/photos?{urlencode(params)}"
        data = _get_json(url, headers={"Authorization": f"Client-ID {self.key}"})
        for p in data.get("results", []):
            yield ImageRecord(
                source="unsplash",
                source_id=p["id"],
                title=(p.get("description") or p.get("alt_description") or "").strip(),
                description=p.get("alt_description") or "",
                photographer=p.get("user", {}).get("name", ""),
                photographer_url=p.get("user", {}).get("links", {}).get("html", ""),
                source_url=p.get("links", {}).get("html", ""),
                image_url=p.get("urls", {}).get("regular", ""),
                width=p.get("width", 0),
                height=p.get("height", 0),
                likes=p.get("likes", 0),
                downloads=0,
                license=self.LICENSE,
                license_url=self.LICENSE_URL,
                tags=",".join(t.get("title", "") for t in p.get("tags", [])),
            )


class PexelsClient:
    BASE = "https://api.pexels.com/v1"
    LICENSE = "Pexels License"
    LICENSE_URL = "https://www.pexels.com/license/"

    def __init__(self, api_key: str):
        self.key = api_key

    def search(self, query: str, per_page: int = 30, page: int = 1) -> Iterable[ImageRecord]:
        params = {"query": query, "per_page": min(per_page, 80), "page": page}
        url = f"{self.BASE}/search?{urlencode(params)}"
        data = _get_json(url, headers={"Authorization": self.key})
        for p in data.get("photos", []):
            yield ImageRecord(
                source="pexels",
                source_id=str(p["id"]),
                title=p.get("alt", ""),
                description=p.get("alt", ""),
                photographer=p.get("photographer", ""),
                photographer_url=p.get("photographer_url", ""),
                source_url=p.get("url", ""),
                image_url=p.get("src", {}).get("large", ""),
                width=p.get("width", 0),
                height=p.get("height", 0),
                likes=0,
                downloads=0,
                license=self.LICENSE,
                license_url=self.LICENSE_URL,
                tags="",
            )


class WikimediaCommonsClient:
    """Wikimedia Commons API — fully free, no key required.

    Uses the standard MediaWiki action API: a search call followed by an
    imageinfo lookup to resolve original URLs and licensing metadata.
    Good for Indian residential, traditional and travel photography.
    """

    BASE = "https://commons.wikimedia.org/w/api.php"
    LICENSE = "Wikimedia Commons — see source page for variant"
    LICENSE_URL = "https://commons.wikimedia.org/wiki/Commons:Reusing_content_outside_Wikimedia"

    def search(self, query: str, per_page: int = 30, page: int = 1) -> Iterable[ImageRecord]:
        offset = (page - 1) * per_page
        # Step 1: file search
        s_params = {
            "action": "query",
            "format": "json",
            "list": "search",
            "srsearch": f"{query} filemime:image/jpeg",
            "srnamespace": 6,  # File:
            "srlimit": min(per_page, 50),
            "sroffset": offset,
        }
        data = _get_json(f"{self.BASE}?{urlencode(s_params)}",
                         headers={"User-Agent": "InteriorDesignScraper/0.1"})
        titles = [r["title"] for r in data.get("query", {}).get("search", [])]
        if not titles:
            return

        # Step 2: imageinfo for each batch
        i_params = {
            "action": "query",
            "format": "json",
            "prop": "imageinfo",
            "iiprop": "url|size|extmetadata|user",
            "titles": "|".join(titles),
        }
        info = _get_json(f"{self.BASE}?{urlencode(i_params)}",
                         headers={"User-Agent": "InteriorDesignScraper/0.1"})
        for page in (info.get("query", {}).get("pages") or {}).values():
            ii = (page.get("imageinfo") or [None])[0]
            if not ii:
                continue
            meta = ii.get("extmetadata", {}) or {}
            license_short = (meta.get("LicenseShortName", {}) or {}).get("value", "") or self.LICENSE
            artist = (meta.get("Artist", {}) or {}).get("value", "") or ii.get("user", "")
            artist = re.sub(r"<[^>]+>", "", artist).strip() if isinstance(artist, str) else ""
            yield ImageRecord(
                source="wikimedia",
                source_id=str(page.get("pageid", "")),
                title=page.get("title", "").replace("File:", ""),
                description=(meta.get("ImageDescription", {}) or {}).get("value", "")[:500],
                photographer=artist,
                photographer_url=ii.get("descriptionurl", ""),
                source_url=ii.get("descriptionurl", ""),
                image_url=ii.get("url", ""),
                width=ii.get("width", 0),
                height=ii.get("height", 0),
                likes=0,
                downloads=0,
                license=license_short,
                license_url=ii.get("descriptionurl", "") or self.LICENSE_URL,
                tags="",
            )


class OpenverseClient:
    """Openverse API — aggregates CC-licensed images from Flickr,
    Wikimedia, Smithsonian, museums, etc. Free, no key required for
    modest volume; an optional bearer token can be added for higher
    rate limits.
    """

    BASE = "https://api.openverse.org/v1/images/"
    LICENSE = "Creative Commons (Openverse) — see source page for variant"
    LICENSE_URL = "https://openverse.org/about/"

    def __init__(self, token: str | None = None):
        self.token = token

    def search(self, query: str, per_page: int = 20, page: int = 1) -> Iterable[ImageRecord]:
        params = {
            "q": query,
            "page_size": min(per_page, 20),
            "page": page,
            "license_type": "all-cc",
            "mature": "false",
        }
        headers = {"User-Agent": "InteriorDesignScraper/0.1"}
        if self.token:
            headers["Authorization"] = f"Bearer {self.token}"
        url = f"{self.BASE}?{urlencode(params)}"
        data = _get_json(url, headers=headers)
        for p in data.get("results", []):
            yield ImageRecord(
                source="openverse",
                source_id=str(p.get("id", "")),
                title=p.get("title", ""),
                description=p.get("title", ""),
                photographer=p.get("creator", "") or p.get("source", ""),
                photographer_url=p.get("creator_url", "") or p.get("foreign_landing_url", ""),
                source_url=p.get("foreign_landing_url", ""),
                image_url=p.get("url", ""),
                width=p.get("width", 0) or 0,
                height=p.get("height", 0) or 0,
                likes=0,
                downloads=0,
                license=f"{p.get('license', '')} {p.get('license_version', '')}".strip()
                        or self.LICENSE,
                license_url=p.get("license_url", "") or self.LICENSE_URL,
                tags=",".join(t.get("name", "") for t in (p.get("tags") or [])),
            )


class GoogleCSEClient:
    """Google Custom Search JSON API — image results.

    Setup:
      1. Create a Programmable Search Engine at
         https://programmablesearchengine.google.com/  (search the entire
         web, or restrict to Indian design domains for higher quality).
      2. Enable Custom Search JSON API in Google Cloud and create an API
         key: https://developers.google.com/custom-search/v1/overview
      3. Set GOOGLE_CSE_API_KEY and GOOGLE_CSE_ENGINE_ID in .env.

    Free tier: 100 queries/day. Each call returns up to 10 image results,
    so per_page is capped at 10.
    """

    BASE = "https://www.googleapis.com/customsearch/v1"
    LICENSE = "Varies — see source page (Google Custom Search image result)"
    LICENSE_URL = "https://policies.google.com/terms"

    def __init__(self, api_key: str, engine_id: str):
        self.key = api_key
        self.cx = engine_id

    def search(self, query: str, per_page: int = 10, page: int = 1) -> Iterable[ImageRecord]:
        per_page = min(per_page, 10)
        start = (page - 1) * per_page + 1
        params = {
            "key": self.key,
            "cx": self.cx,
            "q": query,
            "searchType": "image",
            "num": per_page,
            "start": start,
            "safe": "active",
            "imgSize": "large",
        }
        url = f"{self.BASE}?{urlencode(params)}"
        data = _get_json(url)
        for p in data.get("items", []):
            img = p.get("image", {}) or {}
            yield ImageRecord(
                source="google_cse",
                source_id=p.get("link", "")[:200] or p.get("title", "")[:200],
                title=p.get("title", ""),
                description=p.get("snippet", ""),
                photographer=p.get("displayLink", ""),
                photographer_url=img.get("contextLink", ""),
                source_url=img.get("contextLink", "") or p.get("link", ""),
                image_url=p.get("link", ""),
                width=img.get("width", 0),
                height=img.get("height", 0),
                likes=0,
                downloads=0,
                license=self.LICENSE,
                license_url=img.get("contextLink", "") or self.LICENSE_URL,
                tags="",
            )


class FlickrClient:
    """Flickr API — Creative Commons photo search.

    Setup: get a free API key at https://www.flickr.com/services/apps/create/
    Set FLICKR_API_KEY in .env.

    By default we ask only for CC-licensed photos (license IDs 4,5,6,9,10
    = CC BY, CC BY-SA, CC BY-ND, CC0, Public Domain), so attribution is
    straightforward.
    """

    BASE = "https://api.flickr.com/services/rest/"
    # 1=All Rights Reserved, skipped. 4=CC BY, 5=CC BY-SA, 6=CC BY-ND,
    # 7=No known restrictions, 9=CC0, 10=Public Domain.
    CC_LICENSES = "4,5,6,7,9,10"
    LICENSE = "Creative Commons (Flickr) — see source page for variant"
    LICENSE_URL = "https://www.flickr.com/creativecommons/"

    def __init__(self, api_key: str):
        self.key = api_key

    def search(self, query: str, per_page: int = 50, page: int = 1) -> Iterable[ImageRecord]:
        params = {
            "method": "flickr.photos.search",
            "api_key": self.key,
            "text": query,
            "license": self.CC_LICENSES,
            "content_type": "1",  # photos only
            "media": "photos",
            "safe_search": "1",
            "sort": "relevance",
            "extras": "owner_name,url_l,url_o,description,tags,license,views",
            "per_page": min(per_page, 100),
            "page": page,
            "format": "json",
            "nojsoncallback": "1",
        }
        url = f"{self.BASE}?{urlencode(params)}"
        data = _get_json(url)
        for p in data.get("photos", {}).get("photo", []):
            img_url = p.get("url_l") or p.get("url_o") or ""
            if not img_url:
                continue
            owner = p.get("owner", "")
            photo_id = p.get("id", "")
            yield ImageRecord(
                source="flickr",
                source_id=str(photo_id),
                title=p.get("title", ""),
                description=(p.get("description", {}) or {}).get("_content", "") or "",
                photographer=p.get("ownername", ""),
                photographer_url=f"https://www.flickr.com/people/{owner}/",
                source_url=f"https://www.flickr.com/photos/{owner}/{photo_id}/",
                image_url=img_url,
                width=int(p.get("width_l") or p.get("width_o") or 0),
                height=int(p.get("height_l") or p.get("height_o") or 0),
                likes=int(p.get("views") or 0),
                downloads=0,
                license=self.LICENSE,
                license_url=self.LICENSE_URL,
                tags=p.get("tags", ""),
            )


class PixabayClient:
    BASE = "https://pixabay.com/api/"
    LICENSE = "Pixabay Content License"
    LICENSE_URL = "https://pixabay.com/service/license-summary/"

    def __init__(self, api_key: str):
        self.key = api_key

    def search(self, query: str, per_page: int = 50, page: int = 1) -> Iterable[ImageRecord]:
        params = {
            "key": self.key,
            "q": query,
            "image_type": "photo",
            "category": "buildings",
            "safesearch": "true",
            "per_page": min(per_page, 200),
            "page": page,
        }
        url = f"{self.BASE}?{urlencode(params)}"
        data = _get_json(url)
        for p in data.get("hits", []):
            yield ImageRecord(
                source="pixabay",
                source_id=str(p["id"]),
                title=p.get("tags", ""),
                description=p.get("tags", ""),
                photographer=p.get("user", ""),
                photographer_url=f"https://pixabay.com/users/{p.get('user', '')}-{p.get('user_id', '')}/",
                source_url=p.get("pageURL", ""),
                image_url=p.get("largeImageURL") or p.get("webformatURL", ""),
                width=p.get("imageWidth", 0),
                height=p.get("imageHeight", 0),
                likes=p.get("likes", 0),
                downloads=p.get("downloads", 0),
                license=self.LICENSE,
                license_url=self.LICENSE_URL,
                tags=p.get("tags", ""),
            )
