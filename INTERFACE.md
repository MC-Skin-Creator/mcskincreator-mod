# Interface

The mod brings the [MC Skin Creator](https://mcskincreator.app/) editor into the game.
What it takes from the site is both the **arrangement** — three zones, every category in
reach, the stack listed in the order it is composed in, the gestures — and the
**paint**: four materials, one accent colour, a black outline on everything.

What it takes from Minecraft is what Minecraft is right about: its font, its GUI scale,
its widget mechanics, and the player model in the scene.

Drawing the editor with the game's own interface sprites instead was tried, and is the
one thing in here that was reverted rather than refined. A nine-sliced pop-up plate is
built for a dialogue box; stretched down a full-height column it is a broad light frame
around a dark well. The tab sprite has no bottom edge, because it is drawn to sit on
whatever it opens. And with every control the same grey there was nothing on the screen
to tell a chosen thing from an unchosen one. The site's own look is already a Minecraft
look — it is where these materials come from — and it is built for a workbench.

## Looking at it

**This screen can be rendered without the game**, and that is the single most useful
thing in this file. `./gradlew :1.21.11:test` writes `build/ui-preview/` — the whole
editor at the sizes the game gives it, magnified to the size a player sees, at every size
a player can ask for by hand, inside a world and with each of its menus open, plus
a sheet of every sprite it is made of at every height it is used at, and in `windows/`
every window open over it.

Nothing about it is a mock-up. The panels, the widgets and the arithmetic are the real
ones; the font is read out of the Minecraft jar, with advances computed the way
`BitmapProvider` computes them, so a label is exactly as wide as the game will draw
it; the sprites are the game's, nine-sliced from their own metadata. Only what needs a
running client is stood in for — the player figure, the thumbnail sheets, the mark.

That is what [`Canvas`](src/main/java/fr/clixmods/mcsc/mod/ui/Canvas.java) is an
interface for, and what [`EditorChrome`](src/main/java/fr/clixmods/mcsc/mod/ui/EditorChrome.java)
is separate from the screen for. Keep it that way: a panel that reaches for
`Minecraft.getInstance()` takes the whole screen out of the preview with it, and a
screen nobody can see is a screen nobody checks. The three mistakes that did the most
visible damage to this interface — content drawn under its own panel's frame, a strip
of tabs with nothing to stand on, settings that wanted more room than the column had —
were all found by looking at a picture, and none of them had been found by reading the
code.

`EditorGeometryTest` is the other half of it: it lays the editor out at every width
from 200 to 1500 and asserts that nothing lands outside the screen, outside its own
panel, on top of a neighbour or with no size at all — and that no setting of the scene, no
category and no size menu has gone missing for want of room.

## The four materials

Every surface is one of four, and there is no fifth. An element that fits none of them
is an element that was designed wrong, so
[`Surface`](src/main/java/fr/clixmods/mcsc/mod/style/Surface.java) offers no escape
hatch for one.

| Material | Used for | Fill | Bevel |
|---|---|---|---|
| Stone panel | columns, windows, notifications, dropdowns | `#2e2e34` + grain | light top-left |
| Slot | thumbnails, layer rows, the open category, rails | `#1b1b20` | inverted — carved in |
| Button | every action | `#63636b` | light top-left |
| Dark surface | the header strip, tool strips | `#26262b` / `#18181c` / `#101014` | none |

Green `#3c8527` is the active state and the primary action. Red `#a03b31` is failure
and destruction. Gold `#fcfc54` is hover ink, on every material.

Every one of those values is a custom property in the site's own stylesheet, transcribed
into [`Palette`](src/main/java/fr/clixmods/mcsc/mod/style/Palette.java) and derived from
nothing. Nothing else in the source tree names a colour.

The one fill that is not the interface's is a colour of the skin's: a layer's swatch
(`widget/ColorSwatch`), and the square and the strip one is chosen from
(`widget/ColorField`, `widget/HueStrip`). They name no colour either, and stand inside an
ordinary slot.

### Drawing rules

- Nothing is rounded, nothing is a gradient, nothing animates. `Canvas.gradient` is there
  for the square a colour is chosen from, which shows shades and is not a material.
- One pure black outline, 2 px, on every framed element.
- The bevel is drawn **inside** that outline, over 2 px, never on the border.
- Pressing inverts the bevel and drops the content one pixel. That is the whole of the
  press feedback.
- The grain is one 64 px greyscale tile, generated from seeded noise and multiplied by
  the fill, so every material speckles without a second asset and without ever going
  out of step with the palette.
- State never travels by border. The border is black; colour goes in the fill, the
  bevel, or a band down the left flank.

## What the game still supplies

The font, the GUI scale, the player model, and the mechanics of focus and input. Not a
surface.

Where the game has an idiom worth borrowing, it is borrowed — as an idea rather than
as a picture:

- **the mark** is `assets/mcskincreator/icon.png`, the icon the mod already ships and
  the game's mod list already shows — there is one MC Skin Creator logo, and a second
  one drawn for this screen would drift from it;
- **an element's provenance** is on the right mouse button, where the game puts a
  second action, rather than behind a badge that only appears on hover;
- **a layer's visibility** is a tick box, because that is what it is: a slot with a
  green core, since at the size a layer row can spare a drawn tick is four pixels of
  noise and the colour is legible across the column;
- **a caret** — the triangle on a dropdown — is drawn from the palette, because the
  game's only arrow is a page-turn arrow, 23 by 13 pixels of near-white that swamps a
  control this size and says "next" rather than "more";
- **a notification's outcome** is a coloured band down its flank. This is the one
  colour of the mod's own left in the interface, and it exists because the game has
  nothing that says "this worked" in a panel.



## Scale

**The editor takes its own GUI scale.** It is a workbench, not a menu: three columns,
a grid of thumbnails, a stack of layers and four settings at once, and at the scale
most people play at it would get 640 by 360 pixels to do that in. The game's font is 8
of those — a ninth of the height of a layer row — so everything around it has to be
big too, and the result reads as an interface designed for a phone.

[`EditorScale`](src/main/java/fr/clixmods/mcsc/mod/ui/EditorScale.java) takes the
**largest** scale that still leaves the editor **800 by 480** of its own pixels, and never
less than 2: below it a letter is eight screen pixels tall and nobody reads it. That is 2
from 720p to 1080p, 3 at 1440p, 4 at 4K. The player's own scale is given back the moment
the screen closes. It is their setting, so it is restored in `removed()`, which the game
calls however the screen ends, and re-applied on every layout, because a window resize
makes the game recompute it from the options.

**The player has the last word.** *Size* in the top bar offers automatic and every scale
the window holds, Ctrl with plus, minus and zero does the same, and the choice is kept in
`config/mcskincreator/interface.json` (`InterfaceSettings`). A choice too large for the
window of the day is capped, not forgotten. The menu's tooltip does not mention the keys:
which key prints a minus depends on the keyboard, and the menu does not.

**The small text is a number of screen pixels, not a fraction.** The font is a bitmap, so a
letter is only sharp when each of its pixels covers a whole number of the screen's.
[`SmallText`](src/main/java/fr/clixmods/mcsc/mod/style/SmallText.java) gives it about seven
tenths of the full size, rounded to whole screen pixels, and never under two — so at a
scale of 2 it is the full size, at 3 it is two thirds, at 4 three quarters. It used to be
half the font everywhere, which is one screen pixel at a scale of 2: every name, category
and setting was written at a size nobody could read, and only even scales kept it sharp. A
layout never assumes the small text is small: it asks the canvas.

The site is laid out around an 11 px font; the game's is 8 px. Every spacing, every
line height and every control height is `8/11` of its reference value — `Metrics.ui(int)`,
and nothing does that conversion anywhere else. The reference values are the numbers in
the site's own stylesheet, each one named in the comment beside its constant.

**A column is not a length, and converting one that way is the trap this interface
fell into twice.** What carries over from the site is a **share** of the screen, between a
floor and a ceiling: `Metrics.libraryWidth` is a third of it, from 214 to 420, and
`Metrics.layersWidth` a fifth, from 162 to 230. Fixed widths were right at one window and
wrong at every other, leaving the model a strip on a small one and the elements a strip on
a large one.

The grid then takes as many columns as its room holds, from two to six, at no less than
`MIN_TILE_WIDTH`, which is the narrowest tile whose label still says something. A wider
library shows more elements, not bigger ones.

**Three gaps and one control height.** The gaps are the site's 8, 6 and 3 converted:
6, 4 and 2. The height is 20, which is its `padding: 5px 10px` over an 11 px line. A
row holding a 14 px tab beside a 16 px button beside a 20 px one is the whole of why
nothing used to line up.

**The frame is a length too, and it converts like one.** `border: 2px solid var(--edge)`
appears 36 times in the site's stylesheet, and the outline and bevel were 2 here as well
on the reasoning that the frame is the graphic identity and would vanish at one pixel.
Seen in a client it was the opposite: two and two is four pixels of frame around a
control sixteen across, leaving eight for the glyph, and a button read as a hole with
something at the bottom of it. Both are 1. At the scales this editor takes, one interface
pixel is two or more on the screen — which is the thickness the site's frame has there
too. A whole multiple does stay whole: a thumbnail is drawn at x1 or x2, never at x1.4.

**A panel's contents start at its frame, not at its edge.** The panel material is an
outline, a bevel and a pixel of air — `Metrics.PANEL_INSET` — so anything laid out
closer than that is drawn *under* the frame: the last letter of a value, the count
beside a heading, the flank of a tab. `Panel.contentLeft()` and `contentRight()` name
that box once, and nothing measures from `x` and `width` itself.

**Every category is on screen.** The library is a list of all of them beside the grid
(`panel/CategoryList`), with a hairline between two parts of the body, and one press opens
one. It replaced two menus, the part of the body and then the category within it, which put
the trousers four clicks from the hair and hid what the library holds until each menu had
been opened. The lines are ink on the panel rather than fifteen buttons, and the open one is
marked the way the selected layer is: tinted slot, green band. They stretch and shrink with
the room before the list scrolls. A column too narrow for a list beside its grid gets the
same entries in a single dropdown.

**A slider is one bar.** Its name and its value are written in the rail, so four settings
take the height two used to, which on a 720p window is the difference between three layers
on screen and more than four. A right click puts a slider back where it rests, and one that
rests in the middle fills from there.

**A strip that does not fit goes on to a second line.** [`Flow`](src/main/java/fr/clixmods/mcsc/mod/ui/Flow.java)
lays out the controls that float over the scene. Each strip used to leave out whatever did
not fit on its one line, and a control that is missing in a small window and there in a
large one is a control a player cannot be told about. For the same reason the reminder of
the gestures folds into a question mark when it would touch the controls beside it, and the
top bar takes its words away before its buttons.

**The way out is on the screen.** Escape always closed the editor, and nothing said so: a
player who had not tried it thought there was no way back. *Back* sits at the left end of the
top bar and does what Escape does with no window open. It is the one button that never goes:
when the words have to, it becomes an arrow with a shaft, since a bare chevron is what folds
a panel here.

**A menu stays on the screen.** It opens on the side with more room, and scrolls when even
that is too short.

**The style is chosen first, because it decides everything under it.** The catalogue exists
in four styles, and one shared choice sets the elements, their counts, the outfits, the
search and the starter models. The four names do not fit across the library column nor across
the Models window beside the scene, so by the rule above they are a dropdown in both
(`widget/StyleChooser`).

**What scrolls stops at a hard edge.** The layer list runs under the settings band
pinned at the foot of its column, and the band draws black across the full width where
it begins. A row cut off by a grey hairline reads as a broken row; cut off by black, it
reads as a row that carries on underneath.

Everything gives way before the column does: the element grid drops to two thumbnails
rather than splitting the width into ones too small to tell apart, a
button cuts its own label rather than drawing past its sprite, and a layer row too
narrow for both actions keeps the one that removes and drops the one that duplicates —
and drops its click target with it.

## Layout

```
┌──────────────────────────────────────────────────────────────┐
│ TOP BAR   back · mark · beta · tools          size · export   │
├────────────┬──────────────────────────────┬──────────────────┤
│ LIBRARY    │ SCENE                        │ LAYERS           │
│ ~1/3       ↔ everything left over         ↔ ~1/5             │
│ list, grid │                              │                  │
└────────────┴──────────────────────────────┴──────────────────┘
```

The top bar is a band rather than a panel. `popup/background` at twenty pixels tall is
frame all the way through, and the strip came out as one light slab with the controls
sunk into it; what sits across the top of a screen in this game is a dimmed ground
with a rule under it.

Three columns while the width allows it; below that the side columns become drawers
driven by a tab bar at the bottom, and the drawer lands under the scene in portrait
and beside it in landscape. The GUI scale replaces the site's breakpoints, and the
threshold is measured in interface pixels rather than screen pixels.

**The scene never disappears.** The model has to stay visible while an element is
being chosen or a layer adjusted — that is what one is there to look at. The site
tried two other arrangements and dropped both: stacking the three panels left the
preview 21 px, and swapping them through a single slot made the model vanish the
moment the library opened.

Either side column folds through a ghost button in its header, and a folded header
keeps **only** that button. An earlier arrangement kept the title as well, the header
overflowed, and the button that would have brought the panel back was the part pushed
out of sight. The name comes back under the button instead, as on the site: the folded
column is a **rail** (`widget/PanelRail`) with the panel's name written down it — a
quarter turn, which keeps every glyph on the pixel grid — and the whole strip unfolds
the panel. `build/ui-preview/960x540-folded.png` shows it.

### Choosing a colour

`window/ColorWindow` chooses every colour of the editor - a layer's, the brush's, the flat
backdrop's - on a square of every shade of one hue over a strip of every hue, as the site's
does. The windows that save a picture hold the same two controls for their backdrop.

- It stands beside the scene (`window/SideWindow`): the colour is applied as the marker
  moves, and it is on the figure that one sees whether it is the right one.
- The marker's place is kept, not read back from the colour (`catalog/PickedColor`): a grey
  has no hue, and a marker that followed the colour alone would lose it on every edge.
- The colours used lately are under it, the brush's and the elements' together, so that a
  hat can take the colour of a shirt.

`build/ui-preview/windows/color-960x540.png` and its neighbours show it.

### The windows that stand beside the scene

**New**, **Models** and **My skins** list whole skins, and pointing at one shows it on the
figure, as on the site. A window in the middle of the screen would stand in front of the very
thing it is showing, so these three (`window/SideWindow`) take the library's place on the left and give
it back on closing. They are wider than the library, because a character is a full-length
portrait and a saved skin has a name, a date and buttons.

- The scene stays lit and in reach: the figure can be turned, zoomed and posed with the
  window open, and pressing it closes nothing. The rest is dimmed and closes the window.
- The layers column shows the stack of the skin pointed at, greyed. It is a second
  `LayersPanel` over a second project; the player's own is not touched.
- When the three no longer fit, the layers go and the window takes half the screen: the left
  half, or the bottom one in portrait. 427 by 240, which is what the game's default window
  gives, is such a size, so look at the two windows there too:
  `build/ui-preview/windows/skins-427x240.png`.

**Automatic skins** and the window that sets one of its rules stand there too, and open from
**My skins**. Who sees the change is written over the list, not in a tooltip. *Try* closes the
editor and wears the skin for ten seconds: the character is in the world, behind it.

**New asks where to start from** (`window/NewWindow`), in the site's order: a plain body, a
player, a model. It used to start over at once, and a player's skin could only be reached
through *Import*, where nobody looked for it. Choosing a start opens a new entry of **My
skins**; closing the window changes nothing. Under **My skins**, its own *New project* opens
the same window, and closing that one goes back to the list.

- The plain body is a row, not a portrait: it keeps the field in sight at 640 by 360 without
  a scroll (`build/ui-preview/windows/new-640x360.png`).
- The players looked up stay in the list, in `config/mcskincreator/players.json`
  (`player/KnownPlayers`): a UUID or an address, and a name. Their skins are read again when
  the window opens, one after the other, and not again within ten minutes (`ui/PlayerShelf`).
  One who cannot be read keeps their tile, and the window says why under the field.
- The models keep their own button as well. The grid and the field are the ones of the
  *Models* and *Import* windows (`window/SkinGrid`, `window/PlayerSearch`).
- Without a network the plain body still works. With no catalogue either there is no body to
  put on: the stack starts empty, ready to be drawn on, and the models say why they are missing.

**What is pointed at never enters the project.** `skin/StackPreview` stacks it in a project of
its own, once a tick at most and once per skin, out of the pixels already here. Neither the
stack, nor the history, nor what is saved can keep a trace of it. A skin whose categories are
still downloading is not shown until they are all here. They are asked for when the window
opens, never by a hover.

**The list says what is pointed at, not its entries.** The panel asks once a frame, after
drawing. A tile reporting its own coming and going lost the preview each time the pointer went
back to the tile before, and one made again by a layout never reported being left. And the
library, back under a pointer that has not moved, waits for it to move: the tile that lands
there was not pointed at, and would cover the skin just chosen.

**The two inner edges are dragged to resize the columns** (`widget/PanelEdge`), as on the
site. The site shows nothing until the pointer is on one, and here players did not find
them, so each carries a small handle halfway down (`Surface.handle`). Under the pointer the
handle grows, the edge takes the site's gold line and the cursor becomes a double arrow; a
double-click gives the original width back, and the arrow keys move an edge that has the
focus. The strip that answers straddles the edge and stops at the panel's frame, and the
handle stays inside that strip, so neither takes a pixel from the scroll rail or the layer
rows beside it. A folded column and a drawer have none.
`build/ui-preview/detail-edge.png` and `detail-edge-pointed-at.png` show the two states.

The cursor is asked for once a frame, from what is pointed at (`PanelEdge.pointedAt`), never
set on the way in and put back on the way out: an edge is left in too many ways for that.
`ScreenCompat.resizeCursor` is the two ways of asking, the game's own cursors from 1.21.9 and
GLFW before it.

`PanelWidths` keeps the width that was **chosen** apart from the width that is **drawn**:

- the bounds are the site's, as shares of the screen (`LIBRARY_MIN_WIDTH` and its
  neighbours in `Metrics`), and the library never goes under two thumbnails;
