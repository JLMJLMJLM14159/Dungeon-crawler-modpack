package com.instantstations.core;

import com.instantstations.core.Cook.Recipe;
import com.instantstations.core.Cook.Stack;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.ToIntFunction;

/** The furnace's own three slots (filled by hoppers): input, fuel and output, cooked at once with the block's credit. */
public final class HopperCook {
    private HopperCook() {}

    /** {@code spill} is what has to be popped out of the block (an empty bucket when the fuel slot is still in use). */
    public record Result<K>(Stack<K> input, Stack<K> fuel, Stack<K> output, int credit, int cooked, List<Stack<K>> spill) {}

    public static <K> Result<K> furnace(Stack<K> input, Stack<K> fuel, Stack<K> output, int credit,
                                        Function<K, Recipe<K>> recipe, ToIntFunction<K> burnTicks,
                                        Function<K, K> fuelRemainder, ToIntFunction<K> maxStack) {
        List<Stack<K>> in = new ArrayList<>(), out = new ArrayList<>();
        in.add(input);
        out.add(output);
        Cook.Result<K> r = Cook.run(in, fuel, credit, out, recipe, burnTicks, fuelRemainder, maxStack);
        Stack<K> left = r.inputs().get(0);
        int cooked = (input == null ? 0 : input.count()) - (left == null ? 0 : left.count());
        Stack<K> newFuel = r.fuel();
        List<Stack<K>> spill = new ArrayList<>();
        for (Stack<K> rest : r.fuelLeftovers()) {
            if (newFuel == null) newFuel = rest;
            else spill.add(rest);
        }
        return new Result<>(left, newFuel, r.outputs().get(0), r.credit(), cooked, spill);
    }
}
