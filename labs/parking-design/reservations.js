'use strict';

window.parkingReservations = (() => {
  function openDatabase(name, stores = ['inventory', 'claims']) {
    return new Promise((resolve, reject) => {
      const request = indexedDB.open(name, 1);
      request.onupgradeneeded = () => {
        for (const store of stores) request.result.createObjectStore(store);
      };
      request.onsuccess = () => resolve(request.result);
      request.onerror = () => reject(request.error);
    });
  }

  function finished(tx) {
    return new Promise((resolve, reject) => {
      tx.oncomplete = resolve;
      tx.onabort = () => reject(tx.error || new Error('Transaction aborted'));
    });
  }

  async function reserve(db, id, abortBeforeCommit = false) {
    const tx = db.transaction(['inventory', 'claims'], 'readwrite');
    const done = finished(tx);
    const claims = tx.objectStore('claims');
    const inventory = tx.objectStore('inventory');
    const existing = claims.get(id);
    let outcome;
    existing.onsuccess = () => {
      if (existing.result) { outcome = 'replayed the existing claim'; return; }
      const free = inventory.get('free');
      free.onsuccess = () => {
        if (free.result === 0) { outcome = 'lot full'; return; }
        claims.put(true, id);
        inventory.put(free.result - 1, 'free');
        outcome = 'confirmed';
        if (abortBeforeCommit) tx.abort();
      };
    };
    try { await done; }
    catch (error) { if (abortBeforeCommit && !tx.error) return 'aborted before commit'; throw error; }
    return outcome;
  }

  async function runParking(config, retry = false) {
    const name = 'parking-course-' + crypto.randomUUID();
    const connections = [];
    try {
      const first = await openDatabase(name);
      connections.push(first);
      const second = await openDatabase(name);
      connections.push(second);
      const seed = first.transaction('inventory', 'readwrite');
      seed.objectStore('inventory').put(retry ? 2 : Number(config.get('spaces')), 'free');
      await finished(seed);
      let results;
      if (retry) {
        const cut = config.get('cut') === 'before';
        const attempted = await reserve(first, 'Ada-1', cut);
        const replay = await reserve(second, config.get('identity') === 'same' ? 'Ada-1' : 'Ada-2');
        results = ['First call: ' + attempted + ' (phone received no reply)', 'Retry: ' + replay];
      } else {
        const a = config.get('first');
        const b = a === 'Ada' ? 'Ben' : 'Ada';
        const outcomes = await Promise.all([reserve(first, a), reserve(second, b)]);
        results = [a + ': ' + outcomes[0], b + ': ' + outcomes[1]];
      }
      const read = first.transaction(['inventory', 'claims']);
      const free = read.objectStore('inventory').get('free');
      const claims = read.objectStore('claims').getAllKeys();
      await finished(read);
      return { replies: results, free: free.result, claims: claims.result };
    } finally {
      for (const db of connections) db.close();
      indexedDB.deleteDatabase(name);
    }
  }

  return { openDatabase, finished, runParking };
})();
