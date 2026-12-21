package dev.lhkongyu.lhmiracleroad.client.screen.occupation;

import dev.lhkongyu.lhmiracleroad.LHMiracleRoad;
import dev.lhkongyu.lhmiracleroad.attributes.LHMiracleRoadAttributes;
import dev.lhkongyu.lhmiracleroad.capability.PlayerOccupationAttribute;
import dev.lhkongyu.lhmiracleroad.capability.PlayerOccupationAttributeProvider;
import dev.lhkongyu.lhmiracleroad.config.occupation.Occupation;
import dev.lhkongyu.lhmiracleroad.config.occupation.OccupationAttribute;
import dev.lhkongyu.lhmiracleroad.config.occupation.PointsReward;
import dev.lhkongyu.lhmiracleroad.data.ClientData;
import dev.lhkongyu.lhmiracleroad.packet.PlayerAttributePointsMessage;
import dev.lhkongyu.lhmiracleroad.packet.PlayerAttributeValuesRequest;
import dev.lhkongyu.lhmiracleroad.packet.PlayerAttributeValuesSnapshot.AttributeValue;
import dev.lhkongyu.lhmiracleroad.packet.PlayerChannel;
import dev.lhkongyu.lhmiracleroad.registry.SoundRegistry;
import dev.lhkongyu.lhmiracleroad.tool.ItemPunishmentTool;
import dev.lhkongyu.lhmiracleroad.tool.LHMiracleRoadTool;
import dev.lhkongyu.lhmiracleroad.tool.PlayerAttributeTool;
import dev.lhkongyu.lhmiracleroad.tool.ResourceLocationTool;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.NotNull;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.TreeMap;
import java.util.Map;
import java.util.HashMap;
import dev.lhkongyu.lhmiracleroad.packet.PlayerAttributeValuesSnapshot.ModifierValue;
import java.util.LinkedHashMap;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import dev.lhkongyu.lhmiracleroad.packet.UpgradeResultMessage;
import dev.lhkongyu.lhmiracleroad.tool.particle.ParticleTool;
import java.util.List;

public class UpgradeInterfaceScreen extends OccupationTextureScreen {

    private static final int MAX_DISPLAY_VALUE = 999_999_999;

    private static final int ATTRIBUTES_PER_PAGE = 9;

    private static final int VALUE_PANEL_RIGHT_X = 133;

    private static final int VALUE_PAGE_BUTTON_Y = 110;

    private static final int VALUE_TEXT_COLOR = 0x000000;

    private static final int VALUE_COLUMN_GAP = 4;

    private static final float VALUE_LIST_SCALE = 0.85F;

    private static final ResourceLocation BACKGROUND =
            new ResourceLocation(LHMiracleRoad.MODID, "textures/gui/new/occupation_background.png");

    private static final ResourceLocation ONE_UPGRADE =
            new ResourceLocation(LHMiracleRoad.MODID, "textures/gui/new/one_upgrade.png");

    private static final ResourceLocation TEN_UPGRADE =
            new ResourceLocation(LHMiracleRoad.MODID, "textures/gui/new/ten_upgrade.png");

    private static final int UPGRADE_FRAME_SIZE = 16;

    private static final int UPGRADE_ICON_SIZE = UPGRADE_FRAME_SIZE / 2;

    private static final int UPGRADE_ICON_GAP = 2;

    private final List<UpgradeRow> rows = new ArrayList<>();

    private Occupation buttonOccupation;
    private final Map<String, Integer> pending = new LinkedHashMap<>();
    private int total;
    private UUID request;
    private OccupationImageButton settle;
    private PlayerAttributeTool.UpgradePayment payment;
    private QuoteKey lastQuote;
    private boolean canPayOne;
    private boolean canPayTen;

    private record QuoteKey(int level, int max, int points, long souls, String formula, int total) {}

    private List<AttributeValue> valueAttributes = List.of();
    private List<AttributeValue> displayOrder = List.of();
    private int pageBeforePreview;

    private final Map<ResourceLocation, String> projectedValues = new HashMap<>();

    private boolean attributeValuesRequested;

    private int valuePage;

    private Component hoveredText;

    private OccupationImageButton previousValuePageButton;

    private OccupationImageButton nextValuePageButton;

