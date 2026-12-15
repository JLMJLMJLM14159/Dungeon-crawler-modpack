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
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.SlotResult;

import java.util.ArrayList;
import java.util.List;

/** Who wears which effect, and how strong it is. Works for modular rings/charms and the old one-per-effect items. */
public final class Charms {
    private Charms() {}

    /** True if the entity wears a ring or charm with this effect in a Curios slot. */
    public static boolean wears(LivingEntity entity, Effect effect) {
        return !worn(entity, effect).isEmpty();
    }

    /** The worn ring or charm with this effect, or empty. */
    public static ItemStack worn(LivingEntity entity, Effect effect) {
        return CuriosApi.getCuriosInventory(entity).resolve()
                .flatMap(h -> h.findFirstCurio(stack -> ModularCharms.effect(stack) == effect))
                .map(SlotResult::stack).orElse(ItemStack.EMPTY);
    }

    /** How strong the worn ring or charm with this effect is (1 = as configured). */
    public static double power(LivingEntity entity, Effect effect) {
        ItemStack stack = worn(entity, effect);
        return stack.isEmpty() ? 1.0 : power(stack, entity);
    }

    /** (1 + band bonus) × the power add-ons give it ({@link CharmPowerEvent}, e.g. Charm Leveling). */
    public static double power(ItemStack stack, @Nullable LivingEntity wearer) {
        CharmPowerEvent e = new CharmPowerEvent(stack, wearer);
        MinecraftForge.EVENT_BUS.post(e);
        return combine(ModularCharms.bandBonus(stack), e.getPower());
    }

    /** Band bonus (0.2 = +20%) times level power (never below 1). */
    static double combine(double bandBonus, double levelPower) {
        return (1 + bandBonus) * Math.max(1, levelPower);
    }

    /** A worn ring did its thing: tells add-ons ({@link CharmUsedEvent}). */
    public static void used(ServerPlayer player, Effect effect) {
        ItemStack stack = worn(player, effect);
        if (!stack.isEmpty()) MinecraftForge.EVENT_BUS.post(new CharmUsedEvent(player, stack));
    }

    /** Only one of each effect: false if another slot already holds a ring or charm with the same effect. */
    public static boolean canEquip(SlotContext slot, ItemStack stack) {
        Effect effect = ModularCharms.effect(stack);
        if (effect == null) return true;
        List<Effect> elsewhere = new ArrayList<>();
        CuriosApi.getCuriosInventory(slot.entity()).ifPresent(h -> {
            for (SlotResult r : h.findCurios(s -> ModularCharms.effect(s) != null)) {
                boolean same = r.slotContext().identifier().equals(slot.identifier())
                        && r.slotContext().index() == slot.index();
                if (!same) elsewhere.add(ModularCharms.effect(r.stack()));
            }
        });
        return ModularRules.canWear(elsewhere, effect);
    }

    // ---- Old Item-based calls, kept for add-ons built against Mana Charms 1.x ----

    /** @deprecated use {@link #wears(LivingEntity, Effect)}. */
    @Deprecated
    public static boolean wears(LivingEntity entity, Item charm) {
        Effect effect = effectOf(charm);
        return effect != null && wears(entity, effect);
    }

    /** @deprecated use {@link #worn(LivingEntity, Effect)}. */
    @Deprecated
    public static ItemStack worn(LivingEntity entity, Item charm) {
        Effect effect = effectOf(charm);
        return effect == null ? ItemStack.EMPTY : worn(entity, effect);
    }

    /** @deprecated use {@link #power(LivingEntity, Effect)}. */
    @Deprecated
    public static double power(LivingEntity entity, Item charm) {
        Effect effect = effectOf(charm);
        return effect == null ? 1.0 : power(entity, effect);
    }

    @Nullable
    private static Effect effectOf(Item charm) {
        return ModularCharms.effect(new ItemStack(charm));
    }

    /** Endless Generation's downed players can't use rings. */
    public static boolean down(LivingEntity entity) {
        return entity.getTags().contains("endlessgeneration_downed");
    }
}
