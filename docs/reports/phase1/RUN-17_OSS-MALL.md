# 파싱·해석률 보고서 — RUN 17

| 항목 | 값 |
|---|---|
| 프로젝트 / 브랜치 | OSS-MALL / master |
| 소스 (GIT) | https://github.com/macrozheng/mall.git |
| 커밋/리비전 | dcaa93b3150352e5044708d7211b5bed0af4509f |
| 상태 | COMPLETED |
| 소요 시간 | 48985 ms |
| 도구 버전 | test-manager/0.0.1-SNAPSHOT javaparser/3.28.2 jgit/7.8.1.202611041320-r |

## 1. 소스·파싱

| 지표 | 값 |
|---|---:|
| Java 파일 | 519 |
| 파싱 성공 / 실패 | 519 / 0 |
| 파싱 성공률(%) | 100 |
| 소스 루트 | 7 |
| 의존 JAR (발견 / 로딩) | 0 / 0 |
| MS949 대체 디코딩 파일 | 0 |

## 2. 심볼 해석

| 지표 | 값 |
|---|---:|
| 타입 / 메서드 | 750 / 13521 |
| 진입점 | 247 {BATCH=1, REST=246} |
| 호출 | 15229 |
| **심볼 해석률(%)** — SymbolSolver RESOLVED | 90.8 |
| **유효 해석률(%)** — RESOLVED + INFERRED | 97.6 |
| 호출 해석 상태 | {AMBIGUOUS=36, INFERRED=1033, RESOLVED=13825, UNRESOLVED=335} |
| 호출 종류 | {ACCESSOR=962, EXTERNAL=3938, HTTP=7, INTERNAL=9678, JPA_REPO=16, MAPPER=256, MQ_SEND=1, UNKNOWN=371} |

## 3. SQL (MyBatis)

| 지표 | 값 |
|---|---:|
| 매퍼 XML | 76 |
| SQL 문장 (출처별) | 856 {MYBATIS_XML=856} |
| SQL 유형 | {DELETE=151, INSERT=152, SELECT=235, UPDATE=318} |
| 동적 SQL / ${} 사용 | 547 / 396 |
| include 오류 | 0 |
| 매퍼 메서드 연결 (연결 / 전체, %) | 856 / 856 (100) |

## 4. 흐름

| 지표 | 값 |
|---|---:|
| 흐름 / 단계 | 247 / 2445 |
| 검증 포인트 후보 | 172 |
| CYCLE_CUT / 미해석·모호 단계 / 잘린 흐름 | 2 / 32 / 0 |

## 5. 이슈 (단계별 전체 건수)

| 단계 | 코드별 건수 |
|---|---|
| SOURCE_READY | {} |
| PARSED | {PARSE-002=335, PARSE-003=36} |
| SQL_ANALYZED | {} |
| FLOW_BUILT | {} |

저장된 이슈 표본 (코드당 최대 500건 저장):

| 단계 | 심각도 | 코드 | 저장 건수 | 예시 메시지 |
|---|---|---|---:|---|
| PARSED | WARN | PARSE-002 | 335 | Action(): receiver type unknown: UnsolvedSymbolException Unsolved symbol in BucketPolicyConfigDto.Statement.builder().Effect("Allow").Principal("*").Action("s3:GetObject") : BucketPolicyConfigDto.Statement.builder().Effect("Allow").Principal("*") |
| PARSED | WARN | PARSE-003 | 36 | generateToken(): overloaded: 2 candidates |

## 6. 미해석·모호 호출 상위 원인

| 상태 | 수신 타입 | 원인 | 건수 |
|---|---|---|---:|
| UNRESOLVED | `(unknown)` | receiver type unknown | 333 |
| AMBIGUOUS | `com.macro.mall.common.api.CommonPage` | overloaded | 32 |
| AMBIGUOUS | `com.macro.mall.security.util.JwtTokenUtil` | overloaded | 4 |
| UNRESOLVED | `com.macro.mall.validator.FlagValidator` | method not found in com.macro.mall.validator.FlagValidator | 1 |
| UNRESOLVED | `com.macro.mall.demo.validator.FlagValidator` | method not found in com.macro.mall.demo.validator.FlagValidator | 1 |

