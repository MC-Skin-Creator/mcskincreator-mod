// gradle.sh against a gradlew that fails the way each line of `script` says, one line per
// attempt. Nothing is built: what is checked is which failures are tried again.
const test = require('node:test');
const assert = require('node:assert');
const { spawn } = require('node:child_process');
const fs = require('node:fs');
const os = require('node:os');
const path = require('node:path');

const SCRIPT = path.join(__dirname, 'gradle.sh');

const TIMEOUT = 'Caused by: java.net.http.HttpTimeoutException: request timed out';
const DOWNLOAD = 'Could not GET https://example.org/a.jar';
const COMPILE = 'error: cannot find symbol';
const OK = '';

/** Runs the script and answers its exit code and how many attempts it made. */
function run(script) {
  const dir = fs.mkdtempSync(path.join(os.tmpdir(), 'gradle-sh-'));
  fs.writeFileSync(path.join(dir, 'answers'), script.map((line) => line + '\n').join(''));
  fs.writeFileSync(path.join(dir, 'gradlew'), [
    '#!/usr/bin/env bash',
    'echo >> attempts',
    'line=$(sed -n "$(wc -l < attempts)p" answers)',
    'echo "$line"',
    '[ -z "$line" ]',
    '',
  ].join('\n'), { mode: 0o755 });
  const env = {
    ...process.env,
    RUNNER_TEMP: dir,
    GRADLE_USER_HOME: path.join(dir, 'home'),
    GRADLE_WAIT_UNIT: '0',
    GRADLE_POLL: '0.1',
  };
  return new Promise((resolve) => {
    spawn(SCRIPT, [':node:build'], { cwd: dir, env, stdio: 'ignore' }).on('close', (code) => {
      const attempts = fs.readFileSync(path.join(dir, 'attempts'), 'utf8').length;
      fs.rmSync(dir, { recursive: true, force: true });
      resolve({ code, attempts });
    });
  });
}

const options = { concurrency: true };

test('gradle.sh', options, async (t) => {
  const cases = [
    ['a build that passes runs once', [OK], 0, 1],
    ['a compile error ends it at once', [COMPILE, OK], 1, 1],
    ['a failed download is tried three times', Array(5).fill(DOWNLOAD), 1, 3],
    ['a server slow to answer is asked up to ten times', [...Array(9).fill(TIMEOUT), OK], 0, 10],
    ['and not an eleventh', Array(12).fill(TIMEOUT), 1, 10],
    ['the two are counted apart', [TIMEOUT, DOWNLOAD, TIMEOUT, TIMEOUT, DOWNLOAD, OK], 0, 6],
    ['a compile error after a slow answer ends it', [TIMEOUT, COMPILE, OK], 1, 2],
  ];
  await Promise.all(cases.map(([name, script, code, attempts]) => t.test(name, async () => {
    assert.deepStrictEqual(await run(script), { code, attempts });
  })));
});
