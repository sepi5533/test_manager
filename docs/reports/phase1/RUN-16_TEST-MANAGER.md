# 파싱·해석률 보고서 — RUN 16

| 항목 | 값 |
|---|---|
| 프로젝트 / 브랜치 | TEST-MANAGER / - |
| 소스 (LOCAL) | G:\TestManager\backend |
| 커밋/리비전 | - |
| 상태 | COMPLETED |
| 소요 시간 | 4339 ms |
| 도구 버전 | test-manager/0.0.1-SNAPSHOT javaparser/3.28.2 jgit/7.8.1.202611041320-r |

## 1. 소스·파싱

| 지표 | 값 |
|---|---:|
| Java 파일 | 74 |
| 파싱 성공 / 실패 | 74 / 0 |
| 파싱 성공률(%) | 100 |
| 소스 루트 | 1 |
| 의존 JAR (발견 / 로딩) | 89 / 89 |
| MS949 대체 디코딩 파일 | 0 |

## 2. 심볼 해석

| 지표 | 값 |
|---|---:|
| 타입 / 메서드 | 95 / 226 |
| 진입점 | 7 {REST=7} |
| 호출 | 2544 |
| **심볼 해석률(%)** — SymbolSolver RESOLVED | 64.5 |
| **유효 해석률(%)** — RESOLVED + INFERRED | 97.7 |
| 호출 해석 상태 | {AMBIGUOUS=2, INFERRED=843, RESOLVED=1642, UNRESOLVED=57} |
| 호출 종류 | {ACCESSOR=606, EXTERNAL=1370, INTERNAL=462, MAPPER=39, UNKNOWN=67} |

## 3. SQL (MyBatis)

| 지표 | 값 |
|---|---:|
| 매퍼 XML | 3 |
| SQL 문장 (출처별) | 33 {MYBATIS_XML=33} |
| SQL 유형 | {DELETE=8, INSERT=9, SELECT=10, UPDATE=6} |
| 동적 SQL / ${} 사용 | 2 / 0 |
| include 오류 | 0 |
| 매퍼 메서드 연결 (연결 / 전체, %) | 33 / 33 (100) |

## 4. 흐름

| 지표 | 값 |
|---|---:|
| 흐름 / 단계 | 7 / 391 |
| 검증 포인트 후보 | 8 |
| CYCLE_CUT / 미해석·모호 단계 / 잘린 흐름 | 70 / 1 / 1 |

## 5. 이슈 (단계별 전체 건수)

| 단계 | 코드별 건수 |
|---|---|
| SOURCE_READY | {} |
| PARSED | {PARSE-002=57, PARSE-003=2} |
| SQL_ANALYZED | {} |
| FLOW_BUILT | {FLOW-001=1} |

저장된 이슈 표본 (코드당 최대 500건 저장):

| 단계 | 심각도 | 코드 | 저장 건수 | 예시 메시지 |
|---|---|---|---:|---|
| PARSED | WARN | PARSE-002 | 57 | add(): receiver type unknown: UnsolvedSymbolException Unsolved symbol in bySimple.computeIfAbsent(t.getSimpleName(), k -> new ArrayList<>()).add(t) : bySimple.computeIfAbsent(t.getSimpleName(), k -> new ArrayList<>()) |
| PARSED | WARN | PARSE-003 | 2 | acquire(): multiple implementations: 3 |
| FLOW_BUILT | WARN | FLOW-001 | 1 | 흐름 단계 상한(300) 초과로 잘림 |

## 6. 미해석·모호 호출 상위 원인

| 상태 | 수신 타입 | 원인 | 건수 |
|---|---|---|---:|
| UNRESOLVED | `(unknown)` | receiver type unknown | 56 |
| AMBIGUOUS | `com.testmanager.analyzer.extract.Annotations` | overloaded | 1 |
| AMBIGUOUS | `com.testmanager.analyzer.source.SourceAcquirer` | multiple implementations | 1 |
| UNRESOLVED | `com.testmanager.analyzer.extract.Annotations` | method not found in com.testmanager.analyzer.extract.Annotations | 1 |

## 7. 흐름 목록 (최대 100)

| 유형 | 진입 | 단계 | 깊이 | DB | I/F | 검증 | 순환 | 미해석 |
|---|---|---:|---:|---:|---:|---:|---:|---:|
| REST | GET /api/system/db | 2 | 1 | 1 | 0 | 0 | 0 | 0 |
| REST | GET /api/system/ping | 1 | 0 | 0 | 0 | 0 | 0 | 0 |
| REST | POST /api/v1/runs | 300 | 10 | 19 | 0 | 8 | 70 | 1 |
| REST | GET /api/v1/runs | 5 | 2 | 2 | 0 | 0 | 0 | 0 |
| REST | GET /api/v1/runs/{runId} | 4 | 2 | 1 | 0 | 0 | 0 | 0 |
| REST | GET /api/v1/runs/{runId}/report | 7 | 3 | 4 | 0 | 0 | 0 | 0 |
| REST | GET /api/v1/runs/{runId}/report.md | 72 | 4 | 4 | 0 | 0 | 0 | 0 |
