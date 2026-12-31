package com.testmanager.analyzer.config;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.boot.context.properties.ConfigurationProperties;

import lombok.Getter;
import lombok.Setter;

/** analyzer.* settings (design 10.1). */
@Getter
@Setter
@ConfigurationProperties(prefix = "analyzer")
public class AnalyzerProperties {

    /** Clones and checkouts are made under {workspaceDir}/runs/{runId}. */
    /** Recorded on every RUN (TB_ANALYSIS_RUN.TOOL_VERSION) for reproducibility (design 1.3). */
    private String toolVersion = "test-manager/dev";
    private String workspaceDir = "/data/tm-analyzer/work";
    private String languageLevel = "JAVA_17";
    /** Global default is UTF-8 (system_info_manager Q6); a system's SOURCE_CHARSET (cpms: MS949) overrides it. */
    private String charsetFallback = "UTF-8";
    private Batch batch = new Batch();
    private Source source = new Source();
    private Parse parse = new Parse();
    private Entry entry = new Entry();
    private External external = new External();
    private Target target = new Target();
    private Flow flow = new Flow();
    private Sql sql = new Sql();
    private Issue issue = new Issue();
    private Queue queue = new Queue();
    private Frontend frontend = new Frontend();
    private Ai ai = new Ai();
    private Gpu gpu = new Gpu();
    private Hitl hitl = new Hitl();
    private Testgen testgen = new Testgen();
    private Exec exec = new Exec();
    private ScreenGroup screenGroup = new ScreenGroup();
    private Security security = new Security();
    private Ontology ontology = new Ontology();

    /** Ontology (docs/ontology). */
    @Getter
    @Setter
    public static class Ontology {
        /** Confirming, rejecting and approving. Off until there is a login: X-User is whatever the caller sends (09, 8.1). */
        private boolean decisionsEnabled = false;
        /** The risk table workbook the risks follow; from the folder the server runs in or the one above. Blank: not followed. */
        private String riskSheet = "";
        /** The system whose transactions the workbook rates. */
        private String riskSheetSystem = "newcpms";
    }

    /** Business screen grouping of a frontend RUN (system_info_manager 부록 A, SCREEN_GROUP). */
    @Getter
    @Setter
    public static class ScreenGroup {
        /** Group kind → ID prefix (MENU=SCR, COMMON=COM). */
        private Map<String, String> prefixes = new LinkedHashMap<>(Map.of("MENU", "SCR", "COMMON", "COM"));
        /** Folder names whose screens are development samples (category DEV). */
        private List<String> devPaths = new ArrayList<>(List.of("dev", "sample", "samples", "prototype", "guide", "test", "tests",
                "example", "examples"));
        /** Detail-screen key parameter rules, e.g. {view: "*View", param: "{voKey}"} (screen open URL). */
        private List<Map<String, String>> keyParams = new ArrayList<>();
    }

    /** Server key of the stored secrets (system_info_manager 5.6, Q3). */
    @Getter
    @Setter
    public static class Security {
        /**
         * AES key (Base64, 16/24/32 bytes) for TB_SYS_SECRET and TB_TEST_ENV_SECRET. Empty: a key file is created once
         * under {workspaceDir}/keys/secret.key.
         */
        private String secretKey;
    }

    @Getter
    @Setter
    public static class Batch {
        private int size = 500;
    }

    @Getter
    @Setter
    public static class Source {
        /** LOCAL sources must be under one of these directories. Empty = any directory. */
        private List<String> allowedLocalRoots = new ArrayList<>();
        /**
         * Source explorer of the work-order screen when allowedLocalRoots is empty: true lists the file
         * system roots (default only in the local profile, see SourceBrowserService).
         */
        private Boolean browseAnyDirectory;
        /** Extra directories with dependency JARs for the SymbolSolver. */
        private List<String> libDirs = new ArrayList<>();
        private boolean includeTestSources = false;
        private List<String> excludeDirs = new ArrayList<>(List.of(
                ".git", ".svn", ".idea", ".vscode", "target", "build", "out", "bin", "node_modules", ".gradle", ".mvn"));
        private int retryCount = 3;
        private int retryIntervalSeconds = 10;
        private int svnTimeoutMinutes = 30;
        private String gitUsername;
        private String gitPassword;
        private String svnUsername;
        private String svnPassword;
        private String svnCommand = "svn";
    }

