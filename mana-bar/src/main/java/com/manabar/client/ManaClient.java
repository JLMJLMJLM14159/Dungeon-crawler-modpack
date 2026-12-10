package com.manabar.client;

import com.manabar.Config;
import com.manabar.ManaBar;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** The mana bar. {@link #mana()} and {@link #max()} are the local player's mana, as last sent by the server. */
public final class ManaClient {
    private static float mana, max;

    private ManaClient() {}

    public static float mana() {
        return mana;
    }

    public static float max() {
        return max;
    }

    public static void set(float mana, float max) {
        ManaClient.mana = mana;
        ManaClient.max = max;
    }

    @Mod.EventBusSubscriber(modid = ManaBar.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class ModEvents {
        @SubscribeEvent
        public static void overlays(RegisterGuiOverlaysEvent event) {
            // Above the air bubbles, so it stacks on the right-hand side above the hunger bar.
            event.registerAbove(VanillaGuiOverlay.AIR_LEVEL.id(), "mana_bar", (gui, g, partialTick, width, height) -> {
                Minecraft mc = Minecraft.getInstance();
                if (!Config.SHOW_BAR.get() || mc.options.hideGui || max <= 0 || !gui.shouldDrawSurvivalElements()) return;
                gui.setupOverlayRenderState(true, false);
                int right = width / 2 + 91, barWidth = 81;
                int top = height - gui.rightHeight - 1;
                int left = right - barWidth;
                g.fill(left - 1, top - 1, right + 1, top + 5, 0xFF000000);
                g.fill(left, top, right, top + 4, 0xFF1B2140);
                int filled = Math.round(barWidth * Math.min(1f, mana / max));
                if (filled > 0) {
                    g.fill(left, top, left + filled, top + 4, 0xFF3E7BFF);
                    g.fill(left, top, left + filled, top + 1, 0xFF8FB6FF); // highlight
                }
                if (Config.SHOW_NUMBERS.get()) {
                    String text = Math.round(mana) + "/" + Math.round(max);
                    g.drawString(mc.font, text, left - 2 - mc.font.width(text), top - 2, 0x8FB6FF, true);
                }
                gui.rightHeight += 7;
            });
        }
    }

    @Mod.EventBusSubscriber(modid = ManaBar.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static final class GameEvents {
        @SubscribeEvent
        public static void loggedOut(ClientPlayerNetworkEvent.LoggingOut event) {
            set(0, 0);
        }
    }
}
