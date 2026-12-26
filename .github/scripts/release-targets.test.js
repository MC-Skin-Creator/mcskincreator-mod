'use strict';
// node --test .github/scripts/release-targets.test.js

const test = require('node:test');
const assert = require('node:assert');
const fs = require('fs');
const path = require('path');
const { execFileSync } = require('child_process');

const ROOT = path.resolve(__dirname, '..', '..');
const targets = JSON.parse(execFileSync('python3', [path.join(__dirname, 'release-targets.py')], { cwd: ROOT }).toString());

/** The nodes settings.gradle.kts creates, read from its lists of versions. */
function nodes() {
  const text = fs.readFileSync(path.join(ROOT, 'settings.gradle.kts'), 'utf8');
  const strings = part => [...part.matchAll(/"([^"]+)"/g)].map(m => m[1]);
  const plain = strings(/\n +versions\(([^)]*)\)/.exec(text)[1]);
  const named = [...text.matchAll(/\n +version\("([^"$]+)", "[^"]+"\)/g)].map(m => m[1]);
  const twins = [...text.matchAll(/"([^"]+)" to "[^"]+"/g)].map(m => m[1]);
  const none = strings(/noNeoForge = setOf\(([^)]*)\)/.exec(text)[1]);
  return { fabric: plain.concat(named), quilt: twins, forge: twins, neoforge: twins.filter(n => !none.includes(n)) };
}

test('every node of settings.gradle.kts is built and released, and nothing else', () => {
  for (const [loader, names] of Object.entries(nodes())) {
    const expected = names.map(n => loader === 'fabric' ? n : n + '-' + loader).sort();
    assert.deepStrictEqual(targets.filter(t => t.loader === loader).map(t => t.node).sort(), expected, loader);
  }
});

test('every loader serves the same newest game releases', () => {
  const newest = loader => targets.filter(t => t.loader === loader).at(-1).releases;
  for (const loader of ['quilt', 'neoforge', 'forge']) assert.strictEqual(newest(loader), newest('fabric'), loader);
});

test('every Forge table names its resource pack format', () => {
  const text = fs.readFileSync(path.join(ROOT, 'stonecutter.properties.toml'), 'utf8');
  for (const { node } of targets.filter(t => t.loader === 'forge')) {
    const table = text.slice(text.indexOf('["' + node + '"]')).split(/\n\[/)[0];
    assert.match(table, /\nmod\.pack_format = "\d+"/, node);
  }
});
