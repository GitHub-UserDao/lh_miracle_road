package dev.lhkongyu.lhmiracleroad.config.occupation;

import com.google.common.reflect.TypeToken;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import dev.lhkongyu.lhmiracleroad.LHMiracleRoad;
import dev.lhkongyu.lhmiracleroad.config.BundledDefaults;
import dev.lhkongyu.lhmiracleroad.config.initItem.InitItemConfig;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.loading.FMLPaths;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Type;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Stream;

public class OccupationConfig {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Gson RESET_GSON = GSON.newBuilder().serializeNulls().create();
    private static final Type OCCUPATION_LIST_TYPE = new TypeToken<List<Occupation>>(){}.getType();
    private static final Path PATH = FMLPaths.CONFIGDIR.get().resolve(LHMiracleRoad.MODID).resolve("Occupation");

    private static final Map<String, Occupation> OCCUPATION_BY_ID = new HashMap<>();
    private static JsonObject outcastTemplate;

    // level 为空时按升级后的等级判断奇偶；指定 level 时只奖励一次。
    public record LevelReward(String attribute_id, String operation, double value, String parity, Integer level) {
        public long count(int initial, int current) {
            if (level != null) return level > 0 && current >= level ? 1 : 0;
            long from = initial;
            long to = Math.max(from, current);
            long even = Math.floorDiv(to, 2) - Math.floorDiv(from, 2);
            if (parity == null || parity.isBlank()) return to - from;
            return switch (parity) {
                case "odd" -> to - from - even;
                case "even" -> even;
                default -> 0;
            };
        }
    }

    // Older files stored milestones alongside per-level rewards. Keep explicit empty lists empty.
    public static void normalizeRewards(JsonObject job) {
        JsonArray levels = new JsonArray();
        JsonArray milestones = new JsonArray();
        JsonElement source = job.get("levelRewards");
        if (source == null || source.isJsonNull()) {
            String id = job.has("id") && job.get("id").isJsonPrimitive() ? job.get("id").getAsString() : "";
            source = defaultRewards(id, "levelRewards");
        }
        for (JsonElement entry : source.getAsJsonArray()) {
            if (entry.isJsonObject() && entry.getAsJsonObject().has("level")
                    && !entry.getAsJsonObject().get("level").isJsonNull()) milestones.add(entry);
            else levels.add(entry);
        }
        if (job.has("milestoneRewards") && !job.get("milestoneRewards").isJsonNull()) {
            for (JsonElement entry : job.getAsJsonArray("milestoneRewards")) {
                if (!entry.isJsonObject() || !entry.getAsJsonObject().has("level")
                        || entry.getAsJsonObject().get("level").isJsonNull()) {
                    throw new JsonParseException("A milestone reward requires a level");
                }
                milestones.add(entry);
            }
        }
        job.add("levelRewards", levels);
        job.add("milestoneRewards", milestones);
    }

    public static JsonArray defaultRewards(String id, String key) {
        // Old custom occupations without a reward list inherit a copy of the outcast template.
        String file = "Occupation/outcast.json";
        if (id.matches("[a-zA-Z0-9_-][a-zA-Z0-9_.-]*") && !"outcast".equals(id)) {
            String candidate = "Occupation/" + id + ".json";
            if (BundledDefaults.exists(candidate)) file = candidate;
        }
        JsonObject template = BundledDefaults.json(file).getAsJsonObject();
        return template.has(key) && template.get(key).isJsonArray() ? template.getAsJsonArray(key) : new JsonArray();
    }

    public static void load() {
        try {
            Files.createDirectories(PATH);

            List<Path> files = findJsonFiles(PATH);
            if (files.isEmpty()) {
                for (Occupation occupation : createDefaults()) {
                    if (occupation == null || occupation.id == null || occupation.id.isBlank()) {
                        continue;
                    }
                    writeFile(PATH.resolve(occupation.id + ".json"), occupation);
                }
            }

            reloadFromEditor();
        } catch (Exception e) {
            LHMiracleRoad.LOGGER.error("Failed load occupation config", e);
        }
    }

