/**
 * Node checks of json-form.js pure parts (step4 15.2): flat ↔ nested paths match the backend
 * InputAssembler, and the inline checks follow the schema (expressions always pass).
 * Run: node frontend/js/json-form.test.js
 */
'use strict';
const assert = require('node:assert/strict');
const F = require('./json-form.js');

let passed = 0;
function test(name, fn) {
  try {
    fn();
    passed++;
  } catch (e) {
    console.error('FAIL ' + name + '\n' + (e.stack || e));
    process.exitCode = 1;
  }
}

test('nest and flatten are inverse', () => {
  const flat = { 'vo.a': 1, 'vo.b': 'x', 'items[0].name': 'n', 'items[1].name': 'm', top: true };
  const nested = F.nest(flat);
  assert.deepEqual(nested, { vo: { a: 1, b: 'x' }, items: [{ name: 'n' }, { name: 'm' }], top: true });
  assert.deepEqual(F.flatten(nested), flat);
});

test('empty containers survive a round trip', () => {
  assert.deepEqual(F.flatten({ a: {}, b: [] }), { a: {}, b: [] });
});

test('checks follow the schema', () => {
  assert.equal(F.check({ type: 'string' }, true, ''), '필수 값');
  assert.equal(F.check({ type: 'string' }, false, ''), null);
  assert.match(F.check({ type: 'string', maxLength: 3 }, false, 'abcd'), /최대 3자/);
  assert.equal(F.check({ type: 'string', maxLength: 3 }, false, '${today}'), null);
  assert.match(F.check({ type: 'integer' }, false, '1.5'), /정수/);
  assert.equal(F.check({ type: 'integer', minimum: 1 }, false, 5), null);
  assert.match(F.check({ type: 'integer', maximum: 10 }, false, 11), /최대 10/);
  assert.match(F.check({ type: 'string', pattern: '\\d{8}' }, false, '2026-12'), /형식/);
  assert.equal(F.check({ type: 'string', pattern: '\\d{8}' }, false, '20261208'), null);
  assert.match(F.check({ type: 'string', format: 'email' }, false, 'nope'), /이메일/);
  assert.ok(F.isExpr('${capture.acctNo}'));
  assert.ok(!F.isExpr('a${today}'));
});

if (!process.exitCode) console.log(passed + ' passed');
