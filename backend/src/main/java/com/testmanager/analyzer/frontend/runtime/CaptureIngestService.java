package com.testmanager.analyzer.frontend.runtime;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.LongSupplier;

import com.testmanager.analyzer.common.JsonUtil;
import com.testmanager.analyzer.frontend.adapter.FrontendConfig.UrlRewrite;
import com.testmanager.analyzer.frontend.link.HandlerMatcher;
import com.testmanager.analyzer.frontend.link.ScreenClosureBuilder;
import com.testmanager.analyzer.frontend.link.UrlNormalizer;
import com.testmanager.analyzer.frontend.model.ApiCallFact;
import com.testmanager.analyzer.frontend.model.CaptureEventFact;
import com.testmanager.analyzer.frontend.model.ElementFact;
import com.testmanager.analyzer.frontend.model.EventFact;
import com.testmanager.analyzer.frontend.model.ScreenFact;
import com.testmanager.analyzer.frontend.model.ViewResolveFact;

/**
 * Loads a runtime capture (JSONL from fe-recorder, design 7.2) against the facts of a RUN:
 * <ol>
 * <li>every record is masked (CaptureMasker) — values never reach the result;</li>
 * <li>page URL → screen (React ROUTE_PATH, else handler match → view resolution);</li>
 * <li>action → element by data-testid / id / name / text on that screen;</li>
 * <li>request → handler (design 9 rules) and → static call of the screen; requests no static call
 * explains become new calls with CALL_SOURCE=RUNTIME, tied to the action's event;</li>
 * <li>static calls of visited screens that were never observed are reported as not executed.</li>
 * </ol>
 */
public class CaptureIngestService {

    public record Input(List<ScreenFact> screens, List<ElementFact> elements, List<EventFact> events, List<ApiCallFact> calls,
                        List<ViewResolveFact> viewResolves, HandlerMatcher matcher, Collection<String> contextPaths,
                        List<UrlRewrite> rewrites) {
    }

    public record Result(List<CaptureEventFact> events, List<ApiCallFact> newCalls, List<Long> notExecutedCallIds,
                         Map<String, Object> stats) {
    }

    private final CaptureMasker masker;
    private final ActionRequestCorrelator correlator;

    public CaptureIngestService(CaptureMasker masker, ActionRequestCorrelator correlator) {
        this.masker = masker;
        this.correlator = correlator;
    }

