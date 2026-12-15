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
        describe(tooltip);
        double power = Charms.power(stack, null);
        if (power > 1.0)
            tooltip.add(Component.translatable("manacharms.power", Math.round((power - 1) * 100)).withStyle(ChatFormatting.LIGHT_PURPLE));
        cost(tooltip);
        tooltip.add(Component.translatable("manacharms.wear." + slot).withStyle(ChatFormatting.DARK_GRAY));
    }

    /** The effect's description line (shared with modular rings and charms of this effect). */
    public void describe(List<Component> tooltip) {
        tooltip.add(Component.translatable(getDescriptionId() + ".tooltip", args.get()).withStyle(ChatFormatting.GRAY));
    }

    /** The effect's mana cost line, if it has one. */
    public void cost(List<Component> tooltip) {
        if (cost != null)
            tooltip.add(Component.translatable("manacharms.cost", fmt(Config.v(cost))).withStyle(ChatFormatting.BLUE));
    }

    /** "ring" or "charm". */
    public String slot() {
        return slot;
    }

    /** The effect's attribute modifiers at a power, for a ring or charm worn in a slot. */
    public Multimap<Attribute, AttributeModifier> modifiers(UUID uuid, double power) {
        ImmutableMultimap.Builder<Attribute, AttributeModifier> b = ImmutableMultimap.builder();
        if (attributes != null) attributes.add(uuid, power, b);
        return b.build();
    }

    /** The old item for an effect, which holds its description, cost and attribute modifiers. */
    @Nullable
    public static CharmItem of(Effect effect) {
        Item item = net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(
                net.minecraft.resources.ResourceLocation.tryParse(effect.legacyItem()));
        return item instanceof CharmItem c ? c : null;
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getAttributeModifiers(SlotContext slot, UUID uuid, ItemStack stack) {
        if (attributes == null) return ICurioItem.super.getAttributeModifiers(slot, uuid, stack);
        return modifiers(uuid, Charms.power(stack, slot.entity()));
    }

    /** Only one of each effect: wearing two Mana Crystals (old or modular) doesn't stack. */
    @Override
    public boolean canEquip(SlotContext slot, ItemStack stack) {
        return Charms.canEquip(slot, stack);
    }

    // ---- Old items turn into modular ones (iron band), keeping their NBT (e.g. Weapon Leveling's level and XP) ----

    @Override
    public void inventoryTick(ItemStack stack, Level level, net.minecraft.world.entity.Entity entity, int slot, boolean selected) {
        if (level.isClientSide || !(entity instanceof net.minecraft.world.entity.player.Player player)) return;
        ItemStack modular = toModular(stack);
        if (modular.isEmpty()) return;
        net.minecraft.world.entity.player.Inventory inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            if (inv.getItem(i) == stack) {
                inv.setItem(i, modular);
                return;
            }
        }
    }

    @Override
    public void curioTick(SlotContext slot, ItemStack stack) {
        if (slot.entity().level().isClientSide) return;
        ItemStack modular = toModular(stack);
        if (modular.isEmpty()) return;
        top.theillusivec4.curios.api.CuriosApi.getCuriosInventory(slot.entity()).ifPresent(h ->
                h.setEquippedCurio(slot.identifier(), slot.index(), modular));
    }

    private static boolean warnedNoConversion;

    /** The modular ring or charm an old one becomes (iron band, same NBT), or empty if it has no effect or the modular one wouldn't work. */
    public static ItemStack toModular(ItemStack old) {
        Effect effect = Effect.byLegacyItem(String.valueOf(
                net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(old.getItem())));
        if (effect == null) return ItemStack.EMPTY;
        ItemStack modular = ModularCharms.make(effect, "iron");
        if (!ModularRules.keepsEffect(effect, ModularCharms.effect(modular))) {
            if (!warnedNoConversion) {
                warnedNoConversion = true;
                ManaCharms.LOGGER.warn("Can't turn {} into a modular one: its stone ({}) has no Truly Modular material; keeping the old item",
                        old.getItem(), effect.id());
            }
            return ItemStack.EMPTY;
        }
        if (old.hasTag()) {
            net.minecraft.nbt.CompoundTag tag = old.getTag().copy();
            if (modular.hasTag()) tag.merge(modular.getTag());
            modular.setTag(tag);
        }
        return modular;
    }

    static String fmt(double d) {
        return d == Math.floor(d) ? String.valueOf((long) d) : String.valueOf(d);
    }
}