    public static void reloadFromEditor() throws IOException {
        var loaded = new HashMap<String, Occupation>();
        JsonObject template = null;
        for (Path file : findJsonFiles(PATH)) {
            for (Occupation occupation : readFile(file)) {
                if (occupation == null || occupation.id == null || occupation.id.isBlank()) continue;
                if ("outcast".equals(occupation.id)) template = GSON.toJsonTree(occupation).getAsJsonObject();
                filterUnavailableRewards(occupation);
                loaded.put(occupation.id, occupation);
            }
        }
        OCCUPATION_BY_ID.clear();
        OCCUPATION_BY_ID.putAll(loaded);
        outcastTemplate = template;
    }

    private static void filterUnavailableRewards(Occupation occupation) {
        if (occupation.occupationAttributes == null) return;

        ModList mods = ModList.get();
        occupation.occupationAttributes.removeIf(attribute -> {
            if (attribute == null || attribute.pointsRewards == null) return true;
            if (attribute.pointsRewards.isEmpty()) return false;

            attribute.pointsRewards.removeIf(reward -> {
                if (reward == null) return true;
                String modId = reward.getMod_id();
                return modId != null && !modId.isBlank() && !mods.isLoaded(modId);
            });
            return attribute.pointsRewards.isEmpty();
        });
    }

