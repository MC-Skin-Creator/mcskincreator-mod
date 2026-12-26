---
name: changelog
description: Write or update the mod's user-facing changelog (changelog/en.md, fr.md, es.md). Use whenever a task adds, fixes or improves something a player can see or feel in the game, before opening the pull request, or when asked to write the changelog, prepare a release or correct an entry.
---

# The changelog

It is written for **the players who use the mod**, not for developers and not for
the author. Three files, one per language: `changelog/en.md` (the reference, written
first), `fr.md` and `es.md`. They carry **the same versions, the same headings and
the same number of bullets, in the same order**. A pull request that touches one
touches all three. The website shows these files on its changelog page (the "Mod"
tab), so the format below is a contract: do not improvise it.

## What goes in, and what never does

**In:** what a player sees or feels — a feature, a setting, an export, a supported
loader or Minecraft version, a bug fixed, the editor getting faster or smoother
(said in one plain sentence).

**Never in:**

- CI, release workflows, build scripts, Gradle, Stonecutter, dependencies, Mixins;
- documentation, `CLAUDE.md`, skills, the README, licences;
- refactors, tests, renames, anything internal;
- developer tooling of any kind.

Conventional-commit types give the first cut: `feat`, `fix` and `perf` are
candidates; `docs`, `chore`, `ci`, `test`, `refactor` and `build` almost never are.
A `build` or `ci` change enters only when a player gains something from it (a new
loader, a new store page), and is then written as that gain. When in doubt: *would a
player notice?* If not, it does not go in. A pull request with nothing visible adds
no entry, and says so.

## Format

```
# MC Skin Creator — Mod changelog

## Unreleased

### New
- Added renaming and duplicating in *My skins*.

## 0.4.1 — 2026-09-30
### Improved
### Fixed
```

- Newest version first; `## <version> — <YYYY-MM-DD>`. Work in progress goes under
  `## Unreleased` (`Próxima versión` / `Prochaine version` in the translations).
- Headings in this order: New, Improved, Fixed. Translations: `Nouveautés` /
  `Améliorations` / `Corrections`, and `Novedades` / `Mejoras` / `Correcciones`.
  **An empty heading is omitted.**
- One bullet is one change, understandable without context, written as *Voice* says. No bold
  title, no class names, no file names, no pull-request numbers.
- No emoji. `*Italics*` name a button, a panel or a window.
- A screenshot goes under its bullet: see "Screenshots".

## Voice

Short release notes, a list a player runs an eye down, in the style of Living Horizon's.

- **Verb first, one plain sentence**, two at most: the second is for a caveat or what replaces
  the old behaviour.
  - New: "Added ...".
  - Improved: what works differently now, in the present: "The catalogue loads faster ...".
  - Fixed: "Fixed ..." and the problem **as the player saw it**, never only the good state.
    Not "The delete button works" but "Fixed the delete button in *My skins* opening the skin
    instead of deleting it."
- **Where it applies goes last**, in brackets, as its own sentence: `(Minecraft 26.3.)`,
  `(Forge on Minecraft 1.20.6.)`.
- **Shorten the wording, never the facts.** Every condition and caveat stays; filler goes.
  Check the facts in the pull request the change came from, and never promise more than it does.
- The player's side, never the code's: no thread, cache, atlas or request.
- Calm and factual: no hype, no jokes. One bullet per problem, the most important first.
- A removal or a changed layout is an improvement, not a fix.
- **The game's own words.** Names of buttons, panels and windows are the ones of
  `assets/mcskincreator/lang/<locale>.json`, exactly. Minecraft's terms are vanilla's in that
  language: the title screen is *menu principal* in French and *menú principal* in Spanish.
- French opens with `Ajout de ...` / `Correction de ...` and says *vous*, *un skin*. Spanish
  opens with `Añadido/a ...` / `Corregido/a ...` and says *tú*, *una skin*.

| Before | After |
|---|---|
| **Button clicks** — the editor plays the game's button click when you press a button. | Added the game's click sound to the editor's buttons. |
| Mouse buttons work again on every supported Minecraft version. | Fixed the editor ignoring left clicks. (Minecraft 26.3.) |

A released version is reworded only when the author asks for it, and never gains an entry.

## Screenshots

A bullet can carry **one** screenshot, on an indented line right below it:

```
- Added *My skins*, which keeps every skin you make in one place.
  ![The My skins screen with three saved skins](images/my-skins.webp)
```

- The file lives in `changelog/images/`, **flat**, shared by the three languages: no version in
  the path (the `Unreleased` section is renamed at release, the images are not). The alt text
  **is translated**, and every screenshot has one. The three files cite the same images in the
  same order.
- Name: lowercase letters, digits, `.`, `_`, `-`, and a `png`, `webp`, `jpg` or `gif`
  extension — the website refuses any other name. **WebP**, about 900 px wide, under 300 KB
  (the website caps images at 2 MB).
- It shows the screen the bullet is about, taken in the game in **English** (it is shared). No
  identifiable player skin, no account name, no token, nothing personal: this repository is
  public and so are the pictures. Only visible new features deserve one; a fix almost never does.
- The website serves these pictures on its changelog page, and the first screenshot of a
  version illustrates the Discord message (loaded from `main` on GitHub).
- No local build is possible here: screenshots are taken by the author in the game and handed
  over, never faked.

## The version number

**Here the date is set by the workflow, not by hand** (the website's changelog is dated by hand
in its `develop` → `main` pull request: it has no release script). It is **not decided here, and
not dated here either.** `.github/scripts/next-version.sh`
derives it from the commit types. Write under `## Unreleased` and stop: on a stable release,
`release.yml` renames that section to `## X.Y.Z — <date>` in the three files
(`changelog-release.js`) and announces it on Discord (`announce-discord.js`). Never invent a
number and never date a section by hand — a pull request that did would be announced under
the wrong version.

## Before opening the pull request

`node .github/scripts/changelog-check.js origin/develop` checks points 1 and 3 below, the
headings and that no released version gained an entry; CI runs it on every pull request.

1. The three files have the same structure:
   `for f in en fr es; do echo $f $(grep -c '^## ' changelog/$f.md) $(grep -c '^### ' changelog/$f.md) $(grep -c '^- ' changelog/$f.md); done`
   — the three lines must print the same numbers.
2. No bullet starts with a bold title — this must print nothing:
   `grep -n '^- \*\*' changelog/*.md`
3. Every cited image exists in `changelog/images/` and the three files cite the same ones.
4. Nothing internal slipped in: read each bullet and ask the question above.
5. Changelog files are `.md`, so they never trigger a release by themselves
   (`paths-ignore` in `release.yml`) — that is intended.

## What this skill learns

When the author corrects an entry or a writing habit, **the rule is filed here, in
the same change as the correction** — not only in the entry that was corrected.
