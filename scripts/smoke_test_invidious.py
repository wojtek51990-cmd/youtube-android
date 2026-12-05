#!/usr/bin/env python3
"""Non-blocking network probe for public Invidious search APIs."""
import json
import urllib.parse
import urllib.request

INSTANCES = [
    "https://inv.nadeko.net",
    "https://invidious.nerdvpn.de",
    "https://yt.chocolatemoo53.com",
    "https://invidious.tiekoetter.com",
]

query = urllib.parse.urlencode({"q": "muzyka", "type": "video", "region": "PL", "hl": "pl"})
working = 0

for base in INSTANCES:
    url = base + "/api/v1/search?" + query
    request = urllib.request.Request(
        url,
        headers={
            "Accept": "application/json",
            "User-Agent": "YouTubeLegacy-CI-smoke-test/0.1",
        },
    )
    try:
        with urllib.request.urlopen(request, timeout=10) as response:
            payload = json.loads(response.read().decode("utf-8"))
            if response.status == 200 and isinstance(payload, list):
                print("OK  ", base, "- search endpoint returned JSON list (", len(payload), "items )")
                working += 1
            else:
                print("WARN", base, "- unexpected response shape")
    except Exception as exc:
        print("WARN", base, "-", str(exc))

if working == 0:
    print("::warning::No public Invidious API instance answered the search probe. Build and unit tests remain valid; playback availability is currently unverified.")
else:
    print("Public API instances responding:", working)
