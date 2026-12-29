# Test Manager

테스트 시나리오 · 테스트 케이스 · 테스트 결과 · 결함 · 테스트 데이터를 관리하는 시스템.

| 구분 | 기술 |
|---|---|
| Backend | Spring Boot 4.0 (Java 17+), Maven (Wrapper 포함), MyBatis, Flyway |
| Frontend | HTML5 / CSS / Vanilla JS (빌드 도구 없음) |
| DB | Oracle Database Free (Docker, PDB `FREEPDB1`, 스키마 `TESTMGR`) |
| 개발 환경 | Windows + WSL2 Ubuntu + Docker Desktop |

## 디렉터리 구조

```
TestManager/
├─ backend/                 Spring Boot (Maven)
│  ├─ mvnw, mvnw.cmd        Maven Wrapper (Maven 설치 불필요)
│  └─ src/main/
│     ├─ java/com/testmanager/
│     │  ├─ config/         공통 설정 (CORS 등)
│     │  └─ system/         환경 점검 API (/api/system/ping, /api/system/db)
│     └─ resources/
│        ├─ application.yml            공통 설정
│        ├─ application-local.yml      로컬 개발 (기본 프로파일)
│        ├─ application-prod.yml       운영/폐쇄망
│        ├─ mapper/**/*.xml            MyBatis 매퍼
│        └─ db/migration/V*__*.sql     Flyway 스키마 이력
├─ frontend/                HTML5 화면 (빌드 시 jar의 static/ 으로 복사)
│  ├─ index.html, pages/*.html
│  ├─ css/, js/api.js (API 호출 공통), js/app.js
├─ docker/oracle/setup/     Oracle 최초 생성 시 실행되는 스크립트 (앱 사용자 생성)
├─ scripts/                 개발 보조 스크립트
├─ docker-compose.yml       Oracle 컨테이너 정의
├─ .env.example             환경 변수 템플릿 (.env 로 복사, git 제외)
└─ docs/                    설계 문서
```

## 1. 사전 준비

- Windows: Docker Desktop (WSL2 backend 사용, *Settings → Resources → WSL integration* 에서 Ubuntu 활성화)
- WSL2 Ubuntu 또는 Windows에 **JDK 17 이상** (`java -version`)
- Maven 설치는 필요 없음 (`backend/mvnw` 사용)
- Oracle 이미지 pull: `docker pull container-registry.oracle.com/database/free:latest`

## 2. 환경 변수

```bash
cp .env.example .env     # 값 수정 (비밀번호는 영문/숫자/_ 만 사용)
```

`.env` 는 docker-compose, `scripts/`, Spring Boot(`spring.config.import`)가 함께 읽습니다.
OS 환경 변수가 있으면 그것이 우선합니다.

| 변수 | 설명 |
|---|---|
| `ORACLE_CONTAINER` | 사용할 Oracle 컨테이너 이름 |
| `ORACLE_PORT` | 호스트 포트 (기본 1521) |
| `ORACLE_PWD` | SYS/SYSTEM 비밀번호 (compose로 새로 생성할 때만 사용) |
| `APP_USER` / `APP_USER_PASSWORD` | 애플리케이션 스키마 계정 (FREEPDB1) |
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | (선택) Spring 데이터소스 직접 지정 |

## 3. Oracle DB 준비

**A. 새로 생성 (권장, 새 PC)**

```bash
docker compose up -d
docker compose logs -f oracle   # "DATABASE IS READY TO USE!" 확인 (최초 5~10분)
```

최초 생성 시 `docker/oracle/setup/01_create_app_user.sh` 가 자동 실행되어 `APP_USER` 가 생성됩니다.

**B. 이미 실행 중인 Oracle 컨테이너 사용**

`.env` 의 `ORACLE_CONTAINER` 에 기존 컨테이너 이름(예: `oracle-free`)을 넣고:

```bash
./scripts/db-create-user.sh     # WSL 또는 Git Bash. 재실행해도 안전(idempotent)
```

