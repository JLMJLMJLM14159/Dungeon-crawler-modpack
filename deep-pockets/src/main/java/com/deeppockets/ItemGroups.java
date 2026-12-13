package com.deeppockets;

import com.deeppockets.core.SortOrder;
import com.deeppockets.core.SortOrder.Group;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.*;

import java.util.Comparator;
import java.util.Set;

/** Which kind of item a stack is, for sorting the pockets panel. */
public final class ItemGroups {
    private static final Set<TagKey<Item>> MATERIAL_TAGS = Set.of(
            tag("forge", "ingots"), tag("forge", "gems"), tag("forge", "raw_materials"),
            tag("forge", "nuggets"), tag("forge", "dusts"), tag("forge", "rods"));
    private static final Set<Item> MATERIALS = Set.of(Items.STRING, Items.LEATHER, Items.FLINT, Items.BONE, Items.FEATHER,
            Items.GUNPOWDER, Items.BLAZE_ROD, Items.SLIME_BALL, Items.ENDER_PEARL);

    /** Pockets order: group, then name A–Z, then most worn first. */
    public static final Comparator<ItemStack> ORDER = (a, b) -> SortOrder.compare(
            of(a), a.getHoverName().getString(), a.getDamageValue(),
            of(b), b.getHoverName().getString(), b.getDamageValue());

    private ItemGroups() {}

    private static TagKey<Item> tag(String ns, String path) {
        return TagKey.create(Registries.ITEM, new ResourceLocation(ns, path));
    }

    public static Group of(ItemStack stack) {
        Item item = stack.getItem();
        Group modular = modular(item);
        if (modular != null) return modular;
        if (item instanceof SwordItem || item instanceof AxeItem || item instanceof TridentItem || item instanceof ProjectileWeaponItem)
            return Group.WEAPON;
        if (item instanceof ArmorItem || item instanceof ShieldItem || item instanceof ElytraItem) return Group.ARMOUR;
        if (item instanceof DiggerItem || item instanceof ShearsItem || item instanceof FishingRodItem || item instanceof FlintAndSteelItem)
            return Group.TOOL;
        if (stack.is(ItemTags.ARROWS) || item instanceof FireworkRocketItem) return Group.AMMO;
        if (item.isEdible()) return Group.FOOD;
        if (item instanceof PotionItem) return Group.POTION;
        if (stack.getTags().anyMatch(t -> t.location().getNamespace().equals("curios"))) return Group.CHARM;
        if (item instanceof BlockItem) return Group.BLOCK;
        if (MATERIALS.contains(item) || MATERIAL_TAGS.stream().anyMatch(stack::is)) return Group.MATERIAL;
        return Group.OTHER;
    }

    /** Truly Modular's items, by their class (they don't all extend the vanilla classes). */
    private static Group modular(Item item) {
        Class<?> c = item.getClass();
        if (!c.getName().startsWith("smartin.miapi.")) return null;
        return switch (c.getSimpleName()) {
            case "ModularSword", "ModularAxe", "ModularWeapon", "ModularBow", "ModularCrossbow", "ModularBoomerangItem" -> Group.WEAPON;
            case "ModularHelmet", "ModularChestPlate", "ModularLeggings", "ModularBoots", "ModularElytraItem" -> Group.ARMOUR;
            case "ModularPickaxe", "ModularShovel", "ModularHoe" -> Group.TOOL;
            case "ModularArrow" -> Group.AMMO;
            default -> null;
        };
    }
}
