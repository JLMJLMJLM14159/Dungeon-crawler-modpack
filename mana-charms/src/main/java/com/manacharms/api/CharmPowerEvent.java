package com.manacharms.api;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.Event;
import org.jetbrains.annotations.Nullable;

/**
 * Asked whenever a ring or charm's main number is used (Bolt's damage, Dash's distance, a charm's bonus...), on the
 * Forge event bus, on both sides. Add-ons raise {@link #getPower()} (1 = as configured) to make it stronger, e.g. by
 * the item's level. Mana costs, cooldowns and the downsides of the Glass and Berserker charms don't change.
 */
public class CharmPowerEvent extends Event {
    private final ItemStack stack;
    @Nullable
    private final LivingEntity wearer;
    private double power = 1.0;

    public CharmPowerEvent(ItemStack stack, @Nullable LivingEntity wearer) {
        this.stack = stack;
        this.wearer = wearer;
    }

    public ItemStack getStack() { return stack; }

    /** Who wears it, or null when it's only being shown (a tooltip). */
    @Nullable
    public LivingEntity getWearer() { return wearer; }

    public double getPower() { return power; }

    public void setPower(double power) { this.power = power; }
}
