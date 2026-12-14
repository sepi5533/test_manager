package com.testmanager.analyzer.testgen.gen;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Supplier;

import com.testmanager.analyzer.common.JsonUtil;
import com.testmanager.analyzer.testgen.data.InputAssembler;

/**
 * Regeneration merge (step4 12.3). A field the person changed (current value ≠ ORIGIN_JSON value)
 * is kept; an untouched field takes the new generated value. Cases are paired by TC_KEY.
 */
public final class SpecMerger {

    /** Merge result: the scenario to save, cases to delete, and the report. */
    public record Result(Spec.Scenario scenario, List<String> deletedTcIds, Map<String, Object> report, List<String> warnings) {
    }

    /** Fields of a case compared against ORIGIN_JSON. */
    record Field(String name, Function<Spec.Case, Object> get, BiConsumer<Spec.Case, Object> set) {
    }

    static final List<Field> CASE_FIELDS = List.of(
            new Field("tcName", Spec.Case::getTcName, (c, v) -> c.setTcName((String) v)),
            new Field("tcType", Spec.Case::getTcType, (c, v) -> c.setTcType((String) v)),
            new Field("purpose", Spec.Case::getPurpose, (c, v) -> c.setPurpose((String) v)),
            new Field("precondition", Spec.Case::getPrecondition, (c, v) -> c.setPrecondition((String) v)),
            new Field("verifyMethod", Spec.Case::getVerifyMethod, (c, v) -> c.setVerifyMethod((String) v)),
            new Field("expectedKind", Spec.Case::getExpectedKind, (c, v) -> c.setExpectedKind((String) v)),
            new Field("execChannel", Spec.Case::getExecChannel, (c, v) -> c.setExecChannel((String) v)),
            new Field("menuId", Spec.Case::getMenuId, (c, v) -> c.setMenuId((String) v)),
            new Field("startScreenKey", Spec.Case::getStartScreenKey, (c, v) -> c.setStartScreenKey((String) v)),
            new Field("priority", Spec.Case::getPriority, (c, v) -> c.setPriority((String) v)));

    private SpecMerger() {
    }

    /**
     * @param oldSpec  the stored scenario with all cases (RETIRED included)
     * @param gen      the freshly generated scenario (cases without IDs)
     * @param newTcId  issues the TC ID of a new case
     */
    public static Result merge(Spec.Scenario oldSpec, Spec.Scenario gen, Supplier<String[]> newTcId) {
        List<String> warnings = new ArrayList<>();
        int kept = 0;
        int updated = 0;
        int added = 0;
        int retired = 0;
        int userKept = 0;
        List<String> deleted = new ArrayList<>();
        List<String> removedKeys = new ArrayList<>();

        // scenario head
        Spec.Scenario m = gen;
        m.setScenarioId(oldSpec.getScenarioId());
        m.setBizCode(oldSpec.getBizCode());
        m.setScenarioNo(oldSpec.getScenarioNo());
        m.setOwnerId(oldSpec.getOwnerId() != null ? oldSpec.getOwnerId() : gen.getOwnerId());
        m.setSpecVersion(oldSpec.getSpecVersion());
        m.setLockVersion(oldSpec.getLockVersion());
        m.setRegId(oldSpec.getRegId());
        m.setConfirmedBy(oldSpec.getConfirmedBy());
        m.setStatus("DRAFT");
        m.setStaleYn("N");
        keepHead(oldSpec, m, "scenarioName", Spec.Scenario::getScenarioName, Spec.Scenario::setScenarioName);
        keepHead(oldSpec, m, "bizDesc", Spec.Scenario::getBizDesc, Spec.Scenario::setBizDesc);
        keepHead(oldSpec, m, "procProcedure", Spec.Scenario::getProcProcedure, Spec.Scenario::setProcProcedure);
        Object genReqId = m.getHeader() == null ? null : m.getHeader().get("reqId");
        keepHeader(oldSpec.getHeader(), oldSpec.getOrigin().get("header"), m.getHeader());
        Object reqId = m.getHeader() == null ? null : m.getHeader().get("reqId");
        m.setReviewStatus("NONE");

        Map<String, Spec.Case> oldByKey = new LinkedHashMap<>();
        for (Spec.Case c : oldSpec.getCases()) {
            oldByKey.put(c.getTcKey(), c);
        }
        List<Spec.Case> out = new ArrayList<>();
        for (Spec.Case n : gen.getCases()) {
            Spec.Case o = oldByKey.remove(n.getTcKey());
            if (n.getHeader() != null && !java.util.Objects.equals(genReqId, reqId) && java.util.Objects.equals(n.getHeader().get("reqId"), genReqId)) {
                n.getHeader().put("reqId", reqId); // the scenario keeps a requirement ID a person set: its TCs follow it
            }
            if (o == null) {
                String[] id = newTcId.get();
                n.setTcId(id[0]);
                n.setTcNo(Integer.parseInt(id[1]));
                n.setNewYn("Y");
                n.setScenarioId(m.getScenarioId());
                out.add(n);
                added++;
                continue;
            }
            boolean changed = mergeCase(o, n, warnings);
            n.setTcId(o.getTcId());
            n.setTcNo(o.getTcNo());
            n.setScenarioId(m.getScenarioId());
            n.setEverReadyYn(o.getEverReadyYn());
            n.setNewYn("RETIRED".equals(o.getStatus()) ? "Y" : o.getNewYn());
            n.setDevId(o.getDevId() != null ? o.getDevId() : n.getDevId());
            n.setTesterId(o.getTesterId());
            n.setReviewerId(o.getReviewerId());
            n.setRegId(o.getRegId());
            keepHeader(o.getHeader(), o.getOrigin().get("header"), n.getHeader());
            if (o.getDataPrep() != null && !java.util.Objects.equals(o.getDataPrep(), o.getOrigin().get("dataPrep"))) {
                n.setDataPrep(o.getDataPrep()); // the person rewrote the data preparation
            }
            n.setStatus("DRAFT");
            out.add(n);
            if (changed) {
                kept++;
            } else {
                updated++;
            }
        }
        for (Spec.Case o : oldByKey.values()) {
            if (o.getTcKey() != null && o.getTcKey().startsWith("U:")) {
                if (!"RETIRED".equals(o.getStatus())) {
                    o.setStatus("DRAFT");
                }
                out.add(o);
                userKept++;
            } else if ("RETIRED".equals(o.getStatus())) {
                out.add(o);
            } else if ("Y".equals(o.getEverReadyYn())) {
                o.setStatus("RETIRED");
                out.add(o);
                retired++;
                removedKeys.add(o.getTcKey());
            } else {
                deleted.add(o.getTcId());
                removedKeys.add(o.getTcKey());
            }
        }
        out.sort((a, b) -> Integer.compare(a.getTcNo(), b.getTcNo()));
        m.setCases(out);
        Map<String, Object> report = new LinkedHashMap<>();
        report.put("keptEdited", kept);
        report.put("updated", updated);
        report.put("added", added);
        report.put("retired", retired);
        report.put("deleted", deleted.size());
        report.put("userCasesKept", userKept);
        report.put("removedKeys", removedKeys);
        report.put("warnings", warnings);
        return new Result(m, deleted, report, warnings);
    }

