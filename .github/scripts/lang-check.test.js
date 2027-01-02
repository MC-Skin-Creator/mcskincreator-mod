'use strict';
// node --test .github/scripts/lang-check.test.js

const test = require('node:test');
const assert = require('node:assert');
const { ENGLISH, SAME_AS_ENGLISH, faults, languages, parameters, parse, read } = require('./lang-check');

const english = read(ENGLISH);

for (const language of languages()) {
  test(`${language} has every text of the mod, translated`, () => {
    assert.deepStrictEqual(faults(language, read(language), english), [],
      'see it with: node .github/scripts/lang-check.js ' + language);
  });
}

test('the fourteen languages are all there', () => {
  assert.deepStrictEqual(languages(), ['de_de', 'en_us', 'es_es', 'fr_fr', 'it_it', 'ja_jp', 'ko_kr',
    'pl_pl', 'pt_br', 'ru_ru', 'tr_tr', 'uk_ua', 'zh_cn', 'zh_tw']);
});

test('a word allowed to read as in English is one the language still uses', () => {
  for (const [language, words] of Object.entries(SAME_AS_ENGLISH)) {
    const texts = read(language);
    const used = new Set(Object.keys(english).filter((key) => texts[key] === english[key]).map((key) => english[key]));
    assert.deepStrictEqual(words.filter((word) => !used.has(word)), [], language);
  }
});

test('what is wrong is listed', () => {
  const source = { a: 'Open %s', b: 'Close', c: '%s: %s', d: 'Save', e: 'Undo' };
  assert.deepStrictEqual(faults('de_de', { a: 'Auf', b: 'Close', c: '%s: %s', d: ' ', z: 'Alt' }, source), [
    'not the same parameters: a: "Open %s" / "Auf"',
    'still in English: b: "Close"',
    'empty: d: "Save"',
    'missing: e: "Undo"',
    'not in English: z',
  ]);
});

test('parameters may change order when they are numbered', () => {
  assert.deepStrictEqual(parameters('%s of %s'), parameters('%2$s, %1$s'));
  assert.notDeepStrictEqual(parameters('%s of %s'), parameters('%1$s, %1$s'));
  assert.deepStrictEqual(parameters('%s%%'), ['%1$s']);
});

test('a key written twice is refused', () => {
  assert.throws(() => parse('{\n  "a": "1",\n  "a": "2"\n}'), /written twice: a/);
});
