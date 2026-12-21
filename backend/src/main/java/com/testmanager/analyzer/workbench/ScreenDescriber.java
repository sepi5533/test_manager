package com.testmanager.analyzer.workbench;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Rule-based "기능 설명" of one screen for the screen-open dialog: what the JSP shows and does, read from its
 * source (visible markup, forms, tables, scripts, includes), the controller method that renders it and where
 * Tiles definitions put it. No AI: the text only states what the source shows, and marks name-based guesses.
 */
final class ScreenDescriber {

    /** A controller method that renders the screen (TB_SRC_METHOD.CODE_SNIPPET). */
    record Controller(String className, String methodName, String snippet) {
    }

    /** A Tiles attribute that puts the screen's URL into a layout: definition file, attribute name, count. */
    record TilesUse(String file, String attribute, int count) {
    }

    /**
     * Configuration that shows the screen when a request fails: kind EXCEPTION (exception resolver mapping, trigger =
     * exception class), DEFAULT (the resolver's default error view) or ERROR_PAGE (web.xml, trigger = exception type
     * or status code).
     */
    record ErrorUse(String file, String kind, String trigger) {
    }

    /**
     * A controller method that picks its view from a request parameter, return "prefix" + request.getParameter(param),
     * and the parameter value that selects this screen.
     */
    record ParamView(String className, String methodName, String urlPath, String prefix, String param, String value) {

        /** Example address that selects the screen; null when the mapping has a path variable. */
        String example() {
            String u = urlPath == null ? "" : urlPath.split(",")[0].strip();
            return u.isEmpty() || u.contains("{") ? null : u + "?" + param + "=" + value;
        }
    }

    private static final Pattern RETURN_PARAM_VIEW = Pattern.compile("return\\s+\"([^\"]*)\"\\s*\\+\\s*(\\w+)\\s*;");

    /**
     * The parameter view of one controller method for the JSP (path under the source root, e.g.
     * WEB-INF/jsp/dev/prototype/cpms/cpad/cpadRegist03.jsp), or null: the method must return a literal view prefix
     * plus a variable read by request.getParameter, and the JSP path must continue that prefix.
     */
    static ParamView paramView(String jspPath, Controller c, String urlPath) {
        if (jspPath == null || c.snippet() == null || !c.snippet().contains("getParameter")) {
            return null;
        }
        String p = "/" + jspPath.strip().replace('\\', '/').replaceAll("^/+", "");
        if (!p.toLowerCase(Locale.ROOT).endsWith(".jsp")) {
            return null;
        }
        String noExt = p.substring(0, p.length() - 4);
        Matcher r = RETURN_PARAM_VIEW.matcher(c.snippet());
        while (r.find()) {
            String prefix = r.group(1);
            String var = r.group(2);
            Matcher g = Pattern.compile("\\b" + Pattern.quote(var) + "\\s*=\\s*\\w+\\.getParameter\\(\\s*\"([^\"]+)\"\\s*\\)")
                    .matcher(c.snippet());
            if (prefix.isBlank() || !g.find()) {
                continue;
            }
            String pre = "/" + prefix.replaceAll("^/+", "");
            // the prefix must end at a path boundary inside the JSP path: ".../dev/prototype" + "/cpms/..."
            String head = pre.endsWith("/") ? pre : pre + "/";
            int i = noExt.indexOf(head);
            if (i < 0) {
                continue;
            }
            String value = noExt.substring(i + pre.length());
            if (value.isEmpty() || value.equals("/")) {
                continue;
            }
            return new ParamView(c.className(), c.methodName(), urlPath, prefix, g.group(1), value);
        }
        return null;
    }

