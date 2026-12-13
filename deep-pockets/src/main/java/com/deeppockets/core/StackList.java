package com.deeppockets.core;

import java.util.ArrayList;
import java.util.List;

/**
 * One part of a player's storage (Safe or Temporary): a list of entries, each an item and how many. Items that are the
 * same share one entry; items that can't stack (durability) get one entry each. Plain Java, so it can be tested alone.
 */
public final class StackList<K> {
    /** Most items shown in one storage slot. More than this fills several slots, next to each other. */
    public static final int SLOT_MAX = 512;

    public interface Rules<K> {
        boolean same(K a, K b);

        /** False for items that must each keep their own slot (anything with durability). */
        boolean stackable(K key);
    }

    public static final class Entry<K> {
        private final K key;
        private long count;

        Entry(K key, long count) {
            this.key = key;
            this.count = count;
        }

        public K key() { return key; }
        public long count() { return count; }
    }

    /** One slot on screen: which entry it shows and how many of it. */
    public record SlotView(int entry, int count) {}

    private final Rules<K> rules;
    private final List<Entry<K>> entries = new ArrayList<>();

    public StackList(Rules<K> rules) {
        this.rules = rules;
    }

    public List<Entry<K>> entries() {
        return entries;
    }

    public void add(K key, long n) {
        if (n <= 0) return;
        if (!rules.stackable(key)) {
            for (long i = 0; i < n; i++) entries.add(new Entry<>(key, 1));
            return;
        }
        for (Entry<K> e : entries) {
            if (rules.stackable(e.key) && rules.same(e.key, key)) {
                e.count += n;
                return;
            }
        }
        entries.add(new Entry<>(key, n));
    }

    /** Takes up to {@code n} from entry {@code index}. Returns how many were taken (0 for a bad index). */
    public long take(int index, long n) {
        if (index < 0 || index >= entries.size() || n <= 0) return 0;
        Entry<K> e = entries.get(index);
        long taken = Math.min(n, e.count);
        e.count -= taken;
        if (e.count <= 0) entries.remove(index);
        return taken;
    }

    /** How many items there are in every entry whose key matches. */
    public long count(java.util.function.Predicate<K> match) {
        long n = 0;
        for (Entry<K> e : entries) if (match.test(e.key)) n += e.count;
        return n;
    }

    /** Takes up to {@code n} from the entries whose key matches, first entry first. Returns how many were taken. */
    public long takeMatching(java.util.function.Predicate<K> match, long n) {
        long taken = 0;
        for (int i = 0; i < entries.size() && taken < n; ) {
            if (match.test(entries.get(i).key)) {
                int before = entries.size();
                taken += take(i, n - taken);
                if (entries.size() < before) continue;   // the entry ran out and was removed
            }
            i++;
        }
        return taken;
    }

    /** Puts the entries in the given order (stable: equal entries keep their order). */
    public void sort(java.util.Comparator<Entry<K>> order) {
        entries.sort(order);
    }

    /** Moves every entry of {@code other} into this list. */
    public void addAll(StackList<K> other) {
        for (Entry<K> e : other.entries) add(e.key, e.count);
        other.entries.clear();
    }

    public void clear() {
        entries.clear();
    }

    /** The slots to show for entries with these counts: up to 512 per slot, an entry's slots together. */
    public static List<SlotView> slots(List<Long> counts) {
        List<SlotView> out = new ArrayList<>();
        for (int i = 0; i < counts.size(); i++) {
            long left = counts.get(i);
            while (left > 0) {
                int n = (int) Math.min(SLOT_MAX, left);
                out.add(new SlotView(i, n));
                left -= n;
            }
        }
        return out;
    }
}
