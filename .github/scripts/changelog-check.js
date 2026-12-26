#!/usr/bin/env node
/*
 * Checks changelog/{en,fr,es}.md, which the website and the release read: the three files
 * hold the same versions, headings, bullets and pictures in the same order, in the format of
 * the `changelog` skill. With the pull request's base, checks as well that a version already
 * released gained no entry (a branch started before a release keeps its bullets where the
 * Unreleased section was, now dated) and that nobody dated one by hand.
 *
 *   node .github/scripts/changelog-check.js [<base ref>]
 */
'use strict';

const fs = require('fs');
const path = require('path');
const { execFileSync } = require('child_process');
const { ROOT, LANGS, KINDS, HEADINGS, UNRELEASED, parse, entries } = require('./changelog');

const name = release => release.version === null ? 'Unreleased' : release.version;

/** What is wrong with the three files: { en: text, fr: text, es: text }, and the pictures there are. */
function problems(texts, pictures) {
  const errors = [];
  const files = {};
  for (const lang of LANGS) {
    const file = 'changelog/' + lang + '.md';
    const releases = files[lang] = parse(texts[lang], lang);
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
      errors.push(file + ': its versions are not en.md\'s, in the same order.');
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
      errors.push(where + 'already released, it gains no entry: put it under "## ' + UNRELEASED[lang] + '".');
    } else if (!was && !released(release.version)) {
      errors.push(where + 'the release dates the section, nobody does it by hand: "## ' + UNRELEASED[lang] + '".');
    }
  }
  return errors;
}

module.exports = { problems, touched };

if (require.main === module) {
  const base = process.argv[2];
  const git = (...args) => execFileSync('git', args, { cwd: ROOT, encoding: 'utf8', stdio: ['ignore', 'pipe', 'ignore'] });
  const texts = Object.fromEntries(LANGS.map(l => [l, fs.readFileSync(path.join(ROOT, 'changelog', l + '.md'), 'utf8')]));
  const folder = path.join(ROOT, 'changelog', 'images');
  const errors = problems(texts, fs.existsSync(folder) ? fs.readdirSync(folder) : []);
  if (base) {
    // A base that cannot be read must fail, never pass for a changelog nobody touched.
    git('rev-parse', '--verify', base + '^{commit}');
    const tagged = version => {
      try { git('rev-parse', '--verify', 'refs/tags/v' + version); return true; } catch (e) { return false; }
    };
    for (const lang of LANGS) {
      errors.push(...touched(lang, git('show', base + ':changelog/' + lang + '.md'), texts[lang], tagged));
    }
  }
  for (const e of errors) console.log('::error::' + e);
  if (!errors.length) console.log('The changelog is in order.');
  process.exit(errors.length ? 1 : 0);
}