    private static final Pattern JSP_COMMENT = Pattern.compile("<%--.*?--%>", Pattern.DOTALL);
    private static final Pattern HTML_COMMENT = Pattern.compile("<!--.*?-->", Pattern.DOTALL);
    private static final Pattern SCRIPTLET = Pattern.compile("<%.*?%>", Pattern.DOTALL);
    private static final Pattern SCRIPT = Pattern.compile("<script\\b([^>]*)>(.*?)</script\\s*>", Pattern.DOTALL | Pattern.CASE_INSENSITIVE);
    private static final Pattern STYLE = Pattern.compile("<style\\b[^>]*>.*?</style\\s*>", Pattern.DOTALL | Pattern.CASE_INSENSITIVE);
    private static final Pattern PREFIXED_TAG = Pattern.compile("</?[A-Za-z][\\w-]*:[\\w-]+\\b[^>]*>", Pattern.DOTALL);
    private static final Pattern SPRING_FORM = Pattern.compile(
            "<form:(form|input|password|select|textarea|checkbox|checkboxes|radiobutton|radiobuttons|button)\\b");
    private static final Pattern HTML_TAG =Pattern.compile("<([A-Za-z][A-Za-z0-9]*)\\b[^>]*>", Pattern.DOTALL);
    private static final Pattern ANY_TAG = Pattern.compile("<[^>]*>", Pattern.DOTALL);
    private static final Pattern EL = Pattern.compile("\\$\\{\\s*([A-Za-z_]\\w*)");
    private static final Pattern FOR_EACH = Pattern.compile("<c:forEach\\b[^>]*\\bvar=\"(\\w+)\"[^>]*\\bitems=\"\\$\\{\\s*(\\w+)[^\"]*\"|"
            + "<c:forEach\\b[^>]*\\bitems=\"\\$\\{\\s*(\\w+)[^\"]*\"[^>]*\\bvar=\"(\\w+)\"");
    private static final Pattern INCLUDE = Pattern.compile("<jsp:include\\b[^>]*\\bpage=\"([^\"]+)\"|<c:import\\b[^>]*\\burl=\"([^\"]+)\"|"
            + "<%@\\s*include\\b[^>]*\\bfile=\"([^\"]+)\"|<tiles:insertAttribute\\b[^>]*\\bname=\"([^\"]+)\"", Pattern.CASE_INSENSITIVE);
    private static final Pattern TITLE = Pattern.compile("<(title|h[1-4])\\b[^>]*>(.*?)</\\1\\s*>", Pattern.DOTALL | Pattern.CASE_INSENSITIVE);
    private static final Pattern URL_IN_SCRIPT = Pattern.compile("[\"'](/?[\\w/.-]+\\.do)[\"'?]");
    private static final Pattern ADD_ATTR = Pattern.compile("\\.addAttribute\\(\\s*\"(\\w+)\"\\s*,\\s*([^;]+?)\\)\\s*;");
    private static final Pattern RETURN = Pattern.compile("return\\s+([^;]+);");
    private static final Set<String> IMPLICIT = Set.of("pageContext", "param", "paramValues", "sessionScope", "requestScope",
            "applicationScope", "pageScope", "header", "cookie", "initParam", "empty", "not", "fn", "true", "false", "null");

    private ScreenDescriber() {
    }

    /**
     * @param jsp         source of the screen, null when it could not be read
     * @param category    TB_FE_SCREEN_GROUP.CATEGORY of the screen (LAYOUT, INCLUDE, POPUP …), may be null
     * @param controllers controller methods that render it, best first
     * @param tiles       Tiles attributes that place its URL in a layout
     * @param errors      error-page configuration that shows it
     * @return summary (one or two sentences), points (details), standalone (opening it alone shows little), noView
     *         (not opened by itself: nothing visible, or an error page without a URL of its own), errorView
     */
    static Map<String, Object> describe(String jsp, String category, List<Controller> controllers, List<TilesUse> tiles,
                                        List<ErrorUse> errors) {
        return describe(jsp, category, controllers, tiles, errors, Map.of());
    }

    /** @param messages message texts by code (for spring:message in the shown text), may be empty */
    static Map<String, Object> describe(String jsp, String category, List<Controller> controllers, List<TilesUse> tiles,
                                        List<ErrorUse> errors, Map<String, String> messages) {
        return describe(jsp, category, controllers, tiles, errors, messages, List.of());
    }

