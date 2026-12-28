"""The client. Two messages in one channel, rewritten on a timer."""

from __future__ import annotations

import logging

import discord
from discord.ext import tasks

from . import widgets
from .config import Config
from .ledger import Ledger, LedgerError, read
from .state import State

log = logging.getLogger("mcbot")


class WidgetBot(discord.Client):
    def __init__(self, config: Config) -> None:
        # Nothing here reads messages or members, so the bot asks for neither.
        super().__init__(intents=discord.Intents.none())
        self.config = config
        self.state = State.load(config.state)
        self._channel: discord.abc.Messageable | None = None

    async def setup_hook(self) -> None:
        self.refresh.change_interval(seconds=self.config.interval)
        self.refresh.start()

    async def on_ready(self) -> None:
        log.info("connected as %s", self.user)

    @tasks.loop(seconds=60)
    async def refresh(self) -> None:
        try:
            playtime_embed, online_embed = self._render()
            channel = await self._resolve_channel()

            self.state.playtime_message = await self._put(
                channel, self.state.playtime_message, playtime_embed
            )
            self.state.online_message = await self._put(
                channel, self.state.online_message, online_embed
            )
            self.state.save()
        except discord.HTTPException as e:
            # A rate limit or a blip. The next tick tries again.
            log.warning("discord rejected an update: %s", e)
        except Exception:
            log.exception("widget update failed")

    @refresh.before_loop
    async def _wait(self) -> None:
        await self.wait_until_ready()

    def _render(self) -> tuple[discord.Embed, discord.Embed]:
        try:
            ledger: Ledger = read(self.config.ledger)
        except LedgerError as e:
            log.warning("%s", e)
            notice = widgets.unavailable(str(e))
            return notice, notice

        if ledger.age_seconds() > self.config.stale_after_seconds:
            # The totals are still worth showing, the online list is not.
            return widgets.playtime(ledger, self.config.top), widgets.stale(ledger)

        return widgets.playtime(ledger, self.config.top), widgets.online(ledger)

    async def _resolve_channel(self) -> discord.abc.Messageable:
        if self._channel is None:
            channel = await self.fetch_channel(self.config.channel)
            if not isinstance(channel, discord.abc.Messageable):
                raise RuntimeError(f"channel {self.config.channel} cannot hold messages")
            self._channel = channel
        return self._channel

    async def _put(
        self, channel: discord.abc.Messageable, message_id: int, embed: discord.Embed
    ) -> int:
        """Edits the widget, or posts it again if it is gone. Returns its id."""
        if message_id:
            try:
                message = await channel.fetch_message(message_id)
                await message.edit(embed=embed)
                return message_id
            except discord.NotFound:
                log.info("message %s is gone, posting a new one", message_id)

        sent = await channel.send(embed=embed)
        log.info("posted widget as message %s", sent.id)
        return sent.id
