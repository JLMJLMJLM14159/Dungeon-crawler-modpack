package com.endlessgeneration;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Challenge rooms (rooms named room_challenge* or loot_challenge*): step on the start block, beat the waves of mobs without leaving, and
 * the reward marker turns into a chest. Each room can be won once; walking away cancels it, and it can be tried again.
 */
final class ChallengeRoom {
    private ChallengeRoom() {}

    static boolean isChallenge(ResourceLocation id) {
        String path = id.getPath();
        return ChallengeRules.isChallengeName(path.substring(path.lastIndexOf('/') + 1));
    }

    /** The loot table of reward chests (config challengeLootTable). */
    static ResourceLocation rewardTable() {
        return new ResourceLocation(Config.CHALLENGE_LOOT_TABLE.get());
    }

    /** Finds the start block and the reward marker in a room that was just built. */
    static void setUp(ServerLevel level, Run.PlacedRoom room) {
        Block start = block(Config.CHALLENGE_START_BLOCK.get());
        Block marker = block(Config.CHALLENGE_REWARD_MARKER.get());
        BoundingBox b = room.box;
        for (BlockPos pos : BlockPos.betweenClosed(b.minX(), b.minY(), b.minZ(), b.maxX(), b.maxY(), b.maxZ())) {
            BlockState state = level.getBlockState(pos);
            if (start != null && room.challengeStart == null && state.is(start)) room.challengeStart = pos.immutable();
            else if (marker != null && room.challengeMarker == null && state.is(marker)) room.challengeMarker = pos.immutable();
        }
        if (room.challengeStart == null)
            EndlessGeneration.LOGGER.warn("Challenge room {} has no start block ({})", room.id, Config.CHALLENGE_START_BLOCK.get());
    }

    /** Once a second for each run: moves every challenge room of the run on. True when something changed. */
    static boolean tick(ServerLevel level, Run run) {
        boolean changed = false;
        List<ServerPlayer> players = new ArrayList<>();
        for (UUID m : run.activeMembers()) {
            ServerPlayer p = level.getServer().getPlayerList().getPlayer(m);
            if (p != null && p.isAlive() && p.level() == level) players.add(p);
        }
        if (players.isEmpty()) return false;
        List<? extends Integer> waves = Config.CHALLENGE_WAVES.get();
        double reach = Config.CHALLENGE_LEAVE_DISTANCE.get();
        for (Run.PlacedRoom room : run.rooms) {
            if (room.challengeStart == null || room.challengeState == ChallengeRules.State.DONE) continue;
            BlockPos start = room.challengeStart;
            List<ServerPlayer> near = players.stream()
                    .filter(p -> p.distanceToSqr(start.getX() + 0.5, start.getY(), start.getZ() + 0.5) <= reach * reach).toList();
            if (near.isEmpty() && room.challengeState == ChallengeRules.State.READY) continue;
            boolean started = near.stream().anyMatch(p -> p.blockPosition().equals(start));
            int alive = 0;
            for (UUID id : room.challengeMobs) {
                Entity e = level.getEntity(id);
                if (e != null && e.isAlive()) alive++;
            }
            ChallengeRules.State before = room.challengeState;
            ChallengeRules.State after = ChallengeRules.next(before, started, alive, !near.isEmpty(), waves.size());
            if (after.equals(before)) continue;
            room.challengeState = after;
            changed = true;
            switch (after.kind()) {
                case WAVE -> {
                    room.challengeMobs.clear();
                    spawnWave(level, run, room, waves.get(after.wave()));
                    tell(near, Component.translatable("endlessgeneration.challenge.wave", after.wave() + 1, waves.size())
                            .withStyle(ChatFormatting.GOLD));
                }
                case DONE -> {
                    room.challengeMobs.clear();
                    placeReward(level, room);
                    tell(near, Component.translatable("endlessgeneration.challenge.complete").withStyle(ChatFormatting.GREEN));
                }
                case READY -> {
                    room.challengeMobs.clear(); // leftover mobs stay, they're just not counted any more
                    tell(players, Component.translatable("endlessgeneration.challenge.abandoned").withStyle(ChatFormatting.RED));
                }
            }
        }
        return changed;
    }