    /** @param paramViews controllers that pick this screen by a request parameter */
    static Map<String, Object> describe(String jsp, String category, List<Controller> controllers, List<TilesUse> tiles,
                                        List<ErrorUse> errors, Map<String, String> messages, List<ParamView> paramViews) {
        // an error page with no URL of its own: shown by the framework as the result of a failed request
        boolean errorOnly = !errors.isEmpty() && controllers.isEmpty();
        List<String> points = new ArrayList<>();
        List<String> summary = new ArrayList<>();
        boolean standalone = false;
        boolean frame = false;

        if (jsp == null) {
            summary.add("화면 소스를 읽지 못해 기능 설명을 만들 수 없습니다 (RUN의 소스 경로를 확인하세요).");
        } else {
            Facts f = facts(jsp);
            standalone = f.visibleTags == 0 && f.text.isEmpty();
            frame = f.tilesSlots.size() >= 2;
            summary.add(errorOnly ? errorSummary(errors) : shape(f, category));
            String scriptRole = scriptRole(f);
            if (scriptRole != null) {
                summary.add(scriptRole);
            }
            if (!f.title.isEmpty()) {
                points.add("화면 제목: " + f.title);
            }
            String parts = parts(f);
            if (!parts.isEmpty()) {
                points.add("구성: " + parts);
            }
            if (!f.includes.isEmpty()) {
                points.add("끼워 넣는 조각: " + join(f.includes, 6));
            }
            if (!f.modelAttrs.isEmpty()) {
                points.add("컨트롤러에서 받는 값: " + join(f.modelAttrs, 8));
            }
            if (!f.scriptActions.isEmpty()) {
                points.add("스크립트 동작: " + String.join(" · ", f.scriptActions));
            }
            if (!f.scriptUrls.isEmpty()) {
                points.add("스크립트가 부르는 URL: " + join(f.scriptUrls, 5));
            }
        }
        for (Controller c : controllers) {
            String line = controllerLine(c);
            if (line != null) {
                points.add(line);
            }
        }
        for (TilesUse t : tiles) {
            points.add("사용 위치: Tiles 설정 " + t.file() + "의 '" + t.attribute() + "' 영역 (" + t.count() + "곳) - 이 영역을 쓰는 레이아웃의 모든 화면에 함께 들어갑니다.");
        }
        for (ParamView v : paramViews) {
            String cls = v.className().substring(v.className().lastIndexOf('.') + 1);
            points.add("화면 선택 방식: " + cls + "." + v.methodName() + (v.urlPath() == null ? "" : " (" + v.urlPath() + ")")
                    + "가 요청 파라미터 " + v.param() + " 값을 \"" + v.prefix() + "\" 뒤에 붙여 보여 줄 JSP를 고릅니다. "
                    + "고정 URL이 없고, 부르는 쪽이 " + v.param() + " 파라미터로 화면을 지정합니다.");
            String ex = v.example();
            points.add("이 화면을 지정하는 값: " + v.param() + "=" + v.value() + (ex == null ? "" : " (예: " + ex + ")"));
        }
        if (!errors.isEmpty() && jsp != null) {
            String shown = shownText(jsp, messages);
            points.add(shown.isEmpty() ? "화면에 보이는 내용: 없음 (출력하는 문구가 없는 빈 페이지)"
                    : "화면에 보이는 내용: \"" + shown + "\"");
        }
        for (ErrorUse e : errors) {
            points.add("연결 설정: " + e.file() + " - " + switch (e.kind()) {
                case "EXCEPTION" -> "예외 " + e.trigger() + " 이(가) 나면 이 화면을 보여 줌 (SimpleMappingExceptionResolver)";
                case "DEFAULT" -> "따로 지정되지 않은 예외가 나면 이 화면을 보여 줌 (defaultErrorView)";
                default -> (e.trigger() == null ? "오류" : e.trigger()) + " 발생 시 이 화면을 보여 줌 (error-page)";
            });
        }
        if (errorOnly) {
            points.add("화면 URL이 따로 없어 열기를 제공하지 않습니다. 이 화면을 확인하려면 업무 화면에서 해당 오류가 나게 해야 합니다.");
            return Map.of("summary", String.join(" ", summary), "points", points, "standalone", true, "noView", true,
                    "errorView", true);
        }
        boolean part = "LAYOUT".equals(category) || "INCLUDE".equals(category) || !tiles.isEmpty();
        if (frame) {
            points.add("레이아웃 틀은 URL로 직접 여는 화면이 아니라, 업무 화면이 열릴 때 Tiles가 이 틀 안에 업무 화면을 넣어 함께 그립니다.");
        } else if (standalone || part) {
            points.add(standalone
                    ? "화면에 그릴 내용이 없어 단독으로 열지 않습니다 (열면 빈 화면). 이 조각을 포함하는 화면을 열어 동작을 확인하세요."
                    : "다른 화면에 끼워 쓰는 조각이라 단독으로 열면 레이아웃·데이터 없이 일부만 보일 수 있습니다.");
        }
        return Map.of("summary", String.join(" ", summary), "points", points, "standalone", standalone || part,
                "noView", standalone, "errorView", !errors.isEmpty());
    }

