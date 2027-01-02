#!/usr/bin/env node
/*
 * Moves the entries a branch wrote into changelog/<code>.md to files of
 * changelog/unreleased/, one each, the way entries are written now, and gives those the base's
 * text, so that they merge into it without a conflict. For a branch started before the
 * entry files. The branch does not have this script yet, so take it from develop:
 *
 *   git fetch origin && d=$(mktemp -d) && git archive origin/develop .github/scripts changelog/languages.json \
 *     | tar -x -C "$d" && node "$d/.github/scripts/changelog-split.js" origin/develop
 *
 * Run it on the branch, commit, and merge the base right after. The argument is the branch the
 * pull request targets (origin/develop by default), and it matters: for a pull request on top
 * of another, the entries of the one below stay its own.
 *
 * Only what the branch added moves. A language the branch did not write (the ones added
 * since) is left empty in the entry's file, for the check to name: translate it there. An entry
 * it reworded is reworded where the base has it, in these files or in its own, and is named;
 * one released since is left for its author.
 */
'use strict';

const { execFileSync } = require('child_process');
const fs = require('fs');
const path = require('path');
const { LANGS, parse, entries, bullet } = require('./changelog');
const { FOLDER, parseFiles, filesAt, write } = require('./changelog-fragments');

const words = text => new Set(text.toLowerCase().match(/[\p{L}\p{N}+]+/gu) || []);
/** How much of the shorter of two texts is in the other, from 0 to 1. */
function likeness(a, b) {
  const [x, y] = [words(a), words(b)];
  return [...x].filter(w => y.has(w)).length / (Math.min(x.size, y.size) || 1);
}

/** Every entry of { en, fr, ... } texts, the languages side by side: [{ version, kind, en: { text, image, alt, line, end }, fr, ... }]. A language with no text has empty entries. */
function rows(texts) {
  const here = LANGS.filter(l => texts[l]);
  const of = Object.fromEntries(here.map(l => [l, parse(texts[l], l)]));
  const shape = l => of[l].map(r => (r.version === null ? 'Unreleased' : r.version || r.heading) + ': '
    + r.sections.map(s => s.kind + ' × ' + s.items.length).join(', '));
  for (const lang of here) {
    const [en, other] = [shape('en'), shape(lang)];
    for (let i = 0; i < Math.max(en.length, other.length); i++) {
      if (en[i] !== other[i]) {
        throw new Error('en.md has "' + (en[i] || 'nothing') + '", and ' + lang + '.md "' + (other[i] || 'nothing')
          + '". Give the files the same entries first.');
      }
    }
  }
  return of.en.flatMap((r, v) => r.sections.flatMap((s, i) => s.items.map((_, j) =>
    Object.assign({ version: r.version, kind: s.kind }, ...LANGS.map(l => ({ [l]: of[l] ? of[l][v].sections[i].items[j] : { text: '', image: null, alt: null } }))))));
}

/** The languages two entries are both written in. */
const shared = (a, b) => LANGS.filter(l => a[l].text && b[l].text);
const identical = (a, b) => shared(a, b).every(l => a[l].text === b[l].text && a[l].image === b[l].image && a[l].alt === b[l].alt);
/** The same entry, reworded or not: one language at least kept its words. */
const same = (a, b) => shared(a, b).some(l => a[l].text === b[l].text);

/** A text with other bullets in place of some: [[the bullet there, the new one]]. */
function replace(text, bullets) {
  const lines = text.split('\n');
  // From the last one up, so that the lines of the others stay where they are.
  for (const [there, item] of [...bullets].sort((x, y) => y[0].line - x[0].line)) {
    lines.splice(there.line, there.end - there.line + 1, ...bullet(item).split('\n'));
  }
  return lines.join('\n');
}

/**
 * What the branch wrote. `now`, `tip` (the base today) and each of `forks` (where the branch
 * left the base) are { en, fr, ... } texts ('' for a file there is not), `waiting` the base's entry files, read, and
 * `elsewhere` the English words of entries that are not the branch's. Returns { texts: the
 * files to write, added: the entries to file, rewritten: the base's entry files the
 * branch words otherwise, reworded: those of these files, astray: [[before, after]] those
 * the base no longer has under Unreleased, removed }.
 */
function split(now, forks, tip, waiting, elsewhere = []) {
  const here = rows(now), base = rows(tip), was = forks.flatMap(rows);
  const known = [...was, ...base, ...waiting];
  const held = new Set([...base, ...waiting].map(e => e.en.text).concat(elsewhere));
  const mine = here.filter(b => !known.some(a => identical(a, b))
    && (was.some(a => same(a, b)) || !held.has(b.en.text)));
  const lost = was.filter((a, i) => !here.some(b => same(a, b)) && was.findIndex(b => same(a, b)) === i);

  // The branch's own words for an entry that was there: the closest first.
  const reworded = new Map();
  const pairs = mine.flatMap(b => was.filter(a => same(a, b) || lost.includes(a))
    .map(a => ({ a, b, like: same(a, b) ? 2 : likeness(a.en.text, b.en.text) })))
    .filter(p => p.like >= 0.6).sort((x, y) => y.like - x.like);
  for (const { a, b } of pairs) {
    if (!reworded.has(b) && ![...reworded.values()].includes(a)) reworded.set(b, a);
  }

  const result = { added: mine.filter(b => !reworded.has(b)), rewritten: [], reworded: [], astray: [] };
  const swaps = [];
  for (const [b, a] of reworded) {
    const filed = waiting.find(f => same(f, a));
    const written = base.find(e => e.version === null && same(e, a));
    if (filed) result.rewritten.push({ ...b, file: filed.file });
    else if (written) { swaps.push([written, b]); result.reworded.push(b); }
    else result.astray.push([a.en.text, b.en.text]);
  }
  result.texts = Object.fromEntries(LANGS.map(l => [l, replace(tip[l], swaps.filter(([, b]) => b[l].text).map(([there, b]) => [there[l], b[l]]))]));
  const taken = [...reworded.values()];
  result.removed = lost.filter(a => !taken.includes(a) && held.has(a.en.text)).map(a => a.en.text);
  return result;
}

