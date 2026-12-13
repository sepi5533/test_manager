package com.example.vacct.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class IssueReq {
    @NotBlank
    private String courtCode;
    @NotNull
    private Long amount;
    private String acctNo;
}
