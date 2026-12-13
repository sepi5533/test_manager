package com.testmanager.analyzer.run;

/**
 * Published by the worker when a RUN ends (COMPLETED or FAILED), after its status is stored. Listeners (function
 * units, analysis sets) read the RUN again; they run on the worker thread, so they must be short.
 */
public record RunFinishedEvent(long runId) {
}
