package com.dungeontheme.client;

import java.util.List;

/** Matching screen class names against the skipScreens config list. */
public final class ScreenNames {
    private ScreenNames() {
    }

    /** An entry matches the full class name, the simple name, or (ending in ".*") every class in a package. */
    public static boolean matches(List<? extends String> entries, String className) {
        String simple = className.substring(Math.max(className.lastIndexOf('.'), className.lastIndexOf('$')) + 1);
        for (String entry : entries) {
            if (entry.endsWith(".*")
                    ? className.startsWith(entry.substring(0, entry.length() - 1))
                    : entry.equals(className) || entry.equals(simple)) {
                return true;
            }
        }
        return false;
    }
}
