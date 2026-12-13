package com.testmanager.analyzer.system.readiness;

import java.util.Set;

/** Test access to the package-private role check. */
public final class SystemReadinessServiceAccess {

    private SystemReadinessServiceAccess() {
    }

    public static String missing(String type, Set<String> roles) {
        return SystemReadinessService.missingRoles(type, roles);
    }
}
