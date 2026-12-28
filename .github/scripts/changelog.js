/*
 * The changelog as the CI scripts read it: changelog/{en,fr,es}.md, the format of the
 * `changelog` skill, which the website reads too. The one place that knows the headings.
 */
'use strict';

const fs = require('fs');
const path = require('path');

const ROOT = path.resolve(__dirname, '..', '..');
const LANGS = ['en', 'fr', 'es'];
// In the order the files keep them.
const KINDS = ['new', 'improved', 'fixed'];
const HEADINGS = {
  en: { new: 'New', improved: 'Improved', fixed: 'Fixed' },
  fr: { new: 'Nouveautés', improved: 'Améliorations', fixed: 'Corrections' },
  es: { new: 'Novedades', improved: 'Mejoras', fixed: 'Correcciones' }
};
const UNRELEASED = { en: 'Unreleased', fr: 'Prochaine version', es: 'Próxima versión' };

const RELEASE = /^(\d+\.\d+\.\d+[^\s]*)\s*[—–-]\s*(\d{4}-\d{2}-\d{2})$/;
const IMAGE = /^\s+!\[([^\]]*)\]\((images\/[a-z0-9][a-z0-9._-]*\.(?:png|webp|jpe?g|gif))\)\s*$/;
// Discord and the stores load a picture from a public address: the file on main, where the
// release commit just landed.
const IMAGE_BASE = process.env.MOD_IMAGE_BASE
  || 'https://raw.githubusercontent.com/MC-Skin-Creator/mcskincreator-mod/main/changelog/images/';

const kindOf = (heading, lang) => KINDS.find(k => HEADINGS[lang][k].toLowerCase() === heading.toLowerCase()) || null;

/**
 * The versions of a changelog file, as written: [{ heading, version, date, sections:
 * [{ heading, kind, items: [{ text, image, alt }] }] }]. `version` is null for the Unreleased
 * section and undefined for a heading that is neither that nor a dated version; `kind` is null
 * for a heading the language does not have. A bullet's lines are joined.
 */
function parse(markdown, lang) {
  const releases = [];
  let release = null, section = null, item = null;
  for (const line of markdown.split(/\r?\n/)) {
    const h2 = /^##\s+(.+?)\s*$/.exec(line);
    const h3 = /^###\s+(.+?)\s*$/.exec(line);
    if (h2) {
      const dated = RELEASE.exec(h2[1]);
      release = { heading: h2[1], sections: [] };
      if (dated) Object.assign(release, { version: dated[1], date: dated[2] });
      else if (h2[1].toLowerCase() === UNRELEASED[lang].toLowerCase()) Object.assign(release, { version: null, date: null });
      releases.push(release);
      section = item = null;
    } else if (h3) {
      section = release && { heading: h3[1], kind: kindOf(h3[1], lang), items: [] };
      if (section) release.sections.push(section);
      item = null;
    } else if (/^-\s+/.test(line) && section) {
      item = { text: line.replace(/^-\s+/, '').trim(), image: null, alt: null };
      section.items.push(item);
    } else if (item && IMAGE.test(line)) {
      [, item.alt, item.image] = IMAGE.exec(line);
    } else if (item && /^\s+\S/.test(line)) {
      item.text += ' ' + line.trim();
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
const entries = release => release ? release.sections.flatMap(s => s.items.map(i => ({ kind: s.kind, ...i }))) : [];

module.exports = { ROOT, LANGS, KINDS, HEADINGS, UNRELEASED, IMAGE_BASE, parse, read, entries };
