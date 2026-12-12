package com.dungeonskills.core;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RewardSumsTest {
    @Test void bonusAddsUp() { assertEquals(0.3, Sums.bonus(List.of(new int[]{2, 10}, new int[]{1, 10})), 1e-9); }
    @Test void pointsAddUp() { assertEquals(1, Sums.points(List.of(new int[]{1, 1}))); }
    @Test void noRewardsNoPoints() { assertEquals(0, Sums.points(List.of())); }
}