    private static void spawnWave(ServerLevel level, Run run, Run.PlacedRoom room, int count) {
        List<EntityType<?>> pool = new ArrayList<>();
        for (String entry : Config.CHALLENGE_MOBS.get()) {
            int at = entry.lastIndexOf('@');
            String id = at < 0 ? entry : entry.substring(0, at);
            int minFloor = 1;
            if (at >= 0) {
                try { minFloor = Integer.parseInt(entry.substring(at + 1).trim()); } catch (NumberFormatException ignored) {}
            }
            if (run.floor < minFloor) continue;
            EntityType.byString(id.trim()).ifPresentOrElse(pool::add,
                    () -> EndlessGeneration.LOGGER.warn("Challenge mob '{}' (config challengeMobs) doesn't exist", id));
        }
        if (pool.isEmpty()) return;
        RandomSource random = level.getRandom();
        for (int i = 0; i < count; i++) {
            BlockPos spot = freeSpot(level, room, random);
            if (spot == null) continue;
            Entity e = pool.get(random.nextInt(pool.size())).create(level);
            if (!(e instanceof Mob mob)) {
                if (e != null) e.discard();
                continue;
            }
            mob.moveTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, random.nextFloat() * 360f, 0);
            mob.finalizeSpawn(level, level.getCurrentDifficultyAt(spot), MobSpawnType.EVENT, null, null);
            mob.setPersistenceRequired();
            RoomMobs.tag(mob, run);
            MobFlags.markNoReward(mob.getPersistentData());   // no bonus loot or orbs: the chest is the reward
            RoomMobs.scale(mob, run.floor);
            level.addFreshEntity(mob);
            room.challengeMobs.add(mob.getUUID());
        }
    }

    /** A random spot on the room's floor with two blocks of air above solid ground, not right on top of the plate. */
    private static BlockPos freeSpot(ServerLevel level, Run.PlacedRoom room, RandomSource random) {
        BoundingBox b = room.box;
        for (int tries = 0; tries < 30; tries++) {
            int x = b.minX() + 2 + random.nextInt(Math.max(1, b.getXSpan() - 4));
            int z = b.minZ() + 2 + random.nextInt(Math.max(1, b.getZSpan() - 4));
            BlockPos pos = new BlockPos(x, b.minY() + 1, z);
            if (pos.distManhattan(room.challengeStart) < 3) continue;
            if (level.getBlockState(pos).isAir() && level.getBlockState(pos.above()).isAir()
                    && level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)) return pos;
        }
        return null;
    }

    /**
     * The marker becomes the reward chest (config challengeChestBlock) facing the start block, filled from the reward
     * loot table when it's opened.
     */
    private static void placeReward(ServerLevel level, Run.PlacedRoom room) {
        BlockPos pos = room.challengeMarker;
        if (pos == null) return;
        BlockPos start = room.challengeStart;
        Direction facing = Direction.getNearest(start.getX() - pos.getX(), 0, start.getZ() - pos.getZ());
        if (facing.getAxis().isVertical()) facing = Direction.SOUTH;
        Block chest = block(ChallengeRules.rewardChest(Config.CHALLENGE_CHEST_BLOCK.get(), id -> block(id) != null));
        BlockState state = chest.defaultBlockState();
        if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING))
            state = state.setValue(BlockStateProperties.HORIZONTAL_FACING, facing);
        level.setBlock(pos, state, Block.UPDATE_ALL);
        net.minecraft.world.level.block.entity.BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof RandomizableContainerBlockEntity) {
            RandomizableContainerBlockEntity.setLootTable(level, level.getRandom(), pos, rewardTable());
        } else if (be != null) {   // a modded chest: give it the loot table the way a chest's is saved
            net.minecraft.nbt.CompoundTag tag = be.saveWithoutMetadata();
            tag.putString("LootTable", rewardTable().toString());
            tag.putLong("LootTableSeed", level.getRandom().nextLong());
            be.load(tag);
            be.setChanged();
        }
    }

    private static void tell(List<ServerPlayer> players, Component message) {
        for (ServerPlayer p : players) p.sendSystemMessage(message);
    }

    private static Block block(String id) {
        ResourceLocation rl = ResourceLocation.tryParse(id);
        return rl == null ? null : BuiltInRegistries.BLOCK.getOptional(rl).orElse(null);
    }
}