- the scene keeps `MIN_SCENE_WIDTH` whatever was chosen. When a window cannot hold both
  choices, the column resized last is served first, without pushing the other below its
  original width;
- a window too small only narrows what is drawn. The choice comes back with the room.

It is a preference of this machine, in `config/mcskincreator-layout.json`: not part of the
project, and not something undo touches. The library fills its width with thumbnails, two to
five on a row; a drawer keeps to three.

## Where the pictures come from

Nothing on the screen renders a player but the game. The figure in the scene is drawn by the game, through
the same picture-in-picture path the inventory portrait goes through: the mod fills in
an `AvatarRenderState` — a skin and a situation — and hands it over
(`Canvas.entity`, `scene/PosedPlayer`). What comes back is the game's own player
rendering, with its overlay layer, its animation and its classic or slim proportions.

That path is what gives the scene a camera and an animation chooser, and it replaced
vanilla's `PlayerSkinWidget`, which turns under the mouse and does nothing else. The
panel on the vanilla menus (`SkinPanel`) goes through the same path, as `MenuFigure`,
so that its figure can watch the pointer. The editor's does not: there the player turns
the figure to look at a skin, and a head chasing the mouse would move what they are
looking at.

**The animations are named in the game's terms, not the site's.** The site had to
write its ten out by hand — limb angles, cycle lengths, a coordinate change and a
test measuring which arm ends up inside the skull. Here walking is a walk speed and
crouching is a boolean, and the game animates it: `scene/ScenePose` sets fields the
player model already reads.

