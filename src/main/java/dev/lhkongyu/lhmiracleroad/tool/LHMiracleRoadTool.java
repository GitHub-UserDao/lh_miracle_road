package dev.lhkongyu.lhmiracleroad.tool;

import dev.lhkongyu.lhmiracleroad.LHMiracleRoad;
import dev.lhkongyu.lhmiracleroad.config.LHMiracleRoadConfig;
import dev.lhkongyu.lhmiracleroad.entity.player.PlayerSoulEntity;
import dev.lhkongyu.lhweaponstrengthen.LHWeaponStrengthen;
import dev.lhkongyu.lhweaponstrengthen.tool.LHWeaponStrengthenTool;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.item.*;

import java.util.*;

public class LHMiracleRoadTool extends LHWeaponStrengthenTool {

    public static final Map<UUID, PlayerSoulEntity> SOUL_ENTITY_MAP = new HashMap<>();

    /**
     * 转入路径转换为 带 modid 的 ResourceLocation对象
     * @param path
     * @return
     */
    public static ResourceLocation resourceLocationId(String path){

        return new ResourceLocation(LHMiracleRoad.MODID,path);
    }

    // 拆分后属性统一由武器强化注册。只转换属性 ID，保留物品、职业及其他模组的命名空间。
    public static String attributeId(String name) {
        String prefix = LHMiracleRoad.MODID + ":";
        return name != null && name.startsWith(prefix)
                ? LHWeaponStrengthen.MODID + ":" + name.substring(prefix.length()) : name;
    }

    public static Attribute stringConversionAttribute(String name) {
        return LHWeaponStrengthenTool.stringConversionAttribute(attributeId(name));
    }

    public static double calculateTotalIncrease(int level, double value, double levelPromoteValue, int levelPromote,double min) {
        return calculateTotalIncrease(level, value, levelPromoteValue, levelPromote, min,
                LHMiracleRoadConfig.COMMON.LEVEL_BASE.get());
    }

    public static int evaluateUpgradeSoulCost(String formula, int level) {
        try {
            return evaluateFormula(formula, level);
        } catch (RuntimeException | StackOverflowError invalid) {
            return evaluateFormula(LHMiracleRoadConfig.COMMON.EMPIRICAL_CALCULATION_FORMULA.getDefault(), level);
        }
    }

    public static int evaluateSoulReward(int exp, int hp, int atk, int arm, int atou, int buff) {
        var formula = LHMiracleRoadConfig.COMMON.EXPERIENCE_ACQUISITION_FORMULA;
        try {
            return evaluateFormula(formula.get(), exp, hp, atk, arm, atou, buff);
        } catch (RuntimeException | StackOverflowError invalid) {
            return evaluateFormula(formula.getDefault(), exp, hp, atk, arm, atou, buff);
        }
    }
}
