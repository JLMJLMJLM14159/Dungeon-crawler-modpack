package com.baseshop;

import com.baseshop.core.*;
import com.google.gson.GsonBuilder;
import com.mojang.logging.LogUtils;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tags.TagKey;
import net.minecraftforge.event.OnDatapackSyncEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.loading.FMLPaths;
import org.slf4j.Logger;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/** The price table: worked out when the server starts and after /reload, from the config files and the recipes. */
public final class Prices {
    private static final Logger LOG = LogUtils.getLogger();

    private static volatile PriceResult current = new PriceResult(Map.of(), Map.of(), List.of(), List.of(), List.of());
    private static volatile PriceFiles.RawPrices lists = PriceFiles.parseRaw("{}");
    private static volatile Map<String, Double> rawPrices = Map.of();
    private static volatile Map<String, Double> enchantOverrides = Map.of();

    private Prices() {}

    public static PriceResult current() { return current; }

    /** Items the shop sells: raw-priced (and not undercut by a recipe), and allowed by the for-sale lists. */
    public static boolean forSale(String item) {
        return rawPrices.containsKey(item) && "raw".equals(current.source().get(item)) && lists.canBuy(item);
    }

    public static Map<String, Double> enchantOverrides() { return enchantOverrides; }

    @SubscribeEvent
    public static void onStarted(ServerStartedEvent e) { rebuild(e.getServer()); }

    @SubscribeEvent
    public static void onDatapackSync(OnDatapackSyncEvent e) {
        if (e.getPlayer() == null) rebuild(e.getPlayerList().getServer());   // null player = /reload
    }

    /** Rebuilds the prices; if anything goes wrong the previous prices stay, so a bad file never stops the server. */
    public static void rebuild(MinecraftServer server) {
        try {
            build(server);
        } catch (RuntimeException | LinkageError ex) {
            LOG.error("Base Shop: couldn't work out prices, keeping the previous ones", ex);
        }
    }

    private static void build(MinecraftServer server) {
        Path dir = FMLPaths.CONFIGDIR.get().resolve("baseshop");
        String rawJson = readOrCreate(dir.resolve("raw_prices.json"), "default_raw_prices.json");
        String enchJson = readOrCreate(dir.resolve("enchant_prices.json"), "default_enchant_prices.json");

        PriceFiles.RawPrices raw = PriceFiles.parseRaw(rawJson);
        for (String err : raw.errors()) LOG.warn("Base Shop: {}", err);
        Map<String, Double> resolved = PriceFiles.resolve(raw, Prices::tagItems);

        Map<String, Integer> ignored = new TreeMap<>();
        List<Recipe> recipes = new ArrayList<>(RecipeReader.read(server.getRecipeManager(), server.registryAccess(), ignored));
        recipes.addAll(raw.conversions());
        PriceResult result = PriceGraph.solve(resolved, recipes);

        rawPrices = resolved;
        lists = raw;
        enchantOverrides = PriceFiles.parseEnchants(enchJson);
        current = result;
        ItemPricer.clearCaches();

        List<String> all = new ArrayList<>();
        for (ResourceLocation id : BuiltInRegistries.ITEM.keySet()) if (!id.getPath().equals("air")) all.add(id.toString());
        Path logs = FMLPaths.GAMEDIR.get().resolve("logs");
        try {
            Files.createDirectories(logs);
            Files.writeString(logs.resolve("baseshop-report.txt"), Report.render(result, resolved, all, ignored));
            Files.writeString(logs.resolve("baseshop-prices.csv"), csv(result));
            Files.writeString(logs.resolve("baseshop-recipes.json"), new GsonBuilder().create().toJson(recipes));
        } catch (IOException ex) {
            LOG.warn("Base Shop: couldn't write the price report", ex);
        }
        LOG.info("Base Shop: priced {} items (see logs/baseshop-report.txt)", result.prices().size());
    }

    private static List<String> tagItems(String tag) {
        ResourceLocation rl = ResourceLocation.tryParse(tag);
        if (rl == null) return List.of();
        List<String> out = new ArrayList<>();
        BuiltInRegistries.ITEM.getTag(TagKey.create(Registries.ITEM, rl))
                .ifPresent(set -> set.forEach(h -> out.add(RecipeReader.id(h.value()))));
        return out;
    }

    private static String csv(PriceResult r) {
        StringBuilder b = new StringBuilder("item,price,source\n");
        new TreeMap<>(r.prices()).forEach((k, v) ->
                b.append(k).append(',').append(String.format(Locale.ROOT, "%.4f", v)).append(',').append(r.source().get(k)).append('\n'));
        return b.toString();
    }

    private static String readOrCreate(Path file, String defaultResource) {
        try {
            if (!Files.exists(file)) {
                Files.createDirectories(file.getParent());
                try (InputStream in = Prices.class.getResourceAsStream("/baseshop/" + defaultResource)) {
                    if (in != null) Files.copy(in, file);
                }
            }
            return Files.readString(file, StandardCharsets.UTF_8);
        } catch (IOException e) {
            LOG.warn("Base Shop: couldn't read {}", file, e);
            return "{}";
        }
    }
}