    @Getter
    @Setter
    public static class Parse {
        /** RUN fails when more than this share of Java files cannot be parsed (PARSE-001). */
        private double maxFailureRate = 0.10;
        private int snippetMaxChars = 20000;
    }

    @Getter
    @Setter
    public static class Entry {
        /** Company annotations that mark an entry point (ENTRY_TYPE=CUSTOM). Simple name or FQN. */
        private List<String> customAnnotations = new ArrayList<>();
        /** Interface#method (simple name or FQN) whose implementations are entry points → BATCH, STARTUP, EVENT, MQ or CUSTOM. */
        private Map<String, String> interfaces = new LinkedHashMap<>(Map.of(
                "ApplicationRunner#run", "STARTUP", "CommandLineRunner#run", "STARTUP", "Tasklet#execute", "BATCH"));
        /** Annotation (simple name or FQN) → entry type, beside the standard ones the analyzer knows. */
        private Map<String, String> annotationTypes = new LinkedHashMap<>(Map.of(
                "EventListener", "EVENT", "TransactionalEventListener", "EVENT"));
    }

    @Getter
    @Setter
    public static class External {
        /** Type, or Type#method, whose calls leave the system → HTTP, MQ_SEND, MAIL or EXT_IF. */
        private Map<String, String> calls = new LinkedHashMap<>(Map.of("JavaMailSender#send", "MAIL", "MailSender#send", "MAIL", "JavaMailSenderImpl#send", "MAIL"));
    }

    /** Test targets without a screen (TB_TEST_TARGET). Read when the target list is built, not during the analysis. */
    @Getter
    @Setter
    public static class Target {
        /** A method called from at least this many other classes is a common function. */
        private int commonMinCallers = 3;
        /** Spring profiles of the environment under test; empty = not known. */
        private List<String> activeProfiles = new ArrayList<>();
        /** Method of a job class that returns the name the job is registered under. */
        private String batchNameMethod = "";
        /** SELECT of the registered jobs on the target DB: ID, display name, execution name, use (Y/N). */
        private String batchRegistrySql = "";
        /** Request that runs a batch by hand: "METHOD url" with {registryId}, {execName} and TC inputs such as {jobDate}. */
        private String batchRequest = "";
        /** "path=value" of the response when the batch did its work; empty = the HTTP status decides. */
        private String batchSuccess = "";
        /** Path of the batch's own message in the response. */
        private String batchMessage = "";
        /** Folder of the built target (pom.xml, target/classes) for JUnit tests; empty = the analyzed source folder. */
        private String unitProjectDir = "";
        /** Class path entries (jar, folder, folder/*) for JUnit tests; empty = asked from Maven. */
        private List<String> unitClasspath = new ArrayList<>();
        /** URL patterns (Ant style) of endpoints other systems call. */
        private List<String> externalApiPaths = new ArrayList<>();
        /** "path=value" of a JSON response when an API did its work; empty = the HTTP status decides. */
        private String apiSuccess = "";
        /** Tables every batch writes besides its own ones (run history, send log). */
        private List<String> batchSideTables = new ArrayList<>();
        /** "METHOD url => text": the text must be in the response, or the server under test is not the intended one. */
        private String environmentCheck = "";
        /** Schemas no test may run on. */
        private List<String> blockedSchemas = new ArrayList<>();
        /** Mail of the environment under test: OFF, MOCK (goes to the mock mail server) or UNKNOWN. */
        private String mailMode = "UNKNOWN";
        /** Column name globs whose values are hidden in comparisons and evidence. */
        private List<String> maskColumns = new ArrayList<>(List.of("*EMAIL*", "*PHONE*", "*TELNO*", "*USER_NM*", "*USER_NAME*", "*EMP_NM*", "*EMP_NO*", "*USER_CD*"));
        /** A table with more rows is compared by its row count only. */
        private int diffMaxRows = 20000;
    }

    @Getter
    @Setter
    public static class Flow {
        private int maxDepth = 15;
        private int maxStepsPerFlow = 300;
        /** Glob patterns on the callee METHOD_KEY (pkg.Class#method(..)) excluded from flows. */
        private List<String> excludePatterns = new ArrayList<>(List.of(
                "org.slf4j.*", "java.*", "javax.*", "jakarta.*", "lombok.*", "*Logger#*", "*Utils#*", "*Util#*"));
    }

    @Getter
    @Setter
    public static class Sql {
        private List<String> mapperPatterns = new ArrayList<>(List.of("**/mapper/**/*.xml", "**/*Mapper.xml"));
        private int includeMaxDepth = 10;
    }