**The 3D hat sits under the player model, not in the stack.** It is no layer: nothing can go
over or under it, and it is not in the file a skin is exported to. So it is one dropdown in
the fixed part of the layers panel, with a swatch per colour on the same line, and its
tooltip says who can see it. That depends on the server: one that has the mod shows the hat
to the players who have it too. Only there, a checkbox under the hat hides the others'; anywhere
else there are none to hide.

**The wave and the T-pose are the two the game does not have.** Its item poses were looked
at first: throwing a trident lifts an arm but cannot wave it, and nothing spreads both. So
those two are arm angles, the site's own, in `scene/ArmBend`, put on the model once the
game has bent it — by `ModelFigure` before 1.21.2 and by `HumanoidModelMixin` from there
on, for the editor's figure and the character in the world alike. The exports read the same
class, so there is one wave and not three. The arm goes up around x and only opens around
z, which is what keeps it out of the head; `ScenePoseTest` and `FigurePoseTest` measure it.

**Under a camera that shows the world, the editor is a layer over the game.** The
screen paints no backdrop — and overrides vanilla's, which blurs what is behind and
then covers it with the opaque menu background — and both side panels fold themselves
away, because the game draws the first-person arm exactly where the layers panel sat.
The player's own fold choice comes back with them. The game's HUD goes too, and not
through the game's own flag: that flag takes the held hand with it, so the hotbar is
left undrawn for the frame instead (`scene/HiddenHud`, `mixin/GuiMixin`) and the
setting the player owns is not touched. The texture is not one of the layers: the game
centres the character in the window, half under it, so opening the texture goes back to
the workshop and choosing a world camera closes the texture.

