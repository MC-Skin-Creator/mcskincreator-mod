'use strict';
// node --test .github/scripts/announce-testers.test.js

const test = require('node:test');
const assert = require('node:assert');
const fs = require('fs');
const { baseOf, changelogMessages, readTemplate, announcement, fill, entriesOf, TEMPLATE, PR_TEMPLATE, LIMIT } = require('./announce-testers');

const template = readTemplate(fs.readFileSync(TEMPLATE, 'utf8'));
const prTemplate = readTemplate(fs.readFileSync(PR_TEMPLATE, 'utf8'));
const pr = { number: '512', title: 'fix(library): stop pieces listed twice', link: 'https://x/pull/512' };

const entry = (kind, n, size = 60) => ({ kind, text: 'Entry ' + n + ' ' + 'x'.repeat(size) + '.' });

test('a dev version previews its X.Y.Z', () => {
  assert.strictEqual(baseOf('0.21.0-dev.990'), '0.21.0');
  assert.strictEqual(baseOf('v1.2.3-dev.4'), '1.2.3');
});

test("a pull request's build previews its X.Y.Z", () => {
  assert.strictEqual(baseOf('0.22.1-pr.512.3'), '0.22.1');
});

test('a short changelog is one message, with Discord headings', () => {
  const messages = changelogMessages([entry('new', 1), entry('new', 2), entry('improved', 3), entry('fixed', 4)]);
  assert.strictEqual(messages.length, 1);
  const lines = messages[0].split('\n');
  assert.deepStrictEqual(lines.filter(l => !l.startsWith('- ')), ['**New**', '**Improved**', '**Fixed**']);
  assert.strictEqual(lines.length, 7);
});

test('no entry, no message', () => {
  assert.deepStrictEqual(changelogMessages([]), []);
});

test('a long changelog is split between bullets, headings repeated', () => {
  const entries = [];
  for (let i = 0; i < 40; i++) entries.push(entry(i < 25 ? 'new' : 'fixed', i, 300));
  const messages = changelogMessages(entries);
  assert.ok(messages.length > 1);
  const bullets = [];
  for (const m of messages) {
    assert.ok(m.length <= LIMIT, 'a message of ' + m.length + ' characters');
    const lines = m.split('\n');
    assert.match(lines[0], /^\*\*(New|Fixed)\*\*$/, 'each message opens with its kind');
    bullets.push(...lines.filter(l => l.startsWith('- ')));
  }
  assert.strictEqual(bullets.length, 40, 'every bullet, whole, once');
  bullets.forEach((b, i) => assert.ok(b.startsWith('- Entry ' + i + ' ')));
});

test('one bullet longer than a message is cut, not lost', () => {
  const messages = changelogMessages([entry('new', 1, 5000)]);
  assert.strictEqual(messages.length, 1);
  assert.ok(messages[0].length <= LIMIT);
});

test('the templates have every message, within Discord\'s limit', () => {
  for (const t of [template, prTemplate]) {
    for (const section of ['first', 'first-empty', 'next', 'next-empty']) {
      assert.ok(t[section].length > 0, section);
      assert.ok(t[section].length < LIMIT - 400, section + ' leaves room for the values');
    }
  }
  assert.match(template.title, /\{base\}/);
  assert.match(prTemplate.title, /\{pr\}/);
});

test('a template with an unknown placeholder or a missing section is refused', () => {
  const sections = ['title', 'first', 'first-empty', 'next', 'next-empty'];
  const text = sections.map(s => '## ' + s + '\n\nHello {ping}\n').join('\n');
  assert.ok(readTemplate(text));
  assert.throws(() => readTemplate(text.replace('## next-empty', '## other')), /no next-empty section/);
  assert.throws(() => readTemplate(text + '\n{pong}\n'), /\{pong\}/);
});

test('the call pings the role, and says where the changelog is', () => {
  const opening = announcement(template, { version: '0.21.0-dev.990', url: 'https://x/r', role: '123', changes: true, opening: true });
  assert.match(opening, /^Hello <@&123>, a new version is available for testing: \*\*v0\.21\.0-dev\.990\*\*/);
  assert.match(opening, /Download: https:\/\/x\/r/);
  assert.match(opening, /Changelog below/);
  assert.doesNotMatch(opening, /\{|\}/, 'every placeholder filled');
  const reply = announcement(template, { version: '0.21.0-dev.991', url: 'u', role: '', since: 'v0.21.0-dev.990', changes: false, opening: false });
  assert.match(reply, /^Hello Testers,/);
  assert.match(reply, /No new changelog entry since v0\.21\.0-dev\.990\./);
});

test("a pull request's post is named after it, and links it", () => {
  assert.strictEqual(fill(prTemplate, 'title', { ...pr, pr: pr.number }), 'MC Skin Creator PR #512: fix(library): stop pieces listed twice');
  const opening = announcement(prTemplate, { version: '0.22.1-pr.512.1', url: 'https://x/r', role: '123', changes: true, opening: true, pr });
  assert.match(opening, /^Hello <@&123>, /);
  assert.match(opening, /stop pieces listed twice/);
  assert.match(opening, /Download: https:\/\/x\/r/);
  assert.match(opening, /<https:\/\/x\/pull\/512>/);
  assert.match(opening, /v0\.22\.1-pr\.512\.1/);
  assert.doesNotMatch(opening, /\{|\}/, 'every placeholder filled');
  const reply = announcement(prTemplate, { version: '0.22.1-pr.512.2', url: 'u', role: '', since: 'v0.22.1-pr.512.1', changes: false, opening: false, pr });
  assert.match(reply, /^Hello Testers,/);
  assert.match(reply, /No new changelog entry since v0\.22\.1-pr\.512\.1\./);
});

test("a pull request's call says what it is built on", () => {
  const call = base => announcement(prTemplate, { version: '0.22.1-pr.512.1', url: 'u', role: '', changes: true, opening: true, pr: { ...pr, base } });
  assert.match(call('main'), /: the latest release with this change on top\./);
  assert.match(call('develop'), /: the current development version with this change on top\./);
});

test("a pull request's call lists only the entries it changed", () => {
  // Nothing differs between HEAD and itself: no entry, though the Unreleased section may hold some.
  assert.deepStrictEqual(entriesOf('', 'HEAD'), []);
  assert.deepStrictEqual(entriesOf('HEAD', 'HEAD'), []);
});