    @Getter
    @Setter
    public static class Issue {
        private int maxPerCode = 500;
    }

    @Getter
    @Setter
    public static class Queue {
        private int capacity = 20;
    }

    /** analyzer.frontend.* (frontend_screen_analyzer_design 부록 B). */
    @Getter
    @Setter
    public static class Frontend {
        private boolean enabled = true;
        private List<String> adapters = new ArrayList<>(List.of("JSP", "REACT"));
        /** Glob patterns (relative to the view root or source root) of shared screens. */
        private List<String> commonPaths = new ArrayList<>();
        /** A screen reached from at least this many menus is marked COMMON_YN=Y. */
        private int commonScreenMinMenus = 3;
        /** Shared controller simple name → feature label shown in TB_FE_MENU.COMMON_FEATURES (system rule). */
        private Map<String, String> commonControllers = new LinkedHashMap<>();
        /** Context paths removed from URLs (besides the ones read from JSP expressions). */
        private List<String> contextPaths = new ArrayList<>();
        private Closure closure = new Closure();
        private Program program = new Program();
        private Menu menu = new Menu();
        private Jsp jsp = new Jsp();
        private React react = new React();
        private RuntimeCapture runtime = new RuntimeCapture();
    }

    @Getter
    @Setter
    public static class Closure {
        private int maxDepth = 4;
        /** Expand screens of another menu reached by navigation (default: record LINK_MENU only). */
        private boolean expandLinkMenu = false;
    }

    @Getter
    @Setter
    public static class Program {
        /** REACHED: methods the menu actually reaches. CONTROLLER_ALL: every method of the controller. */
        private String scope = "REACHED";
        /** MERGE: mappers of nested services belong to the top service row. SPLIT: own rows. */
        private String nestedService = "MERGE";
    }

    @Getter
    @Setter
    public static class Menu {
        /** FILE | DB | STATIC | NONE (NONE: the system has no menus, system menu source) */
        private String source = "FILE";
        /** SCR numbering order: SOURCE / TREE / TYPE_TREE / MENU_ID (system menu source ORDER_RULE). */
        private String orderRule = "TREE";
        /** Menu type code → name, in display order (system menu source MENU_TYPE_LABELS). */
        private List<MenuTypeLabel> menuTypeLabels = new ArrayList<>();
        /** CSV path, absolute or relative to the source root. Uploaded files ({workspace}/menus/{project}.csv) win. */
        private String file = "menu.csv";
        /** Read-only JDBC connection to the target system (source=DB). */
        private String jdbcUrl;
        private String username;
        private String password;
        /** SELECT returning MENU_ID, PARENT_MENU_ID, MENU_NAME, ENTRY_URL, SORT_ORDER, USE_YN (aliases). */
        private String query;
        /** Source-tree menu definition (source=STATIC), e.g. src/menus.json. */
        private String staticFile;
        /** Only menus with an entry URL become rows. */
        private boolean leafOnly = true;
    }

    @Getter
    @Setter
    public static class MenuTypeLabel {
        private String code;
        private String name;

        public MenuTypeLabel() {
        }

        public MenuTypeLabel(String code, String name) {
            this.code = code;
            this.name = name;
        }
    }

    @Getter
    @Setter
    public static class Jsp {
        private String webappRoot = "src/main/webapp";
        private String viewPrefix = "/WEB-INF/jsp/";
        private String viewSuffix = ".jsp";
        private String urlSuffix = ".do";
        private List<String> contextPathExprs = new ArrayList<>(List.of("${pageContext.request.contextPath}", "${ctx}"));
        private List<String> libraryExcludes = new ArrayList<>(List.of("**/*.min.js", "**/lib/**", "**/jquery*"));
        private List<String> layoutPatterns = new ArrayList<>(List.of("**/layout/**", "**/tiles/**", "**/*header*",
                "**/*footer*", "**/*leftmenu*", "**/*topmenu*"));
        private Map<String, List<String>> typeSuffix = new LinkedHashMap<>(Map.of(
                "L", List.of("List", "AllList"), "R", List.of("Regist", "Form", "Edit", "Write"),
                "V", List.of("View", "Detail"), "P", List.of("Popup", "Pop")));
        private List<WrapperRule> ajaxWrappers = new ArrayList<>();
        /** Depth of the handler → call-site search in the JS function graph (design 5.5). */
        private int callChainMaxDepth = 5;
        /** View names built at run time by a base-controller helper such as viewMapper(GenericCode.LIST). */
        private List<ViewConvention> viewConventions = new ArrayList<>();
    }