**Both world cameras borrow the game's own** (`scene/GameCamera`, public API, given
back on the way out), and both leave it pointed at the player,
because the level renderer draws your own character only while they *are* the camera
entity. Third person works because the camera is detached, not because it is somewhere
else; going round the character is therefore done by turning them, and their body is
pinned so they keep facing the way they were. That is real game state, saved and put
back. See `DECISIONS.md`, "The local player is only drawn when they are the camera".

**The backdrop is a separate question from the camera.** `scene/SceneBackdrop` puts a
flat colour (`Palette.VOID`, the site's own scene colour, until the player picks another
from the swatch beside the chooser), one of the site's nine landscapes, or the live world
behind the workshop figure — which is how the animations and the zoom stay available with
the world behind them, since the in-game view shows the real character and a real
character cannot be posed. It is a preference: `scene/BackdropSettings` keeps it in a file
of its own, and it is never in the project nor in its history. A world chosen and not
there, on the title screen, shows the colour and stays chosen.

**A landscape covers the scene and is never stretched**: `scene/CoverCrop` cuts off what
does not fit, evenly, as the site's `background-size: cover` does. It is resampled to the
scene's exact size before it reaches the graphics card (`skin/LandscapePixels`), because
the game draws interface textures without smoothing. `ui/Landscape` is an interface so the
preview can draw it: `build/ui-preview/backdrops/` shows all nine.

