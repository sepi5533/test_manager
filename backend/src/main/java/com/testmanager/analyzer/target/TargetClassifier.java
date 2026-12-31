package com.testmanager.analyzer.target;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.testmanager.analyzer.model.CallKind;

/**
 * Test targets without a screen, from the facts of a backend RUN (no DB access here). A method that matches several
 * types takes the first of BATCH, EXTERNAL, API, COMMON; the others are kept as traits.
 */
public final class TargetClassifier {

    public static final String BATCH = "BATCH";
    public static final String EXTERNAL = "EXTERNAL";
    public static final String API = "API";
    public static final String COMMON = "COMMON";
    public static final List<String> TYPES = List.of(BATCH, EXTERNAL, API, COMMON);

    private static final Pattern RETURN_LITERAL = Pattern.compile("return\\s+\"([^\"]+)\"\\s*;");
    private static final Pattern PROFILE = Pattern.compile("@Profile\\(([^)]*)\\)");

    public record Method(long id, String key, String classFqn, String name, String classKind, boolean isAbstract, String entryType,
                         String httpMethod, String url, String runCondition) {

        String simpleClass() {
            return classFqn.substring(classFqn.lastIndexOf('.') + 1);
        }
    }

    /** A call to a method of the project (calleeId set) or out of the system (kind says which way). */
    public record Call(long callerId, Long calleeId, String kind) {
    }

    /** Screen link of an endpoint as the frontend RUN judged it. */
    public record Link(String status, String unusedHint, String usageNote) {

        public Link(String status, String unusedHint) {
            this(status, unusedHint, null);
        }
    }

    public record Registered(String id, String name, String execName, String useYn) {
    }

    /**
     * @param links     endpoint method → link; null when no frontend RUN judged them (unlinked APIs are then not known)
     * @param noScreens a system without screens: every endpoint is a target
     * @param execNames job class → name it is registered under
     * @param registry  registered jobs, null when not configured or not readable
     * @param inbound   URL patterns (Ant style) of endpoints other systems call
     */
    public record Input(List<Method> methods, List<Call> calls, Map<Long, Link> links, boolean noScreens, int minCallers,
                        Map<String, String> execNames, List<Registered> registry, List<String> inbound) {

        public Input(List<Method> methods, List<Call> calls, Map<Long, Link> links, boolean noScreens, int minCallers,
                     Map<String, String> execNames, List<Registered> registry) {
            this(methods, calls, links, noScreens, minCallers, execNames, registry, List.of());
        }
    }

    public record Target(String key, Method method, String type, String subKind, List<String> traits, String name, int callers, Link link,
                         String execName, Registered registered, String registryState) {
    }

    private TargetClassifier() {
    }

