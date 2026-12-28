package com.testmanager.analyzer.ontology;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

class OntologyMappingTest {

    @Test
    void everyClassAndRelationOfTheSchemaIsMapped() {
        assertThat(OntologyMapping.entities().stream().map(OntologyMapping.EntityMap::cls)).containsExactlyElementsOf(OntologySchema.CLASSES);
        Set<String> mapped = new HashSet<>();
        OntologyMapping.relations().forEach(r -> mapped.add(r.name()));
        assertThat(mapped).isEqualTo(OntologySchema.RELATIONS.keySet());
    }

    @Test
    void relationsConnectKnownClasses() {
        assertThat(OntologySchema.RELATIONS.values()).allSatisfy(r -> {
            assertThat(OntologySchema.CLASSES).containsAll(r.from()).containsAll(r.to());
        });
        assertThat(OntologySchema.CLASSES).containsAll(OntologySchema.EVENT_CLASSES);
        assertThat(OntologySchema.RELATIONS.keySet()).containsAll(OntologySchema.EVENT_RELATIONS).containsAll(OntologyLoadService.ONE_SOURCE);
    }

    /** docs/ontology 05: secrets, source text, sample and test data values stay out of the store. */
    @Test
    void nothingForbiddenIsRead() {
        List<String> sql = new java.util.ArrayList<>(OntologyMapping.entities().stream().map(OntologyMapping.EntityMap::sql).toList());
        OntologyMapping.relations().forEach(r -> sql.add(r.sql()));
        assertThat(sql).allSatisfy(q -> assertThat(q.toUpperCase()).doesNotContain("SECRET", "PASSWORD", "NORMALIZED_SQL", "STATIC_SQL", "SOURCE_TEXT", "BODY_TEXT", "TB_COSY",
                "INSERT ", "UPDATE ", "DELETE "));
    }

    /** docs/ontology 03, D3-2: the scope of tables and columns is the DB, not the system. */
    @Test
    void tablesAndColumnsBelongToTheDatabase() {
        List<String> sql = new java.util.ArrayList<>(OntologyMapping.entities().stream().map(OntologyMapping.EntityMap::sql).toList());
        OntologyMapping.relations().forEach(r -> sql.add(r.sql()));
        assertThat(sql).allSatisfy(q -> assertThat(q).doesNotContain("'table:' || :sys", "'column:' || :sys"));
        assertThat(sql).anySatisfy(q -> assertThat(q).contains("'table:' || :db")).anySatisfy(q -> assertThat(q).contains("'column:' || :db"));
    }

    @Test
    void conclusionFollowsThePathsAndTheGaps() {
        assertThat(OntologyQueryService.conclusion(true, true, true)).isEqualTo("영향 있음");
        assertThat(OntologyQueryService.conclusion(false, true, false)).isEqualTo("판단 불가"); // candidates only
        assertThat(OntologyQueryService.conclusion(false, false, true)).isEqualTo("판단 불가");
        assertThat(OntologyQueryService.conclusion(false, false, false)).isEqualTo("영향 없음 확인");
    }

    @Test
    void signatureCountsTheArguments() {
        assertThat(OntologyQueryService.signature("a.B#save(String,Map<String,Object>)")).isEqualTo("save/2");
        assertThat(OntologyQueryService.signature("a.B#run()")).isEqualTo("run/0");
    }
}
