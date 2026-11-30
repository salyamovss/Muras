package com.library.muras.notification.entity;

public enum NotificationType {
    // админу
    SUBMITTED,
    PUBLISHED,
    RETURNED,
    DELETION_APPROVED,
    DELETION_REJECTED,
    UNPUBLISHED,
    // суперадмину
    REVIEW_REQUESTED,
    DELETION_REQUESTED
}
