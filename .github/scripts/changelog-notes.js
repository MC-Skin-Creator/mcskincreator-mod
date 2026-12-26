#!/usr/bin/env node
/*
 * Prints one released version's section of the changelog, as Markdown, for the Modrinth,
 * CurseForge and Nexus Mods pages. Prints nothing when the version has no section (a
 * release with nothing player-facing).
 *
 * "unreleased" prints what the next release will hold instead, for the testers' pre-releases.
 *
 *   node .github/scripts/changelog-notes.js <version>|unreleased [en|fr|es]
 */
'use strict';

const { LANGS, HEADINGS, IMAGE_BASE, read } = require('./changelog');

/** A version's sections as Markdown. A picture is on main only once released. */
function notes(release, lang, pictures) {
  return release.sections.filter(s => s.kind && s.items.length).map(s => '### ' + HEADINGS[lang][s.kind] + '\n'
    + s.items.map(i => '- ' + i.text + (pictures && i.image
      ? '\n  ![' + i.alt + '](' + IMAGE_BASE + i.image.replace(/^images\//, '') + ')' : '')).join('\n')).join('\n\n');
}

module.exports = { notes };

if (require.main === module) {
  const version = process.argv[2];
  const lang = process.argv[3] || 'en';
  if (!version || !LANGS.includes(lang)) {
    console.error('usage: changelog-notes.js <version>|unreleased [' + LANGS.join('|') + ']');
    process.exit(2);
  }
  const wanted = version === 'unreleased' ? null : version;
  const release = read(lang).find(r => r.version === wanted);
  const text = release ? notes(release, lang, wanted !== null) : '';
  if (text) process.stdout.write(text + '\n');
}