    private static final Pattern SPRING_MESSAGE = Pattern.compile(
            "<spring:message\\b[^>]*?\\bcode\\s*=\\s*([\"'])([^\"']+)\\1[^>]*?(?:/>|>.*?</spring:message\\s*>)",
            Pattern.DOTALL | Pattern.CASE_INSENSITIVE);
    private static final Pattern HEAD = Pattern.compile("<head\\b.*?</head\\s*>", Pattern.DOTALL | Pattern.CASE_INSENSITIVE);

    /** spring:message codes the page body uses (outside comments and the head). */
    static Set<String> messageCodes(String jsp) {
        Set<String> out = new LinkedHashSet<>();
        if (jsp == null) {
            return out;
        }
        String s = HEAD.matcher(HTML_COMMENT.matcher(JSP_COMMENT.matcher(jsp).replaceAll(" ")).replaceAll(" ")).replaceAll(" ");
        Matcher m = SPRING_MESSAGE.matcher(s);
        while (m.find()) {
            out.add(m.group(2).strip());
        }
        return out;
    }

    /**
     * The text the page body shows, in order: markup, scripts, styles, scriptlets and the head removed, spring:message
     * replaced by its text from the message files (or [메시지 code] when not found), EL shown as ${…}. At most 300 chars.
     */
    static String shownText(String jsp, Map<String, String> messages) {
        String s = JSP_COMMENT.matcher(jsp).replaceAll(" ");
        s = HTML_COMMENT.matcher(s).replaceAll(" ");
        s = HEAD.matcher(s).replaceAll(" ");
        s = SCRIPT.matcher(s).replaceAll(" ");
        s = STYLE.matcher(s).replaceAll(" ");
        s = SCRIPTLET.matcher(s).replaceAll(" ");
        Matcher m = SPRING_MESSAGE.matcher(s);
        StringBuilder sb = new StringBuilder();
        while (m.find()) {
            String code = m.group(2).strip();
            String text = messages.get(code);
            m.appendReplacement(sb, Matcher.quoteReplacement(" " + (text == null ? "[메시지 " + code + "]" : text) + " "));
        }
        m.appendTail(sb);
        String t = clean(ANY_TAG.matcher(sb.toString()).replaceAll(" ").replace("&nbsp;", " "));
        return t.length() > 300 ? t.substring(0, 300) + "…" : t;
    }

    /** What the error page is for, from the configuration that shows it. */
    private static String errorSummary(List<ErrorUse> errors) {
        List<String> triggers = new ArrayList<>();
        boolean byDefault = false;
        for (ErrorUse e : errors) {
            if ("DEFAULT".equals(e.kind())) {
                byDefault = true;
            } else if (e.trigger() != null) {
                String t = e.trigger().substring(e.trigger().lastIndexOf('.') + 1);
                if (!triggers.contains(t)) {
                    triggers.add(t);
                }
            }
        }
        String what = !triggers.isEmpty() ? String.join(", ", triggers) + (byDefault ? " 또는 따로 지정되지 않은 예외" : "")
                : "따로 지정되지 않은 예외";
        return "업무 요청 처리 중 " + what + "이(가) 나면 Spring이 요청 결과 대신 보여 주는 오류 화면입니다. "
                + "화면 URL이 따로 없고, 오류가 난 요청의 결과로 나타납니다.";
    }

    // ------------------------------------------------------------------ facts

