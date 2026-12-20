package dev.lhkongyu.lhmiracleroad.client.screen.occupation;

import dev.lhkongyu.lhmiracleroad.LHMiracleRoad;
import org.lwjgl.glfw.GLFW;
import dev.lhkongyu.lhmiracleroad.config.initItem.StarterItemPreview;
import dev.lhkongyu.lhmiracleroad.config.occupation.Occupation;
import dev.lhkongyu.lhmiracleroad.config.occupation.OccupationAttribute;
import dev.lhkongyu.lhmiracleroad.data.ClientData;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.function.Consumer;

public class OccupationChooseScreen extends OccupationTextureScreen {

    private static final int DETAILS_TEXT_COLOR = 0xC56F49;
    private static final String DEFAULT_OCCUPATION_ID = "outcast";

    private static final ResourceLocation BACKGROUND =
            new ResourceLocation(LHMiracleRoad.MODID, "textures/gui/new/occupation_background.png");

    private final Consumer<String> onSelect;
    private final Runnable onDefer;
    private String selectedOccupationId;
    private LocalPlayer modelOwner;
    private RemotePlayer mannequin;
    private StarterItemPreview appliedPreview;

    private OccupationImageButton confirmButton;
    private static final ResourceLocation PICKER = new ResourceLocation(LHMiracleRoad.MODID, "textures/gui/new/occupation_select.png");
    private static final int ROW_HEIGHT = 17;
    private static final int PICKER_WIDTH = 60, PICKER_HEIGHT = 12;
    private static final int MAX_ROWS = 10, SCROLL_WIDTH = 7;
    private double pickerGrab = -1;
    private OccupationImageButton occupationPicker;
    private List<String> choices = List.of();
    private boolean expanded;
    private int offset, cursor;
    private String query = "";
    private Occupation pickerJob;

    public OccupationChooseScreen(Consumer<String> onSelect, Runnable onDefer) {
        super(BACKGROUND, List.of(), List.of(
                titleImage(75, 21),
                titleFrameImage(75, 56)
        ), Component.translatable("lhmiracleroad.gui.titles.init_item"),
                Component.translatable("lhmiracleroad.gui.attribute.text.init_level", "—"));
        this.onSelect = onSelect;
        this.onDefer = onDefer;
    }

    @Override
    protected void init() {
        super.init();
        expanded = false;
        pickerGrab = -1;
        int pickerWidth = basePixels(PICKER_WIDTH), pickerHeight = basePixels(PICKER_HEIGHT);
        occupationPicker = addRenderableWidget(new OccupationImageButton(
                screenX(basePixels(28)) - pickerWidth / 2, screenY(13) - (pickerHeight - font.lineHeight) / 2,
                pickerWidth, pickerHeight, Component.empty(), button -> togglePicker(), PICKER,
                0, 0, 0, 0, PICKER_WIDTH, PICKER_HEIGHT, 1.5F, PICKER_WIDTH, PICKER_HEIGHT, false));
        pickerJob = null;
        updatePicker();
        addOccupationSwitchButton(pageLeftButton(14, 110), "lhmiracleroad.gui.selection.previous_occupation");
        addOccupationSwitchButton(pageRightButton(60, 110), "lhmiracleroad.gui.selection.next_occupation");
        confirmButton = addImageButton(selectButton(SELECT_X, SELECT_Y, button -> confirmOccupation()));
        confirmButton.active = canConfirmOccupation();
    }

    private void addOccupationSwitchButton(ButtonDefinition definition, String tooltipKey) {
        OccupationImageButton button = addImageButton(definition);
        button.enablePulse();
        button.setTooltip(Tooltip.create(Component.translatable(tooltipKey)));
    }

    @Override
    protected Component centeredPlayerHeader() {
        return Component.empty();
    }

    private void togglePicker() {
        expanded = !expanded;
        query = "";
        if (expanded) filterChoices();
    }

