# MC Skin Creator — Mod changelog

## Unreleased

### New
- Added 3D hats: a Santa hat, an elf hat and reindeer antlers, worn on top of the skin. Choose one and its colours above the layers; once you apply the skin you see it on yourself in game.
- Added seeing each other's 3D hats in multiplayer, on a server that has the mod installed too. You can turn off *Others' 3D hats* above the layers. Players without the mod can still join that server, and on a server without it only you see your hat.
- Added the site's four styles above the library and in *Models*: *Classic*, *Bare Bones*, *Gradient* and *Gradient +*. Items, outfits, models and the search follow the one you choose.
- Added importing a skin from a PNG file: drop it on the game window while the editor is open, or put it in the import folder. It opens as a new skin in *My skins*, or goes on top of the current one as a layer.
- Imported skins can be 64 by 64, the old 64 by 32 format, or an enlarged version of either. The editor works out whether the arms are classic or slim, and you can change it.
- Added a *Random* button above the layers, which dresses a character at random in the style you chose. The skin you were editing stays in *My skins*, and a random skin you leave untouched is replaced by the next one.
- Added *Save an avatar*: a square profile picture of your skin in sixteen styles, flat or in 3D, on a transparent, plain or gradient background. Two of them can be saved as a moving GIF.
- Added *Save a render*: the whole character as a PNG of up to 1536 by 2048 pixels, in the pose and at the angle you choose.
- Added *Save a turning GIF*: your character turning on the spot, on a loop.
- Added *Save a rotation sheet*: every frame of the turn on a single PNG.
- Added looking up another player's skin: type their name, their UUID or the address of a skin image in the import window. The skin opens as a new skin in *My skins*, or goes on top of the current one as a layer. It never changes your Minecraft account by itself.
- Added resizable panels: drag the inner edge of the *Library* or of the *Layers* to change its width, and double-click it for the original one. The *Library* shows more or fewer elements per row, and the widths are kept after a restart.
- Added the website's nine landscapes to the scene's *Backdrop*: meadow, snow, cherry trees, jungle, canyon, lagoon, cave, swamp and inferno.
- Added a colour picker for the plain *Backdrop*.
- Added two poses, *Waving* and *T-pose*, in the editor, in the in-game view and in the exported pictures.
- Added a *.json* button in *My skins* that saves the skin being edited as a project file, with its layers, colours and settings. The website opens it too.
- Added opening a `.json` project saved here or on the website, by dropping it on the game window or from the import folder. It becomes a new skin in *My skins*, and you are told when one of its elements is no longer in the library.
- Added drawing on the skin's texture: a pencil, an eraser, a paint bucket, an eyedropper, lines, rectangles and a shade tool, with brush sizes, a left/right mirror and the colours you used last. Choose *Texture* or *Both* as the view, and zoom in with the wheel.
- Added painting straight on the character in 3D, in the *Both* view. *Outer only* and *Inner only* keep the brush to the clothes or to the skin under them.
- Added a colour picker for the colours of the elements, the brush and the *Backdrop*: a square to pick a shade by eye, a bar to change the hue, and the colours you used lately. It opens beside the character, so you see the colour change on your skin as you choose it.
- Added a *Size* menu to the top bar, to make the editor bigger or smaller without touching the game's GUI Scale. *Auto* follows your window.
- Added showing your new skin to the other players right away, without reconnecting, on a server that has the mod too. It is optional: players without the mod can still join that server, and they see the new skins as well.
- Added the `/mcskincreator refresh` command on such a server, for when you change your skin somewhere else.
- Added *Automatic skins* in *My skins*: your skin changes by itself at night, in armour, when you are hurt or hungry, when it rains, under water, on fire, in the Nether or in the End. Only you see the changes, unless you choose to show them.
- Added *Show my automatic skins to the others* in *Automatic skins*: on a server that has MC Skin Creator, the players who have it too see your skin change. *See the other players' automatic skins* turns off theirs.
- Added a *Back* button at the left of the top bar, which leaves the editor as Esc does.
- Added a *New skin* panel, opened by *New*: start from a blank body, from a player's skin by typing their name, UUID or the address of a skin image, or from one of the *Models*. Pointing at a start shows it on the character, and the players you load stay in the list. The skin you were editing stays in *My skins*.

