#!/usr/bin/env python3
"""ZaquiBlock auto-updater: fetch public ad-host lists, merge, dedupe,
write blocklist.json + blocklist.sql for import into ad_block_hosts."""
import json, re, urllib.request

SOURCES = [
    "https://raw.githubusercontent.com/StevenBlack/hosts/master/hosts",
    "https://big.oisd.nl/domainswild",
]
HOST_RE = re.compile(r"^(?:0\.0\.0\.0|127\.0\.0\.1)\s+([a-z0-9.-]+\.[a-z]{2,})$", re.I)
DOMAIN_RE = re.compile(r"^\*?\.?([a-z0-9.-]+\.[a-z]{2,})$", re.I)

hosts = set()
for url in SOURCES:
    try:
        req = urllib.request.Request(url, headers={"User-Agent": "ZaquiBlock-Updater"})
        text = urllib.request.urlopen(req, timeout=60).read().decode("utf-8", "ignore")
    except Exception as e:
        print(f"SKIP {url}: {e}")
        continue
    before = len(hosts)
    for line in text.splitlines():
        line = line.strip().lower()
        if not line or line.startswith("#"):
            continue
        m = HOST_RE.match(line) or DOMAIN_RE.match(line)
        if m:
            h = m.group(1).strip(".")
            if h not in ("localhost", "broadcasthost"):
                hosts.add(h)
    print(f"{url}: +{len(hosts)-before} hosts")

hosts = sorted(hosts)
with open("blocklist.json", "w") as f:
    json.dump({"count": len(hosts), "hosts": hosts}, f)
with open("blocklist.sql", "w") as f:
    f.write("-- ZaquiBlock auto-update: import into ad_block_hosts\n")
    for i in range(0, len(hosts), 500):
        chunk = hosts[i:i+500]
        values = ",\n".join("('" + h.replace("'", "''") + "')" for h in chunk)
        f.write(f"INSERT IGNORE INTO ad_block_hosts (host) VALUES\n{values};\n")
print(f"TOTAL {len(hosts)} hosts -> blocklist.json + blocklist.sql")
