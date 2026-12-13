package com.deeppockets.core;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Players who were offline when a run-mate used a strongbox; they get the promotion when they log back in. */
public final class PendingPromotions {
    private final Set<UUID> ids = new HashSet<>();

    public void add(UUID id) { ids.add(id); }

    /** True the first time for an added id, then false. */
    public boolean take(UUID id) { return ids.remove(id); }

    public List<String> save() {
        List<String> out = new ArrayList<>();
        for (UUID id : ids) out.add(id.toString());
        return out;
    }

    public void load(List<String> saved) {
        ids.clear();
        for (String s : saved) {
            try { ids.add(UUID.fromString(s)); } catch (IllegalArgumentException ignored) { }
        }
    }
}
