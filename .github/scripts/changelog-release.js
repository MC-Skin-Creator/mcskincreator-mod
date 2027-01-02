#!/usr/bin/env node
/*
 * Dates the changelog for a release: the entries waiting in changelog/unreleased/, after the
 * ones still written under "Unreleased", become the section "## <version> — <date>" of
 * changelog/<code>.md, in every language of changelog/languages.json, and the entry files are
 * deleted.
 *
 *   node .github/scripts/changelog-release.js <version> [YYYY-MM-DD]
 *
 * Run by release.yml on a stable release, right before the version commit, so the dated
 * changelog is part of the tagged commit. A release with no entry (nothing player-facing) is
 * legitimate and leaves everything as it is, and a version already there is never touched
 * twice. Nothing is written when an entry cannot be read: the release stops instead of
 * losing it.
 */
'use strict';

const fs = require('fs');
const path = require('path');
const { ROOT, LANGS, UNRELEASED, parse, entries, render } = require('./changelog');
const { FOLDER, files, parseFiles, fresh, merge } = require('./changelog-fragments');

/** A language's file with the version dated, or the same text when nothing waits for it. */
function dated(text, lang, fragments, version, date) {
  const releases = parse(text, lang);
  const at = releases.findIndex(r => r.version === null);
  const unreleased = releases[at];
  const title = '## ' + version + ' — ' + date;
  if (!fragments.length && !entries(unreleased).length) return text;
  const lines = text.split('\n');
  if (!fragments.length) {
    // Written under Unreleased alone: the section is renamed, its text left as it is.
    lines[unreleased.line] = title;
    return lines.join('\n');
  }
  const unknown = unreleased && unreleased.sections.find(s => !s.kind);
  if (unknown) throw new Error('changelog/' + lang + '.md: "### ' + unknown.heading + '" under ' + UNRELEASED[lang] + ' is not a heading of the changelog.');
  // In place of the Unreleased section, or above the latest version without one.
  const next = releases[at + 1];
  const start = unreleased ? unreleased.line : next ? next.line : lines.length;
  const head = lines.slice(0, start).join('\n').trimEnd();
  const rest = next ? lines.slice(next.line).join('\n') : '';
  return head + '\n\n' + title + '\n\n' + render(merge(unreleased, lang, fragments), lang) + '\n' + (rest ? '\n' + rest : '');
}

module.exports = { dated };

if (require.main === module) {
  const version = process.argv[2];
  const date = process.argv[3] || new Date().toISOString().slice(0, 10);
  if (!/^\d+\.\d+\.\d+$/.test(version || '')) {
    console.error('usage: changelog-release.js <version> [YYYY-MM-DD]');
    process.exit(2);
  }
  const fileOf = lang => path.join(ROOT, 'changelog', lang + '.md');
  const texts = Object.fromEntries(LANGS.map(l => [l, fs.readFileSync(fileOf(l), 'utf8')]));
  if (LANGS.some(l => parse(texts[l], l).some(r => r.version === version))) {
    console.log(version + ' is already there: nothing to date.');
    process.exit(0);
  }
  const { fragments, errors } = parseFiles(files());
  if (errors.length) {
    for (const e of errors) console.log('::error::' + e);
    process.exit(1);
  }
  const waiting = fresh(fragments, parse(texts.en, 'en').find(r => r.version === null));
  // Every language before any is written: an error leaves the files as they were.
  const results = LANGS.map(l => [l, dated(texts[l], l, waiting, version, date)]);
  for (const [lang, text] of results) {
    if (text === texts[lang]) {
      console.log(lang + ': nothing waits for this release, nothing to date.');
      continue;
    }
    fs.writeFileSync(fileOf(lang), text);
    console.log(lang + ': ' + entries(parse(text, lang).find(r => r.version === version)).length + ' entries -> ' + version + ' — ' + date);
  }
  for (const f of fragments) fs.unlinkSync(path.join(ROOT, FOLDER, f.file));
  if (fragments.length) console.log(fragments.length + ' entry files deleted.');
}
