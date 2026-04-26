"""API clients for legitimate, license-friendly image providers.

Why these three:
  * Unsplash  — free license, requires API key, returns rich metadata
  * Pexels    — free license, requires API key, simple search
  * Pixabay   — free license, requires API key, large catalog

We do NOT scrape Pinterest, Houzz, Instagram, Google Images, etc. Their
ToS prohibit it and the imagery is generally copyrighted. If you want
content from those platforms, license it through their official APIs or
partner programs.
"""

from __future__ import annotations

import logging
import time
from dataclasses import dataclass
from typing import Iterable
from urllib.parse import urlencode
from urllib.request import Request, urlopen
from urllib.error import HTTPError, URLError
import json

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
