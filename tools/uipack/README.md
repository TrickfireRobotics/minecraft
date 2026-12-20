# uipack

Pulls the GUI textures out of the mod jars this pack ships, lays them out in
`dark-textures/` for you to redraw by hand, and zips the finished ones into a
resourcepack.

It does not touch your art. `pull` only ever adds files it has never seen, and
it never deletes anything, so you can rerun it after every mod update.

## Install

From the repo root:

```sh
./pipx-install-tools.sh
```

That puts it on PATH as an editable install, so edits to the source are live
straight away without reinstalling.

## Workflow

```sh
uipack pull      # mod jars + vanilla -> dark-textures/
# redraw whatever you like, in place
uipack build     # the redrawn ones -> build/resourcepacks/*.zip
```

`azalea export` runs `uipack build` for you and drops the zip into the pack, so
`build/` stays out of git. See `export` in `azalea.json`. That hook calls
`uipack` from PATH, so run `./pipx-install-tools.sh` before exporting or the
export will stop with a command-not-found.

## Layout

```
dark-textures/<namespace>/textures/gui/...png
dark-textures/<namespace>/textures/gui/...png.mcmeta
```

One directory per mod namespace, the rest of the path exactly as the game looks
for it. `minecraft/` is vanilla's own GUIs.

## What build ships

Only textures you have actually changed. A file still byte-identical to the
mod's original would just override it with a copy of itself, so those are left
out and the zip stays honest about what is done. `--all` overrides that.

`.png.mcmeta` sidecars travel with their texture. Nine-slice sprites render
stretched without them.

## Commands

| Command            | What it does                                             |
| ------------------ | -------------------------------------------------------- |
| `init`             | Write `uipack.toml`                                      |
| `pull [mod...]`    | Add any texture not already in `dark-textures/`          |
| `build`            | Zip the redrawn textures                                 |
| `status`           | Redrawn vs untouched, `--per-mod` for a breakdown        |
| `list [mod...]`    | Every texture, `*` marks redrawn, `--todo` hides those   |
| `stale`            | Redrawn textures whose mod changed underneath them       |
| `sheet [mod...]`   | Contact sheet per mod into `uipack/sheets/`              |

`pull --refresh` additionally updates originals you have *not* redrawn to the
current jar. Without it, nothing on disk is ever written over.

## Notes

- Jars come from `mods/*.json` and are checked against the sha512 recorded
  there. The vanilla client jar is fetched from Mojang. Both cache in
  `.uipack/jars/`, which is gitignored.
- `uipack/uipack.lock.json` records what each texture looked like in its jar.
  That is how `status` tells redrawn from untouched and how `stale` works, so
  commit it alongside `dark-textures/`.
- Drop a `uipack/pack.png` in and it ships as the pack icon.
