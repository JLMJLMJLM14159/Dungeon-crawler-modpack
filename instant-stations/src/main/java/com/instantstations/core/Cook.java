package com.instantstations.core;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.ToIntFunction;

/** Cooks everything at once: the furnace, blast furnace, smoker and campfire rule, with no Minecraft types. */
public final class Cook {
    private Cook() {}

    /** A stack of {@code count} items; {@code temp} is Deep Pockets' Temporary mark. Empty slots are null. */
    public record Stack<K>(K item, int count, boolean temp) {
        Stack<K> withCount(int n) { return n <= 0 ? null : new Stack<>(item, n, temp); }
    }

    public record Recipe<K>(K result, int count, int cookTicks, float xp) {}

    public record Result<K>(List<Stack<K>> inputs, Stack<K> fuel, int credit, List<Stack<K>> outputs,
                            List<Stack<K>> fuelLeftovers, float xp) {}

    /**
     * Cooks the inputs, slot by slot and one item at a time, while there is room in {@code outputs} and fuel to burn.
     * A new fuel item is only burned when {@code credit} can't cover the next item. {@code burnTicks} null means no
     * fuel is needed (campfire). Lists keep their size; nothing is changed in place.
     */
    public static <K> Result<K> run(List<Stack<K>> inputs, Stack<K> fuel, int credit, List<Stack<K>> outputs,
                                    Function<K, Recipe<K>> recipe, ToIntFunction<K> burnTicks,
                                    Function<K, K> fuelRemainder, ToIntFunction<K> maxStack) {
        List<Stack<K>> in = new ArrayList<>(inputs);
        List<Stack<K>> out = new ArrayList<>(outputs);
        List<Stack<K>> leftovers = new ArrayList<>();
        float xp = 0;
        boolean outOfFuel = false;
        for (int i = 0; i < in.size() && !outOfFuel; i++) {
            while (in.get(i) != null) {
                Stack<K> input = in.get(i);
                Recipe<K> r = recipe.apply(input.item());
                if (r == null || !fits(out, r.result(), r.count(), input.temp(), maxStack)) break;
                if (burnTicks != null) {
                    while (credit < r.cookTicks() && fuel != null && burnTicks.applyAsInt(fuel.item()) > 0) {
                        credit += burnTicks.applyAsInt(fuel.item());
                        K rest = fuelRemainder.apply(fuel.item());
                        if (rest != null) leftovers.add(new Stack<>(rest, 1, fuel.temp()));
                        fuel = fuel.withCount(fuel.count() - 1);
                    }
                    if (credit < r.cookTicks()) { outOfFuel = true; break; }
                    credit -= r.cookTicks();
                }
                in.set(i, input.withCount(input.count() - 1));
                put(out, r.result(), r.count(), input.temp(), maxStack);
                if (burnTicks != null) xp += r.xp();   // the campfire gives no XP, as in vanilla
            }
        }
        return new Result<>(in, fuel, credit, out, leftovers, xp);
    }

    static <K> boolean fits(List<Stack<K>> out, K item, int count, boolean temp, ToIntFunction<K> maxStack) {
        int max = maxStack.applyAsInt(item);
        int room = 0;
        for (Stack<K> s : out) {
            if (s == null) room += max;
            else if (same(s, item, temp)) room += Math.max(0, max - s.count());
        }
        return room >= count;
    }

    static <K> void put(List<Stack<K>> out, K item, int count, boolean temp, ToIntFunction<K> maxStack) {
        int max = maxStack.applyAsInt(item);
        for (int i = 0; i < out.size() && count > 0; i++) {
            Stack<K> s = out.get(i);
            if (s != null && same(s, item, temp) && s.count() < max) {
                int add = Math.min(count, max - s.count());
                out.set(i, s.withCount(s.count() + add));
                count -= add;
            }
        }
        for (int i = 0; i < out.size() && count > 0; i++) {
            if (out.get(i) == null) {
                int add = Math.min(count, max);
                out.set(i, new Stack<>(item, add, temp));
                count -= add;
            }
        }
    }

    private static <K> boolean same(Stack<K> s, K item, boolean temp) {
        return s.item().equals(item) && s.temp() == temp;
    }
}
