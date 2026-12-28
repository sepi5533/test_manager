package com.testmanager.analyzer.impact;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * From the changes of a RUN to what has to be verified again (impact analysis 5장·6장). Pure: the caller loads the RUN's
 * graph (methods, calls, SQL, tables, flows, scenarios) and the changes, and stores the items.
 *
 * <p>Rules: CHG the changed object itself (A); R1 callers, backwards over the calls (1 step B, more C); R2 the base RUN's
 * callers of a removed or re-signed method (A); R3 the supertype methods a changed method
 * overrides (MEDIUM; a RUN without inheritance facts: abstract methods of the same signature, one implementation MEDIUM, several LOW); R4 the methods using a changed SQL (A); R5 SQL reading a table a
 * changed SQL writes (C); R7 entry points reached (B, C from class level changes); R8 flows with a changed method or SQL
 * as a step (B); R12 scenarios, test cases and confirmed user flows of those flows; CLS methods of a class changed outside
 * its method bodies (B, only when the base RUN has no member keys); MBR the methods using a changed member: constructor
 * calls of a record whose components changed, readers of a removed / changed component, field, constant or enum constant (A),
 * the methods of a type whose declaration changed (B), the APIs taking the type as input (C, D when a member was only
 * added); CFG changed settings keys (D); HUB methods with too many callers are not expanded (D).
 */
public final class ImpactPropagator {

    public record Method(long id, String key, String name, String file, Integer line, String entry, boolean abstractMethod) {
    }

    /** A call edge: caller → callee. conf HIGH (resolved), MEDIUM (inferred), LOW (one of several candidates). */
    public record Call(long caller, long callee, String conf) {
    }

    public record Sql(long id, String key, String type, String file, Integer line) {
    }

    public record Flow(long id, long entryMethodId, String flowKeyHash) {
    }

    /** id and tcIds are the text keys of the test assets (CPCL_001, CPCL_CPCL_001_CASE_01): kept in the item key, never in OBJ_ID. */
    public record Scenario(String id, String flowKeyHash, String name, List<String> tcIds, List<String> tcNames) {
    }

    public record UserFlow(long id, String flowKeyHash, int version, String title) {
    }

    /**
     * A use of a type member by a method: NEW constructor call, FIELD field / constant / enum constant, MREF method reference,
     * CALL a call with no project method behind it (record component and Lombok accessors). argc: arguments, null unknown.
     */
    public record Ref(long methodId, String kind, String member, Integer argc) {
    }

    /** Uses of the types with a MEMBER change: type FQN → uses; type FQN → methods taking it as a parameter. */
    public record Members(Map<String, List<Ref>> refsOfType, Map<String, List<Long>> paramUsers) {
        public static final Members EMPTY = new Members(Map.of(), Map.of());
    }

    /** The RUN's graph. baseCallers: removed / re-signed method key → caller method keys in the base RUN.
     *  overrides: method → the supertype methods it overrides; null when the RUN was analyzed without them. */
    public record Graph(Map<Long, Method> methods, List<Call> calls, Map<Long, Sql> sqls, Map<Long, List<Long>> methodsOfSql,
                        Map<Long, List<SqlTableExtractor.Use>> tablesOfSql, Map<Long, Flow> flows, Map<Long, List<Long>> flowsOfMethod,
                        Map<Long, List<Long>> flowsOfSql, List<Scenario> scenarios, List<UserFlow> userFlows,
                        Map<String, List<String>> baseCallers, Map<String, List<String>> baseSqlMethods, Members members,
                        Map<Long, List<Long>> overrides) {

        public Graph(Map<Long, Method> methods, List<Call> calls, Map<Long, Sql> sqls, Map<Long, List<Long>> methodsOfSql,
                     Map<Long, List<SqlTableExtractor.Use>> tablesOfSql, Map<Long, Flow> flows, Map<Long, List<Long>> flowsOfMethod,
                     Map<Long, List<Long>> flowsOfSql, List<Scenario> scenarios, List<UserFlow> userFlows,
                     Map<String, List<String>> baseCallers, Map<String, List<String>> baseSqlMethods) {
            this(methods, calls, sqls, methodsOfSql, tablesOfSql, flows, flowsOfMethod, flowsOfSql, scenarios, userFlows, baseCallers,
                    baseSqlMethods, Members.EMPTY, null);
        }
    }

    /** A change of TB_CHG_ITEM (SOURCE origin only). baseKey: the object's key in the base RUN (moved / re-signed method). */
    public record Change(long chgId, String domain, String objType, String changeType, String objName, String objKey,
                         Long objId, String file, String detail, String baseKey) {
    }

