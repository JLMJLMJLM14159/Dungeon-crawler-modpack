package com.lockedblocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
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
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;

import java.util.List;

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
    static final ForgeConfigSpec.BooleanValue ENABLED, CREATIVE_BYPASS, PROTECT_FROM_EXPLOSIONS, PROTECT_FROM_MOBS, SHOW_MESSAGES;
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
        SHOW_MESSAGES = b.comment("Tell players when a block can't be broken or placed.").define("showMessages", true);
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

    static boolean canBreak(BlockState state) {
        return state.isAir() || state.is(BREAKABLE);
    }

    static boolean canPlace(BlockState state) {
        return state.isAir() || state.is(PLACEABLE);
    }

    static void tell(Entity entity, String key) {
        if (entity instanceof Player p && !p.level().isClientSide && SHOW_MESSAGES.get())
            p.displayClientMessage(Component.translatable(key), true);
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

    /** The message, once per click rather than every tick of holding the button. */
    @SubscribeEvent
    public void onLeftClick(PlayerInteractEvent.LeftClickBlock event) {
        if (event.getAction() != PlayerInteractEvent.LeftClickBlock.Action.START) return;
        Player p = event.getEntity();
        if (active(p.level()) && !exempt(p) && !canBreak(p.level().getBlockState(event.getPos())))
            tell(p, "lockedblocks.cant_break");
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
            tell(e, "lockedblocks.cant_place");
        }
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
                tell(p, "lockedblocks.cant_break");
            }
        } else if (!canPlace(bucket.getFluid().defaultFluidState().createLegacyBlock())) {
            event.setCanceled(true);
            tell(p, "lockedblocks.cant_place");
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
            tell(p, "lockedblocks.cant_place");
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
