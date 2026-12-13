package com.testmanager.analyzer.frontend.jsp;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.LongSupplier;

import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;

import com.testmanager.analyzer.common.ErrorCode;
import com.testmanager.analyzer.common.JsonUtil;
import com.testmanager.analyzer.common.Texts;
import com.testmanager.analyzer.frontend.model.ElementFact;
import com.testmanager.analyzer.model.IssueCollector;

/**
 * Elements Playwright acts on (design 5.4, 8.5): forms, inputs, selects, text areas, buttons, links,
 * clickable rows and grids, with labels, required flags and ranked locator candidates.
 */
public final class JspElementExtractor {

    /** Extracted elements and their jsoup nodes. */
    public static final class Result {
        final List<ElementFact> elements = new ArrayList<>();
        final Map<Element, ElementFact> byNode = new IdentityHashMap<>();

        public List<ElementFact> elements() {
            return elements;
        }

        public ElementFact of(Element e) {
            return byNode.get(e);
        }

        /** "#id" / "name=x" / "form:0" → element (forms first for name=). */
        public ElementFact find(String ref) {
            if (ref == null) {
                return null;
            }
            if (ref.startsWith("#")) {
                String id = ref.substring(1);
                return elements.stream().filter(e -> id.equals(e.getHtmlId())).findFirst().orElse(null);
            }
            if (ref.startsWith("name=")) {
                String n = ref.substring(5);
                return elements.stream().filter(e -> n.equals(e.getNameAttr()))
                        .min((a, b) -> Boolean.compare(!"FORM".equals(a.getElementType()), !"FORM".equals(b.getElementType())))
                        .orElse(null);
            }
            if (ref.startsWith("form:")) {
                int idx = Integer.parseInt(ref.substring(5));
                List<ElementFact> forms = elements.stream().filter(e -> "FORM".equals(e.getElementType())).toList();
                return idx < forms.size() ? forms.get(idx) : null;
            }
            return null;
        }

        /** Named inputs of a form (serialize / FormData / submit). */
        public List<ElementFact> fieldsOf(ElementFact form) {
            return elements.stream().filter(e -> form != null && Long.valueOf(form.getElementId()).equals(e.getFormElementId())
                    && e.getNameAttr() != null && !Set.of("BUTTON", "LINK", "GRID", "FORM").contains(e.getElementType())).toList();
        }
    }

    private static final Set<String> CONDITIONAL = Set.of("c:if", "c:when", "c:otherwise", "c:choose");
    private static final Set<String> LOOP = Set.of("c:foreach", "c:fortokens");
    private static final Set<String> CLICK_ATTRS = Set.of("onclick", "ondblclick");

    private JspElementExtractor() {
    }

    public static Result extract(Document doc, long screenId, String filePath, Set<String> gridIds, LongSupplier ids,
                                 IssueCollector issues) {
        Result r = new Result();
        Map<String, Integer> keys = new HashMap<>();
        int formIndex = 0;
        for (Element e : doc.getAllElements()) {
            String type = typeOf(e, gridIds);
            if (type == null) {
                continue;
            }
            ElementFact f = new ElementFact();
            f.setElementId(ids.getAsLong());
            f.setScreenId(screenId);
            f.setElementType(type);
            f.setTagName(Texts.cut(e.normalName(), 100));
            boolean formTag = e.normalName().startsWith("form:");
            String id = clean(e.id());
            String name = clean(e.attr("name"));
            if (formTag && e.hasAttr("path")) {
                name = name != null ? name : clean(e.attr("path"));
                id = id != null ? id : name;
            }
            f.setHtmlId(Texts.cut(id, 200));
            f.setNameAttr(Texts.cut(name, 200));
            f.setTestId(Texts.cut(clean(firstAttr(e, "data-testid", "data-test-id", "data-cy", "data-test")), 200));
            f.setInputType(Texts.cut(inputType(e), 30));
            f.setCssClass(e.className());
            f.setDisplayText(Texts.cut(displayText(e, type), 300));
            f.setLabelText(Texts.cut(label(e, doc, id), 300));
            f.setRequired(e.hasAttr("required") || e.hasAttr("aria-required")
                    || e.className().toLowerCase(Locale.ROOT).matches(".*\\b(required|essential|necessary|req)\\b.*")
                    || "true".equalsIgnoreCase(e.attr("data-required")));
            String ml = e.attr("maxlength");
            f.setMaxLength(ml.matches("\\d{1,6}") ? Integer.valueOf(ml) : null);
            f.setConditional(hasAncestor(e, CONDITIONAL) || hasAncestorPrefix(e, "sec:"));
            f.setFilePath(filePath);
            f.setLineNo(e.sourceRange().isTracked() ? e.sourceRange().start().lineNumber() : null);
            if ("FORM".equals(type)) {
                f.setFormMethod(e.attr("method").isBlank() ? "GET" : e.attr("method").toUpperCase(Locale.ROOT));
                String action = e.attr("action").trim();
                f.setFormAction(action.isEmpty() ? null : action);
            }
            Element form = "FORM".equals(type) ? null : closestForm(e);
            ElementFact formFact = form == null ? null : r.byNode.get(form);
            if (formFact != null) {
                f.setFormElementId(formFact.getElementId());
            }
            boolean loop = hasAncestor(e, LOOP);
            String key = key(e, f, formFact, "FORM".equals(type) ? formIndex++ : -1) + (loop ? "[*]" : "");
            int n = keys.merge(key, 1, Integer::sum);
            f.setElementKey(Texts.cut(n == 1 ? key : key + ":nth(" + n + ")", 500));
            locators(f, formFact, loop);
            if (f.getHtmlId() == null && f.getNameAttr() == null && f.getTestId() == null
                    && !"hidden".equals(f.getInputType()) && Set.of("INPUT", "SELECT", "TEXTAREA", "CHECK", "RADIO", "FILE", "BUTTON")
                    .contains(type)) {
                issues.info(ErrorCode.FE_040, "식별 속성(id/name/data-testid) 없는 " + type + " 요소: "
                        + Texts.cut(f.getElementKey(), 200), filePath, f.getLineNo(), f.getElementKey());
            }
            r.elements.add(f);
            r.byNode.put(e, f);
        }
        return r;
    }