    /**
     * Naming rule of a base-controller view helper (e.g. eGov GenericController.viewMapper). A Controller
     * return "method(ARG)" of a class extending baseClass becomes views[ARG] with the placeholders
     * {classPath} (class-level @RequestMapping without a trailing "/*"), {voName} (first type argument of the
     * base class, trailing "VO" removed), {arg} (string argument) and every vars entry; ctorArgs overrides a
     * var with the literal at that index of the subclass constructor's super(...) call when it is not blank.
     */
    @Getter
    @Setter
    public static class ViewConvention {
        private String baseClass;
        private String method;
        private Map<String, String> vars = new LinkedHashMap<>();
        private Map<String, Integer> ctorArgs = new LinkedHashMap<>();
        /** constant simple name (LIST) or "*" for a string argument → view template */
        private Map<String, String> views = new LinkedHashMap<>();
    }

    /** Company Ajax / popup wrapper (design 5.5 공통 래퍼 규칙). */
    @Getter
    @Setter
    public static class WrapperRule {
        private String name;
        private Integer urlArg;
        private Integer dataArg;
        private String urlProp;
        private String dataProp;
        private String method;
        /** DATA (default) / SCREEN / FILE */
        private String purpose = "DATA";
        /** POPUP / NAVIGATE / MODAL for SCREEN wrappers */
        private String relType;
    }

    @Getter
    @Setter
    public static class React {
        /** NODE | GRAAL | AUTO. GRAAL needs the GraalJS polyglot runtime on the classpath (PoC, design 6.2). */
        private String runner = "AUTO";
        private String nodePath = "node";
        /** typescript.js (or its package dir). Default: the target project node_modules/typescript. */
        private String typescriptPath;
        private int timeoutSeconds = 600;
        private Map<String, String> uiComponents = new LinkedHashMap<>(Map.of("TextField", "INPUT", "Button", "BUTTON"));
    }

    @Getter
    @Setter
    public static class RuntimeCapture {
        private int settleMs = 1500;
        private List<String> maskHeaders = new ArrayList<>(List.of("cookie", "authorization"));
    }

    /** analyzer.ai.* (step2_code_analysis_agent_design_plan 15장). */
    @Getter
    @Setter
    public static class Ai {
        /** AI 비활성 모드가 기본값이다(12.3). */
        private boolean enabled = false;
        /** ollama | openai (vLLM 등 OpenAI 호환 서버) */
        private String engine = "ollama";
        private String baseUrl = "http://localhost:11434";
        /** base-url 호스트 허용 목록(16장). 비어 있으면 검사하지 않는다. */
        private List<String> allowedHosts = new ArrayList<>(List.of("localhost", "127.0.0.1"));
        private Map<String, Profile> profiles = defaultProfiles();
        private String pass1Profile = "fast";
        private String pass2Profile = "quality";
        private String promptVersion = "p2-20261208-1";
        private int pass1MaxTokens = 512;
        private int pass2MaxTokens = 2048;
        private long seed = 42;
        private Timeout timeout = new Timeout();
        private Retry retry = new Retry();
        private int schemaRetry = 2;
        private int circuitOpenAfter = 5;
        private double maxFailureRate = 0.5;
        private int maxFlowsPerRun = 2000;
        private int pass2ChunkSteps = 80;
        private int mermaidMaxDepth = 4;
        private int mermaidMaxSteps = 150;
        private Cache cache = new Cache();
        private boolean storeMaskedBody = false;
        /** External AI (Anthropic Claude) used by test generation when analyzer.testgen.ai-provider=CLAUDE. */
        private Claude claude = new Claude();

        /**
         * This configuration with the engine switched to Claude: every profile name resolves to the Claude
         * model, so cache keys and call logs carry the model that really answered. Retry, cache and
         * failure-rate settings are kept.
         */
        public Ai forClaude() {
            Ai c = new Ai();
            c.enabled = enabled;
            c.engine = "claude";
            c.baseUrl = claude.getBaseUrl();
            c.allowedHosts = new ArrayList<>();
            Map<String, Profile> ps = new LinkedHashMap<>();
            for (String name : profiles.keySet()) {
                ps.put(name, new Profile(claude.getModel(), 1_000_000, 1));
            }
            c.profiles = ps;
            c.pass1Profile = pass1Profile;
            c.pass2Profile = pass2Profile;
            c.promptVersion = promptVersion;
            c.pass1MaxTokens = pass1MaxTokens;
            c.pass2MaxTokens = pass2MaxTokens;
            c.seed = seed;
            c.timeout = timeout;
            c.retry = retry;
            c.schemaRetry = schemaRetry;
            c.circuitOpenAfter = circuitOpenAfter;
            c.maxFailureRate = maxFailureRate;
            c.maxFlowsPerRun = maxFlowsPerRun;
            c.pass2ChunkSteps = pass2ChunkSteps;
            c.mermaidMaxDepth = mermaidMaxDepth;
            c.mermaidMaxSteps = mermaidMaxSteps;
            c.cache = cache;
            c.storeMaskedBody = storeMaskedBody;
            c.claude = claude;
            return c;
        }

