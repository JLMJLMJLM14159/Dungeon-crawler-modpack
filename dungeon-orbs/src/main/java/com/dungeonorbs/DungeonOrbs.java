package com.dungeonorbs;

import com.dungeonorbs.OrbRules.Kind;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Mobs killed by players in the dungeon sometimes drop a health, mana or buff orb. Spawner mobs never do. */
@Mod(DungeonOrbs.MOD_ID)
public final class DungeonOrbs {
    public static final String MOD_ID = "dungeonorbs";
    /** Set on mobs a spawner made: they drop no orbs. */
    public static final String SPAWNER = MOD_ID + "_spawner";

    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, MOD_ID);
    public static final RegistryObject<EntityType<OrbEntity>> ORB = ENTITIES.register("orb",
            () -> EntityType.Builder.<OrbEntity>of(OrbEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(6).updateInterval(2).build(MOD_ID + ":orb"));

    public DungeonOrbs() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ENTITIES.register(modBus);
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, Config.SPEC);
        MinecraftForge.EVENT_BUS.register(DungeonOrbs.class);
    }

    @SubscribeEvent
    public static void onSpawnerMob(MobSpawnEvent.FinalizeSpawn e) {
        if (e.getSpawnType() == MobSpawnType.SPAWNER) e.getEntity().getPersistentData().putBoolean(SPAWNER, true);
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent e) {
        if (e.getEntity() instanceof Player || !(e.getEntity().level() instanceof ServerLevel level)) return;
        if (!(e.getSource().getEntity() instanceof Player)) return;
        if (e.getEntity().getPersistentData().getBoolean(SPAWNER)) return;
        if (!Config.DIMENSIONS.get().contains(level.dimension().location().toString())) return;
        Kind kind = OrbRules.pick(level.random.nextDouble(), Config.HEALTH_CHANCE.get(), Config.MANA_CHANCE.get(),
                Config.BUFF_CHANCE.get(), ModList.get().isLoaded("manabar"));
        if (kind == null) return;
        var mob = e.getEntity();
        level.addFreshEntity(new OrbEntity(level, mob.getX(), mob.getY() + mob.getBbHeight() / 2.0, mob.getZ(), kind));
    }
}
