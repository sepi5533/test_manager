package com.testmanager.analyzer.ontology;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Classes and relations of the ontology that are loaded (docs/ontology 02, 04), with the end classes a relation allows. */
public final class OntologySchema {

    /** Design documents 0.4. */
    public static final String VERSION = "0.6.0-poc";

    public record Rel(String name, Set<String> from, Set<String> to) {
    }

    private static final Set<String> CHANGE_TARGET = Set.of("Menu", "Screen", "UiElement", "EntryPoint", "Method", "JavaType", "SqlStatement",
            "DbTable", "DbColumn");
    private static final Set<String> IMPACT_TARGET = Set.of("Menu", "Screen", "UiElement", "EntryPoint", "Method", "JavaType", "SqlStatement",
            "DbTable", "DbColumn", "TransactionFlow", "TestScenario", "TestCase");

    public static final List<String> CLASSES = List.of("System", "Module", "Menu", "Screen", "UiElement", "EntryPoint", "Method", "JavaType",
            "SqlStatement", "DbTable", "DbColumn", "TransactionFlow", "BizDomain", "Requirement", "BusinessRule", "CodeValue", "TestTechnique", "ChangeSet", "ChangeItem", "ImpactFinding",
            "TestScenario", "TestCase", "TestResult", "Defect", "KnowledgeGap");

    /** Records of an event: they stay valid when a later snapshot does not have them. */
    public static final Set<String> EVENT_CLASSES = Set.of("ChangeSet", "ChangeItem", "ImpactFinding");
    public static final Set<String> EVENT_RELATIONS = Set.of("containsChange", "changesEntity", "causesImpact", "affectsEntity", "assessesRisk");

    public static final Map<String, Rel> RELATIONS = relations(
            rel("hasModule", "System", "Module"),
            rel("hasSubMenu", "Menu", "Menu"),
            rel("reachesScreen", "Menu", "Screen"),
            rel("includesScreen", "Screen", "Screen"),
            rel("navigatesTo", "Screen", "Screen"),
            rel("hasElement", "Screen", "UiElement"),
            rel("callsApi", "Screen", "EntryPoint"),
            rel("triggersApi", "UiElement", "EntryPoint"),
            rel("invokesHandler", "EntryPoint", "Method"),
            rel("callsMethod", "Method", "Method"),
            rel("implementsMethod", "Method", "Method"),
            rel("usesType", "Method", "JavaType"),
            rel("executesSql", "Method", "SqlStatement"),
            rel("readsTable", "SqlStatement", "DbTable"),
            rel("writesTable", "SqlStatement", "DbTable"),
            rel("readsColumn", "SqlStatement", "DbColumn"),
            rel("writesColumn", "SqlStatement", "DbColumn"),
            rel("hasColumn", "DbTable", "DbColumn"),
            rel("startsAt", "TransactionFlow", "EntryPoint"),
            rel("includesMethod", "TransactionFlow", "Method"),
            rel("includesSql", "TransactionFlow", "SqlStatement"),
            rel("ownsFlow", "BizDomain", "TransactionFlow"),
            rel("governsFlow", "BusinessRule", "TransactionFlow"),
            rel("comparesCode", "BusinessRule", "CodeValue"),
            rel("allowsCode", "DbColumn", "CodeValue"),
            rel("requiresTechnique", "BusinessRule", "TestTechnique"),
            rel("containsChange", "ChangeSet", "ChangeItem"),
            rel("assessesRisk", "ChangeSet", "TransactionFlow"),
            new Rel("changesEntity", Set.of("ChangeItem"), CHANGE_TARGET),
            rel("causesImpact", "ChangeItem", "ImpactFinding"),
            new Rel("affectsEntity", Set.of("ImpactFinding"), IMPACT_TARGET),
            rel("verifiesFlow", "TestScenario", "TransactionFlow"),
            rel("coversRequirement", "TestScenario", "Requirement"),
            rel("hasTestCase", "TestScenario", "TestCase"),
            rel("checksTable", "TestCase", "DbTable"),
            rel("exercisesRule", "TestCase", "BusinessRule"),
            rel("appliesTechnique", "TestCase", "TestTechnique"),
            rel("startsFromScreen", "TestCase", "Screen"),
            rel("executesCase", "TestResult", "TestCase"),
            rel("revealsDefect", "TestResult", "Defect"),
            rel("retestsDefect", "TestResult", "Defect"),
            new Rel("limitsAnalysisOf", Set.of("KnowledgeGap"), IMPACT_TARGET));

    private OntologySchema() {
    }

    private static Rel rel(String name, String from, String to) {
        return new Rel(name, Set.of(from), Set.of(to));
    }

    private static Map<String, Rel> relations(Rel... rels) {
        Map<String, Rel> m = new LinkedHashMap<>();
        for (Rel r : rels) {
            m.put(r.name(), r);
        }
        return java.util.Collections.unmodifiableMap(m);
    }
}