    private void filterChoices() {
        pickerGrab = -1;
        String term = query.toLowerCase(java.util.Locale.ROOT);
        choices = ClientData.OCCUPATION_CATALOG.entrySet().stream()
                .filter(e -> e.getKey().toLowerCase(java.util.Locale.ROOT).contains(term)
                        || OccupationText.name(e.getValue()).getString().toLowerCase(java.util.Locale.ROOT).contains(term))
                .map(java.util.Map.Entry::getKey).toList();
        cursor = Math.max(0, choices.indexOf(selectedOccupationId));
        offset = 0;
        revealCursor();
    }

    private int listY() {
        return occupationPicker.getY() + occupationPicker.getHeight() + 1;
    }

    private int rows() {
        return Math.max(1, Math.min(MAX_ROWS, Math.min(choices.size(), (height - listY() - 6) / ROW_HEIGHT)));
    }

    private int pickerThumbHeight() {
        return Math.max(8, rows() * ROW_HEIGHT * rows() / choices.size());
    }

    private int pickerThumbY() {
        return listY() + 2 + (int) Math.round((rows() * ROW_HEIGHT - pickerThumbHeight())
                * (double) offset / (choices.size() - rows()));
    }

    private boolean overTrack(double x, double y) {
        int right = occupationPicker.getX() + occupationPicker.getWidth() - 2;
        return choices.size() > rows() && x >= right - SCROLL_WIDTH && x < right
                && y >= listY() + 2 && y < listY() + 2 + rows() * ROW_HEIGHT;
    }

    private void scrollChoices(int first) {
        offset = Math.max(0, Math.min(choices.size() - rows(), first));
        cursor = Math.max(offset, Math.min(cursor, offset + rows() - 1));
    }

    private void revealCursor() {
        offset = Math.max(0, Math.min(cursor, Math.max(offset, cursor - rows() + 1)));
    }

    private int rowAt(double x, double y) {
        if (pickerGrab >= 0 || overTrack(x, y)) return -1;
        int left = occupationPicker.getX();
        int top = listY() + 2;
        if (x < left || x >= left + occupationPicker.getWidth() || y < top || y >= top + rows() * ROW_HEIGHT) return -1;
        int index = offset + (int) (y - top) / ROW_HEIGHT;
        return index < choices.size() ? index : -1;
    }

    private void selectRow(int index) {
        expanded = false;
        if (index < 0 || index >= choices.size()) return;
        String id = choices.get(index);
        if (ClientData.OCCUPATION_CATALOG.containsKey(id)) selectedOccupationId = id;
        updatePicker();
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (!expanded) return super.mouseClicked(x, y, button);
        if (button == 0 && overTrack(x, y)) {
            double grab = y - pickerThumbY();
            pickerGrab = grab >= 0 && grab < pickerThumbHeight() ? grab : pickerThumbHeight() / 2.0;
            return mouseDragged(x, y, button, 0, 0);
        }
        // 展开时拦截底层的翻页和确认，点空白仅收起。
        selectRow(button == 0 ? rowAt(x, y) : -1);
        return true;
    }

