package com.aryan.hirestream.resume.service;

import com.aryan.hirestream.common.exception.BadRequestException;

import java.time.LocalDate;

/** Shared date rules for resume sections. */
final class DateRanges {

    private DateRanges() {
    }

    /**
     * end must not be before start; an ongoing item ("current") has no end date.
     * (The reference accepted any dates, e.g. an end date years before the start.)
     */
    static void check(LocalDate start, LocalDate end, boolean ongoing) {
        if (ongoing && end != null) {
            throw new BadRequestException("endDate must be empty for a current item");
        }
        if (start != null && end != null && end.isBefore(start)) {
            throw new BadRequestException("endDate cannot be before startDate");
        }
    }
}
