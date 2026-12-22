# dye

Turns a Minecraft GUI texture into a dark-theme one without throwing away its
shading. Two algorithms, one colour engine.

## Install

From the repo root:

```sh
./pipx-install-tools.sh
```

That puts it on PATH as an editable install, so edits to the source are live
straight away without reinstalling.

## The two algorithms

### `dye tint` — move the whole texture onto the target

Every pixel moves. An **anchor** colour lands exactly on the target, everything
lighter stays lighter, everything darker stays darker, and coloured elements
keep their hue. A shaded yellow button comes out a shaded dark yellow, not a
flat blob.

```sh
dye tint dark-textures/create/textures/gui/widgets.png -o out
dye tint dark-textures -i                 # whole tree, in place
```

The anchor defaults to the texture's own background, found as the **lightest
colour that covers a real share of the image**. Not the most common one:
vanilla's slot grey often outnumbers the panel grey, and anchoring on the slot
leaves the panel lighter than your target, which is backwards. Override with
`--anchor #c6c6c6`, and check what it picked with `dye inspect`.

`--multiply` does the plain `source × target` version instead. It is what
"multiplied with #222431" literally means, and it is noticeably flatter, because
every pixel ends up inside the target's own range. It is there to compare
against.

### `dye swap` — replace only the vanilla greys

Only pixels matching the vanilla GUI palette change. Everything else is left
exactly as it was, so a mod's own branding colours survive untouched.

```sh
dye swap dark-textures -o out
dye swap dark-textures --tolerance 12     # also catch anti-aliased near matches
```

The replacements are **derived** from your target, not listed by hand. The same
lightness curve that puts `#c6c6c6` on the target is applied to every other
vanilla grey, so they shade consistently with each other instead of being
seventeen separate guesses. `dye palette` prints the whole table.

## The vanilla palette

Measured from every `assets/minecraft/textures/gui` png in the 1.21.1 client jar
(463 textures, 1.49M opaque pixels), not guessed:

| colour | share | role |
| --- | --- | --- |
| `#c6c6c6` | 22.86% | panel background |
| `#8b8b8b` | 21.63% | slot background, inset fill |
| `#ffffff` | 4.57% | top-left bevel highlight |
| `#373737` | 4.32% | slot inner shadow |
| `#000000` | 4.10% | borders, text shadow |
| `#212121` | 2.59% | dark fill, tooltip body |
| `#555555` | 2.00% | bottom-right bevel shadow |

Those seven are **62%** of every GUI pixel in the game, and the top two alone are
44%. Ten more minor greys bring it to 64%; see `dye/vanilla.py`.

`#000000` and `#020202` are left alone by default. They are outlines, not
shades, and recolouring them costs the artwork its definition. `--recolor-black`
if you disagree.

## Tuning

Everything happens in Oklab, so moving lightness keeps a colour looking like
itself. HSL would shift the hue and sRGB would muddy it.

| flag | default | what it does |
| --- | --- | --- |
| `--target` | `#222431` | the colour the anchor becomes |
| `--anchor` | auto | source colour that lands exactly on the target |
| `--shadow` | `0.7` | bend of the shadow curve, under 1 keeps dark shades apart |
| `--gain` | `1.0` | how far highlights rise above the target |
| `--floor` | `0.0` | lightness that black maps to |
| `--chroma` | `0.85` | how much of a colour's own saturation survives |
| `--falloff` | `1.0` | how fast colour fades as it darkens, 0 keeps it all |
| `--pivot` | `0.035` | chroma above which a pixel counts as coloured, not grey |
| `--smooth` | `0.0` | merge colours closer than this first, flattening vanilla's dither |

Three of these matter more than the rest.

**`--shadow`** exists because `#222431` is a dark target. There is not much room
underneath it, so a straight line would squash `#373737`, `#2c2c2c` and
`#212121` into the same near-black and lose the shading. `0.7` lifts the
mid-shadows and keeps those steps apart. `1.0` is the plain straight line.

**`--falloff`** stops dark colours going neon. A mid red dropped to a tenth of
its lightness while keeping its saturation reads as a glowing red, not as the
same button darkened. Results are also gamut-mapped by scaling chroma toward
grey rather than clipping channels, which is what otherwise turns a dark red
into pure `#370000`.

**`--smooth`** flattens dithering. Vanilla paints its buttons with a cloud of
shades a step or two apart, which you never see at full brightness. Darkening
spreads those steps out until the button looks like sandpaper, and `swap` makes
it worse by moving only the handful of shades that match the palette exactly and
leaving their neighbours behind. Merging the cloud into one colour first gives a
flat surface. Real shading steps sit far further apart and survive. `8` takes
vanilla's `button.png` from 33 colours down to 4.

## Seeing what it will do

```sh
dye preview <texture> --scale 6           # original | tint | swap
dye preview <texture> --sweep             # several settings side by side
dye inspect <texture>                     # size, colour count, chosen anchor
dye palette --target '#1b1b24'            # the swap table for any target
```

Previews render on a checkerboard so transparency is visible.

## Notes

- Alpha is never touched, and fully transparent pixels keep their RGB.
- Output goes to `dye-out/` mirroring the input tree. `-i` overwrites in place.
- `swap` leaving a texture unchanged means it contains no vanilla greys, which
  is common for mods with their own palette. Those are `tint` jobs.
