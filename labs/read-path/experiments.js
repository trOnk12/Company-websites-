'use strict';

// These functions also supply the code printed in the lessons and offline notes.
function routeRequests(policy, requests) {
  const finishTimes = [[], []];
  return requests.map(([arrival, duration], index) => {
    const busy = finishTimes.map(times => times.filter(t => t > arrival).length);
    let worker = index % 2;
    if (policy === 'fewest outstanding') worker = busy[0] <= busy[1] ? 0 : 1;

    const lastFinish = finishTimes[worker].at(-1) ?? 0;
    const start = Math.max(arrival, lastFinish);
    const finish = start + duration;
    finishTimes[worker].push(finish);
    return { request: index + 1, worker: ['A', 'B'][worker],
      arrival, start, finish, waiting: start - arrival };
  });
}

async function readBurst(share, failWest, clearSettled = true) {
  const pending = new Map();
  const calls = { west: 0, east: 0 };

  async function fetchReading(key) {
    calls[key]++;
    const shouldFail = key === 'west' && failWest;
    await Promise.resolve(); // Let all three callers enter before completion.
    if (shouldFail) throw new Error('temporarily unavailable');
    return key + ' map';
  }

  function read(key) {
    if (!share) return fetchReading(key);
    if (!pending.has(key)) {
      const result = fetchReading(key).finally(() => {
        if (clearSettled) pending.delete(key);
      });
      pending.set(key, result);
    }
    return pending.get(key);
  }

  const results = await Promise.allSettled(['west', 'west', 'east'].map(read));
  const describe = item => item.status === 'fulfilled' ? item.value : 'unavailable';
  const burst = { phase: 'burst', westCalls: calls.west, eastCalls: calls.east,
    replies: results.map(describe).join(', ') };
  failWest = false;
  const [later] = await Promise.allSettled([read('west')]);
  return [burst, { phase: 'later read', westCalls: calls.west,
    eastCalls: calls.east, replies: describe(later) }];
}

function testBreaker(probeReply) {
  let state = 'closed';
  let failures = 0;
  let nextProbe = 0;
  const rows = [];
  function attempt(time, name) {
    if (state === 'open' && time >= nextProbe) state = 'ready';
    const allowed = state === 'closed' || state === 'ready';
    if (state === 'ready') state = 'probing';
    rows.push({ time, event: name, state, decision: allowed ? 'call' : 'refuse' });
    return allowed;
  }
  function complete(time, ok, event = 'reply') {
    failures = ok ? 0 : failures + 1;
    if (ok) state = 'closed';
    else if (state === 'probing' || failures >= 2) {
      state = 'open';
      nextProbe = time + 100;
    }
    rows.push({ time, event, state, decision: ok ? 'success' : 'failure' });
  }

  if (attempt(0, 'first')) complete(5, false);
  if (attempt(6, 'second')) complete(10, false);
  attempt(50, 'early');
  if (attempt(110, 'probe')) {
    attempt(111, 'during probe');
    if (probeReply === 'success' || probeReply === 'failure') {
      complete(115, probeReply === 'success');
    }
  }
  attempt(116, 'next');
  if (probeReply === 'timeout') {
    complete(130, false, 'probe deadline');
    attempt(229, 'before new trial');
    if (attempt(230, 'new trial')) complete(235, true);
    attempt(236, 'after recovery');
  }
  return rows;
}

function borrowForEast(bothExpire, poolPolicy) {
  // Both waits share one query on the pool's only session.
  const trace = [];
  const callers = new Set(['Ada', 'Ben']);
  let session = 'west';
  let west = 'running';
  function show(event) {
    trace.push({ Event: event, Callers: callers.size, 'Session 1': session });
  }
  function expire(name, ms) {
    callers.delete(name);
    show(ms + ' ms, ' + name + ' deadline (504)');
    if (callers.size === 0 && poolPolicy === 'cancel') {
      west = 'cancelling';
      show('Cancel requested');
    }
  }
  function westReply(sqlstate) {
    if (sqlstate === '57014') {
      west = 'failed';
      show('West stopped (' + sqlstate + ')');
      return;
    }
    west = 'finished';
    if (callers.size === 0) show('West finishes late');
  }
  function returnSession() {
    if (west !== 'finished') throw new Error('West still needs the session');
    session = 'free';
    show('West returns session');
    for (const name of callers) {
      callers.delete(name);
      show(name + ' gets 200');
    }
  }

  show('West SQL starts');
  expire('Ada', 400);
  if (bothExpire) expire('Ben', 800);
  if (callers.size) {
    westReply();
    returnSession();
  }
  // The failed transaction still holds the session when east arrives.
  if (west === 'cancelling') westReply('57014');
  if (session !== 'free') show('East waits for pool');
  if (west === 'failed') {
    west = 'finished';
    show('Rollback done');
    returnSession();
  }

  if (session === 'free') {
    session = 'east';
    show('East SQL starts');
    session = 'free';
    show('East gets 200');
  } else {
    // East's borrowing deadline passes while west is still blocked.
    show('East gets 503, no SQL');
    westReply();
    returnSession();
  }
  return trace;
}