/** A file name from an entry's words: "Added a *Size* menu to the top bar" -> size-menu-to-the-top-bar. */
function slug(text) {
  // Up to the first pause: what follows explains it.
  const full = text.split(/[:.,;(]/)[0].toLowerCase().normalize('NFD').replace(/[\u0300-\u036f'’]/g, '').replace(/[^a-z0-9]+/g, '-')
    .replace(/^-|-$/g, '').replace(/^(added|fixed)-/, '').replace(/^(a|an|the)-/, '');
  return (full.length > 48 ? full.slice(0, 49).replace(/-[^-]*$/, '') : full) || 'entry';
}

module.exports = { split, slug };

if (require.main === module) {
  const base = process.argv[2] || 'origin/develop';
  const run = (cwd, ...args) => execFileSync('git', args, { cwd, encoding: 'utf8', stdio: ['ignore', 'pipe', 'inherit'] });
  // The branch's repository, not this script's folder: it may run from a copy.
  const root = run(process.cwd(), 'rev-parse', '--show-toplevel').trim();
  const git = (...args) => run(root, ...args);
  const file = lang => 'changelog/' + lang + '.md';
  const at = ref => {
    const there = git('ls-tree', '--name-only', ref, '--', 'changelog/').split('\n');
    return Object.fromEntries(LANGS.map(l => [l, there.includes(file(l)) ? git('show', ref + ':' + file(l)) : '']));
  };
  const now = Object.fromEntries(LANGS.map(l => [l, fs.existsSync(path.join(root, file(l))) ? fs.readFileSync(path.join(root, file(l)), 'utf8') : '']));
  const commit = (...args) => { try { return git(...args).trim().split('\n'); } catch (e) { return []; } };
  const quit = message => { console.error(message); process.exit(1); };
  const forks = commit('merge-base', '--all', base, 'HEAD');
  if (!forks.length) quit('No commit in common with ' + base + '. In a shallow clone, run "git fetch --unshallow origin" first.');
  // What the branch has of develop must be on the base too: its entries would be lost here.
  const develop = commit('rev-parse', '--verify', '--quiet', 'refs/remotes/origin/develop').length ? 'origin/develop' : base;
  if (commit('merge-base', '--all', develop, 'HEAD').some(c => commit('rev-list', '-1', c, '^' + base).some(Boolean))) {
    quit('This branch holds commits of ' + develop + ' that ' + base + ' does not: merge ' + develop + ' into ' + base + ' first.');
  }
  const entriesAt = ref => parseFiles(filesAt(ref, root)).fragments;
  let result;
  try {
    const others = parse(at(develop).en, 'en').flatMap(entries).concat(entriesAt(develop).map(f => f.en)).map(e => e.text);
    result = split(now, forks.map(at), at(base), entriesAt(base), others);
  } catch (e) {
    quit(e.message);
  }

  const folder = path.join(root, FOLDER);
  const taken = new Set(Object.keys(filesAt(base, root)));
  fs.mkdirSync(folder, { recursive: true });
  for (const entry of result.added) {
    const name = slug(entry.en.text);
    let as = name + '.md';
    for (let n = 2; taken.has(as) || fs.existsSync(path.join(folder, as)); n++) as = name + '-' + n + '.md';
    fs.writeFileSync(path.join(folder, as), write(entry));
    console.log(FOLDER + '/' + as);
  }
  for (const entry of result.rewritten) {
    fs.writeFileSync(path.join(folder, entry.file), write(entry));
    console.log(FOLDER + '/' + entry.file + ' (an entry of ' + base + ' this branch rewords: keep this one when they conflict)');
  }
  // A language the branch does not have comes with the base.
  for (const lang of LANGS.filter(l => now[l])) fs.writeFileSync(path.join(root, file(lang)), result.texts[lang]);
  for (const entry of result.reworded) console.log('Reworded by this branch, left in changelog/<code>.md: ' + entry.en.text
    + (LANGS.some(l => !entry[l].text) ? '\n  TO DO, reword it after merging the base in: ' + LANGS.filter(l => !entry[l].text).join(', ') : ''));
  for (const text of result.removed) console.log('TO DO, this branch removed an entry: remove it from ' + base + '\'s again. ' + text);
  for (const [before, after] of result.astray) {
    console.log('TO DO, this branch rewords an entry released or reworded since: write what changed as an entry of its own.'
      + '\n  there:  ' + before + '\n  branch: ' + after);
  }
  const empty = LANGS.filter(l => [...result.added, ...result.rewritten].some(e => !e[l].text));
  if (empty.length) console.log('TO DO, translate these files, left empty in: ' + empty.join(', '));
  console.log(result.added.length + ' entries moved.');
}