> 두 방식 모두 호스트 1521 포트를 쓰므로 동시에 띄우려면 `ORACLE_PORT` 와 `DB_URL` 을 바꾸세요.

테이블은 애플리케이션 기동 시 **Flyway** 가 `db/migration` 의 스크립트로 생성/변경합니다
(이력 테이블: `TM_FLYWAY_HISTORY`). 스키마 변경은 항상 새 `V{n}__설명.sql` 파일로 추가하세요.

## 4. 빌드 & 실행

```bash
cd backend
./mvnw spring-boot:run          # WSL / Git Bash   (Windows PowerShell: .\mvnw.cmd spring-boot:run)
```

- 화면: http://localhost:8080/
- 환경 점검 API: http://localhost:8080/api/system/ping, http://localhost:8080/api/system/db
- Health: http://localhost:8080/actuator/health

`local` 프로파일(기본)에서는 `../frontend` 를 직접 서빙하므로 HTML/CSS/JS 수정 후 새로고침만 하면 됩니다.

패키징 / 운영 실행:

```bash
./mvnw clean package            # 테스트 포함, frontend 가 jar 에 포함됨
java -jar target/test-manager.jar --spring.profiles.active=prod
```

`prod` 프로파일은 `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` 를 환경 변수로 받습니다.

### Frontend 를 별도 서버로 띄우는 경우

`scripts/start.ps1 frontend`(또는 `start.sh frontend`)는 포트 5510(`FRONTEND_PORT`)에 정적 서버를 띄웁니다.
페이지가 :8080 이 아닌 포트에서 열리면 `js/api.js` 가 같은 호스트의 :8080 API 를 호출합니다.
5500 은 Oracle EM Express(tnslsnr)가 쓰는 경우가 있어 기본값에서 뺐습니다.
허용 Origin 은 `CORS_ALLOWED_ORIGINS` 로 변경합니다(기본: localhost/127.0.0.1 의 5510, 5500).

## 5. 테스트

```bash
cd backend && ./mvnw test
```

`SystemControllerTest` 같은 Web 계층 테스트는 DB 없이 실행됩니다(매퍼 Mock).
화면에는 Playwright 자동화를 위해 `data-testid` 속성을 붙이는 것을 규칙으로 합니다.

### 합치기 전 자동 검사

```bash
./scripts/check.sh          # 전체 검사 (Windows: scripts\check.ps1)
./scripts/check.sh quick    # DB 없이: 단위 테스트와 정의 검사
./scripts/check.sh db       # 임시 Oracle: Flyway, 온톨로지 적재, 기존 Oracle 시험
./scripts/check.sh live     # 실행 중인 서버의 응답 시간 (조회만)
```

- 마지막 줄이 `결과: 통과`이고 종료 코드가 0이면 통과입니다. 로그는 `logs/check/`에 있습니다.
- `db` 검사는 Docker로 새 Oracle을 만들고 끝나면 지웁니다. `.env`의 DB는 쓰지 않습니다. 여유 메모리가 1.5GB 필요합니다.
- React 분석 시험은 `FE_TYPESCRIPT_PATH`를 지정해야 실행됩니다.
- Oracle 시험(`-Dit.oracle=true`)을 직접 실행하면 `.env`의 DB에 기록하므로 이 스크립트로 실행하세요.

## 6. WSL2 참고

- 프로젝트가 Windows 드라이브(`/mnt/g/TestManager`)에 있으면 WSL에서 빌드 속도가 느릴 수 있습니다.
  잦은 빌드는 Windows 쪽(`mvnw.cmd`)에서 하거나, 저장소를 WSL 홈(`~/work/test_manager`)에 clone 해서 사용하세요.
- 줄바꿈은 `.gitattributes` 로 LF 고정(`*.cmd` 만 CRLF) — 셸 스크립트가 WSL/컨테이너에서 그대로 동작합니다.
