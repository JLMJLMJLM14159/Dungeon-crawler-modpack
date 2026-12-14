package com.baseshop.core;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.*;
import java.util.function.Function;

/** Reads the shop's price files. Bad entries are skipped and listed in {@code errors}, never fatal. */
public final class PriceFiles {
    /**
     * Raw prices by item id and by tag (keys without the '#'), items the shop won't sell, and conversions: things
     * made in the world rather than in a crafting grid (water on concrete powder, a bucket on a fish), priced like
     * recipes so they can't be bought low and emptied for a profit.
     */
    public record RawPrices(Map<String, Double> items, Map<String, Double> tags, Set<String> notForSale,
                            List<Recipe> conversions, List<String> errors, Set<String> forSale) {
        public RawPrices(Map<String, Double> items, Map<String, Double> tags, Set<String> notForSale,
                         List<Recipe> conversions, List<String> errors) {
            this(items, tags, notForSale, conversions, errors, null);
        }

        /**
         * Whether the lists let the shop sell this item: on {@code for_sale} if the file has that list (otherwise
         * anything), and not on {@code not_for_sale}. The item must also have a raw price, which callers check.
         */
        public boolean canBuy(String item) {
            return (forSale == null || forSale.contains(item)) && !notForSale.contains(item);
        }
    }

    private PriceFiles() {}

    /**
     * {@code {"prices": {"minecraft:string": 5, "#minecraft:logs": 2}, "for_sale": ["..."], "not_for_sale": ["..."]}}.
     * With a {@code for_sale} list only the items on it can be bought; without one, every raw-priced item can.
     */
    public static RawPrices parseRaw(String json) {
        Map<String, Double> items = new HashMap<>(), tags = new HashMap<>();
        Set<String> notForSale = new HashSet<>();
        Set<String> forSale = null;
        List<Recipe> conversions = new ArrayList<>();
        List<String> errors = new ArrayList<>();
        JsonObject root;
        try {
            root = JsonParser.parseString(json).getAsJsonObject();
        } catch (RuntimeException e) {
            errors.add("raw_prices.json isn't valid JSON: " + e.getMessage());
            return new RawPrices(items, tags, notForSale, conversions, errors, null);
        }
        if (root.has("prices") && root.get("prices").isJsonObject()) {
            for (Map.Entry<String, JsonElement> e : root.getAsJsonObject("prices").entrySet()) {
                OptionalDouble v = price(e.getValue());
                if (v.isEmpty()) { errors.add("Skipped " + e.getKey() + ": price must be a number 0 or more"); continue; }
                if (e.getKey().startsWith("#")) tags.put(e.getKey().substring(1), v.getAsDouble());
                else items.put(e.getKey(), v.getAsDouble());
            }
        }
        if (root.has("not_for_sale") && root.get("not_for_sale").isJsonArray())
            for (JsonElement e : root.getAsJsonArray("not_for_sale"))
                if (e.isJsonPrimitive()) notForSale.add(e.getAsString());
        if (root.has("for_sale") && root.get("for_sale").isJsonArray()) {
            forSale = new HashSet<>();
            for (JsonElement e : root.getAsJsonArray("for_sale"))
                if (e.isJsonPrimitive()) forSale.add(e.getAsString());
        }
        if (root.has("conversions") && root.get("conversions").isJsonArray()) {
            int n = 0;
            for (JsonElement e : root.getAsJsonArray("conversions")) {
                n++;
                Recipe c;
                try {
                    c = conversion(e, n);
                } catch (RuntimeException ex) {
                    c = null;
                }
                if (c == null) errors.add("Skipped conversion " + n + ": needs \"inputs\" (a list of item ids) and \"output\"");
                else conversions.add(c);
            }
        }
        return new RawPrices(items, tags, notForSale, conversions, errors, forSale);
    }

    /** {@code {"minecraft:sharpness": 8}}: price per level. Bad entries are skipped. */
    public static Map<String, Double> parseEnchants(String json) {
        Map<String, Double> out = new HashMap<>();
        try {
            for (Map.Entry<String, JsonElement> e : JsonParser.parseString(json).getAsJsonObject().entrySet())
                price(e.getValue()).ifPresent(v -> out.put(e.getKey(), v));
        } catch (RuntimeException ignored) {
            // broken file: no overrides
        }
        return out;
    }

    /** Item prices with tags filled in: an item in two tags takes the cheaper, an item's own entry wins. */
    public static Map<String, Double> resolve(RawPrices r, Function<String, List<String>> tagItems) {
        Map<String, Double> out = new HashMap<>();
        for (Map.Entry<String, Double> t : r.tags().entrySet())
            for (String item : tagItems.apply(t.getKey())) out.merge(item, t.getValue(), Math::min);
        out.putAll(r.items());
        return out;
    }

    private static Recipe conversion(JsonElement e, int n) {
        if (!e.isJsonObject()) return null;
        JsonObject o = e.getAsJsonObject();
        if (!o.has("output") || !o.get("output").isJsonPrimitive() || !o.has("inputs") || !o.get("inputs").isJsonArray())
            return null;
        List<List<Option>> slots = new ArrayList<>();
        for (JsonElement in : o.getAsJsonArray("inputs")) {
            if (!in.isJsonPrimitive()) return null;
            slots.add(List.of(new Option(in.getAsString(), null)));
        }
        if (slots.isEmpty()) return null;
        int count = o.has("count") && o.get("count").isJsonPrimitive() ? o.get("count").getAsInt() : 1;
        if (count <= 0) return null;
        String out = o.get("output").getAsString();
        return new Recipe("baseshop:conversion/" + n + "/" + out, "baseshop:conversion", slots, out, count);
    }

    private static OptionalDouble price(JsonElement e) {
        if (!e.isJsonPrimitive() || !e.getAsJsonPrimitive().isNumber()) return OptionalDouble.empty();
        double v = e.getAsDouble();
        return v >= 0 && Double.isFinite(v) ? OptionalDouble.of(v) : OptionalDouble.empty();
    }
}
