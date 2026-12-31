package com.testmanager.analyzer.system.rule;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Korean help of each {@link RuleCatalog} key for the rule writing guide of the system screen (분석 규칙 › 작성 가이드):
 * what the rule does, when to change it and the value format. Kept apart from the catalog so the catalog stays a
 * compact table.
 */
final class RuleHelp {

    private static final Map<String, String> HELP = new LinkedHashMap<>();

    static {
        // SOURCE
        put("source.exclude-dirs", "분석에서 뺄 폴더 이름입니다 (경로가 아니라 폴더 이름으로 비교하며 대소문자를 구분). 전역 기본(.git, target, build, bin, node_modules …)에 더해집니다. "
                + "배포 복사본·로컬 실행 환경(localenv, deploy)처럼 같은 소스가 한 번 더 들어 있는 폴더를 넣으세요. 넣지 않으면 같은 클래스·화면이 중복 분석됩니다.");
        put("source.lib-dirs", "JavaParser가 외부 라이브러리 타입을 풀 때 읽을 JAR 폴더(서버 기준 경로)입니다. 예: …/WEB-INF/lib. "
                + "비워도 분석은 되지만 라이브러리 클래스로 가는 호출 일부가 '미해석'으로 남습니다.");
        put("source.include-test-sources", "src/test 아래 테스트 코드도 분석할지 정합니다. 보통 false(아니오)로 둡니다.");
        // PARSE
        put("language-level", "Java 문법 수준입니다. 소스가 쓰는 가장 새 문법(var, switch 식, record …)에 맞추세요. 낮게 잡으면 새 문법을 쓴 파일이 파싱 실패합니다. "
                + "기본 정보 탭의 언어 수준이 있으면 그 값이 우선합니다.");
        put("charset-fallback", "파일 문자셋을 자동 판별하지 못했을 때 쓸 문자셋입니다. 분석 결과의 한글(주석·메뉴명)이 깨지면 바꾸세요 (예전 전자정부 소스는 대개 MS949). "
                + "기본 정보 탭의 소스 문자셋이 있으면 그 값이 우선합니다.");
        // ENTRY
        put("entry.custom-annotations", "@Controller·@RestController·@Scheduled 같은 표준 외에, 사내 어노테이션으로 진입점을 표시하는 경우 그 어노테이션 이름입니다 "
                + "(단순 이름 또는 FQN). 붙은 메서드가 진입점(CUSTOM)이 됩니다. 진입점 수가 예상보다 적을 때 확인하세요.");
        put("entry.interfaces", "정해진 인터페이스를 구현한 메서드를 진입점으로 인식합니다. 형식은 인터페이스#메서드 → 유형입니다. 유형: BATCH 배치, STARTUP 서버 시작 시 실행, EVENT 이벤트 처리, "
                + "MQ 메시지 수신, CUSTOM 기타. 기본: ApplicationRunner#run, CommandLineRunner#run, Tasklet#execute. 자체 배치 인터페이스가 있으면 추가하세요. 예: BatchJob#execute → BATCH");
        put("entry.annotation-types", "정해진 어노테이션이 붙은 메서드를 지정한 유형의 진입점으로 인식합니다. 기본: @EventListener, @TransactionalEventListener → EVENT.");
        put("external.calls", "외부 시스템으로 나가는 호출입니다. 형식은 클래스(또는 클래스#메서드) → 방식입니다. 방식: HTTP, MQ_SEND 메시지, MAIL 메일, EXT_IF 기타(전문, 파일 전송). "
                + "RestTemplate, WebClient, KafkaTemplate 같은 표준 클래스와 JavaMailSender는 자동으로 인식합니다. 사내 연계 모듈을 추가하세요.");
        // TARGET
        put("target.common-min-callers", "이 수 이상의 다른 클래스가 호출하는 메서드를 공통 기능으로 봅니다 (기본 3). 재분석 없이 테스트 대상 화면의 '대상 다시 만들기'로 반영합니다.");
        put("target.active-profiles", "테스트 환경에서 켜진 Spring 프로필입니다. @Profile 조건이 맞지 않는 대상을 '실행 조건 안 맞음'으로 표시합니다. 비우면 조건만 보여주고 판단하지 않습니다.");
        put("target.external-api-paths", "외부 시스템이 호출하는 API의 주소입니다(** 사용). 화면에서 부르지 않는 것이 정상이므로 화면 미연결 API가 아니라 대외 인터페이스로 분류합니다. "
                + "'목록 다시 만들기'로 반영합니다.");
        put("target.api-success", "JSON 응답에서 API가 성공했는지 보는 위치와 값입니다. 예: success=true. HTTP 200이어도 값이 다르면 거부로 봅니다. 비우면 HTTP 상태만 봅니다.");
        put("target.unit-project-dir", "공통 기능을 JUnit으로 실행할 때 쓸 폴더입니다. 빌드한 클래스(target/classes)가 있어야 하며 읽기만 합니다. 비우면 분석한 소스 폴더를 씁니다.");
        put("target.unit-classpath", "공통 기능을 JUnit으로 실행할 때 쓸 라이브러리입니다. jar, 폴더, 폴더/* 를 적습니다. JUnit 5와 Mockito가 있어야 합니다. 비우면 pom.xml을 보고 Maven으로 찾습니다.");
        put("target.batch-name-method", "배치 클래스에서 등록 이름을 돌려주는 메서드 이름입니다. 문자열을 바로 return하는 메서드만 읽습니다. 배치 등록 목록과 소스를 맞춰 볼 때 씁니다.");
        put("target.batch-registry-sql", "업무 DB에 등록된 배치 목록을 읽는 SELECT입니다. 열 순서: 배치 ID, 이름, 실행 이름, 사용 여부(Y/N, 생략 가능). 읽기 전용으로만 실행합니다. "
                + "소스에만 있는 배치와 등록만 있는 배치를 찾는 데 씁니다.");
        put("target.batch-request", "배치를 수동으로 실행하는 요청입니다. 형식: 메서드 주소. {registryId}는 배치 ID, {execName}은 실행 이름, {jobDate}처럼 "
                + "그 밖의 이름은 TC 입력값으로 바꿉니다. 비우면 배치 단계는 사람이 실행합니다.");
        put("target.batch-success", "응답에서 배치가 성공했는지 보는 위치와 값입니다. 예: data.success=true. 비우면 HTTP 상태만 봅니다.");
        put("target.batch-message", "응답에서 배치 결과 메시지가 있는 위치입니다. 예: data.message");
        put("target.batch-side-tables", "배치 자신의 테이블이 아니어도 실행할 때마다 바뀌는 테이블입니다(실행 이력, 발송 로그). 비교해서 보여주지만 판정에는 쓰지 않습니다.");
        put("target.environment-check", "배치를 실행하기 전에 보낼 조회 요청과 응답에 있어야 할 문구입니다. 형식: GET 주소 => 문구. "
                + "문구가 없으면 다른 서버나 다른 DB로 보고 실행하지 않습니다. 테스트할 DB에만 있는 데이터를 지정하세요.");
        put("target.blocked-schemas", "이 스키마를 기본 스키마로 쓰는 테스트 환경에서는 배치를 실행하지 않습니다. 보존만 할 스키마를 지정하세요.");
        put("target.mail-mode", "대상 서버의 메일 발송 상태입니다. OFF 발송 안 함, MOCK 모의 메일 서버로 보냄, UNKNOWN 모름(기본). UNKNOWN이면 메일을 보내는 배치를 실행하지 않습니다.");
        put("target.mask-columns", "실행 전후 비교와 증적에서 값을 가릴 열 이름 패턴입니다(* 사용). 기본: *EMAIL*, *PHONE*, *TELNO*, *USER_NM*, *USER_NAME*, *EMP_NM*, *EMP_NO*, *USER_CD*");
        put("target.diff-max-rows", "실행 전후 비교에서 행의 값까지 비교할 최대 행 수입니다 (기본 20000). 넘는 테이블은 건수만 비교합니다.");
        // FLOW
        put("flow.exclude-patterns", "흐름 단계에서 뺄 호출 대상입니다. 형식은 METHOD_KEY(패키지.클래스#메서드) glob입니다. 기본: org.slf4j.*, java.*, javax.*, jakarta.*, "
                + "lombok.*, *Logger#*, *Utils#*, *Util#*. 공통 유틸·로그·세션 헬퍼 호출이 흐름을 어지럽히면 추가하세요. 예: com.tyli.com.utl.*, *SessionUtil#*");
        put("flow.max-depth", "진입점에서 호출을 따라가는 최대 깊이입니다 (기본 15). 흐름이 중간에 끊기면 늘리고, 지나치게 깊으면 줄이세요.");
        put("flow.max-steps-per-flow", "흐름 하나의 최대 단계 수입니다 (기본 300). 넘는 부분은 잘립니다.");
        // SQL
        put("sql.mapper-patterns", "MyBatis Mapper XML 파일 glob(소스 단위 기준)입니다. 기본: **/mapper/**/*.xml, **/*Mapper.xml. "
                + "Mapper 파일 이름·위치 규칙이 다르면 추가하세요 (예: **/sqlmap/**/*_SQL.xml). 흐름에 SQL 단계가 없을 때 확인하세요.");
        // FRONTEND
        put("frontend.adapters", "화면 분석에 쓸 기술입니다: JSP, REACT. 한 가지만 쓰는 시스템은 그것만 지정하면 분석 시간이 줄어듭니다.");
        put("frontend.common-paths", "공통 화면 폴더(뷰 루트 또는 소스 루트 기준 glob)입니다. 여기 있는 화면은 메뉴 화면(SCR)이 아니라 공통 화면(COM)으로 분류됩니다. "
                + "예: cocm/**");
        put("frontend.common-screen-min-menus", "이 수 이상의 메뉴에서 쓰이는 화면을 공통 화면으로 표시합니다 (기본 3).");
        put("frontend.common-controllers", "여러 메뉴가 함께 쓰는 컨트롤러의 클래스 단순 이름 → 기능 이름입니다. 메뉴별 '공통 기능'(첨부파일, 결재 …) 표시에 쓰입니다. "
                + "형식: {\"FileController\": \"첨부파일\"}");
        put("frontend.context-paths", "화면의 URL 앞에서 떼어 낼 컨텍스트 경로입니다. server.servlet.context-path와 JSP 표현식은 자동으로 처리되므로, "
                + "URL이 /cpms/cobz/… 처럼 남아 컨트롤러와 연결되지 않을 때만 지정하세요. 예: /cpms");
        put("frontend.menu-open-param", "흐름 목록에서 메뉴를 눌러 대상 서버의 실제 화면을 열 때, 메뉴 ID를 담아 보낼 요청 파라미터 이름입니다 (주소가 아니라 POST 본문으로 보냅니다). "
                + "메뉴로 들어와야 버튼 권한이 정해지는 시스템(예: cpms의 selectedMenuId)에 지정하세요. 비우면 진입 URL만 엽니다. 분석 결과에는 영향이 없습니다.");
        put("frontend.closure.max-depth", "메뉴 진입 화면에서 링크·팝업을 따라 연결 화면을 찾는 깊이입니다 (기본 4).");
        put("frontend.closure.expand-link-menu", "다른 메뉴의 진입 화면으로 가는 링크를 만나면 거기서 멈출지(아니오, 기본) 그 화면까지 펼칠지(예) 정합니다. "
                + "예로 하면 메뉴마다 화면이 중복으로 늘어납니다.");
        put("frontend.program.scope", "메뉴 프로그램(메뉴가 쓰는 Controller·Service·Mapper) 범위입니다. REACHED: 메뉴 화면에서 실제로 호출되는 메서드만 (기본, 권장). "
                + "CONTROLLER_ALL: 그 컨트롤러의 모든 메서드.");
        put("frontend.program.nested-service", "서비스가 다른 서비스를 부를 때, 안쪽 서비스의 Mapper를 바깥 서비스 행에 합칠지(MERGE, 기본) 따로 행으로 둘지(SPLIT) 정합니다.");
        // JSP
        put("frontend.jsp.webapp-root", "웹 루트 폴더(소스 단위 기준)입니다. WEB-INF 폴더가 자동으로 찾아지면 그쪽이 우선합니다. 기본 src/main/webapp.");
        put("frontend.jsp.view-prefix", "컨트롤러가 돌려준 뷰 이름을 JSP 경로로 바꿀 때 앞에 붙이는 값(ViewResolver prefix)입니다. Spring 설정 XML에서 자동으로 읽고, "
                + "못 읽을 때 이 값을 씁니다. 기본 /WEB-INF/jsp/");
        put("frontend.jsp.view-suffix", "뷰 이름 뒤에 붙이는 값(ViewResolver suffix)입니다. 기본 .jsp");
        put("frontend.jsp.url-suffix", "요청 URL 확장자입니다 (기본 .do). 화면의 링크·Ajax URL을 컨트롤러 매핑과 맞출 때 씁니다. 시스템이 .action, .json 같은 다른 확장자를 쓰면 바꾸세요.");
        put("frontend.jsp.context-path-exprs", "JSP에서 컨텍스트 경로를 나타내는 표현식입니다. 기본: ${pageContext.request.contextPath}, ${ctx}. "
                + "사내 변수(예: ${contextPath}, <%=ctxRoot%>)를 쓰면 추가하세요. 빠지면 URL 앞에 변수 문자열이 남아 연결되지 않습니다.");
        put("frontend.jsp.library-excludes", "분석하지 않을 JS 라이브러리 파일 glob입니다. 기본: **/*.min.js, **/lib/**, **/jquery*. 사내 공통 라이브러리 폴더가 따로 있으면 추가하세요.");
        put("frontend.jsp.layout-patterns", "레이아웃(헤더·푸터·좌측 메뉴) 파일 glob입니다. 업무 화면에서 빠집니다. 기본: **/layout/**, **/tiles/**, **/*header*, **/*footer*, "
                + "**/*leftmenu*, **/*topmenu*. 레이아웃 조각이 업무 화면으로 잡히면 추가하세요.");
        put("frontend.jsp.type-suffix", "파일 이름 끝으로 화면 유형을 정합니다: L 목록, R 등록, V 상세, P 팝업. 기본: L=List, AllList / R=Regist, Form, Edit, Write / "
                + "V=View, Detail / P=Popup, Pop. 대체 방식이라 네 유형을 모두 적어야 합니다. 형식: {\"L\": [\"List\"], \"R\": [\"Regist\"], \"V\": [\"View\"], \"P\": [\"Popup\"]}");
        put("frontend.jsp.ajax-wrappers", "사내 공통 Ajax·팝업 함수입니다. 이 래퍼를 알려 줘야 화면 → 서버 호출이 연결됩니다. 속성: name 함수명, url-arg URL 인자 위치(0부터), "
                + "data-arg 데이터 인자 위치, url-prop·data-prop 옵션 객체로 넘길 때 속성명, method HTTP 메서드, purpose DATA(데이터 호출, 기본)·SCREEN(화면 열기)·FILE(파일), "
                + "rel-type SCREEN일 때 POPUP·NAVIGATE·MODAL. 화면의 서버 호출이 적게 잡히면 가장 먼저 확인하세요.");
        put("frontend.jsp.view-conventions", "컨트롤러가 뷰 이름을 문자열이 아니라 공통 헬퍼(예: GenericController.viewMapper(LIST))로 만드는 경우의 규칙입니다. "
                + "base-class 공통 부모 클래스, method 헬퍼 메서드, vars 변수, ctor-args 생성자 인자 위치, views 상수 → 뷰 템플릿 ('*'는 문자열 인자). "
                + "컨트롤러에서 JSP로 가는 연결이 비어 있으면 확인하세요.");
        put("frontend.jsp.call-chain-max-depth", "JS 이벤트 핸들러에서 Ajax 호출까지 함수 호출을 따라가는 깊이입니다 (기본 5).");
        // REACT
        put("frontend.react.ui-components", "React 컴포넌트 이름 → 화면 요소 유형(INPUT, BUTTON …)입니다. 사내 UI 컴포넌트를 입력칸·버튼으로 인식시키려면 추가하세요. "
                + "형식: {\"TextField\": \"INPUT\"}");
        // SCREEN_GROUP
        put("screen-group.prefixes", "화면 구분 ID 접두어입니다. MENU(메뉴 화면) 기본 SCR, COMMON(공통 화면) 기본 COM → SCR_001, COM_001. "
                + "대체 방식이라 두 값을 모두 적으세요. 형식: {\"MENU\": \"SCR\", \"COMMON\": \"COM\"}");
        put("screen-group.dev-paths", "개발용 샘플 화면 폴더 이름입니다. 여기 화면은 DEV로 분류되어 업무 화면에서 빠집니다. "
                + "기본: dev, sample, samples, prototype, guide, test, tests, example, examples.");
        put("screen-group.key-params", "상세 화면을 열 때의 키 파라미터 규칙입니다 (예약 항목). 현재 분석기는 이 값을 아직 쓰지 않습니다.");
        // MENU (menu source tab)
        put("frontend.menu.source", "메뉴 출처 탭에서 정합니다 (여기서 고칠 수 없음).");
        put("frontend.menu.order-rule", "메뉴 출처 탭의 정렬 규칙에서 정합니다. 화면 구분 번호(SCR_###) 순서를 정합니다.");
        put("frontend.menu.menu-type-labels", "메뉴 출처 탭의 메뉴 유형 이름에서 정합니다.");
        put("frontend.menu.leaf-only", "메뉴 출처 탭의 범위(말단 메뉴만 / 모든 메뉴)에서 정합니다.");
    }

    private RuleHelp() {
    }

    private static void put(String key, String text) {
        HELP.put(key, text);
    }

    static String of(String key) {
        return HELP.get(key);
    }

    static Map<String, String> all() {
        return HELP;
    }
}
