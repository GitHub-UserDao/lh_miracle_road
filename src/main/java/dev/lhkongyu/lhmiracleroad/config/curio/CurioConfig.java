package dev.lhkongyu.lhmiracleroad.config.curio;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import dev.lhkongyu.lhmiracleroad.LHMiracleRoad;
import dev.lhkongyu.lhmiracleroad.config.BundledDefaults;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraftforge.fml.loading.FMLPaths;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class CurioConfig {
    private static final Map<Profile, List<Stat>> PROFILES = new LinkedHashMap<>();
    static {
        for (Stat stat : Stat.values()) {
            PROFILES.computeIfAbsent(stat.profile, ignored -> new ArrayList<>()).add(stat);
        }
    }

    private static volatile Map<Stat, Number> serverValues = Map.of();
    private static volatile Map<Stat, Number> clientValues = Map.of();

    private CurioConfig() {}

    public static void load() {
        load(root());
    }

    public static void load(Path root) {
        Map<Stat, Number> loaded = new EnumMap<>(Stat.class);
        for (Profile profile : profiles()) {
            Path file = root.resolve(profile.file());
            try {
                BundledDefaults.install(profile.resource(), file);
                readValues(profile, read(file), loaded);
            } catch (IOException ex) {
                LHMiracleRoad.LOGGER.warn("Could not read curio settings {}; using defaults", file, ex);
            }
        }
        serverValues = Map.copyOf(loaded);
    }

    public static void reloadFromEditor() throws IOException {
        reload(root());
    }

    public static void reload(Path root) throws IOException {
        Map<Stat, Number> loaded = new EnumMap<>(Stat.class);
        for (Profile profile : profiles()) {
            readValues(profile, read(root.resolve(profile.file())), loaded);
        }
        serverValues = Map.copyOf(loaded);
    }

    private static Path root() {
        return FMLPaths.CONFIGDIR.get().resolve(LHMiracleRoad.MODID);
    }

    private static JsonObject read(Path file) throws IOException {
        if (Files.notExists(file)) return new JsonObject();
        try (var reader = Files.newBufferedReader(file)) {
            JsonElement value = JsonParser.parseReader(reader);
            if (value instanceof JsonObject object) return object;
            throw new IOException("Expected a JSON object in " + file);
        } catch (JsonParseException ex) {
            throw new IOException("Invalid JSON in " + file, ex);
        }
    }

    public static List<Profile> profiles() {
        return List.copyOf(PROFILES.keySet());
    }

    public static JsonObject normalize(Profile profile, JsonObject object) {
        JsonObject result = new JsonObject();
        for (Stat stat : PROFILES.get(profile)) {
            Number value = stat.parse(object.get(stat.key));
            result.addProperty(stat.key, value == null ? stat.defaultValue : value);
        }
        return result;
    }

    public static void validate(JsonObject document) {
        JsonObject defaults = document(Map.of());
        if (!document.keySet().equals(defaults.keySet())) throw new IllegalArgumentException("Invalid curio categories");
        for (String category : defaults.keySet()) {
            JsonObject items = object(document, category);
            if (!items.keySet().equals(object(defaults, category).keySet())) {
                throw new IllegalArgumentException("Invalid curio items in " + category);
            }
        }
        for (Profile profile : profiles()) {
            JsonObject fields = object(object(document, profile.category()), profile.item());
            List<Stat> stats = PROFILES.get(profile);
            if (fields.size() != stats.size()) throw new IllegalArgumentException("Invalid fields for " + profile.item());
            for (Stat stat : stats) {
                if (stat.parse(fields.get(stat.key)) == null) {
                    throw new IllegalArgumentException("Invalid value: " + profile.item() + "." + stat.key
                            + (stat.integerMax >= 0 ? " (integer 0-" + stat.integerMax + ")" : ""));
                }
            }
        }
    }

    public static JsonObject snapshot() {
        return document(serverValues);
    }

    public static void setClientSnapshot(JsonObject json) {
        if (json == null) {
            clientValues = Map.of();
            return;
        }
        validate(json);
        Map<Stat, Number> loaded = new EnumMap<>(Stat.class);
        for (Profile profile : profiles()) {
            readValues(profile, object(object(json, profile.category()), profile.item()), loaded);
        }
        clientValues = Map.copyOf(loaded);
    }

    private static JsonObject document(Map<Stat, Number> values) {
        JsonObject result = new JsonObject();
        for (Profile profile : profiles()) {
            JsonObject category = result.getAsJsonObject(profile.category());
            if (category == null) {
                category = new JsonObject();
                result.add(profile.category(), category);
            }
            JsonObject item = new JsonObject();
            for (Stat stat : PROFILES.get(profile)) {
                item.addProperty(stat.key, values.getOrDefault(stat, stat.defaultValue));
            }
            category.add(profile.item(), item);
        }
        return result;
    }

    private static JsonObject object(JsonObject container, String key) {
        if (container.get(key) instanceof JsonObject object) return object;
        throw new IllegalArgumentException("Expected an object for " + key);
    }

    private static void readValues(Profile profile, JsonObject object, Map<Stat, Number> values) {
        for (Stat stat : PROFILES.get(profile)) {
            Number value = stat.parse(object.get(stat.key));
            if (value != null) values.put(stat, value);
        }
    }

    public record Profile(String category, String item) {
        private String resource() {
            return "curio/" + category + "/" + item + ".json";
        }

        public Path file() {
            return Path.of("curio", category, item + ".json");
        }
    }

    public enum Stat {
        BERSERK_BRACELET_ATTACK_SPEED(new Profile("bracelet", "berserk_bracelet"), "attack_speed"),
        HEAVY_BRACELET_BURDEN(new Profile("bracelet", "heavy_bracelet"), "burden"),
        HUNTER_MARK_MAX_ADDITION(new Profile("bracelet", "hunter_mark"), "hunter_mark_max_addition", 256),
        LUCKY_BRACELET_LUCK(new Profile("bracelet", "lucky_bracelet"), "luck"),
        LUCKY_BRACELET_CRITICAL_HIT_RATE(new Profile("bracelet", "lucky_bracelet"), "critical_hit_rate"),
        ANCIENT_SPELLCRAFT_RING_MAGIC_DAMAGE_ADDITION(new Profile("ring", "ancient_spellcraft_ring"), "magic_damage_addition"),
        CAT_RING_MOVEMENT_SPEED(new Profile("ring", "cat_ring"), "movement_speed"),
        CAT_RING_JUMP(new Profile("ring", "cat_ring"), "jump"),
        COSSET_RING_VALUE(new Profile("ring", "cosset_ring"), "value"),
        COSSET_RING_LUCK(new Profile("ring", "cosset_ring"), "luck"),
        DARK_RING_MAGIC_DAMAGE_ADDITION(new Profile("ring", "dark_ring"), "magic_damage_addition"),
        DARK_RING_DAMAGE_REDUCTION(new Profile("ring", "dark_ring"), "damage_reduction"),
        DESIRE_RING_CRITICAL_HIT_DAMAGE(new Profile("ring", "desire_ring"), "critical_hit_damage"),
        DESIRE_RING_CRITICAL_HIT_RATE(new Profile("ring", "desire_ring"), "critical_hit_rate"),
        DESIRE_RING_DAMAGE_REDUCTION(new Profile("ring", "desire_ring"), "damage_reduction"),
        ENDLESS_DESIRE_CRITICAL_HIT_DAMAGE(new Profile("ring", "endless_desire"), "critical_hit_damage"),
        ENDLESS_DESIRE_CRITICAL_HIT_RATE(new Profile("ring", "endless_desire"), "critical_hit_rate"),
        ENDLESS_DESIRE_DAMAGE_REDUCTION(new Profile("ring", "endless_desire"), "damage_reduction"),
        FLAME_RING_MAGIC_DAMAGE_ADDITION(new Profile("ring", "flame_ring"), "magic_damage_addition"),
        FLAME_RING_DAMAGE_REDUCTION(new Profile("ring", "flame_ring"), "damage_reduction"),
        GREEDY_GOLD_SERPENT_RING_SOUL_INCREASE(new Profile("ring", "greedy_gold_serpent_ring"), "soul_increase"),
        GREEDY_GOLD_SERPENT_RING_LUCK(new Profile("ring", "greedy_gold_serpent_ring"), "luck"),
        GREEDY_GOLD_SERPENT_RING_CRITICAL_HIT_RATE(new Profile("ring", "greedy_gold_serpent_ring"), "critical_hit_rate"),
        GREEDY_SILVER_SERPENT_RING_SOUL_INCREASE(new Profile("ring", "greedy_silver_serpent_ring"), "soul_increase"),
        HOLY_RING_MAGIC_DAMAGE_ADDITION(new Profile("ring", "holy_ring"), "magic_damage_addition"),
        HOLY_RING_DAMAGE_REDUCTION(new Profile("ring", "holy_ring"), "damage_reduction"),
        LIFE_RING_MAX_HEALTH(new Profile("ring", "life_ring"), "max_health"),
        LIGHTNING_RING_MAGIC_DAMAGE_ADDITION(new Profile("ring", "lightning_ring"), "magic_damage_addition"),
        LIGHTNING_RING_DAMAGE_REDUCTION(new Profile("ring", "lightning_ring"), "damage_reduction"),
        MAGIC_RING_MAGIC_DAMAGE_ADDITION(new Profile("ring", "magic_ring"), "magic_damage_addition"),
        MAGIC_RING_DAMAGE_REDUCTION(new Profile("ring", "magic_ring"), "damage_reduction"),
        RECOVERY_RING_HEALING(new Profile("ring", "recovery_ring"), "healing"),
        SOUL_RING_MAGIC_DAMAGE_ADDITION(new Profile("ring", "soul_ring"), "magic_damage_addition"),
        SOUL_RING_DAMAGE_REDUCTION(new Profile("ring", "soul_ring"), "damage_reduction"),
        BIG_SHIELD_TALISMAN_DAMAGE_REDUCTION(new Profile("talisman", "big_shield_talisman"), "damage_reduction"),
        BLOOD_TALISMAN_ABNORMAL_BUILDUP(new Profile("talisman", "blood_talisman"), "abnormal_buildup"),
        BLOOD_TALISMAN_ABNORMAL_DAMAGE(new Profile("talisman", "blood_talisman"), "abnormal_damage"),
        CONSECRATED_COMBAT_PLUME_DAMAGE(new Profile("talisman", "consecrated_combat_plume"), "damage"),
        CONSECRATED_COMBAT_PLUME_DAMAGE_REDUCTION(new Profile("talisman", "consecrated_combat_plume"), "damage_reduction"),
        CREED_TALISMAN_LEVEL(new Profile("talisman", "creed_talisman"), "level", 999999),
        FLAME_TALISMAN_ABNORMAL_BUILDUP(new Profile("talisman", "flame_talisman"), "abnormal_buildup"),
        FLAME_TALISMAN_ABNORMAL_DAMAGE(new Profile("talisman", "flame_talisman"), "abnormal_damage"),
        FROST_TALISMAN_ABNORMAL_BUILDUP(new Profile("talisman", "frost_talisman"), "abnormal_buildup"),
        FROST_TALISMAN_ABNORMAL_DAMAGE(new Profile("talisman", "frost_talisman"), "abnormal_damage"),
        HAWK_TALISMAN_AIR_DAMAGE(new Profile("talisman", "hawk_talisman"), "air_damage"),
        HEART_OF_BLOODLUST_AUTOMATIC_RESTORE(new Profile("talisman", "heart_of_bloodlust"), "automatic_restore"),
        HEART_OF_BLOODLUST_KILL_RESTORE(new Profile("talisman", "heart_of_bloodlust"), "kill_restore"),
        HEART_OF_BLOODLUST_PERCENTAGE_RECOVERY(new Profile("talisman", "heart_of_bloodlust"), "percentage_recovery"),
        HEART_OF_BLOODLUST_ABSORPTION_UPPER_LIMIT(new Profile("talisman", "heart_of_bloodlust"), "absorption_upper_limit"),
        HUNTING_BOW_TALISMAN_RANGED_DAMAGE(new Profile("talisman", "hunting_bow_talisman"), "ranged_damage"),
        HUNTING_BOW_TALISMAN_DISTANCE(new Profile("talisman", "hunting_bow_talisman"), "distance"),
        HUNTING_BOW_TALISMAN_DISTANCE_DAMAGE_ADDITION(new Profile("talisman", "hunting_bow_talisman"), "distance_damage_addition"),
        HUNTING_BOW_TALISMAN_DISTANCE_MAX_DAMAGE_ADDITION(new Profile("talisman", "hunting_bow_talisman"), "distance_max_damage_addition"),
        MANY_WEAPONS_TALISMAN_BURDEN(new Profile("talisman", "many_weapons_talisman"), "burden"),
        MIRACULOUS_TALISMAN_LEVEL(new Profile("talisman", "miraculous_talisman"), "level", 999999),
        POISON_TALISMAN_ABNORMAL_BUILDUP(new Profile("talisman", "poison_talisman"), "abnormal_buildup"),
        POISON_TALISMAN_ABNORMAL_DAMAGE(new Profile("talisman", "poison_talisman"), "abnormal_damage"),
        SPANNING_WINGS_BUFF_LEVEL(new Profile("talisman", "spanning_wings"), "buff_level", 255),
        TAINTED_GODDESS_STATUE_ABNORMAL_BUILDUP(new Profile("talisman", "tainted_goddess_statue"), "abnormal_buildup"),
        TAINTED_GODDESS_STATUE_ABNORMAL_DAMAGE(new Profile("talisman", "tainted_goddess_statue"), "abnormal_damage"),
        WARRIOR_TALISMAN_ATTACK_DAMAGE(new Profile("talisman", "warrior_talisman"), "attack_damage");

        private final Profile profile;
        private final String key;
        private final Number defaultValue;
        private final int integerMax;

        Stat(Profile profile, String key) {
            this(profile, key, -1);
        }

        Stat(Profile profile, String key, int integerMax) {
            this.profile = profile;
            this.key = key;
            this.integerMax = integerMax;
            JsonObject fields = Defaults.FILES.computeIfAbsent(profile,
                    p -> BundledDefaults.json(p.resource()).getAsJsonObject());
            defaultValue = parse(fields.get(key));
            if (defaultValue == null) throw new IllegalStateException("Invalid default " + profile.resource() + ": " + key);
        }

        private static final class Defaults {
            static final Map<Profile, JsonObject> FILES = new LinkedHashMap<>();
        }

        private Number parse(JsonElement value) {
            if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isNumber()) return null;
            try {
                if (integerMax >= 0) {
                    int number = value.getAsBigDecimal().intValueExact();
                    return number >= 0 && number <= integerMax ? number : null;
                }
                double number = value.getAsDouble();
                if (this == HUNTING_BOW_TALISMAN_DISTANCE && number <= 0) return null;
                return Math.abs(number) <= Float.MAX_VALUE ? number : null;
            } catch (IllegalArgumentException | ArithmeticException ex) {
                return null;
            }
        }

        public double amount(boolean client) {
            return value(client).doubleValue();
        }

        public int integer(boolean client) {
            return value(client).intValue();
        }

        private Number value(boolean client) {
            return (client ? clientValues : serverValues).getOrDefault(this, defaultValue);
        }

        public AttributeModifier modifier(UUID id, AttributeModifier.Operation operation) {
            return new ConfiguredModifier(id, operation, this);
        }
    }

    public static double amount(AttributeModifier template, boolean client) {
        return template instanceof ConfiguredModifier configured
                ? configured.stat.amount(client) : template.getAmount();
    }

    private static final class ConfiguredModifier extends AttributeModifier {
        private final Stat stat;

        private ConfiguredModifier(UUID id, Operation operation, Stat stat) {
            super(id, "", stat.defaultValue.doubleValue(), operation);
            this.stat = stat;
        }
    }
}
