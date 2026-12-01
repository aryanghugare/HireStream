package com.aryan.hirestream.common.enums;

/** Lifecycle of an employer company. */
public enum CompanyStatus {
    PENDING_VERIFICATION /* just registered, awaiting admin review */,
    ACTIVE /* verified */,
    SUSPENDED /* blocked by admin */,
    REJECTED
}
