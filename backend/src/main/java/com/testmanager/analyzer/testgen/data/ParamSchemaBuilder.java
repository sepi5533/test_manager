package com.testmanager.analyzer.testgen.data;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import com.testmanager.analyzer.testgen.fact.TestGenFacts;
import com.testmanager.analyzer.testgen.fact.TestGenFacts.Binding;
import com.testmanager.analyzer.testgen.fact.TestGenFacts.Field;
import com.testmanager.analyzer.testgen.fact.TestGenFacts.Param;

/**
 * Deterministic input parameter schema (step4 8.1). Roots are the entry parameters bound from the
 * request; DTOs are expanded with TB_TYPE_FIELD (depth 4, cycles cut); a {@code Map} parameter takes
 * its keys from the screen bindings, else from the mapper binds of the flow. Screen constraints are
 * merged, the stricter value wins.
 */
public final class ParamSchemaBuilder {

    static final int MAX_DEPTH = 4;
    static final int MAX_NODES = 150;
    private static final Set<String> ROOT_SOURCES = Set.of("BODY", "PATH", "QUERY", "HEADER", "MODEL");
    private static final Set<String> FRAMEWORK = Set.of("HttpServletRequest", "HttpServletResponse", "HttpSession", "Model",
            "ModelMap", "Principal", "Authentication", "BindingResult", "Errors", "Locale", "RedirectAttributes", "SessionStatus",
            "WebRequest", "NativeWebRequest", "ServerHttpRequest", "ServerWebExchange", "UriComponentsBuilder", "ModelAndView");
    private static final Set<String> INTEGER = Set.of("int", "long", "short", "byte", "Integer", "Long", "Short", "Byte", "BigInteger");
    private static final Set<String> NUMBER = Set.of("double", "float", "Double", "Float", "BigDecimal", "Number");
    private static final Set<String> DATE = Set.of("LocalDate", "Date", "java.sql.Date");
    private static final Set<String> DATETIME = Set.of("LocalDateTime", "Timestamp", "ZonedDateTime", "OffsetDateTime", "Instant");

    private ParamSchemaBuilder() {
    }

    public static ParamSchema build(TestGenFacts f, Collection<String> sqlBindPaths) {
        Ctx c = new Ctx(f);
        Map<String, Binding> ui = uiBindings(f);
        c.used.addAll(ui.keySet());
        for (String b : sqlBindPaths) {
            c.used.add(b.contains(".") ? b.substring(b.lastIndexOf('.') + 1) : b);
        }
        List<Param> roots = new ArrayList<>();
        for (Param p : f.getParams()) {
            if (FRAMEWORK.contains(simple(p.type()))) {
                continue;
            }
            Param e = implicitSource(p);
            if (e != null && ROOT_SOURCES.contains(e.inputSource())) {
                roots.add(e);
            } else if (e == null && "NONE".equals(p.inputSource()) && p.annotations() != null && !p.annotations().isEmpty()) {
                c.warnings.add("W3:사용자 정의 바인딩 파라미터 " + p.name() + "(" + p.type() + ")은 입력 스키마에서 제외 — 필요하면 직접 추가");
            }
        }
        long complex = roots.stream().filter(p -> !scalar(p.type()) && !isMap(p.type())).count();
        for (Param p : roots) {
            String key = p.sourceName() != null && !p.sourceName().isBlank() ? p.sourceName() : p.name();
            String in = p.inputSource();
            if (isMap(p.type())) {
                Set<String> keys = new LinkedHashSet<>(ui.keySet());
                String src = "SCREEN";
                if (keys.isEmpty()) {
                    for (String b : sqlBindPaths) {
                        keys.add(b.contains(".") ? b.substring(b.lastIndexOf('.') + 1) : b);
                    }
                    src = "SQL_BIND";
                    if (!keys.isEmpty()) {
                        c.warnings.add("W3:Map 파라미터 " + key + "의 키를 화면 바인딩이 없어 SQL 바인드로 추정");
                    }
                }
                for (String k : keys) {
                    c.leaf(k, "string", "QUERY".equals(in) ? "FORM" : in, false, null, null, src, null);
                }
            } else if (scalar(p.type())) {
                c.leaf(key, type(p.type()), in, p.required(), p.annotations(), null, "SERVER", null);
            } else {
                boolean flatten = complex == 1 && ("BODY".equals(in) || "MODEL".equals(in));
                String prefix = flatten ? "" : key;
                String fqn = p.typeFqn() != null ? p.typeFqn() : p.type();
                if (!f.getTypeFields().containsKey(fqn) || f.getTypeFields().get(fqn).isEmpty()) {
                    c.warnings.add("W6:DTO " + simple(fqn) + " 필드 사실 없음(재분석 권장) — 화면·SQL 바인드로 추정");
                    Set<String> keys = new LinkedHashSet<>(ui.keySet());
                    for (String b : sqlBindPaths) {
                        keys.add(b.contains(".") ? b.substring(b.lastIndexOf('.') + 1) : b);
                    }
                    for (String k : keys) {
                        c.leaf(join(prefix, k), "string", in, false, null, null, ui.containsKey(k) ? "SCREEN" : "SQL_BIND", null);
                    }
                } else {
                    c.expand(fqn, prefix, in, 0, new HashSet<>());
                }
            }
        }
        // screen bindings: merge constraints and add screen-only keys
        for (Map.Entry<String, Binding> e : ui.entrySet()) {
            String path = c.find(e.getKey());
            Binding b = e.getValue();
            if (path == null) {
                if ("CONST".equals(b.valueSource()) || "hidden".equalsIgnoreCase(b.inputType())) {
                    continue;
                }
                if (roots.isEmpty()) {
                    c.leaf(e.getKey(), inputTypeToType(b.inputType()), "FORM", b.required(), null, null, "SCREEN", b);
                }
                continue;
            }
            c.mergeScreen(path, b);
        }
        return c.result();
    }

