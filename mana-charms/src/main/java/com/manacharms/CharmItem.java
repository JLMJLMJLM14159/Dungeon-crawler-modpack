package com.manacharms;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.ForgeConfigSpec;
import org.jetbrains.annotations.Nullable;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * A charm. Its tooltip is its "item.manacharms.<name>.tooltip" lang line (filled in with {@code args}, e.g. the key
 * it uses), plus its mana cost if it has one. Only one of each charm can be worn at a time.
 * What a charm does lives elsewhere (e.g. {@link Dash}); use {@link Charms#wears} to check it's worn. Passive charms
 * give attribute modifiers while worn ({@code attributes}).
 */
public class CharmItem extends Item implements ICurioItem {
    /** The attribute modifiers a passive charm gives, at a power (1 = as configured, see {@link Charms#power}). */
    @FunctionalInterface
    public interface Modifiers {
        void add(UUID uuid, double power, ImmutableMultimap.Builder<Attribute, AttributeModifier> builder);
    }

    /** "ring" or "charm": the Curios slot it goes in (for the tooltip). */
    private final String slot;
    @Nullable
    private final ForgeConfigSpec.DoubleValue cost;
    private final Supplier<Object[]> args;
    @Nullable
    private final Modifiers attributes;

    public CharmItem(Properties properties, String slot, @Nullable ForgeConfigSpec.DoubleValue cost, Supplier<Object[]> args,
                     @Nullable Modifiers attributes) {
        super(properties);
        this.slot = slot;
        this.cost = cost;
        this.args = args;
        this.attributes = attributes;
    }

    /** Tooltip argument: the key a key mapping is bound to, e.g. "C". */
    public static Supplier<Object[]> key(String keyMapping) {
        return () -> new Object[]{Component.keybind(keyMapping).withStyle(ChatFormatting.YELLOW)};
    }

    /** Tooltip arguments: config values. */
    public static Supplier<Object[]> values(Supplier<?>... values) {
        return () -> {
            Object[] out = new Object[values.length];
            for (int i = 0; i < values.length; i++) {
                Object v = values[i].get();
                out[i] = Component.literal(v instanceof Double d ? fmt(d) : String.valueOf(v)).withStyle(ChatFormatting.WHITE);
            }
            return out;
        };
    }

    public static Supplier<Object[]> none() {
        return () -> new Object[0];
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(getDescriptionId() + ".tooltip", args.get()).withStyle(ChatFormatting.GRAY));
        double power = Charms.power(stack, null);
        if (power > 1.0)
            tooltip.add(Component.translatable("manacharms.power", Math.round((power - 1) * 100)).withStyle(ChatFormatting.LIGHT_PURPLE));
        if (cost != null)
            tooltip.add(Component.translatable("manacharms.cost", fmt(Config.v(cost))).withStyle(ChatFormatting.BLUE));
        tooltip.add(Component.translatable("manacharms.wear." + slot).withStyle(ChatFormatting.DARK_GRAY));
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getAttributeModifiers(SlotContext slot, UUID uuid, ItemStack stack) {
        if (attributes == null) return ICurioItem.super.getAttributeModifiers(slot, uuid, stack);
        ImmutableMultimap.Builder<Attribute, AttributeModifier> b = ImmutableMultimap.builder();
        attributes.add(uuid, Charms.power(stack, slot.entity()), b);
        return b.build();
    }

    /** Only one of each: wearing two Mana Crystals doesn't stack. */
    @Override
    public boolean canEquip(SlotContext slot, ItemStack stack) {
        return CuriosApi.getCuriosInventory(slot.entity()).map(h -> h.findCurios(this).stream().allMatch(r ->
                r.slotContext().identifier().equals(slot.identifier()) && r.slotContext().index() == slot.index()))
                .orElse(true);
    }

    static String fmt(double d) {
        return d == Math.floor(d) ? String.valueOf((long) d) : String.valueOf(d);
    }
}
