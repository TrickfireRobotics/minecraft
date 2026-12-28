"""Terminal output and time formatting."""

from __future__ import annotations

import sys

BOLD = "\033[1m"
DIM = "\033[2m"
GREEN = "\033[32m"
YELLOW = "\033[33m"
RED = "\033[31m"
RESET = "\033[0m"


def bold(text: str) -> str:
    return f"{BOLD}{text}{RESET}"


def dim(text: str) -> str:
    return f"{DIM}{text}{RESET}"


def ok(text: str) -> None:
    print(f"{GREEN}✓{RESET} {text}")


def warn(text: str) -> None:
    print(f"{YELLOW}!{RESET} {text}", file=sys.stderr)


def die(text: str) -> None:
    print(f"{RED}✗{RESET} {text}", file=sys.stderr)
    raise SystemExit(1)


def duration(seconds: int) -> str:
    """Playtime in hours, never rolled up into days: 71h 18m, 47m."""
    hours, rest = divmod(max(seconds, 0), 3600)
    minutes = rest // 60

    if hours:
        return f"{hours}h {minutes:02d}m"
    return f"{minutes}m"