    /**
     * Spring's implicit binding of an unannotated handler parameter (source NONE): a simple type or
     * simple array is a request parameter, any other non-collection, non-map type a model attribute.
     * Returns the parameter unchanged when it has a source, null when it is not bound from the request
     * (unannotated Map / collection, or a parameter only a custom argument resolver binds).
     */
    static Param implicitSource(Param p) {
        if (!"NONE".equals(p.inputSource())) {
            return p;
        }
        if (p.annotations() != null && !p.annotations().isEmpty()) {
            return null;
        }
        String raw = p.type() == null ? "" : p.type().strip();
        boolean array = raw.endsWith("[]") || raw.endsWith("...");
        if (isMap(raw) || COLLECTION.contains(simple(raw))) {
            return null;
        }
        if (scalar(raw)) {
            return new Param(p.seq(), p.name(), p.type(), p.typeFqn(), "QUERY", p.sourceName(), false, p.annotations());
        }
        if (array) {
            return null;
        }
        return new Param(p.seq(), p.name(), p.type(), p.typeFqn(), "MODEL", p.sourceName(), false, p.annotations());
    }

    private static final Set<String> COLLECTION = Set.of("List", "ArrayList", "LinkedList", "Set", "HashSet", "LinkedHashSet",
            "TreeSet", "Collection", "Iterable");

    /** Bindings of the first event-bound screen call, keyed by parameter name. */
    public static Map<String, Binding> uiBindings(TestGenFacts f) {
        Map<String, Binding> out = new LinkedHashMap<>();
        for (TestGenFacts.UiCall call : f.getUiCalls()) {
            for (Binding b : call.bindings().values()) {
                if (b.paramName() == null || "param".equals(b.paramName()) && b.elementId() == null) {
                    continue;
                }
                out.putIfAbsent(b.paramName(), b);
            }
            if (!out.isEmpty()) {
                break;
            }
        }
        return out;
    }

    // ------------------------------------------------------------------ building

    private static final class Ctx {
        final TestGenFacts f;
        final Set<String> used = new HashSet<>();
        final Map<String, Map<String, Object>> props = new LinkedHashMap<>();
        final List<ParamSchema.Node> nodes = new ArrayList<>();
        final List<String> warnings = new ArrayList<>();

        Ctx(TestGenFacts f) {
            this.f = f;
        }

        void expand(String fqn, String prefix, String in, int depth, Set<String> seen) {
            if (depth >= MAX_DEPTH || !seen.add(fqn)) {
                return;
            }
            List<Field> fields = new ArrayList<>(f.getTypeFields().getOrDefault(fqn, List.of()));
            for (Field fld : fields) {
                if (nodes.size() >= MAX_NODES) {
                    return;
                }
                if (fld.typeFqn() != null && !fld.typeFqn().equals(fqn) && !used.contains(fld.key())) {
                    continue; // inherited (base VO search/paging fields): only when the SQL or the screen uses it
                }
                String path = join(prefix, fld.key());
                String t = fld.collection() ? "array" : type(fld.type());
                String target = fld.collection() ? fld.elementTypeFqn() : fld.typeFqn2();
                if (("object".equals(t) || "array".equals(t)) && target != null && f.getTypeFields().containsKey(target)
                        && !f.getTypeFields().get(target).isEmpty()) {
                    expand(target, "array".equals(t) ? path + "[0]" : path, in, depth + 1, new HashSet<>(seen));
                    continue;
                }
                if ("object".equals(t)) {
                    t = "string";
                }
                leaf(path, t, in, false, fld.annotations(), fld.comment(), "SERVER", null);
            }
        }

