package com.example.vacct.support;

import org.springframework.stereotype.Component;
import com.example.vacct.dto.IssueReq;

@Component
public class AccountValidator {

    public void check(IssueReq req) {
        if (req.getCourtCode() == null) {
            throw new IllegalArgumentException("court");
        }
        normalize(req);
    }

    private void normalize(IssueReq req) {
        req.setCourtCode(req.getCourtCode().trim());
    }
}
