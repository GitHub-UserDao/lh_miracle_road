package dev.lhkongyu.lhmiracleroad.config.occupation;

import java.util.ArrayList;
import java.util.List;

public class Occupation {
    String id;
    String name;
    String description;
    List<OccupationAttribute> occupationAttributes;
    List<OccupationConfig.LevelReward> levelRewards = List.of();
    List<OccupationConfig.LevelReward> milestoneRewards = List.of();

    public List<OccupationConfig.LevelReward> getLevelRewards() {
        return levelRewards;
    }

    public List<OccupationConfig.LevelReward> getMilestoneRewards() {
        return milestoneRewards;
    }

    public List<OccupationConfig.LevelReward> allLevelRewards() {
        if (milestoneRewards.isEmpty()) return levelRewards;
        List<OccupationConfig.LevelReward> combined = new ArrayList<>(levelRewards);
        combined.addAll(milestoneRewards);
        return combined;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public List<OccupationAttribute> getOccupationAttributes() {
        return occupationAttributes;
    }
}
