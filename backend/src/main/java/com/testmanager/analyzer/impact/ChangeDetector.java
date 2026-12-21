package com.testmanager.analyzer.impact;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.testmanager.analyzer.impact.SourceFileHasher.SrcFile;

/**
 * What changed between a base RUN and this RUN (impact analysis 4장): files by content hash, methods by method key and body
 * hash, entry points by HTTP method and URL, SQL by key and normalized hash, settings by key. Pure: the caller loads both
 * snapshots and stores the result.
 */
public final class ChangeDetector {

    public record MethodRow(long id, String key, String classFqn, String name, String file, Integer begin, Integer end,
                            String entryType, String httpMethod, String urlPath, String bodyHash) {
        String entry() {
            return entryType == null ? null : (httpMethod == null ? entryType : httpMethod) + " " + (urlPath == null ? "" : urlPath);
        }
    }

    public record SqlRow(long id, String key, String stmtType, String file, Integer begin, Integer end, String normHash, String rawHash) {
        String hash() {
            return normHash != null ? normHash : rawHash;
        }
    }

    /** One RUN's facts. files null: the RUN has no file hashes (older than change detection). */
    public record Snapshot(List<SrcFile> files, List<MethodRow> methods, List<SqlRow> sqls) {
    }

    public record Change(String domain, String objType, String changeType, String origin, String objName, String objKey,
                         Long objId, Long baseObjId, String file, Integer lineFrom, Integer lineTo, String detail,
                         Map<String, Object> detailJson) {
    }

    static final List<String> TYPE_ORDER = List.of("ENTRY", "METHOD", "CLASS", "SQL", "CONFIG", "FILE");

    private ChangeDetector() {
    }

    public static List<Change> detect(Snapshot base, Snapshot cur) {
        List<Change> out = new ArrayList<>();
        boolean filesKnown = base.files() != null && cur.files() != null;
        Map<String, SrcFile> bf = filesKnown ? byKey(base.files(), SrcFile::path) : Map.of();
        Map<String, SrcFile> cf = filesKnown ? byKey(cur.files(), SrcFile::path) : Map.of();
        Function<String, Boolean> changed = (path) -> {
            if (!filesKnown || path == null) {
                return true;
            }
            SrcFile a = bf.get(path);
            SrcFile b = cf.get(path);
            return a == null || b == null || !a.hash().equals(b.hash());
        };

        if (filesKnown) {
            files(bf, cf, out);
        }
        methods(base.methods(), cur.methods(), changed, out);
        sqls(base.sqls(), cur.sqls(), changed, out);
        if (filesKnown) {
            classLevel(bf, cf, out);
        }
        out.sort(Comparator.comparing(Change::domain)
                .thenComparing(c -> TYPE_ORDER.indexOf(c.objType()))
                .thenComparing(c -> c.file() == null ? "" : c.file())
                .thenComparing(c -> c.lineFrom() == null ? 0 : c.lineFrom())
                .thenComparing(Change::objKey));
        return out;
    }

    // ------------------------------------------------------------------ files and settings

    private static void files(Map<String, SrcFile> bf, Map<String, SrcFile> cf, List<Change> out) {
        for (SrcFile b : cf.values()) {
            SrcFile a = bf.get(b.path());
            if (a == null) {
                out.add(file(b, "ADDED", "파일 추가 (" + b.lines() + "줄)", null));
            } else if (!a.hash().equals(b.hash())) {
                out.add(file(b, "MODIFIED", "내용 변경 (" + a.lines() + "줄 → " + b.lines() + "줄)",
                        Map.of("beforeHash", a.hash(), "afterHash", b.hash(), "beforeLines", a.lines(), "afterLines", b.lines())));
                settings(a, b, out);
            }
        }
        for (SrcFile a : bf.values()) {
            if (!cf.containsKey(a.path())) {
                out.add(file(a, "REMOVED", "파일 삭제", null));
            }
        }
    }

    private static Change file(SrcFile f, String type, String detail, Map<String, Object> json) {
        String d = isTest(f.path()) ? detail + " · 테스트 코드: 운영 화면·API에 쓰이지 않음" : detail;
        return new Change(f.domain(), "FILE", type, "SOURCE", f.path(), f.path(), null, null, f.path(), null, null, d, json);
    }