        public Profile profile(String name) {
            Profile p = profiles.get(name);
            if (p == null) {
                throw new IllegalArgumentException("unknown analyzer.ai profile " + name);
            }
            return p;
        }

        private static Map<String, Profile> defaultProfiles() {
            Map<String, Profile> m = new LinkedHashMap<>();
            m.put("fast", new Profile("qwen2.5-coder:7b-instruct", 16384, 2));
            m.put("quality", new Profile("qwen2.5-coder:32b-instruct", 32768, 1));
            return m;
        }
    }

    @Getter
    @Setter
    public static class Profile {
        private String model;
        private int numCtx = 16384;
        private int concurrency = 1;

        public Profile() {
        }

        public Profile(String model, int numCtx, int concurrency) {
            this.model = model;
            this.numCtx = numCtx;
            this.concurrency = concurrency;
        }
    }

    /** analyzer.ai.claude.* — Anthropic Messages API. */
    @Getter
    @Setter
    public static class Claude {
        /** Empty: the SDK reads ANTHROPIC_API_KEY or the `ant auth login` profile. */
        private String apiKey;
        /** Empty: https://api.anthropic.com */
        private String baseUrl;
        private String model = "claude-opus-5-5";
        /** low | medium | high */
        private String effort = "medium";
        /** Output cap of one call; thinking counts against it, so it stays well above the pass token limits. */
        private int maxTokens = 16000;
        private int timeoutSeconds = 300;
    }

    @Getter
    @Setter
    public static class Timeout {
        private int connectSeconds = 5;
        private int pass1Seconds = 120;
        private int pass2Seconds = 300;
    }

    @Getter
    @Setter
    public static class Retry {
        /** AI-001: 연결 실패·시간 초과·5xx 재시도 횟수(첫 시도 포함). */
        private int maxAttempts = 3;
        /** 지수 백오프 시작 간격: 2초, 4초, 8초 … */
        private long initialBackoffMillis = 2000;
    }

    @Getter
    @Setter
    public static class Cache {
        private boolean enabled = true;
        private int ttlDays = 180;
    }

    /** analyzer.gpu.* (12.4). */
    @Getter
    @Setter
    public static class Gpu {
        /** 단일 노드 운영에서 sLLM 추론과 Playwright 실행을 상호 배타로 둔다. */
        private boolean exclusive = false;
    }

    /** 3단계 사용자 보정 루프 (step3_human_loop_design_plan 12.2). */
    @Getter
    @Setter
    public static class Hitl {
        private int lockTtlMinutes = 10;
        private int autosaveSeconds = 60;
        private int renderDebounceMs = 300;
        private int mermaidMaxDepth = 4;
        private int mermaidMaxSteps = 150;
        private boolean conflictMustResolve = true;
        private boolean requireReasonOnRuleOverride = true;
        private int maxSteps = 2000;
        private int maxPhases = 30;
    }

