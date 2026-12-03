'use strict';

const { test, expect } = require('@playwright/test');
const { execFileSync } = require('node:child_process');
const path = require('node:path');

const script = path.join(__dirname, '..', 'labs', 'latency', 'trace.py');

function run(...args) {
  return execFileSync('python3', [script, ...args], { encoding: 'utf8' }).trim().split('\n');
}

test('one borrowed connection keeps the request outside the database', () => {
  expect(run('--scenario', 'pool-wait')).toEqual([
    'pool_wait before_release acquired=no available=0',
    'pool_wait after_release wait_dominates=yes result=18 available=1',
  ]);
});

test('a slow query starts after the request acquires the connection', () => {
  expect(run('--scenario', 'slow-query')).toEqual([
    'slow_query during_query acquired=yes response=pending available=0',
    'slow_query after_query query_dominates=yes result=18 available=1',
  ]);
});

test('the combined run preserves both diagnoses', () => {
  expect(run()).toEqual([
    'pool_wait before_release acquired=no available=0',
    'pool_wait after_release wait_dominates=yes result=18 available=1',
    'slow_query during_query acquired=yes response=pending available=0',
    'slow_query after_query query_dominates=yes result=18 available=1',
  ]);
});
