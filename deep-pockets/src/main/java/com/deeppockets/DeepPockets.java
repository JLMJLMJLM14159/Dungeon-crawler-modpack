package com.deeppockets;

import com.deeppockets.net.Net;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(DeepPockets.MOD_ID)
public final class DeepPockets {
    public static final String MOD_ID = "deeppockets";
    public static final Logger LOGGER = LoggerFactory.getLogger("Deep Pockets");

    public DeepPockets() {
        Net.register();
        MinecraftForge.EVENT_BUS.register(Events.class);
        if (Runs.egLoaded()) MinecraftForge.EVENT_BUS.register(EgBridge.class);
        if (FMLEnvironment.dist == Dist.CLIENT) MinecraftForge.EVENT_BUS.register(com.deeppockets.client.PocketsPanel.class);
    }
}
