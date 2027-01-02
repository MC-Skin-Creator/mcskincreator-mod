#!/usr/bin/env node
/*
 * Checks changelog/<code>.md, one file for each language of changelog/languages.json, which
 * the website and the release read: they hold the same versions, headings, bullets and pictures in the same order, in the format of
 * the `changelog` skill. Checks the entries waiting in changelog/unreleased/ too, one file each
 * in every language. With the pull request's base, checks as well that a new entry is such a
 * file and not a bullet of these, that a version already released gained none (a
 * branch started before a release keeps its bullets where the Unreleased section was, now
 * dated) and that nobody dated one by hand.
 *
 *   node .github/scripts/changelog-check.js [<base ref>]
 */
'use strict';

const fs = require('fs');
const path = require('path');
const { execFileSync } = require('child_process');
const { ROOT, LANGUAGES, LANGS, KINDS, HEADINGS, UNRELEASED, parse, entries } = require('./changelog');
const { FOLDER, files: entryFiles, filesAt, parseFiles } = require('./changelog-fragments');

const SPLIT = 'see changelog/unreleased/README.md, which has the command that moves a branch\'s entries.';
const name = release => release.version === null ? 'Unreleased' : release.version;

/** What is wrong with the files, { en: text, fr: text, ... }, and the pictures there are. */
function problems(texts, pictures) {
  const errors = [];
  const files = {};
  for (const lang of LANGS) {
    const file = 'changelog/' + lang + '.md';
    const releases = files[lang] = parse(texts[lang], lang);
    if (!texts[lang].startsWith('# ' + LANGUAGES[lang].title + '\n')) errors.push(file + ' does not start with "# ' + LANGUAGES[lang].title + '".');
    const seen = new Set();
    releases.forEach((release, i) => {
      if (release.version === undefined) {
        errors.push(file + ': "## ' + release.heading + '" is neither "## ' + UNRELEASED[lang] + '" nor "## X.Y.Z — YYYY-MM-DD".');
        return;
      }
      const where = file + ', ' + name(release) + ': ';
      if (seen.has(release.version)) errors.push(where + 'there twice.');
      seen.add(release.version);
      if (release.version === null && i > 0) errors.push(where + 'comes first.');
      let last = -1;
      for (const section of release.sections) {
        const rank = KINDS.indexOf(section.kind);
        if (rank < 0) {
          errors.push(where + '"### ' + section.heading + '" is not one of ' + KINDS.map(k => HEADINGS[lang][k]).join(', ') + '.');
        } else if (rank <= last) {
          errors.push(where + '"### ' + section.heading + '" is there twice or out of order (' + KINDS.map(k => HEADINGS[lang][k]).join(', ') + ').');
        }
        last = Math.max(last, rank);
        if (!section.items.length) errors.push(where + '"### ' + section.heading + '" is empty: leave it out.');
        for (const item of section.items) {
          if (/^\*\*/.test(item.text) && !/^\*\*[^*]+\*\* — \S/.test(item.text)) {
            errors.push(where + 'a bold title is followed by " — ": ' + item.text.slice(0, 60));
          }
          if (/!\[/.test(item.text)) errors.push(where + 'a picture goes on a line of its own, as images/<name>: ' + item.text.slice(-60));
          if (item.image && !item.alt.trim()) errors.push(where + item.image + ' has no alt text.');
          if (item.image && !pictures.includes(item.image.replace(/^images\//, ''))) errors.push(where + 'changelog/' + item.image + ' does not exist.');
        }
      }
    });
  }
  // Same shape as the English file, version by version.
  const shape = release => release.sections.map(s => s.kind + ' × ' + s.items.length).join(', ');
  const images = release => entries(release).map((e, i) => e.image && i + 1 + ':' + e.image).filter(Boolean).join(', ');
  for (const lang of LANGS.slice(1)) {
    const file = 'changelog/' + lang + '.md';
    const versions = l => files[l].map(name).join(' ');
    if (versions('en') !== versions(lang)) {
      // A release that came while a language was being added dates en.md alone.
      const list = l => files[l].map(name);
      const [lacks, extra] = [list('en').filter(v => !list(lang).includes(v)), list(lang).filter(v => !list('en').includes(v))];
      errors.push(file + ': its versions are not en.md\'s, in the same order'
        + (lacks.length ? '; to translate or to date: ' + lacks.join(', ') : '') + (extra.length ? '; not in en.md: ' + extra.join(', ') : '') + '.');
      continue;
    }
    files.en.forEach((release, i) => {
      const other = files[lang][i];
      if (shape(release) !== shape(other)) {
        errors.push(file + ', ' + name(other) + ': ' + (shape(other) || 'nothing') + ', where en.md has ' + (shape(release) || 'nothing') + '.');
      } else if (images(release) !== images(other)) {
        errors.push(file + ', ' + name(other) + ': not the pictures of en.md, under the same bullets.');
      }
    });
  }
  return errors;
}

/** What the pull request did to released versions: `released` says whether a version has its tag. */
function touched(lang, before, after, released) {
  const errors = [];
  const old = new Map(parse(before, lang).map(r => [r.version, r]));
  for (const release of parse(after, lang).filter(r => r.version)) {
    const where = 'changelog/' + lang + '.md, ' + release.version + ': ';
    const was = old.get(release.version);
    if (was && entries(release).length > entries(was).length) {
      errors.push(where + 'already released, it gains no entry. Write it as a file of its own: ' + SPLIT);
    } else if (!was && !released(release.version)) {
      errors.push(where + 'the release dates the section, nobody does it by hand. Write its entries as files: ' + SPLIT);
    }
  }
  return errors;
}

/** What is wrong with the entry files, { name: content }, and the pictures there are. */
function waiting(files, pictures) {
  const { fragments, errors } = parseFiles(files);
  return errors.concat(fragments.filter(f => f.en.image && !pictures.includes(f.en.image.replace(/^images\//, '')))
    .map(f => FOLDER + '/' + f.file + ': changelog/' + f.en.image + ' does not exist.'));
}

/** The bullets a pull request wrote under Unreleased, where the entry files go now. One reworded is no new one. */
function written(lang, before, after) {
  const unreleased = text => entries(parse(text, lang).find(r => r.version === null)).map(e => e.text);
  const all = text => new Set(parse(text, lang).flatMap(entries).map(e => e.text));
  const [old, now] = [all(before), all(after)];
  const added = unreleased(after).filter(t => !old.has(t));
  const gone = unreleased(before).filter(t => !now.has(t));
  return added.length > gone.length
    ? ['changelog/' + lang + '.md, Unreleased: ' + (added.length - gone.length) + ' entries written here. Each is a file of its own: ' + SPLIT]
    : [];
}

module.exports = { problems, touched, waiting, written };

if (require.main === module) {
  const base = process.argv[2];
  const git = (...args) => execFileSync('git', args, { cwd: ROOT, encoding: 'utf8', stdio: ['ignore', 'pipe', 'ignore'] });
  const absent = LANGS.filter(l => !fs.existsSync(path.join(ROOT, 'changelog', l + '.md')));
  if (absent.length) {
    console.log('::error::Missing: ' + absent.map(l => 'changelog/' + l + '.md').join(', ') + '. Every language of changelog/languages.json has its file.');
    process.exit(1);
  }
  const texts = Object.fromEntries(LANGS.map(l => [l, fs.readFileSync(path.join(ROOT, 'changelog', l + '.md'), 'utf8')]));
  const folder = path.join(ROOT, 'changelog', 'images');
  const pictures = fs.existsSync(folder) ? fs.readdirSync(folder) : [];
  const errors = problems(texts, pictures).concat(waiting(entryFiles(), pictures));
  if (base) {
    // A base that cannot be read must fail, never pass for a changelog nobody touched.
    git('rev-parse', '--verify', base + '^{commit}');
    const tagged = version => {
      try { git('rev-parse', '--verify', 'refs/tags/v' + version); return true; } catch (e) { return false; }
    };
    // A base without the folder predates the entry files: main until the release that brings
    // them, or a branch another one is stacked on. Its pull requests may hold older bullets.
    const files = Object.keys(filesAt(base)).length > 0;
    for (const lang of LANGS) {
      // A language the base does not have yet has nothing to compare with but the tags.
      const there = git('ls-tree', '--name-only', base, '--', 'changelog/' + lang + '.md').trim();
      const before = there ? git('show', base + ':changelog/' + lang + '.md') : '';
      errors.push(...touched(lang, before, texts[lang], tagged));
      if (files && there) errors.push(...written(lang, before, texts[lang]));
    }
  }
  for (const e of errors) console.log('::error::' + e);
  if (!errors.length) console.log('The changelog is in order.');
  process.exit(errors.length ? 1 : 0);
}
