package com.deeppockets.api;

import com.deeppockets.PocketsData;
import com.deeppockets.Storage;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import com.deeppockets.core.Routes;
import com.deeppockets.core.StackList;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * For other mods: read and spend what's in a player's Safe storage (never Temporary, which can't be used yet).
 * Server side only. Stable from Deep Pockets 1.2.0; {@link #safeContents} and {@link #giveSafe} from 1.9.0.
 */
public final class DeepPocketsApi {
    private DeepPocketsApi() {}

    /** How many matching items the player has in Safe storage. */
    public static long countSafe(ServerPlayer p, Predicate<ItemStack> match) {
        return PocketsData.of(p).safe.count(match);
    }

    /** Takes up to {@code n} matching items out of Safe storage (they're gone, not handed over). Returns how many. */
    public static long takeSafe(ServerPlayer p, Predicate<ItemStack> match, long n) {
        long taken = PocketsData.of(p).safe.takeMatching(match, n);
        if (taken > 0) Storage.changed(p);
        return taken;
    }

    /** One kind of item in Safe storage: {@code stack} is a copy of one of them, {@code count} how many there are. */
    public record SafeEntry(ItemStack stack, long count) {}

    /** What's in the player's Safe storage, in the panel's order. */
    public static List<SafeEntry> safeContents(ServerPlayer p) {
        List<SafeEntry> out = new ArrayList<>();
        for (StackList.Entry<ItemStack> e : PocketsData.of(p).safe.entries()) {
            ItemStack one = e.key().copy();
            one.setCount(1);
            out.add(new SafeEntry(one, e.count()));
        }
        return out;
    }

    /** Puts the stack into Safe storage (it ends up empty). */
    public static void giveSafe(ServerPlayer p, ItemStack s) {
        Storage.store(p, s, Routes.Section.SAFE);
    }
}
