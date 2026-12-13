package com.testmanager.analyzer.frontend.runtime;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.testmanager.analyzer.frontend.model.CaptureEventFact;

/**
 * Groups requests with the action that caused them (design 7.2): a request belongs to the last
 * ACTION if it starts before the network has been quiet for {@code settleMs} since that action or
 * the previous request of the group. A NAVIGATE event closes the group.
 */
public class ActionRequestCorrelator {

    private final long settleMs;

    public ActionRequestCorrelator(long settleMs) {
        this.settleMs = settleMs <= 0 ? 1500 : settleMs;
    }

    /** EVENT_SEQ of a REQUEST → EVENT_SEQ of its ACTION. Events must be in occurrence order. */
    public Map<Integer, Integer> correlate(List<CaptureEventFact> events) {
        Map<Integer, Integer> out = new HashMap<>();
        Integer action = null;
        long last = 0;
        for (CaptureEventFact e : events) {
            long t = e.getOccurredAt() == null ? last : e.getOccurredAt().atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli();
            switch (e.getEventKind()) {
                case "ACTION" -> {
                    action = e.getEventSeq();
                    last = t;
                }
                case "NAVIGATE" -> action = null;
                case "REQUEST" -> {
                    if (action != null && t - last <= settleMs) {
                        out.put(e.getEventSeq(), action);
                        last = t;
                    } else {
                        action = null;
                    }
                }
                default -> {
                }
            }
        }
        return out;
    }
}
