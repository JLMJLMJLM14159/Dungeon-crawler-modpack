package com.manacharms.client;

import com.manacharms.Abilities;
import com.manacharms.Charms;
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

/** The rings' keys (Options > Controls > Key Binds > Mana Charms). The Leap Ring uses the normal Jump key. */
public final class CharmKeys {
    public static final KeyMapping DASH = key(ManaCharms.DASH_KEY, GLFW.GLFW_KEY_C);
    public static final KeyMapping SHOCKWAVE = key(ManaCharms.SHOCKWAVE_KEY, GLFW.GLFW_KEY_V);
    public static final KeyMapping SEEK = key(ManaCharms.SEEK_KEY, GLFW.GLFW_KEY_Z);
    public static final KeyMapping BOLT = key(ManaCharms.BOLT_KEY, GLFW.GLFW_KEY_X);

    /** Was Jump held last tick (so holding it doesn't fire a leap the moment you leave the ground)? */
    private static boolean jumpWasDown;
    /** Mid-air jumps used since last on the ground (the server checks too; this just avoids sending useless packets). */
    private static int airJumps;
    /** Was the player in the air at the end of last tick? (A ground jump has already lifted you off by now.) */
    private static boolean wasAirborne;

    private CharmKeys() {}

    private static KeyMapping key(String name, int key) {
        return new KeyMapping(name, KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, key, "key.categories.manacharms");
    }

    @Mod.EventBusSubscriber(modid = ManaCharms.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class ModEvents {
        @SubscribeEvent
        public static void keys(RegisterKeyMappingsEvent event) {
            event.register(DASH);
            event.register(SHOCKWAVE);
            event.register(SEEK);
            event.register(BOLT);
        }
    }

    @Mod.EventBusSubscriber(modid = ManaCharms.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static final class GameEvents {
        @SubscribeEvent
        public static void tick(TickEvent.ClientTickEvent event) {
            if (event.phase != TickEvent.Phase.END) return;
            Minecraft mc = Minecraft.getInstance();
            LocalPlayer p = mc.player;
            boolean playing = p != null && mc.screen == null;
            while (DASH.consumeClick())
                if (playing) Network.CHANNEL.sendToServer(new Network.DashPacket(p.input.forwardImpulse, p.input.leftImpulse));
            while (SHOCKWAVE.consumeClick())
                if (playing) Network.CHANNEL.sendToServer(new Network.AbilityPacket(Abilities.SHOCKWAVE));
            while (SEEK.consumeClick())
                if (playing) Network.CHANNEL.sendToServer(new Network.AbilityPacket(Abilities.SEEK));
            while (BOLT.consumeClick())
                if (playing) Network.CHANNEL.sendToServer(new Network.AbilityPacket(Abilities.BOLT));

            // Leap Ring: a fresh press of Jump while in the air.
            boolean jumpDown = playing && mc.options.keyJump.isDown();
            if (p != null && (p.onGround() || p.isInWater() || p.onClimbable())) airJumps = 0;
            if (jumpDown && !jumpWasDown && wasAirborne && p != null && !p.onGround() && !p.isInWater() && !p.isInLava()
                    && !p.onClimbable() && !p.getAbilities().flying && !p.isPassenger() && !p.isFallFlying()
                    && airJumps < 10 && Charms.wears(p, ManaCharms.LEAP_RING.get())) {
                airJumps++;
                Network.CHANNEL.sendToServer(new Network.AbilityPacket(Abilities.LEAP));
            }
            jumpWasDown = jumpDown;
            wasAirborne = p != null && !p.onGround();
        }
    }
}