    public static List<Target> classify(Input in) {
        Map<Long, Method> byId = new HashMap<>();
        in.methods().forEach(m -> byId.put(m.id(), m));
        Map<Long, Set<String>> callers = new HashMap<>();
        Map<Long, String> sends = new HashMap<>();
        for (Call c : in.calls()) {
            Method from = byId.get(c.callerId());
            if (from == null) {
                continue;
            }
            if (CallKind.isExternalInterface(c.kind())) {
                sends.putIfAbsent(c.callerId(), c.kind());
            } else if (CallKind.INTERNAL.name().equals(c.kind()) && c.calleeId() != null) {
                Method to = byId.get(c.calleeId());
                if (to != null && !to.classFqn().equals(from.classFqn())) {
                    callers.computeIfAbsent(to.id(), k -> new HashSet<>()).add(from.classFqn());
                }
            }
        }

        Map<String, Registered> open = new LinkedHashMap<>();
        if (in.registry() != null) {
            in.registry().forEach(r -> open.put(r.id(), r));
        }
        List<Target> out = new ArrayList<>();
        for (Method m : in.methods()) {
            if (m.isAbstract()) {
                continue;
            }
            int n = callers.getOrDefault(m.id(), Set.of()).size();
            Link link = in.links() == null ? null : in.links().get(m.id());
            Map<String, String> found = new LinkedHashMap<>(); // type → sub kind, in the order of precedence
            String entry = m.entryType();
            if ("BATCH".equals(entry) || "QUARTZ".equals(entry) || "STARTUP".equals(entry)) {
                found.put(BATCH, "BATCH".equals(entry) ? in.execNames().containsKey(m.classFqn()) ? "JOB" : "SCHEDULED" : entry);
            }
            if ("MQ".equals(entry) || sends.containsKey(m.id())) {
                found.put(EXTERNAL, "MQ".equals(entry) ? "MQ" : sends.get(m.id()));
            } else if ("REST".equals(entry) && inbound(m.url(), in.inbound())) {
                found.put(EXTERNAL, "HTTP_IN");
            }
            if ("CUSTOM".equals(entry) || "REST".equals(entry) && (in.noScreens() || in.links() != null && (link == null || !"LINKED".equals(link.status())))) {
                found.put(API, entry);
            }
            if ("EVENT".equals(entry)) {
                found.put(COMMON, "EVENT");
            } else if (entry == null && "CLASS".equals(m.classKind()) && n >= in.minCallers()) {
                found.put(COMMON, "METHOD");
            }
            if (found.isEmpty()) {
                continue;
            }
            List<String> types = List.copyOf(found.keySet());
            String type = types.get(0);
            String exec = BATCH.equals(type) ? in.execNames().get(m.classFqn()) : null;
            Registered reg = null;
            String state = null;
            if (exec != null && in.registry() != null) {
                reg = in.registry().stream().filter(r -> exec.equals(r.execName())).findFirst().orElse(null);
                state = reg == null ? "SOURCE_ONLY" : "MATCHED";
                in.registry().stream().filter(r -> exec.equals(r.execName())).forEach(r -> open.remove(r.id()));
            }
            String name = "REST".equals(entry) ? (m.httpMethod() == null ? "" : m.httpMethod() + " ") + m.url() : m.simpleClass() + "." + m.name();
            out.add(new Target(m.key(), m, type, found.get(type), types.subList(1, types.size()), name, n, link, exec, reg, state));
        }
        for (Registered r : open.values()) {
            out.add(new Target("registry:" + r.id(), null, BATCH, "REGISTRY", List.of(), r.name() == null ? r.id() : r.name(), 0, null, r.execName(), r,
                    "REGISTRY_ONLY"));
        }
        return out;
    }

    private static boolean inbound(String urls, List<String> patterns) {
        if (urls == null || patterns.isEmpty()) {
            return false;
        }
        org.springframework.util.AntPathMatcher ant = new org.springframework.util.AntPathMatcher();
        String url = com.testmanager.analyzer.exec.engine.ApiExpect.firstUrl(urls);
        return patterns.stream().anyMatch(p -> p != null && !p.isBlank() && ant.match(p.strip(), url));
    }

    /** Text a method returns when its body is only {@code return "..."}; null for anything else. */
    public static String returnedText(String snippet) {
        if (snippet == null) {
            return null;
        }
        Matcher m = RETURN_LITERAL.matcher(snippet);
        String v = m.find() ? m.group(1) : null;
        return v != null && !m.find() ? v : null;
    }

    /**
     * Whether a target can run with the given Spring profiles: TRUE / FALSE from its @Profile, null when it cannot be told
     * (no profiles configured, an expression, or only a @ConditionalOn… condition).
     */
    public static Boolean runnable(String condition, Collection<String> profiles) {
        if (condition == null || condition.isBlank()) {
            return true;
        }
        if (profiles == null || profiles.isEmpty()) {
            return null;
        }
        boolean all = true;
        Matcher m = PROFILE.matcher(condition);
        boolean any = false;
        while (m.find()) {
            any = true;
            boolean ok = false;
            for (String p : m.group(1).split(",")) {
                String t = p.strip();
                if (t.matches(".*[&|(].*")) {
                    return null;
                }
                ok |= t.startsWith("!") ? !profiles.contains(t.substring(1)) : profiles.contains(t);
            }
            all &= ok;
        }
        return any && !all ? Boolean.FALSE : any && !condition.toUpperCase(Locale.ROOT).contains("@CONDITIONALON") ? Boolean.TRUE : null;
    }

    /** Tables a method and everything it calls reach. */
    public static Set<String> reached(long start, Map<Long, List<Long>> callees, Map<Long, Set<String>> tables) {
        Set<String> out = new TreeSet<>();
        Set<Long> seen = new HashSet<>(Set.of(start));
        Deque<Long> todo = new ArrayDeque<>(seen);
        while (!todo.isEmpty()) {
            long m = todo.poll();
            out.addAll(tables.getOrDefault(m, Set.of()));
            for (Long c : callees.getOrDefault(m, List.of())) {
                if (seen.add(c)) {
                    todo.add(c);
                }
            }
        }
        return out;
    }
}