    /** Header items the person changed (current ≠ generated value in ORIGIN_JSON.header) win over the new generated value. */
    static void keepHeader(Map<String, Object> cur, Object origin, Map<String, Object> gen) {
        if (cur == null) {
            return;
        }
        Map<?, ?> og = origin instanceof Map<?, ?> o ? o : Map.of();
        for (Map.Entry<String, Object> e : cur.entrySet()) {
            boolean generated = og.containsKey(e.getKey());
            if (!generated || !Objects.equals(String.valueOf(og.get(e.getKey())), String.valueOf(e.getValue()))) {
                gen.put(e.getKey(), e.getValue());
            }
        }
    }

    private static void keepHead(Spec.Scenario o, Spec.Scenario n, String field, Function<Spec.Scenario, String> get,
                                 BiConsumer<Spec.Scenario, String> set) {
        Object origin = o.getOrigin().get(field);
        String cur = get.apply(o);
        if (origin != null && !Objects.equals(cur, origin)) {
            set.accept(n, cur);
            n.getOrigin().put(field, n.getOrigin().get(field)); // origin stays the new generated value
        }
    }

    /** Keeps person-edited fields of {@code o} in {@code n}; returns true when anything was kept. */
    static boolean mergeCase(Spec.Case o, Spec.Case n, List<String> warnings) {
        boolean kept = false;
        for (Field f : CASE_FIELDS) {
            if (!o.getOrigin().containsKey(f.name())) {
                continue;
            }
            Object cur = f.get().apply(o);
            if (!Objects.equals(str(cur), str(o.getOrigin().get(f.name())))) {
                f.set().accept(n, cur);
                kept = true;
            }
        }
        if (o.getEditFlags() != null) {
            n.setEditFlags(o.getEditFlags());
        }
        kept |= mergeSteps(o, n, warnings);
        return kept;
    }

