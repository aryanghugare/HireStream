package com.aryan.hirestream.ai.service;

import java.util.List;

/** Small helpers to clean up model output before returning it. */
final class Results {

    private Results() {
    }

    /** Models sometimes omit a list; return [] instead of null. */
    static <T> List<T> list(List<T> l) {
        return l == null ? List.of() : l;
    }

    /** Scores must be 0-100 even if the model says 120 or -5; null stays null. */
    static Integer score(Integer s) {
        return s == null ? null : Math.clamp(s, 0, 100);
    }
}
