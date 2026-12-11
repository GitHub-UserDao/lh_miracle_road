package dev.lhkongyu.lhmiracleroad.client.screen.overlay;

import dev.lhkongyu.lhmiracleroad.LHMiracleRoad;
import dev.lhkongyu.lhmiracleroad.config.LHMiracleRoadConfig;
import dev.lhkongyu.lhmiracleroad.config.LHMiracleRoadConfig.SoulHudAnchor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

import java.util.LinkedList;
import java.util.Queue;

public class SoulHudOverlay implements IGuiOverlay {
    private static final int PANEL_WIDTH = 72;
    private static final int PANEL_HEIGHT = 17;
    private static final int GROUP_HEIGHT = PANEL_HEIGHT * 2;

    public static long lastSoulGainTime = 0;
    public static long lastSoulEndAmount = 0;
    public static long lastSoulStartAmount = 0;
    public static final long HUD_DISPLAY_DURATION = 4000; // 显示4秒
    private static Queue<Long> soulSequence;

    public static void obtainSoul(long soulStart, long soulEnd) {
        lastSoulGainTime = System.currentTimeMillis();
        lastSoulEndAmount = soulEnd;
        soulSequence = getSoulSequence(soulStart, soulEnd);
        lastSoulStartAmount = soulStart;
    }

    public static void synchronizeSoul(long soul) {
        if (lastSoulEndAmount != soul) {
            lastSoulGainTime = 0;
            lastSoulStartAmount = soul;
            lastSoulEndAmount = soul;
            soulSequence = null;
        }
    }

    @Override
    public void render(ForgeGui gui, GuiGraphics guiGraphics, float partialTick, int screenWidth, int screenHeight) {
        long now = System.currentTimeMillis();
        long elapsed = now - lastSoulGainTime;
        if (elapsed > HUD_DISPLAY_DURATION){
            lastSoulGainTime = 0;
            return;
        }

        float alpha = 1.0f;
        long fadeDuration = 2000;
        long remain = HUD_DISPLAY_DURATION - elapsed;
        if (remain < fadeDuration) {
            alpha = remain / (float) fadeDuration;
        }

        long soul = lastSoulEndAmount;
        if (soulSequence != null && !soulSequence.isEmpty()) {
            soul = soulSequence.poll();
        }

        var config = LHMiracleRoadConfig.CLIENT;
        HudPosition position = layout(config.SOUL_HUD_ANCHOR.get(), screenWidth, screenHeight,
                config.SOUL_HUD_OFFSET_X.get(), config.SOUL_HUD_OFFSET_Y.get());
        int iconX = position.x;
        int iconY = position.y + PANEL_HEIGHT;

        Font font = Minecraft.getInstance().font;

        guiGraphics.pose().pushPose();
        guiGraphics.setColor(1.0f, 1.0f, 1.0f, alpha);

        // 渲染底图
        guiGraphics.blit(
                new ResourceLocation(LHMiracleRoad.MODID, "textures/gui/soul.png"),
                iconX, iconY,
                0, 0,
                PANEL_WIDTH, PANEL_HEIGHT,
                PANEL_WIDTH, PANEL_HEIGHT
        );

        drawAmount(guiGraphics, font, Long.toString(soul), iconX, iconY, alpha);

        guiGraphics.setColor(1.0f, 1.0f, 1.0f, 1.0f);
        guiGraphics.pose().popPose();

        //显示添加了多少的魂
        if (elapsed > HUD_DISPLAY_DURATION * .5) return;
        alpha = 1.0f;
        remain = (long) (HUD_DISPLAY_DURATION * .5 - elapsed);
        if (remain < fadeDuration) {
            alpha = remain / (float) fadeDuration;
        }
        iconY = position.y;

        guiGraphics.pose().pushPose();
        guiGraphics.setColor(1.0f, 1.0f, 1.0f, alpha);

        // 渲染底图
//        guiGraphics.blit(
//                new ResourceLocation(LHMiracleRoad.MODID, "textures/gui/soul_add.png"),
//                iconX, iconY,
//                0, 0,
//                PANEL_WIDTH, PANEL_HEIGHT,
//                PANEL_WIDTH, PANEL_HEIGHT
//        );

        long change = lastSoulEndAmount - lastSoulStartAmount;
        String changeText = change >= 0 ? "+ " + change : "- " + -change;
        drawAmount(guiGraphics, font, changeText, iconX, iconY, alpha);

        guiGraphics.setColor(1.0f, 1.0f, 1.0f, 1.0f);
        guiGraphics.pose().popPose();
    }

    private static void drawAmount(GuiGraphics graphics, Font font, String text, int x, int y, float alpha) {
        int textWidth = font.width(text);
        float scale = Math.min(1.0F, (PANEL_WIDTH - 4.0F) / Math.max(1, textWidth));
        float textX = x + (PANEL_WIDTH - textWidth * scale) / 2.0F;
        float textY = y + (PANEL_HEIGHT - font.lineHeight * scale) / 2.0F + 1.0F;
        graphics.pose().pushPose();
        graphics.pose().translate(textX, textY, 0.0F);
        graphics.pose().scale(scale, scale, 1.0F);
        graphics.drawString(font, text, 0, 0, 0xFFFFFF | ((int) (alpha * 255) << 24), false);
        graphics.pose().popPose();
    }

    static HudPosition layout(SoulHudAnchor anchor, int screenWidth, int screenHeight, int offsetX, int offsetY) {
        int x = switch (anchor) {
            case TOP_LEFT, CENTER_LEFT, BOTTOM_LEFT -> 8;
            case TOP_CENTER, CENTER, BOTTOM_CENTER -> (screenWidth - PANEL_WIDTH) / 2;
            case TOP_RIGHT, CENTER_RIGHT, BOTTOM_RIGHT -> screenWidth - PANEL_WIDTH - 8;
        };
        int y = switch (anchor) {
            case TOP_LEFT, TOP_CENTER, TOP_RIGHT -> 3;
            case CENTER_LEFT, CENTER, CENTER_RIGHT -> (screenHeight - GROUP_HEIGHT) / 2;
            case BOTTOM_LEFT, BOTTOM_CENTER, BOTTOM_RIGHT -> screenHeight - GROUP_HEIGHT - 3;
        };
        return new HudPosition(Mth.clamp(x + offsetX, 0, Math.max(0, screenWidth - PANEL_WIDTH)),
                Mth.clamp(y + offsetY, 0, Math.max(0, screenHeight - GROUP_HEIGHT)));
    }

    record HudPosition(int x, int y) {}

    static Queue<Long> getSoulSequence(long start, long end) {
        Queue<Long> queue = new LinkedList<>();
        int steps = 125;
        int intervals = steps - 1; // 间隔数

        long difference = end - start;
        long step = difference / intervals;

        for (int i = 1; i < steps - 1; i++) {
            long value = start + i * step;
            queue.add(value);
            if (value == end) return queue;
        }
        queue.add(end);

        return queue;
    }

}
