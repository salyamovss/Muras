package com.library.muras.auth.dal.enums;

import java.util.EnumSet;
import java.util.Set;

public enum Permission {
    MATERIAL_EDIT,
    MATERIAL_SUBMIT,
    REQUEST_HISTORY_VIEW,
    USER_MANAGE,
    DICTIONARY_MANAGE,
    RECOMMENDATION_MANAGE,
    STORAGE_VIEW;

    // разделы суперадмина: выдать их может только суперадмин
    private static final Set<Permission> ELEVATED = EnumSet.of(DICTIONARY_MANAGE, RECOMMENDATION_MANAGE, STORAGE_VIEW);

    public boolean isElevated() {
        return ELEVATED.contains(this);
    }

    public static Set<Permission> defaultsFor(Role role) {
        return switch (role) {
            case SUPERADMIN -> EnumSet.allOf(Permission.class);
            case ADMIN -> EnumSet.of(MATERIAL_EDIT, MATERIAL_SUBMIT, REQUEST_HISTORY_VIEW);
        };
    }
}
