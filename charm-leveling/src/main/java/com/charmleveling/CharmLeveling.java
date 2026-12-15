package com.charmleveling;

import com.manacharms.api.CharmPowerEvent;
import com.manacharms.api.CharmUsedEvent;
import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.registries.ForgeRegistries;
import net.weaponleveling.api.LevelingAPI;
import net.weaponleveling.data.mob_xp.MobXP;
import net.weaponleveling.data.mob_xp.MobXPLoader;
import org.slf4j.Logger;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotResult;

import java.util.List;

/**
 * Mana Charms' rings and charms level up with Lukas' Weapon Leveling. Its data (levelable_items/ring.json, charm.json) makes them
 * levelable with no XP of its own; this mod gives XP for kills while worn and for each use of a ring, and turns the
 * level into power through Mana Charms' CharmPowerEvent.
 */
@Mod(CharmLeveling.MOD_ID)
public class CharmLeveling {
    public static final String MOD_ID = "charmleveling";
    public static final Logger LOGGER = LogUtils.getLogger();
    /** The items that level (Mana Charms' rings and charms). */
    public static final TagKey<Item> LEVELABLE = ItemTags.create(new ResourceLocation(MOD_ID, "levelable"));

    public CharmLeveling() {
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, Config.SPEC);
        MinecraftForge.EVENT_BUS.register(CharmLeveling.class);
    }

    static boolean levels(ItemStack stack) {
        return !stack.isEmpty() && stack.is(LEVELABLE) && LevelingAPI.isLevelableItem(stack);
    }

    /** A level makes it stronger (on both sides: the tooltip shows it too). */
    @SubscribeEvent
    public static void power(CharmPowerEvent e) {
        ItemStack stack = e.getStack();
        if (!levels(stack)) return;
        com.manacharms.Effect effect = com.manacharms.ModularCharms.effect(stack);
        if (effect == null) return;
        double share = PowerRules.share(PowerRules.overrides(Config.PER_LEVEL_OVERRIDES.get()), effect.id(), Config.PER_LEVEL.get());
        e.setPower(e.getPower() * PowerRules.power(LevelingAPI.getLevel(stack), share));
    }

    /** A ring that worked gets a little XP. */
    @SubscribeEvent
    public static void used(CharmUsedEvent e) {
        int xp = Config.USE_XP.get();
        if (xp > 0 && levels(e.getStack())) LevelingAPI.applyXPToItem(e.getPlayer(), e.getStack(), xp);
    }

    /** A kill gives every worn ring and charm XP, as much as Weapon Leveling gives weapons for that mob. */
    @SubscribeEvent
    public static void kill(LivingDeathEvent e) {
        if (!(e.getSource().getEntity() instanceof ServerPlayer player) || player == e.getEntity()) return;
        List<SlotResult> worn = CuriosApi.getCuriosInventory(player).resolve()
                .map(h -> h.findCurios(CharmLeveling::levels)).orElse(List.of());
        if (worn.isEmpty()) return;
        int xp = Config.KILL_XP_FALLBACK.get();
        try {
            MobXP mob = MobXPLoader.get(ForgeRegistries.ENTITY_TYPES.getKey(e.getEntity().getType()));
            if (mob != null) xp = mob.getAmount();
        } catch (RuntimeException ex) {
            LOGGER.debug("No Weapon Leveling mob XP for {}", e.getEntity().getType(), ex);
        }
        if (xp <= 0) return;
        for (SlotResult r : worn) LevelingAPI.applyXPToItem(player, r.stack(), xp);
    }
}
