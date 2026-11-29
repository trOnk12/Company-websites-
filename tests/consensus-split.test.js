'use strict';

const { test, expect } = require('@playwright/test');
const { execFileSync } = require('node:child_process');
const path = require('node:path');

const script = path.join(__dirname, '..', 'labs', 'consensus', 'split.py');

function run(...args) {
  return execFileSync('python3', [script, ...args], { encoding: 'utf8' }).trim().split('\n');
}

test('the majority preserves Ada as the only confirmed grant', () => {
  expect(run()).toEqual([
    'before_split committed=1 confirmations=ada',
    'isolated_a copies_for_ben=1 required=2 ben=unavailable',
    'majority_side leader=B term=8 committed=2 free=0',
    'after_heal confirmations=ada history=grant:ada,no-op',
  ]);
});

test('acknowledging on the minority creates a confirmation absent from history', () => {
  expect(run('--unsafe-minority-ack')).toEqual([
    'before_split committed=1 confirmations=ada',
    'isolated_a copies_for_ben=1 required=2 ben=confirmed_unsafe',
    'majority_side leader=B term=8 committed=2 free=0',
    'after_heal confirmations=ada,ben history=grant:ada,no-op',
  ]);
});

test('two of five cannot confirm', () => {
  expect(run('--members', '5', '--matching-copies', '2')).toEqual([
    'members=5 matching_copies=2 required=3 can_confirm=no',
  ]);
});

test('three of five can confirm', () => {
  expect(run('--members', '5', '--matching-copies', '3')).toEqual([
    'members=5 matching_copies=3 required=3 can_confirm=yes',
  ]);
});
