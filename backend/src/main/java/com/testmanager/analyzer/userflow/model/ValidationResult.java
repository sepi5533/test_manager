package com.testmanager.analyzer.userflow.model;

import java.util.ArrayList;
import java.util.List;

/** Errors block confirm, warnings need acknowledgement (step3 8.4). */
public record ValidationResult(List<Issue> errors, List<Issue> warnings) {

    public ValidationResult() {
        this(new ArrayList<>(), new ArrayList<>());
    }

    public boolean ok() {
        return errors.isEmpty();
    }
}
