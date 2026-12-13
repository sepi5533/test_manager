package com.testmanager.analyzer.userflow.model;

/** POST …/user-flow/confirm body (step3 8.3). */
public record ConfirmRequest(Long lockVersion, String memo, boolean acknowledgeWarnings) {
}
