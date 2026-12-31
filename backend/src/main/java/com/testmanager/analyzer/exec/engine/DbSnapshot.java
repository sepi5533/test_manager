package com.testmanager.analyzer.exec.engine;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.Predicate;
import java.util.regex.Pattern;

/**
 * Rows of the tables a batch touches, taken before and after it runs, and what changed between the two (테스트기능고도화설계서
 * 7장). Rows are matched by primary key, else by ROWID; a table over the row limit is compared by its count only. The
 * comparison uses the real values; {@link #diff} hands out only masked ones.
 */
public final class DbSnapshot {

    /** Reads the target DB; {@link DbVerifier} in production. */
    public interface Source {
        long count(String table) throws DbVerifier.DbFailure;

        /** Primary key columns, empty when the table has none. */
        List<String> keys(String table) throws DbVerifier.DbFailure;

        /** All rows with the ROWID as the last column. */
        ExpectedJudge.Rows rows(String table, int cap) throws DbVerifier.DbFailure;
    }

    /** State of one table. {@code rows}: key → values, null when only counted. {@code error}: the table could not be read. */
    record Table(long count, List<String> keys, List<String> columns, Map<String, List<String>> rows, String error) {
    }

    /** What changed in one table: ROLE WRITE / READ / SIDE. {@code rows} is masked and capped, the counts are complete. */
    public record Diff(int runNo, String table, String role, String kind, List<String> keys, Long before, Long after, Integer inserted,
                       Integer updated, Integer deleted, Map<String, Object> rows, String cleanupSql, String note) {

        public boolean changed() {
            return "COUNT".equals(kind) ? !Objects.equals(before, after) : inserted != null && inserted + updated + deleted > 0;
        }

        public String text() {
            if ("ERROR".equals(kind)) {
                return table + " 비교 못 함";
            }
            if ("COUNT".equals(kind)) {
                return table + " " + before + "행 → " + after + "행";
            }
            List<String> p = new ArrayList<>();
            if (inserted > 0) {
                p.add("추가 " + inserted);
            }
            if (updated > 0) {
                p.add("변경 " + updated);
            }
            if (deleted > 0) {
                p.add("삭제 " + deleted);
            }
            return table + " " + (p.isEmpty() ? "변화 없음" : String.join("·", p));
        }
    }

    static final int ROWS_KEPT = 50;
    static final Pattern NAME = Pattern.compile("^[A-Za-z][A-Za-z0-9_$#]{0,127}$");
    private static final String SEP = "\u0001";

    private DbSnapshot() {
    }

    /** @param roles table → role, in the order they are shown */
    static Map<String, Table> take(Source db, Map<String, String> roles, int maxRows) {
        Map<String, Table> out = new LinkedHashMap<>();
        for (String t : roles.keySet()) {
            try {
                if (!NAME.matcher(t).matches()) {
                    out.put(t, new Table(0, List.of(), List.of(), null, "테이블 이름 형식이 아님"));
                    continue;
                }
                long n = db.count(t);
                if (n > maxRows) {
                    out.put(t, new Table(n, List.of(), List.of(), null, null));
                    continue;
                }
                List<String> keys = db.keys(t);
                ExpectedJudge.Rows r = db.rows(t, maxRows + 1);
                List<Integer> at = new ArrayList<>();
                keys.forEach(k -> at.add(r.columns().indexOf(k)));
                boolean byKey = !at.isEmpty() && !at.contains(-1);
                int last = r.columns().size() - 1;
                Map<String, List<String>> rows = new LinkedHashMap<>();
                for (List<String> v : r.rows()) {
                    String k = byKey ? String.join(SEP, at.stream().map(i -> String.valueOf(v.get(i))).toList()) : v.get(last);
                    rows.put(k, v.subList(0, last));
                }
                out.put(t, new Table(rows.size(), byKey ? keys : List.of(), r.columns().subList(0, last), rows, null));
            } catch (DbVerifier.DbFailure e) {
                out.put(t, new Table(0, List.of(), List.of(), null, e.getMessage()));
            }
        }
        return out;
    }

    static List<Diff> diff(int runNo, Map<String, Table> before, Map<String, Table> after, Map<String, String> roles, Predicate<String> masked,
                           String schema) {
        List<Diff> out = new ArrayList<>();
        roles.forEach((name, role) -> out.add(one(runNo, name, role, before.get(name), after.get(name), masked, schema)));
        return out;
    }