    public Result ingest(long captureId, String jsonl, Input in, LongSupplier ids) {
        List<CaptureEventFact> events = new ArrayList<>();
        Map<Integer, Map<String, Object>> masked = new LinkedHashMap<>();
        int seq = 0;
        int skipped = 0;
        for (String line : jsonl.split("\\r?\\n")) {
            if (line.isBlank()) {
                continue;
            }
            Map<String, Object> raw;
            try {
                raw = JsonUtil.toMap(line);
            } catch (RuntimeException e) {
                skipped++;
                continue;
            }
            Map<String, Object> m = masker.mask(raw);
            String kind = (String) m.get("kind");
            if (!List.of("NAVIGATE", "ACTION", "REQUEST").contains(kind)) {
                skipped++;
                continue;
            }
            CaptureEventFact e = new CaptureEventFact();
            e.setCaptureId(captureId);
            e.setEventSeq(++seq);
            e.setEventKind(kind);
            e.setPageUrl(norm(CaptureMasker.path((String) m.get("pageUrl")), in));
            e.setOccurredAt(time(m.get("ts")));
            if ("ACTION".equals(kind)) {
                e.setActionType(actionType((String) m.get("action")));
                e.setTargetAttrsJson(JsonUtil.toJson(m.get("target")));
            } else if ("REQUEST".equals(kind)) {
                e.setReqMethod((String) m.get("method"));
                e.setReqUrlNorm(norm(CaptureMasker.path((String) m.get("url")), in));
                e.setReqParamKeysJson(JsonUtil.toJson(m.get("paramKeys")));
                e.setRespStatus(m.get("status") instanceof Number n ? n.intValue() : null);
            }
            events.add(e);
            masked.put(e.getEventSeq(), m);
        }
        Map<Integer, Integer> actionOf = correlator.correlate(events);
        Map<Integer, CaptureEventFact> bySeq = new LinkedHashMap<>();
        events.forEach(e -> bySeq.put(e.getEventSeq(), e));

        Set<Long> visited = new HashSet<>();
        Set<Long> observedCalls = new HashSet<>();
        List<ApiCallFact> newCalls = new ArrayList<>();
        int matchedReq = 0;
        int requests = 0;
        for (CaptureEventFact e : events) {
            ScreenFact screen = screenOf(e.getPageUrl(), in);
            if (screen != null) {
                e.setMatchedScreenId(screen.getScreenId());
                visited.add(screen.getScreenId());
            }
            if ("ACTION".equals(e.getEventKind()) && screen != null) {
                ElementFact el = element(screen.getScreenId(), JsonUtil.toMap(e.getTargetAttrsJson()), in.elements());
                if (el != null) {
                    e.setMatchedElementId(el.getElementId());
                }
            } else if ("REQUEST".equals(e.getEventKind())) {
                String type = String.valueOf(masked.get(e.getEventSeq()).get("resourceType"));
                if (List.of("image", "stylesheet", "font", "script", "media").contains(type)) {
                    continue;
                }
                requests++;
                HandlerMatcher.Match hm = in.matcher().match(e.getReqUrlNorm(), e.getReqMethod());
                CaptureEventFact action = actionOf.containsKey(e.getEventSeq()) ? bySeq.get(actionOf.get(e.getEventSeq())) : null;
                ScreenFact origin = action != null && action.getMatchedScreenId() != null ? screenById(action.getMatchedScreenId(), in) : screen;
                if ("document".equals(type) && action == null) {
                    continue; // page loads are NAVIGATE material
                }
                if (origin == null) {
                    continue;
                }
                ApiCallFact c = in.calls().stream().filter(x -> x.getScreenId() == origin.getScreenId()
                        && (hm.methodId() != null && Objects.equals(x.getTargetMethodId(), hm.methodId())
                        || Objects.equals(x.getUrlNorm(), e.getReqUrlNorm()))).findFirst().orElse(null);
                if (c == null) {
                    c = newCalls.stream().filter(x -> x.getScreenId() == origin.getScreenId() && Objects.equals(x.getUrlNorm(), e.getReqUrlNorm()))
                            .findFirst().orElse(null);
                }
                if (c == null) {
                    c = new ApiCallFact();
                    c.setCallId(ids.getAsLong());
                    c.setScreenId(origin.getScreenId());
                    c.setCallType("RUNTIME");
                    c.setPurpose("document".equals(type) ? "SCREEN" : "DATA");
                    c.setHttpMethod(e.getReqMethod());
                    c.setUrlExpr(e.getReqUrlNorm());
                    c.setUrlNorm(e.getReqUrlNorm());
                    c.setUrlResolve("EXACT");
                    c.setCallSource("RUNTIME");
                    c.setMatchStatus(hm.status());
                    c.setMatchRule(hm.rule());
                    c.setTargetMethodId(hm.methodId());
                    c.setConfidence(hm.methodId() == null ? "LOW" : "HIGH");
                    if (hm.candidates() != null && hm.candidates().size() > 1) {
                        c.setCandidatesJson(JsonUtil.toJson(hm.candidates()));
                    }
                    Long eventId = action == null || action.getMatchedElementId() == null ? null
                            : in.events().stream().filter(ev -> Objects.equals(ev.getElementId(), action.getMatchedElementId()))
                                    .map(EventFact::getEventId).findFirst().orElse(null);
                    c.setEventId(eventId);
                    newCalls.add(c);
                } else {
                    observedCalls.add(c.getCallId());
                }
                e.setMatchedCallId(c.getCallId());
                if (hm.methodId() != null) {
                    matchedReq++;
                }
            }
        }
        List<Long> notExecuted = in.calls().stream().filter(c -> visited.contains(c.getScreenId()) && !observedCalls.contains(c.getCallId())
                && "STATIC".equals(c.getCallSource()) && !"SCREEN".equals(c.getPurpose())).map(ApiCallFact::getCallId).toList();
        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("events", events.size());
        stats.put("skipped", skipped);
        stats.put("requests", requests);
        stats.put("matchedRequests", matchedReq);
        stats.put("newCalls", newCalls.size());
        stats.put("visitedScreens", visited.size());
        stats.put("notExecutedCalls", notExecuted.size());
        return new Result(events, newCalls, notExecuted, stats);
    }

