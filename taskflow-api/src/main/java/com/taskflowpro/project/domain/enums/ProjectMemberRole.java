package com.taskflowpro.project.domain.enums;

public enum ProjectMemberRole {
    MANAGER,
    MEMBER,
    VIEWER;

    public boolean canManageProject() {
        return this == MANAGER;
    }

    public boolean canWriteTasks() {
        return this == MANAGER || this == MEMBER;
    }
}
