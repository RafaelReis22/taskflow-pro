package com.taskflowpro.billing.domain.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum PlanTier {

    FREE("Gratuito", 3, 5, 100L * 1024 * 1024),
    PRO("Pro", 20, 50, 5L * 1024 * 1024 * 1024),
    BUSINESS("Business", -1, -1, 50L * 1024 * 1024 * 1024);

    private final String displayName;
    private final int maxMembers;
    private final int maxProjects;
    private final long maxStorageBytes;

    public boolean isUnlimited() {
        return maxMembers == -1;
    }
}
