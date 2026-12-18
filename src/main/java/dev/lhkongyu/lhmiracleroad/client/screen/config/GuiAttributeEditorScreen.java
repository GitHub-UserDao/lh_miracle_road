package dev.lhkongyu.lhmiracleroad.client.screen.config;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import dev.lhkongyu.lhmiracleroad.client.screen.occupation.OccupationText;
import dev.lhkongyu.lhmiracleroad.config.ShowGuiAttributeConfig;
import dev.lhkongyu.lhmiracleroad.config.ShowGuiAttributeConfig.ValueType;
import dev.lhkongyu.lhmiracleroad.config.editor.ConfigEditorPackets;
import dev.lhkongyu.lhmiracleroad.config.editor.ConfigSection;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

import static dev.lhkongyu.lhmiracleroad.client.screen.config.ConfigEditorPickerScreen.words;

final class GuiAttributeEditorScreen extends Screen {
    private static final ConfigSection SECTION = ConfigSection.SHOW_GUI_ATTRIBUTE;
    private static final int LIST_TOP = 51;
    private static final int ROW_HEIGHT = 22;
    private static final List<ConfigEditorPickerScreen.Choice> DISPLAY_TYPES = Arrays.stream(ValueType.values())
            .map(ValueType::configName)
            .map(name -> new ConfigEditorPickerScreen.Choice(name, Component.literal(name)))
            .toList();

    private final Screen parent;
    private final ConfigEditorDraft draft = new ConfigEditorDraft();
    private final List<Button> rowButtons = new ArrayList<>();
    private final List<Row> matchingRows = new ArrayList<>();
    private Operation pending = Operation.NONE;
    private Component message = Component.empty();
    private boolean error;
    private String query = "";
    private int offset;
    private boolean draggingScrollbar;
    private double dragGrab;
    private int left;
    private int right;
    private int listBottom;
    private EditBox search;
    private Button add;
    private Button save;
    private Button defaults;
    private Button back;

    GuiAttributeEditorScreen(Screen parent) {
        super(words("GUI attributes", "界面属性"));
        this.parent = parent;
    }

    boolean hasDraft() {
        return draft.dirty();
    }

    boolean isBusy() {
        return pending != Operation.NONE;
    }

    boolean isSaving() {
        return pending == Operation.SAVE || pending == Operation.DEFAULTS;
    }

    void loadIfNeeded() {
        if (draft.document == null && !isBusy()) reload();
    }

    void reload() {
        pending = Operation.LOAD;
        ConfigEditorPackets.request(SECTION);
    }

    void receiveSnapshot(String revision, String json, String status) {
        Operation operation = pending;
        pending = Operation.NONE;
        error = !status.isBlank();
        message = error ? Component.literal(status) : Component.empty();
        if (!json.isBlank()) {
            try {
                JsonObject snapshot = JsonParser.parseString(json).getAsJsonObject();
                if (!(snapshot.get(ShowGuiAttributeConfig.KEY) instanceof JsonArray)) {
                    throw new JsonParseException("Missing GUI attributes");
                }
                draft.receive(revision, snapshot, !error);
                if (!error && operation == Operation.DEFAULTS) message = words("Defaults restored.", "已恢复默认配置。");
                if (!error && operation == Operation.SAVE) message = words("Saved.", "已保存。");
            } catch (IllegalStateException | JsonParseException exception) {
                error = true;
                message = words("Could not read the GUI attribute configuration.", "无法读取界面属性配置。");
            }
        }
        if (minecraft != null && minecraft.screen == this) refreshRows();
    }

