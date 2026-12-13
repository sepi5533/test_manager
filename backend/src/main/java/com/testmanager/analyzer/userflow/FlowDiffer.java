package com.testmanager.analyzer.userflow;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import com.testmanager.analyzer.userflow.model.UfRow;

/**
 * Step matching between a base (confirmed snapshot or draft, with its RAW facts) and a new RAW (step3
 * 9.3): 1st pass by step path hash; 2nd pass, for unmatched children of matched parents, an LCS over the
 * STEP_KEY sequence of the siblings (handles reordered or renamed-path siblings). Pairs whose rule facts
 * changed are MODIFIED; AI value changes are reported separately.
 */
public final class FlowDiffer {

    private FlowDiffer() {
    }

    public record Diff(Map<Integer, Integer> baseToNew, Map<Integer, Integer> newToBase, List<Integer> added,
                       List<Integer> removed, Set<Integer> modified, Set<Integer> aiChanged) {

        /** @return the new ORIGIN_SEQ paired with a base ORIGIN_SEQ, or null (REMOVED) */
        public Integer pairOf(int baseSeq) {
            return baseToNew.get(baseSeq);
        }

        public boolean isEmpty() {
            return added.isEmpty() && removed.isEmpty() && modified.isEmpty();
        }
    }

    /**
     * @param base base rows (any order; RAW fields are what is compared)
     * @param next new RAW rows in STEP_SEQ order
     */
    public static Diff match(List<UfRow> base, List<UfRow> next) {
        List<UfRow> baseSorted = new ArrayList<>(base);
        baseSorted.sort(Comparator.comparingInt(UfRow::getOriginSeq));
        Map<Integer, Integer> b2n = new LinkedHashMap<>();
        Map<Integer, Integer> n2b = new LinkedHashMap<>();
        Map<String, UfRow> baseByPath = new HashMap<>();
        for (UfRow b : baseSorted) {
            if (b.getStepPathHash() != null) {
                baseByPath.putIfAbsent(b.getStepPathHash(), b);
            }
        }
        for (UfRow n : next) {
            UfRow b = n.getStepPathHash() == null ? null : baseByPath.get(n.getStepPathHash());
            if (b != null && !b2n.containsKey(b.getOriginSeq())) {
                b2n.put(b.getOriginSeq(), n.getOriginSeq());
                n2b.put(n.getOriginSeq(), b.getOriginSeq());
            }
        }

        // 2nd pass: siblings under matched parents (parents first, because rows are in DFS order)
        Map<Integer, List<UfRow>> baseChildren = children(baseSorted);
        Map<Integer, List<UfRow>> nextChildren = children(next);
        Set<Integer> donePairs = new HashSet<>();
        for (UfRow n : next) {
            if (n2b.containsKey(n.getOriginSeq())) {
                continue;
            }
            Integer np = n.getOriginParentSeq();
            Integer bp;
            if (np == null) {
                bp = null;
            } else if (n2b.containsKey(np)) {
                bp = n2b.get(np);
            } else {
                continue;
            }
            int groupKey = np == null ? -1 : np;
            if (!donePairs.add(groupKey)) {
                continue;
            }
            List<UfRow> nk = unmatched(nextChildren.getOrDefault(np == null ? -1 : np, List.of()), n2b);
            List<UfRow> bk = unmatched(baseChildren.getOrDefault(bp == null ? -1 : bp, List.of()), b2n);
            lcs(bk, nk, b2n, n2b);
        }

        List<Integer> added = new ArrayList<>();
        for (UfRow n : next) {
            if (!n2b.containsKey(n.getOriginSeq())) {
                added.add(n.getOriginSeq());
            }
        }
        List<Integer> removed = new ArrayList<>();
        for (UfRow b : baseSorted) {
            if (!b2n.containsKey(b.getOriginSeq())) {
                removed.add(b.getOriginSeq());
            }
        }
        Map<Integer, UfRow> nextBySeq = new HashMap<>();
        for (UfRow n : next) {
            nextBySeq.put(n.getOriginSeq(), n);
        }
        Set<Integer> modified = new LinkedHashSet<>();
        Set<Integer> aiChanged = new LinkedHashSet<>();
        for (UfRow b : baseSorted) {
            Integer ns = b2n.get(b.getOriginSeq());
            if (ns == null) {
                continue;
            }
            UfRow n = nextBySeq.get(ns);
            if (!changes(b, n).isEmpty()) {
                modified.add(b.getOriginSeq());
            }
            if (aiChanged(b, n)) {
                aiChanged.add(b.getOriginSeq());
            }
        }
        return new Diff(b2n, n2b, added, removed, modified, aiChanged);
    }

    /** Rule-fact changes of a pair (MODIFIED): SQL key, step type, call kind, rule verify flag. */
    public static List<String> changes(UfRow b, UfRow n) {
        List<String> out = new ArrayList<>();
        if (!Objects.equals(b.getSqlKey(), n.getSqlKey())) {
            out.add("sqlKey");
        }
        if (!Objects.equals(b.getStepType(), n.getStepType())) {
            out.add("stepType");
        }
        if (!Objects.equals(b.getCallKind(), n.getCallKind())) {
            out.add("callKind");
        }
        if (!Objects.equals(b.getRuleVerify(), n.getRuleVerify())) {
            out.add("ruleVerify");
        }
        return out;
    }

    public static boolean aiChanged(UfRow b, UfRow n) {
        return !Uf.same(b.getAiBizTerm(), n.getAiBizTerm()) || !Uf.same(b.getAiDesc(), n.getAiDesc())
                || !Objects.equals(b.getSuggest(), n.getSuggest()) || !Objects.equals(b.getConflict(), n.getConflict());
    }

    private static Map<Integer, List<UfRow>> children(List<UfRow> rows) {
        Map<Integer, List<UfRow>> out = new HashMap<>();
        for (UfRow r : rows) {
            out.computeIfAbsent(r.getOriginParentSeq() == null ? -1 : r.getOriginParentSeq(), k -> new ArrayList<>()).add(r);
        }
        return out;
    }

    private static List<UfRow> unmatched(List<UfRow> rows, Map<Integer, Integer> matched) {
        List<UfRow> out = new ArrayList<>();
        for (UfRow r : rows) {
            if (!matched.containsKey(r.getOriginSeq())) {
                out.add(r);
            }
        }
        return out;
    }

    private static void lcs(List<UfRow> a, List<UfRow> b, Map<Integer, Integer> a2b, Map<Integer, Integer> b2a) {
        int n = a.size();
        int m = b.size();
        if (n == 0 || m == 0) {
            return;
        }
        int[][] dp = new int[n + 1][m + 1];
        for (int i = n - 1; i >= 0; i--) {
            for (int j = m - 1; j >= 0; j--) {
                dp[i][j] = StepPath.key(a.get(i)).equals(StepPath.key(b.get(j))) ? dp[i + 1][j + 1] + 1
                        : Math.max(dp[i + 1][j], dp[i][j + 1]);
            }
        }
        int i = 0;
        int j = 0;
        while (i < n && j < m) {
            if (StepPath.key(a.get(i)).equals(StepPath.key(b.get(j)))) {
                a2b.put(a.get(i).getOriginSeq(), b.get(j).getOriginSeq());
                b2a.put(b.get(j).getOriginSeq(), a.get(i).getOriginSeq());
                i++;
                j++;
            } else if (dp[i + 1][j] >= dp[i][j + 1]) {
                i++;
            } else {
                j++;
            }
        }
    }
}