A backdrop is **behind**, not **around**: the figure is a GUI element drawn after the
world, so it takes no world lighting and no shader pack. The view that puts the
character in the world is the in-game one — and it animates there too, because
`AvatarRendererMixin` poses the real character as the game extracts them. So the
animation chooser belongs to both views, and only the first-person one is without it.
The world backdrop also borrows the camera, for the opposite reason to the other two —
first person plus the game's own HUD flag is how the game is asked to draw the world and
nothing else, neither the character nor their hand. It is the one place that flag is
still the right tool.

**The figure's size and the figure's clipping are two rectangles, not one.** How big it
is at a given zoom comes from a portrait box sized to the scene; how far it may paint is
everything below the top bar, columns included. They were one rectangle, and zooming in
then cut the head off in mid-air against an edge with nothing on it. The columns are
painted after the figure, so what spills under them is covered rather than seen.

The scene does not build the figure, though: it is handed a [`Figure`](src/main/java/fr/clixmods/mcsc/mod/ui/Figure.java)
and works out how much room it may have. `PlayerFigure` is the game's one; the preview
stands a labelled box in its place, which is the only reason the scene's own layout
can be looked at at all.

Thumbnails are cheaper still: a category's atlas arrives as raw 64x64 skins, and
`FrontSprite` folds each one into the 16x32 front view the site's slots show — the
fold itself is `mcsc-engine`'s, the very call the browser makes, so a shelf of
elements is framed and blended here as it is there. One sheet per category rather
than one texture per element, cropped per category to the part of the body the
element actually covers — a shelf of hairstyles drawn on whole bodies is unreadable,
which is what `ThumbCrop` exists to prevent. Its rectangles are the library's too:
they used to be written out again here, tighter, so a head was the eight rows of the
face where the site gives it ten by eleven.

