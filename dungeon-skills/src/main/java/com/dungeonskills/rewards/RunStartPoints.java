package com.dungeonskills.rewards;

import com.dungeonskills.core.Sums;
import com.google.gson.JsonObject;
import net.minecraft.server.level.ServerPlayer;
import net.puffish.skillsmod.api.reward.RewardConfigContext;
import net.puffish.skillsmod.api.util.Problem;
import net.puffish.skillsmod.api.util.Result;

import java.util.Set;

/** Head Start: free class points at the start of every run. Data: {"points": 1}. */
public final class RunStartPoints extends Counted {
    private static final Set<Counted> LIVE = newLiveSet();
    private final int points;

    private RunStartPoints(int points) {
        super(LIVE);
        this.points = points;
    }

    public static Result<RunStartPoints, Problem> create(RewardConfigContext ctx) {
        return ctx.getData().andThen(d -> {
            JsonObject o = d.getJson().getAsJsonObject();
            if (!o.has("points")) return Result.failure(Problem.message("run_start_points needs \"points\""));
            return Result.success(new RunStartPoints(o.get("points").getAsInt()));
        });
    }

    public static int total(ServerPlayer p) {
        return Sums.points(LIVE.stream().map(r -> new int[]{r.count(p), ((RunStartPoints) r).points}).toList());
    }
}
