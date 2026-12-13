# 1단계(기반·AST 코어) 산출물

설계서 「JavaParser_통합설계서_gpt」 11장 1단계의 산출물과 완료 조건을 정리한다.
작성일: 2026-12-07

## 산출물

| 산출물 | 위치 | 상태 |
|---|---|---|
| DDL | `backend/src/main/resources/db/migration/V2__analyzer_core.sql`, `V3__widen_tool_version.sql` (Flyway가 기동 시 적용) | 완료 |
| 분석기 Fat JAR | `backend/target/test-manager.jar` (`./mvnw package`, 약 47MB) | 완료 |
| 대표 프로젝트 분석 결과 | Oracle `TESTMGR` 스키마의 RUN 15~17 (아래 표) | 완료 |
| 파싱·해석률 보고서 | 이 폴더의 `RUN-*.md` (`GET /api/v1/runs/{runId}/report.md`로 재생성) | 완료 |

## 대표 프로젝트 분석 결과

| RUN | 대상 | 소스 확보 | Java 파일 | 파싱 성공률 | 호출 | 심볼 해석률 | 유효 해석률 | SQL | 매퍼 연결률 | 흐름 / 단계 | 소요 |
|---|---|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 15 | VACCT 샘플(테스트 픽스처) | LOCAL | 19 | 94.7% (의도된 오류 1건) | 29 | 58.6% | 96.6% | 5 | 100% | 7 / 30 | 0.8초 |
| 16 | Test Manager 자체(의존 JAR 89개) | LOCAL | 74 | 100% | 2,544 | 64.5% | 97.7% | 33 | 100% | 7 / 391 | 4.3초 |
| 17 | 공개 오픈소스 Spring Boot+MyBatis 프로젝트(macrozheng/mall) | GIT(JGit) | 519 | 100% | 15,229 | 90.8% | 97.6% | 856 | 100% | 247 / 2,445 | 49초 |

- **심볼 해석률**은 SymbolSolver가 직접 해석한 비율(RESOLVED)이다. **유효 해석률**은 import·필드 선언·Lombok 규칙에 따른 이름 기반 대체 매칭(INFERRED, 설계서 PARSE-002)을 포함한 비율이다.
- RUN 16은 Lombok 생성 메서드(getter, `@Slf4j`의 `log`)와 타입이 추론되는 람다 파라미터 때문에 SymbolSolver 해석률이 낮다. Lombok 규칙을 보완한 뒤 UNRESOLVED는 135건에서 57건으로 줄었다.
- RUN 17은 의존 JAR 없이 분석한 결과다. 미해석 333건은 대부분 빌더 체인(`X.builder().a().b()`)처럼 수신 타입을 알 수 없는 호출이다.
- 실제 업무 시스템(예: 가상계좌 발급/해지)은 소스와 의존 JAR를 확보한 뒤 같은 방법으로 분석하고, 5단계 파일럿에서 기준값을 확정한다.

## 재현 방법

```bash
cd backend
./mvnw package                      # 단위 테스트 21건 (+ Oracle 통합 테스트: -Dit.oracle=true)
java -jar target/test-manager.jar   # ../.env 의 DB 계정 사용
curl -X POST localhost:8080/api/v1/runs -H 'Content-Type: application/json' \
     -d '{"projectCode":"VACCT","vcsType":"LOCAL","sourcePath":"/path/to/src"}'
curl localhost:8080/api/v1/runs/{runId}            # 상태·통계
curl localhost:8080/api/v1/runs/{runId}/report.md  # 보고서
```

의존 JAR를 함께 분석하려면 대상 프로젝트에서 `mvn dependency:copy-dependencies`를 실행하거나(`target/dependency` 자동 인식), `ANALYZER_LIB_DIRS`에 JAR 디렉터리를 지정한다.
