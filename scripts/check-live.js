// 실행 중인 서버의 온톨로지 응답 시간과 동등성 (설계 08의 7.3 5단계, 8장). GET만 부른다.
//   node scripts/check-live.js http://localhost:8080 newcpms
// 종료 코드: 0 목표 안, 1 경고, 2 확인하지 못함
const [, , url = 'http://localhost:8080', system = 'newcpms'] = process.argv;
const base = `${url}/api/v1/ontology/${encodeURIComponent(system)}`;
const warnings = [];

async function get(path, params = {}) {
  const began = performance.now();
  const r = await fetch(`${base}${path}?${new URLSearchParams(params)}`, { signal: AbortSignal.timeout(60000) });
  const text = await r.text();
  if (!r.ok) throw new Error(`${path} HTTP ${r.status} ${text.slice(0, 200)}`);
  return { body: JSON.parse(text), seconds: (performance.now() - began) / 1000 };
}

/** 세 번 재서 가장 느린 값으로 판정한다. */
async function timed(name, limit, path, params) {
  const s = [];
  for (let i = 0; i < 3; i++) s.push((await get(path, params)).seconds);
  const worst = Math.max(...s);
  console.log(`  ${name}: ${s.map((x) => x.toFixed(2)).join(', ')}초 (목표 ${limit}초)`);
  if (worst > limit) warnings.push(`${name} ${worst.toFixed(1)}초`);
}

(async () => {
  const loaded = (await get('/snapshots')).body.filter((s) => s.status === 'LOADED');
  if (!loaded.length) throw new Error(`적재된 스냅샷이 없음: ${system}`);
  const last = loaded[loaded.length - 1];
  const load = (last.result.elapsedMs || 0) / 1000;
  console.log(`  최근 적재(스냅샷 ${last.snapshotId}): ${load.toFixed(0)}초 (목표 300초)`);
  if (load > 300) warnings.push(`적재 ${load.toFixed(0)}초`);

  let same = 0;
  for (const s of loaded) {
    const e = (await get('/equivalence', { snapshotId: s.snapshotId })).body;
    if (!e.comparable) continue;
    same++;
    const off = e.onlyOntology.length + e.onlyAnalysis.length + e.different.length;
    console.log(`  동등성(스냅샷 ${s.snapshotId}): 분석 ${e.analysis}건 중 ${e.same}건 같음`);
    if (off || e.same !== e.analysis) warnings.push(`동등성 스냅샷 ${s.snapshotId} 차이 ${off}건`);
    for (const [cq, path] of [['CQ-07', '/retest'], ['CQ-08', '/untested-flows']]) await timed(`${cq}(스냅샷 ${s.snapshotId})`, 5, path, { snapshotId: s.snapshotId });
  }
  if (!same) console.log('  소스 변경이 있는 스냅샷이 없어 동등성과 CQ-07, 08은 재지 않음');

  const pick = async (type, q) => ((await get('/entities', { type, q })).body.entities[0] || {}).key;
  const method = await pick('Method', 'Service');
  const column = await pick('DbColumn', 'ID');
  if (!method || !column) throw new Error('물어볼 메서드나 컬럼을 찾지 못함');
  await timed('CQ-01', 3, '/impact', { type: 'METHOD', key: method });
  const [table, col] = column.split('.').slice(-2);
  await timed('CQ-02', 3, '/column-impact', { table, column: col });

  console.log(warnings.length ? `목표를 벗어남: ${warnings.join(', ')}` : '적재 시간, 응답 시간, 동등성이 모두 목표 안');
  process.exitCode = warnings.length ? 1 : 0;
})().catch((e) => {
  console.log(`서버를 확인하지 못함(${url}): ${e.cause ? e.cause.code || e.cause.message : e.message}`);
  process.exitCode = 2;
});
