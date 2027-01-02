# Technical decisions

The four decisions of issue #1, plus the toolchain versions that follow from them.
Everything here was checked against `meta.fabricmc.net`, `maven.fabricmc.net` and
Mojang's version manifest, not copied from a tutorial.

## 1. Skin level

Three levels were on the table:

| Level | What it does | Who sees the skin | Status |
|---|---|---|---|
| 1. Fitting room | the mod replaces the skin texture locally | you only | not built, issue #11 |
| 2. Mojang upload | upload to the account through the official API | everyone, everywhere | **built** |
| 3. Server mod | rewriting the `textures` property server-side | everyone on that server | **built**, optional, see "The server half" |

**Level 2 shipped before level 1**, which reverses the order this file first set out.
The reason is worth recording, because the original order was not wrong so much as
answering a different question: level 1 was first because it is the safe one, not
because it is the one a player wants. What makes the mod a product is the skin
actually changing, and level 1 is a mirror — every hour of it would have been spent
explaining to players that the change they just made is not a change. Level 2 needs
no such explaining, and it turned out not to depend on level 1 for anything: the
composed sheet already existed, because export writes it to a file.

Level 1 is still worth having, and it is still issue #11. Its value is what it always
was, only smaller than it looked: trying a skin on without spending an upload against
Mojang's rate limit, and working offline.

Players **will** mistake level 1 for a real skin change when it lands. The interface
has to spell the difference out, or every attempt will look like a bug — and now that
level 2 exists to be confused with, that is no longer a hypothetical.

### What level 2 costs, and what pays for it

The session token is the account. Three rules hold the whole design, and each is one
a reader of this repository can check rather than take on trust:

- **One address.** The token goes to `api.minecraftservices.com` and nowhere else,
  from one file — `account/MojangSkins.java`. Nothing outside `account/` can reach it:
  `GameSession` is package-private and `AccountSkin` is the only way in. `MojangSkinsTest`
  pins the endpoint so that changing it has to be argued for in a diff.
- **Never in a log.** `SkinUploadException` carries a status code and a `Retry-After`,
  and deliberately nothing of the request. A failure ends up in crash reports, and a
  crash report is the likeliest way a token escapes a mod that meant well.
- **Never on its own.** One press, one upload. The mod has no timer, no batch and no
  retry, and `UploadCooldown` locks the button between two uploads — with Mojang's own
  `Retry-After` honoured when it sends one.

The cooldown's floor after a success is the mod's own number, not a published limit:
Mojang documents no rate for skin changes. A generous floor costs a player nothing —
the CDN takes longer than the floor does to show the change anyway — and a session
rate-limited by an impatient click costs them ten minutes.

### Wearing it before Mojang has propagated it

An upload changes the account, and the account is not what a running client draws. The
profile the client was handed on joining still carries the old `textures` property, and
Minecraft's caches sit on top of that, so the new skin used to appear only on a
restart — a minute in which a successful upload is indistinguishable from a failed one.

The mod closes that minute by wearing the uploaded pixels itself: `skin/AppliedSkin`
holds them, and they reach the screen through **two doors**, because the game draws the
player's skin two ways. The mod's one mixin takes the return of
`AbstractClientPlayer#getSkin`, which covers everything drawn from a player entity; the
panel on the title and pause menus has no entity and asks `SkinManager` for a supplier
instead, so it wraps that supplier with `AppliedSkin.over(…)`. Missing the second door
is what left the menu preview showing the old skin while the player in the world already
wore the new one. Wrapping the supplier rather than its result is deliberate:
`MenuFigure` keeps the supplier and calls it as it draws, so a panel built before
the upload updates without being rebuilt.

Three further choices are deliberate:

- **After the upload, never before.** A client wearing a skin that failed to send would
  be a worse lie than the wait it replaces.
- **The body only.** The cape and the elytra stay the ones the game resolved, because
  they belong to the account and this mod has not touched them. An override that
  dropped them would take a player's cape off to show them a skin.
- **It lasts the session.** There is no reliable moment at which the real profile can be
  seen to have caught up — the client is not told, and its copy is not refreshed until
  it reconnects — so rather than guess at one, the override stands. It cannot drift:
  the pixels are the ones the account now holds, and the only thing that replaces them
  is another upload, which replaces the account skin in the same breath.

Editing the game's state instead — clearing the entity's cached `PlayerInfo`, as is
sometimes suggested — does not work and is worth writing down so it is not tried again:
the profile it would be rebuilt from still carries the old texture property, so the
game would resolve the old skin a second time.

### A skin that follows the game

