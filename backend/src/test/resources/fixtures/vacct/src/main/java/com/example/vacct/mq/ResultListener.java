package com.example.vacct.mq;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import com.example.vacct.service.VirtualAccountService;

@Component
public class ResultListener {

    private final VirtualAccountService virtualAccountService;

    public ResultListener(VirtualAccountService virtualAccountService) {
        this.virtualAccountService = virtualAccountService;
    }

    @KafkaListener(topics = "court-result")
    public void onResult(String acctNo) {
        virtualAccountService.close(acctNo, "court");
    }
}
