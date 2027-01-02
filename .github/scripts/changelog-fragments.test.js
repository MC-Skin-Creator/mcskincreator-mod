'use strict';
// node --test .github/scripts/changelog-fragments.test.js

const test = require('node:test');
const assert = require('node:assert');
const fs = require('fs');
const os = require('os');
const path = require('path');
const { execFileSync, spawnSync } = require('child_process');
const { LANGUAGES, LANGS, HEADINGS, UNRELEASED, parse, entries, render } = require('./changelog');
const { parseFile, parseFiles, write, merge, fresh } = require('./changelog-fragments');
const { problems, waiting, written } = require('./changelog-check');
const { dated } = require('./changelog-release');
const { split, slug } = require('./changelog-split');

/** { en, fr, ... } texts of a changelog: versions as [[version or null, { kind: [names] }]]. */
const changelog = versions => Object.fromEntries(LANGS.map(l => [l, '# ' + LANGUAGES[l].title + '\n' + versions.map(([version, kinds]) =>
  '\n## ' + (version ? version + ' — 2026-12-01' : UNRELEASED[l]) + '\n' + Object.entries(kinds).map(([k, names]) =>
    '\n### ' + HEADINGS[l][k] + '\n' + names.map(n => '- ' + n + ' in ' + l + '.\n').join('')).join('')).join('')]));
const file = (kind, name) => 'kind: ' + kind + '\n' + LANGS.map(l => '\n' + l + ': ' + name + ' in ' + l + '.\n').join('');
const PICTURE = `kind: new

en: Added *My skins*, which keeps every skin
  you make in one place.
  ![Three saved skins](images/my-skins.webp)
fr: Ajout de *Mes skins*.
![Trois skins enregistrés](images/my-skins.webp)
es: Añadido *Mis skins*.
  ![Tres skins guardadas](images/my-skins.webp)
` + LANGS.filter(l => !['en', 'fr', 'es'].includes(l)).map(l => l + ': Skins.\n  ![Skins](images/my-skins.webp)\n').join('');
const RELEASED = ['0.6.0', { new: ['Old thing'] }];

// --- The entry files ---

test('a file is one entry, in every language, its picture included', () => {
  const { entry, errors } = parseFile('my-skins.md', PICTURE);
  assert.deepStrictEqual(errors, []);
  assert.strictEqual(entry.kind, 'new');
  assert.deepStrictEqual(entry.en, { text: 'Added *My skins*, which keeps every skin you make in one place.', alt: 'Three saved skins', image: 'images/my-skins.webp' });
  assert.strictEqual(entry.fr.alt, 'Trois skins enregistrés');
  assert.deepStrictEqual(parseFile('my-skins.md', write(entry)).entry, entry, 'written and read back');
});

