package com.testmanager.analyzer.model;

/** How a flow starts. EVENT: an application event listener; STARTUP: work done once when the server starts. */
public enum EntryType {
    REST, MQ, BATCH, QUARTZ, CUSTOM, EVENT, STARTUP
}
