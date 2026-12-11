package com.workbenchsteps.net;

import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.network.FriendlyByteBuf;
import smartin.miapi.modules.ItemModule.ModuleInstance;
import smartin.miapi.modules.properties.SlotProperty.ModuleSlot;

/**
 * The bytes of Truly Modular's workbench edit packet (the menu's editPacketID), laid out exactly as its own screen
 * sends them, so its server-side checks run unchanged.
 */
public final class EditPackets {
    private EditPackets() {
    }

    public static FriendlyByteBuf buffer() {
        return new FriendlyByteBuf(Unpooled.buffer());
    }

    /** Edit option key, the part's position in the item, then the option's own payload. */
    public static FriendlyByteBuf edit(String optionKey, int[] position, FriendlyByteBuf payload) {
        FriendlyByteBuf buf = buffer();
        buf.writeUtf(optionKey);
        buf.writeVarIntArray(position);
        buf.writeBytes(payload.copy());
        return buf;
    }

    /** The skin option's payload: the skin's key ("" = default look). */
    public static FriendlyByteBuf skin(String skinKey) {
        FriendlyByteBuf buf = buffer();
        buf.writeUtf(skinKey);
        return buf;
    }

    /** The create option's payload: the new item, its base module, the stack size, then the craft action. */
    public static FriendlyByteBuf create(String itemId, String moduleName, int count, FriendlyByteBuf craftAction) {
        FriendlyByteBuf buf = buffer();
        buf.writeUtf(itemId);
        buf.writeUtf(moduleName);
        buf.writeInt(count);
        buf.writeBytes(craftAction.copy());
        return buf;
    }

    /** Where a part sits in the item: the instance's own position, or for an empty slot its parent's plus the slot id. */
    public static int[] position(@Nullable ModuleInstance instance, @Nullable ModuleSlot slot) {
        List<Integer> position = new ArrayList<>();
        if (instance != null) {
            instance.calculatePosition(position);
        } else if (slot != null && slot.parent != null) {
            slot.parent.calculatePosition(position);
            position.add(slot.id);
        }
        return position.stream().mapToInt(Integer::intValue).toArray();
    }
}