async function compareWaiters(split, bothExpire = false) {
  let releaseStorage, expireAda, expireBen;
  let reads = 0;
  const fills = [];
  const storageReady = new Promise(resolve => { releaseStorage = resolve; });
  const adaDeadline = new Promise(resolve => { expireAda = resolve; });
  const benDeadline = new Promise(resolve => { expireBen = resolve; });

  function makeInstance() {
    const pending = new Map();
    function read(lot, deadline) {
      if (!pending.has(lot)) {
        reads++;
        const work = storageReady.then(() => '200 ' + lot);
        const shared = work.finally(() => pending.delete(lot));
        pending.set(lot, shared);
        fills.push(shared);
      }
      return Promise.race([pending.get(lot), deadline]);
    }
    return { read, pending };
  }

  const first = makeInstance();
  const second = split ? makeInstance() : first;
  const rows = [];
  function record(event, short, long) {
    const row = { event, short, long, reads };
    if (bothExpire) row.pending = first.pending.size;
    rows.push(row);
  }
  const short = first.read('west', adaDeadline);
  const long = second.read('west', benDeadline);
  expireAda('504 timeout');
  const shortReply = await short;
  record('deadline', shortReply, 'waiting');
  if (bothExpire) {
    expireBen('504 timeout');
    record('Ben deadline', shortReply, await long);
  }
  releaseStorage();
  await Promise.all(fills); // Even two expired waits leave their uncancelled work running.
  const longReply = await long;
  record('storage replies', shortReply, longReply);
  const later = await second.read('west', new Promise(() => {}));
  record('later lookup: ' + later, 'finished', 'finished');
  return rows;
}

// Times in ms from receipt at the gateway. Dan always arrives after east starts.
// One read at a time, no queue. A deadline wins a tie. Release precedes arrival.
function compareLimits(route, work, back, checks, dan) {
  const deadline = 1000;
  const ready = route + work;
  function tryLimit(limit) {
    const stop = checks && ready >= limit;
    const free = stop ? limit : ready;
    const cara = !stop && ready + back < deadline ? 200 : 504;
    const north = dan >= free ? 200 : 503;
    return [limit, free, stop ? 'stop' : 'finish', cara, north];
  }
  const fresh =
    tryLimit(route + 1000);
  const original =
    tryLimit(deadline);
  return ['Limit (ms)', 'Free at (ms)', 'East', 'Cara', 'Dan'].map((item, i) =>
    ({ Check: item, Fresh: fresh[i], Original: original[i] }));
}

const traffic = [[0, 100], [0, 10], [10, 10], [20, 10]];
const readPathExamples = {
  limits: {
    run: compareLimits, focus: ['const fresh =', 'tryLimit(deadline);'],
    summary(rows, arrival) {
      const { Fresh, Original } = rows.find(row => row.Check === 'Dan');
      if (Fresh === Original) return 'At ' + arrival + ' ms, Dan gets ' + Fresh + ' under both rules.';
      return 'At ' + arrival + ' ms, Dan gets ' + Fresh + ' with a fresh second and ' + Original + ' with the original limit.';
    },
    range: { label: 'Dan arrives at', min: 700, max: 1350, step: 25, unit: 'ms' },
    variants: [
      ['Slow route', [600, 650, 0, true, 1050]],
      ['Fast route', [100, 650, 0, true, 1050]],
      ['Ignore the clock', [600, 650, 0, false, 1050]],
      ['Slow reply', [600, 300, 150, true, 1050]]
    ]
  },
  routing: { run: routeRequests, focus: ['const busy =', 'if (policy ==='], variants: [
    ['Round robin', ['round robin', traffic]],
    ['Fewest outstanding requests', ['fewest outstanding', traffic]],
    ['Equal jobs, round robin', ['round robin', [[0, 10], [0, 10], [10, 10], [20, 10]]]],
    ['Equal counts, unequal work', ['fewest outstanding', [[0, 100], [0, 11], [10, 10], [20, 10]]]]
  ] },
  coalescing: { run: readBurst, focus: ['if (!pending.has(key))', 'return pending.get(key);'], variants: [
    ['Independent reads', [false, false]],
    ['Share reads for each lot', [true, false]],
    ['Shared west read fails', [true, true]],
    ['Keep the failed promise', [true, true, false]]
  ] },
  breaker: { run: testBreaker, focus: ["if (state === 'open'", "if (state === 'ready') state"], variants: [
    ['Recovery probe succeeds', ['success']],
    ['Recovery probe fails', ['failure']],
    ['Recovery probe never replies', ['missing']],
    ['Missing reply with a probe deadline', ['timeout']]
  ] },
  waiters: { run: compareWaiters, focus: ['if (!pending.has(lot))', 'return Promise.race'], variants: [
    ['Both callers reach one instance', [false]],
    ['One caller on each instance', [true]],
    ['Both deadlines expire on one instance', [false, true]]
  ] },
  pool: { run: borrowForEast, focus: ['callers.delete(name)', '}'], variants: [
    ['Pool, Ben stays', [false, 'cancel']],
    ['Pool, keep west running', [true, 'keep']],
    ['Pool, cancel west', [true, 'cancel']]
  ] }
};

if (typeof module !== 'undefined') module.exports = readPathExamples;
