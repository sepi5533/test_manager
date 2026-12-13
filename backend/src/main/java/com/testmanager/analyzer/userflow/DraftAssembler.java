package com.testmanager.analyzer.userflow;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.testmanager.analyzer.ai.model.FlowPhase;
import com.testmanager.analyzer.ai.structure.StructureBuilder;
import com.testmanager.analyzer.common.Texts;
import com.testmanager.analyzer.userflow.model.UfPhase;
import com.testmanager.analyzer.userflow.model.UfRow;

/**
 * Editor start state from the step-2 result (step3 8.1 INITIAL table, step2 17장). Pure functions; the
 * choice between DRAFT / CONFIRMED / REBASE / INITIAL is made by {@link UserFlowService}.
 */
public final class DraftAssembler {

    public static final int MAX_DEFAULT_PHASES = 12;

    private DraftAssembler() {
    }

    /**
     * @param view one row of {@code AiMapper.selectStepsView} plus {@code sqlTables}
     */
    @SuppressWarnings("unchecked")
    public static UfRow rawRow(Map<String, Object> view) {
        UfRow r = new UfRow();
        r.setOriginSeq(Uf.num(view.get("stepSeq")));
        r.setOriginParentSeq(Uf.numOrNull(view.get("parentStepSeq")));
        r.setOriginDepth(Uf.num(view.get("callDepth")));
        r.setMethodId(Uf.longOrNull(view.get("methodId")));
        r.setStepKey((String) view.get("stepKey"));
        String name = (String) view.get("stepName");
        r.setStepName(name);
        r.setClassName(StructureBuilder.className(name));
        r.setMethodName(StructureBuilder.method(name));
        r.setStepType((String) view.get("stepType"));
        r.setCallKind((String) view.get("callKind"));
        r.setSqlKey((String) view.get("sqlKey"));
        r.setSqlType((String) view.get("sqlType"));
        Object tables = view.get("sqlTables");
        r.setTables(tables == null ? new ArrayList<>() : new ArrayList<>((List<String>) tables));
        r.setRuleVerify(Uf.yn((String) view.get("isVerifyPoint")));
        r.setVerifyReason((String) view.get("verifyReason"));
        r.setSuggest((String) view.get("verifySuggest"));
        r.setConflict(Uf.yn((String) view.get("verifyConflictYn")));
        r.setConfidence((String) view.get("aiConfidence"));
        r.setAiSource((String) view.get("aiSource"));
        r.setAiBizTerm(Uf.norm((String) view.get("aiBizTerm")));
        r.setAiDesc(Uf.norm((String) view.get("aiDesc")));
        applyInitial(r);
        return r;
    }

    /** Sets the user fields and the origin of a RAW row to the INITIAL values (8.1 table). */
    public static void applyInitial(UfRow r) {
        r.setBizTerm(initialTerm(r));
        r.setDesc(initialDesc(r));
        r.setVerify(initialVerify(r));
        r.setVerifyNote(null);
        r.setReviewed("N");
        r.setExcluded(false);
        r.setExcludeReason(null);
        r.setExcludeText(null);
        r.setFlags(new ArrayList<>());
        resetOrigin(r, source(r));
    }

    public static String initialTerm(UfRow r) {
        return Texts.cut(Uf.norm(r.getAiBizTerm()), 100);
    }

    public static String initialDesc(UfRow r) {
        String d = Uf.norm(r.getAiDesc());
        if (d == null) {
            d = r.getStepName() == null ? "-" : r.getStepName();
        }
        return Texts.cut(d, 1000);
    }

    /** VERIFY_SUGGEST in {Y, REVIEW} → Y; no suggestion (AI not run) → rule flag (9.2 merge). */
    public static String initialVerify(UfRow r) {
        String s = r.getSuggest();
        if (s == null) {
            return Uf.yn(r.getRuleVerify());
        }
        return "Y".equals(s) || "REVIEW".equals(s) ? "Y" : "N";
    }

    static String source(UfRow r) {
        return "LLM".equals(r.getAiSource()) || "CACHE".equals(r.getAiSource()) ? "AI" : "RULE";
    }

    /** Draft start values = current values (edit log, edit flags and moved count compare against them). */
    public static void resetOrigin(UfRow r, String source) {
        UfRow.Origin o = new UfRow.Origin();
        o.setBizTerm(r.getBizTerm());
        o.setDesc(r.getDesc());
        o.setVerify(r.getVerify());
        o.setPhaseNo(r.getPhaseNo());
        o.setSource(source);
        o.setAiBizTerm(r.getAiBizTerm());
        o.setAiDescHash(Uf.hashOrNull(r.getAiDesc()));
        o.setPos(r.getOrigin() == null ? null : r.getOrigin().getPos());
        r.setOrigin(o);
    }

