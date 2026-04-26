#!/usr/bin/env bash
# Clip every URL listed in seeds/clip_urls.txt into the database.
# Lines starting with '#' are skipped.
# Optional second whitespace-separated field forces a category.

set -u
cd "$(dirname "$0")/.."

while IFS= read -r line || [[ -n "$line" ]]; do
  [[ -z "${line// }" ]] && continue
  [[ "$line" =~ ^# ]] && continue
  url=$(echo "$line" | awk '{print $1}')
  category=$(echo "$line" | awk '{print $2}')
  if [[ -n "$category" ]]; then
    python3 -m scraper.cli clip "$url" --category "$category"
  else
    python3 -m scraper.cli clip "$url"
  fi
  sleep 1
done < seeds/clip_urls.txt
