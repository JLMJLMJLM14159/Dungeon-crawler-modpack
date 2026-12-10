package com.manacharms;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.ForgeConfigSpec;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * A charm. Its tooltip is its "item.manacharms.<name>.tooltip" lang line, plus its mana cost if it has one.
 * If the charm has a key, the line's %s shows the key it is bound to (e.g. "C").
 * What a charm does lives elsewhere (e.g. {@link Dash}); use {@link Charms#wears} to check it's worn.
 */
public class CharmItem extends Item {
    @Nullable
    private final ForgeConfigSpec.DoubleValue cost;
    @Nullable
    private final String key;

    public CharmItem(Properties properties, @Nullable ForgeConfigSpec.DoubleValue cost) {
        this(properties, cost, null);
    }

    /** @param key the charm's key mapping name (e.g. "key.manacharms.dash_key"), shown in the tooltip */
    public CharmItem(Properties properties, @Nullable ForgeConfigSpec.DoubleValue cost, @Nullable String key) {
        super(properties);
        this.cost = cost;
        this.key = key;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        Component line = key == null
                ? Component.translatable(getDescriptionId() + ".tooltip")
                : Component.translatable(getDescriptionId() + ".tooltip",
                        Component.keybind(key).withStyle(ChatFormatting.YELLOW));
        tooltip.add(line.copy().withStyle(ChatFormatting.GRAY));
        if (cost != null && Config.SPEC.isLoaded()) // the server config only exists once a world is open
            tooltip.add(Component.translatable("manacharms.cost", fmt(cost.get())).withStyle(ChatFormatting.BLUE));
        tooltip.add(Component.translatable("manacharms.wear").withStyle(ChatFormatting.DARK_GRAY));
    }

    private static String fmt(double d) {
        return d == Math.floor(d) ? String.valueOf((long) d) : String.valueOf(d);
    }
}
