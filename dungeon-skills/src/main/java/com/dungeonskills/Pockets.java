package com.dungeonskills;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraftforge.fml.ModList;

/** Deep Pockets storage, when it's installed (Safe storage only). */
final class Pockets {
    private Pockets() {}

    static long count(ServerPlayer p, Item item) {
        return ModList.get().isLoaded("deeppockets") ? Api.count(p, item) : 0;
    }

    static long take(ServerPlayer p, Item item, long n) {
        return n > 0 && ModList.get().isLoaded("deeppockets") ? Api.take(p, item, n) : 0;
    }

    /** Only loaded when Deep Pockets is installed. */
    private static final class Api {
        static long count(ServerPlayer p, Item item) {
            return com.deeppockets.api.DeepPocketsApi.countSafe(p, s -> s.is(item));
        }

        static long take(ServerPlayer p, Item item, long n) {
            return com.deeppockets.api.DeepPocketsApi.takeSafe(p, s -> s.is(item), n);
        }
    }
}
