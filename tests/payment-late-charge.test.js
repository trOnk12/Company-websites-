'use strict';

const { test, expect } = require('@playwright/test');
const { execFileSync } = require('node:child_process');
const path = require('node:path');

const script = path.join(__dirname, '..', 'labs', 'payments', 'late_charge.py');

function run(...args) {
  return execFileSync('python3', [script, ...args], { encoding: 'utf8' }).trim().split('\n');
}

test('a late charge preserves Ben and becomes one completed refund', () => {
  expect(run()).toEqual([
    '10:00 seat=B12 owner=ada hold=pending charge=unknown',
    '10:05 seat=B12 owner=none hold=expired charge=unknown',
    '10:06 seat=B12 owner=ben hold=confirmed',
    '10:07 charge=charge-91 outcome=succeeded ada=refund_pending refund_jobs=1 seat_owner=ben',
    'duplicate charge=charge-91 refund_jobs=1 seat_owner=ben',
    'refund_send id=refund:charge-91 local=pending provider=succeeded reply=lost',
    'reconcile id=refund:charge-91 local=complete provider_calls=1',
  ]);
});

test('a charge before expiry confirms Ada and needs no refund', () => {
  expect(run('--before-expiry')).toEqual([
    '10:00 seat=B12 owner=ada hold=pending charge=unknown',
    '10:04 charge=charge-91 outcome=succeeded hold=confirmed refund_jobs=0',
  ]);
});

test('a lost refund reply remains visibly pending without reconciliation', () => {
  expect(run('--skip-reconcile').at(-1)).toBe(
    'refund_send id=refund:charge-91 local=pending provider=succeeded reply=lost',
  );
});
