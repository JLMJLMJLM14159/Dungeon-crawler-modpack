package com.manacharms.client;

import com.manacharms.ManaCharms;
import com.manacharms.Network;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

/** The charms' keys (Options > Controls > Key Binds > Mana Charms). */
public final class CharmKeys {
    public static final KeyMapping DASH = new KeyMapping("key.manacharms.dash", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_LEFT_ALT, "key.categories.manacharms");

    private CharmKeys() {}

    @Mod.EventBusSubscriber(modid = ManaCharms.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class ModEvents {
        @SubscribeEvent
        public static void keys(RegisterKeyMappingsEvent event) {
            event.register(DASH);
        }
    }

    @Mod.EventBusSubscriber(modid = ManaCharms.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static final class GameEvents {
        @SubscribeEvent
        public static void tick(TickEvent.ClientTickEvent event) {
            if (event.phase != TickEvent.Phase.END) return;
            Minecraft mc = Minecraft.getInstance();
            LocalPlayer p = mc.player;
            while (DASH.consumeClick()) {
                if (p == null || mc.screen != null) continue;
                Network.CHANNEL.sendToServer(new Network.DashPacket(p.input.forwardImpulse, p.input.leftImpulse));
            }
        }
    }
}
