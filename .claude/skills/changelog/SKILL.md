---
name: changelog
description: Write or update the mod's user-facing changelog (the entry files of changelog/unreleased/, and changelog/<code>.md in each of its 14 languages). Use whenever a task adds, fixes or improves something a player can see or feel in the game, before opening the pull request, or when asked to write the changelog, prepare a release or correct an entry.
---

# The changelog

It is written for **the players who use the mod**, not for developers and not for
the author. **A new entry is a file of its own in `changelog/unreleased/`**, with every
language of `changelog/languages.json` in it: English (the reference) and French first, then
the twelve others (*Other languages*). The release puts these files under the version it dates
in each `changelog/<code>.md`, and deletes them: **never write a new bullet into those**. They carry the same versions, the same headings and
the same number of bullets, in the same order: rewording an entry touches all of
them. The website shows `en.md`, `fr.md` and `es.md` on its changelog page (the "Mod"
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

An entry, `changelog/unreleased/rename-skins.md`, named after the change (the README there
has every field):

```
kind: new

en: Added renaming and duplicating in *My skins*.

fr: Ajout du renommage et de la duplication dans *Mes skins*.

de: Neu: Umbenennen und Duplizieren in *Meine Skins*.

es: ... (one line for each of es, it, pt_br, pl, tr, ru, uk, zh_cn, zh_tw, ja, ko)
```

What the release makes of them, in `changelog/en.md`:

```
# MC Skin Creator — Mod changelog

## 0.4.1 — 2026-09-30

### New
- Added renaming and duplicating in *My skins*.

### Improved
### Fixed
```

- `kind` is `new`, `improved` or `fixed`. One file is one bullet: two entries, two files.
- In `changelog/<code>.md`, newest version first; `## <version> — <YYYY-MM-DD>`. Headings in this
  order: New, Improved, Fixed. Each language's words are in
  `changelog/languages.json`. An empty heading is omitted. Within one, the
  entries follow the order of their file names.
- A `## Unreleased` section (in each language's word) holds entries written
  before the entry files: the release takes them too. Nothing is added to it.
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

## Other languages

English and French are written first, as above; every other language translates them, with the
same facts, the same number of sentences and nothing added.

- **The mod's own words.** Buttons, panels and windows take the name of
  `assets/mcskincreator/lang/<locale>.json` (the `locale` of `languages.json`), exactly and never
  inflected. While the mod does not ship a language, take the name that language's
  `changelog/<code>.md` already uses.
- **The game's own words.** Title screen, GUI Scale, skin and the like are vanilla Minecraft's in
  that language (*Ekran tytułowy*, *界面尺寸*, *スキン*): its `minecraft/lang/<locale>.json` has them.
- Read the latest versions of that `changelog/<code>.md` for its register and its vocabulary, and
  keep them: how it opens a bullet ("Neu: ...", "... behoben"), and how it addresses the player.
- Names of mods, loaders, versions, `code` spans and "Bare Bones" stay as they are.

## Screenshots

An entry can carry **one** screenshot, on a line right below it, in each language:

```
en: Added *My skins*, which keeps every skin you make in one place.
  ![The My skins screen with three saved skins](images/my-skins.webp)
```

- The file lives in `changelog/images/`, **flat**, shared by every language: no version in
  the path (the entry files go at release, the images stay). The alt text **is translated**,
  and every screenshot has one. Every language cites the same image.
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
derives it from the commit types. Write the entry file and stop: on a stable release,
`release.yml` puts the entries under `## X.Y.Z — <date>` in every `changelog/<code>.md`
(`changelog-release.js`) and announces it on Discord (`announce-discord.js`). Never invent a
number and never date a section by hand — a pull request that did would be announced under
the wrong version.

## Before opening the pull request

1. `node .github/scripts/changelog-check.js origin/develop` passes: the entry files and all
   their languages, no bold title, every image there, nothing added to
   `changelog/<code>.md`. CI runs it on every pull request.
2. Read the entries as they will be published, in each language:
   `node .github/scripts/changelog-notes.js unreleased en`.
3. A branch that wrote its entries into `changelog/<code>.md` moves them first, with the command of
   `changelog/unreleased/README.md`.
4. Nothing internal slipped in: read each bullet and ask the question above.
5. Changelog files are `.md`, so they never trigger a release by themselves
   (`paths-ignore` in `release.yml`) — that is intended.

## What this skill learns

When the author corrects an entry or a writing habit, **the rule is filed here, in
the same change as the correction** — not only in the entry that was corrected.