An atlas holds its category in every style, so the models window, which needs them all,
used to keep a hundred megabytes of pixels in the game's heap. They are kept compressed now
(`skin/PackedSkin`), which is four, and unpacked one element at a time as something is
composed.

The stack is composed in the game, out of those same atlas buffers, by
`mcsc-engine` — the library the site's own composition was taken out into, so the two
produce the same bytes by running the same code. Nothing on screen waits on it:
stacking an element, dragging a slider and reordering the stack all show on the next
frame. It used to be a `POST /textures` per change behind a 300 ms debounce, which a
dragged slider would never have survived. A category whose atlas is still on its way
contributes nothing until it lands, and the sheet is composed again when it does.

The ready-made stacks — the starter models and the outfits — go through the same
library, which is why there are two hundred of them on screen at once and not one
request each. Their pictures are what choosing one will put on the model, colour
overrides included: the catalogue gives some pieces one — the same cloak in green
rather than in red — and both the picture and the layers choosing one stacks take it.

An outfit is clothes and nothing else, so its picture is stood on a body taken from
the catalogue's own skin category. The site names one outright and the catalogue no
longer carries it, which is exactly what a hardcoded id gets you — a silently empty
body.

## Drawing by hand

The **Texture** view, and the right half of **Both**, is an editor (`panel/TextureEditor`):
the site's seven tools, its brush, its mirror, its zoom and its shortcuts. What they do to
the texels is `paint/PixelTools`, a port of the site's `engine/editor.ts`; a file of
strokes the site's own editor played holds the two to the same bytes (`SiteStrokesTest`).

| Key | |
|---|---|
| B, E, G, I, L, R, S | pencil, eraser, bucket, eyedropper, line, rectangle, shade |
| `[` `]` | brush size |
| `+` `-` `0` | zoom in, out, the whole texture |
| Space or right button + drag | slide the texture |

- **The tool icons are the site's own**, in `textures/gui/tools.png`, side by side in
  `PaintTool`'s order. They are the one picture in this interface that is neither the
  game's nor the skin's: a bucket and an eyedropper cannot be told apart as glyphs.
- **The frame never moves.** The bars, the row of recent colours and the frame of the
  texture keep their place at every zoom, and the row is there before it has a colour. A
  texel is a whole number of pixels, so the grid falls on the texels; and a notch of the
  wheel always changes the size by a pixel at least, since one that shows nothing reads as
  broken.
- **When there is no room, tools go before the texture does.** The bars take half of the
  height at most and leave out what does not fit, last first.
- **A stroke is not in the project until it ends.** It is painted on a `skin/LiveSheet`,
  which has composed what is under and over the drawing once, and shown from there once a
  frame. `project.touch()` at every texel would compose the whole stack, lay a new picture
  on the layer's row and restart the save's wait each time. It is also what makes a stroke
  one undo, and a press that paints nothing no undo at all.
