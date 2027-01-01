package com.testmanager.analyzer.ontology;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.testmanager.analyzer.ontology.OntologyGraph.Entity;
import com.testmanager.analyzer.ontology.OntologyGraph.Link;

/**
 * How a change reaches each API: the shortest chain of calls from what changed back to the API method, every step of it. One chain is kept
 * per API although there may be others; a chain of sure relations comes before a shorter one that needs a candidate.
 */
final class ImpactRoutes {

    /**
     * path: every step from the change to the API method ("⇐" goes to the abstract method it implements). via: the method through which the
     * chain leaves the class that changed (for an SQL, the class calling the mapper). direct: via is the changed method itself.
     */
    record Route(String path, int calls, Entity via, boolean direct, boolean candidate) {
    }

    /** One step back: the node before it (null at a start) and the abstract method called in between, if any. */
    private record Step(Long before, Long through, boolean candidate) {
    }

    private final OntologyGraph g;
    private final Map<Long, Step> steps = new HashMap<>();

    ImpactRoutes(OntologyGraph g, Collection<Entity> starts) {
        this.g = g;
        starts.forEach(e -> steps.put(e.id(), new Step(null, null, false)));
        walk(true);
        walk(false); // what only a candidate relation reaches
    }

    private void walk(boolean sure) {
        Deque<Long> q = new ArrayDeque<>(steps.keySet().stream().sorted().toList());
        while (!q.isEmpty()) {
            long id = q.poll();
            Entity e = g.entities.get(id);
            if (e.text("entry") != null) {
                continue; // an API method is where a chain ends, as in the impact rules
            }
            if ("SqlStatement".equals(e.cls())) {
                back(q, sure, id, null, g.in("executesSql", id), false);
                continue;
            }
            back(q, sure, id, null, g.in("callsMethod", id), false);
            for (Link a : g.out("implementsMethod", id)) {
                boolean guess = a.candidate() || !OntologyMapping.OVERRIDE.equals(a.qualifier());
                if (!sure || !guess) {
                    back(q, sure, id, a.other(), g.in("callsMethod", a.other()), guess);
                }
            }
        }
    }

    private void back(Deque<Long> q, boolean sure, long from, Long through, List<Link> callers, boolean guess) {
        for (Link c : callers) {
            if (sure && c.candidate() || steps.containsKey(c.other())) {
                continue;
            }
            steps.put(c.other(), new Step(from, through, guess || c.candidate()));
            q.add(c.other());
        }
    }

    /** The chain to this method, null when the relations of the snapshot do not show one. */
    Route to(Long methodId) {
        if (methodId == null || !steps.containsKey(methodId)) {
            return null;
        }
        List<Long> chain = new ArrayList<>();
        for (Long at = methodId; at != null; at = steps.get(at).before()) {
            chain.add(0, at);
        }
        StringBuilder path = new StringBuilder();
        boolean candidate = false;
        for (Long id : chain) {
            Step s = steps.get(id);
            candidate |= s.candidate();
            if (s.through() != null) {
                path.append(" ⇐ ").append(g.entities.get(s.through()).name());
            }
            String name = g.entities.get(id).name();
            if (!name.contentEquals(path)) { // the mapper method after its SQL of the same name
                path.append(path.isEmpty() ? "" : " ← ").append(name);
            }
        }
        int first = 0;
        // an SQL and the mapper method bound to it are one thing: which mapper it is tells nothing about the way
        while (first < chain.size() - 1 && mapper(chain.get(first))) {
            first++;
        }
        int via = first;
        String type = type(chain.get(first));
        while (via < chain.size() - 1 && type(chain.get(via + 1)).equals(type)) {
            via++;
        }
        return new Route(path.toString(), chain.size() - 1, g.entities.get(chain.get(via)), via == 0, candidate);
    }

    private boolean mapper(long id) {
        Entity e = g.entities.get(id);
        return "SqlStatement".equals(e.cls()) || e.flag("abstract") && !g.out("executesSql", id).isEmpty();
    }

    private String type(long id) {
        String key = g.entities.get(id).natural();
        int h = key.indexOf('#');
        return h < 0 ? key : key.substring(0, h);
    }
}
