/*
 * The changelog entries waiting for the next release: one file per entry in
 * changelog/unreleased/, every language in it, so that two pull requests never edit the same
 * lines of changelog/<lang>.md. The release puts them under the version it dates and deletes
 * them (changelog-release.js).
 *
 * A file, named after its change (changelog/unreleased/my-skins.md):
 *
 *   kind: new
 *
 *   en: Added *My skins*, which keeps every skin you make in one place.
 *     ![The My skins screen with three saved skins](images/my-skins.webp)
 *
 *   fr: Ajout de *Mes skins*, ...
 *     ![...](images/my-skins.webp)
 *
 *   de: ... and so on, for each language of changelog/languages.json
 *
 * kind is new, improved or fixed. The picture is optional, the same one in every language. A
 * line that names no field carries the one above on. Entries are listed in the order of their
 * file names, after the ones still written under "Unreleased" in changelog/<lang>.md.
 */
'use strict';

const fs = require('fs');
const path = require('path');
const { execFileSync } = require('child_process');
const { ROOT, LANGS, KINDS, IMAGE, read, entries } = require('./changelog');

const FOLDER = 'changelog/unreleased';
const FIELDS = ['kind', ...LANGS];

/** The entry of a file: { file, kind, en: { text, image, alt }, fr, ... }, and what is wrong with it. */
function parseFile(file, content) {
  const name = FOLDER + '/' + file + ': ';
  const fields = {}, errors = [];
  let current = null;
  for (const raw of content.split(/\r?\n/)) {
    const line = raw.trim();
    if (!line) continue;
    const field = /^([a-z_]+):\s*(.*)$/.exec(line);
    // With a space before it: IMAGE wants the line indented, which a file need not do.
    const picture = IMAGE.exec(' ' + line);
    if (field && FIELDS.includes(field[1])) {
      current = field[1];
      if (fields[current]) errors.push(name + '"' + current + ':" is given twice. One file holds one entry.');
      fields[current] = { text: field[2], image: null, alt: null };
    } else if (!LANGS.includes(current)) {
      errors.push(name + '"' + line.slice(0, 60) + '" is not one of ' + FIELDS.map(f => f + ':').join(', ') + '.');
    } else if (picture) {
      if (fields[current].image) errors.push(name + '"' + current + ':" has two pictures.');
      [, fields[current].alt, fields[current].image] = picture;
    } else {
      fields[current].text += (fields[current].text ? ' ' : '') + line;
    }
  }
  const entry = { file, kind: fields.kind ? fields.kind.text : '' };
  if (!KINDS.includes(entry.kind)) errors.push(name + '"kind:" must be ' + KINDS.join(', ') + '.');
  for (const lang of LANGS) entry[lang] = fields[lang] || { text: '', image: null, alt: null };
  const missing = LANGS.filter(l => !entry[l].text);
  if (missing.length) errors.push(name + missing.map(l => '"' + l + ':"').join(', ') + ' missing: every entry is written in every language of changelog/languages.json.');
  for (const lang of LANGS.filter(l => !missing.includes(l))) {
    const { text, image, alt } = entry[lang];
    const where = name + '"' + lang + ':" ';
    if (/^- /.test(text)) errors.push(where + 'starts with "- ": write the entry without it.');
    if (/^\*\*/.test(text)) errors.push(where + 'has a bold title: write one plain sentence, "Added ..." or "Fixed ...".');
    if (/\(#\d+/.test(text)) errors.push(where + 'names a pull request: leave its number out.');
    if (/!\[/.test(text)) errors.push(where + 'a picture goes on a line of its own, as images/<name>.');
    if (image && !alt.trim()) errors.push(where + image + ' has no alt text.');
    if (image !== entry.en.image) errors.push(where + 'does not have the picture of "en:".');
  }
  return { entry, errors };
}

/** The entries of a folder's files, { name: content }, in the order of their names: { fragments, errors }. */
function parseFiles(files) {
  const fragments = [], errors = [];
  const seen = new Map();
  for (const file of Object.keys(files).filter(f => f !== 'README.md').sort()) {
    if (!/^[^/]+\.md$/.test(file)) {
      errors.push(FOLDER + '/' + file + ' is not an entry: they are .md files, straight in this folder.');
      continue;
    }
    const { entry, errors: wrong } = parseFile(file, files[file]);
    if (entry.en.text && seen.has(entry.en.text)) wrong.push(FOLDER + '/' + file + ': the same entry as ' + seen.get(entry.en.text) + '.');
    seen.set(entry.en.text, file);
    fragments.push(entry);
    errors.push(...wrong);
  }
  return { fragments, errors };
}

/** The files of the folder, { name: content }. */
function files() {
  const folder = path.join(ROOT, FOLDER);
  if (!fs.existsSync(folder)) return {};
  return Object.fromEntries(fs.readdirSync(folder, { withFileTypes: true })
    .map(f => [f.name, f.isFile() ? fs.readFileSync(path.join(folder, f.name), 'utf8') : '']));
}

/** The same at a commit: none when it has no such folder. */
function filesAt(ref, cwd = ROOT) {
  const git = (...args) => execFileSync('git', args, { cwd, encoding: 'utf8', stdio: ['ignore', 'pipe', 'ignore'] });
  return Object.fromEntries(git('ls-tree', '-r', '-z', '--name-only', ref, '--', FOLDER + '/').split('\0').filter(Boolean)
    .map(f => [f.slice(FOLDER.length + 1), git('show', ref + ':' + f)]));
}

/** An entry as it is written in its file, `of` being { kind, en: { text, image, alt }, fr, ... }. A language it lacks is left empty. */
const write = of => 'kind: ' + of.kind + '\n' + LANGS.map(lang => '\n' + (lang + ': ' + of[lang].text).trimEnd() + '\n'
  + (of[lang].image ? '  ![' + of[lang].alt + '](' + of[lang].image + ')\n' : '')).join('');

/** The fragments the English Unreleased section does not already hold, word for word. */
function fresh(fragments, unreleased) {
  const written = new Set(entries(unreleased).map(e => e.text));
  return fragments.filter(f => !written.has(f.en.text));
}

/** An Unreleased section (or none) followed by fragments, kind by kind, as parse() gives a version. */
function merge(unreleased, lang, fragments) {
  const all = entries(unreleased).concat(fragments.map(f => ({ kind: f.kind, ...f[lang] })));
  return {
    version: null,
    date: null,
    sections: KINDS.map(kind => ({ kind, items: all.filter(e => e.kind === kind) })).filter(s => s.items.length)
  };
}

/** What the next release will hold in a language: what is written under Unreleased, then the files. */
function pending(lang) {
  const unreleased = l => read(l).find(r => r.version === null);
  return merge(unreleased(lang), lang, fresh(parseFiles(files()).fragments, unreleased('en')));
}

module.exports = { FOLDER, parseFile, parseFiles, files, filesAt, write, fresh, merge, pending };