- **Drawing needs no layer chosen first.** Without a drawing layer selected, a stroke makes
  one just above the selected layer. Choosing a drawing in the list brings the texture out
  beside the character.
- **The "+" of the layers makes a drawing layer**, as on the site, and brings the texture out
  too: one undo, whatever the view. It used to bring the library forward, which did nothing
  at all when the library was already there. An element is added by picking it.

**Painting on the character** goes through `scene/FigureAim`: a line into the figure, and
the first texel that can be seen on its way. The boxes it is tested against come from the
game's own model bent by its own `setupAnim` (`scene/FigureBoxes`), so every pose can be
painted and none is described twice. Kept to one shell, the brush lands on it even where it
is bare or covered. Beside the character, the drag turns it as it always did, and the brush
is shown on the texture at the texel aimed at.

## Traps already paid for

- Don't lay a panel's contents out from its edge; lay them out from its frame.
- Don't look a layer up in what the library shows. `LibraryPanel.browsed()` is one style;
  a saved skin can hold several, so opening, composing and crediting go through the whole
  catalogue.
- Don't put a menu inside a menu. Two levels of dropdown is a map of the library that can
  only be read one square at a time.
- Don't fix a width, a scale or a text size against one window. Look at the preview at
  720p and at 1440p before calling it done: this screen was laid out for 1080p for a long
  time, and was wrong on both sides of it.
- Don't drop a control because it does not fit. Wrap it, shorten it, or fold it into one
  that says so.
- Don't let the settings scroll. The list moves, they stay: a slider that can scroll
  out from under a drag is a slider nobody can use. What makes that safe is a slider one
  line tall, and a band clipped to itself so it can never reach into the list
  the way it once did.
- Don't make a tab of something that opens nothing. The model chooser was a pair of
  tabs with no body under them — one drawn as a black box, the other as an open frame,
  and neither making sense. It is one control that says what the model is.
- Don't say the same thing twice in two empty states. With no layers there is nothing
  to select either, and both sentences landed in the same place.
- Don't put the preview behind anything. A window that shows something on the figure stands
  beside it (`window/SideWindow`), and its tooltips stay short.
- Don't show a layer by hiding the others. Pointing at a layer row makes that layer
  **pulse over the composed stack** (`skin/Highlight`); it used to put the layer on the
  model on its own, which showed what the layer was and hid where it was — and turned a
  covered or switched-off layer into the figure disappearing.
- Don't fill an empty category — an empty category is not shown at all, and a control
  whose target is empty disappears instead of opening onto nothing.
- Don't make anything clickable that is not visible. Layer actions and scrolled-away
  tiles are out of reach at rest, not merely invisible: that is how people delete a
  layer by clicking a cross they never saw.
- Don't name a colour outside `Palette`, and don't add one that is not a line of the
  site's stylesheet. Four materials and three tones is the whole system.
- Don't let a folded panel lose the button that unfolds it.
- Don't lay a backdrop after what sits on it. The scene's corner boxes were drawn
  after their own controls once, and the dock spent a release looking like an empty
  frame.
- Don't trust a layout you have only read. The two side panels can be laid out with no
  game running — `Font` and `Language` are both subclassable — and doing so found a
  button wider than its own panel in a single run.
- Don't end a gesture at its last drag. The game hands moves out once a frame and a
  release at once, so a quick stroke came out short: the release says where it ended.
- Don't read a sign as a key. `+`, `-`, `0` and the brackets are characters, wherever a
  keyboard keeps them — and from 26.3 the game sends none to a screen without one of its
  own text fields, which is what `ScreenCompat.character` is for.
- Never write to the display. The state changes and the display follows, through
  `SkinProject.revision()`; a mutation that forgot to bump it would leave the preview
  a step behind with no error anywhere.

## What is not built yet

The interface is complete; several of the things it is an interface *to* are not.
These are deliberate gaps, and each one follows the rule above about empty targets —
the control is absent rather than dead. The starter models the site offers are
there — that is what the **Models** button in the top bar opens — and the button
itself disappears when the catalogue turns out to carry none.

**Outfits are a region of the library, not a window.** The site gives them a shelf
between the body and the head, and they are picked exactly the way an element is, so
they are one more line of the list here too. The catalogue does not carry that region —
outfits are a list beside the categories rather than a category — so `LibraryPanel` adds
the line, and stands the outfits on a shelf that never leaves the panel. That shelf is a
category in shape only: it lets an outfit be drawn and picked by the same `ItemTile`
as everything else instead of a second widget to keep looking the same, and the
project only ever sees a real `CatalogModel`.