    public record Item(String domain, String objType, String level, String conf, String name, String key, Long objId, int distance,
                       String rule, String reason, String path, long causeChgId, String causeName, int causeCount, String file,
                       Integer line, Map<String, Object> detail) {
    }

    public record Options(int maxDepth, int hubCallers, double massChangeRatio, int maxItems) {
        public static Options defaults() {
            return new Options(8, 50, 0.3, 50_000);
        }
    }

    /** causes: every change that reaches an item, by {@link #ref}; the item itself names the strongest one. */
    public record Result(List<Item> items, List<String> notes, Map<String, Set<Long>> causes) {
    }

    static String ref(Item i) {
        return i.objType() + "|" + i.key();
    }

    private static final String LEVELS = "ABCD";
    private static final String CONFS = "HIGH MEDIUM LOW";

    private final Graph g;
    private final Options o;
    private final Map<Long, List<Call>> callersOf = new HashMap<>();
    private final Map<Long, List<long[]>> abstractsOf = new HashMap<>(); // method id → {id of the method it implements, 1 MEDIUM or more LOW}
    private final Map<String, Long> idByKey = new HashMap<>();
    private final Map<String, Item> items = new LinkedHashMap<>();
    private final Map<String, Set<Long>> causes = new HashMap<>();
    private final List<String> notes = new ArrayList<>();
    private final Set<Long> hubsNoted = new HashSet<>();
    private final Set<Long> seedHubsNoted = new HashSet<>();

    private ImpactPropagator(Graph g, Options o) {
        this.g = g;
        this.o = o;
        for (Call c : g.calls()) {
            callersOf.computeIfAbsent(c.callee(), k -> new ArrayList<>()).add(c);
        }
        for (Method m : g.methods().values()) {
            idByKey.put(m.key(), m.id());
        }
        implementations();
    }

    public static Result propagate(Graph g, List<Change> changes, Options o) {
        ImpactPropagator p = new ImpactPropagator(g, o);
        p.run(changes);
        List<Item> out = new ArrayList<>(p.items.values());
        out.replaceAll(i -> p.withCauses(i));
        out.sort(Comparator.comparing(Item::level).thenComparing(i -> CONFS.indexOf(i.conf())).thenComparing(Item::distance)
                .thenComparing(Item::objType).thenComparing(Item::key));
        if (out.size() > o.maxItems()) {
            p.notes.add("영향 대상이 " + out.size() + "건이라 앞의 " + o.maxItems() + "건만 저장 (등급·신뢰도 순)");
            out = new ArrayList<>(out.subList(0, o.maxItems()));
        }
        return new Result(out, p.notes, p.causes);
    }

    // ------------------------------------------------------------------ seeds

    /** A method to walk backwards from: the level it starts at, the path so far and the change it came from. */
    private record Seed(long methodId, String level, int distance, String conf, String path, Change cause, String rule) {
    }

    private void run(List<Change> changes) {
        List<Seed> seeds = new ArrayList<>();
        Set<Long> changedSqls = new HashSet<>();
        long methodChanges = changes.stream().filter(c -> "METHOD".equals(c.objType())).count();
        int depth = o.maxDepth();
        if (!g.methods().isEmpty() && methodChanges > g.methods().size() * o.massChangeRatio()) {
            depth = 1;
            notes.add("메서드 " + methodChanges + "개가 바뀌어(전체의 " + Math.round(methodChanges * 100.0 / g.methods().size())
                    + "%) 2단계 이상 떨어진 호출자는 따라가지 않음: 전체 회귀 테스트 권고");
        }
        for (Change c : changes) {
            switch (c.objType()) {
                case "METHOD" -> methodSeeds(c, seeds);
                case "ENTRY" -> entryChange(c);
                case "SQL" -> {
                    sqlSeeds(c, seeds);
                    if (c.objId() != null) {
                        changedSqls.add(c.objId());
                    }
                }
                case "CLASS" -> classSeeds(c, seeds);
                case "MEMBER" -> memberSeeds(c, seeds);
                case "CONFIG" -> put(item(c.domain(), "CONFIG", "D", "HIGH", c.objName(), c.objKey(), null, 0, "CFG",
                        c.detail() + ": 이 키를 쓰는 코드(@Value 등)는 자동으로 찾지 않음, 사용처 확인", c.objName(), c, c.file(), null, null));
                default -> {
                    // FILE: covered by its methods and SQL (backend); screen files are phase 3
                }
            }
        }
        for (Seed s : seeds) {
            walk(s, depth);
        }
        flows(seeds, changedSqls);
        tables(changes, changedSqls);
    }

