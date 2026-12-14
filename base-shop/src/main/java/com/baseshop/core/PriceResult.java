package com.baseshop.core;

import java.util.List;
import java.util.Map;

/**
 * Prices worked out by {@link PriceGraph}.
 *
 * @param prices    item id to price in dollars (unpriced items are absent)
 * @param source    item id to "raw" or the id of the recipe that gave the price
 * @param rawBeaten raw-priced items that a recipe makes for less (their raw price is ignored)
 * @param loops     items a recipe loop keeps making cheaper (something from nothing); left out of {@code prices}
 * @param belowLeftover raw items priced below what they leave behind (a milk bucket below its empty bucket): buying
 *                  one and emptying it would make money, so their raw price needs raising
 */
public record PriceResult(Map<String, Double> prices, Map<String, String> source, List<String> rawBeaten,
                          List<String> loops, List<String> belowLeftover) {}