| Missing | Where it lands |
|---|---|
| The fitting room: the skin on your own client only | issue #11 |

The saved-skin list is built: **My skins** in the top bar lists the skins kept on
this machine. Every entry is one project, and the one in progress saves itself as it
is edited, like the site's open skin. A new start never writes over it: **New** and a
starter model from **Models** each open a new entry — the model under its own name,
"Lumberjack (2)" when that one is taken — and the skin that was being edited stays
in the list as it was left.

**Import takes a player's skin or a PNG** (`window/ImportWindow`, `SkinImporter`), from the
layers column, from **My skins**, or by dropping the file anywhere on the editor. A player
is found by name, by UUID, or by the address of an image, in a field over the files; what
went wrong is said between the two, beside whichever was used. For a file, there is no file
dialog, on purpose: the game ships TinyFD up to 26.2 and SDL from 26.3, so it would be two
of them, and a system dialog opens behind a full-screen game. Dropping a file and
reading a folder, `<game>/mcskincreator/import/`, are the same code everywhere. The file
is shown before anything is done with it, with the arms it was guessed to have, and then
becomes a new entry of **My skins** or a layer on the stack. A player's arms are the ones
their profile gives, and their name is the entry's and the layer's. Either way it is a
`PaintLayer`: a layer that carries its own pixels, has no colour keys, and answers to the
same four settings as any other.

**Random** sits in the header of the layers, as on the site: it draws a stack. The draw
is local (`project/RandomSkin`), in the style the library shows, and it opens a new entry
too. Pressing it again replaces a draw nobody has touched, so looking for a good one
leaves one entry and not twenty; undo goes back through those draws. Editing, renaming,
exporting or applying a draw, or closing the editor on it, keeps it: the next one opens its
own entry. The button is absent until the catalogue has something to draw from.

**A `.json` project takes the same two ways in** (`skin/ProjectFile`), and asks nothing: it
opens straight away as a new entry of **My skins**, under the file's name. It is the site's
own document, held to the rules of the site's validator, and refused whole in the import
window when it breaks one. The way out is the `.json` button at the foot of **My skins**,
where the site has it, for the skin being edited. That file lists every colour of every
element, moved or not, because the site offers the colours a layer lists and no other. A
field the mod does not know stays with its layer and goes back out with it.

Export writes into `<game>/mcskincreator/`: the composed sheet as a 64x64 PNG, the
character seen from the front, which the server draws, and four kinds of picture the mod
draws itself (`export/`, and `DECISIONS.md`, section 11): an avatar, a render, a turning GIF
and a sheet of its frames. Each of the four opens a window that shows, on the left, what the
file will be, drawn by the code that writes it (`window/PictureWindow`). The `.json` projects
go there too, and never replace one another. There is no language
picker: in the game the language is the game's, and the mod follows it.

## Applying to the account

The export window is where the skin leaves the editor, and its cards are not alike.
Applying changes the player's real skin, for everyone, until they change it back — and
it is what the window is for, so it leads: first, in the primary green, with the mark
beside it. The cards that keep the skin on this machine — the files and the folder
they land in — sit under a divider, as the way round it. Three grey cards in a column said the three were equal, and put the one
people open the window for last. Three rules follow from what that card does, and none
of them is decoration.

**The cost is stated before the button, not after.** Applying opens a confirmation
that says what will change and, in a framed note, that other players wait on
Minecraft's profile servers — tens of seconds, sometimes longer. The note is the
feature; the button is the easy part.

That note used to say nothing changes on screen either, and it was right until the mod
started wearing the skin itself. **The player now sees the change on their own player
the moment Mojang accepts it**, which removes the worst of the confusion — a
successful upload no longer looks like a failure — but it does not remove the note. It
inverts it: what is instant is what *you* see, and the gap that remains is what
everyone else sees. Someone who reads "applied", looks down at their new skin and then
asks a friend who still sees the old one needs that sentence more than before, not
less.

**A card that cannot work is absent, and the absence is explained.** With no
Microsoft-signed-in session there is no token, so the apply card is not drawn at all —
a control whose target is empty disappears rather than opening onto nothing. But a
choice that silently vanishes is one nobody can ask about, so the export window carries
a note where the card would have been, saying why. That is what `CardWindow`'s note is
for.

**A locked button counts down.** Between two uploads the confirm button is disabled
and its label says how many seconds are left, refreshed as they pass. A button that
says "wait 20 seconds" and still says it a minute later is a button people conclude is
broken, so `SkinCreatorScreen.tick()` re-lays the window out as the count changes.
