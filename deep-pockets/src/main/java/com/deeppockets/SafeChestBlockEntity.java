package com.deeppockets;

import com.deeppockets.core.PerPlayer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

/** The safe chest's loot: a loot table (and/or fixed items), and the copy each player has opened. */
public final class SafeChestBlockEntity extends BlockEntity {
    public static final int SIZE = 27;

    private ResourceLocation lootTable;
    private long lootSeed;
    private final NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);   // given to everyone
    private final PerPlayer<SimpleContainer> copies = new PerPlayer<>();

    public SafeChestBlockEntity(BlockPos pos, BlockState state) { super(DeepPockets.SAFE_CHEST_BE.get(), pos, state); }

    /** Opens this player's own copy, rolling their loot the first time. */
    public void open(ServerPlayer p) {
        SimpleContainer c = copies.get(p.getUUID(), () -> roll(p));
        Component title = Component.translatable("container.deeppockets.safe_chest").withStyle(ChatFormatting.DARK_GREEN);
        p.openMenu(new SimpleMenuProvider((id, inv, pl) -> ChestMenu.threeRows(id, inv, c), title));
        level.playSound(null, worldPosition, SoundEvents.CHEST_OPEN, SoundSource.BLOCKS, 0.5F, 1.1F);
        setChanged();
    }

    private SimpleContainer roll(ServerPlayer p) {
        SimpleContainer c = watched(new SimpleContainer(SIZE));
        for (int i = 0; i < SIZE; i++) c.setItem(i, items.get(i).copy());
        if (lootTable != null && level instanceof ServerLevel sl) {
            if (lootSeed == 0) lootSeed = sl.getRandom().nextLong();
            LootTable table = sl.getServer().getLootData().getLootTable(lootTable);
            LootParams params = new LootParams.Builder(sl)
                    .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(worldPosition))
                    .withParameter(LootContextParams.THIS_ENTITY, p)
                    .withLuck(p.getLuck())
                    .create(LootContextParamSets.CHEST);
            table.fill(c, params, PerPlayer.seedFor(lootSeed, p.getUUID()));
        }
        return c;
    }

    private SimpleContainer watched(SimpleContainer c) {
        c.addListener(x -> setChanged());
        return c;
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        lootTable = tag.contains("LootTable", Tag.TAG_STRING) ? ResourceLocation.tryParse(tag.getString("LootTable")) : null;
        lootSeed = tag.getLong("LootTableSeed");
        items.replaceAll(s -> ItemStack.EMPTY);
        if (tag.contains("Items", Tag.TAG_LIST)) ContainerHelper.loadAllItems(tag, items);
        copies.all().clear();
        for (Tag t : tag.getList("Players", Tag.TAG_COMPOUND)) {
            CompoundTag pt = (CompoundTag) t;
            NonNullList<ItemStack> list = NonNullList.withSize(SIZE, ItemStack.EMPTY);
            ContainerHelper.loadAllItems(pt, list);
            SimpleContainer c = new SimpleContainer(SIZE);
            for (int i = 0; i < SIZE; i++) c.setItem(i, list.get(i));
            copies.put(pt.getUUID("Player"), watched(c));
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (lootTable != null) tag.putString("LootTable", lootTable.toString());
        if (lootSeed != 0) tag.putLong("LootTableSeed", lootSeed);
        ContainerHelper.saveAllItems(tag, items, false);
        ListTag players = new ListTag();
        for (var e : copies.all().entrySet()) {
            CompoundTag pt = new CompoundTag();
            pt.putUUID("Player", e.getKey());
            NonNullList<ItemStack> list = NonNullList.withSize(SIZE, ItemStack.EMPTY);
            for (int i = 0; i < SIZE; i++) list.set(i, e.getValue().getItem(i));
            ContainerHelper.saveAllItems(pt, list, true);
            players.add(pt);
        }
        if (!players.isEmpty()) tag.put("Players", players);
    }

    /** Whether this player has opened their copy yet. */
    public boolean opened(UUID player) { return copies.has(player); }
}
