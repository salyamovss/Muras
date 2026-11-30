package com.library.muras.notification.entity;

public enum NotificationType {
    // админу
    SUBMITTED,
    PUBLISHED,
    RETURNED,
    DELETION_APPROVED,
    DELETION_REJECTED,
    // суперадмину
    REVIEW_REQUESTED,
    DELETION_REQUESTED
}
