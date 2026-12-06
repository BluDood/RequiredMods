"""Bumps gradle.properties to the newest stable Minecraft release that Fabric API supports."""
import json
import os
import re
import urllib.parse
import urllib.request
from pathlib import Path

PROPERTIES = Path("gradle.properties")


def get(url):
    request = urllib.request.Request(url, headers={"User-Agent": "BluDood/RequiredMods update check"})
    with urllib.request.urlopen(request) as response:
        return json.load(response)


def output(**values):
    with open(os.environ.get("GITHUB_OUTPUT", os.devnull), "a") as file:
        for key, value in values.items():
            file.write(f"{key}={value}\n")


text = PROPERTIES.read_text()
current = re.search(r"^minecraft_version=(.+)$", text, re.M).group(1)

releases = [v["version"] for v in get("https://meta.fabricmc.net/v2/versions/game") if v["stable"]]
latest = releases[0]
if latest == current or current not in releases or releases.index(current) < releases.index(latest):
    print(f"Already on the newest Minecraft release ({current})")
    output(updated="false")
    raise SystemExit

query = urllib.parse.urlencode({"game_versions": json.dumps([latest]), "loaders": json.dumps(["fabric"])})
fabric_api = get(f"https://api.modrinth.com/v2/project/fabric-api/version?{query}")
if not fabric_api:
    print(f"Minecraft {latest} is out, but Fabric API doesn't support it yet")
    output(updated="false")
    raise SystemExit

loader = next(v["version"] for v in get("https://meta.fabricmc.net/v2/versions/loader") if v["stable"])
values = {"minecraft_version": latest, "loader_version": loader, "fabric_version": fabric_api[0]["version_number"]}
for key, value in values.items():
    text = re.sub(rf"^{key}=.*$", f"{key}={value}", text, flags=re.M)
PROPERTIES.write_text(text)

print(f"Updated from {current} to {latest}: {values}")
output(updated="true", minecraft=latest)