    private static Diff one(int runNo, String name, String role, Table b, Table a, Predicate<String> masked, String schema) {
        String error = b.error() != null ? b.error() : a.error();
        if (error != null) {
            return new Diff(runNo, name, role, "ERROR", List.of(), null, null, null, null, null, null, null, "조회 실패: " + error);
        }
        if (b.rows() == null || a.rows() == null) {
            return new Diff(runNo, name, role, "COUNT", List.of(), b.count(), a.count(), null, null, null, null, null,
                    "행 수가 비교 한도를 넘어 건수만 비교함");
        }
        List<String> cols = a.columns();
        List<Map<String, Object>> ins = new ArrayList<>();
        List<Map<String, Object>> upd = new ArrayList<>();
        List<Map<String, Object>> del = new ArrayList<>();
        List<String> cleanup = new ArrayList<>();
        int i = 0;
        int u = 0;
        int d = 0;
        boolean hiddenKey = a.keys().stream().anyMatch(masked);
        for (Map.Entry<String, List<String>> e : a.rows().entrySet()) {
            List<String> old = b.rows().get(e.getKey());
            if (old == null) {
                i++;
                if (ins.size() < ROWS_KEPT) {
                    ins.add(values(cols, e.getValue(), masked));
                }
                if (!a.keys().isEmpty() && !hiddenKey) {
                    cleanup.add("DELETE FROM " + (schema == null ? "" : schema + ".") + name + " WHERE " + where(a.keys(), cols, e.getValue()) + ";");
                }
            } else if (!old.equals(e.getValue())) {
                u++;
                if (upd.size() < ROWS_KEPT) {
                    upd.add(change(cols, old, e.getValue(), a.keys(), masked));
                }
            }
        }
        for (Map.Entry<String, List<String>> e : b.rows().entrySet()) {
            if (!a.rows().containsKey(e.getKey())) {
                d++;
                if (del.size() < ROWS_KEPT) {
                    del.add(values(cols, e.getValue(), masked));
                }
            }
        }
        Map<String, Object> rows = new LinkedHashMap<>();
        if (!ins.isEmpty()) {
            rows.put("inserted", ins);
        }
        if (!upd.isEmpty()) {
            rows.put("updated", upd);
        }
        if (!del.isEmpty()) {
            rows.put("deleted", del);
        }
        List<String> notes = new ArrayList<>();
        if (i > ROWS_KEPT || u > ROWS_KEPT || d > ROWS_KEPT) {
            notes.add("행 내용은 종류별 " + ROWS_KEPT + "행까지 보관");
        }
        if (i > 0 && cleanup.isEmpty()) {
            notes.add(hiddenKey ? "키에 가리는 값이 있어 정리 SQL을 만들지 않음" : "기본 키가 없어 정리 SQL을 만들지 않음");
        }
        if (u + d > 0) {
            notes.add("변경·삭제된 행은 정리 SQL에 없음 (백업에서 되돌림)");
        }
        return new Diff(runNo, name, role, a.keys().isEmpty() ? "ROWID" : "KEY", a.keys(), b.count(), a.count(), i, u, d,
                rows.isEmpty() ? null : rows, cleanup.isEmpty() ? null : String.join("\n", cleanup), notes.isEmpty() ? null : String.join(" / ", notes));
    }

    private static Map<String, Object> values(List<String> cols, List<String> v, Predicate<String> masked) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i < cols.size(); i++) {
            m.put(cols.get(i), hide(cols.get(i), v.get(i), masked));
        }
        return m;
    }

    /** {key: {...}, before: {...}, after: {...}} with the changed columns only. */
    private static Map<String, Object> change(List<String> cols, List<String> old, List<String> now, List<String> keys, Predicate<String> masked) {
        Map<String, Object> k = new LinkedHashMap<>();
        Map<String, Object> b = new LinkedHashMap<>();
        Map<String, Object> a = new LinkedHashMap<>();
        for (int i = 0; i < cols.size(); i++) {
            String c = cols.get(i);
            if (keys.contains(c)) {
                k.put(c, hide(c, now.get(i), masked));
            }
            if (!Objects.equals(old.get(i), now.get(i))) {
                b.put(c, hide(c, old.get(i), masked));
                a.put(c, hide(c, now.get(i), masked));
            }
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("key", k);
        m.put("before", b);
        m.put("after", a);
        return m;
    }

    private static String where(List<String> keys, List<String> cols, List<String> v) {
        return String.join(" AND ", keys.stream().map(k -> k + " = '" + String.valueOf(v.get(cols.indexOf(k))).replace("'", "''") + "'").toList());
    }

    private static String hide(String col, String v, Predicate<String> masked) {
        if (v == null) {
            return null;
        }
        String t = masked.test(col) || Masker.secretKey(col) ? Masker.MASK : Masker.text(v);
        return t.length() > 500 ? t.substring(0, 499) + "…" : t;
    }

    /** Column name globs (* only) → test, case-insensitive. */
    public static Predicate<String> globs(List<String> patterns) {
        List<Pattern> ps = patterns.stream().filter(p -> p != null && !p.isBlank())
                .map(p -> Pattern.compile(Pattern.quote(p.strip().toUpperCase(Locale.ROOT)).replace("*", "\\E.*\\Q"))).toList();
        return c -> ps.stream().anyMatch(p -> p.matcher(c.toUpperCase(Locale.ROOT)).matches());
    }
}