    static final class Facts {
        int visibleTags;
        String text = "";
        String title = "";
        int forms;
        int tables;
        int inputs;
        int selects;
        int textareas;
        int buttons;
        int iframes;
        int scripts;
        int externalScripts;
        final Set<String> includes = new LinkedHashSet<>();
        final Set<String> tilesSlots = new LinkedHashSet<>();
        final Set<String> modelAttrs = new LinkedHashSet<>();
        final List<String[]> loops = new ArrayList<>(); // [var, items]
        final Set<String> scriptActions = new LinkedHashSet<>();
        final Set<String> scriptUrls = new LinkedHashSet<>();
        String scriptBody = "";
    }

    static Facts facts(String jsp) {
        Facts f = new Facts();
        String s = JSP_COMMENT.matcher(jsp).replaceAll(" ");
        s = HTML_COMMENT.matcher(s).replaceAll(" ");
        Matcher inc = INCLUDE.matcher(s);
        while (inc.find()) {
            if (inc.group(4) != null) {
                f.tilesSlots.add(inc.group(4));
            } else {
                f.includes.add(inc.group(1) != null ? inc.group(1) : inc.group(2) != null ? inc.group(2) : inc.group(3));
            }
        }
        Matcher fe = FOR_EACH.matcher(s);
        while (fe.find()) {
            f.loops.add(fe.group(1) != null ? new String[] {fe.group(1), fe.group(2)} : new String[] {fe.group(4), fe.group(3)});
        }
        Set<String> loopVars = new LinkedHashSet<>();
        f.loops.forEach(l -> loopVars.add(l[0]));
        Matcher el = EL.matcher(s);
        while (el.find()) {
            String n = el.group(1);
            if (!IMPLICIT.contains(n) && !loopVars.contains(n)) {
                f.modelAttrs.add(n);
            }
        }
        StringBuilder body = new StringBuilder();
        Matcher sc = SCRIPT.matcher(s);
        while (sc.find()) {
            if (sc.group(1).toLowerCase(Locale.ROOT).contains("src=")) {
                f.externalScripts++;
            } else if (!sc.group(2).isBlank()) {
                f.scripts++;
                body.append(sc.group(2)).append('\n');
            }
        }
        f.scriptBody = body.toString();
        scriptFacts(f);

        String markup = SCRIPT.matcher(s).replaceAll(" ");
        markup = STYLE.matcher(markup).replaceAll(" ");
        markup = SCRIPTLET.matcher(markup).replaceAll(" ");
        Matcher t = TITLE.matcher(markup);
        if (t.find()) {
            f.title = clean(ANY_TAG.matcher(t.group(2)).replaceAll(" "));
        }
        // Spring form tags render real form controls
        Matcher sf = SPRING_FORM.matcher(markup);
        while (sf.find()) {
            f.visibleTags++;
            switch (sf.group(1)) {
                case "form" -> f.forms++;
                case "select" -> f.selects++;
                case "textarea" -> f.textareas++;
                case "button" -> f.buttons++;
                default -> f.inputs++;
            }
        }
        markup = PREFIXED_TAG.matcher(markup).replaceAll(" ");
        Matcher tag = HTML_TAG.matcher(markup);
        while (tag.find()) {
            String n = tag.group(1).toLowerCase(Locale.ROOT);
            String whole = tag.group().toLowerCase(Locale.ROOT);
            if (Set.of("html", "head", "body", "meta", "link", "title").contains(n)) {
                continue;
            }
            f.visibleTags++;
            switch (n) {
                case "form" -> f.forms++;
                case "table" -> f.tables++;
                case "select" -> f.selects++;
                case "textarea" -> f.textareas++;
                case "iframe" -> f.iframes++;
                case "button" -> f.buttons++;
                case "input" -> {
                    if (whole.matches("(?s).*type\\s*=\\s*[\"']?(button|submit|reset|image).*")) {
                        f.buttons++;
                    } else if (!whole.matches("(?s).*type\\s*=\\s*[\"']?hidden.*")) {
                        f.inputs++;
                    }
                }
                case "a" -> {
                    if (whole.contains("btn") || whole.contains("button")) {
                        f.buttons++;
                    }
                }
                default -> {
                    // layout markup
                }
            }
        }
        f.text = clean(ANY_TAG.matcher(markup).replaceAll(" ").replaceAll("\\$\\{[^}]*}", " "));
        return f;
    }

