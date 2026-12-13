package com.endlessgeneration;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.fml.ModList;

import java.lang.reflect.Method;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Curios takes equipped curios (rings, charms...) out of their slots and adds them to the death drops, which a
 * kept-inventory death cancels, so they were lost. This tells Curios to leave them in their slots instead; Curios copies
 * the slots to the respawned player. Reflection, so Curios stays optional.
 */
final class CuriosKeep {
    private CuriosKeep() {}

    @SuppressWarnings({"unchecked", "rawtypes"})
    static void register(Predicate<UUID> keeping) {
        if (!ModList.get().isLoaded("curios")) return;
        try {
            Class<? extends Event> event = (Class<? extends Event>) Class.forName("top.theillusivec4.curios.api.event.DropRulesEvent");
            Class rule = Class.forName("top.theillusivec4.curios.api.type.capability.ICurio$DropRule");
            Object alwaysKeep = Enum.valueOf(rule, "ALWAYS_KEEP");
            Method addOverride = event.getMethod("addOverride", Predicate.class, rule);
            Predicate<ItemStack> any = stack -> true;
            MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, (Class) event, e -> {
                if (((LivingEvent) e).getEntity() instanceof ServerPlayer p && keeping.test(p.getUUID())) {
                    try { addOverride.invoke(e, any, alwaysKeep); }
                    catch (ReflectiveOperationException ex) { EndlessGeneration.LOGGER.warn("Couldn't keep curios on death", ex); }
                }
            });
        } catch (ReflectiveOperationException ex) {
            EndlessGeneration.LOGGER.warn("Curios is installed but its drop rules couldn't be found; equipped curios may drop on death in a run", ex);
        }
    }
}
