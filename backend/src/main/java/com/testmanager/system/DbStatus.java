package com.testmanager.system;

import java.time.LocalDateTime;

/** Result of the DB connectivity check. */
public record DbStatus(LocalDateTime dbTime, String currentUser, String containerName) {
}