    private static final java.util.regex.Pattern TEST_FILE = java.util.regex.Pattern.compile(
            "(^|/)(src/test|__tests__|__mocks__|e2e|e2e-live|cypress)/|\\.(test|spec|stories)\\.[cm]?[jt]sx?$|(Test|Tests|IT)\\.java$");

    /** Test code (unit / e2e tests, stories): a change there is listed but reaches no screen or API. */
    static boolean isTest(String path) {
        return path != null && TEST_FILE.matcher(path.replace('\\', '/')).find();
    }

    private static void settings(SrcFile a, SrcFile b, List<Change> out) {
        if (a.keys() == null || b.keys() == null) {
            return;
        }
        Set<String> keys = new java.util.TreeSet<>(a.keys().keySet());
        keys.addAll(b.keys().keySet());
        for (String k : keys) {
            String x = a.keys().get(k);
            String y = b.keys().get(k);
            String type = x == null ? "ADDED" : y == null ? "REMOVED" : x.equals(y) ? null : "MODIFIED";
            if (type != null) {
                String detail = switch (type) {
                    case "ADDED" -> "설정 키 추가";
                    case "REMOVED" -> "설정 키 삭제";
                    default -> "설정 값 변경";
                };
                out.add(new Change(b.domain(), "CONFIG", type, "SOURCE", k, b.path() + "#" + k, null, null, b.path(), null, null,
                        detail, null));
            }
        }
    }

    /** A changed .java file with no method change: fields, constants, annotations or imports changed. */
    private static void classLevel(Map<String, SrcFile> bf, Map<String, SrcFile> cf, List<Change> out) {
        Set<String> withMethodChange = out.stream()
                .filter(c -> ("METHOD".equals(c.objType()) || "ENTRY".equals(c.objType())) && "SOURCE".equals(c.origin()))
                .map(Change::file).filter(Objects::nonNull).collect(Collectors.toSet());
        for (SrcFile b : cf.values()) {
            SrcFile a = bf.get(b.path());
            if ("JAVA".equals(b.kind()) && a != null && !a.hash().equals(b.hash()) && !withMethodChange.contains(b.path())) {
                out.add(new Change("BACKEND", "CLASS", "CLASS_LEVEL", "SOURCE", className(b.path()), b.path(), null, null, b.path(),
                        null, null, "메서드 본문 밖의 변경 (필드·상수·어노테이션·import 등): 이 클래스의 메서드 전체 확인", null));
            }
        }
    }

    // ------------------------------------------------------------------ methods and entry points