    static boolean mergeSteps(Spec.Case o, Spec.Case n, List<String> warnings) {
        boolean kept = false;
        for (Spec.Step os : o.getSteps()) {
            if ("USER".equals(os.getSource())) {
                continue;
            }
            Spec.Step ns = counterpart(os, n.getSteps());
            if (ns == null) {
                if (hasUserQuery(os)) {
                    warnings.add("W4:" + o.getTcId() + " 사람이 고친 검증 쿼리의 근거 단계가 새 흐름에 없어 제외 (" + os.getActionDesc() + ")");
                }
                continue;
            }
            // descriptions
            if (os.getOrigin().containsKey("actionDesc") && !Objects.equals(os.getActionDesc(), os.getOrigin().get("actionDesc"))) {
                ns.setActionDesc(os.getActionDesc());
                kept = true;
            }
            if (os.getOrigin().containsKey("expectedDesc") && !Objects.equals(os.getExpectedDesc(), os.getOrigin().get("expectedDesc"))) {
                ns.setExpectedDesc(os.getExpectedDesc());
                kept = true;
            }
            // input values, key by key
            if (os.getInput() != null && ns.getInput() != null && os.getOrigin().get("input") instanceof Map<?, ?> oi) {
                Map<String, Object> oldFlat = InputAssembler.flatten(os.getInput());
                @SuppressWarnings("unchecked")
                Map<String, Object> oldOrigin = InputAssembler.flatten((Map<String, Object>) oi);
                Map<String, Object> newFlat = InputAssembler.flatten(ns.getInput());
                Map<String, Object> schemaProps = ns.getParamSchema() != null && ns.getParamSchema().get("properties") instanceof Map<?, ?> pm
                        ? castMap(pm) : Map.of();
                boolean any = false;
                for (Map.Entry<String, Object> e : oldFlat.entrySet()) {
                    if (Objects.equals(str(e.getValue()), str(oldOrigin.get(e.getKey())))) {
                        continue;
                    }
                    if (!schemaProps.isEmpty() && !schemaProps.containsKey(e.getKey())) {
                        warnings.add("W3:" + o.getTcId() + " 사람이 고친 입력 키 " + e.getKey() + "가 새 파라미터 스키마에 없어 제거");
                        continue;
                    }
                    newFlat.put(e.getKey(), e.getValue());
                    any = true;
                }
                if (any) {
                    ns.setInput(InputAssembler.nest(newFlat));
                    kept = true;
                }
            }
            // user-edited capture
            if (os.getCapture() != null && !os.getCapture().isEmpty() && "USER".equals(String.valueOf(os.getOrigin().get("captureSource")))) {
                ns.setCapture(os.getCapture());
            }
            // queries
            for (Spec.Query oq : os.getQueries()) {
                if (!userQuery(oq)) {
                    continue;
                }
                Spec.Query nq = ns.getQueries().stream().filter(q -> q.getQuerySeq() == oq.getQuerySeq()).findFirst().orElse(null);
                String oldBase = str(oq.getOrigin().get("verifySql"));
                String newBase = nq == null ? null : str(nq.getOrigin().get("verifySql"));
                Spec.Query keep = oq;
                if (nq != null && !Objects.equals(oldBase, newBase)) {
                    keep.getOrigin().put("review", "근거 DML 구조가 바뀜 — 사람이 고친 쿼리 재검토");
                }
                if (nq != null) {
                    keep.getOrigin().put("verifySql", newBase);
                    ns.getQueries().set(ns.getQueries().indexOf(nq), keep);
                } else {
                    keep.setQuerySeq(ns.getQueries().size() + 1);
                    ns.getQueries().add(keep);
                }
                kept = true;
            }
        }
        // person-added steps: appended at the end
        for (Spec.Step os : o.getSteps()) {
            if ("USER".equals(os.getSource())) {
                os.setStepSeq(n.getSteps().size() + 1);
                n.getSteps().add(os);
                kept = true;
            }
        }
        return kept;
    }

    private static Spec.Step counterpart(Spec.Step os, List<Spec.Step> steps) {
        if (os.getStepPathHash() != null) {
            for (Spec.Step s : steps) {
                if (os.getStepPathHash().equals(s.getStepPathHash()) && Objects.equals(os.getActionKind(), s.getActionKind())) {
                    return s;
                }
            }
            return null;
        }
        for (Spec.Step s : steps) {
            if (Objects.equals(os.getActionKind(), s.getActionKind()) && s.getStepPathHash() == null) {
                return s;
            }
        }
        return null;
    }

    private static boolean hasUserQuery(Spec.Step s) {
        return s.getQueries().stream().anyMatch(SpecMerger::userQuery);
    }

    static boolean userQuery(Spec.Query q) {
        return "USER".equals(q.getSqlSource())
                || q.getOrigin().containsKey("verifySql") && !Objects.equals(str(q.getVerifySql()), str(q.getOrigin().get("verifySql")));
    }

    private static String str(Object o) {
        return o == null ? null : o instanceof String s ? s : JsonUtil.toJson(o);
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> castMap(Map<?, ?> m) {
        return (Map<String, Object>) m;
    }
}
