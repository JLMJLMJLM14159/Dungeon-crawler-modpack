package com.dungeonskills.rewards;

import com.dungeonskills.core.Gifts;
import com.google.gson.JsonObject;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.fml.ModList;
import net.puffish.skillsmod.api.reward.RewardConfigContext;
import net.puffish.skillsmod.api.reward.RewardUpdateContext;
import net.puffish.skillsmod.api.util.Problem;
import net.puffish.skillsmod.api.util.Result;

import java.util.Set;

/**
 * Hands over an item when the skill is picked (not again on join or /reload). Data:
 * {"item": "miapi:modular_dagger", "miapi_modules": {...}, "count": 1, "slot": "hotbar.0", "fallback": "minecraft:iron_sword"}.
 * "nbt" (SNBT) sets the item's tag; "miapi_modules" (a Truly Modular module tree, as in its modular_converter files)
 * is stored as the tag's miapi_modules text.
 * "slot" is "hotbar.0"-"hotbar.8", "offhand" or "curios:<slot>" (worn, e.g. "curios:ring"); if it's taken, the item
 * goes into the inventory, or is dropped. "fallback" is given instead when "item" isn't installed.
 */
public final class GiveItemReward extends Counted {
    private static final Set<Counted> LIVE = newLiveSet();

    private final ItemStack stack;
    private final String slot;

    private GiveItemReward(ItemStack stack, String slot) {
        super(LIVE);
        this.stack = stack;
        this.slot = slot;
    }

    public static Result<GiveItemReward, Problem> create(RewardConfigContext ctx) {
        return ctx.getData().andThen(d -> {
            JsonObject o = d.getJson().getAsJsonObject();
            if (!o.has("item")) return Result.failure(Problem.message("give_item needs \"item\""));
            Item item = find(o.get("item").getAsString());
            CompoundTag nbt = null;
            if (item == null && o.has("fallback")) item = find(o.get("fallback").getAsString());
            else if (item != null && o.has("nbt")) {
                try {
                    nbt = TagParser.parseTag(o.get("nbt").getAsString());
                } catch (CommandSyntaxException e) {
                    return Result.failure(Problem.message("give_item: bad nbt: " + e.getMessage()));
                }
            }
            if (item == null) return Result.failure(Problem.message("give_item: unknown item " + o.get("item").getAsString()));
            ItemStack s = new ItemStack(item, o.has("count") ? o.get("count").getAsInt() : 1);
            if (nbt != null) s.setTag(nbt);
            if (o.has("miapi_modules") && find(o.get("item").getAsString()) != null)
                s.getOrCreateTag().putString("miapi_modules", o.get("miapi_modules").toString());
            return Result.success(new GiveItemReward(s, o.has("slot") ? o.get("slot").getAsString() : ""));
        });
    }

    private static Item find(String id) {
        Item item = BuiltInRegistries.ITEM.get(new ResourceLocation(id));
        return item == Items.AIR ? null : item;
    }

    @Override
    public void update(RewardUpdateContext ctx) {
        ServerPlayer p = ctx.getPlayer();
        int before = count(p);
        super.update(ctx);
        for (int i = Gifts.toGive(before, ctx.getCount(), ctx.isAction()); i > 0; i--) give(p, stack.copy());
    }

    private void give(ServerPlayer p, ItemStack s) {
        int hotbar = Gifts.hotbarIndex(slot);
        String curios = Gifts.curiosSlot(slot);
        if (hotbar >= 0 && p.getInventory().getItem(hotbar).isEmpty()) {
            p.getInventory().setItem(hotbar, s);
            return;
        }
        if (slot.equals("offhand") && p.getOffhandItem().isEmpty()) {
            p.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, s);
            return;
        }
        if (curios != null && ModList.get().isLoaded("curios") && Curios.wear(p, curios, s)) return;
        if (!p.getInventory().add(s)) p.drop(s, false);
    }

    /** Only loaded when Curios is installed. */
    private static final class Curios {
        static boolean wear(ServerPlayer p, String slotType, ItemStack s) {
            return top.theillusivec4.curios.api.CuriosApi.getCuriosInventory(p).map(inv -> {
                if (inv.isEquipped(s.getItem())) return false;   // Mana Charms: one of each
                return inv.getStacksHandler(slotType).map(h -> {
                    var stacks = h.getStacks();
                    for (int i = 0; i < stacks.getSlots(); i++) {
                        if (stacks.getStackInSlot(i).isEmpty()) {
                            stacks.setStackInSlot(i, s);
                            return true;
                        }
                    }
                    return false;
                }).orElse(false);
            }).orElse(false);
        }
    }
}
