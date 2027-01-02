#!/usr/bin/env node
/*
 * Prints one released version's section of the changelog, as Markdown, for the Modrinth,
 * CurseForge and Nexus Mods pages. Prints nothing when the version has no section (a
 * release with nothing player-facing).
 *
 * "unreleased" prints what the next release will hold instead, for the testers' pre-releases:
 * the entry files of changelog/unreleased/, after what is still written under "Unreleased".
 *
 *   node .github/scripts/changelog-notes.js <version>|unreleased [language]
 *
 * The language is a code of changelog/languages.json (en by default).
 */
'use strict';

const { LANGS, IMAGE_BASE, read, render } = require('./changelog');
const { pending } = require('./changelog-fragments');

/** A version's sections as Markdown. A picture is on main only once released. */
const notes = (release, lang, pictures) =>
  render(release, lang, image => pictures ? IMAGE_BASE + image.replace(/^images\//, '') : null);

module.exports = { notes };

if (require.main === module) {
  const version = process.argv[2];
  const lang = process.argv[3] || 'en';
  if (!version || !LANGS.includes(lang)) {
    console.error('usage: changelog-notes.js <version>|unreleased [' + LANGS.join('|') + ']');
    process.exit(2);
  }
  const waiting = version === 'unreleased';
  const release = waiting ? pending(lang) : read(lang).find(r => r.version === version);
  const text = release ? notes(release, lang, !waiting) : '';
  if (text) process.stdout.write(text + '\n');
}
