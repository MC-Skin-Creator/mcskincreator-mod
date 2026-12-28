# MC Skin Creator — Mod changelog

## Unreleased

### New
- Added drawing on the skin's texture: a pencil, an eraser, a paint bucket, an eyedropper, lines, rectangles and a shade tool, with brush sizes, a left/right mirror and the colours you used last. Choose *Texture* or *Both* as the view, and zoom in with the wheel.
- Added painting straight on the character in 3D, in the *Both* view. *Outer only* and *Inner only* keep the brush to the clothes or to the skin under them.
- Added importing a skin from a PNG file: drop it on the game window while the editor is open, or put it in the import folder. It opens as a new skin in *My skins*, or goes on top of the current one as a layer.
- Imported skins can be 64 by 64, the old 64 by 32 format, or an enlarged version of either. The editor works out whether the arms are classic or slim, and you can change it.

### Improved
- Layers can now go in any order, a hat under the hair for instance: they are no longer grouped by body part. Your saved skins look exactly the same.
- Choosing one of the *Models* now creates a new skin in *My skins*, under the model's name. The skin you were editing stays as it was.
- A folded panel now shows its name down a thin bar. Click anywhere on the bar to open it again.

### Fixed
- Fixed the library search missing names with accents until the server answered: typing `chatains` finds "Châtains" right away.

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