    @Override
    protected void init() {
        int panelWidth = Math.min(width - 16, 620);
        left = (width - panelWidth) / 2;
        right = left + panelWidth;
        int footerY = height - 25;
        listBottom = footerY - 4;
        draggingScrollbar = false;
        rowButtons.clear();

        int y = 30;
        Component searchLabel = words("Search", "搜索");
        search = addRenderableWidget(new EditBox(font, left + 9, y, panelWidth - 145, 18, searchLabel));
        search.setMaxLength(256);
        search.setValue(query);
        search.setHint(words("Attribute name or ID", "属性名称或 ID"));
        search.setResponder(text -> {
            query = text;
            offset = 0;
            refreshRows();
        });
        add = button(words("Add", "新增"), words("Choose a game attribute to add", "选择要新增的游戏属性"),
                right - 129, y, 58, 18, () -> pickAttribute(null));
        save = button(words("Save", "保存"), words("Save GUI attributes", "保存界面属性"),
                right - 67, y, 58, 18, this::confirmSave);

        defaults = button(words("Defaults", "恢复默认"), words("Reset only GUI attributes", "仅恢复界面属性默认值"),
                right - 91, footerY, 82, 19, this::confirmDefaults);
        back = button(words("Back", "返回"), words("Back to the occupation editor", "返回职业编辑页"),
                left + 9, footerY, 62, 19, this::onClose);
        refreshRows();
        setInitialFocus(search);
    }

    private void refreshRows() {
        JsonArray entries = entries();
        matchingRows.clear();
        if (entries != null) {
            String[] filter = ConfigEditorScreen.searchTerms(query);
            for (int index = 0; index < entries.size(); index++) {
                JsonObject entry = entries.get(index) instanceof JsonObject object ? object : null;
                String configuredId = text(entry, "attribute").trim();
                String id = registeredId(configuredId);
                Component name = entry == null ? words("Invalid entry", "无效条目") : attributeName(id);
                String type = text(entry, "show_value_type").trim();
                String terms = name.getString() + " " + id + " " + configuredId + " " + type;
                if (ConfigEditorScreen.matches(filter, terms)) matchingRows.add(new Row(index, entry, id, name, type));
            }
        }
        showRows();
        boolean loaded = entries != null;
        search.setEditable(loaded);
        add.active = loaded && !isBusy();
        defaults.active = loaded && !isBusy() && !draft.conflicted();
        save.active = loaded && !isBusy() && hasDraft() && !draft.conflicted();
        back.active = !isSaving();
    }

    private int visibleRowCount() {
        return Math.max(0, (listBottom - LIST_TOP) / ROW_HEIGHT);
    }

    private int maxOffset() {
        int visible = visibleRowCount();
        return visible == 0 ? 0 : Math.max(0, matchingRows.size() - visible);
    }

    private void showRows() {
        if (rowButtons.contains(getFocused())) setFocused(null);
        rowButtons.forEach(this::removeWidget);
        rowButtons.clear();
        offset = Math.max(0, Math.min(offset, maxOffset()));

        JsonArray entries = entries();
        int end = Math.min(matchingRows.size(), offset + visibleRowCount());
        for (int index = offset; index < end; index++) {
            int y = LIST_TOP + (index - offset) * ROW_HEIGHT;
            addRow(entries, matchingRows.get(index), y);
        }
    }

    private void scrollTo(int target) {
        int clamped = Math.max(0, Math.min(target, maxOffset()));
        if (clamped != offset) {
            offset = clamped;
            showRows();
        }
    }

    private void addRow(JsonArray entries, Row row, int y) {
        int x = left + 9;
        int rowWidth = right - left - 29;
        int typeWidth = Math.min(148, rowWidth / 3);
        int editWidth = rowWidth - typeWidth - 28;
        int h = ROW_HEIGHT - 2;

        Component attribute = row.id().isEmpty() && row.entry() != null ? words("Choose attribute", "选择属性") : row.name();
        if (!row.id().isEmpty() && !row.id().equals(attribute.getString())) {
            attribute = attribute.copy().append(" · ").append(row.id());
        }
        Button choose = button(attribute, attribute, x, y, editWidth, h, () -> pickAttribute(row.entry()));
        choose.active = !isBusy() && row.entry() != null;
        rowButtons.add(choose);

        if (row.entry() != null) {
            Component label = words("Display type", "显示类型");
            Component type = row.type().isEmpty() ? label : Component.literal(row.type());
            Button changeType = button(type, label.copy().append("\n").append(type),
                    x + editWidth + 4, y, typeWidth, h,
                    () -> choose(label, DISPLAY_TYPES, value -> row.entry().addProperty("show_value_type", value)));
            changeType.active = !isBusy();
            rowButtons.add(changeType);
        }
        Button remove = button(Component.literal("×"), words("Remove this entry", "删除此条"),
                x + rowWidth - 20, y, 20, h, () -> {
                    entries.remove(row.index());
                    refreshRows();
                });
        remove.active = !isBusy();
        rowButtons.add(remove);
    }

