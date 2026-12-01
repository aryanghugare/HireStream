package com.aryan.hirestream.common.enums;

/** Result of AI screening, derived from the AI match score. */
public enum AiShortlistStatus {
    NOT_SCREENED,
    AUTO_SHORTLISTED /* score >= 90 */,
    REVIEW_RECOMMENDED /* score >= 75 */,
    PENDING_REVIEW /* score >= 50 */,
    LOW_MATCH /* score < 50 */
}
