# tfc-panorama

A tiny client-only NeoForge mod that adds `/panorama`. It takes the six
cubemap shots the title screen needs from wherever you are standing and writes
them straight into `resourcepacks/<name>.zip`, ready to enable.

Shaders included. The capture goes through whatever pipeline the game is
actually using, so Iris and Complementary render the panorama exactly like they
render the world.

## Usage

```
/panorama                           # resourcepacks/panorama-<timestamp>.zip, 1024px, 8 frames a face
/panorama my-panorama               # name it yourself
/panorama my-panorama 2048          # face size, 16 - 4096, clamped to your GPU limit
/panorama my-panorama 2048 16       # frames rendered per face before the one that counts
```

The command answers in chat with a clickable link to the zip. Turn the pack on
in Options -> Resource Packs and back out to the title screen to see it.

Face 0 is whatever you are looking at, so point the camera where you want the
menu to start. Pitch is ignored, you always get a level horizon.

`frames` is there for shader packs. Anything temporal, TAA most of all, needs a
few frames of history before it looks right, and each face is a hard 90 degree
turn that throws that history away. The capture redraws the same view `frames`
times and keeps the last one. Eight is plenty for Complementary; crank it if
you see smearing, drop it to 1 with shaders off to make the capture six times
faster.

The game hangs while this runs. Six faces at eight frames each is 48 full
renders, shadow passes and all, which is a couple of seconds at 1024px and
rather more at 4096px.

## Before you shoot

- Set your graphics up the way you want it first, the capture uses your live
  settings. Render distance especially: the panorama is only as deep as the
  terrain the game has actually built.
- Loading gets waited on for you. `/panorama` holds off until the world goes
  quiet, a full second with no new chunks and nothing left in the section
  queue, and gives up waiting after 15 seconds and shoots anyway, saying so in
  chat. The chunk count is what makes that work under Sodium, which builds its
  own sections and leaves vanilla's queue empty. Distant Horizons LODs stream
  in on their own schedule though, so give those a moment before running it.
- Stand somewhere with nothing in your face. The camera sits at your eye
  position, so a wall one block away becomes a wall of pixels.
- Time of day, weather and biome are whatever they are right now. Clear noon
  usually reads best behind menu text.
- Shader packs with a strong vignette or depth of field will bake that into the
  panorama. That is usually fine, it is only a menu background, but it is worth
  a look before you ship it.

## Shipping one

The pack does not ship the zip. `panorama/tfc-panorama.zip` in the repo root is the
captured pack exactly as this command wrote it, and `../../build-panorama.sh` repacks it
into a resource-only mod jar at export time. A mod's assets are always on and need no
entry in `options.txt`, so swapping the panorama never touches the file that holds
everyone's keybinds, and a player who wants their own still beats it with a resource pack.

So: run `/panorama`, turn it on, look at it, and when you like one, copy that zip over
`panorama/tfc-panorama.zip` and commit it.

## Build

```sh
./gradlew build          # from this directory
../../build-mod.sh       # or from the repo root, also copies the jar into overrides
```

`build-mod.sh` drops `tfc-panorama.jar` into `overrides/client/mods/`, so commit
the source and the jar together, the same way the datapack jars work.

`./gradlew runClient` starts a dev client with just this mod if you want to
poke at it without the whole pack.

## How it works

Same six views vanilla's own (and unused) `grabPanoramixScreenshot` takes:
swing the player through four compass directions plus straight up and down,
render each with `setPanoramicMode(true)` for a 90 degree FOV and no hand, and
read the pixels back with `Screenshot.takeScreenshot`.

The one thing it does differently is where it renders. Vanilla points those
renders at a private `TextureTarget`, and under a shader pack that comes back
black: Iris's `FinalPassRenderer` binds `Minecraft.getMainRenderTarget()` by
hand and composites there, ignoring whatever framebuffer the caller had bound.
So the capture resizes the main render target to a square instead, the same way
`Minecraft.resizeDisplay` does on a window resize, renders into that, and puts
it back afterwards. Iris re-reads `mainRenderTarget.width/height` at the top of
every level render and resizes its own targets to match, so it follows along on
its own with no integration code and no dependency on Iris at all. Vanilla,
fabulous graphics and any other pipeline that composites into the main target
work for the same reason.

Capture has to happen on the render thread, so the command only queues a job
and a `ClientTickEvent.Post` handler runs it once the chunks are ready. PNG
encoding and zipping then move to `Util.ioPool()` so a 4096px shot does not
stall the game any longer than the rendering already did.

The zip gets `pack.mcmeta` with the current `pack_format`, the six faces under
`assets/minecraft/textures/gui/title/background/`, and a 128px `pack.png` cut
from face 0.
