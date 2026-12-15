package com.testmanager.analyzer.userflow;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

import org.springframework.stereotype.Component;

import com.testmanager.analyzer.userflow.persist.UserFlowMapper;

/**
 * Names process flows after the menu structure (대메뉴 &gt; 중메뉴 &gt; 화면메뉴) instead of {@code Controller#method}.
 * The menu tree comes from the FRONTEND RUN linked to the backend RUN; a flow belongs to the menu whose entry URL
 * shares its module path ({@code /cobz/jobchrg/save.do} → menu with {@code /cobz/jobchrg/list.do}).
 */
@Component
public class MenuTitles {

    /** Title the rule-only annotator writes when AI gave none: {@code JobChrgController#save}. */
    private static final Pattern CODE_TITLE = Pattern.compile("^[\\w$.]+#[\\w$]+$");

    /**
     * Verb prefixes of controller methods / URL tails, checked in order (lower case, "ajax" stripped). A third
     * column tells the screen-opening handler (S: regist.do "등록 화면", modify.do "수정 화면") from the one
     * its save button posts to (P: insert.do "등록 처리", update.do "수정 처리"), as eGov-style controllers pair them.
     */
    private static final String[][] VERBS = {
            {"exceldown", "엑셀 다운로드"}, {"excel", "엑셀 다운로드"}, {"filedown", "파일 다운로드"},
            {"download", "파일 다운로드"}, {"down", "파일 다운로드"}, {"upload", "파일 업로드"},
            {"dupl", "중복 확인"}, {"listall", "목록 조회"}, {"searchall", "목록 조회"}, {"list", "목록 조회"},
            {"search", "조회"}, {"select", "조회"}, {"retrieve", "조회"}, {"inquiry", "조회"},
            {"detail", "상세 조회"}, {"view", "상세 조회"}, {"info", "상세 조회"}, {"get", "조회"},
            {"insert", "등록", "P"}, {"regist", "등록", "S"}, {"reg", "등록", "S"}, {"add", "등록", "P"}, {"create", "등록", "P"},
            {"write", "등록", "S"}, {"update", "수정", "P"}, {"modify", "수정", "S"}, {"edit", "수정", "S"}, {"upd", "수정", "P"},
            {"save", "저장"}, {"delete", "삭제"}, {"del", "삭제"}, {"remove", "삭제"}, {"popup", "팝업"},
            {"pop", "팝업"}, {"print", "출력"}, {"approv", "승인"}, {"confirm", "확정"}, {"cancel", "취소"},
            {"send", "전송"}, {"copy", "복사"}, {"check", "확인"}, {"chk", "확인"}, {"init", "초기화"},
            {"form", "입력 화면"}, {"main", "화면"}, {"index", "화면"}};

    public record Menu(String menuId, String name, String path) {
    }

    private final UserFlowMapper mapper;
    private final Map<Long, Map<String, Map<String, Object>>> trees = new ConcurrentHashMap<>();

    public MenuTitles(UserFlowMapper mapper) {
        this.mapper = mapper;
    }

    /** FRONTEND RUN with the menu tree for {@code runId}, or null when the project has none. */
    public Long menuRunId(long runId, String projectCode) {
        return mapper.findMenuRunId(runId, projectCode);
    }

    /** Menu of {@code urlPath} in the tree of {@code menuRunId}, or null. */
    public Menu menuForUrl(Long menuRunId, String urlPath) {
        return menuForUrl(menuRunId, urlPath, null);
    }

    /**
     * Menu of a flow: by its URL, else (methodId given) the menu whose screens call the entry method - React apps,
     * where the menu URL is a page route and not the API the flow serves.
     */
    public Menu menuForUrl(Long menuRunId, String urlPath, Long methodId) {
        if (menuRunId == null || ((urlPath == null || urlPath.isBlank()) && methodId == null)) {
            return null;
        }
        String url = urlPath == null ? null : urlPath.split(",")[0].trim();
        Map<String, Object> m = mapper.findMenuByUrl(menuRunId, url, methodId);
        return m == null ? null : menu(menuRunId, (String) m.get("menuId"));
    }

    /** Menu {@code menuId} with its path joined by " &gt; " from the top menu. */
    public Menu menu(long menuRunId, String menuId) {
        if (menuId == null) {
            return null;
        }
        Map<String, Map<String, Object>> tree = trees.computeIfAbsent(menuRunId, this::load);
        Map<String, Object> self = tree.get(menuId);
        if (self == null) {
            return null;
        }
        List<String> names = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (Map<String, Object> n = self; n != null && seen.add((String) n.get("menuId"));
             n = tree.get((String) n.get("parentMenuId"))) {
            String name = (String) n.get("menuName");
            if (name != null && !name.isBlank()) {
                names.add(name.trim());
            }
        }
        Collections.reverse(names);
        return new Menu(menuId, (String) self.get("menuName"), String.join(" > ", names));
    }

