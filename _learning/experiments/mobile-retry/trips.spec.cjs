const { test, expect } = require('playwright/test');
const { createServer } = require('node:http');
const { DatabaseSync } = require('node:sqlite');
const { once } = require('node:events');
const { writeFileSync } = require('node:fs');

// A single test account and a fixed payload. Only the operation key changes.
for (const [label, rotate, deduplicate] of [
  ['lake', false, false],
  ['hill', true, true],
  ['port', false, true],
]) {
  test(label, async ({ request }, info) => {
    const file = info.outputPath('trips.sqlite');
    const db = new DatabaseSync(file);
    db.exec('CREATE TABLE trips (id INTEGER PRIMARY KEY, op TEXT NOT NULL, km INTEGER NOT NULL)');
    if (deduplicate) db.exec('CREATE UNIQUE INDEX one_per_key ON trips(op)');
    let attempts = 0;
    const server = createServer(async (req, res) => {
      if (req.method !== 'POST' || req.url !== '/trips') return res.writeHead(404).end();
      let body = '';
      for await (const part of req) body += part;
      const key = req.headers['idempotency-key'];
      db.prepare('INSERT OR IGNORE INTO trips(op, km) VALUES (?, ?)').run(key, JSON.parse(body).km);
      // SQLite has already committed. Simulate a gateway missing the first reply.
      if (++attempts === 1) res.writeHead(504).end('gateway timeout');
      else res.writeHead(200).end('saved');
    });
    try {
      server.listen(0, '127.0.0.1');
      await once(server, 'listening');
      const send = key => request.post('http://127.0.0.1:' + server.address().port + '/trips', {
        headers: { 'Idempotency-Key': key }, data: { km: 7 }, maxRetries: 0,
      });
      const first = await send('trip-7');
      expect(first.status()).toBe(504);
      const retry = await send(rotate ? 'trip-8' : 'trip-7');
      expect(retry.status()).toBe(200);
      expect(await retry.text()).toBe('saved');
      expect(attempts).toBe(2);
    } finally {
      server.closeAllConnections();
      await new Promise(resolve => server.close(resolve));
      db.close();
    }

    const fresh = new DatabaseSync(file, { readOnly: true });
    const trips = fresh.prepare('SELECT id, op, km FROM trips ORDER BY id').all();
    fresh.close();
    writeFileSync(info.outputPath('rows.json'), JSON.stringify(trips));
    if (process.env.CHECK_STORAGE === '1') expect(trips).toHaveLength(1);
  });
}