    private static void scriptFacts(Facts f) {
        String b = f.scriptBody;
        if (b.isBlank()) {
            return;
        }
        if (b.contains(".remove()")) {
            f.scriptActions.add("화면 요소 제거");
        }
        if (b.contains(".hide()") || b.matches("(?s).*display\\s*[:=,]\\s*['\"]?none.*")) {
            f.scriptActions.add("화면 요소 숨김");
        }
        if (b.contains("removeAttr(\"onclick\")") || b.contains("removeAttr('onclick')") || b.matches("(?s).*\\.off\\(\\s*[\"']click.*")) {
            f.scriptActions.add("클릭 동작 해제");
        }
        if (b.matches("(?s).*(\\$\\.ajax|\\.ajax\\(|fn_ajax|\\$\\.post|\\$\\.get|fetch\\().*")) {
            f.scriptActions.add("서버 비동기 호출(AJAX)");
        }
        if (b.matches("(?s).*\\.submit\\(.*")) {
            f.scriptActions.add("폼 전송");
        }
        if (b.matches("(?s).*location\\.(href|replace).*")) {
            f.scriptActions.add("페이지 이동");
        }
        if (b.contains("window.open") || b.matches("(?s).*\\b\\w*[Pp]opup\\w*\\(.*")) {
            f.scriptActions.add("팝업 열기");
        }
        if (b.matches("(?s).*\\b(alert|confirm)\\(.*")) {
            f.scriptActions.add("알림·확인 창");
        }
        Matcher u = URL_IN_SCRIPT.matcher(b);
        while (u.find()) {
            f.scriptUrls.add(u.group(1));
        }
    }

    // ------------------------------------------------------------------ text

    /** One sentence on what kind of screen the markup makes. */
    private static String shape(Facts f, String category) {
        if (f.tilesSlots.size() >= 2) {
            return "레이아웃 틀입니다: " + join(f.tilesSlots, 8) + " 영역을 한 페이지에 배치합니다.";
        }
        if (f.visibleTags == 0 && f.text.isEmpty()) {
            if (f.scripts > 0) {
                return "화면에 보이는 요소 없이 스크립트만 들어 있는 조각입니다.";
            }
            return f.includes.isEmpty() ? "화면에 출력하는 내용이 없는 조각입니다." : "다른 조각을 모아 끼워 넣기만 하는 조각입니다.";
        }
        boolean list = f.tables > 0 && !f.loops.isEmpty();
        boolean entry = f.forms > 0 && f.inputs + f.selects + f.textareas >= 2;
        String kind = "POPUP".equals(category) ? "팝업 " : "";
        if (entry && list) {
            return kind + "조회 조건을 입력하고 결과를 표로 보여 주는 목록 화면입니다.";
        }
        if (list) {
            return kind + "데이터를 표로 나열하는 목록 화면입니다.";
        }
        if (entry) {
            return kind + "값을 입력받아 전송하는 입력(등록·수정) 화면입니다.";
        }
        if ("ERROR".equals(category)) {
            return "오류가 났을 때 보여 주는 오류 안내 화면입니다.";
        }
        if (f.tables > 0) {
            return kind + "한 건의 내용을 표 형태로 보여 주는 상세 화면입니다.";
        }
        if ("LAYOUT".equals(category) || "INCLUDE".equals(category)) {
            return "다른 화면에 끼워 쓰는 부분 화면입니다.";
        }
        return kind + "화면 요소 " + f.visibleTags + "개로 이루어진 화면입니다.";
    }

