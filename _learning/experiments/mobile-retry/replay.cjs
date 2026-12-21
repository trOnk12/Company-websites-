const { execFileSync } = require('node:child_process');
const fs = require('node:fs');
const path = require('node:path');
const assert = require('node:assert/strict');
const cli = path.join(path.dirname(require.resolve('playwright/package.json')), 'cli.js');
const labels = ['lake', 'hill', 'port'];
function run(args, strict = false) {
  const cmd = [cli, ...args];
  const env = { ...process.env, CHECK_STORAGE: strict ? '1' : '0' };
  try {
    return execFileSync(process.execPath, cmd, { encoding: 'utf8', env, stdio: ['ignore', 'pipe', 'pipe'] });
  } catch (error) {
    if (strict && error.status === 1 && error.stdout) return error.stdout;
    throw error;
  }
}
function suite(strict) {
  const report = JSON.parse(run(['test', '--reporter=json', '--output=' + (strict ? 'strict' : 'weak')], strict));
  assert.equal(report.errors.length, 0);
  const specs = report.suites.flatMap(s => s.specs);
  assert.deepEqual(specs.map(s => s.title), labels);
  const results = specs.map(s => s.tests[0].results[0]);
  const statuses = results.map(r => r.status);
  if (strict) {
    for (const result of results.filter(r => r.status === 'failed')) {
      assert.match(result.error.message, /toHaveLength/);
    }
  }
  return statuses;
}
function inspect(label) {
  const dir = path.join('weak', 'trips-' + label);
  const trace = (...args) => run(['trace', ...args]);
  trace('open', path.join(dir, 'trace.zip'));
  try {
    const list = trace('requests', '--method', 'POST');
    const requests = [...list.matchAll(/^\s*(\d+)\.\s+POST\s+(\d+)\s+trips\s/gm)].map(([, id, status]) => {
      const detail = trace('request', id);
      const key = detail.match(/^\s*idempotency-key:\s*(\S+)/im)[1];
      assert.match(detail, /POST http:\/\/127\.0\.0\.1:\d+\/trips/);
      return [Number(status), key];
    });
    assert.deepEqual(requests.map(r => r[0]), [504, 200]);
    const rows = JSON.parse(fs.readFileSync(path.join(dir, 'rows.json'), 'utf8'));
    return { label, requests, rows };
  } finally { trace('close'); }
}
const weak = suite(false);
const evidence = labels.map(inspect);
const strict = suite(true);
assert.deepEqual(evidence.map(e => e.requests.map(([, key]) => key)),
  [['trip-7','trip-7'], ['trip-7','trip-8'], ['trip-7','trip-7']]);
for (const { rows } of evidence) {
  for (const row of rows) assert.equal(row.km, 7);
}
assert.deepEqual(weak, ['passed','passed','passed']);
assert.deepEqual(strict, ['failed','failed','passed']);
assert.deepEqual(evidence.map(e => e.rows.map(row => row.op)), [['trip-7','trip-7'],['trip-7','trip-8'],['trip-7']]);
const packets = { trace: [], storage: [] };
for (const { label, requests, rows } of evidence) {
  const line = label + ' | passed | ' + requests.map(([s,k]) => s + ' ' + k).join(' | ');
  packets.trace.push(line);
  packets.storage.push(line + ' | ' + rows.map(row => row.id + ':' + row.op).join(' '));
}
const result = { node: process.version, playwright: require('playwright/package.json').version,
  sqlite: process.versions.sqlite, weak, strict, evidence, packets };
console.log(JSON.stringify(result, null, 2));
fs.writeFileSync('observed.json', JSON.stringify(result, null, 2) + '\n');