    private void methodSeeds(Change c, List<Seed> seeds) {
        Method m = c.objId() == null ? null : g.methods().get(c.objId());
        String what = switch (c.changeType()) {
            case "ADDED" -> "추가된 메서드";
            case "MOVED" -> "이동한 메서드";
            case "SIGNATURE_CHANGED" -> "시그니처가 바뀐 메서드";
            default -> "본문이 바뀐 메서드";
        };
        if (m != null) {
            put(methodItem(m, "A", "HIGH", 0, "CHG", what + ": 동작 확인", m.name(), c));
            seeds.add(new Seed(m.id(), "A", 0, "HIGH", m.name(), c, "R1"));
        }
        if ("REMOVED".equals(c.changeType()) || "SIGNATURE_CHANGED".equals(c.changeType()) || "MOVED".equals(c.changeType())) {
            String oldKey = c.baseKey() != null ? c.baseKey() : c.objKey();
            for (String callerKey : g.baseCallers().getOrDefault(oldKey, List.of())) {
                Long id = idByKey.get(callerKey);
                Method caller = id == null ? null : g.methods().get(id);
                if (caller != null && (m == null || caller.id() != m.id())) {
                    String reason = "REMOVED".equals(c.changeType()) ? "삭제된 메서드 " + c.objName() + "를 기준 회차에서 부르던 곳: 호출부 수정 여부 확인"
                            : "시그니처·위치가 바뀐 " + c.objName() + "를 기준 회차에서 부르던 곳: 호출부 확인";
                    put(methodItem(caller, "A", "HIGH", 1, "R2", reason, c.objName() + " ← " + caller.name(), c));
                    seeds.add(new Seed(caller.id(), "A", 1, "HIGH", c.objName() + " ← " + caller.name(), c, "R1"));
                }
            }
        }
    }

    private void entryChange(Change c) {
        Method m = c.objId() == null ? null : g.methods().get(c.objId());
        if (m == null) {
            return; // removed entry: the screens calling it are phase 3 (화면↔백엔드 연결 위험)
        }
        put(entryItem(m, "A", "HIGH", 0, "CHG", "진입점이 " + ("ADDED".equals(c.changeType()) ? "추가됨" : "바뀜") + " (" + c.detail()
                + "): API 호출 화면·외부 연계 확인", m.name(), c));
    }

    private void sqlSeeds(Change c, List<Seed> seeds) {
        Sql s = c.objId() == null ? null : g.sqls().get(c.objId());
        if (s != null) {
            put(item("BACKEND", "SQL", "A", "HIGH", s.key(), s.key(), s.id(), 0, "CHG",
                    ("ADDED".equals(c.changeType()) ? "추가된 SQL" : "바뀐 SQL") + ": 결과·DB 반영 확인", s.key(), c, s.file(), s.line(), null));
            for (Long mid : g.methodsOfSql().getOrDefault(s.id(), List.of())) {
                Method m = g.methods().get(mid);
                if (m != null) {
                    String path = s.key() + " ← " + m.name();
                    put(methodItem(m, "A", "HIGH", 1, "R4", "바뀐 SQL " + s.key() + "를 실행하는 메서드", path, c));
                    seeds.add(new Seed(m.id(), "A", 1, "HIGH", path, c, "R1"));
                }
            }
        } else if ("REMOVED".equals(c.changeType())) {
            for (String key : g.baseSqlMethods().getOrDefault(c.objKey(), List.of())) {
                Long id = idByKey.get(key);
                Method m = id == null ? null : g.methods().get(id);
                if (m != null) {
                    String path = c.objKey() + " ← " + m.name();
                    put(methodItem(m, "A", "HIGH", 1, "R4", "삭제된 SQL " + c.objKey() + "를 기준 회차에서 실행하던 메서드: 매퍼 호출 확인", path, c));
                    seeds.add(new Seed(m.id(), "A", 1, "HIGH", path, c, "R1"));
                }
            }
        }
    }

    private void classSeeds(Change c, List<Seed> seeds) {
        for (Method m : g.methods().values()) {
            if (c.file() != null && c.file().equals(m.file())) {
                String path = c.objName() + " (클래스 수준) ← " + m.name();
                put(methodItem(m, "B", "MEDIUM", 1, "CLS", "클래스의 필드·상수·어노테이션 등이 바뀜: 이 메서드의 동작 확인", path, c));
                seeds.add(new Seed(m.id(), "B", 1, "MEDIUM", path, c, "R1"));
            }
        }
    }

