/*
 * The changelog as the CI scripts read it: changelog/<code>.md for each language of
 * changelog/languages.json, in the format of the `changelog` skill, which the website reads
 * too (en, fr and es).
 * The entries waiting for the next release are files of their own: changelog-fragments.js.
 */
'use strict';

const fs = require('fs');
const path = require('path');

const ROOT = path.resolve(__dirname, '..', '..');
// The languages, each with its file (changelog/<code>.md) and the words of its headings, and
// the ones the website, the stores and Discord show.
const LANGUAGES = JSON.parse(fs.readFileSync(path.join(ROOT, 'changelog', 'languages.json'), 'utf8'));
const LANGS = Object.keys(LANGUAGES);
const PUBLISHED = ['en', 'fr', 'es'];
// In the order the files keep them.
const KINDS = ['new', 'improved', 'fixed'];
const each = of => Object.fromEntries(LANGS.map(l => [l, of(LANGUAGES[l])]));
const HEADINGS = each(l => Object.fromEntries(KINDS.map((k, i) => [k, l.kinds[i]])));
const UNRELEASED = each(l => l.unreleased);

const RELEASE = /^(\d+\.\d+\.\d+[^\s]*)\s*[—–-]\s*(\d{4}-\d{2}-\d{2})$/;
const IMAGE = /^\s+!\[([^\]]*)\]\((images\/[a-z0-9][a-z0-9._-]*\.(?:png|webp|jpe?g|gif))\)\s*$/;
// Discord and the stores load a picture from a public address: the file on main, where the
// release commit just landed.
const IMAGE_BASE = process.env.MOD_IMAGE_BASE
  || 'https://raw.githubusercontent.com/MC-Skin-Creator/mcskincreator-mod/main/changelog/images/';

const kindOf = (heading, lang) => KINDS.find(k => HEADINGS[lang][k].toLowerCase() === heading.toLowerCase()) || null;

/**
 * The versions of a changelog file, as written: [{ heading, version, date, sections:
 * [{ heading, kind, items: [{ text, image, alt }] }] }], each with the lines it is on, counted
 * from 0 (`line`, and `end` for a bullet's last one). `version` is null for the Unreleased
 * section and undefined for a heading that is neither that nor a dated version; `kind` is null
 * for a heading the language does not have. A bullet's lines are joined.
 */
function parse(markdown, lang) {
  const releases = [];
  let release = null, section = null, item = null;
  for (const [n, line] of markdown.split(/\r?\n/).entries()) {
    const h2 = /^##\s+(.+?)\s*$/.exec(line);
    const h3 = /^###\s+(.+?)\s*$/.exec(line);
    if (h2) {
      const dated = RELEASE.exec(h2[1]);
      release = { heading: h2[1], line: n, sections: [] };
      if (dated) Object.assign(release, { version: dated[1], date: dated[2] });
      else if (h2[1].toLowerCase() === UNRELEASED[lang].toLowerCase()) Object.assign(release, { version: null, date: null });
      releases.push(release);
      section = item = null;
    } else if (h3) {
      section = release && { heading: h3[1], line: n, kind: kindOf(h3[1], lang), items: [] };
      if (section) release.sections.push(section);
      item = null;
    } else if (/^-\s+/.test(line) && section) {
      item = { text: line.replace(/^-\s+/, '').trim(), image: null, alt: null, line: n, end: n };
      section.items.push(item);
    } else if (item && IMAGE.test(line)) {
      [, item.alt, item.image] = IMAGE.exec(line);
      item.end = n;
    } else if (item && /^\s+\S/.test(line)) {
      item.text += ' ' + line.trim();
      item.end = n;
    } else if (!line.trim()) {
      item = null;
    }
  }
  return releases;
}

const fileOf = lang => path.join(ROOT, 'changelog', lang + '.md');

/** The versions of a language's file, none when it does not exist. */
const read = lang => fs.existsSync(fileOf(lang)) ? parse(fs.readFileSync(fileOf(lang), 'utf8'), lang) : [];

/** Every bullet of a version: [{ kind, text, image, alt }]. */
const entries = release => release ? release.sections.flatMap(s => s.items.map(({ text, image, alt }) => ({ kind: s.kind, text, image, alt }))) : [];

/** An entry as it is written in a file, its picture under it. */
const bullet = (item, address = item.image) => '- ' + item.text + (address ? '\n  ![' + item.alt + '](' + address + ')' : '');

/**
 * A version's sections as they are written in its file. `picture` gives the address of an
 * image (the one written by default), or null to leave it out.
 */
const render = (release, lang, picture = image => image) => release.sections.filter(s => s.kind && s.items.length)
  .map(s => '### ' + HEADINGS[lang][s.kind] + '\n' + s.items.map(i => bullet(i, i.image && picture(i.image))).join('\n'))
  .join('\n\n');

module.exports = { ROOT, LANGUAGES, LANGS, PUBLISHED, KINDS, HEADINGS, UNRELEASED, IMAGE, IMAGE_BASE, parse, read, entries, bullet, render };
