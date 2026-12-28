package com.testmanager.analyzer.userflow;

/**
 * Published when a new confirmed version of a flow exists (step3 confirm). Step 4 listens after
 * commit to mark scenarios of the same flow key STALE (step4 12.4); the listener never affects the
 * confirm itself.
 */
public record FlowConfirmedEvent(String projectCode, String flowKeyHash, long uflowId, int versionNo, String confirmedBy) {
}