    // ------------------------------------------------------------------ MBR: member level changes

    private void memberSeeds(Change c, List<Seed> seeds) {
        String kind = ChangeDetector.part(c.objKey(), 0);
        String type = ChangeDetector.part(c.objKey(), 1);
        String name = ChangeDetector.part(c.objKey(), 2);
        String ct = c.changeType();
        boolean added = "ADDED".equals(ct);
        List<Ref> refs = g.members().refsOfType().getOrDefault(type, List.of());
        String label = ChangeDetector.typeName(type);
        switch (kind) {
            case "COMP" -> {
                // the constructor calls must pass one argument more / less: a compile fix, not a change of behavior, so their
                // callers are not walked (once fixed, the next RUN sees the method's body change and propagates it)
                users(c, null, refs, r -> "NEW".equals(r.kind()), "A",
                        (added ? "레코드 " + label + "에 항목 " + name + " 추가: 생성자 호출(new)에 인자 추가 필요"
                                : "레코드 " + label + "의 항목 " + name + (("REMOVED".equals(ct)) ? " 삭제" : " 변경") + ": 생성자 호출(new) 인자 수정 필요")
                                + " (호출부만 고치면 됨, 고친 뒤 다음 분석에서 그 메서드 변경으로 다시 전파)");
                if (!added) {
                    // r.kind() outside, kind inside the record (a field read), Request::kind
                    users(c, seeds, refs, r -> name.equals(r.member()) && !"NEW".equals(r.kind())
                                    && (r.argc() == null || r.argc() == 0), "A",
                            "레코드 항목 " + label + "." + name + "()을 읽는 곳: " + ("REMOVED".equals(ct) ? "읽기 코드 수정 필요" : "타입 변경 반영 확인"));
                }
                inputApis(c, type, added);
            }
            case "SHAPE" -> users(c, null, refs, r -> "NEW".equals(r.kind()), "A",
                    "레코드 " + label + "의 항목 순서·타입이 바뀜: 생성자 호출(new) 인자 순서 확인");
            case "FIELD" -> {
                if (!added) {
                    Set<String> names = accessorNames(name);
                    users(c, seeds, refs, r -> "FIELD".equals(r.kind()) ? name.equals(r.member()) : !"NEW".equals(r.kind()) && names.contains(r.member()),
                            "A", "필드 " + label + "." + name + (("REMOVED".equals(ct)) ? "가 삭제됨" : "의 선언(타입·초기값·어노테이션)이 바뀜")
                                    + ": 이 필드(또는 getter·setter)를 쓰는 메서드 확인");
                }
                inputApis(c, type, added);
            }
            case "ENUM" -> {
                if (added) {
                    users(c, null, refs, r -> "FIELD".equals(r.kind()), "C",
                            "enum " + label + "에 상수 " + name + " 추가: 이 enum으로 분기(switch·if)하는 곳에 새 값 처리가 필요한지 확인");
                } else {
                    users(c, seeds, refs, r -> "FIELD".equals(r.kind()) && name.equals(r.member()), "A",
                            "enum 상수 " + label + "." + name + (("REMOVED".equals(ct)) ? " 삭제" : " 변경") + ": 이 상수를 쓰는 곳 확인");
                }
            }
            case "CTOR" -> {
                if (!added) {
                    Integer argc = argc(name);
                    // a removed constructor: a compile fix at the calls; a changed one: the objects they build behave differently
                    int n = users(c, "REMOVED".equals(ct) ? null : seeds, refs,
                            r -> "NEW".equals(r.kind()) && (argc == null || r.argc() == null || argc.equals(r.argc())), "A",
                            "생성자 " + label + name + (("REMOVED".equals(ct)) ? " 삭제" : " 변경") + ": 이 생성자로 객체를 만드는 곳 확인");
                    if (n == 0) { // a bean built by the container: its fields are set there, its methods use them
                        typeMethods(c, seeds, type, "생성자 " + label + name + "가 바뀜 (스프링 빈 등 직접 생성하지 않는 클래스): 이 클래스의 메서드 동작 확인");
                    }
                }
            }
            case "TYPE" -> {
                if ("MODIFIED".equals(ct)) {
                    typeMethods(c, seeds, type, "클래스 " + label + "의 선언(어노테이션·상속·구현)이 바뀜: 이 클래스의 메서드 동작 확인");
                }
            }
            case "INIT", "OTHER" -> typeMethods(c, seeds, type, label + "의 " + ChangeDetector.MEMBER_KINDS.get(kind) + "이 바뀜: 이 클래스의 메서드 동작 확인");
            default -> {
                // IMPORT, AMEM: listed as changes only (an import alone, an annotation's attribute: no use is tracked)
            }
        }
    }

