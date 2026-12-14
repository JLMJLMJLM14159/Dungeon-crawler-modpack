package com.baseshop.core;

import java.util.function.BiPredicate;

/**
 * A sell click names the stack the screen showed. Before selling, the slot must still hold that exact stack
 * (same item, same tags) and at least as many as asked, or the sale is refused and the screen refreshed.
 */
public final class SellCheck {
    private SellCheck() {}

    public static <S> boolean stillThere(S inSlot, int countInSlot, S expected, int count, BiPredicate<S, S> sameItemSameTags) {
        return inSlot != null && count > 0 && countInSlot >= count && sameItemSameTags.test(inSlot, expected);
    }
}
