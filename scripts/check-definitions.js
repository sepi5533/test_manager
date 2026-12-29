// 정의의 상호 참조 검사 (설계 08, 7.3의 2단계). DB와 서버가 없어도 된다. 규칙과 마이그레이션은 OntologyDefinitionTest가 본다.
//   node scripts/check-definitions.js [프로젝트 폴더]
//   - frontend 스크립트의 문법, 화면이 읽는 파일의 존재, 온톨로지 화면이 부르는 API의 존재
//   - docs/ontology 문서의 파일 링크, 코드가 쓰는 질문·검사·액션 ID가 문서에 정의되어 있는지 (문서가 없는 브랜치에서는 건너뜀)
const fs = require('fs');
const path = require('path');
const vm = require('vm');

const ROOT = path.resolve(process.argv[2] || path.join(__dirname, '..'));
const problems = [];
const done = [];
const read = (f) => fs.readFileSync(path.join(ROOT, f), 'utf8');
const list = (dir, ext) => fs.readdirSync(path.join(ROOT, dir), { recursive: true }).map((f) => path.posix.join(dir, String(f).replace(/\\/g, '/'))).filter((f) => f.endsWith(ext));

// frontend
const scripts = list('frontend/js', '.js').concat(list('scripts', '.js'));
for (const f of scripts) {
  const src = read(f);
  if (/^\s*(import|export)\s/m.test(src)) continue; // ES module: vm.Script는 읽지 못한다
  try {
    new vm.Script(src.replace(/^#!.*/, ''), { filename: f });
  } catch (e) {
    problems.push(`${f}: ${e.message} (${(String(e.stack).match(/:(\d+)\n/) || [])[1] || '?'}행)`);
  }
}
done.push(`스크립트 ${scripts.length}개`);
const pages = list('frontend', '.html');
for (const f of pages) {
  for (const m of read(f).matchAll(/<(?:script|link)\b[^>]*?\b(?:src|href)="([^"#?]+)/g)) {
    if (/^(https?:)?\/\/|^data:/.test(m[1])) continue;
    const at = m[1].startsWith('/') ? path.join(ROOT, 'frontend', m[1]) : path.join(ROOT, path.dirname(f), m[1]);
    if (!fs.existsSync(at)) problems.push(`${f}: 없는 파일 ${m[1]}`);
  }
}
done.push(`화면 ${pages.length}개`);

// 온톨로지 화면의 API
const controller = read('backend/src/main/java/com/testmanager/analyzer/api/OntologyController.java');
const paths = new Set([...controller.matchAll(/@(?:Get|Post)Mapping\("(\/[^"]+)"\)/g)].map((m) => m[1].split('/')[1]));
let calls = 0;
for (const f of scripts.filter((s) => /\/ontology[^/]*\.js$/.test(s))) {
  for (const m of read(f).matchAll(/\bbase\([\w.]*(?:\(\))?\)\s*\+\s*'\/([a-z-]+)/g)) {
    calls++;
    if (!paths.has(m[1])) problems.push(`${f}: 서버에 없는 API /${m[1]}`);
  }
}
done.push(`온톨로지 API ${paths.size}개, 화면의 호출 ${calls}곳`);

// 설계 문서
if (fs.existsSync(path.join(ROOT, 'docs/ontology'))) {
  const docs = list('docs/ontology', '.md');
  const text = docs.map(read).join('\n');
  let links = 0;
  for (const f of docs) {
    for (const m of read(f).replace(/```[\s\S]*?```/g, '').matchAll(/\]\(([^)#\s]+)(?:#[^)]*)?\)/g)) {
      if (/^[a-z]+:/.test(m[1])) continue;
      links++;
      if (!fs.existsSync(path.join(ROOT, path.dirname(f), decodeURIComponent(m[1])))) problems.push(`${f}: 없는 파일로 가는 링크 ${m[1]}`);
    }
  }
  const defined = new Set([...text.matchAll(/^\|\s*\**((?:CQ|IC|AV|ACT)-\d{2})\b/gm)].map((m) => m[1]));
  const used = new Map();
  for (const f of list('backend/src/main/java/com/testmanager/analyzer/ontology', '.java')) {
    for (const m of read(f).matchAll(/"((?:CQ|IC|AV|ACT)-\d{2})"/g)) used.set(m[1], path.basename(f));
  }
  for (const [id, f] of [...used].sort()) if (!defined.has(id)) problems.push(`${f}: ${id}가 설계 문서의 표에 없음`);
  done.push(`설계 문서 ${docs.length}개, 링크 ${links}개, 코드가 쓰는 ID ${used.size}개`);
} else {
  done.push('설계 문서 없음(건너뜀)');
}

problems.forEach((p) => console.log('실패  ' + p));
console.log(`${problems.length ? '문제 ' + problems.length + '건' : '문제 없음'} - ${done.join(', ')}`);
process.exit(problems.length ? 1 : 0);
