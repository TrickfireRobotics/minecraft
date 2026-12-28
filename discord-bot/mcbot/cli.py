"""mcbot command line."""

from __future__ import annotations

import argparse
import logging
from pathlib import Path

from . import __version__, config, ledger
from .util import bold, die, dim, duration, ok, warn


def cmd_init(args: argparse.Namespace) -> None:
    path = config.find(args.config)
    if path.exists() and not args.force:
        die(f"{path} already exists, pass --force to overwrite")

    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(
        config.TEMPLATE.format(
            token_env=config.TOKEN_ENV,
            ledger=args.ledger,
            state=str(path.with_name("mcbot-state.json")),
        )
    )

    ok(f"wrote {path}")
    print(dim(f"  set discord.channel, then export {config.TOKEN_ENV} and run `mcbot run`"))


def cmd_check(args: argparse.Namespace) -> None:
    """Reads the export and prints what the widgets would say. No Discord, no token."""
    path = (
        Path(args.ledger).expanduser()
        if args.ledger
        else config.ledger_path(config.find(args.config))
    )

    try:
        data = ledger.read(path)
    except ledger.LedgerError as e:
        die(str(e))

    age = data.age_seconds()
    print(f"{bold('Export')} {path}")
    print(f"  written {age}s ago, {len(data.players)} players on record")
    print(f"  AFK after {data.afk_threshold_seconds // 60} minutes")

    if age > 180:
        warn(f"the export is {age}s old, the server is probably down")

    print()
    print(bold("Playtime"))
    for i, player in enumerate(data.top(args.top), start=1):
        print(f"  {i:>2}. {player.name:<20} {duration(player.active_seconds)}")

    print()
    print(bold("Online"))
    if not data.online:
        print("  nobody")
    for player in data.online:
        print(f"  {player.name:<20} {'AFK' if player.afk else 'playing'}")


def cmd_run(args: argparse.Namespace) -> None:
    from .bot import WidgetBot

    logging.basicConfig(
        level=logging.INFO,
        format="%(asctime)s %(levelname)-7s %(name)s  %(message)s",
        datefmt="%y-%m-%d %H:%M:%S",
    )

    cfg = config.load(config.find(args.config))
    WidgetBot(cfg).run(cfg.token, log_handler=None)


def main() -> None:
    parser = argparse.ArgumentParser(
        prog="mcbot",
        description="Playtime and online-player widgets for the Minecraft server's Discord",
    )
    parser.add_argument("-v", "--version", action="version", version=f"mcbot {__version__}")

    # --config belongs to the subcommands rather than to mcbot itself, so that
    # `mcbot check -c ...` works. Declaring it in both places looks friendlier
    # and is a trap: the subparser's own default overwrites whatever came
    # before the subcommand.
    common = argparse.ArgumentParser(add_help=False)
    common.add_argument("-c", "--config", help=f"path to {config.CONFIG_NAME}")

    sub = parser.add_subparsers(dest="command", required=True)

    init = sub.add_parser(
        "init", parents=[common], help=f"write a starter {config.CONFIG_NAME}"
    )
    init.add_argument("--force", action="store_true", help="overwrite an existing config")
    init.add_argument(
        "--ledger",
        default="/home/trickfire/minecraft/world/data/tfc_playtime.json",
        help="where the Minecraft server writes its playtime export",
    )
    init.set_defaults(func=cmd_init)

    check = sub.add_parser(
        "check", parents=[common], help="print what the widgets would say, without Discord"
    )
    check.add_argument("--ledger", help="read this export instead of the configured one")
    check.add_argument("--top", type=int, default=15, help="how many players to list")
    check.set_defaults(func=cmd_check)

    run = sub.add_parser("run", parents=[common], help="connect and keep both widgets up to date")
    run.set_defaults(func=cmd_run)

    args = parser.parse_args()
    args.func(args)