The player ties saved skins to conditions - low health, night, armour - and the first rule
that holds is worn (`rules/`, issue #122). It is a third override in `skin/AppliedSkin`,
between the two above: the editor's preview covers it, and it covers an applied skin, which
is the usual one it comes back to.

- **On this client, unless the player asks for more**, see "The others see it follow the game".
- **Nothing is made while playing.** Each skin is composed off the client thread and
  uploaded when the rules or the skin change; a change is another texture's name.
- **Two guards against flicker**: a threshold holds one heart or one drumstick longer than it
  takes to start, and any change has to last a second. Joining a world waits for nothing.
- **Armour is the armour bar**, the number the player reads, so an elytra is not armour.
  Equipment is told by the name of the item, which has not moved since 1.20.
- **Where time stands still it is neither day nor night**: in the Nether and the End, those
  two rules leave their turn. Night runs from 13000 to 23000 whatever the weather.
- **No biome.** It would be a list of sixty names to choose from, and servers add their own.

**Other players are the server's to tell.** Their clients read the profile from the server; a
client-side mod cannot make them refresh. On a server that has the mod, they are shown the new
skin at once, see below. Everywhere else they see it when the player reconnects, and the
confirmation says so.

### The server half

A server hands out the profile it was given when a player logged in, so a skin changed since is
seen by nobody until they come back. The same jar, on the server, closes that: once Mojang has
taken the skin, the client asks the server to look again, and the server replaces the signed
`textures` property in the player's profile and shows them again to the others. It is optional
on both sides.

**The message is a command, not a packet.** `/mcskincreator refresh <texture> <model>`. Custom
packets are where the loaders differ most - four APIs, each changed two or three times between
1.20 and 26.4, and none on Quilt without QSL - and their channels are negotiated on joining,
which is how a mod comes to refuse a connection. A command is the game's own: nothing is
negotiated, a proxy passes it on, a vanilla client can type it, and the list of commands the
server sends says whether it has the mod. What it costs is size, 256 characters up to 1.20.4,
and the message needs 90.

**The server reads the profile from Mojang, rather than from the client.** The other way was the
client sending the signed property and the server checking it. It is safe, but it is a
kilobyte to carry, which needs a packet, and it lets a player go back to any skin their account
ever wore: a signed property holds nothing that expires. The game and its library check the
signature and never the date (read in authlib 4.0 to 13.0). Asked for six times in ten seconds
for one account, the session server answered each time, with a fresh timestamp and no cache in
front: the once-a-minute limit that used to rule this out is gone. When the old profile still
comes back, the server asks again after 5, 10, 20, 40, 60 and 60 seconds, then gives up. The
texture's name in the message is what tells an old answer from the new one.

**What is believed.** Nothing. The account looked up is the UUID the player is connected with,
and the property goes on them only signed by Mojang for that UUID. `LookupPlan` holds a player
to a look every 5 seconds and 60 an hour. The session token stays where it was.

**The others are shown the player again by the game itself**: out of the player list and back in,
then out of `ChunkMap`'s tracking and back in, which sends what they hold, wear and ride. The
client keeps the list entry on the player it draws, so the list alone changes nothing in the
world.

**The player themself is sent nothing.** Their own character keeps the list entry it had on
joining and reads its game mode there: replacing it would leave a game mode that never follows
the server again, unless they were respawned, which closes their screen and reloads the world.
The mod already draws their skin; only their own face in their own player list stays the old
one until they reconnect.

**Offline mode and proxies.** A server in offline mode makes UUIDs up from the names (version 3),
which Mojang does not know: the request ends there. Behind Velocity or BungeeCord a server is in
offline mode too, but is forwarded the real UUID (version 4) and works. A proxy also hands every
server behind it the profile of the first login, so the client says it again on each server it
is passed to; one that already shows the skin does nothing.

### The others see it follow the game

A rule changes the skin many times in an evening, and Mojang takes one upload a minute at best.
So the server carries the pixels itself, from one player with the mod to the others with the mod.
Mojang is not asked anything, and the account is not touched.

**Rather than properties signed ahead of time.** A signed property has no expiry that anything
checks, so each skin could be signed once and handed to the server at each change, and players
without the mod would see it too. But Mojang signs only what an account wears: every skin would
have to be put on the account for a minute, then the player's own put back. It was built and
seen working against a stand-in for Mojang, and set aside for that. It remains the way to reach
players without the mod.

**The messages are completions of a command.** The game asks the server how a command could go on
and gets a list back: a question and an answer, 32500 characters each way, the same packets from
1.20 to 26.4, on every loader and through a proxy. Commands alone would not do: one holds 256
characters up to 1.20.4, and the server has no way to answer. Packets of the mod's own were ruled
out above, for `refresh`.

**The client asks, the server never pushes.** Once a second, "what changed since number N". That
one question serves a change, a player who has just joined and one who comes back into sight, with
no tracking of who sees whom. An image goes up once and down once to each player; after that a
change is its SHA-256.

**The pixels, not a PNG.** 64 by 64 by 4 bytes, compressed. What arrives inflates to exactly that
or is refused, and no image decoder runs on what a stranger sent. The body is made solid on
arrival, as the game does with the skins it downloads, so a skin cannot make a player invisible.

**Three switches.** The player's to show theirs (off), the player's to see the others' (on), the
server's to carry them (on). Nobody moderates these images, which is why the last two exist.

### What is worn on top of the skin

A skin reaches the other players through Mojang; a 3D hat reaches nobody. The author decided that
a server with the mod passes it on between the players who have it, that without one nothing
changes, and that nothing goes through the site. More will follow the hat.

**The transport is the one above**, completions of a command, under a word of its own. It was first
built on each loader's own packets - four APIs, and five mixins for Quilt, which has none left - and
that was dropped for this: one way through the game is enough for one mod, and this one had been
seen working with two players.

**JSON, a field per feature.** A field the other side does not know is passed over, and adding one
changes neither the protocol nor the exchange. The price is that an older server does not pass on a
newer field. An accessory it does not know does go through: the server checks the shape of an
identifier and not that it exists.

**Two exchanges and not one.** The automatic skins carry images by name and have their own switches;
this carries a small document. They share the command and the mixin, and nothing else, so neither
waits for the other.

**It is sent without asking, unlike an automatic skin.** A hat is put on to be seen, it shows nothing
of the player's state, and it is one of the mod's own models: there is nothing in it to moderate.
Seeing the others' can be turned off.

The project's `SkinModel` goes up with the sheet as Mojang's `classic` or `slim`, so the arms
are the width the skin was drawn for. The upload needs a PNG, and the composer answers
either a PNG or a raw RGBA buffer; `NativeImage` on both target versions can read a PNG
and write one to a *file*, but has no call that hands back the bytes — so `skin/Png.java`
encodes the raw shape. Sixty lines of well-specified format beat a temporary file
between two buffers already in memory.

## 2. Loaders: Fabric, then NeoForge, then Quilt, then Forge

Fabric first: light, follows game versions within days, and fits a client-side mod
that is mostly GUI plus network calls.

NeoForge came second, through Stonecutter rather than Architectury. The mod touches a
loader in three places only - the entry point, the config and game folders, the event
that adds the menu entry - so a second loader is a second build script and three
small `//? if fabric` branches, not a common module and a platform module per
loader. Every game version is built for both, from the one source tree. What it
costs is the CI matrix, which doubles.

Quilt came third, the same way, as a native target rather than as "the Fabric jar
also runs there". Quilt Loader does run Fabric mods, but a Quilt player would then
need the Fabric API for one screen event, and the mod would only be on Quilt by way of
Fabric. So each game version has a Quilt node, built by Quilt Loom against Quilt
Loader alone, with its own `quilt.mod.json` and its own jar. Two things shaped it:

- **QSL has no build past 1.21.1** (checked on maven.quiltmc.org), so there is no
  Quilt screen event to use on any supported version. Quilt Loader itself has no
  client entrypoint interface of its own either: it ships Fabric's
  `ClientModInitializer` and calls the `client` entrypoint itself, which is why the
  entry point is shared with Fabric. The screen event is a fourth mixin,
  `ScreenMixin`, applied on Quilt alone - the bar for a mixin is "no public way in",
  and on Quilt without QSL there is none.
- **Quilt Loom keeps Fabric Loom's package names**, and loom-back-compat puts a Loom
  on every node's classpath, so the Quilt tables tell it to put Quilt Loom there
  instead (`loomx.*` in `stonecutter.properties.toml`) and `build.quilt.gradle.kts`
  applies it by hand. Quilt Loom 1.15.1 has the same remapping and unobfuscated
  variants as Fabric Loom.

Quilt Loader `0.30.1` is the floor: 0.30.0 is the release that treats every game after
25 as unobfuscated, read in its changelog. What it costs is the CI matrix, which goes
from ten jobs to fifteen.

Forge came fourth, the same way: a fourth build script, on ForgeGradle 7, and a fourth
branch in the same three places. Forge runs the game under Mojang's names from 1.20.6
on, so the jar needs no remapping and the mixins no refmap, as on NeoForge, and it has
its own screen event, so `ScreenMixin` stays Quilt's alone. Three things differ enough
to know about. Forge declares a mixin config in the jar's manifest (`MixinConfigs`), not
in `mods.toml`. Its Mixin is Sponge's, whose compatibility levels stop at `JAVA_21`, so
the Forge build caps the level it writes into `mcskincreator.mixins.json` there; above
it Mixin only logs a warning. And its Jar-in-Jar is a separate plugin whose task
replaces the plain jar, which steps aside as `-slim`: `buildAndCollect` copies the
Jar-in-Jar one, the only one carrying the engine. The CI matrix goes to twenty jobs.

## 3. Game versions: 1.20.1 to 26.4.1, through Stonecutter

The mod is **not** pinned to a single version any more. [Stonecutter](https://stonecutter.kikugie.dev/)
compiles one shared source tree against several Minecraft versions, so Git branches
keep tracking work (`main`, `feature/*`) while Stonecutter tracks game
compatibility. Adding a version is a table in a TOML file, not a branch.

| Piece | Version | Why |
|---|---|---|
| Minecraft | every release from `1.20` to `26.4.1`, from 15 targets | Active target is 1.21.11, the version being tested in-game |
| Mappings | Official Mojang | See below |
| Fabric Loader | `0.19.3`; `0.20.1` on 26.4 | Lowest version the mod is built and declared against; 26.4's Fabric API asks for 0.20 |
| Fabric API | one per target, in `stonecutter.properties.toml`; `0.138.4+1.21.10`, `0.141.6+1.21.11`, `0.155.3+26.1.2`, `0.160.0+26.2`, `0.161.0+26.3`, `0.170.1+26.4.1` | Latest per target when added |
| Stonecutter | `0.9.8` | Current release |
| Loom | `1.17-SNAPSHOT` via `loom-back-compat` | See below |
| Gradle | `9.7.1` | Required by the Loom plugin line |
| Java | `17` up to 1.20.4, `21` from 1.20.5, `25` on 26.x | Mojang's requirement per version |

**Yarn was dropped for official Mojang mappings.** Yarn has no build past
1.21.11 — nothing for 26.1 and later — so a shared source tree spanning both
generations cannot use it. Every API the mod uses was checked to have a direct
Mojang equivalent before the switch; nothing was lost. This also matches what the
official Stonecutter Fabric template does.

**1.21.10, 26.1 and 26.3 were added together**, as the cheapest way to cover the
whole recent line: every one of them already has `AvatarRenderer` and the render
states the scene and the mixins are built on. 26.1 is one target for its three
releases, built against 26.1.2.

**Everything back to 1.20 came after, for the audience.** 1.21.1 and 1.20.1 are where
the mods are: on Modrinth, more mods and modpacks target each of them than any other
version, and 1.21.1 is NeoForge's long-lived line as 1.20.1 is Forge's. The releases in
between followed, so that no player between 1.20 and 26.3 is left without a jar. They
predate `AvatarRenderer`, and the oldest predate render states altogether, which is what
had kept them out: before 1.21.2 `scene/ModelFigure` bends the player model from the
mod's own `FigureState`, ported from 1.21.11's model code so the poses match; from 1.21.2
to 1.21.5 `scene/StateFigure` draws the game's own render state by hand, since the
picture-in-picture path only arrived in 1.21.6. The poses themselves stay one piece of
code, through a type swap scoped to the files that pose the figure; `CLAUDE.md` has the
table of everything else that differs. Hotfix siblings share a target where the API the
mod uses did not move between them, which keeps it at 14 targets for 31 releases.

**Loom is selected per version by `dev.kikugie.loom-back-compat`.** Minecraft
below 26 is obfuscated and needs `fabric-loom-remap`; 26 and later ship
unobfuscated and use `fabric-loom`. The `1.17` line is pinned deliberately: the
1.18 line refuses to run on anything below a Java 25 JVM, which would impose Java
25 on the 1.21.11 target as well.

## 4. License: proprietary, source-available

The site is "all rights reserved", and the mod is distributed, so it has to say
under which terms. See [`LICENSE`](LICENSE): reading, auditing, building for
personal use and quoting the code are allowed; redistribution, forks and reuse are
not.

This is not a detail. Level 2 makes the mod handle the player's session token, and
the only honest argument for trusting it is that anyone can read the repository and
check. A repository with no license file is unusable even for someone who only
wants to audit it.

## 5. Naming

| Item | Value |
|---|---|
| Mod id | `mcskincreator` |
| Java package | `fr.clixmods.mcsc.mod` |
| Display name | MC Skin Creator |
| Jar base name | `mcskincreator` |

Artifacts are named `mcskincreator-<mod version>+mc<minecraft version>.jar`: the
mod version and the Minecraft version are different things and a compatibility
update is not a version bump.

The mod loads on **both sides** (`"environment": "*"` in `fabric.mod.json`) since it has a
server half, and says on Forge that neither side needs the other (`displayTest`): a server with
it lets every client in, and a client with it joins every server.

## 6. Versioning, branches and releases

Semantic versioning, and **the Minecraft version is never part of the mod
version**. They answer different questions: the mod version says what the mod
does, the `+mc…` suffix says which game it was built against. Adding a game
version is not a release of the mod.

The number is derived from conventional-commit subjects since the last stable tag
by `.github/scripts/next-version.sh`. Below `1.0.0`, a breaking change bumps the
minor — there is no major to bump. **`1.0.0` is cut by hand**, when the mod
actually edits and applies a skin, and never by a commit message.

Branches follow a trimmed Git Flow: `main` is stable, `develop` integrates,
`feature/*` and `fix/*` do the work. `release/*` and `hotfix/*` are deliberately
absent until there is a shipped version worth hotfixing. This is orthogonal to
Stonecutter: Git branches track work, Stonecutter tracks game compatibility, and
no branch ever stands for a Minecraft version.

Releases are cut **on merge**, not from a hand-pushed tag: pushing to `main`
produces a release, and the workflow creates the tag itself. `develop` produced a
pre-release on every merge until 0.5.1; nobody could tell which one to try, so now a
label on the pull request sends a build to the testers. This differs from the original wording of issue #15, which
assumed a tag as the trigger; the outcome it asked for — one artifact set per
release, no superfluous secret — is unchanged.

## 7. The interface

The mod brings the site's editor into the game. What it takes from the site is the
arrangement — three zones, every category in reach, the stack, the gestures. What it takes from Minecraft is the paint. The rules are in
[`INTERFACE.md`](INTERFACE.md); what belongs here is the three decisions that shaped
the code.

**Every surface is one of the game's own sprites.** The site hand-draws its panels,
slots and buttons out of bevels, because a web page has nothing else to build them
from. A mod does, and using them buys three things a copy cannot: the player already
knows what a Minecraft button and slot mean, a resource pack that restyles the game
restyles this screen with it, and a sprite that changes in a future version changes
here too. So the editor names no material colours, ships no GUI textures and draws no
icon the game does not already have. Where the game has no sprite for something the
site says with colour, it is said with the game's own words instead: a checkbox for a
yes, a selected tab for one choice of several, the right mouse button for a second
action. The mark is `assets/mcskincreator/icon.png` — the icon the mod already ships,
because there is one MC Skin Creator logo and a second one drawn for this screen
would drift from it.

**Drawing goes through one object.** 26.x replaced immediate-mode GUI drawing with a
render-state extraction pass: the graphics object changed name and so did its text
calls. Everything else the mod draws with turned out to be the same call on both
targets — `fill`, `blit`, `blitSprite`, the scissor stack, tooltips, `NativeImage`,
`DynamicTexture`, `TextureManager`, `Identifier`, `RenderPipelines`, and every input
event, all checked with `javap` against both jars. So `Canvas` wraps that one object
and is the only file in the interface that names a Minecraft version.

**The widgets are the mod's own, drawn with the game's sprites.** Half of these
controls — a line of the category list, an element thumbnail, a layer row — have no vanilla
equivalent to subclass, and the ones that do need behaviour vanilla's lack: a label
that scrolls when it is too long, a row whose actions are out of reach until it is
pointed at. What stays the game's is what the game is right about: its font, its GUI
scale, its sprites, the player model, and a focus ring a keyboard can walk. That last
one is not decoration — hovering exists with a mouse and not with a controller, and
the site reveals real functionality on hover, so whatever holds the focus draws as
whatever is hovered.

**The interface owns almost no pixels of its own.** The figure is drawn by the game
from a render state the mod fills in, the thumbnails are folded out of the category
atlases the API already serves, and the stack being edited is composed from those same
buffers by a library shared with the site (see below). One
texture is drawn from nothing: the stone grain under the panels, from deterministic
noise, because a tile generated from a function cannot go out of step with the palette
it is tinted by and a PNG of the same thing can.

The pictures of the ready-made stacks — the starter models and the outfits — go the
same way (`Composite`, `ReadyMadeSkins`): there are two hundred of them on screen at
once, and a request each is not a thing to ask of a service.
The catalogue offers two hundred and odd of them, and asking the server for two hundred
compositions to fill one panel is not a thing to do to a service, or to a player waiting
on it. The blend copies the server's, half rounded to even like the
`Uint8ClampedArray` the site composes into, so the picture is the one the stack will
actually produce. They are then a `CategorySprites` sheet like any other, so the library
draws them with the tile it already had.

The layer stack is the mod's, and it follows the server's format rather than
inventing a second one: the project validator is the authority on what a project is,
and two representations of the same thing would drift. `ProjectJson` writes it in one
method for that reason.

### The figure goes through the entity route, not the skin route

The game offers two ways to put a player in a GUI, and only one of them is the same
call on both targets. Checked with `javap` against both jars:

| | 1.21.11 | 26.2 |
|---|---|---|
| entity | `GuiGraphics#submitEntityRenderState(EntityRenderState, float, Vector3f, Quaternionf, Quaternionf, int, int, int, int)` | `GuiGraphicsExtractor#entity(…, Vector3fc, Quaternionfc, Quaternionfc, …)` |
| skin | `submitSkinRenderState(PlayerModel, …)` | `skin(Model.Simple, …)` |

The skin route changes the *type* of its first parameter — a `PlayerModel` is not a
`Model.Simple` — which is a real incompatibility rather than a rename. The entity
route differs only in the method name, so it costs one versioned comment in `Canvas`
and nothing anywhere else. It is also the more capable of the two: the scale is the
zoom, the translation is the pan, the quaternions are the tilt, and the animation
comes off the render state instead of having to be applied to a model by hand.

Two facts read out of the game rather than assumed, both of which the design rests on:

- **an `AvatarRenderState` is dispatched on its skin**, not on an entity type
  (`EntityRenderDispatcher#getRenderer`), and the skin's model type is what picks the
  classic or the slim renderer. So the figure can be drawn with no entity at all,
  which is what the title screen has;
- **a plain `new AvatarRenderState()` is already usable**: full-bright light, scale
  one, standing pose, empty hands, every overlay shown. That is why a fresh one is
  built each frame instead of one being kept and reset — a kept state is a list of
  fields to remember to clear, and the one forgotten leaves the last pose's crouch on
  the next pose.

The camera numbers themselves are vanilla's, from
`InventoryScreen#renderEntityInInventoryFollowsMouse`, down to the signs: the figure's
turn is `bodyRot` in degrees, the tilt is a quaternion multiplied into the base flip,
and the translation is applied *before* the rotation and so is unaffected by it —
positive y is down on screen. Every one of those is a chance to send the figure off
the side of the panel, and none of them can be checked in a screenshot.

### The local player is only drawn when they are the camera

The in-game view was first built the obvious way: borrow the game's camera, fly a
client-side marker around the character, let the game render the world. It showed an
empty world. The reason is a rule in `LevelRenderer.renderLevel`, and it is not
negotiable through any setting:

```java
if (entity instanceof LocalPlayer && camera.entity() != entity) continue;
```

**Your own character is drawn only while they are the camera entity.** Put the camera
anywhere else and they are skipped — and a camera that *is* them is either inside their
head (first person) or locked to vanilla's fixed third-person distance. Reaching past
that means injecting into the entity loop of the largest method in the renderer, which
is exactly the kind of second mixin this file argues against.

What this rules out is a *free* camera, not third person. Third person renders the
character because the camera is **detached**, not because it has moved: the camera entity
is still the player. So the in-game view is the game's own third person, and going round
the character is done by turning their view — the camera sits behind wherever they look —
with their body pinned so they keep facing the way they were. That is real game state:
yaw, pitch and body yaw are saved on the way in and put back on the way out, and in
multiplayer other people see the character turn. There is no zoom, because vanilla fixes
its own third-person distance and exposes no way to change it.

Compositing the figure over the world was tried in between, and it is why
`scene/SceneBackdrop` exists rather than being deleted: it is the right answer to a
different question. The in-game view shows the **real** character, which cannot be posed;
putting the live world *behind the workshop figure* is what keeps the animations, the
zoom and the pan available with a landscape behind them.

Two things had to stop painting over the world for this to be visible at all, and both
were hiding it completely rather than partly:

- **vanilla's screen backdrop.** `Screen.renderBackground` blurs what is behind and then
  lays the opaque tiled menu background over it. `SkinCreatorScreen` now overrides it to
  draw nothing — the editor has always painted its own backdrop, so the only thing lost
  is the blur;
- **the editor's own panels.** The first-person arm is drawn low and to the right, which
  is where the layers panel sat. Both side panels fold themselves away under a camera
  that overlays the game, and the player's own fold choice is put back on the way out.
  A game *backdrop* does not fold them: that is scenery, and taking the catalogue off
  the screen in the middle of picking from it would be a poor trade;
- **the game's own HUD.** The hotbar, the hearts and the crosshair are drawn over the
  world whether or not a screen is open. Hidden while a world camera holds, put back on
  release. The flag moved between the targets — `Options.hideGui` on 1.21.11,
  `Gui.hud.toggle()` behind `isHidden()` on 26.2 — and both are public, so it stays a
  rename rather than a reason for a mixin.

  **But one flag covers the HUD and the hand.** Both targets guard the
  `ItemInHandRenderer` call with the same boolean they guard the HUD with — read out of
  the bytecode of `GameRenderer.renderItemInHand` on both jars, not assumed. So hiding
  the HUD in the first-person view hid the arm, the one thing that view exists for, and
  the first version shipped keeping the HUD instead, because the alternative was keeping
  no arm.

  **That was the wrong half to give up**, and it is what `GuiMixin` is for. The flag is
  a setting the player owns — it is F1 — and it is now only used where the hand is
  unwanted too: a world backdrop, where it is exactly how the arm is got rid of.
  Everywhere else the drawing is skipped for the frame instead, which is the half of
  that flag the editor actually wanted. The two targets draw the HUD through different
  names but from the same class, so it stays one mixin with a versioned injection: 1.21.11
  cancels `Gui.render`, which is the HUD and nothing else, and 26.2 forces the first
  boolean of `Gui.extractRenderState` to false, because that one gates the HUD while the
  second gates the screen — cancelling there would take the editor with it.

### The head cannot be tilted away from the camera

The in-game orbit turns the character's view, and the head has to stay put while it does
— a head that swivels to follow the camera is the one thing that makes the view read as
a bug. Yaw is easy: pin `yHeadRot` and `yBodyRot` to where they were, and re-pin them
every tick, because a tick pulls the head back towards the view and the body after it.

Pitch is not, and cannot be: **the camera's pitch and the head's pitch are the same
field.** The camera reads `Entity.xRot` through `getViewXRot`; the model reads it off the
render state. Tilting one tilts the other. So the pitch is held level and the orbit is
horizontal only — a vertical drag does nothing in that view. The workshop camera, which
owns its own angles, keeps its tilt.

### The second mixin: posing a character who is in the world

The in-game view draws the real character inside the world, and that is exactly why the
animation chooser could not reach it: the workshop figure is a render state the mod
builds, and a character in the world is a render state the game extracts from a live
entity. There is nothing to hand over.

Two ways in, and they are not close. **Animating the entity** is real game state: written
every frame, sent to the server, seen by everybody on it, and left behind if the client
goes down between setting it and putting it back — somebody permanently crouched in
their own save. **Taking the render state on its way out** changes a picture, on one
client, for as long as one window is open; nothing leaves the machine and nothing
survives the window closing.

So `mixin/AvatarRendererMixin` injects at the return of
`AvatarRenderer#extractRenderState`, reads `scene/WorldPose`, and applies the pose when
the avatar being drawn is the one the editor is looking at. It clears the animation
fields first, because a state filled in from an entity arrives carrying whatever that
entity was really doing.

It pays for itself twice over: it is also what fixed the head. On the entity the camera's
pitch and the head's pitch are the same field, so tilting the view tilted the head — the
one thing that view must not do. On the render state they are two fields, so the head is
simply pinned and the vertical orbit came back.

Three things were checked rather than assumed, and the third is the one a future mixin
should copy: the method is public with the same signature on both targets (so no
Stonecutter directive, the repository's own test of whether a mixin is the right answer);
it has **three** overloads, so the injection spells out the full descriptor; and the
remap was read out of both built jars, where `extractRenderState(…Avatar;…F)V` comes out
as `method_62604(Lnet/minecraft/class_11890;Lnet/minecraft/class_10055;F)V` on 1.21.11 —
Loom rewrites the parameter types, not only the name.

### What a backdrop is, and what it is not

The world behind the workshop figure is a **backdrop**: the game draws the world, and the
figure is a GUI element drawn over it, after the world pass and after any shader pack has
had its say. It will not take world lighting, world shadows or shader effects, and
nothing short of rendering it inside the level pass would change that. The view that puts
the character *in* the world, shaders included, is the in-game one — which is the whole
reason both exist, and which now animates too, through the mixin above.

### The landscapes are in the jar, as JPEG

The nine landscapes are the site's own (`fonds/` in its repository, generated by the
project's author). The game and Java read no WebP, so the files could not be taken as
they are. Two ways were compared:

- **downloading them from the site when chosen** keeps the jar small, but `/fonds/` is not
  part of `/api/v1`: nothing promises those addresses stay, and they serve WebP anyway;
- **shipping them** costs every jar their weight, and works offline and for good.

They ship, in `assets/mcskincreator/backdrops/`, at 1280 pixels wide and JPEG quality 55:
950 kB for the nine, against 1.7 MB for the site's files, 1.3 MB at quality 75 and 4 MB as
256-colour PNG. Enlarged to a 1080p scene, that quality is hard to tell from the original.
A test keeps the total under 1 MB. To add or redo one, from the site's file:

```sh
convert <site's file>.webp -filter Lanczos -resize 1280x -strip -interlace JPEG \
    -sampling-factor 4:2:0 -quality 55 <id>.jpg
```

then name it in `SceneBackdrop` and in the three lang files.

### The editor pauses a single-player game

`isPauseScreen()` returned false, which nobody noticed while the scene was a figure on a
flat panel. It became obvious the moment a camera looked at the real world: mobs closing
in behind the editor while a hat was being chosen. Somebody editing a skin is not
playing, and the pause is not theirs to lose.

Screens tick regardless of the pause (checked against `Minecraft.tick`, where the
`screen.tick()` call sits outside the pause guard), so the composition, the search
debounce and the camera all keep running. What does stop is the character's own animation
— which is why the first-person swing plays out on a server and stands still at home.
That is the right way round: nobody wants to be eaten for the sake of a wave.

### Wearing the edit in the world, and why that is not level 1

The two in-game cameras are only worth having if the character is wearing what is
being drawn, and nothing else can put it there: the profile the client joined with
still describes the old skin. So `AppliedSkin` carries a second override beside the
one that follows an upload — the editor's own preview, on the local player, on this
client, for as long as the editor is open, through the same door and so through the
existing mixin.

It is a slice of level 1 above, which this file says is not built, and the warning
there still stands: a local override looks exactly like a real skin change. What
disarms it here is the scope, and the scope is the whole design — it lasts the window,
it is dropped in the screen's teardown so the game closing the editor ends it too,
nothing is sent anywhere, and nobody else sees it. It must not grow: a fitting room
that outlives its window is issue #11 and wants the interface work issue #11
describes.

## 8. Everything the mod asks of the site goes through `/api/v1`

The site's API answers under two prefixes, and they are not the same promise.
`/api/…` travels in the same jar as the site's own front end, changes with it on the
same day and guarantees nothing. `/api/v1/…` is a frozen contract: routes and fields
are added there, never removed or renamed, and a client compiled against it keeps
working. A mod is installed on somebody's machine and is a version — or ten — behind,
so it is the second one it calls, and only the second one.

That decides what the mod can be built on. Only the routes
that read or render are used: the catalogue and its atlases, the search, an element's
provenance, and the front view. The five routes of the saved-skin library are not: see
below.
The routes outside it are left alone even where they would be convenient — the
editor's autosave, the PNG import, the share image, the random draws, and the
`POST /credits` that would group the works of a whole stack in one call. The mod
groups them itself, out of the catalogue it already holds, rather than lean on a
route that may move. It draws its random skins the same way: `project/RandomSkin` is the
plan of the site's `RandomProjectService`, copied, so a change there is made here by hand.

**The project document is the site's, to the letter.** It is one shape everywhere:
written to the local library, and drawn as a standing figure
by `POST /thumbnails`. Its rules are the server's validator, and three of them are silent when
broken — the model is a `slim` boolean rather than a `model` string, a layer names
its element with `cat` and `preset`, and opacity and the adjustments are factors
rather than the whole percentages this mod's sliders work in. Writing them any other
way is refused with a 400 naming the path, which is how the first version of this
was found: nothing ever composed. `ProjectJson` is therefore the only place that
writes or reads a project, and it has a test per rule.

**The saved skins are local files, and only that.** The mod stores nothing on the
server: no `PUT /skins`, no `X-Client-Id`, no identifier drawn per installation. A skin
is `config/mcskincreator/skins/<id>.json` and its front view `<id>.png` beside it,
drawn once per version through `POST /thumbnails` (a render, not a store). Skins saved
on the server by earlier builds are not migrated; `config/mcskincreator-client.txt` is
no longer read and can be deleted.

## 9. The texture engine is a shared library, not a port

The calculation that turns a stack of layers into a 64x64 sheet already existed three
times over — the reference in JavaScript, the browser's TypeScript, and the server's
Java — held together by tests comparing them byte for byte. A fourth written here
would have been a fourth to watch, and the day one drifted the player would see one
skin in the game and another on the site. Half of it was already here: `Composite`
was a copy of the site's blend, down to rounding a half to even the way a
`Uint8ClampedArray` does.

So it was taken out of the site into `fr.clixmods.mcsc:mcsc-engine`, and the mod
depends on it. **Parity stops being a test and becomes the same bytecode.** The
library knows nothing of files, images, JSON or Minecraft — it is handed pixels and
gives back pixels — which is what lets its dependency tree be empty and lets it ride
inside this jar.

Two consequences, neither obvious from the build file:

- **composing happens in the game, not over HTTP.** `POST /textures` was one round
  trip per change, which a 300 ms debounce made tolerable for a burst of clicks and
  which was never going to work under a dragged slider. `Composite` does it in a
  fraction of a frame, so the preview simply follows the stack. What the API is still
  asked for is data: the catalogue, the atlases;
- **the library ships inside the mod jar** (`include`, Fabric's Jar-in-Jar). The
  player installs one file and never learns the library exists. Leaving that line out
  compiles and then crashes in game, which is why it has its own paragraph in
  `CLAUDE.md`.

The thumbnails went the same way: the 16x32 front view and the crops the library
frames with are the library's calls, not a second copy of them. What is left of
`FrontSprite` is the conversion between an atlas's bytes and the ARGB a texture is
uploaded from.

Colours are the part not done here: the catalogue the mod reads carries no colour
keys, so a layer holds only its hue, saturation and brightness. Recolouring an
element by its zone map is the same library call the site makes — it needs the
catalogue to carry the keys, which is issue #7's job, not another engine.

## 10. There is always a project in progress

The editor used to start empty on every opening and forget the stack on closing. It
now keeps one **project in progress**, which outlives the window: closing and reopening
the editor puts it back exactly as it was left. It lives in two places, for two
reasons. `config/mcskincreator-project.json` brings it back at once and offline. The
player's library, a folder on this machine, is where it can be *seen*: it is an entry of "My skins"
under its own identifier, marked as the project in progress, with no delete cross.
Edits are written down after a short debounce and on closing, and the entry's date
moves with them: it says when the project last changed.

**One project is one entry.** Nothing files a copy behind the player's back: exporting
a file or a front view, and applying to the account, write the project in progress
down and nothing more. A first version did file a copy on every export, and a library
of near-identical entries was the result. Keeping a version is the player's call, and
has its own button: every row can be **duplicated** (the copy is filed as "(copy)" and
not opened) and **renamed**; every row but the project in progress can be deleted.

What starts a new project:

- **The first opening.** The account's skin cannot be taken apart into layers, unless
  it *is* one of the catalogue's models. So its pixels are compared with every model's
  picture, composed locally from the atlases through `mcsc-engine` (section 9),
  and a match opens that model. Anything else starts from the plain skin
  (`skin-uni`), and the message says how to bring the account's own skin in: as one
  drawing layer, looked up by name in the import window.
- **"New"**, once a start has been chosen: the plain skin, a player's or a model. The
  project left behind stays in the library; a project nobody touched is reused rather than
  filed away.
- **"Random"**, which draws a skin and files it as "Random skin". The site detaches the
  draw from its saved skins and keeps it as a draft; here every project is an entry, so
  the first draw opens one and the next ones replace it for as long as it is exactly as
  it was drawn. A draw that was edited, renamed, exported, applied or opened again from
  the library is the player's, and is left alone.
- **The account changing elsewhere.** The file remembers a fingerprint of the skin the
  account wore the last time the mod looked. When the account now wears another one,
  the project in progress is kept in the library, a new one starts for the new skin as
  on a first opening, and a window says so. A skin the mod applied itself updates the
  fingerprint, so it is never taken for a change. A skin that cannot be read (offline, a
  default skin, a development account) is never taken for one either.

Opening a saved skin makes it the project in progress; the one being left is written
down first.

The account's skin is read from Mojang's public profile (`sessionserver.mojang.com`)
and its pixels from `textures.minecraft.net`, not from the running game: the game's
profile is the one it started with, and the question is whether the account has moved
since. Neither request carries the session token, which still goes to one address only
(section 1). The texture is only downloaded when its address is one the mod has not
already seen.

## 11. Exported pictures are drawn by the mod, not by the game

The avatars, the render, the turning GIF and its sheet of frames could have been taken off
the game: it already draws the figure in the scene. Both ways were weighed.

| | Taken from the game | Drawn by the mod |
|---|---|---|
| Game versions | four ways of drawing a figure in a menu between 1.20 and 26.4, each with its own off-screen target and read-back | one, with no game in it |
| Thread | the render thread, a frame of the GIF at a time | any |
| Transparency | the window's target has no alpha of its own to keep | a pixel is see-through or it is not |
| Size | the target's | any, a strip at a time |
| Test | needs a client and a GPU | reads the file back |
| Look | the game's own light, and no perspective | the site's light and lens |

The last line is the only one the game wins, and it is not worth the others: a player of 72
textured rectangles is a small thing to draw. Put side by side in a client, the two show the
same character from the same angle; the export is brighter and has some perspective, which is
how the site draws it. The poses are the site's angles, themselves the game's, so the
scene's names mean the same thing in both.

What follows from it:

- **`export/` imports nothing of Minecraft.** It runs on a thread of its own at the lowest
  priority, and never on the one that draws the game;
- **the flat avatars and the GIF encoder are the site's to the byte**, and a test holds them
  to it: `src/test/resources/site-exports.txt` was written by running the site's own
  `engine/avatar.ts` and `engine/gif.ts`. A change over there is a change here;
- **no AWT.** `ImageIO` could write the files, but it lives in `java.desktop`, which a
  Minecraft client has no reason to wake; it is what the tests read them with.

The site's landscape backdrops are left out: they are pictures, and the jar carries none.
