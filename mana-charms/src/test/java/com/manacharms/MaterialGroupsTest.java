package com.manacharms;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * miapi replaces (doesn't merge) a material's hidden_groups when an extension sets it, and the last file loaded wins.
 * Truly Modular: Arsenal gives these materials its "gem_melee" group, so we must not extend them at all: our modules
 * allow them by material key instead (a material's key is always one of its groups).
 */
class MaterialGroupsTest {
    private static final Map<String, String> GEM_MATERIALS = Map.of(
            "amethyst", "charm_stone",
            "diamond", "ring_band",
            "emerald", "ring_stone",
            "lapis_lazuli", "ring_stone",
            "nether_quartz", "ring_stone",
            "redstone", "ring_stone");

    @Test
    void gemMaterialsAreNotExtended() throws Exception {
        for (String file : List.of("stone_amethyst_shard", "band_diamond", "stone_emerald", "stone_lapis_lazuli",
                "stone_quartz", "stone_redstone")) {
            try (InputStream in = open("/data/miapi/material_extensions/manacharms/" + file + ".json")) {
                assertNull(in, file + " would overwrite Arsenal's gem group");
            }
        }
    }

    @Test
    void modulesAllowGemMaterialsByKey() throws Exception {
        for (Map.Entry<String, String> e : GEM_MATERIALS.entrySet()) {
            assertTrue(allowed(e.getValue()).contains(e.getKey()), e.getValue() + " should allow " + e.getKey());
        }
        assertTrue(allowed("charm_necklace").contains("diamond"));
    }

    private static List<String> allowed(String module) throws Exception {
        try (InputStream in = open("/data/miapi/modules/manacharms/" + module + ".json")) {
            JsonObject json = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            List<String> out = new ArrayList<>();
            json.getAsJsonObject("allowedMaterial").getAsJsonArray("allowedMaterials").forEach(g -> out.add(g.getAsString()));
            return out;
        }
    }

    private static InputStream open(String path) {
        return MaterialGroupsTest.class.getResourceAsStream(path);
    }
}
