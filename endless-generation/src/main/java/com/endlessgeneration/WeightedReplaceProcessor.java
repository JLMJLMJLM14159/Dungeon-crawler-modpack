package com.endlessgeneration;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraftforge.registries.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Swaps blocks for a random pick from a weighted list as a room is placed.
 *
 * <pre>
 * { "processor_type": "endlessgeneration:weighted_replace",
 *   "rules": [
 *     { "input": "minecraft:stone_bricks",
 *       "outputs": { "minecraft:stone_bricks": 85, "minecraft:mossy_stone_bricks": 10, "minecraft:cracked_stone_bricks": 5 } }
 *   ] }
 * </pre>
 *
 * "input" is a block id or a block tag ("#minecraft:wool"). Outputs are block ids, optionally with states
 * ("minecraft:oak_stairs[half=top]"). By default the input block's properties (facing, waterlogged...) are copied to
 * the output where the output has them; set "copy_properties": false to turn that off. The first rule whose input
 * matches is used.
 */
public class WeightedReplaceProcessor extends StructureProcessor {

    // ------------------------------------------------------------------ codecs

    private static final Codec<BlockState> STATE_STRING = Codec.STRING.comapFlatMap(s -> {
        try {
            return DataResult.success(BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK.asLookup(), s, false).blockState());
        } catch (CommandSyntaxException e) {
            return DataResult.error(() -> "Invalid block '" + s + "': " + e.getMessage());
        }
    }, BlockStateParser::serialize);

    /** A block id, or "#namespace:tag" for a block tag. */
    public record Input(String raw, Optional<Block> block, Optional<TagKey<Block>> tag) {
        static final Codec<Input> CODEC = Codec.STRING.comapFlatMap(s -> {
            if (s.startsWith("#")) {
                ResourceLocation id = ResourceLocation.tryParse(s.substring(1));
                if (id == null) return DataResult.error(() -> "Invalid tag '" + s + "'");
                return DataResult.success(new Input(s, Optional.empty(), Optional.of(TagKey.create(Registries.BLOCK, id))));
            }
            ResourceLocation id = ResourceLocation.tryParse(s);
            Optional<Block> block = id == null ? Optional.empty() : BuiltInRegistries.BLOCK.getOptional(id);
            if (block.isEmpty()) return DataResult.error(() -> "Unknown block '" + s + "'");
            return DataResult.success(new Input(s, block, Optional.empty()));
        }, Input::raw);

        boolean matches(BlockState state) {
            return block.map(state::is).orElseGet(() -> state.is(tag.get()));
        }
    }

    public record Rule(Input input, List<Map.Entry<BlockState, Integer>> outputs, int totalWeight, boolean copyProperties) {
        static final Codec<Rule> CODEC = RecordCodecBuilder.create(i -> i.group(
                Input.CODEC.fieldOf("input").forGetter(Rule::input),
                Codec.unboundedMap(STATE_STRING, Codec.intRange(0, Integer.MAX_VALUE)).fieldOf("outputs")
                        .forGetter(r -> mapOf(r.outputs)),
                Codec.BOOL.optionalFieldOf("copy_properties", true).forGetter(Rule::copyProperties)
        ).apply(i, Rule::of));

        static Rule of(Input input, Map<BlockState, Integer> outputs, boolean copyProperties) {
            List<Map.Entry<BlockState, Integer>> list = new ArrayList<>(outputs.entrySet());
            int total = list.stream().mapToInt(Map.Entry::getValue).sum();
            return new Rule(input, List.copyOf(list), total, copyProperties);
        }

        private static Map<BlockState, Integer> mapOf(List<Map.Entry<BlockState, Integer>> list) {
            Map<BlockState, Integer> map = new java.util.LinkedHashMap<>();
            for (Map.Entry<BlockState, Integer> e : list) map.put(e.getKey(), e.getValue());
            return map;
        }

        BlockState pick(RandomSource random) {
            int n = random.nextInt(totalWeight);
            for (Map.Entry<BlockState, Integer> e : outputs) {
                n -= e.getValue();
                if (n < 0) return e.getKey();
            }
            return outputs.get(outputs.size() - 1).getKey();
        }
    }

    public static final Codec<WeightedReplaceProcessor> CODEC = RecordCodecBuilder.create(i -> i.group(
            Rule.CODEC.listOf().fieldOf("rules").forGetter(p -> p.rules)
    ).apply(i, WeightedReplaceProcessor::new));

    // ------------------------------------------------------------------ registration

    public static final DeferredRegister<StructureProcessorType<?>> PROCESSORS =
            DeferredRegister.create(Registries.STRUCTURE_PROCESSOR, EndlessGeneration.MOD_ID);
    public static final RegistryObject<StructureProcessorType<WeightedReplaceProcessor>> TYPE =
            PROCESSORS.register("weighted_replace", () -> () -> CODEC);

    // ------------------------------------------------------------------ processing

    private final List<Rule> rules;

    public WeightedReplaceProcessor(List<Rule> rules) {
        this.rules = rules;
    }

    @Override
    public StructureTemplate.StructureBlockInfo processBlock(LevelReader level, BlockPos offset, BlockPos pos,
                                                             StructureTemplate.StructureBlockInfo original,
                                                             StructureTemplate.StructureBlockInfo current,
                                                             StructurePlaceSettings settings) {
        BlockState in = current.state();
        for (Rule rule : rules) {
            if (!rule.input.matches(in) || rule.totalWeight <= 0) continue;
            BlockState out = rule.pick(settings.getRandom(current.pos()));
            if (rule.copyProperties) out = copyProperties(in, out);
            if (out == in) return current;
            // Keep block entity data (chest loot tables etc.) only if the new block can hold it.
            return new StructureTemplate.StructureBlockInfo(current.pos(), out, out.hasBlockEntity() ? current.nbt() : null);
        }
        return current;
    }

    private static BlockState copyProperties(BlockState from, BlockState to) {
        for (Property<?> p : from.getProperties()) {
            if (to.hasProperty(p)) to = copy(from, to, p);
        }
        return to;
    }

    private static <T extends Comparable<T>> BlockState copy(BlockState from, BlockState to, Property<T> p) {
        return to.setValue(p, from.getValue(p));
    }

    @Override
    protected StructureProcessorType<?> getType() {
        return TYPE.get();
    }
}