    static String typeOf(Element e, Set<String> gridIds) {
        String t = e.normalName();
        switch (t) {
            case "form", "form:form" -> {
                return "FORM";
            }
            case "select", "form:select" -> {
                return "SELECT";
            }
            case "textarea", "form:textarea" -> {
                return "TEXTAREA";
            }
            case "button", "form:button" -> {
                return "BUTTON";
            }
            case "form:input", "form:password", "form:hidden" -> {
                return "INPUT";
            }
            case "form:checkbox", "form:checkboxes" -> {
                return "CHECK";
            }
            case "form:radiobutton", "form:radiobuttons" -> {
                return "RADIO";
            }
            case "input" -> {
                return switch (e.attr("type").toLowerCase(Locale.ROOT)) {
                    case "checkbox" -> "CHECK";
                    case "radio" -> "RADIO";
                    case "file" -> "FILE";
                    case "submit", "button", "image", "reset" -> "BUTTON";
                    default -> "INPUT";
                };
            }
            case "a" -> {
                String href = e.attr("href").trim();
                boolean real = !href.isEmpty() && !href.equals("#") && !href.matches("(?i)javascript:\\s*(void\\(0\\))?;?");
                return real || e.hasAttr("onclick") ? "LINK" : null;
            }
            case "table", "div" -> {
                if (gridIds.contains(e.id())) {
                    return "GRID";
                }
                if (t.equals("table") && e.className().toLowerCase(Locale.ROOT).matches(".*\\b(list|grid|tbl_list|board_list)\\w*\\b.*")) {
                    return "GRID";
                }
                return CLICK_ATTRS.stream().anyMatch(e::hasAttr) ? "BUTTON" : null;
            }
            default -> {
                if (CLICK_ATTRS.stream().anyMatch(e::hasAttr)) {
                    return Set.of("tr", "td", "li", "span").contains(t) ? "LINK" : "BUTTON";
                }
                return null;
            }
        }
    }

    private static String inputType(Element e) {
        String t = e.normalName();
        if (t.equals("input")) {
            return e.attr("type").isBlank() ? "text" : e.attr("type").toLowerCase(Locale.ROOT);
        }
        if (t.equals("form:password")) {
            return "password";
        }
        if (t.equals("form:hidden")) {
            return "hidden";
        }
        if (t.equals("form:input")) {
            return "text";
        }
        return null;
    }

    private static String displayText(Element e, String type) {
        if (!Set.of("BUTTON", "LINK").contains(type)) {
            return null;
        }
        String text = clean(e.ownText().isBlank() ? e.text() : e.ownText());
        if (text == null) {
            text = clean(firstAttr(e, "value", "title", "alt", "aria-label"));
        }
        if (text == null) {
            Element img = e.selectFirst("img[alt]");
            text = img == null ? null : clean(img.attr("alt"));
        }
        return text;
    }

    private static String label(Element e, Document doc, String id) {
        if (id != null) {
            for (Element l : doc.select("label")) {
                if (id.equals(l.attr("for"))) {
                    String t = clean(l.text());
                    if (t != null) {
                        return t;
                    }
                }
            }
        }
        String aria = clean(firstAttr(e, "aria-label", "title"));
        if (aria != null) {
            return aria;
        }
        Element td = e.closest("td");
        if (td != null) {
            Element prev = td.previousElementSibling();
            while (prev != null && !prev.normalName().equals("th")) {
                prev = prev.previousElementSibling();
            }
            if (prev != null && clean(prev.text()) != null) {
                return clean(prev.text()).replaceAll("^[*\\s]+", "");
            }
        }
        Element parentLabel = e.closest("label");
        if (parentLabel != null && clean(parentLabel.text()) != null) {
            return clean(parentLabel.text());
        }
        return clean(e.attr("placeholder"));
    }

