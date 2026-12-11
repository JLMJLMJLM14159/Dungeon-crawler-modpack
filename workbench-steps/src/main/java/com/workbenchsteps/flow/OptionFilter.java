package com.workbenchsteps.flow;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;

/** The search box: keeps the entries whose name contains every typed word, ignoring case and word order. */
public final class OptionFilter {
    private OptionFilter() {
    }

    public static <T> List<T> filter(List<T> all, Function<T, String> name, String query) {
        if (query == null || query.isBlank()) {
            return all;
        }
        String[] words = query.toLowerCase(Locale.ROOT).trim().split("\\s+");
        return all.stream().filter(t -> {
            String n = name.apply(t).toLowerCase(Locale.ROOT);
            return Arrays.stream(words).allMatch(n::contains);
        }).toList();
    }
}
