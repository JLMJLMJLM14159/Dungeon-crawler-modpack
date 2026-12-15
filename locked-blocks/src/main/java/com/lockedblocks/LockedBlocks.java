package com.lockedblocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.FireChargeItem;
import net.minecraft.world.item.FlintAndSteelItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingDestroyBlockEvent;
import net.minecraftforge.event.entity.player.FillBucketEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Blocks can't be broken or placed, except blocks in the lockedblocks:breakable and lockedblocks:placeable tags.
 */
@Mod(LockedBlocks.MOD_ID)
public final class LockedBlocks {
    public static final String MOD_ID = "lockedblocks";

    public static final TagKey<Block> BREAKABLE = TagKey.create(Registries.BLOCK, new ResourceLocation(MOD_ID, "breakable"));
    public static final TagKey<Block> PLACEABLE = TagKey.create(Registries.BLOCK, new ResourceLocation(MOD_ID, "placeable"));

    // ------------------------------------------------------------------ config (serverconfig/lockedblocks-server.toml)

    static final ForgeConfigSpec SPEC;
    static final ForgeConfigSpec.BooleanValue ENABLED, CREATIVE_BYPASS, PROTECT_FROM_EXPLOSIONS, PROTECT_FROM_MOBS, PROTECT_FROM_FIRE;
    static final ForgeConfigSpec.ConfigValue<List<? extends String>> DIMENSIONS;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        ENABLED = b.comment("Turn the whole mod on or off.").define("enabled", true);
        DIMENSIONS = b.comment("Dimensions where blocks are locked, e.g. [\"endlessgeneration:dungeon\"]. Empty = every dimension.")
                .defineListAllowEmpty("dimensions", List.of(), o -> o instanceof String s && ResourceLocation.tryParse(s) != null);
        CREATIVE_BYPASS = b.comment("Players in creative mode can break and place anything.").define("creativeBypass", true);
        PROTECT_FROM_EXPLOSIONS = b.comment("Explosions only destroy breakable blocks.").define("protectFromExplosions", true);
        PROTECT_FROM_MOBS = b.comment("Mobs (endermen, withers, ravagers...) can't break or place locked blocks, and farmland can't be trampled.")
                .define("protectFromMobs", true);
        PROTECT_FROM_FIRE = b.comment("Fire can't burn locked blocks away (it still burns on top of them and goes out).")
                .define("protectFromFire", true);
        SPEC = b.build();
    }

    @SuppressWarnings("removal")
    public LockedBlocks() {
        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, SPEC);
        MinecraftForge.EVENT_BUS.register(this);
    }

    // ------------------------------------------------------------------ rules

    /** Whether the rules apply in this level (config is loaded, mod is on, dimension is listed). */
    static boolean active(LevelAccessor level) {
        if (!SPEC.isLoaded() || !ENABLED.get() || !(level instanceof Level l)) return false;
        List<? extends String> dims = DIMENSIONS.get();
        return dims.isEmpty() || dims.contains(l.dimension().location().toString());
    }

    static boolean exempt(Entity entity) {
        return entity instanceof Player p && p.isCreative() && CREATIVE_BYPASS.get();
    }

    /** Whether fire may burn away the block at {@code pos} (or set it alight, for TNT). */
    public static boolean fireMayBurn(Level level, BlockPos pos) {
        return !active(level) || !PROTECT_FROM_FIRE.get() || canBreak(level.getBlockState(pos));
    }

    static boolean canBreak(BlockState state) {
        return state.isAir() || state.is(BREAKABLE);
    }

    static boolean canPlace(BlockState state) {
        return state.isAir() || state.is(PLACEABLE);
    }


    // ------------------------------------------------------------------ players breaking

    /** No mining progress at all, so the block doesn't even crack. */
    @SubscribeEvent
    public void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        Player p = event.getEntity();
        if (active(p.level()) && !exempt(p) && !canBreak(event.getState())) event.setCanceled(true);
    }

    /** Backup for anything that breaks a block in one hit. */
    @SubscribeEvent
    public void onBreak(BlockEvent.BreakEvent event) {
        if (active(event.getLevel()) && !exempt(event.getPlayer()) && !canBreak(event.getState())) event.setCanceled(true);
    }

    /** Stripping logs, tilling, making paths, scraping copper: these change the block, so they count as breaking it. */
    @SubscribeEvent
    public void onToolModify(BlockEvent.BlockToolModificationEvent event) {
        if (active(event.getLevel()) && !exempt(event.getPlayer()) && !canBreak(event.getState())) event.setCanceled(true);
    }

    // ------------------------------------------------------------------ placing

    /** Players and mobs (endermen, snow golems...) placing blocks. Cancelling gives the player their item back. */
    @SubscribeEvent
    public void onPlace(BlockEvent.EntityPlaceEvent event) {
        Entity e = event.getEntity();
        if (!active(event.getLevel()) || exempt(e)) return;
        if (!(e instanceof Player) && !PROTECT_FROM_MOBS.get()) return;
        if (!canPlace(event.getPlacedBlock())) {
            event.setCanceled(true);
            // The player's client already took the item out of the stack. Forge gives it back on the server only,
            // so send the inventory again once the placement has finished.
            if (e instanceof ServerPlayer sp) RESYNC.add(sp);
        }
    }

    private static final Set<ServerPlayer> RESYNC = new HashSet<>();

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || RESYNC.isEmpty()) return;
        for (ServerPlayer sp : RESYNC) sp.containerMenu.sendAllDataToRemote();
        RESYNC.clear();
    }

    /** Buckets: emptying one places the fluid, filling one breaks it. */
    @SubscribeEvent
    public void onBucket(FillBucketEvent event) {
        Player p = event.getEntity();
        if (!active(event.getLevel()) || exempt(p)) return;
        if (!(event.getEmptyBucket().getItem() instanceof BucketItem bucket)) return;
        HitResult hit = event.getTarget();
        if (bucket.getFluid() == Fluids.EMPTY) {
            if (hit instanceof BlockHitResult bh && hit.getType() == HitResult.Type.BLOCK
                    && !canBreak(event.getLevel().getBlockState(bh.getBlockPos()))) {
                event.setCanceled(true);
            }
        } else if (!canPlace(bucket.getFluid().defaultFluidState().createLegacyBlock())) {
            event.setCanceled(true);
        }
    }

    /** Flint and steel and fire charges set blocks on fire without a place event. Lighting campfires and candles is fine. */
    @SubscribeEvent
    public void onRightClick(PlayerInteractEvent.RightClickBlock event) {
        ItemStack stack = event.getItemStack();
        if (!(stack.getItem() instanceof FlintAndSteelItem || stack.getItem() instanceof FireChargeItem)) return;
        Player p = event.getEntity();
        if (!active(p.level()) || exempt(p)) return;
        BlockState clicked = p.level().getBlockState(event.getPos());
        if (clicked.hasProperty(BlockStateProperties.LIT)) return;
        if (!canPlace(Blocks.FIRE.defaultBlockState())) {
            event.setUseItem(Event.Result.DENY);
        }
    }

    // ------------------------------------------------------------------ explosions and mobs

    @SubscribeEvent
    public void onExplosion(ExplosionEvent.Detonate event) {
        Level level = event.getLevel();
        if (!active(level) || !PROTECT_FROM_EXPLOSIONS.get()) return;
        event.getAffectedBlocks().removeIf((BlockPos pos) -> !canBreak(level.getBlockState(pos)));
    }

    /** Withers, the ender dragon, ravagers and other mobs that smash blocks. */
    @SubscribeEvent
    public void onMobDestroy(LivingDestroyBlockEvent event) {
        if (active(event.getEntity().level()) && PROTECT_FROM_MOBS.get() && !canBreak(event.getState())) event.setCanceled(true);
    }

    @SubscribeEvent
    public void onTrample(BlockEvent.FarmlandTrampleEvent event) {
        if (active(event.getLevel()) && PROTECT_FROM_MOBS.get() && !exempt(event.getEntity()) && !canBreak(event.getState()))
            event.setCanceled(true);
    }
}
