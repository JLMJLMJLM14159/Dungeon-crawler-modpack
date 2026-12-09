package com.endlessgenerationmobinfo.client;

import com.endlessgenerationmobinfo.EndlessGenerationMobInfo;
import com.endlessgenerationmobinfo.MobInfoSync;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.tslat.tes.api.TESAPI;
import net.tslat.tes.api.util.TESClientUtil;

/** The client's copy of the dungeon mob info, and the TES display line that shows it. */
public final class ClientMobInfo {
    private static final Int2ObjectOpenHashMap<MobInfoSync.MobInfoPacket> INFO = new Int2ObjectOpenHashMap<>();

    private ClientMobInfo() {}

    public static void set(MobInfoSync.MobInfoPacket info) {
        INFO.put(info.entityId(), info);
    }

    /** "Floor 3", or "☠ Boss · Floor 3" in red. */
    static Component line(MobInfoSync.MobInfoPacket info) {
        return info.boss()
                ? Component.translatable("endlessgenerationmobinfo.boss", info.floor()).withStyle(ChatFormatting.RED)
                : Component.translatable("endlessgenerationmobinfo.floor", info.floor()).withStyle(ChatFormatting.GRAY);
    }

    /** TES calls this for every mob it draws info for. Returns how tall the line is (0 = nothing drawn). */
    static int render(GuiGraphics g, Minecraft mc, float partialTick, LivingEntity entity, float opacity, boolean inWorldHud) {
        MobInfoSync.MobInfoPacket info = INFO.get(entity.getId());
        if (info == null) return 0;
        Component text = line(info);
        int colour = FastColor.ARGB32.color((int) (opacity * 255f), 255, 255, 255);
        if (inWorldHud) {
            TESClientUtil.centerTextForRender(text, 0, 0, (x, y) -> TESAPI.getConfig().inWorldHudEntityNameFontStyle()
                    .render(mc.font, g.pose(), text, x, y, colour, g.bufferSource()));
        } else {
            TESAPI.getConfig().hudEntityNameFontStyle().render(mc.font, g.pose(), text, 0, 0, colour, g.bufferSource());
        }
        g.bufferSource().endLastBatch();
        return mc.font.lineHeight + 1;
    }

    @Mod.EventBusSubscriber(modid = EndlessGenerationMobInfo.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class ModEvents {
        @SubscribeEvent
        public static void setup(FMLClientSetupEvent event) {
            event.enqueueWork(() -> TESAPI.addTESHudElement(
                    new ResourceLocation(EndlessGenerationMobInfo.MOD_ID, "floor"), ClientMobInfo::render));
        }
    }

    @Mod.EventBusSubscriber(modid = EndlessGenerationMobInfo.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static final class GameEvents {
        @SubscribeEvent
        public static void onLeave(EntityLeaveLevelEvent event) {
            if (event.getLevel().isClientSide()) INFO.remove(event.getEntity().getId());
        }

        @SubscribeEvent
        public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
            INFO.clear();
        }
    }
}