    public UpgradeInterfaceScreen() {
        super(BACKGROUND, List.of(), List.of(
                titleImage(75, 21),
                ocTitleFrameImage(75, 56)
        ), Component.translatable("lhmiracleroad.gui.titles.attribute"),
                Component.translatable("lhmiracleroad.gui.titles.upgrade"));
    }

    @Override
    protected void init() {
        super.init();
        previousValuePageButton = addImageButton(pageLeftButton(78, VALUE_PAGE_BUTTON_Y));
        nextValuePageButton = addImageButton(pageRightButton(124, VALUE_PAGE_BUTTON_Y));
        setValuePage(valuePage);
        if (!attributeValuesRequested && minecraft != null && minecraft.getConnection() != null) {
            attributeValuesRequested = true;
            PlayerChannel.sendToServer(new PlayerAttributeValuesRequest());
        }
        rows.clear();
        if (buttonOccupation != displayedOccupation()) {
            pending.clear();
            projectedValues.clear();
            displayOrder = valueAttributes;
            total = 0;
        }
        buttonOccupation = displayedOccupation();
        settle = addUpgradeConfirmButton(button -> submit());
        settle.active = false;
        if (buttonOccupation == null || buttonOccupation.getOccupationAttributes() == null) return;

        int tenX = ATTRIBUTE_RIGHT_X - UPGRADE_ICON_SIZE;
        int oneX = tenX - UPGRADE_ICON_GAP - UPGRADE_ICON_SIZE;
        for (OccupationAttribute attribute : buttonOccupation.getOccupationAttributes()) {
            if (attribute == null || attribute.getType_id() == null || attribute.getType_id().isBlank()) continue;

            int y = attributeRowY(rows.size());
            rows.add(new UpgradeRow(attribute, addUpgradeButton(attribute, ONE_UPGRADE, oneX, y, 1),
                    addUpgradeButton(attribute, TEN_UPGRADE, tenX, y, 10)));
        }
        onAttributeScroll();
        updateUpgradeButtons();
    }

    @Override
    public void tick() {
        if (displayedOccupation() != buttonOccupation) {
            rebuildWidgets();
        } else {
            updateUpgradeButtons();
        }
    }

    @Override
    protected int visibleRows() {
        return 8;
    }

    @Override
    protected int attributeCount() {
        return rows.size();
    }

    @Override
    protected void onAttributeScroll() {
        for (int i = 0; i < rows.size(); i++) {
            UpgradeRow row = rows.get(i);
            row.one().visible = row.ten().visible = rowVisible(i);
            int y = attributeRowY(i) - (row.one().getHeight() - font.lineHeight) / 2;
            row.one().setY(y);
            row.ten().setY(y);
            if (!rowVisible(i) && (getFocused() == row.one() || getFocused() == row.ten())) setFocused(null);
        }
    }

    private void updateUpgradeButtons() {
        var data = playerOccupationAttribute();
        if (data == null || settle == null) return;
        total = pending.values().stream().mapToInt(Integer::intValue).sum();
        String formula = data.getEmpiricalCalculationFormula();
        var key = new QuoteKey(data.getOccupationLevel(), data.getMaxLevel(), data.getPoints(),
                data.getOccupationExperience(), formula, total);
        if (!key.equals(lastQuote)) {
            payment = PlayerAttributeTool.quoteUpgrade(data, total, formula);
            canPayOne = PlayerAttributeTool.canPayForUpgrade(data, total + 1);
            canPayTen = PlayerAttributeTool.canPayForUpgrade(data, total + 10);
            lastQuote = key;
            rebuildValuePreview();
        }
        settle.active = request == null && total > 0 && payment != null;
        for (UpgradeRow row : rows) {
            var type = row.attribute();
            String id = type.getType_id();
            Integer level = data.getOccupationAttributeLevel().get(id);
            int added = pending.getOrDefault(id, 0);
            if (added > 0 && (level == null || !PlayerAttributeTool.isWithinAttributeLimit(data, level, type.getMax_lv(), added))) {
                settle.active = false;
            }
            row.one().active = request == null && canPayOne && level != null
                    && PlayerAttributeTool.isWithinAttributeLimit(data, level, type.getMax_lv(), added + 1);
            row.ten().active = request == null && canPayTen && level != null
                    && PlayerAttributeTool.isWithinAttributeLimit(data, level, type.getMax_lv(), added + 10);
        }
    }

