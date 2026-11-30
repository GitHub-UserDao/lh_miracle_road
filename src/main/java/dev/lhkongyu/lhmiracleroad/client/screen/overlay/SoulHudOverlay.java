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
    public static int lastSoulEndAmount = 0;
    public static int lastSoulStartAmount = 0;
    public static final long HUD_DISPLAY_DURATION = 4000; // 显示4秒
    public static Queue<Integer> integerSequence;

    public static void obtainSoul(int soulStart,int soulEnd) {
        lastSoulGainTime = System.currentTimeMillis();
        lastSoulEndAmount = soulEnd;
        integerSequence = getIntegerSequence(soulStart,soulEnd);
        lastSoulStartAmount = soulStart;
    }

    public static void synchronizeSoul(int soul) {
        lastSoulEndAmount = soul;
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

        int soul = lastSoulEndAmount;
        if (integerSequence != null && !integerSequence.isEmpty()){
            soul = integerSequence.poll();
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

        // 计算居中坐标
        String soulStr = String.valueOf(soul);
        int textWidth = font.width(soulStr);
        int textX = iconX + (PANEL_WIDTH - textWidth) / 2;
        int textY = iconY + (PANEL_HEIGHT - font.lineHeight) / 2 + 1;

        guiGraphics.drawString(
                font,
                soulStr,
                textX, textY,
                (int)(0xFFFFFF | ((int)(alpha * 255) << 24)),
                false
        );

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

        // 计算居中坐标
        soulStr = lastSoulStartAmount <= lastSoulEndAmount ? "+ " + (lastSoulEndAmount - lastSoulStartAmount) : "- " + (lastSoulStartAmount - lastSoulEndAmount);
        textWidth = font.width(soulStr);
        textX = iconX + (PANEL_WIDTH - textWidth) / 2;
        textY = iconY + (PANEL_HEIGHT - font.lineHeight) / 2 + 1;

        guiGraphics.drawString(
                font,
                soulStr,
                textX, textY,
                (int)(0xFFFFFF | ((int)(alpha * 255) << 24)),
                false
        );

        guiGraphics.setColor(1.0f, 1.0f, 1.0f, 1.0f);
        guiGraphics.pose().popPose();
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

    public static Queue<Integer> getIntegerSequence(int start,int end){
        Queue<Integer> queue = new LinkedList<>();
        int steps = 125;
        int intervals = steps - 1; // 间隔数

        int difference = end - start;

        int step = difference / intervals;

        for (int i = 1; i < steps - 1; i++) {
            int value = start + i * step;
            queue.add(value);
            if (value == end) return queue;
        }
        queue.add(end);

        return queue;
    }

}
