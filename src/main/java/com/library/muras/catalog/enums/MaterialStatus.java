package com.library.muras.catalog.enums;

public enum MaterialStatus {
    DRAFT,
    PENDING_REVIEW,
    REJECTED,
    PUBLISHED,
    DELETE_REQUESTED,
    // снят с сайта, виден только суперадмину в архиве
    ARCHIVED
}