    private void preview(String id, int delta) {
        if (request != null) return;
        int current = pending.getOrDefault(id, 0);
        if (current == 0 && delta < 0) return;
        if (pending.isEmpty()) pageBeforePreview = valuePage;
        int next = current + delta;
        if (next <= 0) pending.remove(id);
        else pending.put(id, next);
        updateUpgradeButtons();
        setValuePage(pending.isEmpty() ? pageBeforePreview : 0);
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (button == 1 && request == null) {
            for (UpgradeRow row : rows) {
                if (!row.one().visible) continue;
                for (var icon : List.of(row.one(), row.ten())) {
                    // 即使已经达到上限，加点按钮变灰后也允许右键撤回。
                    if (x >= icon.getX() && x < icon.getX() + icon.getWidth()
                            && y >= icon.getY() && y < icon.getY() + icon.getHeight()) {
                        preview(row.attribute().getType_id(), icon == row.one() ? -1 : -10);
                        return true;
                    }
                }
            }
        }
        return super.mouseClicked(x, y, button);
    }

    private void submit() {
        var data = playerOccupationAttribute();
        updateUpgradeButtons();
        if (data == null || !settle.active || displayedOccupation() != buttonOccupation) return;
        request = UUID.randomUUID();
        updateUpgradeButtons();
        PlayerChannel.sendToServer(new PlayerAttributePointsMessage(request, data.getOccupationId(),
                data.getOccupationLevel(), new LinkedHashMap<>(pending)));
    }

    public static void receiveResult(UpgradeResultMessage result) {
        var mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        var player = mc.level.getPlayerByUUID(result.playerId());
        if (result.success() && player != null) ParticleTool.spawnUpgradeAwakening(player);
        if (!mc.player.getUUID().equals(result.playerId())) return;
        if (result.success()) mc.player.playSound(SoundRegistry.PLAYER_UPGRADE.get(), 0.85F, 1F);
        if (mc.screen instanceof UpgradeInterfaceScreen screen && result.request().equals(screen.request)) {
            if (result.success()) screen.onClose();
            else {
                screen.request = null;
                screen.pending.clear();
                screen.updateUpgradeButtons();
                mc.player.displayClientMessage(Component.translatable("lhmiracleroad.upgrade.rejected"), false);
            }
        }
    }

    @Override
    protected Occupation displayedOccupation() {
        return occupationFor(playerOccupationAttribute());
    }

    @Override
    protected Component occupationLevelText() {
        PlayerOccupationAttribute playerAttributes = playerOccupationAttribute();
        if (playerAttributes == null || playerAttributes.getOccupationId() == null) {
            return Component.literal("LV:");
        }

        int level = playerAttributes.getOccupationLevel();
        int bonus = playerAttributes.getCurioAttributeLevel().values().stream().mapToInt(Integer::intValue).sum();
        return Component.literal("LV:" + (level + bonus + total));
    }

