package com.manadash;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Wear it in a Curios charm slot to dash with the Dash key. Made a charm by the curios:charm item tag. */
public class DashCharmItem extends Item {
    public DashCharmItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.manadash.dash_charm.tooltip").withStyle(ChatFormatting.GRAY));
        if (Config.SPEC.isLoaded()) // the server config only exists once a world is open
            tooltip.add(Component.translatable("item.manadash.dash_charm.cost", fmt(Config.DASH_COST.get()))
                    .withStyle(ChatFormatting.BLUE));
    }

    private static String fmt(double d) {
        return d == Math.floor(d) ? String.valueOf((long) d) : String.valueOf(d);
    }
}
