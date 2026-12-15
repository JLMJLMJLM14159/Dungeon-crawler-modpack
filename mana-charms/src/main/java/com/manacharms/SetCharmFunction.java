package com.manacharms;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonSerializationContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.LootItemConditionalFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctionType;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Loot function {@code manacharms:set_charm}: turns the entry's item into a modular ring or charm.
 * <pre>{"function": "manacharms:set_charm", "effects": ["dash", "bolt"] | "random_ring" | "random_charm",
 *  "bands": {"copper": 40, "iron": 40, "gold": 15, "diamond": 4, "netherite": 1}}</pre>
 * Without "effects", an old item keeps its own effect, a plain ring gets a random ring effect and a plain charm a
 * random charm effect. Without "bands", the default weights are used.
 */
public class SetCharmFunction extends LootItemConditionalFunction {
    private final List<Effect> effects;
    private final Map<String, Integer> bands;

    SetCharmFunction(LootItemCondition[] conditions, List<Effect> effects, Map<String, Integer> bands) {
        super(conditions);
        this.effects = effects;
        this.bands = bands;
    }

    @Override
    public LootItemFunctionType getType() {
        return ManaCharms.SET_CHARM.get();
    }

    @Override
    protected ItemStack run(ItemStack stack, LootContext context) {
        List<Effect> pool = effects;
        if (pool.isEmpty()) {
            Effect own = ModularCharms.effect(stack);
            if (own != null) pool = List.of(own);
            else pool = ofKind(!(stack.getItem() instanceof ModularCharmItem m) || m.ring());
        }
        Effect effect = pool.get(context.getRandom().nextInt(pool.size()));
        int total = BandPicker.total(bands);
        String band = total <= 0 ? "iron" : BandPicker.pick(bands, context.getRandom().nextInt(total));
        return ModularCharms.make(effect, band);
    }

    static List<Effect> ofKind(boolean ring) {
        List<Effect> out = new ArrayList<>();
        for (Effect e : Effect.values()) if (e.ring() == ring) out.add(e);
        return out;
    }

    public static class Serializer extends LootItemConditionalFunction.Serializer<SetCharmFunction> {
        @Override
        public void serialize(JsonObject json, SetCharmFunction f, JsonSerializationContext context) {
            super.serialize(json, f, context);
            com.google.gson.JsonArray effects = new com.google.gson.JsonArray();
            f.effects.forEach(e -> effects.add(e.id()));
            json.add("effects", effects);
            JsonObject bands = new JsonObject();
            f.bands.forEach(bands::addProperty);
            json.add("bands", bands);
        }

        @Override
        public SetCharmFunction deserialize(JsonObject json, JsonDeserializationContext context, LootItemCondition[] conditions) {
            List<Effect> effects = new ArrayList<>();
            JsonElement e = json.get("effects");
            if (e != null && e.isJsonPrimitive()) {
                String s = e.getAsString();
                if (s.equals("random_ring")) effects.addAll(ofKind(true));
                else if (s.equals("random_charm")) effects.addAll(ofKind(false));
                else if (Effect.byId(s) != null) effects.add(Effect.byId(s));
            } else if (e != null && e.isJsonArray()) {
                for (JsonElement id : e.getAsJsonArray()) {
                    Effect effect = Effect.byId(id.getAsString());
                    if (effect != null) effects.add(effect);
                }
            }
            Map<String, Integer> bands = new LinkedHashMap<>();
            if (json.has("bands")) {
                for (Map.Entry<String, JsonElement> b : json.getAsJsonObject("bands").entrySet())
                    bands.put(b.getKey(), b.getValue().getAsInt());
            } else {
                bands.putAll(BandPicker.DEFAULT);
            }
            return new SetCharmFunction(conditions, List.copyOf(effects), bands);
        }
    }
}
