package com.endlessgenerationmap;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Worn in the helmet slot instead of a helmet: no armour, but the boss room shows on the map. */
public final class SeekersCirclet extends Item implements Equipable {
    public SeekersCirclet(Properties props) { super(props); }

    @Override public EquipmentSlot getEquipmentSlot() { return EquipmentSlot.HEAD; }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return swapWithEquipmentSlot(this, level, player, hand);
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
