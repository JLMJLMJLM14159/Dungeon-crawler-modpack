package com.manacharms;

import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BandPickerTest {
    private static Map<String, Integer> weights() {
        Map<String, Integer> w = new LinkedHashMap<>();
        w.put("copper", 40);
        w.put("iron", 40);
        w.put("gold", 15);
        w.put("diamond", 4);
        w.put("netherite", 1);
        return w;
    }

    @Test
    void picksByRoll() {
        Map<String, Integer> w = weights();
        assertEquals("copper", BandPicker.pick(w, 0));
        assertEquals("iron", BandPicker.pick(w, 40));
        assertEquals("diamond", BandPicker.pick(w, 95));
        assertEquals("netherite", BandPicker.pick(w, 99));
    }

    @Test
    void totalIsSumOfWeights() {
        assertEquals(100, BandPicker.total(weights()));
    }
}