    private static void methods(List<MethodRow> base, List<MethodRow> cur, Function<String, Boolean> changed, List<Change> out) {
        Map<String, MethodRow> bm = byKey(base, MethodRow::key);
        Map<String, MethodRow> cm = byKey(cur, MethodRow::key);
        List<MethodRow> removed = new ArrayList<>();
        List<MethodRow> added = new ArrayList<>();
        for (MethodRow b : cm.values()) {
            MethodRow a = bm.get(b.key());
            if (a == null) {
                added.add(b);
                continue;
            }
            String origin = origin(changed, a.file(), b.file());
            if (!Objects.equals(a.bodyHash(), b.bodyHash())) {
                out.add(method(a, b, "MODIFIED", origin, "본문 변경 (줄 " + lines(a) + " → " + lines(b) + ")"));
            }
            entry(a, b, origin, out);
        }
        for (MethodRow a : bm.values()) {
            if (!cm.containsKey(a.key())) {
                removed.add(a);
            }
        }

        // moved: the same declaration in another class or file (package / class rename)
        Map<String, List<MethodRow>> addedByBody = added.stream().filter(m -> m.bodyHash() != null)
                .collect(Collectors.groupingBy(MethodRow::bodyHash, LinkedHashMap::new, Collectors.toList()));
        Set<MethodRow> paired = new HashSet<>();
        for (MethodRow a : removed) {
            List<MethodRow> same = a.bodyHash() == null ? null : addedByBody.get(a.bodyHash());
            if (same != null && same.size() == 1 && !paired.contains(same.get(0)) && same.get(0).name().equals(a.name())) {
                MethodRow b = same.get(0);
                paired.add(a);
                paired.add(b);
                out.add(method(a, b, "MOVED", origin(changed, a.file(), b.file()), "이동: " + a.key() + " → " + b.key()));
                entry(a, b, origin(changed, a.file(), b.file()), out);
            }
        }
        // signature changed: the only method of that name in the class was removed and one added
        Map<String, List<MethodRow>> remByName = group(removed, paired);
        Map<String, List<MethodRow>> addByName = group(added, paired);
        for (Map.Entry<String, List<MethodRow>> e : remByName.entrySet()) {
            List<MethodRow> adds = addByName.get(e.getKey());
            if (e.getValue().size() == 1 && adds != null && adds.size() == 1) {
                MethodRow a = e.getValue().get(0);
                MethodRow b = adds.get(0);
                paired.add(a);
                paired.add(b);
                out.add(method(a, b, "SIGNATURE_CHANGED", origin(changed, a.file(), b.file()),
                        "시그니처 변경: " + params(a.key()) + " → " + params(b.key()) + " · 이 메서드를 부르던 곳 확인 필요"));
                entry(a, b, origin(changed, a.file(), b.file()), out);
            }
        }
        for (MethodRow b : added) {
            if (!paired.contains(b)) {
                String origin = origin(changed, null, b.file());
                out.add(method(null, b, "ADDED", origin, "메서드 추가"));
                if (b.entry() != null) {
                    out.add(entryChange(null, b, "ADDED", origin, "진입점 추가: " + b.entry()));
                }
            }
        }
        for (MethodRow a : removed) {
            if (!paired.contains(a)) {
                String origin = origin(changed, a.file(), null);
                out.add(method(a, null, "REMOVED", origin, "메서드 삭제"));
                if (a.entry() != null) {
                    out.add(entryChange(a, null, "REMOVED", origin, "진입점 삭제: " + a.entry() + " · 이 API를 부르는 화면 확인 필요"));
                }
            }
        }
    }

    private static Map<String, List<MethodRow>> group(List<MethodRow> ms, Set<MethodRow> paired) {
        return ms.stream().filter(m -> !paired.contains(m))
                .collect(Collectors.groupingBy(m -> m.classFqn() + "#" + m.name(), LinkedHashMap::new, Collectors.toList()));
    }

    private static void entry(MethodRow a, MethodRow b, String origin, List<Change> out) {
        String x = a.entry();
        String y = b.entry();
        if (Objects.equals(x, y)) {
            return;
        }
        if (x == null) {
            out.add(entryChange(a, b, "ADDED", origin, "진입점 추가: " + y));
        } else if (y == null) {
            out.add(entryChange(a, b, "REMOVED", origin, "진입점 삭제: " + x + " · 이 API를 부르는 화면 확인 필요"));
        } else {
            out.add(entryChange(a, b, "ENTRY_CHANGED", origin, x + " → " + y + " · 이 API를 부르는 화면 확인 필요"));
        }
    }

    private static Change entryChange(MethodRow a, MethodRow b, String type, String origin, String detail) {
        MethodRow m = b != null ? b : a;
        Map<String, Object> json = new LinkedHashMap<>();
        json.put("before", a == null ? null : a.entry());
        json.put("after", b == null ? null : b.entry());
        String name = b != null && b.entry() != null ? b.entry() : a != null && a.entry() != null ? a.entry() : display(m.key());
        return new Change("BACKEND", "ENTRY", type, origin, name, m.key(), b == null ? null : b.id(), a == null ? null : a.id(), m.file(), m.begin(), m.end(), detail, json);
    }

    private static Change method(MethodRow a, MethodRow b, String type, String origin, String detail) {
        MethodRow m = b != null ? b : a;
        Map<String, Object> json = null;
        if (a != null && b != null) {
            json = new LinkedHashMap<>();
            json.put("beforeKey", a.key());
            json.put("afterKey", b.key());
            json.put("beforeFile", a.file());
            json.put("beforeLines", lines(a));
            json.put("afterLines", lines(b));
        }
        return new Change("BACKEND", "METHOD", type, origin, display(m.key()), m.key(), b == null ? null : b.id(),
                a == null ? null : a.id(), m.file(), m.begin(), m.end(), detail, json);
    }

    // ------------------------------------------------------------------ SQL

