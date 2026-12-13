package com.testmanager.analyzer.userflow;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Enables the hourly purge of expired edit locks ({@link EditLockService#purgeExpired}). */
@Configuration
@EnableScheduling
public class UserFlowConfig {
}
