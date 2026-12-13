# 파싱·해석률 보고서 — RUN 15

| 항목 | 값 |
|---|---|
| 프로젝트 / 브랜치 | VACCT-SAMPLE / - |
| 소스 (LOCAL) | G:\TestManager\backend\src\test\resources\fixtures\vacct |
| 커밋/리비전 | - |
| 상태 | COMPLETED |
| 소요 시간 | 785 ms |
| 도구 버전 | test-manager/0.0.1-SNAPSHOT javaparser/3.28.2 jgit/7.8.1.202611041320-r |

## 1. 소스·파싱

| 지표 | 값 |
|---|---:|
| Java 파일 | 19 |
| 파싱 성공 / 실패 | 18 / 1 |
| 파싱 성공률(%) | 94.7 |
| 소스 루트 | 1 |
| 의존 JAR (발견 / 로딩) | 0 / 0 |
| MS949 대체 디코딩 파일 | 0 |

## 2. 심볼 해석

| 지표 | 값 |
|---|---:|
| 타입 / 메서드 | 18 / 27 |
| 진입점 | 7 {BATCH=1, CUSTOM=1, MQ=1, QUARTZ=1, REST=3} |
| 호출 | 29 |
| **심볼 해석률(%)** — SymbolSolver RESOLVED | 58.6 |
| **유효 해석률(%)** — RESOLVED + INFERRED | 96.6 |
| 호출 해석 상태 | {AMBIGUOUS=1, INFERRED=11, RESOLVED=17} |
| 호출 종류 | {ACCESSOR=5, EXTERNAL=4, HTTP=1, INTERNAL=12, JDBC=1, MAPPER=5, MQ_SEND=1} |

## 3. SQL (MyBatis)

| 지표 | 값 |
|---|---:|
| 매퍼 XML | 1 |
| SQL 문장 (출처별) | 5 {MYBATIS_ANNOTATION=1, MYBATIS_XML=4} |
| SQL 유형 | {DELETE=1, INSERT=1, SELECT=2, UPDATE=1} |
| 동적 SQL / ${} 사용 | 2 / 1 |
| include 오류 | 1 |
| 매퍼 메서드 연결 (연결 / 전체, %) | 5 / 5 (100) |

## 4. 흐름

| 지표 | 값 |
|---|---:|
| 흐름 / 단계 | 7 / 30 |
| 검증 포인트 후보 | 7 |
| CYCLE_CUT / 미해석·모호 단계 / 잘린 흐름 | 2 / 1 / 0 |

## 5. 이슈 (단계별 전체 건수)

| 단계 | 코드별 건수 |
|---|---|
| SOURCE_READY | {} |
| PARSED | {PARSE-001=1, PARSE-003=1} |
| SQL_ANALYZED | {SQL-003=1} |
| FLOW_BUILT | {} |

저장된 이슈 표본 (코드당 최대 500건 저장):

| 단계 | 심각도 | 코드 | 저장 건수 | 예시 메시지 |
|---|---|---|---:|---|
| PARSED | ERROR | PARSE-001 | 1 | Parse error. Found "{", (구문 오류) |
| SQL_ANALYZED | WARN | SQL-003 | 1 | include not found: com.example.vacct.mapper.VirtualAccountMapper.missingFragment (line 39) |
| PARSED | WARN | PARSE-003 | 1 | send(): multiple implementations: 2 |

## 6. 미해석·모호 호출 상위 원인

| 상태 | 수신 타입 | 원인 | 건수 |
|---|---|---|---:|
| AMBIGUOUS | `com.example.vacct.notify.NotifySender` | multiple implementations | 1 |

## 7. 흐름 목록 (최대 100)

| 유형 | 진입 | 단계 | 깊이 | DB | I/F | 검증 | 순환 | 미해석 |
|---|---|---:|---:|---:|---:|---:|---:|---:|
| BATCH | cron=0 0 2 * * * | 2 | 1 | 1 | 0 | 1 | 0 | 0 |
| CUSTOM | TmEntry | 1 | 0 | 0 | 0 | 0 | 0 | 0 |
| MQ | topics=court-result | 5 | 3 | 1 | 0 | 1 | 1 | 0 |
| QUARTZ | SettleJob | 1 | 0 | 0 | 0 | 0 | 0 | 0 |
| REST | POST /api/vacct/issue | 13 | 3 | 3 | 2 | 4 | 0 | 1 |
| REST | GET /api/vacct/search | 3 | 2 | 1 | 0 | 0 | 0 | 0 |
| REST | POST /api/vacct/{acctNo}/close | 5 | 3 | 1 | 0 | 1 | 1 | 0 |
