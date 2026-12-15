package com.endlessgeneration;

import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.JigsawBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * All room templates: every data/<namespace>/structures/rooms/*.nbt file (from the mod or a datapack).
 * A room's type is the start of its file name: start_, corridor_, room_, loot_, rest_, boss_, exit_ (anything else = room).
 * A part f<N> in the name (room_f3_forge) keeps the room off floors above N; see {@link RoomRules#minFloor}.
 * A part to<N> (room_to8_crypt) keeps it off floors below N; see {@link RoomRules#maxFloor}.
 * Doors are jigsaw blocks in the room, facing out of it.
 */
public final class RoomLibrary {
    public static final int CELL = 16;
    public static final List<String> TYPES = List.of("start", "corridor", "room", "loot", "rest", "boss", "exit");

    public record LocalDoor(BlockPos pos, Direction facing, BlockState finalState) {}

    public record RoomTemplate(ResourceLocation id, String type, StructureTemplate template, Vec3i size, List<LocalDoor> doors, int minFloor, int maxFloor) {}

    private RoomLibrary() {}

    public static List<RoomTemplate> load(MinecraftServer server) {
        List<RoomTemplate> rooms = new ArrayList<>();
        var resources = server.getResourceManager().listResources("structures/rooms", rl -> rl.getPath().endsWith(".nbt"));
        for (ResourceLocation file : resources.keySet()) {
            String path = file.getPath();
            ResourceLocation id = new ResourceLocation(file.getNamespace(),
                    path.substring("structures/".length(), path.length() - ".nbt".length()));
            Optional<StructureTemplate> template = server.getStructureManager().get(id);
            if (template.isEmpty()) {
                EndlessGeneration.LOGGER.warn("Could not load room {}", id);
                continue;
            }
            RoomTemplate room = describe(id, template.get());
            if (room == null) continue;
            rooms.add(room);
        }
        rooms.sort(Comparator.comparing(r -> r.id().toString()));
        EndlessGeneration.LOGGER.info("Loaded {} dungeon rooms", rooms.size());
        return rooms;
    }

    private static RoomTemplate describe(ResourceLocation id, StructureTemplate template) {
        Vec3i size = template.getSize();
        if (size.getX() % CELL != 0 || size.getZ() % CELL != 0) {
            EndlessGeneration.LOGGER.warn("Room {} is {}x{} blocks; rooms should be a multiple of {} wide and long (whole chunks). It will be padded.",
                    id, size.getX(), size.getZ(), CELL);
        }
        List<LocalDoor> doors = new ArrayList<>();
        for (StructureTemplate.StructureBlockInfo info : template.filterBlocks(BlockPos.ZERO, new StructurePlaceSettings(), Blocks.JIGSAW)) {
            Direction facing = JigsawBlock.getFrontFacing(info.state());
            if (facing.getAxis().isVertical()) continue;
            doors.add(new LocalDoor(info.pos(), facing, finalState(info, id)));
        }
        if (doors.isEmpty()) {
            EndlessGeneration.LOGGER.warn("Room {} has no doors (jigsaw blocks facing out of the room); skipping it", id);
            return null;
        }
        String name = id.getPath().substring(id.getPath().lastIndexOf('/') + 1).toLowerCase(Locale.ROOT);
        String prefix = name.contains("_") ? name.substring(0, name.indexOf('_')) : name;
        String type = TYPES.contains(prefix) ? prefix : "room";
        return new RoomTemplate(id, type, template, size, List.copyOf(doors), RoomRules.minFloor(name), RoomRules.maxFloor(name));
    }

    private static BlockState finalState(StructureTemplate.StructureBlockInfo info, ResourceLocation id) {
        String text = info.nbt() == null ? "" : info.nbt().getString("final_state");
        if (text.isEmpty()) return Blocks.AIR.defaultBlockState();
        try {
            return BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK.asLookup(), text, true).blockState();
        } catch (Exception e) {
            EndlessGeneration.LOGGER.warn("Room {}: jigsaw 'Turns into' value '{}' is not a valid block", id, text);
            return Blocks.AIR.defaultBlockState();
        }
    }
}