    /** 4단계 테스트 생성 (step4_gen_agent_design_plan 16.2). */
    @Getter
    @Setter
    public static class Testgen {
        private boolean enabled = true;
        /** AI of test generation: LOCAL (analyzer.ai engine — LM Studio, Ollama, vLLM) or CLAUDE (external). */
        private String aiProvider = "LOCAL";
        private String promptVersion = "p4-20261225-1";
        private String caseProfile = "quality";
        private String dataProfile = "fast";
        private String sqlProfile = "quality";
        private int caseMaxTokens = 2048;
        private int dataMaxTokens = 1024;
        private int sqlMaxTokens = 1024;
        private int timeoutSeconds = 300;
        private int maxCasesPerScenario = 8;
        private int maxFlowsPerRun = 500;
        private int maxConcurrentRuns = 1;
        private boolean ruleFallback = true;
        /**
         * Tables verified only as side effects (regex, case-insensitive): common attachment, approval, log ... A mismatch
         * there is WARN, not FAIL. Empty: VerifyScope.DEFAULT_SIDE.
         */
        private List<String> sideTablePatterns = new ArrayList<>();
        /** Case cap multiplier by scenario risk (H / M / L) applied to maxCasesPerScenario (or the run's maxCases). */
        private double riskCaseFactorHigh = 1.5;
        private double riskCaseFactorLow = 0.75;
        /** Confirming a scenario needs an approved review by someone other than the review requester. */
        private boolean requireReview = false;
        private List<String> auditColumns = new ArrayList<>(List.of("REG_*", "*_REG_DT", "*_REG_ID", "FRST_REGIST_*",
                "LAST_UPDT_*", "*_MOD_*", "MOD_*", "UPD_*", "*_UPD_*"));
        private Pii pii = new Pii();
        private Roles defaultRoles = new Roles();
        private TargetDb targetDb = new TargetDb();
        private VerifySql verifySql = new VerifySql();

        public boolean usesClaude() {
            return "CLAUDE".equalsIgnoreCase(aiProvider);
        }
    }

    @Getter
    @Setter
    public static class Pii {
        private List<String> accountPatterns = new ArrayList<>();
    }

    @Getter
    @Setter
    public static class Roles {
        private String dev;
        private String tester;
        private String reviewer;
    }

    @Getter
    @Setter
    public static class TargetDb {
        private boolean enabled = false;
        private String url;
        private String username;
        private String password;
        /** Work-order screen SQL runner (read-only SELECT): statement timeout and row cap. */
        private int queryTimeoutSeconds = 30;
        private int maxRows = 500;
    }

    @Getter
    @Setter
    public static class VerifySql {
        private int maxRows = 100;
    }
    /** Step 5 test execution (step5_autotest_design_plan 16). */
    @Getter
    @Setter
    public static class Exec {
        private boolean enabled = true;
        private int workers = 2;
        private int maxTcsPerRun = 500;
        private boolean allowTrialOnDraft = true;
        private int httpTimeoutSeconds = 30;
        private int verifyRetry = 3;
        private int verifyIntervalMs = 1000;
        /** AUTO: INSERT verify queries are judged on the rows new since the baseline; NONE: never. */
        private String baseline = "AUTO";
        private String evidenceDir = "";
        private int evidenceRows = 20;
        private int maxUploadMb = 20;
        private int userWaitMinutes = 120;
        private int responseBodyMaxKb = 64;
        private boolean verifierMustDiffer = true;
        /** LLM roles: request planning, failure analysis, verdict suggestions (a person confirms). */
        private String aiProfile = "fast";
        private int aiMaxTokens = 1536;
        private int aiTimeoutSeconds = 180;
        /** AUTO mode, VERIFY_UI without a browser: confirm a clear rule verdict instead of waiting for a person. */
        private boolean uiRuleAutoConfirm = true;
        private Playwright playwright = new Playwright();
        private Unit unit = new Unit();
    }

    /** Common functions run as JUnit tests in a process of their own. */
    @Getter
    @Setter
    public static class Unit {
        /** JDK the tests run with; empty = the one this server runs with. It must read the target's class version. */
        private String javaHome = "";
        /** Maven that lists the target's libraries; empty = the target's own mvnw, this project's mvnw, or mvn on the PATH. */
        private String mavenCommand = "";
        private int timeoutSeconds = 90;
        private int maxHeapMb = 512;
    }

    /** Step 5 Phase 4: UI steps of AUTO runs in Chromium through runner/tm-runner.js (step5_autotest_design_plan 12). */
    @Getter
    @Setter
    public static class Playwright {
        /** Off: UI steps of AUTO runs are replaced by HTTP calls (the previous behaviour). */
        private boolean enabled = true;
        /** Folder holding tm-runner.js and node_modules; empty = {working dir}/runner or ../runner. */
        private String runnerDir = "";
        private String nodeCommand = "node";
        private boolean headless = true;
        /** One UI command (navigation, click + response) at most this long. */
        private int stepTimeoutSeconds = 20;
        /** Whole TC in the browser at most this long; then the runner is stopped and the step is BLOCK. */
        private int tcTimeoutSeconds = 300;
        /** PLAYWRIGHT_BROWSERS_PATH for a Chromium brought in offline; empty = Playwright default. */
        private String browsersPath = "";
    }
}
