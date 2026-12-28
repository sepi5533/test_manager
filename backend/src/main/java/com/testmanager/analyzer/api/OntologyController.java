package com.testmanager.analyzer.api;

import java.util.List;
import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.testmanager.analyzer.ontology.OntologyLoadService;
import com.testmanager.analyzer.ontology.OntologyQueryService;

/** Ontology trial (docs/ontology): loading a RUN pair and the first competency questions. snapshotId omitted: the latest one. */
@RestController
@RequestMapping("/api/v1/ontology/{systemCode}")
public class OntologyController {

    private final OntologyLoadService loader;
    private final OntologyQueryService queries;

    public OntologyController(OntologyLoadService loader, OntologyQueryService queries) {
        this.loader = loader;
        this.queries = queries;
    }

    @GetMapping("/snapshots")
    public List<Map<String, Object>> snapshots(@PathVariable String systemCode) {
        return loader.snapshots(systemCode);
    }

    @PostMapping("/snapshots")
    public Map<String, Object> load(@PathVariable String systemCode, @RequestParam long beRunId, @RequestParam(required = false) Long feRunId,
                                    @RequestHeader(value = "X-User", required = false) String user) {
        return loader.load(systemCode, beRunId, feRunId, user);
    }

    @GetMapping("/impact")
    public Map<String, Object> impact(@PathVariable String systemCode, @RequestParam String type, @RequestParam String key, @RequestParam(required = false) Long snapshotId) {
        return queries.impactOf(systemCode, snapshotId, type, key);
    }

    @GetMapping("/column-impact")
    public Map<String, Object> columnImpact(@PathVariable String systemCode, @RequestParam String table, @RequestParam String column,
                                            @RequestParam(required = false) Long snapshotId) {
        return queries.impactOfColumn(systemCode, snapshotId, table, column);
    }

    @GetMapping("/why")
    public Map<String, Object> why(@PathVariable String systemCode, @RequestParam String type, @RequestParam String key, @RequestParam(required = false) Long snapshotId) {
        return queries.why(systemCode, snapshotId, type, key);
    }

    @GetMapping("/gaps")
    public Map<String, Object> gaps(@PathVariable String systemCode, @RequestParam(required = false) Long snapshotId) {
        return queries.gaps(systemCode, snapshotId);
    }

    @GetMapping("/retest")
    public Map<String, Object> retest(@PathVariable String systemCode, @RequestParam(required = false) Long snapshotId) {
        return queries.retest(systemCode, snapshotId);
    }

    @GetMapping("/untested-flows")
    public Map<String, Object> untested(@PathVariable String systemCode, @RequestParam(required = false) Long snapshotId) {
        return queries.untested(systemCode, snapshotId);
    }

    @GetMapping("/equivalence")
    public Map<String, Object> equivalence(@PathVariable String systemCode, @RequestParam(required = false) Long snapshotId) {
        return queries.equivalence(systemCode, snapshotId);
    }
}