    private void pickAttribute(JsonObject entry) {
        JsonArray entries = entries();
        Set<String> used = new HashSet<>();
        for (JsonElement value : entries) {
            if (value instanceof JsonObject row && row != entry) used.add(registeredId(text(row, "attribute").trim()));
        }
        List<ConfigEditorPickerScreen.Choice> choices = ForgeRegistries.ATTRIBUTES.getKeys().stream()
                .sorted().map(ResourceLocation::toString)
                .filter(id -> !used.contains(id))
                .map(id -> new ConfigEditorPickerScreen.Choice(id, attributeName(id)))
                .toList();
        choose(words("Choose a game attribute", "选择游戏属性"), choices, id -> {
            if (entry != null) {
                entry.addProperty("attribute", id);
            } else {
                JsonObject added = new JsonObject();
                added.addProperty("attribute", id);
                added.addProperty("show_value_type", ValueType.BASE.configName());
                entries.add(added);
                query = "";
                offset = entries.size() - 1;
            }
        });
    }

    private void choose(Component title, List<ConfigEditorPickerScreen.Choice> choices, Consumer<String> accept) {
        minecraft.setScreen(new ConfigEditorPickerScreen(this, title, choices, false, accept));
    }

    private void confirmDefaults() {
        minecraft.setScreen(new ConfirmScreen(confirmed -> {
            if (confirmed) pending = Operation.DEFAULTS;
            minecraft.setScreen(this);
            if (confirmed) ConfigEditorPackets.resetDefaults(SECTION, draft.revision);
        }, words("Restore GUI attribute defaults?", "恢复默认界面属性？"),
                words("Replace the display list and discard this draft? Occupation bonuses stay unchanged.",
                        "确定重置属性显示列表并丢弃此页草稿？职业奖励不受影响。")));
    }

    private void confirmSave() {
        minecraft.setScreen(new ConfirmScreen(confirmed -> {
            if (confirmed) pending = Operation.SAVE;
            minecraft.setScreen(this);
            if (confirmed) ConfigEditorPackets.save(SECTION, draft.revision, draft.document.deepCopy());
        }, words("Save GUI attributes?", "保存界面属性？"),
                words("The display list applies to all occupations.", "该显示列表对所有职业生效。")));
    }

    private JsonArray entries() {
        return draft.document == null ? null : draft.document.getAsJsonArray(ShowGuiAttributeConfig.KEY);
    }

    private static String text(JsonObject object, String key) {
        JsonElement value = object == null ? null : object.get(key);
        return value != null && value.isJsonPrimitive() ? value.getAsString() : "";
    }

    private static String registeredId(String configuredId) {
        if (configuredId.isEmpty()) return configuredId;
        var attribute = ShowGuiAttributeConfig.resolveAttribute(configuredId);
        ResourceLocation id = attribute == null ? null : ForgeRegistries.ATTRIBUTES.getKey(attribute);
        return id == null ? configuredId : id.toString();
    }

    private static Component attributeName(String id) {
        return OccupationText.rewardName(ResourceLocation.tryParse(id), words("Unknown attribute", "未知属性"));
    }

    private Component status() {
        if (isBusy()) return words("Waiting for the server…", "等待服务器响应…");
        if (draft.conflicted()) return words("Return to the occupation page and use Reload.", "请返回职业页并点击底部「读取」。");
        if (error) return message;
        return hasDraft() ? words("Unsaved", "未保存") : message;
    }

