"""Which messages the widgets live in, remembered across restarts."""

from __future__ import annotations

import json
import os
from dataclasses import dataclass
from pathlib import Path


@dataclass
class State:
    path: Path
    playtime_message: int = 0
    online_message: int = 0

    @classmethod
    def load(cls, path: Path) -> State:
        try:
            raw = json.loads(path.read_text())
        except (FileNotFoundError, OSError, json.JSONDecodeError):
            return cls(path=path)

        return cls(
            path=path,
            playtime_message=int(raw.get("playtimeMessage", 0)),
            online_message=int(raw.get("onlineMessage", 0)),
        )

    def save(self) -> None:
        self.path.parent.mkdir(parents=True, exist_ok=True)
        temp = self.path.with_suffix(self.path.suffix + ".tmp")
        temp.write_text(
            json.dumps(
                {
                    "playtimeMessage": self.playtime_message,
                    "onlineMessage": self.online_message,
                },
                indent=2,
            )
            + "\n"
        )
        os.replace(temp, self.path)
