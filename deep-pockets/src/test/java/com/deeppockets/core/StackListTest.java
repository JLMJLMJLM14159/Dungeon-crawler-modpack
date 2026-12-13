package com.deeppockets.core;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class StackListTest {
    /** Keys are strings; ones starting with "tool" have durability and never stack. */
    private static final StackList.Rules<String> RULES = new StackList.Rules<>() {
        public boolean same(String a, String b) { return a.equals(b); }
        public boolean stackable(String k) { return !k.startsWith("tool"); }
    };

    @Test
    void sameItemsMergeIntoOneEntry() {
        StackList<String> list = new StackList<>(RULES);
        list.add("cobble", 300);
        list.add("dirt", 5);
        list.add("cobble", 1000);
        assertEquals(2, list.entries().size());
        assertEquals(1300, list.entries().get(0).count());
    }

    @Test
    void itemsWithDurabilityNeverMerge() {
        StackList<String> list = new StackList<>(RULES);
        list.add("tool_sword", 1);
        list.add("tool_sword", 1);
        assertEquals(2, list.entries().size());
    }

    @Test
    void takingRemovesEmptiedEntries() {
        StackList<String> list = new StackList<>(RULES);
        list.add("cobble", 10);
        assertEquals(4, list.take(0, 4));
        assertEquals(6, list.entries().get(0).count());
        assertEquals(6, list.take(0, 64));
        assertTrue(list.entries().isEmpty());
        assertEquals(0, list.take(3, 1));
    }

    @Test
    void addAllMovesEverythingAcross() {
        StackList<String> safe = new StackList<>(RULES);
        StackList<String> temp = new StackList<>(RULES);
        safe.add("cobble", 2);
        temp.add("cobble", 3);
        temp.add("tool_axe", 1);
        safe.addAll(temp);
        assertTrue(temp.entries().isEmpty());
        assertEquals(5, safe.entries().get(0).count());
        assertEquals(2, safe.entries().size());
    }

    @Test
    void slotsSplitAt512AndStayTogether() {
        // 1300 cobble -> 512, 512, 276 next to each other; then 5 dirt.
        List<StackList.SlotView> slots = StackList.slots(List.of(1300L, 5L));
        assertEquals(4, slots.size());
        assertEquals(new StackList.SlotView(0, 512), slots.get(0));
        assertEquals(new StackList.SlotView(0, 512), slots.get(1));
        assertEquals(new StackList.SlotView(0, 276), slots.get(2));
        assertEquals(new StackList.SlotView(1, 5), slots.get(3));
    }

    @Test
    void countAddsUpEveryMatchingEntry() {
        StackList<String> list = new StackList<>(RULES);
        list.add("emerald", 10);
        list.add("dirt", 5);
        list.add("emerald_named", 3);
        assertEquals(13, list.count(k -> k.startsWith("emerald")));
        assertEquals(0, list.count(k -> k.equals("gold")));
    }

    @Test
    void takeMatchingTakesAcrossEntriesAndOnlyWhatsThere() {
        StackList<String> list = new StackList<>(RULES);
        list.add("emerald", 10);
        list.add("dirt", 5);
        list.add("emerald_named", 3);
        assertEquals(12, list.takeMatching(k -> k.startsWith("emerald"), 12));
        assertEquals(1, list.count(k -> k.startsWith("emerald")));
        assertEquals(5, list.count(k -> k.equals("dirt")));
        assertEquals(1, list.takeMatching(k -> k.startsWith("emerald"), 50));
        assertEquals(List.of("dirt"), list.entries().stream().map(StackList.Entry::key).toList());
    }

    @Test
    void sortReordersEntries() {
        StackList<String> list = new StackList<>(RULES);
        list.add("pear", 1);
        list.add("apple", 2);
        list.sort(java.util.Comparator.comparing(StackList.Entry::key));
        assertEquals("apple", list.entries().get(0).key());
        assertEquals(2, list.entries().get(0).count());
        assertEquals("pear", list.entries().get(1).key());
    }
}