    @Override
    public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        hoveredText = null;
        super.render(graphics, mouseX, mouseY, partialTick);
        for (UpgradeRow row : rows) {
            if (!row.one().visible) continue;
            int count = row.one().isHovered() ? 1 : row.ten().isHovered() ? 10 : 0;
            if (count == 0) continue;
            var lines = new ArrayList<>(upgradeTooltip(row.attribute(), count));
            lines.add(Component.translatable("lhmiracleroad.upgrade.controls").withStyle(ChatFormatting.GRAY));
            if (!lines.isEmpty()) graphics.renderComponentTooltip(font, lines, mouseX, mouseY);
            return;
        }
        if (settle.isHovered() && playerOccupationAttribute() != null) {
            var data = playerOccupationAttribute();
            Component hint = payment == null || (total > 0 && !settle.active && request == null)
                    ? Component.translatable("lhmiracleroad.upgrade.rejected")
                    : total == 0 ? Component.translatable("lhmiracleroad.upgrade.controls")
                    : Component.translatable("lhmiracleroad.upgrade.cost", total, data.getPoints() - payment.remainingPoints(),
                            data.getOccupationExperience() - payment.remainingSouls());
            graphics.renderTooltip(font, hint, mouseX, mouseY);
        } else if (hoveredText != null) {
            graphics.renderTooltip(font, hoveredText, mouseX, mouseY);
        }
    }

    @Override
    protected void renderAdditionalContent(GuiGraphics graphics, int mouseX, int mouseY) {
        drawAttributeValues(graphics, mouseX, mouseY);
        drawBurden(graphics, mouseX, mouseY);
        PlayerOccupationAttribute playerAttributes = playerOccupationAttribute();
        if (playerAttributes == null) return;

        for (int i = 0; i < rows.size(); i++) {
            if (!rowVisible(i)) continue;
            OccupationAttribute attribute = rows.get(i).attribute();
            String typeId = attribute.getType_id();
            int level = playerAttributes.getOccupationAttributeLevel().getOrDefault(typeId, attribute.getInit_lv());
            int added = pending.getOrDefault(typeId, 0);
            level += added;
            int bonus = playerAttributes.getCurioAttributeLevelValue(typeId);
            int maxLevel = PlayerAttributeTool.attributeLevelLimit(playerAttributes, attribute.getMax_lv());
            int y = attributeRowY(i);
            Component name = attribute.displayName();
            drawAttributeNameAndLevel(graphics, name, level, maxLevel, y, mouseX, mouseY, bonus, added);
            if (isTextHovered(mouseX, mouseY, screenX(ATTRIBUTE_LEFT_X), y, font.width(name))) {
                setAttributeHover(attribute, level + bonus);
            }
        }
    }

    private List<Component> upgradeTooltip(OccupationAttribute type, int count) {
        var data = playerOccupationAttribute();
        Occupation job = occupationFor(data);
        if (job == null || minecraft.player == null) return List.of();
        Integer invested = data.getOccupationAttributeLevel().get(type.getType_id());
        if (invested == null) return List.of();
        invested += pending.getOrDefault(type.getType_id(), 0);
        int from = data.getOccupationLevel() + total;
        if ((long) from + count > data.getMaxLevel()
                || !PlayerAttributeTool.isWithinAttributeLimit(data, invested, type.getMax_lv(), count)) {
            return List.of(Component.translatable("lhmiracleroad.upgrade.limit").withStyle(ChatFormatting.RED));
        }
        int to = from + count;
        int effective = invested + data.getCurioAttributeLevelValue(type.getType_id());
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable("lhmiracleroad.upgrade.preview", type.displayName(), count, from, to)
                .withStyle(ChatFormatting.GOLD));
        if (type.getPointsRewards() != null) {
            for (PointsReward reward : type.getPointsRewards()) {
                if (reward == null) continue;
                Attribute attribute = PlayerAttributeTool.pointsRewardAttribute(reward);
                if (attribute == null) continue;
                BigDecimal delta = pointsAmount(reward, effective + count).subtract(pointsAmount(reward, effective));
                Component line = rewardLine(attribute, reward.getOperation(), delta);
                if (line != null) lines.add(line);
            }
        }

        int initial = data.getInitialOccupationLevel() == null ? data.getOccupationLevel() : data.getInitialOccupationLevel();
        var groups = new TreeMap<Integer, List<Component>>();
        for (var reward : job.allLevelRewards()) {
            if (reward == null || !Double.isFinite(reward.value())) continue;
            long times = reward.count(initial, to) - reward.count(initial, from);
            if (times <= 0) continue;
            Attribute attribute = LHMiracleRoadTool.stringConversionAttribute(reward.attribute_id());
            Component line = rewardLine(attribute, reward.operation(),
                    BigDecimal.valueOf(reward.value()).multiply(BigDecimal.valueOf(times)));
            if (line == null) continue;
            int group = reward.level() == null ? 0 : reward.level();
            groups.computeIfAbsent(group, ignored -> new ArrayList<>()).add(line);
        }
        groups.forEach((level, rewards) -> {
            lines.add((level == 0 ? Component.translatable("lhmiracleroad.upgrade.extra")
                    : Component.translatable("lhmiracleroad.upgrade.milestone", level)).withStyle(ChatFormatting.AQUA));
            lines.addAll(rewards);
        });
        if (lines.size() == 1) lines.add(Component.translatable("lhmiracleroad.upgrade.none").withStyle(ChatFormatting.GRAY));
        return lines;
    }

    private static BigDecimal pointsAmount(PointsReward reward, int level) {
        return BigDecimal.valueOf(LHMiracleRoadTool.calculateTotalIncrease(level, reward.getValue(),
                reward.getLv_promote_value(), reward.getLv_promote(), reward.getMin(), ClientData.occupationLevelBase()));
    }

    private Component rewardLine(Attribute attribute, String operation, BigDecimal amount) {
        var op = LHMiracleRoadTool.stringConversionOperation(operation);
        if (attribute == null || op == null || amount.signum() == 0 || minecraft.player.getAttribute(attribute) == null) return null;
        boolean percent = op != AttributeModifier.Operation.ADDITION;
        if (percent) amount = amount.movePointRight(2);
        String value = (amount.signum() > 0 ? " +" : " ") + amount.stripTrailingZeros().toPlainString() + (percent ? "%" : "");
        var id = ForgeRegistries.ATTRIBUTES.getKey(attribute);
        return OccupationText.rewardName(id, Component.literal(String.valueOf(id))).copy()
                .append(Component.literal(value).withStyle(amount.signum() > 0 ? ChatFormatting.GREEN : ChatFormatting.RED));
    }

    private void drawBurden(GuiGraphics graphics, int mouseX, int mouseY) {
        if (minecraft.player == null || !ItemPunishmentTool.equipmentWeightEnabled(true)) return;
        AttributeInstance heavyAttribute = minecraft.player.getAttribute(LHMiracleRoadAttributes.HEAVY);
        AttributeInstance burdenAttribute = minecraft.player.getAttribute(LHMiracleRoadAttributes.BURDEN);
        if (heavyAttribute == null || burdenAttribute == null) return;
        double heavy = heavyAttribute.getValue();
        double burden = burdenAttribute.getValue();
        Component label = Component.translatable("lhmiracleroad.gui.attribute.text.heavy", (int) heavy, (int) burden);
        float centerX = screenX(SELECT_X) + basePixels(SELECT_WIDTH) / 2.0F;
        float centerY = screenY(SELECT_Y) + basePixels(SELECT_HEIGHT) / 2.0F;
        int width = font.width(label);
        float scale = Math.min(1.0F, 2 * (centerX - screenX(12)) / Math.max(1, width));
        float left = centerX - width * scale / 2;
        float top = centerY - font.lineHeight * scale / 2;
        graphics.pose().pushPose();
        graphics.pose().translate(left, top, 0);
        graphics.pose().scale(scale, scale, 1);
        graphics.drawString(font, label, 0, 0, VALUE_TEXT_COLOR, false);
        graphics.pose().popPose();

        if (mouseX >= left && mouseX < left + width * scale && mouseY >= top && mouseY < top + font.lineHeight * scale) {
            String state = ItemPunishmentTool.loadState(heavy, burden);
            hoveredText = Component.translatable("lhmiracleroad.gui.attribute.text.details.heavy." + state);
        }
    }

    public void setAttributeValues(List<AttributeValue> values) {
        valueAttributes = List.copyOf(values);
        rebuildValuePreview();
        setValuePage(valuePage);
    }

    private void rebuildValuePreview() {
        projectedValues.clear();
        displayOrder = valueAttributes;
        var data = playerOccupationAttribute();
        if (data == null || buttonOccupation == null || pending.isEmpty() || valueAttributes.isEmpty()) return;
        Map<Attribute, Map<String, ModifierValue>> changes = new HashMap<>();
        for (UpgradeRow row : rows) {
            var type = row.attribute();
            String id = type.getType_id();
            Integer added = pending.get(id);
            if (added == null || type.getPointsRewards() == null) continue;
            int level = data.getOccupationAttributeLevel().getOrDefault(id, type.getInit_lv())
                    + added + data.getCurioAttributeLevelValue(id);
            for (var reward : type.getPointsRewards()) {
                if (reward == null) continue;
                putPreview(changes, PlayerAttributeTool.pointsRewardAttribute(reward), id,
                        reward.getOperation(), pointsAmount(reward, level).doubleValue());
            }
        }

        // 阶段奖励与每级奖励使用服务端相同的行号，不能把已经享受的奖励再加一次。
        int target = data.getOccupationLevel() + total;
        int initial = data.getInitialOccupationLevel() == null ? target : data.getInitialOccupationLevel();
        int index = 0;
        for (var reward : buttonOccupation.allLevelRewards()) {
            String key = "level:" + index++;
            if (reward == null || reward.attribute_id() == null) continue;
            putPreview(changes, LHMiracleRoadTool.stringConversionAttribute(reward.attribute_id()), key,
                    reward.operation(), reward.value() * reward.count(initial, target));
        }
        for (var value : valueAttributes) {
            Attribute attribute = ForgeRegistries.ATTRIBUTES.getValue(value.id());
            var replacements = changes.get(attribute);
            if (replacements == null) continue;
            String after = value.preview(attribute, replacements);
            if (!after.equals(value.value())) projectedValues.put(value.id(), after);
        }
        // 从原始配置顺序稳定排序，撤回后不会保留上次预览的顺序。
        if (!projectedValues.isEmpty()) {
            displayOrder = new ArrayList<>(valueAttributes);
            displayOrder.sort(java.util.Comparator.comparing(value -> !projectedValues.containsKey(value.id())));
        }
    }

    private static void putPreview(Map<Attribute, Map<String, ModifierValue>> changes, Attribute attribute,
                                   String suffix, String operation, double amount) {
        if (attribute == null || !Double.isFinite(amount)) return;
        var op = LHMiracleRoadTool.stringConversionOperation(operation);
        if (op == null) return;
        String key = ForgeRegistries.ATTRIBUTES.getKey(attribute) + "#" + suffix;
        changes.computeIfAbsent(attribute, ignored -> new LinkedHashMap<>())
                .put(key, new ModifierValue(key, op, amount));
    }

    private int valuePageCount() {
        return Math.max(1, (valueAttributes.size() + ATTRIBUTES_PER_PAGE - 1) / ATTRIBUTES_PER_PAGE);
    }

    private void setValuePage(int page) {
        valuePage = Math.max(0, Math.min(page, valuePageCount() - 1));
        previousValuePageButton.active = valuePage > 0;
        nextValuePageButton.active = valuePage + 1 < valuePageCount();
    }

    @Override
    protected void onPageLeft() {
        setValuePage(valuePage - 1);
    }

    @Override
    protected void onPageRight() {
        setValuePage(valuePage + 1);
    }

    private void drawAttributeValues(GuiGraphics graphics, int mouseX, int mouseY) {
        int start = valuePage * ATTRIBUTES_PER_PAGE;
        int end = Math.min(start + ATTRIBUTES_PER_PAGE, valueAttributes.size());
        if (start == end) return;

        int left = screenX(INITIAL_ITEM_START_X);
        int right = screenX(VALUE_PANEL_RIGHT_X);
        int top = screenY(INITIAL_ITEM_START_Y);
        int listWidth = (int) ((right - left) / VALUE_LIST_SCALE);
        int nameWidth = (listWidth - VALUE_COLUMN_GAP) / 2;
        int valueWidth = listWidth - nameWidth - VALUE_COLUMN_GAP;
        float localMouseX = (mouseX - left) / VALUE_LIST_SCALE;
        float localMouseY = (mouseY - top) / VALUE_LIST_SCALE;

        graphics.pose().pushPose();
        graphics.pose().translate(left, top, 0);
        graphics.pose().scale(VALUE_LIST_SCALE, VALUE_LIST_SCALE, 1.0F);
        for (int i = start; i < end; i++) {
            AttributeValue attribute = displayOrder.get(i);
            String name = attributeValueName(attribute.id());
            String after = projectedValues.get(attribute.id());
            if (after != null) {
                int y = (i - start) * font.lineHeight;
                Component comparison = Component.literal(attribute.value() + " → ")
                        .append(Component.literal(after).withStyle(ChatFormatting.GREEN));
                int fullWidth = font.width(comparison);
                int available = listWidth - VALUE_COLUMN_GAP - Math.min(34, font.width(name));
                float scale = Math.min(1F, available / (float) fullWidth);
                int x = listWidth - Math.round(fullWidth * scale);
                graphics.drawString(font, font.plainSubstrByWidth(name, x - VALUE_COLUMN_GAP), 0, y, VALUE_TEXT_COLOR, false);
                graphics.pose().pushPose();
                graphics.pose().translate(x, y + font.lineHeight * (1 - scale) / 2, 0);
                graphics.pose().scale(scale, scale, 1);
                graphics.drawString(font, comparison, 0, 0, VALUE_TEXT_COLOR, false);
                graphics.pose().popPose();
                if (localMouseY >= y && localMouseY < y + font.lineHeight && localMouseX >= 0 && localMouseX < listWidth) {
                    hoveredText = Component.literal(name + "  ").append(comparison);
                }
                continue;
            }
            String visibleName = font.plainSubstrByWidth(name, nameWidth);
            String value = attribute.value();
            boolean clippedValue = font.width(value) > valueWidth;
            String visibleValue = clippedValue
                    ? "..." + font.plainSubstrByWidth(value, valueWidth - font.width("..."), true) : value;
            int valueX = listWidth - font.width(visibleValue);
            int y = (i - start) * font.lineHeight;
            graphics.drawString(font, visibleName, 0, y, VALUE_TEXT_COLOR, false);
            graphics.drawString(font, visibleValue, valueX, y, VALUE_TEXT_COLOR, false);

            if (localMouseY >= y && localMouseY < y + font.lineHeight) {
                if (localMouseX >= 0 && localMouseX < font.width(visibleName)) {
                    hoveredText = Component.literal(name);
                } else if (clippedValue && localMouseX >= valueX && localMouseX < listWidth) {
                    hoveredText = Component.literal(value);
                }
            }
        }
        graphics.pose().popPose();

        if (valuePageCount() > 1) {
            String pageNumber = (valuePage + 1) + " / " + valuePageCount();
            graphics.drawString(font, pageNumber, (left + right - font.width(pageNumber)) / 2,
                    screenY(VALUE_PAGE_BUTTON_Y), VALUE_TEXT_COLOR, false);
        }
    }

    private static String attributeValueName(ResourceLocation id) {
        Attribute attribute = ForgeRegistries.ATTRIBUTES.getValue(id);
        if (attribute != null && Language.getInstance().has(attribute.getDescriptionId())) {
            return Component.translatable(attribute.getDescriptionId()).getString();
        }
        return id.toString();
    }

    private OccupationImageButton addUpgradeButton(OccupationAttribute attribute, ResourceLocation texture,
                                                   int logicalX, int rowY, int count) {
        int x = screenX(logicalX);
        int size = basePixels(UPGRADE_ICON_SIZE);
        int y = rowY - (size - font.lineHeight) / 2;
        return addRenderableWidget(new OccupationImageButton(x, y, size, size, Component.literal("+" + count),
                button -> preview(attribute.getType_id(), count),
                texture, 0, 0, 0, UPGRADE_FRAME_SIZE, UPGRADE_FRAME_SIZE, UPGRADE_FRAME_SIZE * 2,
                size / (float) UPGRADE_FRAME_SIZE, UPGRADE_FRAME_SIZE, UPGRADE_FRAME_SIZE, false));
    }

    @Override
    protected List<StatusRow> statusRows() {
        int points = 0;
        long heldSoul = 0;
        int requiredSoul = 0;

        PlayerOccupationAttribute occupationAttribute = playerOccupationAttribute();
        if (occupationAttribute != null) {
            points = payment == null ? occupationAttribute.getPoints() : payment.remainingPoints();
            heldSoul = payment == null ? occupationAttribute.getOccupationExperience() : payment.remainingSouls();
            String formula = occupationAttribute.getEmpiricalCalculationFormula();
            if (formula != null && !formula.isBlank()) {
                requiredSoul = LHMiracleRoadTool.evaluateUpgradeSoulCost(formula, occupationAttribute.getOccupationLevel() + total);
            }
        }

        return List.of(
                new StatusRow(Component.translatable("lhmiracleroad.gui.attribute.text.points_label"), displayValue(points)),
                new StatusRow(Component.translatable("lhmiracleroad.gui.attribute.text.hold_soul"), Component.literal(Long.toString(heldSoul))),
                new StatusRow(Component.translatable("lhmiracleroad.gui.attribute.text.demand_soul"), displayValue(requiredSoul))
        );
    }

    private PlayerOccupationAttribute playerOccupationAttribute() {
        if (minecraft == null || minecraft.player == null) return null;
        return minecraft.player.getCapability(PlayerOccupationAttributeProvider.PLAYER_OCCUPATION_ATTRIBUTE_PROVIDER)
                .resolve().orElse(null);
    }

    private static Occupation occupationFor(PlayerOccupationAttribute playerAttributes) {
        if (playerAttributes == null || playerAttributes.getOccupationId() == null) return null;
        return ClientData.OCCUPATION_CATALOG.get(playerAttributes.getOccupationId());
    }

    private static Component displayValue(int value) {
        return Component.literal(String.valueOf(Math.min(value, MAX_DISPLAY_VALUE)));
    }

    private record UpgradeRow(OccupationAttribute attribute, OccupationImageButton one, OccupationImageButton ten) {
    }
}
