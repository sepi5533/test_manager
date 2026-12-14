/**
 * Node checks of the editor model (step3 8.1, 8.4, 17.1): every command undoes and redoes back to the
 * same state, phase rules hold after edits, and toStructure re-parents across excluded rows.
 * Run: node frontend/js/flow-model.test.js (also run by backend UserFlowJsParityTest).
 */
'use strict';
const assert = require('node:assert/strict');
const M = require('./flow-model.js');

// 1 C#insert > 2 S#insert > {3 V#check, 4 L#log, 5 M#insert, 6 M#select, 7 H#send > 8 H#build}
function fixture() {
  const r = (seq, parent, depth, name, kind, extra) => Object.assign({
    originSeq: seq, originParentSeq: parent, originDepth: depth, stepName: name, className: name.split('#')[0],
    callKind: kind, sqlType: null, tables: [], bizTerm: null, desc: name + ' 설명', verify: 'N', reviewed: 'N',
    suggest: 'N', conflict: 'N', ruleVerify: 'N', phaseNo: seq <= 4 ? 1 : 2, excluded: false,
    excludeReason: null, excludeText: null, verifyNote: null, flags: [],
  }, extra || {});
  const rows = [
    r(1, null, 0, 'RestdeController#insert', 'DIRECT', { bizTerm: '휴일 등록 요청' }),
    r(2, 1, 1, 'RestdeService#insert', 'INTERNAL', { bizTerm: '휴일 등록' }),
    r(3, 2, 2, 'Validator#check', 'INTERNAL'),
    r(4, 2, 2, 'LogUtil#log', 'INTERNAL'),
    r(5, 2, 2, 'RestdeMapper#insert', 'MAPPER', { sqlType: 'INSERT', tables: ['TB_RESTDE'], suggest: 'Y', ruleVerify: 'Y', verify: 'Y' }),
    r(6, 2, 2, 'RestdeMapper#select', 'MAPPER', { sqlType: 'SELECT', tables: ['TB_RESTDE'], suggest: 'REVIEW' }),
    r(7, 2, 2, 'CourtClient#send', 'HTTP', { ruleVerify: 'Y', verify: 'Y', conflict: 'Y' }),
    r(8, 7, 3, 'CourtClient#build', 'INTERNAL'),
  ];
  rows.forEach((x, i) => {
    x.origin = { bizTerm: x.bizTerm, desc: x.desc, verify: x.verify, phaseNo: x.phaseNo, pos: i };
  });
  return {
    flow: { entryType: 'HTTP', httpMethod: 'POST', url: '/restde', ui: [], title: '휴일 등록', summary: null },
    rows,
    phases: [{ no: 1, name: '요청 접수', desc: null, source: 'AI' }, { no: 2, name: '휴일 등록', desc: null, source: 'AI' }],
    lockVersion: 0,
  };
}

const snap = (m) => JSON.stringify({ rows: m.rows(), phases: m.phases(), title: m.state.flow.title, summary: m.state.flow.summary });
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

/** do → undo restores the start; redo restores the result; repeated twice. */
function roundTrip(name, cmd, setup) {
  test('round trip: ' + name, () => {
    const m = M.create(fixture());
    if (setup) setup(m);
    const before = snap(m);
    assert.equal(cmd(m), true, name + ' should change something');
    const after = snap(m);
    assert.notEqual(after, before);
    for (let i = 0; i < 2; i++) {
      assert.equal(m.undo(), true);
      assert.equal(snap(m), before);
      assert.equal(m.redo(), true);
      assert.equal(snap(m), after);
    }
    assert.equal(m.canRedo(), false);
  });
}

roundTrip('exclude', (m) => m.exclude([4], 'LOG', '로그'));
roundTrip('excludeTree', (m) => m.exclude([7], 'TECH', null, true));
roundTrip('restore', (m) => m.restore(4), (m) => m.exclude([4], 'LOG'));
roundTrip('move', (m) => m.move([6], 2));
roundTrip('shift', (m) => m.shift(5, -1));
roundTrip('edit term', (m) => m.edit(3, 'bizTerm', '입력 검증'));
roundTrip('edit desc', (m) => m.edit(3, 'desc', '새 설명'));
roundTrip('setVerify', (m) => m.setVerify([6, 3], 'Y'));
roundTrip('markReviewed', (m) => m.markReviewed(6));
roundTrip('assignPhase', (m) => m.assignPhase([4], 2));
roundTrip('renamePhase', (m) => m.renamePhase(2, '등록 처리', '저장과 통보'));
roundTrip('splitPhase', (m) => m.splitPhase(7, '외부 통보'));
roundTrip('mergePhase', (m) => m.mergePhase(2));
roundTrip('editHeader', (m) => m.editHeader('휴일 신규 등록', '요약'));

test('no-op commands record no history', () => {
  const m = M.create(fixture());
  assert.equal(m.restore(3), false);
  assert.equal(m.move([1], 0), false);
  assert.equal(m.splitPhase(1, 'x'), false);
  assert.equal(m.mergePhase(1), false);
  assert.equal(m.canUndo(), false);
  assert.equal(m.state.dirty, false);
});

test('read-only model rejects commands', () => {
  const f = fixture();
  f.readOnly = true;
  const m = M.create(f);
  assert.equal(m.exclude([4], 'LOG'), false);
  assert.equal(m.rows()[3].excluded, false);
});

test('unknown exclude reason becomes OTHER', () => {
  const m = M.create(fixture());
  m.exclude([4], 'BOGUS');
  assert.equal(m.row(4).excludeReason, 'OTHER');
});

