# MC Skin Creator — Mod changelog

## Unreleased

### New
- Added a *Size* menu to the top bar, to make the editor bigger or smaller without touching the game's GUI Scale. *Auto* follows your window.

### Improved
- The editor is easier to read: names, categories and settings are now written up to twice as large, and the editor grows with your window.
- Every category of the library is now in one list beside the elements, one click away, instead of two menus.
- The opacity, hue, saturation and brightness bars now take one line each, which leaves more room for the layers. Right-click a bar to reset it.
- Layers can now go in any order, a hat under the hair for instance: they are no longer grouped by body part. Your saved skins look exactly the same.
- Choosing one of the *Models* now creates a new skin in *My skins*, under the model's name. The skin you were editing stays as it was.
- A folded panel now shows its name down a thin bar. Click anywhere on the bar to open it again.

### Fixed
- Fixed the library search missing names with accents until the server answered: typing `chatains` finds "Châtains" right away.
- Fixed controls overlapping or missing around the preview in small windows.
- Fixed the wrong GUI Scale coming back after resizing the window with the editor open.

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
