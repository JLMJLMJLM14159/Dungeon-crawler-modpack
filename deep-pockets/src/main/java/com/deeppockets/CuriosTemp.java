package com.deeppockets;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.fml.ModList;

import java.lang.reflect.Method;
import java.util.function.Predicate;

/**
 * Temporary rings and charms that are equipped in Curios slots are lost on death, like the rest of Temporary, even
 * when Endless Generation keeps the inventory (its keep rule runs first; Curios uses the last rule that matches).
 * Reflection, so Curios stays optional.
 */
final class CuriosTemp {
    private CuriosTemp() {}

    @SuppressWarnings({"unchecked", "rawtypes"})
    static void register() {
        if (!ModList.get().isLoaded("curios")) return;
        try {
            Class<? extends Event> event = (Class<? extends Event>) Class.forName("top.theillusivec4.curios.api.event.DropRulesEvent");
            Class rule = Class.forName("top.theillusivec4.curios.api.type.capability.ICurio$DropRule");
            Object destroy = Enum.valueOf(rule, "DESTROY");
            Method addOverride = event.getMethod("addOverride", Predicate.class, rule);
            Predicate<ItemStack> temporary = Marks::isMarked;
            MinecraftForge.EVENT_BUS.addListener(EventPriority.LOW, false, (Class) event, e -> {
                if (((LivingEvent) e).getEntity() instanceof Player) {
                    try { addOverride.invoke(e, temporary, destroy); }
                    catch (ReflectiveOperationException ex) { DeepPockets.LOGGER.warn("Couldn't drop temporary curios on death", ex); }
                }
            });
        } catch (ReflectiveOperationException ex) {
            DeepPockets.LOGGER.warn("Curios is installed but its drop rules couldn't be found", ex);
        }
    }
}
