package com.baseshop;

import com.deeppockets.api.DeepPocketsApi;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** Everything that touches Deep Pockets. Only loaded when it's installed. */
final class DpBridge {
    private DpBridge() {}

    static List<DeepPocketsApi.SafeEntry> safe(ServerPlayer p) {
        return DeepPocketsApi.safeContents(p);
    }

    static long take(ServerPlayer p, ItemStack exact, long n) {
        return DeepPocketsApi.takeSafe(p, s -> ItemStack.isSameItemSameTags(s, exact), n);
    }

    static void give(ServerPlayer p, ItemStack s) {
        DeepPocketsApi.giveSafe(p, s);
    }
}