## 7. 흐름 목록 (최대 100)

| 유형 | 진입 | 단계 | 깊이 | DB | I/F | 검증 | 순환 | 미해석 |
|---|---|---:|---:|---:|---:|---:|---:|---:|
| BATCH | cron=0 0/10 * ? * ? | 24 | 4 | 6 | 0 | 2 | 0 | 0 |
| REST | POST /admin/delete/{id} | 14 | 4 | 2 | 0 | 1 | 0 | 0 |
| REST | GET /admin/info | 19 | 3 | 1 | 0 | 0 | 0 | 0 |
| REST | GET /admin/list | 14 | 3 | 1 | 0 | 0 | 0 | 1 |
| REST | POST /admin/login | 41 | 5 | 3 | 0 | 1 | 0 | 0 |
| REST | POST /admin/logout | 14 | 4 | 1 | 0 | 0 | 0 | 0 |
| REST | GET /admin/refreshToken | 4 | 1 | 0 | 0 | 0 | 0 | 0 |
| REST | POST /admin/register | 11 | 3 | 2 | 0 | 1 | 0 | 0 |
| REST | POST /admin/role/update | 14 | 3 | 1 | 0 | 1 | 0 | 0 |
| REST | GET /admin/role/{adminId} | 4 | 2 | 0 | 0 | 0 | 0 | 0 |
| REST | POST /admin/update/{id} | 12 | 4 | 3 | 0 | 1 | 0 | 0 |
| REST | POST /admin/updatePassword | 19 | 4 | 3 | 0 | 1 | 0 | 0 |
| REST | POST /admin/updateStatus/{id} | 12 | 4 | 3 | 0 | 1 | 0 | 0 |
| REST | GET /admin/{id} | 4 | 2 | 1 | 0 | 0 | 0 | 0 |
| REST | POST /alipay/notify | 17 | 5 | 2 | 0 | 1 | 0 | 0 |
| REST | GET /alipay/pay | 13 | 4 | 1 | 0 | 0 | 0 | 0 |
| REST | GET /alipay/query | 18 | 5 | 2 | 0 | 1 | 0 | 0 |
| REST | GET /alipay/webPay | 13 | 4 | 1 | 0 | 0 | 0 | 0 |
| REST | POST /aliyun/oss/callback | 3 | 1 | 0 | 0 | 0 | 0 | 0 |
| REST | GET /aliyun/oss/policy | 3 | 1 | 0 | 0 | 0 | 0 | 0 |
| REST | POST /brand/create | 6 | 2 | 1 | 0 | 1 | 0 | 0 |
| REST | POST /brand/create | 5 | 2 | 1 | 0 | 1 | 0 | 0 |
| REST | POST /brand/delete/batch | 10 | 3 | 1 | 0 | 1 | 0 | 0 |
| REST | GET /brand/delete/{id} | 6 | 2 | 1 | 0 | 1 | 0 | 0 |
| REST | GET /brand/delete/{id} | 5 | 2 | 1 | 0 | 1 | 0 | 0 |
| REST | GET /brand/detail/{brandId} | 4 | 2 | 1 | 0 | 0 | 0 | 0 |
| REST | GET /brand/list | 11 | 3 | 1 | 0 | 0 | 0 | 1 |
| REST | GET /brand/list | 5 | 2 | 1 | 0 | 0 | 0 | 1 |
| REST | GET /brand/listAll | 4 | 2 | 1 | 0 | 0 | 0 | 0 |
| REST | GET /brand/listAll | 4 | 2 | 1 | 0 | 0 | 0 | 0 |
| REST | GET /brand/productList | 13 | 3 | 1 | 0 | 0 | 0 | 1 |
| REST | GET /brand/recommendList | 4 | 2 | 0 | 0 | 0 | 0 | 0 |
| REST | POST /brand/update/factoryStatus | 10 | 3 | 1 | 0 | 1 | 0 | 0 |
| REST | POST /brand/update/showStatus | 10 | 3 | 1 | 0 | 1 | 0 | 0 |
| REST | POST /brand/update/{id} | 11 | 3 | 2 | 0 | 2 | 0 | 0 |
| REST | POST /brand/update/{id} | 5 | 2 | 1 | 0 | 1 | 0 | 0 |
| REST | GET /brand/{id} | 4 | 2 | 1 | 0 | 0 | 0 | 0 |
| REST | GET /brand/{id} | 4 | 2 | 1 | 0 | 0 | 0 | 0 |
| REST | POST /cart/add | 20 | 4 | 3 | 0 | 2 | 0 | 0 |
| REST | POST /cart/clear | 11 | 3 | 1 | 0 | 1 | 0 | 0 |
| REST | POST /cart/delete | 13 | 3 | 1 | 0 | 1 | 0 | 0 |
| REST | GET /cart/getProduct/{productId} | 4 | 2 | 0 | 0 | 0 | 0 | 0 |
| REST | GET /cart/list | 11 | 3 | 1 | 0 | 0 | 0 | 0 |
| REST | GET /cart/list/promotion | 34 | 4 | 1 | 0 | 0 | 0 | 0 |
| REST | POST /cart/update/attr | 22 | 5 | 4 | 0 | 3 | 0 | 0 |
| REST | GET /cart/update/quantity | 15 | 3 | 1 | 0 | 1 | 0 | 0 |
| REST | GET /companyAddress/list | 4 | 2 | 1 | 0 | 0 | 0 | 0 |
| REST | POST /coupon/create | 8 | 2 | 1 | 0 | 1 | 0 | 0 |
| REST | POST /coupon/delete/{id} | 18 | 4 | 3 | 0 | 3 | 0 | 0 |
| REST | GET /coupon/list | 11 | 3 | 1 | 0 | 0 | 0 | 1 |
| REST | POST /coupon/update/{id} | 20 | 4 | 3 | 0 | 3 | 0 | 0 |
| REST | GET /coupon/{id} | 4 | 2 | 0 | 0 | 0 | 0 | 0 |
| REST | GET /couponHistory/list | 13 | 3 | 1 | 0 | 0 | 0 | 1 |
| REST | POST /esProduct/create/{id} | 6 | 2 | 0 | 0 | 0 | 0 | 0 |
| REST | POST /esProduct/delete/batch | 3 | 1 | 0 | 0 | 0 | 0 | 0 |
| REST | GET /esProduct/delete/{id} | 3 | 1 | 0 | 0 | 0 | 0 | 0 |
| REST | POST /esProduct/importAll | 4 | 2 | 0 | 0 | 0 | 0 | 0 |
| REST | GET /esProduct/recommend/{id} | 5 | 2 | 0 | 0 | 0 | 0 | 1 |
| REST | GET /esProduct/search | 4 | 1 | 0 | 0 | 0 | 0 | 1 |
| REST | GET /esProduct/search/relate | 4 | 2 | 0 | 0 | 0 | 0 | 0 |
| REST | GET /esProduct/search/simple | 5 | 2 | 0 | 0 | 0 | 0 | 1 |
| REST | POST /flash/create | 6 | 2 | 1 | 0 | 1 | 0 | 0 |
| REST | POST /flash/delete/{id} | 6 | 2 | 1 | 0 | 1 | 0 | 0 |
| REST | GET /flash/list | 9 | 3 | 1 | 0 | 0 | 0 | 1 |
| REST | POST /flash/update/status/{id} | 6 | 2 | 1 | 0 | 1 | 0 | 0 |
| REST | POST /flash/update/{id} | 6 | 2 | 1 | 0 | 1 | 0 | 0 |
| REST | GET /flash/{id} | 4 | 2 | 1 | 0 | 0 | 0 | 0 |
| REST | POST /flashProductRelation/create | 6 | 2 | 1 | 0 | 1 | 0 | 0 |
| REST | POST /flashProductRelation/delete/{id} | 6 | 2 | 1 | 0 | 1 | 0 | 0 |
| REST | GET /flashProductRelation/list | 5 | 2 | 0 | 0 | 0 | 0 | 1 |
| REST | POST /flashProductRelation/update/{id} | 6 | 2 | 1 | 0 | 1 | 0 | 0 |
| REST | GET /flashProductRelation/{id} | 4 | 2 | 1 | 0 | 0 | 0 | 0 |
| REST | POST /flashSession/create | 6 | 2 | 1 | 0 | 1 | 0 | 0 |
| REST | POST /flashSession/delete/{id} | 6 | 2 | 1 | 0 | 1 | 0 | 0 |
| REST | GET /flashSession/list | 4 | 2 | 1 | 0 | 0 | 0 | 0 |
| REST | GET /flashSession/selectList | 16 | 4 | 2 | 0 | 0 | 0 | 0 |
| REST | POST /flashSession/update/status/{id} | 6 | 2 | 1 | 0 | 1 | 0 | 0 |
| REST | POST /flashSession/update/{id} | 6 | 2 | 1 | 0 | 1 | 0 | 0 |
| REST | GET /flashSession/{id} | 4 | 2 | 1 | 0 | 0 | 0 | 0 |
| REST | POST /home/advertise/create | 6 | 2 | 1 | 0 | 1 | 0 | 0 |
| REST | POST /home/advertise/delete | 10 | 3 | 1 | 0 | 1 | 0 | 0 |
| REST | GET /home/advertise/list | 13 | 3 | 1 | 0 | 0 | 0 | 1 |
| REST | POST /home/advertise/update/status/{id} | 6 | 2 | 1 | 0 | 1 | 0 | 0 |
| REST | POST /home/advertise/update/{id} | 6 | 2 | 1 | 0 | 1 | 0 | 0 |
| REST | GET /home/advertise/{id} | 4 | 2 | 1 | 0 | 0 | 0 | 0 |
| REST | POST /home/brand/create | 6 | 2 | 1 | 0 | 1 | 0 | 0 |
| REST | POST /home/brand/delete | 10 | 3 | 1 | 0 | 1 | 0 | 0 |
| REST | GET /home/brand/list | 11 | 3 | 1 | 0 | 0 | 0 | 1 |
| REST | POST /home/brand/update/recommendStatus | 10 | 3 | 1 | 0 | 1 | 0 | 0 |
| REST | POST /home/brand/update/sort/{id} | 6 | 2 | 1 | 0 | 1 | 0 | 0 |
| REST | GET /home/content | 46 | 6 | 4 | 0 | 0 | 0 | 0 |
| REST | GET /home/hotProductList | 4 | 2 | 0 | 0 | 0 | 0 | 0 |
| REST | POST /home/newProduct/create | 6 | 2 | 1 | 0 | 1 | 0 | 0 |
| REST | POST /home/newProduct/delete | 10 | 3 | 1 | 0 | 1 | 0 | 0 |
| REST | GET /home/newProduct/list | 11 | 3 | 1 | 0 | 0 | 0 | 1 |
| REST | POST /home/newProduct/update/recommendStatus | 10 | 3 | 1 | 0 | 1 | 0 | 0 |
| REST | POST /home/newProduct/update/sort/{id} | 6 | 2 | 1 | 0 | 1 | 0 | 0 |
| REST | GET /home/newProductList | 4 | 2 | 0 | 0 | 0 | 0 | 0 |
| REST | GET /home/productCateList/{parentId} | 10 | 3 | 1 | 0 | 0 | 0 | 0 |
| REST | POST /home/recommendProduct/create | 6 | 2 | 1 | 0 | 1 | 0 | 0 |