    private Button button(Component title, Component tooltip, int x, int y, int w, int h, Runnable action) {
        return addRenderableWidget(Button.builder(fit(title, w - 6), button -> action.run())
                .bounds(x, y, w, h).tooltip(Tooltip.create(tooltip)).build());
    }

    private Component fit(Component text, int limit) {
        if (font.width(text) <= limit) return text;
        if (limit < font.width("…")) return Component.empty();
        return Component.literal(font.plainSubstrByWidth(text.getString(), limit - font.width("…")) + "…");
    }

    @Override
    public void tick() {
        search.tick();
    }

    private boolean inList(double mouseX, double mouseY) {
        return mouseX >= left + 8 && mouseX < right - 8 && mouseY >= LIST_TOP && mouseY < listBottom;
    }

    private int scrollbarThumbHeight() {
        return Math.max(12, (listBottom - LIST_TOP) * visibleRowCount() / matchingRows.size());
    }

    private int scrollbarThumbTop(int thumbHeight) {
        return LIST_TOP + (int) Math.round((listBottom - LIST_TOP - thumbHeight) * (double) offset / maxOffset());
    }

    private void dragScrollbar(double mouseY) {
        int travel = Math.max(1, listBottom - LIST_TOP - scrollbarThumbHeight());
        scrollTo((int) Math.round((mouseY - LIST_TOP - dragGrab) * maxOffset() / travel));
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (delta != 0 && inList(mouseX, mouseY)) {
            scrollTo(offset + (delta > 0 ? -1 : 1));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && maxOffset() > 0 && inList(mouseX, mouseY) && mouseX >= right - 17) {
            int thumbHeight = scrollbarThumbHeight();
            int thumbTop = scrollbarThumbTop(thumbHeight);
            dragGrab = mouseY >= thumbTop && mouseY < thumbTop + thumbHeight ? mouseY - thumbTop : thumbHeight / 2.0;
            draggingScrollbar = true;
            dragScrollbar(mouseY);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (button == 0 && draggingScrollbar && maxOffset() > 0) {
            dragScrollbar(mouseY);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0 && draggingScrollbar) {
            draggingScrollbar = false;
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public void onClose() {
        if (!isSaving()) minecraft.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        ConfigEditorScreen.panel(graphics, left, right, 7, height - 3);
        graphics.drawString(font, title, left + 9, 15, ConfigEditorScreen.GOLD, false);
        Component status = status();
        int statusX = left + 22 + font.width(title);
        int statusWidth = right - statusX - 9;
        int statusColor = error || draft.conflicted() ? 0xFAC476 : ConfigEditorScreen.MUTED;
        graphics.drawString(font, fit(status, statusWidth), statusX, 15, statusColor, false);

        if (matchingRows.isEmpty() && entries() != null) {
            Component empty = entries().isEmpty() ? words("No GUI attributes", "暂无界面属性")
                    : words("No matching attributes", "没有匹配的属性");
            graphics.drawString(font, empty, left + 9, LIST_TOP + 6, ConfigEditorScreen.MUTED, false);
        }

        if (maxOffset() > 0) {
            int thumbHeight = scrollbarThumbHeight();
            int thumbTop = scrollbarThumbTop(thumbHeight);
            graphics.fill(right - 17, LIST_TOP, right - 9, listBottom, 0xFF101114);
            graphics.fill(right - 16, thumbTop, right - 10, thumbTop + thumbHeight, 0xFFC4A46E);
        }
        super.render(graphics, mouseX, mouseY, partialTick);
        if (font.width(status) > statusWidth && mouseX >= statusX && mouseX < right - 8
                && mouseY >= 11 && mouseY < 26) {
            var lines = font.split(status, Math.min(420, width - 32));
            graphics.renderTooltip(font, lines, mouseX, mouseY);
        }
    }

    private enum Operation { NONE, LOAD, SAVE, DEFAULTS }

    private record Row(int index, JsonObject entry, String id, Component name, String type) {}
}
