package com.aryan.hirestream.common.enums;

/** Result of AI screening, derived from the AI match score. */
public enum AiShortlistStatus {
    NOT_SCREENED,
    AUTO_SHORTLISTED /* score >= 90 */,
    REVIEW_RECOMMENDED /* score >= 75 */,
    PENDING_REVIEW /* score >= 50 */,
    LOW_MATCH /* score < 50 */;

    /** The thresholds live in code, not in the prompt, so the same score always gives the same status. */
    public static AiShortlistStatus fromScore(int score) {
        if (score >= 90) return AUTO_SHORTLISTED;
        if (score >= 75) return REVIEW_RECOMMENDED;
        if (score >= 50) return PENDING_REVIEW;
        return LOW_MATCH;
    }
}
