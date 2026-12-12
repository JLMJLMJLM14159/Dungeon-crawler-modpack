package com.dungeonskills;

import com.dungeonskills.rewards.RunStartPoints;
import com.dungeonskills.rewards.GiveItemReward;
import com.dungeonskills.rewards.ProjectileDamageReward;
import com.dungeonskills.rewards.WeaponAttributeReward;
import com.dungeonskills.rewards.XpBonusReward;
import com.mojang.logging.LogUtils;
import net.puffish.skillsmod.api.SkillsAPI;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import org.slf4j.Logger;

@Mod(DungeonSkills.MOD_ID)
public class DungeonSkills {
    public static final String MOD_ID = "dungeonskills";
    public static final Logger LOGGER = LogUtils.getLogger();

    public DungeonSkills() {
        MinecraftForge.EVENT_BUS.register(RunHooks.class);
        MinecraftForge.EVENT_BUS.register(XpEvents.class);
        MinecraftForge.EVENT_BUS.register(Respec.class);
        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, Config.SPEC);
        RunHooks.registerSkillEvents();
        SkillsAPI.registerReward(Trees.id("xp_bonus"), XpBonusReward::create);
        SkillsAPI.registerReward(Trees.id("run_start_points"), RunStartPoints::create);
        SkillsAPI.registerReward(Trees.id("weapon_attribute"), WeaponAttributeReward::create);
        SkillsAPI.registerReward(Trees.id("projectile_damage"), ProjectileDamageReward::create);
        SkillsAPI.registerReward(Trees.id("give_item"), GiveItemReward::create);
    }
}
