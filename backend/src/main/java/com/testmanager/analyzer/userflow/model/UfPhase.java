package com.testmanager.analyzer.userflow.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Business phase of the editor state; the range is derived from the rows' phaseNo. */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class UfPhase {
    private int no;
    private String name;
    private String desc;
    /** AI / RULE / USER */
    private String source;
}
