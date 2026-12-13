package com.testmanager.analyzer.userflow.model;

import java.util.ArrayList;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import lombok.Getter;
import lombok.Setter;

/** Editor state sent by the client for draft save / validate / one-shot confirm (step3 8.2, 11장). */
@Getter
@Setter
@JsonIgnoreProperties(ignoreUnknown = true)
public class DraftPayload {
    private Long lockVersion;
    private String title;
    private String summary;
    private List<UfRow> rows = new ArrayList<>();
    private List<UfPhase> phases = new ArrayList<>();
    /** one-shot confirm (PUT user-flow) only */
    private String memo;
    private boolean acknowledgeWarnings;
    private String clientId;
}
