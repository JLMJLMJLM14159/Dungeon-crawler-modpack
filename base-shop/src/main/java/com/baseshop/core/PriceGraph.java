package com.baseshop.core;

import java.util.*;

/**
 * Works out what every item costs from raw prices and recipes: an item's price is the cheapest way to get it
 * (buy it raw, or make it from the cheapest inputs, minus what's left in the grid, split over the output count).
 * Because every price is the cheapest route, no recipe makes money: price(output) x count <= what goes in,
 * counting what a slot leaves behind as money back.
 */
public final class PriceGraph {
    static final int MAX_PASSES = 500;
    private static final double REL = 1e-12;   // relative, so a loop that halves a price each pass never "settles"

    private PriceGraph() {}

    static final String LEFTOVER = "baseshop:leftover/";

    public static PriceResult solve(Map<String, Double> raw, List<Recipe> given) {
        // Using an item that leaves something behind (a milk bucket leaves a bucket) is a way to get that leftover,
        // so a leftover is never worth more than the item it comes out of, and no slot's cost goes below zero.
        List<Recipe> recipes = new ArrayList<>(given);
        Set<String> emptied = new LinkedHashSet<>();
        for (Recipe r : given)
            for (List<Option> slot : r.slots())
                for (Option o : slot)
                    if (o.remainder() != null && emptied.add(o.item() + "\n" + o.remainder()))
                        recipes.add(new Recipe(LEFTOVER + o.item(), LEFTOVER, List.of(List.of(new Option(o.item(), null))),
                                o.remainder(), 1));
        Map<String, Double> prices = new HashMap<>(raw);
        Map<String, String> source = new HashMap<>();
        for (String id : raw.keySet()) source.put(id, "raw");

        Set<String> changed = new HashSet<>();
        for (int pass = 0; pass < MAX_PASSES; pass++) {
            changed.clear();
            for (Recipe r : recipes) {
                if (r.count() <= 0) continue;
                double cost = 0;
                boolean ok = true;
                for (List<Option> slot : r.slots()) {
                    double best = Double.POSITIVE_INFINITY;
                    for (Option o : slot) {
                        Double p = prices.get(o.item());
                        if (p == null) continue;
                        Double back = o.remainder() == null ? null : prices.get(o.remainder());
                        best = Math.min(best, p - (back == null ? 0 : back));
                    }
                    if (best == Double.POSITIVE_INFINITY) { ok = false; break; }
                    cost += best;
                }
                if (!ok) continue;
                double unit = Math.max(0, cost) / r.count();
                Double old = prices.get(r.output());
                if (old == null || unit < old - REL * old) {
                    prices.put(r.output(), unit);
                    source.put(r.output(), r.id());
                    changed.add(r.output());
                }
            }
            if (changed.isEmpty()) break;
        }

        List<String> loops = new ArrayList<>(changed);
        Collections.sort(loops);
        for (String id : loops) { prices.remove(id); source.remove(id); }

        List<String> rawBeaten = new ArrayList<>();
        for (String id : raw.keySet()) if (prices.containsKey(id) && !"raw".equals(source.get(id))) rawBeaten.add(id);
        Collections.sort(rawBeaten);

        // A raw item that pulled its leftover's price down to its own: it was priced below what it leaves behind.
        Set<String> below = new TreeSet<>();
        for (Map.Entry<String, String> e : source.entrySet())
            if (e.getValue().startsWith(LEFTOVER)) {
                String from = e.getValue().substring(LEFTOVER.length());
                if ("raw".equals(source.get(from))) below.add(from);
            }
        return new PriceResult(prices, source, rawBeaten, loops, new ArrayList<>(below));
    }
}