    private Map<String, Map<String, Object>> load(long menuRunId) {
        Map<String, Map<String, Object>> out = new HashMap<>();
        for (Map<String, Object> r : mapper.selectMenuTree(menuRunId)) {
            out.put((String) r.get("menuId"), r);
        }
        return out;
    }

    /** True when {@code title} is missing or only the {@code Controller#method} placeholder. */
    public static boolean isCodeTitle(String title) {
        return title == null || title.isBlank() || CODE_TITLE.matcher(title.trim()).matches();
    }

    /** "화면메뉴 · 동작", e.g. "업무 담당자 관리 · 저장" for {@code JobChrgController#save}. */
    public static String title(Menu menu, String codeTitle, String urlPath) {
        String action = action(codeTitle, urlPath);
        return action == null ? menu.name() : menu.name() + " · " + action;
    }

    public static String action(String codeTitle, String urlPath) {
        String word = null;
        if (codeTitle != null && codeTitle.contains("#")) {
            word = codeTitle.substring(codeTitle.indexOf('#') + 1).trim();
        }
        if ((word == null || word.isEmpty()) && urlPath != null) {
            String u = urlPath.split(",")[0].trim();
            u = u.substring(u.lastIndexOf('/') + 1);
            int dot = u.indexOf('.');
            word = dot > 0 ? u.substring(0, dot) : u;
        }
        if (word == null || word.isEmpty()) {
            return null;
        }
        String w = word.toLowerCase(Locale.ROOT);
        if (w.startsWith("ajax") && w.length() > 4) {
            w = w.substring(4);
        }
        String head = verbOf(w, w, false);
        if (head != null) {
            return head;
        }
        // camelCase with the verb inside: codeAjaxSave → "저장 (codeAjaxSave)", incView → "상세 조회 (incView)"
        String inner = innerVerb(word);
        return inner != null ? inner + " (" + word + ")" : word;
    }

    /**
     * Verb label of one lower-case word: by prefix; for an {@code inner} word (not the first of a camelCase name) a
     * short verb must be the whole word (Address is not "add") and a long one may also end it ({@code eexceldown}).
     * {@code whole} decides "화면" for a ...Form word.
     */
    private static String verbOf(String w, String whole, boolean inner) {
        for (String[] v : VERBS) {
            boolean hit = !inner ? w.startsWith(v[0])
                    : w.equals(v[0]) || v[0].length() >= 5 && w.startsWith(v[0]) || v[0].length() >= 4 && w.endsWith(v[0]);
            if (hit) {
                boolean form = whole.endsWith("form") && !"form".equals(v[0]);
                if (form || v.length > 2 && "S".equals(v[2])) {
                    return v[1] + " 화면";
                }
                return v.length > 2 && "P".equals(v[2]) ? v[1] + " 처리" : v[1];
            }
        }
        return null;
    }

    /** Verb of the camelCase / snake_case words of {@code word}, the last verb word first (the action ends the name). */
    static String innerVerb(String word) {
        String[] parts = word.replaceAll("([a-z0-9])([A-Z])", "$1 $2").replaceAll("([A-Z]+)([A-Z][a-z])", "$1 $2")
                .split("[\\s_$-]+");
        if (parts.length < 2) {
            return null;
        }
        String whole = word.toLowerCase(Locale.ROOT);
        for (int i = parts.length - 1; i >= 1; i--) {
            String p = parts[i].toLowerCase(Locale.ROOT);
            if (p.length() < 3 || "ajax".equals(p)) {
                continue;
            }
            String v = verbOf(p, whole, true);
            if (v != null) {
                return v;
            }
        }
        return null;
    }

    /** Trailing code word of a menu title ("주의사항 관리 · codeAjaxSave") replaced by its verb, else the title unchanged. */
    public static String humanize(String title) {
        if (title == null) {
            return null;
        }
        int dot = title.lastIndexOf(" · ");
        if (dot < 0) {
            return title;
        }
        String word = title.substring(dot + 3).trim();
        if (!word.matches("[A-Za-z][\\w$]*")) {
            return title;
        }
        String a = action(null, "/" + word + ".do");
        return a == null || a.equals(word) ? title : title.substring(0, dot + 3) + a;
    }
}
