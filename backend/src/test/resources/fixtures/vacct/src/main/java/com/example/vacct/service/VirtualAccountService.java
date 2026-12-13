package com.example.vacct.service;

import java.util.List;
import com.example.vacct.dto.IssueReq;
import com.example.vacct.dto.IssueRes;

public interface VirtualAccountService {
    IssueRes issue(IssueReq req);
    void close(String acctNo, String reason);
    List<String> search(String courtCode);
}
