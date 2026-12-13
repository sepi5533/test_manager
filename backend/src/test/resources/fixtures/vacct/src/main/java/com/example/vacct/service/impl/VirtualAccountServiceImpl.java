package com.example.vacct.service.impl;

import java.util.List;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import lombok.RequiredArgsConstructor;
import com.example.vacct.client.CourtClient;
import com.example.vacct.dto.IssueReq;
import com.example.vacct.dto.IssueRes;
import com.example.vacct.mapper.VirtualAccountMapper;
import com.example.vacct.notify.NotifySender;
import com.example.vacct.notify.AuditWriter;
import com.example.vacct.service.VirtualAccountService;
import com.example.vacct.support.AccountValidator;

@Service
@RequiredArgsConstructor
public class VirtualAccountServiceImpl implements VirtualAccountService {

    private static final Logger log = LoggerFactory.getLogger(VirtualAccountServiceImpl.class);

    private final VirtualAccountMapper virtualAccountMapper;
    private final AccountValidator accountValidator;
    private final CourtClient courtClient;
    private final NotifySender notifySender;          // two implementations, no hint -> AMBIGUOUS
    @Qualifier("smsSender")
    private final NotifySender smsNotify;             // narrowed by @Qualifier
    private final AuditWriter auditWriter;            // single implementation

    @Override
    @Transactional
    public IssueRes issue(IssueReq req) {
        log.info("issue {}", req.getCourtCode());
        accountValidator.check(req);
        if (req.getAmount() > 100_000_000L) {
            throw new IllegalArgumentException("limit");
        }
        String acctNo = virtualAccountMapper.nextAccountNo();
        virtualAccountMapper.insertAccount(req);
        courtClient.sendIssued(acctNo);
        notifySender.send(acctNo);
        smsNotify.send(acctNo);
        auditWriter.write("ISSUE", acctNo);
        return new IssueRes(acctNo);
    }

    @Override
    public void close(String acctNo, String reason) {
        for (String s : List.of(acctNo)) {
            virtualAccountMapper.updateStatus(s, "CLOSED");
        }
        retry(acctNo, 0);
    }

    /** recursion -> CYCLE_CUT */
    private void retry(String acctNo, int n) {
        if (n < 3) {
            retry(acctNo, n + 1);
        }
    }

    @Override
    public List<String> search(String courtCode) {
        return virtualAccountMapper.selectByCourt(courtCode);
    }
}
