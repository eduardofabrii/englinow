import assert from 'node:assert/strict';
import { test } from 'node:test';

import { mark } from '../src/app/text.ts';

const words = (text: string, terms: string[]) =>
  mark(text, terms).filter((p) => p.word).map((p) => p.text);

test('marca plural e maiúsculas', () => {
  assert.deepEqual(words('The Researchers found a tiny frog.', ['researcher', 'tiny']), ['Researchers', 'tiny']);
});

test('não marca o termo no meio de outra palavra', () => {
  assert.deepEqual(words('A destiny, not tiny.', ['tiny']), ['tiny']);
});

test('termo com hífen ou espaço', () => {
  assert.deepEqual(words('A high-pitched call. They take part.', ['high-pitched', 'take part']), ['high-pitched', 'take part']);
});

test('sem vocabulário devolve o texto inteiro', () => {
  assert.deepEqual(mark('Hello.', []), [{ text: 'Hello.', word: false }]);
});

test('os trechos remontam o texto', () => {
  const text = 'Species of frog, new species.';
  assert.equal(mark(text, ['species']).map((p) => p.text).join(''), text);
});
