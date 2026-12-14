package com.deeppockets;

import com.deeppockets.core.OwnedDrops;
import com.deeppockets.core.Routes.Section;
import com.deeppockets.mixin.AbstractArrowAccessor;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Safe things lying in the world: items a player dropped from Safe, projectiles they shot or threw, and what they mined
 * during a run. The mark is on the entity ({@link #TAG} in its persistent data), never on the item, so items still
 * stack normally. Whoever picks one up gets it in their Safe; when the owner dies, the loaded ones come back to them.
 */
public final class SafeEntities {
    public static final String TAG = "deeppockets_safe_owner";
    /** True while a player is touching (picking up) an owned entity: {@link Storage#pickup} puts it in Safe. */
    public static final ThreadLocal<Boolean> PICKING_SAFE = ThreadLocal.withInitial(() -> false);

    /** Loaded owned entities, by owner (kept up to date as entities join and leave levels). */
    private static final Map<UUID, Set<Entity>> INDEX = new HashMap<>();

    /** Blocks broken by players in a run this tick: item entities that appear right there are what they mined. */
    private record Break(ResourceKey<Level> level, BlockPos pos, UUID player, long time) {}
    private static final List<Break> BREAKS = new ArrayList<>();

    private SafeEntities() {}

    public static void mark(Entity e, UUID owner) {
        e.getPersistentData().putUUID(TAG, owner);
        if (e.isAddedToWorld()) index(e, owner);
    }

    public static UUID owner(Entity e) {
        return e.getPersistentData().hasUUID(TAG) ? e.getPersistentData().getUUID(TAG) : null;
    }

    private static void index(Entity e, UUID owner) {
        INDEX.computeIfAbsent(owner, k -> Collections.newSetFromMap(new java.util.IdentityHashMap<>())).add(e);
    }

    /** What picking the entity up would give. */
    private static ItemStack stackOf(Entity e) {
        if (e instanceof ItemEntity item) return item.getItem().copy();
        if (e instanceof AbstractArrow arrow) return ((AbstractArrowAccessor) arrow).deeppockets$getPickupItem().copy();
        return ItemStack.EMPTY;
    }

    @SubscribeEvent
    public static void onToss(ItemTossEvent e) {
        if (!(e.getPlayer() instanceof ServerPlayer p) || !Runs.inRun(p)) return;
        if (!Marks.isMarked(e.getEntity().getItem())) mark(e.getEntity(), p.getUUID());
    }

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent e) {
        if (!(e.getPlayer() instanceof ServerPlayer p) || !(e.getLevel() instanceof ServerLevel level)) return;
        net.minecraft.world.level.block.entity.BlockEntity be = level.getBlockEntity(e.getPos());
        boolean holdsItems = be instanceof net.minecraft.world.Container
                || (be != null && be.getCapability(net.minecraftforge.common.capabilities.ForgeCapabilities.ITEM_HANDLER).isPresent());
        if (!com.deeppockets.core.BlockDrops.safe(Runs.inRun(p), holdsItems)) return;
        long now = level.getGameTime();
        BREAKS.removeIf(b -> b.time() != now);
        BREAKS.add(new Break(level.dimension(), e.getPos().immutable(), p.getUUID(), now));
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent e) {
        if (e.getLevel().isClientSide()) return;
        Entity entity = e.getEntity();
        UUID owner = owner(entity);
        if (owner == null && !e.loadedFromDisk()) owner = newOwner(entity, e.getLevel());
        if (owner == null) return;
        entity.getPersistentData().putUUID(TAG, owner);
        index(entity, owner);
    }

    /** A new projectile shot by a player in a run, or an item entity dropped by a block they just broke. */
    private static UUID newOwner(Entity entity, Level level) {
        if (entity instanceof AbstractArrow arrow) {
            if (arrow.pickup == AbstractArrow.Pickup.ALLOWED && arrow.getOwner() instanceof ServerPlayer p && Runs.inRun(p))
                return p.getUUID();
            return null;
        }
        if (entity instanceof ItemEntity && !BREAKS.isEmpty()) {
            long now = level.getGameTime();
            for (Break b : BREAKS) {
                if (b.time() == now && b.level() == level.dimension()
                        && entity.position().closerThan(net.minecraft.world.phys.Vec3.atCenterOf(b.pos()), 1.5)) return b.player();
            }
        }
        return null;
    }

    @SubscribeEvent
    public static void onLeave(EntityLeaveLevelEvent e) {
        if (e.getLevel().isClientSide()) return;
        UUID owner = owner(e.getEntity());
        if (owner == null) return;
        Set<Entity> set = INDEX.get(owner);
        if (set != null) {
            set.remove(e.getEntity());
            if (set.isEmpty()) INDEX.remove(owner);
        }
    }

    /** Before the run handles the death: the owner's loaded Safe things come back into their Safe, as they are. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onDeath(LivingDeathEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) returnOwned(p);
    }

    /**
     * The player's loaded Safe things (dropped, thrown, shot) come back into their Safe, as they are. On death, and
     * before a floor or run is cleared away, which would otherwise delete them.
     */
    public static void returnOwned(ServerPlayer p) {
        Set<Entity> owned = INDEX.get(p.getUUID());
        if (owned == null) return;
        for (Entity entity : List.copyOf(owned)) {
            if (entity.isRemoved()) continue;
            ItemStack stack = stackOf(entity);
            entity.discard();
            Storage.store(p, stack, Section.SAFE);
        }
    }

    /** Called around a player touching an entity (see PlayerMixin). */
    public static void touching(Entity entity, boolean start) {
        PICKING_SAFE.set(start && OwnedDrops.safePickup(owner(entity)));
    }
}