    private static List<Path> findJsonFiles(Path directory) throws IOException {
        try (Stream<Path> paths = Files.walk(directory)) {
            return paths
                    .filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().endsWith(".json"))
                    .sorted(Comparator.comparing(Path::toString))
                    .toList();
        }
    }

    private static JsonElement readJson(Path file) throws IOException {
        try (Reader reader = Files.newBufferedReader(file)) {
            return GSON.fromJson(reader, JsonElement.class);
        }
    }

    private static List<Occupation> readFile(Path file) throws IOException {
        JsonElement element = readJson(file);
        if (element == null || element.isJsonNull()) return Collections.emptyList();
        if (element.isJsonArray()) {
            for (JsonElement entry : element.getAsJsonArray()) {
                if (entry.isJsonObject()) normalizeRewards(entry.getAsJsonObject());
            }
            List<Occupation> occupations = GSON.fromJson(element, OCCUPATION_LIST_TYPE);
            return occupations == null ? Collections.emptyList() : occupations;
        }
        if (element.isJsonObject()) {
            normalizeRewards(element.getAsJsonObject());
            return List.of(GSON.fromJson(element, Occupation.class));
        }
        throw new JsonParseException("Occupation config must be a json object or array: " + file);
    }

    private static void writeFile(Path file, Occupation occupation) throws IOException {
        try (Writer writer = Files.newBufferedWriter(file)) {
            GSON.toJson(occupation, writer);
        }
    }

    public static Occupation createFromOutcast(String id) throws IOException {
        if (id == null || !id.matches("[a-zA-Z0-9_-][a-zA-Z0-9_.-]*")) {
            throw new IllegalArgumentException("Invalid occupation ID");
        }
        Path target = PATH.resolve(id + ".json");
        if (OCCUPATION_BY_ID.containsKey(id) || Files.exists(target)) {
            throw new FileAlreadyExistsException(target.toString());
        }
        JsonObject template = outcastTemplate == null
                ? GSON.toJsonTree(defaultOutcast()).getAsJsonObject() : outcastTemplate.deepCopy();
        template.addProperty("id", id);
        template.addProperty("name", id);
        Occupation created = GSON.fromJson(template, Occupation.class);
        filterUnavailableRewards(created);

        Files.createDirectories(PATH);
        Path temp = Files.createTempFile(PATH, "occupation-", ".tmp");
        try {
            Files.writeString(temp, GSON.toJson(template));
            Files.move(temp, target);
            try {
                InitItemConfig.copyOutcastItemsIfAbsent(id);
            } catch (IOException e) {
                Files.delete(target);
                throw e;
            }
        } finally {
            Files.deleteIfExists(temp);
        }
        OCCUPATION_BY_ID.put(id, created);
        return created;
    }

    public static List<Occupation> resetDefaults() throws IOException {
        Map<String, JsonObject> templates = new LinkedHashMap<>();
        for (Occupation occupation : createDefaults()) {
            templates.put(occupation.id, GSON.toJsonTree(occupation).getAsJsonObject());
        }
        List<Occupation> defaults = templates.values().stream().map(template -> {
            Occupation occupation = GSON.fromJson(template, Occupation.class);
            filterUnavailableRewards(occupation);
            return occupation;
        }).toList();

        resetDefaultFiles(PATH, templates);
        defaults.forEach(occupation -> OCCUPATION_BY_ID.put(occupation.id, occupation));
        outcastTemplate = templates.get("outcast");
        return defaults;
    }

    private static void resetDefaultFiles(Path directory, Map<String, JsonObject> templates) throws IOException {
        Files.createDirectories(directory);
        Map<Path, JsonElement> updates = new LinkedHashMap<>();
        Set<String> foundIds = new HashSet<>();

        // Inspect all files before writing, including legacy arrays that mix default and custom occupations.
        for (Path file : findJsonFiles(directory)) {
            JsonElement original;
            try {
                original = readJson(file);
            } catch (JsonParseException ex) {
                throw new IOException("Invalid occupation config: " + file, ex);
            }
            if (original == null || original.isJsonNull()) continue;
            JsonElement updated;
            if (original.isJsonObject()) {
                updated = resetEntry(original, templates, foundIds);
            } else if (original.isJsonArray()) {
                JsonArray occupations = new JsonArray();
                for (JsonElement entry : original.getAsJsonArray()) {
                    occupations.add(resetEntry(entry, templates, foundIds));
                }
                updated = occupations;
            } else {
                throw new IOException("Occupation config must be a JSON object or array: " + file);
            }
            if (!updated.equals(original)) {
                if (Files.isSymbolicLink(file)) throw new IOException("Cannot replace linked occupation config: " + file);
                updates.put(file, updated);
            }
        }

        for (var update : updates.entrySet()) {
            writeResetFile(update.getKey(), update.getValue(), true);
        }
        for (var entry : templates.entrySet()) {
            String id = entry.getKey();
            if (foundIds.contains(id)) continue;
            Path file = directory.resolve(id + ".json");
            for (int suffix = 1; Files.exists(file, LinkOption.NOFOLLOW_LINKS); suffix++) {
                file = directory.resolve(id + "-default-" + suffix + ".json");
            }
            writeResetFile(file, entry.getValue(), false);
        }
    }

    private static JsonElement resetEntry(JsonElement entry, Map<String, JsonObject> templates, Set<String> foundIds) {
        if (!entry.isJsonObject()) return entry;
        JsonElement id = entry.getAsJsonObject().get("id");
        if (id == null || !id.isJsonPrimitive() || !id.getAsJsonPrimitive().isString()) return entry;
        String name = id.getAsString();
        JsonObject template = templates.get(name);
        if (template == null) return entry;
        foundIds.add(name);
        return template;
    }

    private static void writeResetFile(Path file, JsonElement data, boolean replace) throws IOException {
        Path temp = Files.createTempFile(file.getParent(), "occupation-", ".tmp");
        try {
            Files.writeString(temp, RESET_GSON.toJson(data) + "\n");
            if (replace) {
                try {
                    Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
                } catch (AtomicMoveNotSupportedException ex) {
                    Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
                }
            } else {
                Files.move(temp, file);
            }
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    private static List<Occupation> createDefaults() throws IOException {
        List<Occupation> templates = new ArrayList<>();
        for (Path file : findJsonFiles(BundledDefaults.directory("Occupation"))) {
            for (Occupation job : readFile(file)) {
                if (job == null || job.id == null || !job.id.matches("[a-zA-Z0-9_-][a-zA-Z0-9_.-]*")) {
                    throw new IOException("Invalid occupation ID in " + file);
                }
                templates.add(job);
            }
        }
        if (templates.isEmpty()) throw new IOException("Missing default occupations");
        return templates;
    }

    private static Occupation defaultOutcast() throws IOException {
        return createDefaults().stream().filter(job -> "outcast".equals(job.id)).findFirst()
                .orElseThrow(() -> new IOException("Missing default outcast occupation"));
    }

    public static Occupation getOccupation(String id) {
        return OCCUPATION_BY_ID.get(id);
    }

    public static List<String> getAttributeTypeIds() {
        return OCCUPATION_BY_ID.values().stream()
                .map(Occupation::getOccupationAttributes)
                .filter(Objects::nonNull)
                .flatMap(List::stream)
                .map(OccupationAttribute::getType_id)
                .filter(id -> id != null && !id.isBlank())
                .distinct()
                .sorted()
                .toList();
    }

    public static List<Occupation> getOccupations() {
        return OCCUPATION_BY_ID.values().stream()
                .sorted(Comparator.comparing(Occupation::getId))
                .toList();
    }
}
