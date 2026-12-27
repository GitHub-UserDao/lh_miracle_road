package dev.lhkongyu.lhmiracleroad.items.trophy;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import dev.lhkongyu.lhmiracleroad.LHMiracleRoad;
import dev.lhkongyu.lhweaponstrengthen.LHWeaponStrengthen;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.registries.ForgeRegistries;

public class TrophyEntry {

    // 仅转换已拆分到武器强化的奖励物品，保留原模组的饰品、灵魂和自定义 NBT。
    public static void resolveLegacyItems(JsonArray groups) {
        for (var element : groups) {
            if (!(element instanceof JsonObject group) || !(group.get("entries") instanceof JsonArray entries)) continue;
            for (var reward : entries) {
                if (!(reward instanceof JsonObject entry) || !entry.has("item")
                        || !entry.get("item").isJsonPrimitive() || !entry.getAsJsonPrimitive("item").isString()) continue;
                ResourceLocation id = ResourceLocation.tryParse(entry.get("item").getAsString());
                if (id == null || !LHMiracleRoad.MODID.equals(id.getNamespace())
                        || ForgeRegistries.ITEMS.containsKey(id)) continue;
                ResourceLocation moved = new ResourceLocation(LHWeaponStrengthen.MODID, id.getPath());
                if (ForgeRegistries.ITEMS.containsKey(moved)) entry.addProperty("item", moved.toString());
            }
        }
    }

    public String item;

    public int weight;

    public int min;

    public int max;

    public String nbt = "";

    public float luckWeight = 0;

    public int getWeight(float luck) {
        if (luckWeight <= 0) return weight;

        return Math.max(1, Math.round(weight + (luck * luckWeight * 0.8F)));
    }
}