    /** The methods with a use matching the filter: an item at the level, and a seed to walk on (seeds null: not walked). */
    private int users(Change c, List<Seed> seeds, List<Ref> refs, java.util.function.Predicate<Ref> filter, String level, String reason) {
        Set<Long> done = new HashSet<>();
        for (Ref r : refs) {
            Method m = filter.test(r) ? g.methods().get(r.methodId()) : null;
            if (m == null || !done.add(m.id())) {
                continue;
            }
            String path = c.objName() + " ← " + m.name();
            if (m.entry() != null) {
                put(entryItem(m, level, "HIGH", 1, "MBR", reason + " (API 메서드)", path, c));
            } else {
                put(methodItem(m, level, "HIGH", 1, "MBR", reason, path, c));
            }
            if (seeds != null) {
                seeds.add(new Seed(m.id(), level, 1, "HIGH", path, c, "R1"));
            }
        }
        return done.size();
    }

    /** The methods of the type (CLS scoped to one type instead of the whole file). */
    private void typeMethods(Change c, List<Seed> seeds, String type, String reason) {
        for (Method m : g.methods().values()) {
            if (m.key().startsWith(type + "#")) {
                String path = c.objName() + " ← " + m.name();
                put(methodItem(m, "B", "MEDIUM", 1, "MBR", reason, path, c));
                seeds.add(new Seed(m.id(), "B", 1, "MEDIUM", path, c, "R1"));
            }
        }
    }

    /** APIs taking the type as input (request body, form object): D when a member was only added, else C. Not walked. */
    private void inputApis(Change c, String type, boolean added) {
        for (Long id : g.members().paramUsers().getOrDefault(type, List.of())) {
            Method m = g.methods().get(id);
            if (m != null && m.entry() != null) {
                put(entryItem(m, added ? "D" : "C", "MEDIUM", 1, "MBR", (added
                        ? "요청 형식(" + ChangeDetector.typeName(type) + ")에 항목 추가: 기존 화면은 그대로 동작, 새 항목을 보내는 화면만 확인"
                        : "요청 형식(" + ChangeDetector.typeName(type) + ")의 항목이 바뀜: 이 API를 부르는 화면의 요청 값 확인"), c.objName() + " ← " + m.name(), c));
            }
        }
    }

    /** name → name, getName, isName, setName (Lombok accessors and record component accessor). */
    static Set<String> accessorNames(String field) {
        String cap = field.isEmpty() ? field : Character.toUpperCase(field.charAt(0)) + field.substring(1);
        return Set.of(field, "get" + cap, "is" + cap, "set" + cap);
    }

    /** "(String,int)" → 2, "()" → 0, "(compact)" or unknown → null. */
    static Integer argc(String ctorName) {
        if (!ctorName.startsWith("(") || "(compact)".equals(ctorName)) {
            return null;
        }
        String in = ctorName.substring(1, ctorName.length() - 1).strip();
        if (in.isEmpty()) {
            return 0;
        }
        int depth = 0;
        int n = 1;
        for (char ch : in.toCharArray()) {
            if (ch == '<') {
                depth++;
            } else if (ch == '>') {
                depth--;
            } else if (ch == ',' && depth == 0) {
                n++;
            }
        }
        return n;
    }

    // ------------------------------------------------------------------ R1 / R3 / R7: backwards over the calls

    private record Node(long id, int distance, String conf, String path) {
    }

