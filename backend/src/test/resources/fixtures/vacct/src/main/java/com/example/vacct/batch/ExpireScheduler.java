package com.example.vacct.batch;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import com.example.vacct.mapper.VirtualAccountMapper;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
public class ExpireScheduler {

    private final VirtualAccountMapper mapper;

    public ExpireScheduler(VirtualAccountMapper mapper) {
        this.mapper = mapper;
    }

    @Scheduled(cron = "0 0 2 * * *")
    public void expire() {
        log.info("expire");
        mapper.deleteOld();
    }
}