        void leaf(String path, String type, String in, boolean required, List<Map<String, Object>> annotations, String comment,
                  String source, Binding b) {
            if (props.containsKey(path) || nodes.size() >= MAX_NODES) {
                return;
            }
            Map<String, Object> p = new LinkedHashMap<>();
            Integer maxLen = null;
            Integer minLen = null;
            Number min = null;
            Number max = null;
            String pattern = null;
            String format = null;
            boolean req = required;
            for (Map<String, Object> a : annotations == null ? List.<Map<String, Object>>of() : annotations) {
                String name = simple(String.valueOf(a.get("name")));
                Map<?, ?> attrs = a.get("attrs") instanceof Map<?, ?> m ? m : Map.of();
                switch (name) {
                    case "NotNull", "NotBlank", "NotEmpty" -> req = true;
                    case "Size", "Length" -> {
                        maxLen = intAttr(attrs, "max", maxLen);
                        minLen = intAttr(attrs, "min", minLen);
                    }
                    case "Pattern" -> pattern = strAttr(attrs, "regexp");
                    case "Min", "DecimalMin", "Positive" -> min = "Positive".equals(name) ? Integer.valueOf(1) : numAttr(attrs, "value", min);
                    case "PositiveOrZero" -> min = 0;
                    case "Max", "DecimalMax" -> max = numAttr(attrs, "value", max);
                    case "Email" -> format = "email";
                    default -> {
                    }
                }
            }
            String label = b != null && b.label() != null ? clean(b.label()) : comment != null ? comment : null;
            String inputType = b == null ? null : b.inputType();
            if (b != null) {
                req |= b.required();
                maxLen = stricter(maxLen, b.maxLength());
            }
            String id = "P" + (nodes.size() + 1);
            nodes.add(new ParamSchema.Node(id, path, type, in, req, maxLen, minLen, min, max, pattern, format, label, source, inputType));
            p.put("type", jsonType(type));
            if ("date".equals(type) || "datetime".equals(type)) {
                p.put("format", "date".equals(type) ? "date" : "date-time");
            }
            props.put(path, p);
        }

        void mergeScreen(String path, Binding b) {
            for (int i = 0; i < nodes.size(); i++) {
                ParamSchema.Node n = nodes.get(i);
                if (!n.path().equals(path)) {
                    continue;
                }
                Integer ml = stricter(n.maxLength(), b.maxLength());
                if (n.maxLength() != null && b.maxLength() != null && !n.maxLength().equals(b.maxLength())) {
                    warnings.add("W3:" + path + " 최대 길이 서버(" + n.maxLength() + ")·화면(" + b.maxLength() + ") 불일치 — 작은 값 사용");
                }
                String label = n.label() != null ? n.label() : b.label() == null ? null : clean(b.label());
                String t = n.type();
                if ("string".equals(t) && b.inputType() != null && b.inputType().toLowerCase(Locale.ROOT).matches("date|number")) {
                    t = inputTypeToType(b.inputType());
                }
                nodes.set(i, new ParamSchema.Node(n.id(), n.path(), t, n.in(), n.required() || b.required(), ml, n.minLength(),
                        n.minimum(), n.maximum(), n.pattern(), n.format(), label, n.source(), b.inputType()));
                return;
            }
        }

        String find(String key) {
            if (props.containsKey(key)) {
                return key;
            }
            for (String p : props.keySet()) {
                String last = p.contains(".") ? p.substring(p.lastIndexOf('.') + 1) : p;
                if (last.equals(key)) {
                    return p;
                }
            }
            return null;
        }