    public static void resetOrigins(List<UfRow> rows, String source) {
        for (int i = 0; i < rows.size(); i++) {
            UfRow r = rows.get(i);
            resetOrigin(r, source == null ? source(r) : source);
            r.getOrigin().setPos(i);
        }
    }

    /**
     * INITIAL phases: TB_AI_FLOW_PHASE names and the RAW PHASE_NO of each step; steps without a phase take
     * the phase of the step before them. Without AI phases one phase per direct callee subtree of the entry
     * (DefaultPhases rule). Phases are then renumbered 1..k in order of appearance.
     *
     * @param rawPhaseNo RAW PHASE_NO by ORIGIN_SEQ
     */
    public static List<UfPhase> initialPhases(List<UfRow> rows, Map<Integer, Integer> rawPhaseNo, List<FlowPhase> aiPhases) {
        List<UfPhase> phases = new ArrayList<>();
        if (rows.isEmpty()) {
            return phases;
        }
        boolean anyRowPhase = rows.stream().anyMatch(r -> rawPhaseNo.get(r.getOriginSeq()) != null);
        if (!aiPhases.isEmpty()) {
            for (FlowPhase p : aiPhases) {
                phases.add(new UfPhase(p.getPhaseNo(), Texts.cut(name(p.getName(), p.getPhaseNo()), 60),
                        Texts.cut(Uf.norm(p.getDesc()), 400), "LLM".equals(p.getSource()) ? "AI" : "RULE"));
            }
            for (UfRow r : rows) {
                Integer no = rawPhaseNo.get(r.getOriginSeq());
                if (no == null && !anyRowPhase) {
                    for (FlowPhase p : aiPhases) {
                        if (r.getOriginSeq() >= p.getFromSeq() && r.getOriginSeq() <= p.getToSeq()) {
                            no = p.getPhaseNo();
                            break;
                        }
                    }
                }
                r.setPhaseNo(no);
            }
        } else {
            int rootDepth = rows.stream().mapToInt(UfRow::getOriginDepth).min().orElse(0);
            int no = 0;
            for (UfRow r : rows) {
                if (r.getOriginDepth() == rootDepth + 1 && no < MAX_DEFAULT_PHASES) {
                    no++;
                    phases.add(new UfPhase(no, Texts.cut(name(StructureBuilder.label(r.getBizTerm(), r.getDesc(),
                            r.getStepName()), no), 30), null, "RULE"));
                }
                r.setPhaseNo(no == 0 ? null : no);
            }
            if (phases.isEmpty()) {
                phases.add(new UfPhase(1, Texts.cut(name(StructureBuilder.label(rows.get(0).getBizTerm(), rows.get(0).getDesc(),
                        rows.get(0).getStepName()), 1), 30), "흐름 전체", "RULE"));
            }
        }
        Integer prev = null;
        for (UfRow r : rows) {
            if (r.getPhaseNo() == null) {
                r.setPhaseNo(prev != null ? prev : phases.get(0).getNo());
            }
            prev = r.getPhaseNo();
        }
        return normalizePhases(rows, phases);
    }

    private static String name(String n, int no) {
        String t = Uf.norm(n);
        return t == null ? "구간 " + no : t;
    }

    /**
     * Drops phases without an included step and renumbers the rest 1..k in order of first appearance
     * among included rows (E4). Row phase numbers are remapped; excluded rows of a dropped phase keep no
     * phase. Rows of an unknown phase number are left as they are (the validator reports them).
     */
    public static List<UfPhase> normalizePhases(List<UfRow> rows, List<UfPhase> phases) {
        Map<Integer, UfPhase> byNo = new LinkedHashMap<>();
        for (UfPhase p : phases) {
            byNo.putIfAbsent(p.getNo(), p);
        }
        Map<Integer, Integer> remap = new HashMap<>();
        List<UfPhase> out = new ArrayList<>();
        for (UfRow r : rows) {
            if (r.isExcluded() || r.getPhaseNo() == null || remap.containsKey(r.getPhaseNo())) {
                continue;
            }
            UfPhase p = byNo.get(r.getPhaseNo());
            if (p == null) {
                continue;
            }
            int no = out.size() + 1;
            remap.put(r.getPhaseNo(), no);
            out.add(new UfPhase(no, p.getName(), p.getDesc(), p.getSource()));
        }
        for (UfRow r : rows) {
            if (r.getPhaseNo() == null) {
                continue;
            }
            Integer to = remap.get(r.getPhaseNo());
            if (to != null) {
                r.setPhaseNo(to);
            } else if (r.isExcluded() || !byNo.containsKey(r.getPhaseNo())) {
                r.setPhaseNo(r.isExcluded() ? null : r.getPhaseNo());
            }
            if (r.getOrigin() != null && r.getOrigin().getPhaseNo() != null && remap.containsKey(r.getOrigin().getPhaseNo())) {
                r.getOrigin().setPhaseNo(remap.get(r.getOrigin().getPhaseNo()));
            }
        }
        return out;
    }
}