    private void walk(Seed s, int maxDepth) {
        Deque<Node> q = new ArrayDeque<>();
        Set<Long> seen = new HashSet<>();
        q.add(new Node(s.methodId(), s.distance(), s.conf(), s.path()));
        seen.add(s.methodId());
        while (!q.isEmpty()) {
            Node n = q.poll();
            Method m = g.methods().get(n.id());
            if (m == null) {
                continue;
            }
            if (m.entry() != null) {
                boolean self = n.distance() == s.distance();
                String level = self && "A".equals(s.level()) ? "A" : "A".equals(s.level()) ? "B" : "C";
                put(entryItem(m, level, n.conf(), n.distance(), self ? "CHG" : "R7",
                        (self ? "API 메서드 자체가 바뀜: " : "변경이 닿는 API: ") + m.entry() + " 호출 결과 확인", n.path(), s.cause()));
                continue; // an entry point is where the path ends
            }
            if (n.distance() - s.distance() >= maxDepth) {
                continue;
            }
            List<Node> next = new ArrayList<>();
            for (Call c : callersOf.getOrDefault(m.id(), List.of())) {
                Method caller = g.methods().get(c.caller());
                if (caller != null) {
                    next.add(new Node(caller.id(), n.distance() + 1, weaker(n.conf(), c.conf()), n.path() + " ← " + caller.name()));
                }
            }
            // R3: callers that call the abstract method this one implements
            for (long[] a : abstractsOf.getOrDefault(m.id(), List.of())) {
                Method abs = g.methods().get(a[0]);
                if (abs == null) {
                    continue;
                }
                String conf = a[1] == 1 ? "MEDIUM" : "LOW";
                for (Call c : callersOf.getOrDefault(abs.id(), List.of())) {
                    Method caller = g.methods().get(c.caller());
                    if (caller != null) {
                        next.add(new Node(caller.id(), n.distance() + 1, weaker(weaker(n.conf(), conf), c.conf()),
                                n.path() + " ⇐ " + abs.name() + " ← " + caller.name()));
                    }
                }
            }
            long fresh = next.stream().filter(x -> !seen.contains(x.id())).map(Node::id).distinct().count();
            if (fresh > o.hubCallers() && n.distance() == s.distance() && seedHubsNoted.add(m.id())) {
                notes.add("공통 메서드 " + m.name() + "가 바뀜 (호출하는 곳 " + fresh + "곳): 영향 범위가 넓어 전체 회귀 테스트 권고");
            }
            if (fresh > o.hubCallers() && n.distance() > s.distance()) {
                if (hubsNoted.add(m.id())) {
                    String note = "호출하는 곳이 " + fresh + "곳이라 더 따라가지 않음: 공통 기능 회귀 테스트 권고";
                    Item cur = items.get("METHOD|" + m.key());
                    if (cur != null) { // keep its level, say why its callers are missing
                        items.put("METHOD|" + m.key(), new Item(cur.domain(), cur.objType(), cur.level(), cur.conf(), cur.name(), cur.key(),
                                cur.objId(), cur.distance(), cur.rule(), cur.reason() + " · " + note, cur.path(), cur.causeChgId(),
                                cur.causeName(), cur.causeCount(), cur.file(), cur.line(), cur.detail()));
                    } else {
                        put(methodItem(m, "D", n.conf(), n.distance(), "HUB", note, n.path(), s.cause()));
                    }
                }
                continue;
            }
            for (Node x : next) {
                if (seen.add(x.id())) {
                    Method caller = g.methods().get(x.id());
                    if (caller.entry() == null) {
                        int step = x.distance() - s.distance();
                        String level = "A".equals(s.level()) && step == 1 ? "B" : "C";
                        String rule = x.path().contains(" ⇐ ") ? "R3" : "R1";
                        put(methodItem(caller, level, x.conf(), x.distance(), rule,
                                (step == 1 ? "바뀐 메서드를 바로 호출" : "호출 경로로 " + step + "단계 떨어져 있음") + ": 동작 확인", x.path(), s.cause()));
                    }
                    q.add(x);
                }
            }
        }
    }

    /** The methods each method implements: as declared, else guessed from the same signature as an abstract method. */
    private void implementations() {
        if (g.overrides() != null) {
            g.overrides().forEach((m, supers) -> supers.forEach(s -> abstractsOf.computeIfAbsent(m, k -> new ArrayList<>()).add(new long[] {s, 1})));
            return;
        }
        Map<String, List<Method>> abstracts = new HashMap<>();
        Map<String, List<Method>> concretes = new HashMap<>();
        for (Method m : g.methods().values()) {
            int h = m.key().indexOf('#');
            if (h < 0) {
                continue;
            }
            String sig = m.key().substring(h + 1);
            if (sig.endsWith("()")) {
                continue; // run(), get(), close(): too common to pair by signature alone
            }
            (m.abstractMethod() ? abstracts : concretes).computeIfAbsent(sig, k -> new ArrayList<>()).add(m);
        }
        for (Map.Entry<String, List<Method>> e : abstracts.entrySet()) {
            List<Method> impls = concretes.getOrDefault(e.getKey(), List.of());
            for (Method impl : impls) {
                for (Method abs : e.getValue()) {
                    abstractsOf.computeIfAbsent(impl.id(), k -> new ArrayList<>()).add(new long[] {abs.id(), impls.size()});
                }
            }
        }
    }

    // ------------------------------------------------------------------ R8 / R12: flows, scenarios, test cases

