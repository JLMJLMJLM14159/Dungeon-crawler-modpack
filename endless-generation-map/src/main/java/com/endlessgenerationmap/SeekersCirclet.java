package com.endlessgenerationmap;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Worn in the helmet slot instead of a helmet: no armour, but the boss room shows on the map. It's an ArmorItem only so
 * it's drawn on the head as a thin gold band (textures/models/armor) instead of the flat inventory icon.
 */
public final class SeekersCirclet extends ArmorItem {
    private static final String TEXTURE = EndlessGenerationMap.MOD_ID + ":textures/models/armor/seekers_circlet_layer_1.png";

    /** No armour, no toughness, no durability, not enchantable. */
    private static final ArmorMaterial NONE = new ArmorMaterial() {
        @Override public int getDurabilityForType(Type type) { return 0; }
        @Override public int getDefenseForType(Type type) { return 0; }
        @Override public int getEnchantmentValue() { return 0; }
        @Override public SoundEvent getEquipSound() { return SoundEvents.ARMOR_EQUIP_GOLD; }
        @Override public Ingredient getRepairIngredient() { return Ingredient.EMPTY; }
        @Override public String getName() { return EndlessGenerationMap.MOD_ID + ":seekers_circlet"; }
        @Override public float getToughness() { return 0; }
        @Override public float getKnockbackResistance() { return 0; }
    };

    public SeekersCirclet(Properties props) { super(NONE, Type.HELMET, props); }

    /** No "When on Head: +0 Armor" lines. */
    @Override
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        return ImmutableMultimap.of();
    }

    @Override public boolean isEnchantable(ItemStack stack) { return false; }
    @Override public boolean isBookEnchantable(ItemStack stack, ItemStack book) { return false; }

    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
        return TEXTURE;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.translatable("item.endlessgenerationmap.seekers_circlet.tip").withStyle(ChatFormatting.RED));
        tip.add(Component.translatable("item.endlessgenerationmap.seekers_circlet.tip2").withStyle(ChatFormatting.GRAY));
    }

    /** Whether the player is wearing one. */
    public static boolean worn(Player p) {
        return p.getItemBySlot(EquipmentSlot.HEAD).is(EndlessGenerationMap.SEEKERS_CIRCLET.get());
    }
}
