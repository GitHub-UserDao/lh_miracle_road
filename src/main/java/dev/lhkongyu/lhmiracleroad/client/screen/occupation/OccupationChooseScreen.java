package dev.lhkongyu.lhmiracleroad.client.screen.occupation;

import dev.lhkongyu.lhmiracleroad.LHMiracleRoad;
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
        return Component.translatable("lhmiracleroad.gui.selection.title");
    }

    @Override
    protected Component rightTitle() {
        Integer level = initialOccupationLevel();
        return level == null ? super.rightTitle() : Component.translatable("lhmiracleroad.gui.attribute.text.init_level", level);
    }

    @Override
    public void tick() {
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
    }

    @Override
    protected void onPageRight() {
        if (displayedOccupation() == null) return;
        String next = ClientData.OCCUPATION_CATALOG.higherKey(selectedOccupationId);
        selectedOccupationId = next != null ? next : ClientData.OCCUPATION_CATALOG.firstKey();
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