    private void flows(List<Seed> seeds, Set<Long> changedSqls) {
        Map<Long, Seed> byFlow = new LinkedHashMap<>();
        Map<Long, Set<Long>> reaching = new HashMap<>(); // flow → all changes in its steps
        for (Seed s : seeds) {
            for (Long f : g.flowsOfMethod().getOrDefault(s.methodId(), List.of())) {
                reaching.computeIfAbsent(f, k -> new HashSet<>()).add(s.cause().chgId());
                Seed cur = byFlow.get(f);
                if (cur == null || LEVELS.indexOf(s.level()) < LEVELS.indexOf(cur.level())) {
                    byFlow.put(f, s);
                }
            }
        }
        Map<Long, Change> sqlCause = new HashMap<>();
        for (Item i : items.values()) {
            if ("SQL".equals(i.objType()) && "CHG".equals(i.rule()) && i.objId() != null) {
                sqlCause.put(i.objId(), changeOf(i));
            }
        }
        for (Long sid : changedSqls) {
            for (Long f : g.flowsOfSql().getOrDefault(sid, List.of())) {
                Sql sql = g.sqls().get(sid);
                Change cause = sqlCause.get(sid);
                if (cause == null) {
                    continue;
                }
                reaching.computeIfAbsent(f, k -> new HashSet<>()).add(cause.chgId());
                byFlow.putIfAbsent(f, new Seed(-1, "A", 1, "HIGH", sql.key(), cause, "R8"));
            }
        }
        Map<String, List<Scenario>> scen = new HashMap<>();
        for (Scenario s : g.scenarios()) {
            scen.computeIfAbsent(s.flowKeyHash(), k -> new ArrayList<>()).add(s);
        }
        Map<String, List<UserFlow>> ufs = new HashMap<>();
        for (UserFlow u : g.userFlows()) {
            ufs.computeIfAbsent(u.flowKeyHash(), k -> new ArrayList<>()).add(u);
        }
        for (Map.Entry<Long, Seed> e : byFlow.entrySet()) {
            Flow f = g.flows().get(e.getKey());
            Method entry = f == null ? null : g.methods().get(f.entryMethodId());
            if (entry == null) {
                continue;
            }
            Seed s = e.getValue();
            Set<Long> all = reaching.get(e.getKey());
            String level = "A".equals(s.level()) ? "B" : "C";
            String path = s.path() + " … " + entry.name();
            Map<String, Object> d = new LinkedHashMap<>();
            d.put("flowId", f.id());
            d.put("flowKeyHash", f.flowKeyHash());
            put(withDetail(entryItem(entry, level, "HIGH", s.distance() + 1, "R8",
                    "흐름 단계에 바뀐 메서드·SQL이 있음: " + entry.entry() + " 흐름 확인", path, s.cause()), d), all);
            for (Scenario sc : scen.getOrDefault(f.flowKeyHash(), List.of())) {
                put(item("BACKEND", "SCENARIO", level, "HIGH", sc.name(), "SCENARIO:" + sc.id(), null, s.distance() + 2, "R12",
                        "영향받는 흐름의 시나리오: 재검증(STALE) 후보", path + " … 시나리오", s.cause(), null, null, d), all);
                for (int i = 0; i < sc.tcIds().size(); i++) {
                    String tc = sc.tcIds().get(i);
                    put(item("BACKEND", "TC", level, "HIGH", sc.tcNames().get(i), "TC:" + tc, null, s.distance() + 3, "R12",
                            "영향받는 흐름의 테스트 케이스: 회귀 테스트 대상", path + " … " + sc.name(), s.cause(), null, null, d), all);
                }
            }
            for (UserFlow u : ufs.getOrDefault(f.flowKeyHash(), List.of())) {
                put(item("BACKEND", "USER_FLOW", level, "HIGH", u.title() + " v" + u.version(), "UFLOW:" + u.id(), u.id(), s.distance() + 2,
                        "R12", "확정된 사용자 흐름의 원본 흐름이 바뀜: 재기준화 권고", path, s.cause(), null, null, d), all);
            }
        }
    }

    // ------------------------------------------------------------------ R5: tables

