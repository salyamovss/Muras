package com.library.muras.notification.entity;

public enum NotificationType {
    // админу
    SUBMITTED,
    PUBLISHED,
    RETURNED,
    DELETION_APPROVED,
    DELETION_REJECTED,
    UNPUBLISHED,
    TOPIC_ADDED,
    TOPIC_DECLINED,
    // суперадмину
    REVIEW_REQUESTED,
    DELETION_REQUESTED,
    TOPIC_REQUESTED
}
