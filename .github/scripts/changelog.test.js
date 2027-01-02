'use strict';
// node --test .github/scripts/changelog.test.js

const test = require('node:test');
const assert = require('node:assert');
const { LANGUAGES, LANGS, HEADINGS, UNRELEASED, parse, entries } = require('./changelog');
const { problems, touched } = require('./changelog-check');
const { notes } = require('./changelog-notes');
const { payload } = require('./announce-discord');
const { execFileSync } = require('child_process');
const path = require('path');

const file = (lang, extra = '', { new: news, fixed } = HEADINGS[lang]) => `# ${LANGUAGES[lang].title}

## ${UNRELEASED[lang]}

### ${news}
- **Skin library** — keep every skin you make
  in one place.
  ![Three saved skins](images/my-skins.webp)
- Plain bullet.

## 0.2.0 — 2026-09-29

### ${news}
- **A button** — in the menus.
${extra}
### ${fixed}
- Something works again.
`;
const texts = Object.fromEntries(LANGS.map(l => [l, file(l)]));
const EN = texts.en;
const PICTURES = ['my-skins.webp'];
const check = change => problems({ ...texts, ...change }, PICTURES);

test('a file is read version by version', () => {
  const [unreleased, released] = parse(EN, 'en');
  assert.strictEqual(unreleased.version, null);
  assert.deepStrictEqual(entries(unreleased), [
    { kind: 'new', text: '**Skin library** — keep every skin you make in one place.', image: 'images/my-skins.webp', alt: 'Three saved skins' },
    { kind: 'new', text: 'Plain bullet.', image: null, alt: null }
  ]);
  assert.strictEqual(released.version, '0.2.0');
  assert.strictEqual(released.date, '2026-09-29');
  assert.deepStrictEqual(released.sections.map(s => s.kind), ['new', 'fixed']);
});

test('files that agree are in order, with or without an Unreleased section', () => {
  assert.deepStrictEqual(check({}), []);
  const cut = text => text.replace(/## \D[\s\S]*?(?=## 0)/, '');
  assert.deepStrictEqual(problems(Object.fromEntries(LANGS.map(l => [l, cut(texts[l])])), []), []);
});

test('the website and Discord keep their three languages, in the words the website knows', () => {
  // The website reads en, fr and es, and knows these headings alone (its engine/changelog.ts).
  const words = l => [UNRELEASED[l], ...Object.values(HEADINGS[l])];
  assert.deepStrictEqual([words('en'), words('fr'), words('es')], [
    ['Unreleased', 'New', 'Improved', 'Fixed'],
    ['Prochaine version', 'Nouveautés', 'Améliorations', 'Corrections'],
    ['Próxima versión', 'Novedades', 'Mejoras', 'Correcciones']
  ]);
  const released = parse(require('fs').readFileSync(path.resolve(__dirname, '../../changelog/en.md'), 'utf8'), 'en').find(r => r.version);
  const out = execFileSync(process.execPath, [path.join(__dirname, 'announce-discord.js'), '--version', released.version, '--dry'], { encoding: 'utf8' });
  assert.deepStrictEqual(out.match(/^--- .* ---$/gm), ['--- en ---', '--- fr ---', '--- es ---']);
});

test('a release that a language does not have yet is named', () => {
  const added = texts.en.replace('## Unreleased', '## 0.3.0 — 2026-10-02');
  assert.match(check({ en: added, fr: texts.fr.replace('## Prochaine version', '## 0.3.0 — 2026-10-02') }).join('\n'),
    /de\.md: its versions are not en\.md's, in the same order; to translate or to date: 0\.3\.0; not in en\.md: Unreleased\./);
  assert.match(check({ de: texts.de.replace('# MC', '# Die MC') })[0], /de\.md does not start with/);
});

test('a bullet, a version or a picture missing from one language is found', () => {
  assert.match(check({ fr: texts.fr.replace('- Plain bullet.\n', '') })[0], /fr\.md, Unreleased: new × 1, fixed|fr\.md, Unreleased: new × 1/);
  assert.match(check({ es: texts.es.replace('0.2.0 —', '0.2.1 —') })[0], /es\.md: its versions/);
  assert.match(check({ es: texts.es.replace(/ {2}!\[.*\n/, '') })[0], /es\.md, Unreleased: not the pictures/);
});

test('what the website would not read is found', () => {
  assert.match(check({ en: EN.replace('library** —', 'library**:') })[0], /a bold title is followed by/);
  assert.match(check({ en: EN.replace('## Unreleased', '## Next') })[0], /"## Next" is neither/);
  assert.match(check({ en: EN.replace('### Fixed', '### Bugs') })[0], /"### Bugs" is not one of New, Improved, Fixed/);
  assert.match(check({ en: EN.replace('### Fixed', '### New') })[0], /there twice or out of order/);
  assert.match(check({ en: EN.replace('my-skins.webp', 'My Skins.webp') })[0], /a picture goes on a line of its own/);
  assert.match(problems(texts, [])[0], /changelog\/images\/my-skins\.webp does not exist/);
});

test('a released version gains no entry, and nobody dates one by hand', () => {
  const none = () => false;
  assert.deepStrictEqual(touched('en', EN, EN, none), []);
  assert.deepStrictEqual(touched('en', EN, EN.replace('in the menus', 'in both menus'), none), [], 'reworded only');
  assert.match(touched('en', EN, file('en', '- Late.\n'), none)[0], /0\.2\.0: already released, it gains no entry/);
  const dated = EN.replace('## Unreleased', '## 0.3.0 — 2026-10-02');
  assert.match(touched('en', EN, dated, none)[0], /0\.3\.0: the release dates the section/);
  assert.deepStrictEqual(touched('en', EN, dated, v => v === '0.3.0'), [], 'main merged back into develop');
});

test('the notes show a picture once it is on main only', () => {
  const [unreleased] = parse(EN, 'en');
  assert.match(notes(unreleased, 'en', true), /^### New\n- \*\*Skin library\*\* — .*\n {2}!\[Three saved skins\]\(https:\/\/.*\/main\/changelog\/images\/my-skins\.webp\)\n- Plain bullet\.$/);
  assert.doesNotMatch(notes(unreleased, 'en', false), /!\[/);
});

test('the announcement pings a role only when it has one', () => {
  const [release] = parse(EN.replace('## Unreleased', '## 0.3.0 — 2026-10-02'), 'en');
  const quiet = payload(release, 'en', '');
  assert.deepStrictEqual([quiet.content, quiet.allowed_mentions], [undefined, { parse: [] }]);
  assert.match(quiet.embeds[0].description, /^\*\*New\*\*\n• \*\*Skin library\*\* — keep every skin you make in one place\.\n• Plain bullet\./);
  assert.match(quiet.embeds[0].image.url, /\/changelog\/images\/my-skins\.webp$/);
  const loud = payload(release, 'en', '123');
  assert.deepStrictEqual([loud.content, loud.allowed_mentions], ['<@&123>', { parse: [], roles: ['123'] }]);
});