    private void tables(List<Change> changes, Set<Long> changedSqls) {
        Map<String, List<Long>> readers = new HashMap<>();
        for (Map.Entry<Long, List<SqlTableExtractor.Use>> e : g.tablesOfSql().entrySet()) {
            for (SqlTableExtractor.Use u : e.getValue()) {
                if ("READ".equals(u.access())) {
                    readers.computeIfAbsent(u.table(), k -> new ArrayList<>()).add(e.getKey());
                }
            }
        }
        Map<Long, Change> causeOf = new HashMap<>();
        for (Change c : changes) {
            if ("SQL".equals(c.objType()) && c.objId() != null) {
                causeOf.put(c.objId(), c);
            }
        }
        for (Long sid : changedSqls) {
            Sql s = g.sqls().get(sid);
            Change cause = causeOf.get(sid);
            if (s == null || cause == null) {
                continue;
            }
            for (SqlTableExtractor.Use u : g.tablesOfSql().getOrDefault(sid, List.of())) {
                boolean write = "WRITE".equals(u.access());
                put(item("BACKEND", "TABLE", "B", "HIGH", u.table(), "TABLE:" + u.table(), null, 1, "R5",
                        (write ? "바뀐 SQL이 등록·수정·삭제하는 테이블" : "바뀐 SQL이 조회하는 테이블") + ": 데이터 확인", s.key() + " … " + u.table(),
                        cause, null, null, null));
                if (!write) {
                    continue;
                }
                for (Long rid : readers.getOrDefault(u.table(), List.of())) {
                    Sql r = g.sqls().get(rid);
                    if (r != null && !changedSqls.contains(rid)) {
                        put(item("BACKEND", "SQL", "C", "MEDIUM", r.key(), r.key(), r.id(), 2, "R5",
                                "바뀐 SQL이 쓰는 테이블 " + u.table() + "를 조회: 조회 결과 확인", s.key() + " … " + u.table() + " … " + r.key(),
                                cause, r.file(), r.line(), null));
                    }
                }
            }
        }
    }

    // ------------------------------------------------------------------ items

    private Item methodItem(Method m, String level, String conf, int distance, String rule, String reason, String path, Change c) {
        return item("BACKEND", "METHOD", level, conf, m.name(), m.key(), m.id(), distance, rule, reason, path, c, m.file(), m.line(), null);
    }

    private Item entryItem(Method m, String level, String conf, int distance, String rule, String reason, String path, Change c) {
        return item("BACKEND", "ENTRY", level, conf, m.entry() + "  " + m.name(), m.key(), m.id(), distance, rule, reason, path, c,
                m.file(), m.line(), null);
    }

    private static Item item(String domain, String type, String level, String conf, String name, String key, Long objId, int distance,
                             String rule, String reason, String path, Change c, String file, Integer line, Map<String, Object> detail) {
        return new Item(domain, type, level, conf, name, key, objId, distance, rule, reason, path, c.chgId(), c.objName(), 1, file, line, detail);
    }

    private static Item withDetail(Item i, Map<String, Object> d) {
        return new Item(i.domain(), i.objType(), i.level(), i.conf(), i.name(), i.key(), i.objId(), i.distance(), i.rule(), i.reason(),
                i.path(), i.causeChgId(), i.causeName(), i.causeCount(), i.file(), i.line(), d);
    }

    private Item withCauses(Item i) {
        int n = causes.getOrDefault(ref(i), Set.of()).size();
        return new Item(i.domain(), i.objType(), i.level(), i.conf(), i.name(), i.key(), i.objId(), i.distance(), i.rule(), i.reason(),
                i.path(), i.causeChgId(), i.causeName(), Math.max(1, n), i.file(), i.line(), i.detail());
    }

    private void put(Item i, Set<Long> all) {
        put(i);
        causes.get(ref(i)).addAll(all);
    }

    /** Keeps the strongest item per object: higher level, then higher confidence, then shorter path. */
    private void put(Item i) {
        String k = ref(i);
        causes.computeIfAbsent(k, x -> new HashSet<>()).add(i.causeChgId());
        Item cur = items.get(k);
        if (cur == null || better(i, cur)) {
            items.put(k, cur != null && cur.detail() != null && i.detail() == null ? withDetail(i, cur.detail()) : i);
        }
    }

    private static boolean better(Item a, Item b) {
        int l = LEVELS.indexOf(a.level()) - LEVELS.indexOf(b.level());
        if (l != 0) {
            return l < 0;
        }
        int c = CONFS.indexOf(a.conf()) - CONFS.indexOf(b.conf());
        if (c != 0) {
            return c < 0;
        }
        return a.distance() < b.distance();
    }

    private static String weaker(String a, String b) {
        return CONFS.indexOf(a) >= CONFS.indexOf(b) ? a : b;
    }

    private static Change changeOf(Item i) {
        return new Change(i.causeChgId(), i.domain(), null, null, i.causeName(), null, null, null, null, null);
    }
}
