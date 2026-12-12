package com.dungeonskills.rewards;

import com.dungeonskills.core.WeaponMatch;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.ModList;
import net.puffish.skillsmod.api.reward.RewardConfigContext;
import net.puffish.skillsmod.api.reward.RewardDisposeContext;
import net.puffish.skillsmod.api.util.Problem;
import net.puffish.skillsmod.api.util.Result;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * A bonus only while one of some weapons is in the main hand. Data:
 * {"weapons": ["greatsword", "#minecraft:bows"], "attribute": "minecraft:generic.attack_damage", "amount": 0.1,
 * "operation": "multiply_base"}. Several skills with the same reward add up (amount × skills unlocked).
 */
public final class WeaponAttributeReward extends Counted {
    private static final Set<Counted> LIVE = newLiveSet();

    private final List<String> weapons;
    private final Attribute attribute;
    private final double amount;
    private final AttributeModifier.Operation operation;
    private final UUID modifierId = UUID.randomUUID();

    private WeaponAttributeReward(List<String> weapons, Attribute attribute, double amount, AttributeModifier.Operation operation) {
        super(LIVE);
        this.weapons = weapons;
        this.attribute = attribute;
        this.amount = amount;
        this.operation = operation;
    }

    public static Result<WeaponAttributeReward, Problem> create(RewardConfigContext ctx) {
        return ctx.getData().andThen(d -> {
            JsonObject o = d.getJson().getAsJsonObject();
            if (!o.has("weapons") || !o.has("attribute") || !o.has("amount") || !o.has("operation"))
                return Result.failure(Problem.message("weapon_attribute needs \"weapons\", \"attribute\", \"amount\" and \"operation\""));
            List<String> weapons = new ArrayList<>();
            for (JsonElement w : o.getAsJsonArray("weapons")) weapons.add(w.getAsString());
            Attribute attr = BuiltInRegistries.ATTRIBUTE.get(new ResourceLocation(o.get("attribute").getAsString()));
            if (attr == null) return Result.failure(Problem.message("Unknown attribute " + o.get("attribute").getAsString()));
            AttributeModifier.Operation op = switch (o.get("operation").getAsString().toLowerCase(Locale.ROOT)) {
                case "addition" -> AttributeModifier.Operation.ADDITION;
                case "multiply_base" -> AttributeModifier.Operation.MULTIPLY_BASE;
                case "multiply_total" -> AttributeModifier.Operation.MULTIPLY_TOTAL;
                default -> null;
            };
            if (op == null) return Result.failure(Problem.message("operation must be addition, multiply_base or multiply_total"));
            return Result.success(new WeaponAttributeReward(weapons, attr, o.get("amount").getAsDouble(), op));
        });
    }

    @Override
    void changed(ServerPlayer p) { apply(p, this); }

    /** Adds or removes every weapon bonus for what's in the player's main hand now. */
    public static void applyAll(ServerPlayer p) {
        for (Counted r : LIVE) apply(p, (WeaponAttributeReward) r);
    }

    private static void apply(ServerPlayer p, WeaponAttributeReward r) {
        AttributeInstance inst = p.getAttribute(r.attribute);
        if (inst == null) return;
        int n = r.count(p);
        boolean on = n > 0 && matches(r.weapons, p.getMainHandItem());
        AttributeModifier current = inst.getModifier(r.modifierId);
        double want = r.amount * n;
        if (on && current != null && current.getAmount() == want) return;
        if (current != null) inst.removeModifier(r.modifierId);
        if (on) inst.addTransientModifier(new AttributeModifier(r.modifierId, "Dungeon Skills weapon bonus", want, r.operation));
    }

    static boolean matches(List<String> weapons, ItemStack stack) {
        if (stack.isEmpty()) return false;
        Set<String> tags = stack.getTags().map(t -> t.location().toString()).collect(Collectors.toSet());
        Set<String> modules = ModList.get().isLoaded("miapi") ? Miapi.moduleNames(stack) : Set.of();
        return WeaponMatch.matches(weapons, modules, tags);
    }

    @Override
    public void dispose(RewardDisposeContext ctx) {
        MinecraftServer server = ctx.getServer();
        if (server != null) for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            AttributeInstance inst = p.getAttribute(attribute);
            if (inst != null) inst.removeModifier(modifierId);
        }
        super.dispose(ctx);
    }

    /** Only loaded when Modular Item API (Truly Modular) is installed. */
    private static final class Miapi {
        static Set<String> moduleNames(ItemStack stack) {
            Set<String> out = new HashSet<>();
            smartin.miapi.modules.ItemModule.ModuleInstance root = smartin.miapi.modules.ItemModule.getModules(stack);
            if (root == null) return out;
            for (smartin.miapi.modules.ItemModule.ModuleInstance m : root.allSubModules()) {
                if (m.module != null) out.add(m.module.getName());
            }
            return out;
        }
    }
}