    /**
     * What the inline script does with a model list, e.g. "removeBtnList 목록의 각 항목(btnTyCdId)에 해당하는 요소를
     * 화면에서 지웁니다", with a name-based guess when the list name says so.
     */
    private static String scriptRole(Facts f) {
        String b = f.scriptBody;
        if (b.isBlank()) {
            return null;
        }
        Matcher loop = Pattern.compile("<c:forEach\\b[^>]*>").matcher(b);
        if (loop.find()) {
            String items = null;
            String var = null;
            Matcher it = Pattern.compile("items=\"\\$\\{\\s*(\\w+)").matcher(loop.group());
            Matcher v = Pattern.compile("var=\"(\\w+)\"").matcher(loop.group());
            if (it.find()) {
                items = it.group(1);
            }
            if (v.find()) {
                var = v.group(1);
            }
            if (items != null) {
                String field = null;
                if (var != null) {
                    Matcher fm = Pattern.compile("\\$\\{\\s*" + Pattern.quote(var) + "\\.(\\w+)").matcher(b);
                    if (fm.find()) {
                        field = fm.group(1);
                    }
                }
                List<String> acts = new ArrayList<>();
                if (f.scriptActions.contains("화면 요소 제거")) {
                    acts.add("지웁니다");
                }
                if (f.scriptActions.contains("화면 요소 숨김")) {
                    acts.add("숨깁니다");
                }
                if (f.scriptActions.contains("클릭 동작 해제")) {
                    acts.add(acts.isEmpty() ? "클릭 동작을 해제합니다" : "(표의 행·칸은 클릭 동작만 해제)");
                }
                if (!acts.isEmpty()) {
                    String target = field == null ? "각 항목" : "각 항목의 " + field + " 값과 같은 class를 가진 요소";
                    String s = "페이지가 열릴 때 컨트롤러가 넘긴 " + items + " 목록을 돌며 " + target + "를 화면에서 " + String.join(" ", acts) + ".";
                    String low = items.toLowerCase(Locale.ROOT);
                    if (low.contains("btn") && (low.contains("remove") || low.contains("del") || low.contains("hide") || low.contains("auth"))) {
                        s += " 이름(" + items + ")으로 보아 사용자에게 허용되지 않은 버튼을 감추는 권한 처리용으로 보입니다 (추정).";
                    }
                    return s;
                }
            }
        }
        if (!f.scriptActions.isEmpty() && f.visibleTags == 0) {
            return "스크립트가 하는 일: " + String.join(" · ", f.scriptActions) + ".";
        }
        return null;
    }

    private static String parts(Facts f) {
        List<String> p = new ArrayList<>();
        add(p, "폼", f.forms);
        add(p, "입력 항목", f.inputs);
        add(p, "선택 상자", f.selects);
        add(p, "여러 줄 입력", f.textareas);
        add(p, "표", f.tables);
        add(p, "버튼", f.buttons);
        add(p, "iframe", f.iframes);
        add(p, "반복 출력", f.loops.size());
        add(p, "인라인 스크립트", f.scripts);
        add(p, "외부 스크립트", f.externalScripts);
        if (f.visibleTags == 0) {
            p.add(0, "보이는 HTML 요소 없음");
        }
        return String.join(" · ", p);
    }

    /** "컨트롤러 IncMenuController.incBtn: removeBtnList ← incMenuService.removeBtnList(entity), 반환 cocm/layout/IncBtn". */
    static String controllerLine(Controller c) {
        String cls = c.className() == null ? "" : c.className().substring(c.className().lastIndexOf('.') + 1);
        StringBuilder sb = new StringBuilder("컨트롤러 " + cls + "." + c.methodName());
        String snip = c.snippet() == null ? "" : c.snippet();
        List<String> attrs = new ArrayList<>();
        Matcher a = ADD_ATTR.matcher(snip);
        while (a.find() && attrs.size() < 6) {
            attrs.add(a.group(1) + " ← " + clean(a.group(2)));
        }
        if (!attrs.isEmpty()) {
            sb.append(": 화면에 넘기는 값 ").append(String.join(", ", attrs));
        }
        Matcher r = RETURN.matcher(snip);
        String ret = null;
        while (r.find()) {
            ret = clean(r.group(1));
        }
        if (ret != null) {
            sb.append(attrs.isEmpty() ? ": " : " · ").append("반환 ").append(ret);
        }
        return sb.toString();
    }

    private static void add(List<String> p, String label, int n) {
        if (n > 0) {
            p.add(label + " " + n);
        }
    }

    private static String join(Set<String> s, int max) {
        List<String> l = new ArrayList<>(s);
        String j = String.join(", ", l.subList(0, Math.min(max, l.size())));
        return l.size() > max ? j + " 외 " + (l.size() - max) + "개" : j;
    }

    private static String clean(String s) {
        String c = s.replaceAll("\\s+", " ").strip();
        return c.length() > 120 ? c.substring(0, 120) + "…" : c;
    }
}
