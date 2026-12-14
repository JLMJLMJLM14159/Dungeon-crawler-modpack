package com.baseshop.core;

import java.util.*;

/** The text written to logs/baseshop-report.txt after prices are worked out. */
public final class Report {
    private Report() {}

    public static String render(PriceResult r, Map<String, Double> rawPrices, Collection<String> allItems,
                                Map<String, Integer> ignoredTypes) {
        StringBuilder b = new StringBuilder();
        b.append("Base Shop price report\n\n");
        b.append("Priced items: ").append(r.prices().size()).append("\n\n");

        Set<String> loops = new HashSet<>(r.loops());
        List<String> unpriced = new ArrayList<>();
        for (String id : allItems) if (!r.prices().containsKey(id) && !loops.contains(id)) unpriced.add(id);
        Collections.sort(unpriced);
        section(b, "Items with no price (can't be sold)", unpriced);

        List<String> beaten = new ArrayList<>();
        for (String id : r.rawBeaten())
            beaten.add(id + ": raw " + Money.format(Money.buyCents(rawPrices.getOrDefault(id, 0.0)))
                    + " → " + Money.format(Money.buyCents(r.prices().get(id))) + " (" + r.source().get(id) + ")");
        section(b, "Raw prices beaten by a recipe (the recipe's price is used)", beaten);

        section(b, "Loops that make items from nothing (left unpriced)", r.loops());

        List<String> below = new ArrayList<>();
        for (String id : r.belowLeftover()) below.add(id + ": raw " + Money.format(Money.buyCents(rawPrices.getOrDefault(id, 0.0))));
        section(b, "Raw prices below what they leave behind (raise these: buying and emptying one makes money)", below);

        List<String> ignored = new ArrayList<>();
        new TreeMap<>(ignoredTypes).forEach((k, v) -> ignored.add(k + ": " + v));
        section(b, "Ignored recipe types", ignored);
        return b.toString();
    }

    private static void section(StringBuilder b, String title, List<String> lines) {
        b.append(title).append('\n');
        if (lines.isEmpty()) b.append("  (none)\n");
        for (String l : lines) b.append("  ").append(l).append('\n');
        b.append('\n');
    }
}