test('what is wrong with a file is found, and named', () => {
  const wrong = (content, pattern, name = 'x.md') => assert.match(parseFiles({ [name]: content }).errors.join('\n'), pattern);
  const good = file('fixed', 'Fixed it');
  assert.deepStrictEqual(parseFiles({ 'x.md': good, 'README.md': 'anything' }).errors, []);
  wrong(good.replace('fixed', 'added'), /x\.md: "kind:" must be new, improved, fixed/);
  wrong(good.replace('kind: fixed', ''), /"kind:" must be/);
  wrong(good.replace(/es: .*/, ''), /"es:" missing: every entry/);
  wrong(good.replace(/de: .*/, '').replace(/pt_br: .*/, ''), /x\.md: "de:", "pt_br:" missing/);
  wrong(good.replace('fr: ', 'fr: - '), /"fr:" starts with "- "/);
  wrong(good.replace('en: ', 'en: **Title** — '), /"en:" has a bold title/);
  wrong(good.replace('in en.', 'in en. (#12)'), /"en:" names a pull request/);
  wrong(good + '\nen: Again.\n', /"en:" is given twice/);
  wrong('Hello\n' + good, /"Hello" is not one of kind:, en:, fr:, de:/);
  wrong(PICTURE.replace(/!\[Trois.*\n/, ''), /"fr:" does not have the picture of "en:"/);
  wrong(PICTURE.replace('Tres skins guardadas', ''), /"es:" images\/my-skins\.webp has no alt text/);
  wrong(PICTURE.replace('images/my-skins.webp', 'My Skins.webp'), /a picture goes on a line of its own/);
  wrong(good, /x\.txt is not an entry/, 'x.txt');
  assert.match(parseFiles({ 'a.md': good, 'b.md': good }).errors[0], /b\.md: the same entry as a\.md/);
});

test('the pictures of the files exist', () => {
  assert.deepStrictEqual(waiting({ 'a.md': PICTURE }, ['my-skins.webp']), []);
  assert.match(waiting({ 'a.md': PICTURE }, [])[0], /a\.md: changelog\/images\/my-skins\.webp does not exist/);
});

test('the files of this repository are in order', () => {
  const { files } = require('./changelog-fragments');
  const images = path.resolve(__dirname, '../../changelog/images');
  assert.deepStrictEqual(waiting(files(), fs.existsSync(images) ? fs.readdirSync(images) : []), []);
});

test('a bullet written under Unreleased is refused, one reworded is not', () => {
  const before = changelog([[null, { new: ['One', 'Two'] }], RELEASED]).en;
  assert.deepStrictEqual(written('en', before, before), []);
  assert.deepStrictEqual(written('en', before, before.replace('Two', 'Three')), []);
  assert.match(written('en', before, before.replace('- Two', '- Three in en.\n- Two'))[0], /Unreleased: 1 entries written here/);
  assert.match(written('en', changelog([RELEASED]).en, before)[0], /2 entries written here/);
  const since = changelog([['0.7.0', { new: ['One', 'Two'] }], RELEASED]).en;
  assert.deepStrictEqual(written('en', since, before), [], 'a branch behind a release holds nothing of its own');
});

// --- The release ---

const release = (texts, files) => {
  const { fragments } = parseFiles(files);
  const kept = fresh(fragments, parse(texts.en, 'en').find(r => r.version === null));
  return Object.fromEntries(LANGS.map(l => [l, dated(texts[l], l, kept, '0.7.0', '2027-01-05')]));
};
const FILES = { 'b.md': file('fixed', 'B'), 'a.md': file('fixed', 'A'), 'c.md': file('new', 'C') };
/** The format of the three files as the website reads them: what the release writes is this, to the letter. */
const expected = kinds => Object.fromEntries(LANGS.map(l => [l, changelog([['0.7.0', kinds], RELEASED])[l].replace('0.7.0 — 2026-12-01', '0.7.0 — 2027-01-05')]));

test('a release of entries written the old way renames the section and nothing else', () => {
  const texts = changelog([[null, { new: ['One'], fixed: ['Two'] }], RELEASED]);
  assert.deepStrictEqual(release(texts, {}), expected({ new: ['One'], fixed: ['Two'] }));
});

test('a release of files alone writes the same format, in the order of their names', () => {
  const result = release(changelog([RELEASED]), FILES);
  assert.deepStrictEqual(result, expected({ new: ['C'], fixed: ['A', 'B'] }));
  assert.deepStrictEqual(problems(result, []), []);
  assert.deepStrictEqual(release(changelog([[null, {}], RELEASED]), FILES), result, 'an empty Unreleased section changes nothing');
});

test('a release of both puts the files after what was written, and no entry twice', () => {
  const texts = changelog([[null, { new: ['One'], fixed: ['A'] }], RELEASED]);
  assert.deepStrictEqual(release(texts, FILES), expected({ new: ['One', 'C'], fixed: ['A', 'B'] }));
});

test('a first release, and one with nothing for the players', () => {
  assert.match(release(Object.fromEntries(LANGS.map(l => [l, '# T\n'])), FILES).en, /^# T\n\n## 0\.7\.0 — 2027-01-05\n\n### New\n- C in en\.\n\n### Fixed\n- A in en\.\n- B in en\.\n$/);
  const texts = changelog([RELEASED]);
  assert.deepStrictEqual(release(texts, {}), texts);
});

test('a picture goes out with its entry', () => {
  const result = release(changelog([RELEASED]), { 'my-skins.md': PICTURE });
  assert.match(result.fr, /\n- Ajout de \*Mes skins\*\.\n {2}!\[Trois skins enregistrés\]\(images\/my-skins\.webp\)\n/);
  assert.deepStrictEqual(problems(result, ['my-skins.webp']), []);
});

test('a heading the changelog does not have stops the release rather than losing entries', () => {
  const texts = changelog([[null, { new: ['One'] }], RELEASED]);
  texts.en = texts.en.replace('### New', '### Bugs');
  assert.throws(() => release(texts, FILES), /"### Bugs" under Unreleased/);
});

test('what waits is merged kind by kind', () => {
  const [unreleased] = parse(changelog([[null, { fixed: ['Two'] }]]).en, 'en');
  const all = merge(unreleased, 'en', parseFiles(FILES).fragments);
  assert.deepStrictEqual(entries(all).map(e => e.text), ['C in en.', 'Two in en.', 'A in en.', 'B in en.']);
  assert.strictEqual(render(all, 'en').split('\n')[0], '### New');
});

// --- Moving a branch's entries into files ---

const moved = result => result.added.map(e => e.kind + ': ' + e.en.text);
const BASE = changelog([[null, { new: ['One'] }], RELEASED]);
const waitingFor = files => parseFiles(files).fragments;

test('only what the branch added moves, and its three files are the base\'s', () => {
  const now = changelog([[null, { new: ['Mine', 'One'], fixed: ['Mine too'] }], RELEASED]);
  const result = split(now, [BASE], BASE, []);
  assert.deepStrictEqual(moved(result), ['new: Mine in en.', 'fixed: Mine too in en.']);
  assert.strictEqual(result.added[0].fr.text, 'Mine in fr.');
  assert.deepStrictEqual(result.texts, BASE);
  const tip = changelog([['0.7.0', { new: ['One', 'Theirs'] }], RELEASED]);
  const later = split(now, [BASE], tip, []);
  assert.deepStrictEqual([moved(later), later.texts], [moved(result), tip], 'released since');
  const again = split(result.texts, [BASE], BASE, []);
  assert.deepStrictEqual([again.added, again.texts], [[], BASE], 'a second run moves nothing');
});

test('an entry that ended under a version released since moves too', () => {
  const before = changelog([['0.7.0', { new: ['One'] }], RELEASED]);
  const result = split(changelog([['0.7.0', { new: ['One', 'Mine'] }], RELEASED]), [before], before, []);
  assert.deepStrictEqual([moved(result), result.texts], [['new: Mine in en.'], before]);
});

test('an entry that is not the branch\'s does not move', () => {
  const now = changelog([[null, { new: ['One', 'Filed', 'Theirs', 'Elsewhere', 'Forked'] }], RELEASED]);
  const tip = changelog([[null, { new: ['One', 'Theirs'] }], RELEASED]);
  const fork = changelog([[null, { new: ['Forked'] }], RELEASED]);
  const result = split(now, [BASE, fork], tip, waitingFor({ 'a.md': file('new', 'Filed') }), ['Elsewhere in en.']);
  assert.deepStrictEqual([moved(result), result.texts], [[], tip]);
});

test('an entry the branch reworded is reworded where the base has it', () => {
  const [OLD, NEW] = ['Text fields accept pasted text', 'Text fields accept pasted text and Ctrl A'];
  const before = changelog([[null, { new: ['One', OLD, 'Two'] }], RELEASED]);
  const now = changelog([[null, { new: ['One', 'Mine', NEW, 'Two'] }], RELEASED]);
  const there = split(now, [before], before, []);
  assert.deepStrictEqual([moved(there), there.reworded.length], [['new: Mine in en.'], 1]);
  assert.deepStrictEqual(there.texts, changelog([[null, { new: ['One', NEW, 'Two'] }], RELEASED]));

  const filed = split(now, [before], changelog([RELEASED]), waitingFor({ 'paste.md': file('new', OLD) }));
  assert.deepStrictEqual([filed.rewritten[0].file, filed.rewritten[0].es.text], ['paste.md', NEW + ' in es.']);
  assert.deepStrictEqual([moved(filed), filed.texts], [['new: Mine in en.'], changelog([RELEASED])]);

  const tip = changelog([['0.7.0', { new: ['One', OLD, 'Two'] }], RELEASED]);
  const released = split(now, [before], tip, []);
  assert.deepStrictEqual([released.astray, released.texts], [[[OLD + ' in en.', NEW + ' in en.']], tip], 'never in a released version');
});

test('a translation reworded alone is not lost, nor an entry the branch removed', () => {
  const now = { ...BASE, fr: BASE.fr.replace('One in fr.', 'Un.') };
  const result = split(now, [BASE], BASE, []);
  assert.deepStrictEqual([result.added, result.texts], [[], now]);
  assert.deepStrictEqual(split(changelog([RELEASED]), [BASE], BASE, []).removed, ['One in en.']);
});

test('a branch started with three languages leaves the others for the check to name', () => {
  const old = texts => Object.fromEntries(LANGS.map(l => [l, ['en', 'fr', 'es'].includes(l) ? texts[l] : '']));
  const now = old(changelog([[null, { new: ['Mine', 'One'] }], RELEASED]));
  const result = split(now, [old(BASE)], BASE, []);
  assert.deepStrictEqual([moved(result), result.texts], [['new: Mine in en.'], BASE]);
  const content = write(result.added[0]);
  assert.match(content, /\nfr: Mine in fr\.\n\nde:\n\nes: Mine in es\.\n/);
  assert.deepStrictEqual(parseFiles({ 'mine.md': content }).errors,
    ['changelog/unreleased/mine.md: ' + LANGS.filter(l => !now[l]).map(l => '"' + l + ':"').join(', ') + ' missing: every entry is written in every language of changelog/languages.json.']);

  // Reworded: the other languages keep their words, for the branch to translate again.
  const TEXT = 'Text fields accept pasted text';
  const before = changelog([[null, { new: [TEXT] }], RELEASED]);
  const again = split(old(changelog([[null, { new: [TEXT + ' and Ctrl A'] }], RELEASED])), [old(before)], before, []);
  assert.match(again.texts.fr, /and Ctrl A in fr/);
  assert.strictEqual(again.texts.de, before.de);
  assert.strictEqual(again.reworded[0].de.text, '');
});

test('files that do not match are for a human to pair', () => {
  const now = changelog([[null, { new: ['One', 'Mine'] }], RELEASED]);
  assert.throws(() => split({ ...now, es: BASE.es }, [BASE], BASE, []), /es\.md "Unreleased: new × 1"/);
});

test('a file is named after its entry', () => {
  assert.strictEqual(slug('Added a *Size* menu to the top bar.'), 'size-menu-to-the-top-bar');
  assert.strictEqual(slug('Fixed Ctrl+Z not undoing.'), 'ctrl-z-not-undoing');
  assert.strictEqual(slug('Added companions: a little dragon, an owl or a ghost.'), 'companions');
  assert.ok(slug('Added ' + 'word '.repeat(40)).length <= 48);
});

// --- The commands, in a repository of their own ---

test('the commands work end to end: split, merge, check, notes, testers, release', t => {
  const root = fs.mkdtempSync(path.join(os.tmpdir(), 'changelog-'));
  t.after(() => fs.rmSync(root, { recursive: true, force: true }));
  const at = (...p) => path.join(root, ...p);
  const git = (...args) => execFileSync('git', ['-c', 'user.name=t', '-c', 'user.email=t@t', '-c', 'commit.gpgsign=false', ...args], { cwd: root, encoding: 'utf8', stdio: 'pipe' });
  const node = (script, ...args) => {
    const r = spawnSync(process.execPath, [script, ...args], { cwd: root, encoding: 'utf8', env: { ...process.env, DISCORD_WEBHOOK_TESTERS: '', DISCORD_ROLE_TESTERS: '' } });
    return { code: r.status, out: r.stdout + r.stderr };
  };
  const script = name => at('.github/scripts', name);
  const save = texts => LANGS.forEach(l => fs.writeFileSync(at('changelog', l + '.md'), texts[l]));
  const commit = message => { git('add', '-A'); git('commit', '-q', '-m', message); };
  const readAll = () => Object.fromEntries(LANGS.map(l => [l, fs.readFileSync(at('changelog', l + '.md'), 'utf8')]));

  // develop, then a branch that writes the old way, then the entry files reach develop.
  git('init', '-q', '-b', 'develop');
  fs.mkdirSync(at('changelog'));
  fs.copyFileSync(path.resolve(__dirname, '../../changelog/languages.json'), at('changelog/languages.json'));
  save(BASE);
  commit('old');
  git('checkout', '-q', '-b', 'mine');
  save(changelog([[null, { new: ['Mine', 'One'] }], RELEASED]));
  commit('mine');
  git('checkout', '-q', 'develop');
  fs.cpSync(__dirname, at('.github/scripts'), { recursive: true });
  fs.cpSync(path.resolve(__dirname, '../discord'), at('.github/discord'), { recursive: true });
  fs.mkdirSync(at('changelog/unreleased'));
  fs.writeFileSync(at('changelog/unreleased/README.md'), 'How.\n');
  fs.writeFileSync(at('changelog/unreleased/theirs.md'), file('new', 'Theirs'));
  commit('files');

  git('checkout', '-q', 'mine');
  const copy = fs.mkdtempSync(path.join(os.tmpdir(), 'scripts-'));
  t.after(() => fs.rmSync(copy, { recursive: true, force: true }));
  fs.cpSync(__dirname, path.join(copy, '.github/scripts'), { recursive: true });
  fs.cpSync(at('changelog/languages.json'), path.join(copy, 'changelog/languages.json'));
  git('merge', '-q', '--no-edit', 'develop');
  assert.match(node(script('changelog-check.js'), 'develop').out, /Unreleased: 1 entries written here/, 'the old way is refused');
  git('reset', '-q', '--hard', 'HEAD^');
  const done = node(path.join(copy, '.github/scripts/changelog-split.js'), 'develop');
  assert.match(done.out, /changelog\/unreleased\/mine-in-en\.md\n1 entries moved/);
  commit('split');
  git('merge', '-q', '--no-edit', 'develop');
  assert.deepStrictEqual(node(script('changelog-check.js'), 'develop'), { code: 0, out: 'The changelog is in order.\n' });
  assert.strictEqual(node(script('changelog-notes.js'), 'unreleased', 'en').out, '### New\n- One in en.\n- Mine in en.\n- Theirs in en.\n');

  const call = (...args) => node(script('announce-testers.js'), '--version', '0.7.0-dev.1', '--url', 'u', '--dry', ...args).out;
  assert.match(call(), /- One in en\.\\n- Mine in en\.\\n- Theirs in en\./);
  const own = call('--within', 'develop');
  assert.match(own, /\*\*New\*\*\\n- Mine in en\."/, 'its own entry alone');
  assert.match(call('--thread', '1', '--since', 'HEAD^1'), /\*\*New\*\*\\n- Theirs in en\."/, 'what came since');

  assert.strictEqual(node(script('changelog-release.js'), '0.7.0', '2027-01-05').code, 0);
  const result = readAll();
  assert.deepStrictEqual(fs.readdirSync(at('changelog/unreleased')), ['README.md']);
  assert.match(result.es, /## 0\.7\.0 — 2027-01-05\n\n### Novedades\n- One in es\.\n- Mine in es\.\n- Theirs in es\.\n\n## 0\.6\.0 /);
  assert.strictEqual(node(script('changelog-notes.js'), '0.7.0', 'en').out, '### New\n- One in en.\n- Mine in en.\n- Theirs in en.\n');
  assert.match(node(script('changelog-release.js'), '0.7.0', '2027-01-05').out, /already there/);
  assert.deepStrictEqual(readAll(), result);

  // A file that cannot be read stops the release before anything is written.
  fs.writeFileSync(at('changelog/unreleased/bad.md'), 'kind: new\nen: Half.\n');
  assert.match(node(script('changelog-release.js'), '0.8.0').out, /::error::.*bad\.md/);
  assert.deepStrictEqual(readAll(), result);
  assert.ok(fs.existsSync(at('changelog/unreleased/bad.md')));
});
