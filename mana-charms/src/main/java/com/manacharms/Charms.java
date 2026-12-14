package com.manacharms;

import com.manacharms.api.CharmPowerEvent;
import com.manacharms.api.CharmUsedEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import org.jetbrains.annotations.Nullable;
import top.theillusivec4.curios.api.CuriosApi;

public final class Charms {
    private Charms() {}

    /** True if the entity is wearing this charm in a Curios slot. */
    public static boolean wears(LivingEntity entity, Item charm) {
        return CuriosApi.getCuriosInventory(entity).map(h -> h.isEquipped(charm)).orElse(false);
    }

    /** The worn stack of this charm, or empty. */
    public static ItemStack worn(LivingEntity entity, Item charm) {
        return CuriosApi.getCuriosInventory(entity).resolve().flatMap(h -> h.findFirstCurio(charm)).map(r -> r.stack()).orElse(ItemStack.EMPTY);
    }

    /** How strong this worn charm is (1 = as configured), from {@link CharmPowerEvent}. */
    public static double power(LivingEntity entity, Item charm) {
        ItemStack stack = worn(entity, charm);
        return stack.isEmpty() ? 1.0 : power(stack, entity);
    }

    public static double power(ItemStack stack, @Nullable LivingEntity wearer) {
        CharmPowerEvent e = new CharmPowerEvent(stack, wearer);
        MinecraftForge.EVENT_BUS.post(e);
        return Math.max(1.0, e.getPower());
    }

    /** A worn ring did its thing: tells add-ons ({@link CharmUsedEvent}). */
    public static void used(ServerPlayer player, Item charm) {
        ItemStack stack = worn(player, charm);
        if (!stack.isEmpty()) MinecraftForge.EVENT_BUS.post(new CharmUsedEvent(player, stack));
    }

    /** Endless Generation's downed players can't use rings. */
    public static boolean down(LivingEntity entity) {
        return entity.getTags().contains("endlessgeneration_downed");
    }
}
