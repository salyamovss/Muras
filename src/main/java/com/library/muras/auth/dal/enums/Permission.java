package com.library.muras.auth.dal.enums;

import java.util.EnumSet;
import java.util.Set;

public enum Permission {
    MATERIAL_EDIT,
    MATERIAL_SUBMIT,
    REQUEST_HISTORY_VIEW,
    USER_MANAGE;

    public static Set<Permission> defaultsFor(Role role) {
        return switch (role) {
            case SUPERADMIN -> EnumSet.allOf(Permission.class);
            case ADMIN -> EnumSet.of(MATERIAL_EDIT, MATERIAL_SUBMIT, REQUEST_HISTORY_VIEW);
        };
    }
}
