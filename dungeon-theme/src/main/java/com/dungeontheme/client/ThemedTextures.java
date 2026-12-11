package com.dungeontheme.client;

import com.dungeontheme.Config;
import com.dungeontheme.DungeonTheme;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.logging.LogUtils;
import java.io.FileNotFoundException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import org.slf4j.Logger;

/**
 * Dark copies of menu textures. While a screen draws, every texture it blits is swapped for its
 * recoloured copy, made the first time it is seen. Copies are dropped on a resource reload.
 */
public final class ThemedTextures {
    private static final Logger LOG = LogUtils.getLogger();
    /** Rows of vanilla textures that hold a hovered button: these get the amber hover colours. */
    private static final Map<ResourceLocation, int[]> HOVER_ROWS = Map.of(
            new ResourceLocation("minecraft", "textures/gui/widgets.png"), new int[] {86, 105},
            new ResourceLocation("minecraft", "textures/gui/container/enchanting_table.png"), new int[] {204, 222});

    /** True only while a themed screen is drawing (Screen.renderWithTooltip). */
    public static boolean drawingScreen;

    private static final Map<ResourceLocation, ResourceLocation> CACHE = new HashMap<>();

    private ThemedTextures() {
    }

    public static ResourceLocation swap(ResourceLocation texture) {
        if (!drawingScreen || texture == null) {
            return texture;
        }
        ResourceLocation cached = CACHE.get(texture);
        if (cached != null) {
            return cached;
        }
        ResourceLocation result = make(texture);
        CACHE.put(texture, result);
        return result;
    }

    /** Textures that are pictures rather than menu chrome, or that are ours already. */
    static boolean skipped(ResourceLocation texture) {
        String path = texture.getPath();
        return DungeonTheme.MOD_ID.equals(texture.getNamespace())
                || path.startsWith("textures/gui/title/")
                || path.startsWith("textures/map/")
                || path.startsWith("textures/atlas/")
                || path.startsWith("textures/entity/")
                || !path.endsWith(".png")
                || Config.skipTexture(texture);
    }

    private static ResourceLocation make(ResourceLocation texture) {
        if (skipped(texture)) {
            return texture;
        }
        Minecraft mc = Minecraft.getInstance();
        Optional<Resource> resource = mc.getResourceManager().getResource(texture);
        if (resource.isEmpty()) {
            return texture; // a dynamic texture (skins, map items...): not a file, leave it
        }
        NativeImage image;
        try (InputStream in = resource.get().open()) {
            image = NativeImage.read(in);
        } catch (FileNotFoundException e) {
            return texture;
        } catch (Exception e) {
            LOG.warn("Dungeon Theme: can't read {}, leaving it as it is ({})", texture, e.toString());
            return texture;
        }
        if (texture.getPath().endsWith("options_background.png") || texture.getPath().endsWith("dirt_background.png")) {
            flat(image);
        } else {
            recolour(image, HOVER_ROWS.get(texture));
        }
        ResourceLocation themed = new ResourceLocation(DungeonTheme.MOD_ID,
                "themed/" + texture.getNamespace() + "/" + texture.getPath());
        mc.getTextureManager().register(themed, new DynamicTexture(image));
        return themed;
    }

    private static void recolour(NativeImage image, int[] hoverRows) {
        for (int y = 0; y < image.getHeight(); y++) {
            boolean hover = hoverRows != null && y >= hoverRows[0] && y <= hoverRows[1];
            for (int x = 0; x < image.getWidth(); x++) {
                int argb = fromAbgr(image.getPixelRGBA(x, y));
                int out = hover && (argb >>> 24) != 0 ? Palette.hoverPixel(argb) : Palette.pixel(argb);
                image.setPixelRGBA(x, y, fromAbgr(out)); // the swap is its own inverse
            }
        }
    }

    /**
     * The dirt behind menus and lists becomes a plain tile. Vanilla tints it to a quarter (backgrounds,
     * list edges) or an eighth (list bodies), so the tile is four times BG: a quarter lands on BG.
     */
    private static void flat(NativeImage image) {
        int tile = 0xFF000000 | (Math.min(255, ((Palette.BG >> 16) & 0xFF) * 4) << 16)
                | (Math.min(255, ((Palette.BG >> 8) & 0xFF) * 4) << 8) | Math.min(255, (Palette.BG & 0xFF) * 4);
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                image.setPixelRGBA(x, y, fromAbgr(tile));
            }
        }
    }

    /** NativeImage is ABGR; swapping the red and blue bytes converts either way. */
    static int fromAbgr(int c) {
        return (c & 0xFF00FF00) | ((c & 0xFF) << 16) | ((c >> 16) & 0xFF);
    }

    /** Drops every themed copy (resource reload: packs may have changed the originals). */
    public static void clear() {
        TextureManager manager = Minecraft.getInstance().getTextureManager();
        for (ResourceLocation themed : CACHE.values()) {
            if (DungeonTheme.MOD_ID.equals(themed.getNamespace())) {
                manager.release(themed);
            }
        }
        CACHE.clear();
    }
}