    private static String key(Element e, ElementFact f, ElementFact form, int formIndex) {
        String base;
        String tag = e.normalName();
        if (f.getHtmlId() != null) {
            base = tag + "#" + f.getHtmlId();
        } else if (f.getNameAttr() != null) {
            base = tag + "[name=" + f.getNameAttr() + "]";
        } else if (f.getTestId() != null) {
            base = tag + "[data-testid=" + f.getTestId() + "]";
        } else if (f.getDisplayText() != null) {
            base = tag + ":text(" + Texts.cut(f.getDisplayText(), 60) + ")";
        } else if (formIndex >= 0) {
            base = "form:nth(" + formIndex + ")";
        } else {
            base = tag + ":nth(" + (e.elementSiblingIndex() + 1) + ")";
        }
        return form == null ? base : form.getElementKey() + ">" + base;
    }

    private static void locators(ElementFact f, ElementFact form, boolean loop) {
        Map<String, Object[]> c = new LinkedHashMap<>();
        int penalty = (f.isConditional() ? 10 : 0) + (loop ? 20 : 0);
        if (f.getTestId() != null) {
            c.put("getByTestId('" + js(f.getTestId()) + "')", new Object[] {100 - penalty, "TEST_ID"});
        }
        if (f.getHtmlId() != null) {
            String sel = f.getHtmlId().matches("[A-Za-z][\\w\\-]*") ? "#" + f.getHtmlId() : "[id=\"" + f.getHtmlId() + "\"]";
            c.put(sel, new Object[] {90 - penalty, "ID"});
        }
        if (f.getNameAttr() != null) {
            boolean shared = "RADIO".equals(f.getElementType()) || "CHECK".equals(f.getElementType());
            String scoped = form != null && form.getHtmlId() != null ? "#" + form.getHtmlId() + " " : "";
            c.put(scoped + "[name=\"" + f.getNameAttr() + "\"]", new Object[] {(scoped.isEmpty() ? 75 : 80) - (shared ? 20 : 0) - penalty, "NAME"});
        }
        if (f.getDisplayText() != null && Set.of("BUTTON", "LINK").contains(f.getElementType())) {
            String role = "LINK".equals(f.getElementType()) && "a".equals(f.getTagName()) ? "link" : "button";
            c.put("getByRole('" + role + "', { name: '" + js(f.getDisplayText()) + "' })", new Object[] {70 - penalty, "ROLE"});
        }
        if (f.getLabelText() != null && !Set.of("BUTTON", "LINK", "FORM", "GRID").contains(f.getElementType())) {
            c.put("getByLabel('" + js(f.getLabelText()) + "')", new Object[] {65 - penalty, "LABEL"});
        }
        if (f.getDisplayText() != null) {
            c.put("getByText('" + js(f.getDisplayText()) + "')", new Object[] {50 - penalty, "TEXT"});
        }
        List<Map<String, Object>> list = new ArrayList<>();
        c.entrySet().stream().sorted((a, b) -> Integer.compare((int) b.getValue()[0], (int) a.getValue()[0]))
                .forEach(e -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("locator", e.getKey());
                    m.put("score", e.getValue()[0]);
                    m.put("kind", e.getValue()[1]);
                    list.add(m);
                });
        if (!list.isEmpty()) {
            f.setLocator(Texts.cut((String) list.get(0).get("locator"), 1000));
            f.setLocatorCandidatesJson(JsonUtil.toJson(list));
        }
    }

    private static Element closestForm(Element e) {
        for (Element p = e.parent(); p != null; p = p.parent()) {
            if (p.normalName().equals("form") || p.normalName().equals("form:form")) {
                return p;
            }
        }
        return null;
    }

    private static boolean hasAncestor(Element e, Set<String> names) {
        for (Element p = e.parent(); p != null; p = p.parent()) {
            if (names.contains(p.normalName())) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasAncestorPrefix(Element e, String prefix) {
        for (Element p = e.parent(); p != null; p = p.parent()) {
            if (p.normalName().startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }

    private static String firstAttr(Element e, String... names) {
        for (String n : names) {
            if (e.hasAttr(n) && !e.attr(n).isBlank()) {
                return e.attr(n);
            }
        }
        return null;
    }

    /** Masked EL ({@code _E__}) and blanks are not identifiers. */
    static String clean(String v) {
        if (v == null) {
            return null;
        }
        String t = v.replaceAll("\\s+", " ").trim();
        return t.isEmpty() || t.contains("_E_") ? null : t;
    }

    private static String js(String s) {
        return s.replace("\\", "\\\\").replace("'", "\\'");
    }
}
