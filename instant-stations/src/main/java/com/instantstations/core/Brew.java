package com.instantstations.core;

import com.instantstations.core.Cook.Stack;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiFunction;

/** The brewing stand rule: brew while the ingredient still changes a bottle and there is fuel. */
public final class Brew {
    private Brew() {}

    public static final int BREWS_PER_FUEL = 20;

    public record Result<K>(List<Stack<K>> bottles, Stack<K> ingredient, Stack<K> fuel, int brews) {}

    /** {@code output(bottle, ingredient)} is the brewed bottle, or null when that ingredient does nothing to it. */
    public static <K> Result<K> run(List<Stack<K>> bottles, Stack<K> ingredient, Stack<K> fuel, int brews,
                                    BiFunction<K, K, K> output, K blazePowder) {
        List<Stack<K>> b = new ArrayList<>(bottles);
        while (ingredient != null) {
            List<Integer> changed = new ArrayList<>();
            for (int i = 0; i < b.size(); i++) {
                if (b.get(i) != null && output.apply(b.get(i).item(), ingredient.item()) != null) changed.add(i);
            }
            if (changed.isEmpty()) break;
            if (brews <= 0) {
                if (fuel == null || !fuel.item().equals(blazePowder)) break;
                fuel = fuel.withCount(fuel.count() - 1);
                brews += BREWS_PER_FUEL;
            }
            for (int i : changed) {
                Stack<K> bottle = b.get(i);
                b.set(i, new Stack<>(output.apply(bottle.item(), ingredient.item()), bottle.count(),
                        bottle.temp() || ingredient.temp()));
            }
            ingredient = ingredient.withCount(ingredient.count() - 1);
            brews--;
        }
        return new Result<>(b, ingredient, fuel, brews);
    }
}
