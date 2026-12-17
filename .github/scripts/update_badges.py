#!/usr/bin/env python3

"""
Rewrite the badge row in README.md from azalea.json

Replaces everything between:
    <!-- GITHUB_TAGS_START -->
    <!-- GITHUB_TAGS_END -->

The Modrinth badge is only added when MODRINTH_ID is set, so the row stays
honest until the pack actually has a Modrinth project.
"""

from __future__ import annotations
import json
import os
import re
import sys
from pathlib import Path


# name, homepage, badge colour, simple-icons slug (empty when there is none)
LOADERS = {
    "neoforge": ("NeoForge", "https://neoforged.net/", "f16436", ""),
    "forge": ("Forge", "https://files.minecraftforge.net/", "1f2b47", ""),
    "fabric": ("Fabric", "https://fabricmc.net/", "blueviolet", "fabric"),
    "quilt": ("Quilt", "https://quiltmc.org/", "9722ee", ""),
}

START = "<!-- GITHUB_TAGS_START -->"
END = "<!-- GITHUB_TAGS_END -->"

readme_path = Path("README.md")
config = json.loads(Path("azalea.json").read_text())

text = readme_path.read_text()

if START not in text or END not in text:
    print("[INFO] Badge markers not found, skipping")
    sys.exit(0)

loader = config.get("loader", "")
loader_version = config.get("loader_version", "")
mc = config.get("minecraft_version", "")

loader_name, loader_url, loader_color, loader_logo = LOADERS.get(
    loader, (loader.title(), "", "informational", "")
)
loader_logo_query = f"?logo={loader_logo}&logoColor=white" if loader_logo else ""

repo = os.getenv("GITHUB_REPOSITORY", "")
modrinth_id = os.getenv("MODRINTH_ID", "")

badges = [
    f"[![{loader_name}](https://img.shields.io/badge/{loader_name}-{loader_version}-{loader_color}{loader_logo_query})]({loader_url})",
    f"[![Minecraft](https://img.shields.io/badge/Minecraft-{mc}-green?logo=minecraft)]"
    f"(https://www.minecraft.net/en-us/article/minecraft-java-edition-{mc.replace('.', '-')})",
]

if modrinth_id:
    badges.append(
        "[![Modrinth](https://img.shields.io/badge/Modrinth-Published-5da545?logo=modrinth&logoColor=white)]"
        f"(https://modrinth.com/modpack/{modrinth_id})"
    )

if repo:
    badges.append(
        "[![GitHub](https://img.shields.io/badge/GitHub-Repository-181717?logo=github&logoColor=white)]"
        f"(https://github.com/{repo})"
    )

block = f"{START}\n\n{' '.join(badges)}\n\n{END}"

text = re.sub(
    re.escape(START) + r".*?" + re.escape(END),
    lambda _: block,
    text,
    flags=re.DOTALL,
)

readme_path.write_text(text)
print("[SUCCESS] README badges updated")
