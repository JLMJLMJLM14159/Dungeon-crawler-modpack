package com.manacharms;

import com.google.common.collect.Multimap;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import smartin.miapi.item.modular.ModularItem;
import smartin.miapi.item.modular.PlatformModularItemMethods;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

import java.util.List;
import java.util.UUID;

/**
 * The modular ring ({@code ring = true}: a band and a stone) or charm (a necklace and a stone), built at Truly
 * Modular's workbench. The stone's material picks the effect ({@link ModularCharms#effect}), the band's material how
 * strong it is ({@link ModularCharms#bandBonus}). What the effect does, costs and says comes from the old item of that
 * effect ({@link CharmItem#of}).
 */
public class ModularCharmItem extends Item implements PlatformModularItemMethods, ModularItem, ICurioItem {
    private final boolean ring;

    public ModularCharmItem(boolean ring) {
        super(new Item.Properties().stacksTo(1));
        this.ring = ring;
    }

    /** True for the ring, false for the charm. */
    public boolean ring() {
        return ring;
    }

    /** "Bolt Ring", "Strength Charm"; plain "Ring"/"Charm" with no stone. */
    @Override
    public Component getName(ItemStack stack) {
        Effect effect = ModularCharms.effect(stack);
        if (effect == null) return super.getName(stack);
        return Component.translatable("item." + ManaCharms.MOD_ID + "." + effect.legacyPath());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        Effect effect = ModularCharms.effect(stack);
        CharmItem legacy = effect == null ? null : CharmItem.of(effect);
        if (effect == null) {
            tooltip.add(Component.translatable(ModularCharms.missingStone(stack)
                    ? "manacharms.tooltip.no_stone" : "manacharms.tooltip.unknown_stone").withStyle(ChatFormatting.RED));
        } else if (legacy != null) {
            legacy.describe(tooltip);
        }
        String band = ModularCharms.bandMaterial(stack);
        if (band != null) {
            tooltip.add(Component.translatable(ring ? "manacharms.tooltip.band" : "manacharms.tooltip.necklace",
                    Component.translatableWithFallback("manacharms.band." + band, band)).withStyle(ChatFormatting.GRAY));
        }
        if (effect != null) {
            double power = Charms.power(stack, null);
            if (Math.round((power - 1) * 100) != 0) {
                tooltip.add(Component.translatable("manacharms.tooltip.power",
                        String.format("%+d%%", Math.round((power - 1) * 100))).withStyle(ChatFormatting.BLUE));
            }
            if (legacy != null) legacy.cost(tooltip);
        }
        tooltip.add(Component.translatable("manacharms.wear." + (ring ? "ring" : "charm")).withStyle(ChatFormatting.DARK_GRAY));
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getAttributeModifiers(SlotContext slot, UUID uuid, ItemStack stack) {
        Effect effect = ModularCharms.effect(stack);
        CharmItem legacy = effect == null ? null : CharmItem.of(effect);
        if (legacy == null) return ICurioItem.super.getAttributeModifiers(slot, uuid, stack);
        return legacy.modifiers(uuid, Charms.power(stack, slot.entity()));
    }

    /** Only one of each effect, whatever the band. */
    @Override
    public boolean canEquip(SlotContext slot, ItemStack stack) {
        return Charms.canEquip(slot, stack);
    }
}