    private static void sqls(List<SqlRow> base, List<SqlRow> cur, Function<String, Boolean> changed, List<Change> out) {
        Map<String, SqlRow> bs = byKey(base, SqlRow::key);
        Map<String, SqlRow> cs = byKey(cur, SqlRow::key);
        for (SqlRow b : cs.values()) {
            SqlRow a = bs.get(b.key());
            if (a == null) {
                out.add(sql(null, b, "ADDED", origin(changed, null, b.file()), "SQL 추가 (" + nz(b.stmtType()) + ")"));
            } else if (!Objects.equals(a.hash(), b.hash())) {
                out.add(sql(a, b, "MODIFIED", origin(changed, a.file(), b.file()), "SQL 변경 (" + nz(b.stmtType()) + ", 공백·주석 제외 기준)"));
            }
        }
        for (SqlRow a : bs.values()) {
            if (!cs.containsKey(a.key())) {
                out.add(sql(a, null, "REMOVED", origin(changed, a.file(), null), "SQL 삭제"));
            }
        }
    }

    private static Change sql(SqlRow a, SqlRow b, String type, String origin, String detail) {
        SqlRow s = b != null ? b : a;
        return new Change("BACKEND", "SQL", type, origin, s.key(), s.key(), b == null ? null : b.id(), a == null ? null : a.id(),
                s.file(), s.begin(), s.end(), detail, null);
    }

    // ------------------------------------------------------------------ helpers

    /** SOURCE when one of the files changed (or file hashes are unknown); ANALYZER when both files are unchanged. */
    private static String origin(Function<String, Boolean> changed, String baseFile, String curFile) {
        boolean any = (baseFile != null && changed.apply(baseFile)) || (curFile != null && changed.apply(curFile))
                || (baseFile == null && curFile == null);
        return any ? "SOURCE" : "ANALYZER";
    }

    private static <T> Map<String, T> byKey(List<T> rows, Function<T, String> key) {
        Map<String, T> m = new LinkedHashMap<>();
        if (rows != null) {
            for (T r : rows) {
                m.putIfAbsent(key.apply(r), r);
            }
        }
        return m;
    }

    /** com.x.Foo#bar(java.lang.String,int) → Foo.bar(String,int) */
    static String display(String methodKey) {
        if (methodKey == null) {
            return null;
        }
        int h = methodKey.indexOf('#');
        String cls = h < 0 ? methodKey : methodKey.substring(0, h);
        String rest = h < 0 ? "" : "." + methodKey.substring(h + 1);
        return cls.substring(cls.lastIndexOf('.') + 1) + rest.replaceAll("[\\w$]+\\.(?=[\\w$])", "");
    }

    private static String params(String methodKey) {
        int p = methodKey.indexOf('(');
        return p < 0 ? methodKey : methodKey.substring(p).replaceAll("[\\w$]+\\.(?=[\\w$])", "");
    }

    private static String className(String path) {
        String n = path.substring(path.lastIndexOf('/') + 1);
        return n.endsWith(".java") ? n.substring(0, n.length() - 5) : n;
    }

    private static String lines(MethodRow m) {
        return (m.begin() == null ? "?" : m.begin()) + "-" + (m.end() == null ? "?" : m.end());
    }

    private static String nz(String s) {
        return s == null ? "-" : s;
    }

    /** Counts per domain, object type and change type (TB_CHG_RUN.SUMMARY_JSON). */
    public static Map<String, Object> summary(List<Change> changes) {
        Map<String, Object> out = new LinkedHashMap<>();
        Map<String, Map<String, Map<String, Integer>>> by = new LinkedHashMap<>();
        int analyzer = 0;
        for (Change c : changes) {
            if ("ANALYZER".equals(c.origin())) {
                analyzer++;
            }
            by.computeIfAbsent(c.domain(), k -> new LinkedHashMap<>())
                    .computeIfAbsent(c.objType(), k -> new LinkedHashMap<>())
                    .merge(c.changeType(), 1, Integer::sum);
        }
        out.put("total", changes.size());
        out.put("analyzerOnly", analyzer);
        out.put("byDomain", by);
        Map<String, Integer> totals = new HashMap<>();
        for (Change c : changes) {
            totals.merge(c.domain(), 1, Integer::sum);
        }
        out.put("domainTotals", totals);
        return out;
    }
}
