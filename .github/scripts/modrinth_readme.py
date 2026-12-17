#!/usr/bin/env python3

"""
Strip the GitHub-only parts out of README.md for Modrinth

What it does:
- Reads the repository README.md
- Removes sections wrapped in
  <!-- MODRINTH_REMOVE_START --> ... <!-- MODRINTH_REMOVE_END -->
- Drops the marker comments Modrinth has no use for
- Writes the cleaned result to public/README-modrinth.md

This allows keeping extra info in the main README while
publishing a trimmed version for Modrinth.
"""

from __future__ import annotations
import re
from pathlib import Path


content = Path("README.md").read_text(encoding="utf-8")

content = re.sub(
    r"<!--\s*MODRINTH_REMOVE_START\s*-->.*?<!--\s*MODRINTH_REMOVE_END\s*-->",
    "",
    content,
    flags=re.DOTALL,
)

content = re.sub(r"<!--\s*(GITHUB_TAGS|AZALEA_MODLIST)_(START|END)\s*-->\n?", "", content)
content = re.sub(r"\n{3,}", "\n\n", content).strip() + "\n"

output_path = Path("public/README-modrinth.md")
output_path.parent.mkdir(exist_ok=True)
output_path.write_text(content, encoding="utf-8")

print(f"[SUCCESS] Cleaned README saved to {output_path}")
