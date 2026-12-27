package com.testmanager.analyzer.testgen.gen;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

import com.testmanager.analyzer.testgen.fact.TestGenFacts;

/**
 * Verification scope of a scenario: which tables are its subject (CORE) and which are side effects of shared code
 * (SIDE: common attachment files, approval lines, logs, histories ...). A SIDE query never fails the TC on its own:
 * the executor records a mismatch as WARN and an unresolvable bind as SKIP. Deterministic; the result is kept in
 * the query ORIGIN_JSON.role and in the scenario header (coreTables / sideTables).
 *
 * <p>Rule: a table whose compact name (prefix TB_/T_ and underscores removed) contains the entity word of the flow
 * (URL module segment, entry class name without Controller/Service) is CORE. A table matching a common pattern is
 * SIDE. Others are CORE when no table matched the entity, otherwise SIDE. When nothing would be CORE, every table is.
 */
public final class VerifyScope {

    /** Shared / common tables of typical in-house frameworks; the system-specific ones come from settings. */
    public static final List<Pattern> DEFAULT_SIDE = List.of(
            Pattern.compile("(?i)^(TB_|T_)?(CO|COM|CMM|COMM|COMMON|SYS)_.*"),
            Pattern.compile("(?i).*_(LOG|HIST|HISTORY|FILE|FILES|ATCH|ATCH_FILE|ATTACH|ATTACHMENT|SANCTN|APPRV|APPROVAL)(_.*)?$"));

    /** @param commonOnly no table matched the entity and only common tables are in the flow (they became CORE) */
    public record Result(List<String> core, List<String> side, boolean commonOnly) {
        public Result(List<String> core, List<String> side) {
            this(core, side, false);
        }

        public String role(String table) {
            return table != null && side.contains(norm(table)) ? "SIDE" : "CORE";
        }
    }

    private VerifyScope() {
    }

    public static Result classify(TestGenFacts f, QueryPlanner.Plan plan, List<Pattern> sidePatterns) {
        Set<String> tables = new LinkedHashSet<>();
        for (QueryPlanner.Point p : plan.points()) {
            String t = table(p);
            if (t != null) {
                tables.add(norm(t));
            }
            if (p.structure != null) {
                p.structure.parts().forEach(d -> tables.add(norm(d.table())));
            }
        }
        Set<String> words = entityWords(f);
        List<String> core = new ArrayList<>();
        List<String> side = new ArrayList<>();
        List<String> other = new ArrayList<>();
        for (String t : tables) {
            String compact = compact(t);
            if (words.stream().anyMatch(w -> w.length() >= 4 && compact.contains(w))) {
                core.add(t);
            } else if (matches(t, sidePatterns)) {
                side.add(t);
            } else {
                other.add(t);
            }
        }
        if (core.isEmpty()) {
            core.addAll(other);
        } else {
            side.addAll(other);
        }
        boolean commonOnly = false;
        if (core.isEmpty()) { // only common tables: they are the subject
            commonOnly = !side.isEmpty();
            core.addAll(side);
            side.clear();
        }
        return new Result(core, side, commonOnly);
    }

    /** Puts ORIGIN_JSON.role on the queries of every verify point. */
    public static void apply(QueryPlanner.Plan plan, Result r) {
        for (QueryPlanner.Point p : plan.points()) {
            String role = "EXT_IF".equals(p.kind) ? "CORE" : r.role(table(p));
            for (Spec.Query q : new Spec.Query[] {p.reflected, p.notReflected}) {
                if (q != null) {
                    q.getOrigin().put("role", role);
                }
            }
        }
    }

    static String table(QueryPlanner.Point p) {
        if (p.reflected != null && p.reflected.getTargetTable() != null) {
            return p.reflected.getTargetTable();
        }
        if (p.structure != null && p.structure.table() != null) {
            return p.structure.table();
        }
        if (p.structure != null && !p.structure.parts().isEmpty()) {
            return p.structure.parts().get(0).table();
        }
        return p.step.tables() == null || p.step.tables().isEmpty() ? null : p.step.tables().get(0);
    }

    /** cpcl/sataplcnt + CpclSatAplcntController → {sataplcnt, cpclsataplcnt}. */
    static Set<String> entityWords(TestGenFacts f) {
        Set<String> out = new LinkedHashSet<>();
        String url = f.getUrlPath();
        if (url != null) {
            String first = url.split(",")[0].trim();
            String[] seg = first.replaceAll("^/+", "").split("/");
            for (int i = 0; i < seg.length - 1; i++) { // the last segment is the action (delete.do)
                String w = seg[i].toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
                if (w.length() >= 4) {
                    out.add(w);
                }
            }
        }
        String cls = f.getEntryClassFqn();
        if (cls != null) {
            String simple = cls.substring(cls.lastIndexOf('.') + 1)
                    .replaceAll("(Controller|ServiceImpl|Service|Impl|Rest|Api|Action|Endpoint|Resource)$", "");
            String w = simple.toLowerCase(Locale.ROOT);
            if (w.length() >= 4 && !w.startsWith("generic") && !w.startsWith("base") && !w.startsWith("abstract")) {
                out.add(w);
            }
        }
        return out;
    }

    static boolean matches(String table, List<Pattern> patterns) {
        for (Pattern p : patterns == null || patterns.isEmpty() ? DEFAULT_SIDE : patterns) {
            if (p.matcher(table).matches()) {
                return true;
            }
        }
        return false;
    }

    static String norm(String t) {
        String u = t.toUpperCase(Locale.ROOT).trim();
        return u.contains(".") ? u.substring(u.lastIndexOf('.') + 1) : u;
    }

    static String compact(String t) {
        return norm(t).replaceAll("^(TB_|T_|TBL_)", "").replace("_", "").toLowerCase(Locale.ROOT);
    }
}