    @Override
    public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        if (!expanded) return super.mouseDragged(x, y, button, dx, dy);
        if (button == 0 && pickerGrab >= 0 && choices.size() > rows()) {
            double progress = (y - listY() - 2 - pickerGrab) / (rows() * ROW_HEIGHT - pickerThumbHeight());
            scrollChoices((int) Math.round(progress * (choices.size() - rows())));
        }
        return true;
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        if (button == 0 && pickerGrab >= 0) {
            pickerGrab = -1;
            return true;
        }
        return super.mouseReleased(x, y, button);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double delta) {
        if (!expanded) return super.mouseScrolled(x, y, delta);
        scrollChoices(offset - (int) Math.signum(delta));
        return true;
    }

    @Override
    public boolean charTyped(char c, int modifiers) {
        if (!expanded) return super.charTyped(c, modifiers);
        if (!Character.isISOControl(c) && query.length() < 48) {
            query += c;
            filterChoices();
        }
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (!expanded) return super.keyPressed(key, scan, modifiers);
        switch (key) {
            case GLFW.GLFW_KEY_ESCAPE, GLFW.GLFW_KEY_TAB -> expanded = false;
            case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER -> selectRow(cursor);
            case GLFW.GLFW_KEY_UP, GLFW.GLFW_KEY_DOWN -> {
                cursor = Math.max(0, Math.min(choices.size() - 1, cursor + (key == GLFW.GLFW_KEY_UP ? -1 : 1)));
                revealCursor();
            }
            case GLFW.GLFW_KEY_BACKSPACE -> {
                if (!query.isEmpty()) query = query.substring(0, query.offsetByCodePoints(query.length(), -1));
                filterChoices();
            }
        }
        return true;
    }

    private String fit(String text, int width) {
        return font.width(text) <= width ? text : font.plainSubstrByWidth(text, width - font.width("…")) + "…";
    }

    @Override
    public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        // 展开时让人物朝向列表，避免底层装备和按钮响应悬停。
        super.render(graphics, expanded ? occupationPicker.getX() + occupationPicker.getWidth() / 2 : mouseX,
                expanded ? listY() : mouseY, partialTick);
        int x = occupationPicker.getX(), y = occupationPicker.getY();
        int w = occupationPicker.getWidth();
        String label = expanded && !query.isEmpty() ? query : occupationPicker.getMessage().getString();
        String text = fit(label, w - 19);
        int centerY = y + occupationPicker.getHeight() / 2;
        graphics.drawString(font, text, x + (w - 8 - font.width(text)) / 2, centerY - font.lineHeight / 2, 0x482719, false);
        for (int i = 0; i < 4; i++) {
            int line = centerY + (expanded ? 1 - i : i - 2);
            graphics.fill(x + w - 13 + i, line, x + w - 6 - i, line + 1, 0xFF613620);
        }
        if (!expanded) return;

        int top = listY(), h = rows() * ROW_HEIGHT;
        int hover = rowAt(mouseX, mouseY);
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, 400);
        graphics.fill(x, top, x + w, top + h + 4, 0xFF63391F);
        graphics.fill(x + 1, top + 1, x + w - 1, top + h + 3, 0xFFF0C699);
        graphics.fill(x + 2, top + 2, x + w - 2, top + h + 2, 0xFFBE987A);
        if (choices.isEmpty()) graphics.drawCenteredString(font, "—", x + w / 2, top + 5, 0xFFFFFF);
        int labelWidth = w - 14 - (choices.size() > rows() ? SCROLL_WIDTH : 0);
        for (int i = offset; i < Math.min(choices.size(), offset + rows()); i++) {
            int row = top + 2 + (i - offset) * ROW_HEIGHT;
            String id = choices.get(i);
            Occupation job = ClientData.OCCUPATION_CATALOG.get(id);
            if (job == null) continue;
            boolean highlight = i == (hover >= 0 ? hover : cursor);
            if (highlight) graphics.fill(x + 2, row, x + w - 2, row + ROW_HEIGHT, 0xFF83472C);
            if (id.equals(selectedOccupationId)) graphics.fill(x + 3, row + 2, x + 5, row + ROW_HEIGHT - 2, 0xFFFFDF91);
            Component name = OccupationText.name(job);
            graphics.drawString(font, fit(name.getString(), labelWidth), x + 7, row + 4, highlight ? 0xFFF0D4 : 0x402218, false);
            if (i == hover && font.width(name) > labelWidth) graphics.renderTooltip(font, name, mouseX, mouseY);
        }
        if (choices.size() > rows()) {
            int right = x + w - 2, start = pickerThumbY();
            graphics.fill(right - SCROLL_WIDTH, top + 2, right, top + h + 2, 0xFF966E51);
            graphics.fill(right - SCROLL_WIDTH + 1, start, right - 1, start + pickerThumbHeight(),
                    pickerGrab >= 0 || overTrack(mouseX, mouseY) ? 0xFFFFDF91 : 0xFF64341F);
        }
        graphics.pose().popPose();
    }

    private void updatePicker() {
        Occupation job = displayedOccupation();
        occupationPicker.active = job != null;
        if (job != null && job == pickerJob) return;
        pickerJob = job;
        Component label = job == null ? Component.translatable("lhmiracleroad.gui.selection.title") : OccupationText.name(job);
        occupationPicker.setMessage(label);
        occupationPicker.setTooltip(font.width(label) > occupationPicker.getWidth() - 19 ? Tooltip.create(label) : null);
    }

    @Override
    protected Component rightTitle() {
        Integer level = initialOccupationLevel();
        return level == null ? super.rightTitle() : Component.translatable("lhmiracleroad.gui.attribute.text.init_level", level);
    }

    @Override
    public void tick() {
        updatePicker();
        confirmButton.active = canConfirmOccupation();
    }

    private boolean canConfirmOccupation() {
        return displayedOccupation() != null;
    }

    @Override
    public boolean isPauseScreen() {
        var server = minecraft == null ? null : minecraft.getSingleplayerServer();
        return server != null && !server.isPublished();
    }

    private void confirmOccupation() {
        Occupation occupation = displayedOccupation();
        if (occupation == null) return;

        String occupationId = occupation.getId();
        minecraft.setScreen(new ConfirmScreen(confirmed -> {
            if (confirmed && ClientData.OCCUPATION_CATALOG.containsKey(occupationId)) {
                onSelect.accept(occupationId);
            } else {
                minecraft.setScreen(this);
            }
        }, Component.translatable("lhmiracleroad.gui.selection.confirm_choice"),
                Component.translatable("lhmiracleroad.gui.selection.confirm_choice_description", OccupationText.name(occupation)),
                Component.translatable("lhmiracleroad.gui.text.select"), CommonComponents.GUI_CANCEL) {
            @Override
            public boolean isPauseScreen() {
                return OccupationChooseScreen.this.isPauseScreen();
            }
        });
    }

    @Override
    public void onClose() {
        var catalog = ClientData.OCCUPATION_CATALOG;
        if (catalog.isEmpty()) return;

        String defaultId = catalog.containsKey(DEFAULT_OCCUPATION_ID) ? DEFAULT_OCCUPATION_ID : catalog.firstKey();
        Component defaultName = OccupationText.name(catalog.get(defaultId));
        minecraft.setScreen(new ConfirmScreen(confirmed -> {
            if (confirmed && catalog.containsKey(defaultId)) {
                onSelect.accept(defaultId);
            } else {
                minecraft.setScreen(this);
            }
        }, Component.translatable("lhmiracleroad.gui.selection.confirm_default"),
                Component.translatable("lhmiracleroad.gui.selection.confirm_default_description", defaultName),
                CommonComponents.GUI_CONTINUE, CommonComponents.GUI_CANCEL) {
            @Override
            protected void addButtons(int y) {
                int gap = 6;
                int buttonWidth = Math.min(150, (width - 4 * gap) / 3);
                int x = (width - 3 * buttonWidth - 2 * gap) / 2;
                addExitButton(Button.builder(yesButton, button -> callback.accept(true))
                        .bounds(x, y, buttonWidth, 20).build());
                addExitButton(Button.builder(Component.translatable("lhmiracleroad.gui.selection.choose_later"),
                                button -> onDefer.run())
                        .bounds(x + buttonWidth + gap, y, buttonWidth, 20).build());
                addExitButton(Button.builder(noButton, button -> callback.accept(false))
                        .bounds(x + 2 * (buttonWidth + gap), y, buttonWidth, 20).build());
            }

            @Override
            public boolean isPauseScreen() {
                return OccupationChooseScreen.this.isPauseScreen();
            }
        });
    }

    @Override
    public void renderBackground(@NotNull GuiGraphics graphics) {
        renderDirtBackground(graphics);
        super.renderBackground(graphics);
    }

    @Override
    protected Component occupationDescription() {
        Occupation occupation = displayedOccupation();
        return occupation == null ? Component.empty() : OccupationText.description(occupation.getId());
    }

    private StarterItemPreview currentPreview() {
        Occupation occupation = displayedOccupation();
        return occupation == null ? StarterItemPreview.EMPTY
                : ClientData.STARTER_ITEM_PREVIEWS.getOrDefault(occupation.getId(), StarterItemPreview.EMPTY);
    }

    @Override
    protected Player displayedPlayer() {
        LocalPlayer owner = minecraft.player;
        if (owner == null || minecraft.level == null) return null;
        if (owner != modelOwner) {
            modelOwner = owner;
            mannequin = new RemotePlayer(minecraft.level, owner.getGameProfile()) {
                @Override
                public boolean isModelPartShown(PlayerModelPart part) {
                    return owner.isModelPartShown(part);
                }

                @Override
                public boolean isSpectator() {
                    return false;
                }
            };
            mannequin.setSilent(true);
            appliedPreview = null;
        }
        StarterItemPreview preview = currentPreview();
        if (appliedPreview != preview) {
            for (EquipmentSlot slot : EquipmentSlot.values()) {
                mannequin.setItemSlot(slot, preview.equipment().getOrDefault(slot, ItemStack.EMPTY).copy());
            }
            appliedPreview = preview;
        }
        mannequin.setMainArm(owner.getMainArm());
        return mannequin;
    }

    @Override
    protected List<ItemStack> additionalItems() {
        return currentPreview().inventory();
    }

    @Override
    protected void renderAdditionalContent(GuiGraphics graphics, int mouseX, int mouseY) {
        Occupation occupation = displayedOccupation();
        if (occupation == null || occupation.getOccupationAttributes() == null) return;

        Component details = Component.translatable("lhmiracleroad.gui.attribute.text.details");
        int detailsWidth = font.width(details);
        int detailsX = screenX(ATTRIBUTE_RIGHT_X) - detailsWidth;
        int rowIndex = 0;
        for (OccupationAttribute attribute : occupation.getOccupationAttributes()) {
            if (attribute == null) continue;

            int index = rowIndex++;
            if (!rowVisible(index)) continue;
            int y = attributeRowY(index);
            Component name = attribute.displayName();
            int level = attribute.getInit_lv();
            int maxLevel = attribute.getMax_lv();
            drawAttributeNameAndLevel(graphics, name, level, maxLevel, y, mouseX, mouseY);
            graphics.drawString(font, details, detailsX, y, DETAILS_TEXT_COLOR, false);

            if (isTextHovered(mouseX, mouseY, detailsX, y, detailsWidth)) {
                setAttributeHover(attribute, level,
                        Component.translatable("lhmiracleroad.gui.attribute.text.max_level", maxLevel));
            }
        }
    }

    @Override
    protected void onPageLeft() {
        if (displayedOccupation() == null) return;
        String previous = ClientData.OCCUPATION_CATALOG.lowerKey(selectedOccupationId);
        selectedOccupationId = previous != null ? previous : ClientData.OCCUPATION_CATALOG.lastKey();
        updatePicker();
    }

    @Override
    protected void onPageRight() {
        if (displayedOccupation() == null) return;
        String next = ClientData.OCCUPATION_CATALOG.higherKey(selectedOccupationId);
        selectedOccupationId = next != null ? next : ClientData.OCCUPATION_CATALOG.firstKey();
        updatePicker();
    }

    @Override
    protected Occupation displayedOccupation() {
        if (ClientData.OCCUPATION_CATALOG.isEmpty()) return null;
        if (selectedOccupationId == null || !ClientData.OCCUPATION_CATALOG.containsKey(selectedOccupationId)) {
            selectedOccupationId = ClientData.OCCUPATION_CATALOG.firstKey();
        }
        return ClientData.OCCUPATION_CATALOG.get(selectedOccupationId);
    }
}
