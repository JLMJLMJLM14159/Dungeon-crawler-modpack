package com.manacharms;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import top.theillusivec4.curios.api.CuriosApi;

public final class Charms {
    private Charms() {}

    /** True if the entity is wearing this charm in a Curios slot. */
    public static boolean wears(LivingEntity entity, Item charm) {
        return CuriosApi.getCuriosInventory(entity).map(h -> h.isEquipped(charm)).orElse(false);
    }
}
