package dev.lhkongyu.lhmiracleroad.config.strengthen;

import com.google.common.reflect.TypeToken;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import dev.lhkongyu.lhmiracleroad.LHMiracleRoad;
import dev.lhkongyu.lhmiracleroad.config.BundledDefaults;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.fml.util.thread.EffectiveSide;

import java.io.IOException;
import java.io.Reader;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.ToIntFunction;

public class StrengthenConfig {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static final Path PATH = FMLPaths.CONFIGDIR.get().resolve(LHMiracleRoad.MODID).resolve("strengthen");

    private static final Type WEAPONS = new TypeToken<List<ItemWeapons>>(){}.getType();
    private static final Type TOOLS = new TypeToken<List<ItemTool>>(){}.getType();
    private static final Type RANGED = new TypeToken<List<ItemRangedWeapons>>(){}.getType();
    private static final Type ARMOR = new TypeToken<List<ItemArmor>>(){}.getType();
    private static final Type MAGIC = new TypeToken<List<ItemMagicStaff>>(){}.getType();

    private static volatile Tables server = tables(
            defaults("weapon.json", WEAPONS), defaults("tool.json", TOOLS),
            defaults("ranged_weapon.json", RANGED), defaults("armor.json", ARMOR),
            defaults("magic_staffs.json", MAGIC));
    private static volatile Tables client;

    public static void load() {
        try {
            reloadFromEditor();
        } catch (Exception e) {
            LHMiracleRoad.LOGGER.error("Failed load strengthen config", e);
        }
    }

    public static void reloadFromEditor() throws IOException {
        Files.createDirectories(PATH);
        server = tables(
                    loadFile("weapon.json", WEAPONS),
                    loadFile("tool.json", TOOLS),
                    loadFile("ranged_weapon.json", RANGED),
                    loadFile("armor.json", ARMOR),
                    loadFile("magic_staffs.json", MAGIC));
    }

    public static JsonObject snapshot() {
        Tables data = server;
        JsonObject json = new JsonObject();
        // Gson skips the anonymous values view of an immutable map when inferring its type.
        json.add("weapon", GSON.toJsonTree(List.copyOf(data.weapons().values()), WEAPONS));
        json.add("tool", GSON.toJsonTree(List.copyOf(data.tools().values()), TOOLS));
        json.add("ranged_weapon", GSON.toJsonTree(List.copyOf(data.ranged().values()), RANGED));
        json.add("armor", GSON.toJsonTree(List.copyOf(data.armor().values()), ARMOR));
        json.add("magic_staffs", GSON.toJsonTree(List.copyOf(data.magic().values()), MAGIC));
        return json;
    }

    public static void setClientSnapshot(JsonObject json) {
        client = json == null ? null : tables(
                GSON.fromJson(json.get("weapon"), WEAPONS),
                GSON.fromJson(json.get("tool"), TOOLS),
                GSON.fromJson(json.get("ranged_weapon"), RANGED),
                GSON.fromJson(json.get("armor"), ARMOR),
                GSON.fromJson(json.get("magic_staffs"), MAGIC));
    }

    private static Tables current() {
        Tables synced = client;
        return EffectiveSide.get().isClient() && synced != null ? synced : server;
    }

    private static Tables tables(List<ItemWeapons> weapons, List<ItemTool> tools, List<ItemRangedWeapons> ranged,
                                 List<ItemArmor> armor, List<ItemMagicStaff> magic) {
        return new Tables(index(weapons, ItemWeapons::getLv), index(tools, ItemTool::getLv),
                index(ranged, ItemRangedWeapons::getLv), index(armor, ItemArmor::getLv),
                index(magic, ItemMagicStaff::getLv));
    }

    private static <T> Map<Integer, T> index(List<T> entries, ToIntFunction<T> level) {
        Map<Integer, T> result = new HashMap<>();
        for (T entry : entries) result.put(level.applyAsInt(entry), entry);
        return Map.copyOf(result);
    }

    private record Tables(Map<Integer, ItemWeapons> weapons, Map<Integer, ItemTool> tools,
                          Map<Integer, ItemRangedWeapons> ranged, Map<Integer, ItemArmor> armor,
                          Map<Integer, ItemMagicStaff> magic) {}

    private static <T> List<T> defaults(String fileName, Type type) {
        return GSON.fromJson(BundledDefaults.json("strengthen/" + fileName), type);
    }

    private static <T> List<T> loadFile(String fileName, Type type) throws IOException {
        Path file = PATH.resolve(fileName);
        BundledDefaults.install("strengthen/" + fileName, file);
        try (Reader reader = Files.newBufferedReader(file)) {
            List<T> list = GSON.fromJson(reader, type);
            return list == null ? defaults(fileName, type) : list;
        }
    }

    public record ExtraAttribute(String attribute_id, String operation, double value) {}

    public enum Category { MELEE, RANGED, MAGIC_STAFF, TOOL, ARMOR }

    public static abstract class StrengthenLevel {
        private List<ExtraAttribute> extra_attributes = List.of();
    }

    public static List<ExtraAttribute> extraAttributes(Category type, int level) {
        Tables data = current();
        StrengthenLevel row = switch (type) {
            case MELEE -> data.weapons().get(level);
            case RANGED -> data.ranged().get(level);
            case MAGIC_STAFF -> data.magic().get(level);
            case TOOL -> data.tools().get(level);
            case ARMOR -> data.armor().get(level);
        };
        return row == null || row.extra_attributes == null ? List.of() : row.extra_attributes;
    }

    public static ItemWeapons getWeapon(int lv) {
        return atLevel(current().weapons(), lv);
    }

    public static ItemTool getTool(int lv) {
        return atLevel(current().tools(), lv);
    }

    public static ItemRangedWeapons getRangedWeapon(int lv) {
        return atLevel(current().ranged(), lv);
    }

    public static ItemArmor getArmor(int lv) {
        return atLevel(current().armor(), lv);
    }

    public static ItemMagicStaff getMagicStaff(int lv) {
        return atLevel(current().magic(), lv);
    }

    private static <T> T atLevel(Map<Integer, T> table, int level) {
        return table.getOrDefault(level, table.get(1));
    }
}
