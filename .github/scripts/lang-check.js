#!/usr/bin/env node
/*
 * Checks the language files of the mod against the English one, and lists what is missing:
 *
 *   node .github/scripts/lang-check.js            every language
 *   node .github/scripts/lang-check.js de_de      one language
 *
 * For each language: the keys it lacks, with the English text to translate; the keys English
 * does not have; the texts that do not take the same parameters; the empty ones; and the ones
 * still in English, unless SAME_AS_ENGLISH says that is how the language writes them.
 * Exits with 1 when it lists anything.
 */
'use strict';

const fs = require('fs');
const path = require('path');

const LANG = path.join(__dirname, '..', '..', 'src', 'main', 'resources', 'assets', 'mcskincreator', 'lang');
const ENGLISH = 'en_us';

/** Names, and words of no language: the same text everywhere. */
const SAME_EVERYWHERE = new Set([
  'Skin Creator', 'MC Skin Creator', 'Discord', 'X', 'Instagram', 'YouTube', '3D', '.json',
  'Bare Bones', 'Drops', 'x%s',
]);

/**
 * The words a language writes as English does, each checked by hand. A new text that reads the
 * same as in English is a text somebody forgot to translate, until it is added here.
 */
const SAME_AS_ENGLISH = {
  de_de: [
    'Outfits', 'Canyon', 'Inferno', 'Auto', 'Beta', 'Version %s', 'Community', 'Website',
    'Pose:', 'Transparent', 'Pixel', 'Cartoon', 'Original', 'Iris', 'Iris 2', 'Band', 'Horn',
    'Filter', 'Gold', 'Clip', 'Band 2', 'Propeller', 'Bandage',
  ],
  es_es: [
    'Base', 'Torso', 'beta', 'Auto', 'Beta', 'Pose:', 'Cartoon', 'Original', 'Iris', 'Iris 2',
    'Halo', 'Metal', 'Panel',
  ],
  fr_fr: [
    'Base', 'Saturation', 'Texture', 'Jungle', 'Canyon', 'T-pose', 'Auto', 'Version %s',
    'Rotation', 'Transparent', 'Cookie', 'Pixel', 'Cartoon', 'Source', 'Accent', 'Accent 2',
    'Accent 3', 'Iris', 'Iris 2', 'Halo', 'Grip', 'Membrane', 'Rectangle (R)',
  ],
  it_it: [
    'Base', 'Texture', 'Canyon', 'Inferno', 'beta', 'Auto', 'Beta', 'Pixel', 'Cartoon', 'Clip',
  ],
  pl_pl: [
    'Gradient', 'Gradient +', 'Inferno', 'beta', 'Auto', 'Beta', 'Metal', 'Panel',
  ],
  pt_br: [
    'Base', 'Inferno', 'beta', 'Auto', 'Beta', 'Pose:', 'Item:', 'Pixel', 'Cartoon', 'Original',
    'Metal', 'Snorkel',
  ],
  tr_tr: [
    'beta', 'Beta', 'Metal', 'Panel',
  ],
};

/** The parameters of a text, in the order the game fills them in, %% aside. */
function parameters(text) {
  let next = 1;
  return (text.match(/%(?:\d+\$)?[sd]/g) || [])
    .map((found) => (found.includes('$') ? found.replace('d', 's') : `%${next++}$s`))
    .sort();
}

/** A text with something to translate in it: not "%s: %s", nor a lone number or mark. */
function hasWords(text) {
  return /\p{L}/u.test(text.replace(/%(?:\d+\$)?[sd]/g, ''));
}

/** What is wrong with {@code texts}, as lines to print. */
function faults(language, texts, english) {
  const found = [];
  const same = new Set(SAME_AS_ENGLISH[language] || []);
  for (const [key, text] of Object.entries(english)) {
    if (!(key in texts)) {
      found.push(`missing: ${key}: ${JSON.stringify(text)}`);
    } else if (texts[key].trim() === '') {
      found.push(`empty: ${key}: ${JSON.stringify(text)}`);
    } else {
      if (parameters(texts[key]).join() !== parameters(text).join()) {
        found.push(`not the same parameters: ${key}: ${JSON.stringify(text)} / ${JSON.stringify(texts[key])}`);
      }
      if (language !== ENGLISH && texts[key] === text && hasWords(text)
          && !SAME_EVERYWHERE.has(text) && !same.has(text)) {
        found.push(`still in English: ${key}: ${JSON.stringify(text)}`);
      }
    }
  }
  for (const key of Object.keys(texts)) {
    if (!(key in english)) {
      found.push(`not in English: ${key}`);
    }
  }
  return found;
}

/** A language file, a key written twice refused: the game keeps the last one and says nothing. */
function parse(text) {
  const keys = [...text.matchAll(/^\s*"([^"]+)"\s*:/gm)].map((match) => match[1]);
  const twice = keys.filter((key, index) => keys.indexOf(key) !== index);
  if (twice.length > 0) {
    throw new Error(`written twice: ${twice.join(', ')}`);
  }
  return JSON.parse(text);
}

function languages() {
  return fs.readdirSync(LANG).filter((file) => file.endsWith('.json')).map((file) => file.slice(0, -5)).sort();
}

function read(language) {
  return parse(fs.readFileSync(path.join(LANG, `${language}.json`), 'utf8'));
}

function main(asked) {
  const english = read(ENGLISH);
  let wrong = false;
  for (const language of asked.length > 0 ? asked : languages()) {
    const found = faults(language, read(language), english);
    console.log(found.length === 0 ? `${language}: complete` : `${language}: ${found.length} to fix`);
    found.forEach((line) => console.log(`  ${line}`));
    wrong = wrong || found.length > 0;
  }
  return wrong ? 1 : 0;
}

module.exports = { ENGLISH, SAME_AS_ENGLISH, faults, languages, parameters, parse, read };

if (require.main === module) {
  process.exitCode = main(process.argv.slice(2));
}
