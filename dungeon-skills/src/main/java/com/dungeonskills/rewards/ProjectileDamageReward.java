package com.dungeonskills.rewards;

import com.dungeonskills.core.Sums;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.server.level.ServerPlayer;
import net.puffish.skillsmod.api.reward.RewardConfigContext;
import net.puffish.skillsmod.api.util.Problem;
import net.puffish.skillsmod.api.util.Result;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * More arrow damage when shot with one of some weapons (arrows ignore attack damage). Data:
 * {"weapons": ["#forge:tools/bows"], "percent": 5}. Several skills add up (percent × skills unlocked).
 */
public final class ProjectileDamageReward extends Counted {
    private static final Set<Counted> LIVE = newLiveSet();

    private final List<String> weapons;
    private final int percent;

    private ProjectileDamageReward(List<String> weapons, int percent) {
        super(LIVE);
        this.weapons = weapons;
        this.percent = percent;
    }

    public static Result<ProjectileDamageReward, Problem> create(RewardConfigContext ctx) {
        return ctx.getData().andThen(d -> {
            JsonObject o = d.getJson().getAsJsonObject();
            if (!o.has("weapons") || !o.has("percent"))
                return Result.failure(Problem.message("projectile_damage needs \"weapons\" and \"percent\""));
            List<String> weapons = new ArrayList<>();
            for (JsonElement w : o.getAsJsonArray("weapons")) weapons.add(w.getAsString());
            return Result.success(new ProjectileDamageReward(weapons, o.get("percent").getAsInt()));
        });
    }

    /** The extra arrow damage as a fraction, for what the shooter holds now (main or off hand). */
    public static double bonus(ServerPlayer p) {
        return Sums.bonus(LIVE.stream().map(r -> {
            ProjectileDamageReward pr = (ProjectileDamageReward) r;
            int n = pr.count(p);
            boolean held = n > 0 && (WeaponAttributeReward.matches(pr.weapons, p.getMainHandItem())
                    || WeaponAttributeReward.matches(pr.weapons, p.getOffhandItem()));
            return new int[]{held ? n : 0, pr.percent};
        }).toList());
    }
}