test('excluding a whole phase drops and renumbers phases', () => {
  const m = M.create(fixture());
  m.exclude([1, 2, 3, 4], 'TECH');
  assert.deepEqual(m.phases().map((p) => [p.no, p.name]), [[1, '휴일 등록']]);
  assert.ok(m.rows().filter((r) => !r.excluded).every((r) => r.phaseNo === 1));
});

test('split then merge returns to two phases', () => {
  const m = M.create(fixture());
  m.splitPhase(7, '외부 통보');
  assert.deepEqual(m.phases().map((p) => p.no), [1, 2, 3]);
  assert.equal(m.row(8).phaseNo, 3);
  assert.equal(m.row(6).phaseNo, 2);
  m.mergePhase(3);
  assert.deepEqual(m.phases().map((p) => p.no), [1, 2]);
  assert.equal(m.row(8).phaseNo, 2);
});

test('move takes the phase of the row above', () => {
  const m = M.create(fixture());
  m.move([6], 2);
  assert.equal(m.row(6).phaseNo, 1);
  assert.equal(m.isModified(m.row(6), 'order'), true);
  assert.equal(m.isModified(m.row(1), 'order'), false);
});

test('toStructure re-parents across excluded rows and renumbers', () => {
  const m = M.create(fixture());
  m.exclude([2], 'TECH');
  const st = m.toStructure();
  assert.equal(st.steps.length, 7);
  assert.deepEqual(st.steps.map((s) => s.seq), [1, 2, 3, 4, 5, 6, 7]);
  const check = st.steps.find((s) => s.name === 'Validator#check');
  assert.equal(check.parent, 1);
  assert.equal(check.depth, 1);
  const build = st.steps.find((s) => s.name === 'CourtClient#build');
  assert.equal(build.parent, st.steps.find((s) => s.name === 'CourtClient#send').seq);
  assert.deepEqual(st.phases.map((p) => [p.no, p.fromSeq, p.toSeq]), [[1, 1, 3], [2, 4, 7]]);
});

test('labels and suggestions', () => {
  assert.equal(M.label('  용어 ', 'd', 'A#b'), '용어');
  assert.equal(M.label(null, 'x'.repeat(50), 'A#b'), 'x'.repeat(39) + '…');
  assert.equal(M.label(null, ' ', 'A#b'), 'b');
  const m = M.create(fixture());
  assert.equal(M.suggestOf(m.row(5)), 'Y');
  assert.equal(M.suggestOf(m.row(6)), 'REVIEW');
  m.markReviewed(6);
  assert.equal(M.suggestOf(m.row(6)), 'N');
});

test('validate: confirm errors and warnings', () => {
  const m = M.create(fixture());
  m.edit(3, 'desc', '');
  m.setVerify([7], 'N');
  const v = m.validate();
  assert.ok(v.errors.some((e) => e.code === 'E3' && e.originSeq === 3 && e.field === 'desc'), JSON.stringify(v.errors));
  assert.ok([...v.errors, ...v.warnings].some((e) => e.originSeq === 7), JSON.stringify(v));
});

test('W2 only for flows with a data change or external step', () => {
  assert.equal(M.verifiable({ sqlKey: 'm.save', sqlType: 'INSERT' }), true);
  assert.equal(M.verifiable({ sqlKey: 'm.list', sqlType: 'SELECT' }), false);
  assert.equal(M.verifiable({ callKind: 'HTTP' }), true);
  assert.equal(M.verifiable({ stepType: 'CONTROLLER' }), false);
  const w2 = (rows) => M.validate(rows, [], '제목', {}).warnings.filter((w) => w.code === 'W2');
  const base = { reviewed: 'Y', verify: 'N', bizTerm: 'x', desc: 'x', stepName: 's', excluded: false };
  // a screen-open flow: nothing to verify, no warning
  assert.equal(w2([{ ...base, originSeq: 1, stepType: 'CONTROLLER' }, { ...base, originSeq: 2, sqlKey: 'm.list', sqlType: 'SELECT' }]).length, 0);
  // a save flow with its INSERT unchecked: warned, naming the step
  const w = w2([{ ...base, originSeq: 1, stepType: 'CONTROLLER' }, { ...base, originSeq: 2, sqlKey: 'm.save', sqlType: 'INSERT', verifyNote: '해제' }]);
  assert.equal(w.length, 1);
  assert.ok(w[0].message.includes('원 2'), w[0].message);
});

test('payload, saved and load round trip', () => {
  const a = M.create(fixture());
  a.exclude([4], 'LOG', '로그');
  a.move([6], 2);
  a.edit(3, 'bizTerm', '입력 검증');
  a.editHeader('새 제목', null);
  const p = a.payload();
  assert.deepEqual(p.rows.map((r) => r.originSeq), [1, 2, 6, 3, 4, 5, 7, 8]);
  assert.equal(p.rows.find((r) => r.originSeq === 4).excludeReason, 'LOG');
  a.saved(5, 77);
  assert.equal(a.state.dirty, false);
  assert.equal(a.payload().lockVersion, 5);

  const b = M.create(fixture());
  b.load(p);
  assert.deepEqual(b.payload().rows, p.rows);
  assert.deepEqual(b.payload().phases, p.phases);
  assert.equal(b.state.flow.title, '새 제목');
  b.undo();
  assert.equal(snap(b), snap(M.create(fixture())));
});

if (!process.exitCode) console.log(passed + ' passed');