### Improved
- Layers can now go in any order, a hat under the hair for instance: they are no longer grouped by body part. Your saved skins look exactly the same.
- A new element or outfit now goes just above the selected layer, instead of always on top. With no layer selected, it still goes on top.
- Choosing one of the *Models* now creates a new skin in *My skins*, under the model's name. The skin you were editing stays as it was.
- A folded panel now shows its name down a thin bar. Click anywhere on the bar to open it again.
- The library shows each item once instead of four times, and the editor uses much less memory once *Models* is open.
- Pointing at a skin in *Models* or *My skins* now shows it on the character, with its layers beside it. Both now open on the left instead of over the character, which you can still turn and zoom.
- Text fields now accept pasted text.
- The editor now remembers your *Backdrop*, and lets you choose it from the title screen too.
- The editor is easier to read: names, categories and settings are now written up to twice as large, and the editor grows with your window.
- Every category of the library is now in one list beside the elements, one click away, instead of two menus.
- The opacity, hue, saturation and brightness bars now take one line each, which leaves more room for the layers. Right-click a bar to reset it.
- The edges you drag to resize the *Library* and the *Layers* now show a small handle. It grows under the pointer, and the cursor becomes a double arrow.

### Fixed
- Fixed the editor's text fields ignoring everything you type: the library search, the name of a skin or of an export, and the colour code. (Minecraft 26.3 and later.)
- Fixed the library search missing names with accents until the server answered: typing `chatains` finds "Châtains" right away.
- Fixed *Undo* and *Redo* leaving the *Layers* panel as it was: settings or colours changed right after could be lost.
- Fixed *Undo* staying greyed out after hiding a layer or moving a slider.
- Fixed nine colours showing an internal name such as `icing` or `web` instead of a label in the colour settings, on the pieces of the Halloween, Christmas and Deep freeze collections.
- Fixed the credits of Minecraft's default skins, such as Steve and Alex, saying they are not published here.
- Fixed the library search leaving matches out when there were more than 500.
- Fixed the preview of an item or an outfit going away when you moved the mouse back to the one before.
- Fixed a skin tone hiding the clothes while you point at it in the library.
- Fixed controls overlapping or missing around the preview in small windows.
- Fixed the wrong GUI Scale coming back after resizing the window with the editor open.
- Fixed texts of the editor showing through its windows, such as *Backdrop* over *Save an avatar*. (Minecraft 1.21.5 and earlier.)
- Fixed the *+* button of the *Layers* doing nothing when the *Library* was already open: it now adds an empty drawing layer above the selected one, and shows the texture to draw on.

## 0.6.0 — 2026-12-26

### New
- Added support for Minecraft 26.4 and 26.4.1, on Fabric, Quilt, NeoForge and Forge.

### Fixed
- Fixed a warning screen before the title screen, and the mod's text and menu button missing on some Minecraft versions. (Forge.)
- Fixed the game crashing while loading the mod. (Forge on Minecraft 1.20.6.)
- Fixed Quilt refusing to load the mod. (Minecraft 26.1 and later.)

## 0.5.0 — 2026-10-01

### New
- Added Quilt support, on every supported Minecraft version.
- Added Forge support, on every supported Minecraft version.
- Added support for every Minecraft release from 1.20 to 26.3.

## 0.4.1 — 2026-09-30

### New
- The mod is now on CurseForge too: every stable release is published there as well as on Modrinth.

## 0.4.0 — 2026-09-30

### New
- Added NeoForge support, on every supported Minecraft version.
- Added support for Minecraft 1.21.10, 26.1 and 26.3.

### Fixed
- Fixed the editor ignoring left clicks. (Minecraft 26.3.)

## 0.3.0 — 2026-09-29

### Improved
- Your saved skins now stay on your computer and are no longer shared across machines.

## 0.2.0 — 2026-09-29

### New
- Added a *Skin Creator* button to the title screen and the pause menu. It turns square on small screens.
- Added automatic saving: your project in progress is still there when you reopen the editor.
- Added renaming and duplicating in *My skins*, which now keeps a single entry per project.
- Added a *Copy* button to the skin credits, which now explain in plain words who to credit.
- Added the game's click sound to the editor's buttons.

### Improved
- The *Export* window now puts applying the skin to your account first, and sends it in the background.
- Opening the *Starter models* window no longer makes the game stutter.
- The catalogue loads faster, uses less data and is remembered between launches.
- The view is now chosen next to the camera and the pose, and the button that swung your arm in the in-game view is gone.

### Fixed
- Fixed outfit previews showing on the pink default skin. A hovered outfit now appears over the skin you are editing.
- Fixed layers having no way to change their colours in the *Layers* panel.
- Fixed the delete button in *My skins* opening the skin instead of deleting it. It now asks you to confirm first.
- Fixed a layer blinking on the character after the pointer left its row.
- Fixed a skin's picture in *My skins* not changing after you edited the skin.
- Fixed the category title repeated above a single category in the library.
