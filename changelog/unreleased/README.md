# Entries for the next release

Each change a player notices gets a file of its own here, in every language of the changelog,
instead of a bullet written into `changelog/<code>.md`. Two pull requests then never touch
the same lines, and never conflict over the changelog.

Name the file after the change (`size-menu.md`, or the branch's name), and write:

```
kind: new

en: Added a *Size* menu to the top bar, to make the editor bigger or smaller.

fr: Ajout d'un menu *Taille* dans la barre du haut, pour agrandir ou réduire l'éditeur.

de: Neu: ein Menü *Größe* in der oberen Leiste, das den Editor größer oder kleiner macht.

es: ...
```

- `kind`: `new`, `improved` or `fixed` (*New*, *Improved*, *Fixed* in the changelog);
- then one line per language of `changelog/languages.json`, every one required: `en`, `fr`, `de`,
  `es`, `it`, `pt_br`, `pl`, `tr`, `ru`, `uk`, `zh_cn`, `zh_tw`, `ja`, `ko`. Each is the bullet, without its leading `- `
  and without a bold title, as the `changelog` skill says to write it. A line that names no
  field carries the one above on.

One file is one bullet: a change with two entries has two files. A bullet with a screenshot
(`changelog/images/`) has it on a line of its own under each language, the same file with a
translated alt text:

```
en: Added *My skins*, which keeps every skin you make in one place.
  ![The My skins screen with three saved skins](images/my-skins.webp)
```

The release puts the files under the version it dates, in the order of their names within each
heading, and deletes them. See them as they will read, in any language:

```
node .github/scripts/changelog-notes.js unreleased en
```

`node .github/scripts/changelog-check.js origin/develop` checks them, as the CI does.

## A branch started before these files

A branch that wrote its entries into `changelog/<code>.md` moves them here with one command, run
on the branch **before** merging `develop` into it. It is taken from `develop`, since the branch
does not have it yet:

```
git fetch origin && d=$(mktemp -d) && git archive origin/develop .github/scripts changelog/languages.json | tar -x -C "$d" && node "$d/.github/scripts/changelog-split.js" origin/develop
```

The languages the branch had not written are left empty: fill them in, the check names them. Read
what it prints and the files it writes (rename one whose name reads badly), commit
`changelog/`, then merge the base right after: `changelog/<code>.md` no longer conflicts. In a shallow
clone, run `git fetch --unshallow origin` first.

The argument is the branch the pull request targets. For a pull request on top of another, give
that one (`origin/feature/accessories`), once it has moved its own entries and merged `develop`.

An entry the branch only reworded is reworded where the base has it, in the languages the branch
wrote: the script names the others, to reword too. If it was released in the
meantime, the script leaves the released words and says so: write what changed as an entry of
its own.
