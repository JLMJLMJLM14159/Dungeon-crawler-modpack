package com.dungeonskills.rewards;

import com.dungeonskills.core.Sums;
import com.google.gson.JsonObject;
import net.minecraft.server.level.ServerPlayer;
import net.puffish.skillsmod.api.reward.RewardConfigContext;
import net.puffish.skillsmod.api.util.Problem;
import net.puffish.skillsmod.api.util.Result;

import java.util.Set;

/** Quick Study: more XP on the temporary trees. Data: {"percent": 10}. */
public final class XpBonusReward extends Counted {
    private static final Set<Counted> LIVE = newLiveSet();
    private final int percent;

    private XpBonusReward(int percent) {
        super(LIVE);
        this.percent = percent;
    }

    public static Result<XpBonusReward, Problem> create(RewardConfigContext ctx) {
        return ctx.getData().andThen(d -> {
            JsonObject o = d.getJson().getAsJsonObject();
            if (!o.has("percent")) return Result.failure(Problem.message("xp_bonus needs \"percent\""));
            return Result.success(new XpBonusReward(o.get("percent").getAsInt()));
        });
    }

    /** The bonus as a fraction (0.3 = +30%). */
    public static double bonus(ServerPlayer p) {
        return Sums.bonus(LIVE.stream().map(r -> new int[]{r.count(p), ((XpBonusReward) r).percent}).toList());
    }
}
