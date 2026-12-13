package com.example.vacct.batch;

import org.quartz.JobExecutionContext;
import org.springframework.scheduling.quartz.QuartzJobBean;

public class SettleJob extends QuartzJobBean {
    @Override
    protected void executeInternal(JobExecutionContext context) {
    }
}