    private static String norm(String path, Input in) {
        if (path == null) {
            return null;
        }
        return UrlNormalizer.normalize(path, in.contextPaths(), in.rewrites() == null ? List.of() : in.rewrites()).norm();
    }

    private static ScreenFact screenById(long id, Input in) {
        return in.screens().stream().filter(s -> s.getScreenId() == id).findFirst().orElse(null);
    }

    /** React route first, then the view the matched handler renders. */
    static ScreenFact screenOf(String pageUrl, Input in) {
        if (pageUrl == null) {
            return null;
        }
        ScreenFact r = in.screens().stream().filter(s -> s.getRoutePath() != null && ScreenClosureBuilder.routeMatches(s.getRoutePath(), pageUrl))
                .findFirst().orElse(null);
        if (r != null) {
            return r;
        }
        HandlerMatcher.Match m = in.matcher().match(pageUrl, "GET");
        if (m.methodId() == null) {
            return null;
        }
        return in.viewResolves().stream().filter(v -> v.getMethodId() == m.methodId() && v.getTargetScreenId() != null)
                .map(v -> screenById(v.getTargetScreenId(), in)).filter(Objects::nonNull).findFirst().orElse(null);
    }

    /** data-testid → id → name → visible text/label. */
    static ElementFact element(long screenId, Map<String, Object> t, List<ElementFact> elements) {
        List<ElementFact> mine = elements.stream().filter(e -> e.getScreenId() == screenId).toList();
        String testid = s(t.get("testid"));
        String id = s(t.get("id"));
        String name = s(t.get("name"));
        String text = s(t.get("text"));
        for (ElementFact e : mine) {
            if (testid != null && testid.equals(e.getTestId())) {
                return e;
            }
        }
        for (ElementFact e : mine) {
            if (id != null && id.equals(e.getHtmlId())) {
                return e;
            }
        }
        for (ElementFact e : mine) {
            if (name != null && name.equals(e.getNameAttr())) {
                return e;
            }
        }
        for (ElementFact e : mine) {
            if (text != null && (text.equals(e.getDisplayText()) || text.equals(e.getLabelText()))) {
                return e;
            }
        }
        return null;
    }

    private static String s(Object o) {
        return o == null || String.valueOf(o).isBlank() ? null : String.valueOf(o).trim();
    }

    private static String actionType(String a) {
        if (a == null) {
            return null;
        }
        return switch (a) {
            case "CLICK", "DBLCLICK" -> "CLICK";
            case "FILL", "INPUT", "CHANGE", "TYPE" -> "FILL";
            case "SELECT" -> "SELECT";
            case "CHECK", "UNCHECK" -> "CHECK";
            case "SUBMIT" -> "SUBMIT";
            default -> a.length() > 10 ? a.substring(0, 10) : a;
        };
    }

    private static LocalDateTime time(Object ts) {
        if (ts instanceof Number n) {
            return LocalDateTime.ofInstant(Instant.ofEpochMilli(n.longValue()), ZoneId.systemDefault());
        }
        if (ts != null) {
            try {
                return LocalDateTime.ofInstant(Instant.parse(String.valueOf(ts)), ZoneId.systemDefault());
            } catch (RuntimeException e) {
                // fall through
            }
        }
        return LocalDateTime.now();
    }
}
