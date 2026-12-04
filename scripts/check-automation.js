'use strict';

const assert = require('node:assert/strict');
const { facts, findAnswer } = require('../automatyzacja/demo');

const cases = [
  ['Ile kosztuje manicure hybrydowy?', 'demo-cennik'],
  ['Jaka jest cena zdjęcia hybrydy?', 'demo-cennik'],
  ['cennik', 'demo-cennik'],
  ['Jak umówić wizytę?', 'demo-zapisy'],
  ['Chcę przełożyć rezerwację', 'demo-odwolanie'],
  ['Jak zmienic termin wizyty?', 'demo-odwolanie'],
  ['Czy macie jutro wolny termin?', null],
  ['Czy mogę umówić się dziś?', null],
  ['Ile kosztuje pedicure?', null],
  ['Czy lakier hybrydowy jest bezpieczny przy alergii?', null],
  ['Ile kosztuje manicure i jak zmienić termin?', null],
  ['', null],
];

for (const [question, expected] of cases) assert.equal(findAnswer(question)?.id ?? null, expected, question);
assert.equal(new Set(facts.map(fact => fact.id)).size, facts.length);
console.log(`Checked ${cases.length} examples of source matching and fallback.`);
