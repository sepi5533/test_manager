package com.testmanager.analyzer.userflow;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import com.testmanager.analyzer.userflow.model.UfRow;

/**
 * Field-level change records of a confirm against the draft start values (step3 10.7). ORDER is logged
 * only for rows outside the longest run that kept its relative order (minimal move set). Values are the
 * business text the engineer typed, never source code.
 */
public final class EditLogBuilder {

    private EditLogBuilder() {
    }

    public static List<Map<String, Object>> build(List<UfRow> rows, String originTitle, String title, String headerSource) {
        List<Map<String, Object>> out = new ArrayList<>();
        Set<Integer> moved = moved(rows);
        for (int i = 0; i < rows.size(); i++) {
            UfRow r = rows.get(i);
            UfRow.Origin o = r.getOrigin();
            String src = o.getSource() == null ? "RULE" : o.getSource();
            if (moved.contains(r.getOriginSeq())) {
                add(out, r.getOriginSeq(), "ORDER", o.getPos() == null ? null : String.valueOf(o.getPos() + 1), String.valueOf(i + 1), src);
            }
            if (r.isExcluded()) {
                add(out, r.getOriginSeq(), "EXCLUDE", "N",
                        r.getExcludeReason() + (Uf.norm(r.getExcludeText()) == null ? "" : ": " + r.getExcludeText().strip()), src);
                continue;
            }
            if (!Uf.same(r.getBizTerm(), o.getBizTerm())) {
                add(out, r.getOriginSeq(), "TERM", o.getBizTerm(), Uf.norm(r.getBizTerm()), src);
            }
            if (!Uf.same(r.getDesc(), o.getDesc())) {
                add(out, r.getOriginSeq(), "DESC", o.getDesc(), Uf.norm(r.getDesc()), src);
            }
            if (!Objects.equals(r.getVerify(), o.getVerify())) {
                add(out, r.getOriginSeq(), "VERIFY", o.getVerify(), r.getVerify()
                        + (Uf.norm(r.getVerifyNote()) == null ? "" : ": " + r.getVerifyNote().strip()), src);
            }
            if (!Objects.equals(r.getPhaseNo(), o.getPhaseNo())) {
                add(out, r.getOriginSeq(), "PHASE", str(o.getPhaseNo()), str(r.getPhaseNo()), src);
            }
            if (r.needsReview() && "Y".equals(r.getReviewed())) {
                add(out, r.getOriginSeq(), "REVIEW", "N", "Y:" + r.getVerify(), src);
            }
        }
        if (!Uf.same(originTitle, title)) {
            add(out, null, "HEADER", originTitle, Uf.norm(title), headerSource);
        }
        for (int i = 0; i < out.size(); i++) {
            out.get(i).put("logSeq", i + 1);
        }
        return out;
    }

    /** Rows outside one longest increasing subsequence of the draft start positions (minimal move set). */
    public static Set<Integer> moved(List<UfRow> rows) {
        int n = rows.size();
        int[] pos = new int[n];
        for (int i = 0; i < n; i++) {
            Integer p = rows.get(i).getOrigin() == null ? null : rows.get(i).getOrigin().getPos();
            pos[i] = p == null ? i : p;
        }
        int[] tails = new int[n];
        int[] tailIdx = new int[n];
        int[] prev = new int[n];
        int len = 0;
        for (int i = 0; i < n; i++) {
            int lo = 0;
            int hi = len;
            while (lo < hi) {
                int mid = (lo + hi) >>> 1;
                if (tails[mid] < pos[i]) {
                    lo = mid + 1;
                } else {
                    hi = mid;
                }
            }
            tails[lo] = pos[i];
            tailIdx[lo] = i;
            prev[i] = lo > 0 ? tailIdx[lo - 1] : -1;
            if (lo == len) {
                len++;
            }
        }
        Set<Integer> keep = new HashSet<>();
        for (int i = len == 0 ? -1 : tailIdx[len - 1]; i >= 0; i = prev[i]) {
            keep.add(i);
        }
        Set<Integer> out = new HashSet<>();
        for (int i = 0; i < n; i++) {
            if (!keep.contains(i)) {
                out.add(rows.get(i).getOriginSeq());
            }
        }
        return out;
    }

    /** EDIT_FLAGS of a row: T(term) D(desc) V(verify) M(order) P(phase) N(new) A(AI applied). */
    public static String flags(UfRow r, boolean moved) {
        StringBuilder sb = new StringBuilder();
        UfRow.Origin o = r.getOrigin();
        if (!Uf.same(r.getBizTerm(), o.getBizTerm())) {
            sb.append('T');
        }
        if (!Uf.same(r.getDesc(), o.getDesc())) {
            sb.append('D');
        }
        if (!Objects.equals(r.getVerify(), o.getVerify())) {
            sb.append('V');
        }
        if (moved) {
            sb.append('M');
        }
        if (!Objects.equals(r.getPhaseNo(), o.getPhaseNo())) {
            sb.append('P');
        }
        if (r.getFlags().contains("NEW")) {
            sb.append('N');
        }
        if (r.getFlags().contains("AI")) {
            sb.append('A');
        }
        return sb.isEmpty() ? null : sb.toString();
    }

    private static void add(List<Map<String, Object>> out, Integer originSeq, String field, String before, String after,
                            String source) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("originSeq", originSeq);
        m.put("field", field);
        m.put("beforeVal", Uf.cut(before, 1000));
        m.put("afterVal", Uf.cut(after, 1000));
        m.put("sourceKind", source);
        out.add(m);
    }

    private static String str(Integer i) {
        return i == null ? null : String.valueOf(i);
    }
}