        ParamSchema result() {
            Map<String, Object> schema = new LinkedHashMap<>();
            schema.put("$schema", "https://json-schema.org/draft/2020-12/schema");
            schema.put("type", "object");
            Map<String, Object> properties = new LinkedHashMap<>();
            List<String> required = new ArrayList<>();
            for (ParamSchema.Node n : nodes) {
                Map<String, Object> p = new LinkedHashMap<>(props.get(n.path()));
                p.put("type", jsonType(n.type()));
                if (n.maxLength() != null) {
                    p.put("maxLength", n.maxLength());
                }
                if (n.minLength() != null) {
                    p.put("minLength", n.minLength());
                }
                if (n.minimum() != null) {
                    p.put("minimum", n.minimum());
                }
                if (n.maximum() != null) {
                    p.put("maximum", n.maximum());
                }
                if (n.pattern() != null) {
                    p.put("pattern", n.pattern());
                }
                if (n.format() != null) {
                    p.put("format", n.format());
                }
                if (n.label() != null) {
                    p.put("title", n.label());
                }
                p.put("x-id", n.id());
                p.put("x-in", n.in());
                p.put("x-source", n.source());
                if (n.inputType() != null) {
                    p.put("x-input-type", n.inputType());
                }
                properties.put(n.path(), p);
                if (n.required()) {
                    required.add(n.path());
                }
            }
            schema.put("properties", properties);
            if (!required.isEmpty()) {
                schema.put("required", required);
            }
            schema.put("additionalProperties", true);
            return new ParamSchema(schema, nodes, warnings);
        }
    }

    // ------------------------------------------------------------------ helpers

    static String join(String prefix, String key) {
        return prefix == null || prefix.isEmpty() ? key : prefix + "." + key;
    }

    static String simple(String type) {
        if (type == null) {
            return "";
        }
        String t = type.replaceAll("<.*$", "").replace("[]", "").strip();
        return t.contains(".") ? t.substring(t.lastIndexOf('.') + 1) : t;
    }

    static boolean isMap(String type) {
        String s = simple(type);
        return s.endsWith("Map") || "Properties".equals(s);
    }

    static boolean scalar(String type) {
        String s = simple(type);
        return !"object".equals(type(type)) || "String".equals(s);
    }

    static String type(String javaType) {
        if (javaType == null) {
            return "string";
        }
        String raw = javaType.replaceAll("\\s+", "");
        if (raw.endsWith("[]") && !"byte[]".equals(raw) && !"char[]".equals(raw) || raw.matches("^(List|Set|Collection|ArrayList)<.*")) {
            return "array";
        }
        String s = simple(raw);
        if ("String".equals(s) || "char".equals(s) || "Character".equals(s) || "CharSequence".equals(s) || "UUID".equals(s)
                || "MultipartFile".equals(s)) {
            return "string";
        }
        if (INTEGER.contains(s)) {
            return "integer";
        }
        if (NUMBER.contains(s)) {
            return "number";
        }
        if ("boolean".equals(s) || "Boolean".equals(s)) {
            return "boolean";
        }
        if (DATE.contains(s) || raw.endsWith("java.sql.Date")) {
            return "date";
        }
        if (DATETIME.contains(s)) {
            return "datetime";
        }
        return "object";
    }

    static String inputTypeToType(String inputType) {
        if (inputType == null) {
            return "string";
        }
        return switch (inputType.toLowerCase(Locale.ROOT)) {
            case "number", "range" -> "integer";
            case "date" -> "date";
            case "datetime-local" -> "datetime";
            case "checkbox" -> "boolean";
            default -> "string";
        };
    }

    static String jsonType(String type) {
        return switch (type) {
            case "date", "datetime" -> "string";
            default -> type;
        };
    }

    static Integer stricter(Integer a, Integer b) {
        if (a == null) {
            return b;
        }
        return b == null ? a : Math.min(a, b);
    }

    private static Integer intAttr(Map<?, ?> attrs, String key, Integer dflt) {
        String v = strAttr(attrs, key);
        try {
            return v == null ? dflt : Integer.valueOf(v.replace("_", "").replaceAll("[lL]$", ""));
        } catch (NumberFormatException e) {
            return dflt;
        }
    }

    private static Number numAttr(Map<?, ?> attrs, String key, Number dflt) {
        String v = strAttr(attrs, key);
        try {
            if (v == null) {
                return dflt;
            }
            String n = v.replace("_", "").replaceAll("[lLdDfF]$", "");
            return n.contains(".") ? Double.valueOf(n) : Long.valueOf(n);
        } catch (NumberFormatException e) {
            return dflt;
        }
    }

    static String strAttr(Map<?, ?> attrs, String key) {
        Object v = attrs.get(key);
        if (v == null && "value".equals(key)) {
            v = attrs.get("");
        }
        if (v instanceof List<?> l) {
            v = l.isEmpty() ? null : l.get(0);
        }
        return v == null ? null : String.valueOf(v).replaceAll("^\"|\"$", "");
    }

    static String clean(String label) {
        String s = label.replaceAll("[*:：]", "").strip();
        return s.isEmpty() || s.matches("\\?+") ? null : s;
    }
}
