package com.aryan.hirestream.common.util;

import java.text.Normalizer;
import java.util.Locale;
import java.util.function.Predicate;

/** URL-friendly names: "Acme Labs, Inc." -> "acme-labs-inc". */
public final class Slugs {

    private Slugs() {
    }

    public static String slugify(String name, String fallback) {
        String ascii = Normalizer.normalize(name, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        String slug = ascii.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-").replaceAll("(^-|-$)", "");
        return slug.isEmpty() ? fallback : slug;
    }

    /** Appends -2, -3, ... until taken.test(slug) is false. */
    public static String unique(String name, String fallback, Predicate<String> taken) {
        String base = slugify(name, fallback);
        String slug = base;
        int n = 2;
        while (taken.test(slug)) {
            slug = base + "-" + n++;
        }
        return slug;
    }
}
