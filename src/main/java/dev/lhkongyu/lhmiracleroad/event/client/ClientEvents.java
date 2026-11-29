package dev.lhkongyu.lhmiracleroad.event.client;

import dev.lhkongyu.lhmiracleroad.LHMiracleRoad;
import dev.lhkongyu.lhmiracleroad.capability.PlayerOccupationAttributeProvider;
import dev.lhkongyu.lhmiracleroad.client.screen.occupation.OccupationLoadingScreen;
import dev.lhkongyu.lhmiracleroad.client.screen.occupation.UpgradeInterfaceScreen;
import dev.lhkongyu.lhmiracleroad.data.ClientData;
import dev.lhkongyu.lhmiracleroad.config.curio.CurioConfig;
import dev.lhkongyu.lhmiracleroad.config.strengthen.StrengthenConfig;
import dev.lhkongyu.lhmiracleroad.items.trophy.TrophyManager;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = LHMiracleRoad.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientEvents {
    public static final KeyMapping LH_MIRACLE_ROAD_TREE_KEY =
            new KeyMapping(
                    "key.display_miracle_road", GLFW.GLFW_KEY_H, "key.categories." + LHMiracleRoad.MODID);

    @SubscribeEvent
    public static void registerKeyMappingsEvent(RegisterKeyMappingsEvent event) {
        event.register(LH_MIRACLE_ROAD_TREE_KEY);
    }

    public static void queueUpgradeHint() {
        InputEvents.upgradeHintPending = true;
    }

    @Mod.EventBusSubscriber(modid = LHMiracleRoad.MODID, value = Dist.CLIENT)
    private static class InputEvents {
        private static final int UPGRADE_HINT_DURATION = 60;
        private static final int UPGRADE_HINT_FADE_TICKS = 20;
        private static final int UPGRADE_HINT_COLOR = 0xFFD45A;
        private static final float UPGRADE_HINT_SCALE = 2.0F;

        private static Component upgradeHint;
        private static int upgradeHintTicks;
        private static boolean upgradeHintPending;
        private static boolean waitingForInitialTerrain;

        @SubscribeEvent
        public static void onLogin(ClientPlayerNetworkEvent.LoggingIn event) {
            waitingForInitialTerrain = true;
        }

        @SubscribeEvent(priority = EventPriority.LOWEST)
        public static void onScreenOpening(ScreenEvent.Opening event) {
            if (!waitingForInitialTerrain || !(event.getNewScreen() instanceof ReceivingLevelScreen)) return;
            waitingForInitialTerrain = false;
            var connection = Minecraft.getInstance().getConnection();
            if (connection != null && event.getNewScreen().getClass() == ReceivingLevelScreen.class) {
                event.setNewScreen(new OccupationLoadingScreen(connection));
            }
        }

        @SubscribeEvent
        public static void onDisconnect(ClientPlayerNetworkEvent.LoggingOut event) {
            upgradeHint = null;
            upgradeHintTicks = 0;
            upgradeHintPending = false;
            waitingForInitialTerrain = false;
            ClientData.OCCUPATION_CATALOG.clear();
            ClientData.STARTER_ITEM_PREVIEWS.clear();
            ClientData.resetEquipment(null);
            ClientData.setWeaponTypes(null);
            ClientData.setSoulRewards(null);
            CurioConfig.setClientSnapshot(null);
            ClientData.setOccupationLevelBase(null);
            StrengthenConfig.setClientSnapshot(null);
            TrophyManager.setClientSnapshot(null);
        }

        @SubscribeEvent
        public static void inputEvent(InputEvent.Key event) {
            Minecraft minecraft = Minecraft.getInstance();
            Player player = minecraft.player;
            if (player == null || minecraft.screen != null || event.getAction() != GLFW.GLFW_PRESS
                    || !LH_MIRACLE_ROAD_TREE_KEY.matches(event.getKey(), event.getScanCode())) return;

            if (hasOccupation(player)) minecraft.setScreen(new UpgradeInterfaceScreen());
        }

        @SubscribeEvent
        public static void showUpgradeHint(TickEvent.ClientTickEvent event) {
            if (event.phase != TickEvent.Phase.END) return;
            if (upgradeHintTicks > 0) upgradeHintTicks--;
            if (!upgradeHintPending) return;
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.screen != null || minecraft.options.hideGui || minecraft.player == null || !hasOccupation(minecraft.player)
                    || LH_MIRACLE_ROAD_TREE_KEY.isUnbound()) return;
            upgradeHintPending = false;
            upgradeHint = Component.translatable("lhmiracleroad.gui.upgrade_hint",
                    LH_MIRACLE_ROAD_TREE_KEY.getTranslatedKeyMessage()).withStyle(ChatFormatting.BOLD);
            upgradeHintTicks = UPGRADE_HINT_DURATION;
        }

        @SubscribeEvent
        public static void renderUpgradeHint(RenderGuiEvent.Post event) {
            if (upgradeHintTicks <= 0) return;
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.screen != null || minecraft.player == null || minecraft.options.hideGui) return;

            var graphics = event.getGuiGraphics();
            var font = minecraft.font;
            int textWidth = font.width(upgradeHint);
            float scale = Math.min(UPGRADE_HINT_SCALE,
                    Math.max(1, graphics.guiWidth() - 16) / (float) Math.max(1, textWidth));
            int alpha = Math.min(255, upgradeHintTicks * 255 / UPGRADE_HINT_FADE_TICKS);
            int color = (alpha << 24) | UPGRADE_HINT_COLOR;

            var pose = graphics.pose();
            pose.pushPose();
            pose.translate(graphics.guiWidth() / 2.0F, graphics.guiHeight() / 2.0F, 0);
            pose.scale(scale, scale, 1.0F);
            pose.translate(-textWidth / 2.0F, -font.lineHeight / 2.0F, 0);
            graphics.drawString(font, upgradeHint, 0, 0, color, true);
            pose.popPose();
        }

        private static boolean hasOccupation(Player player) {
            return player.getCapability(PlayerOccupationAttributeProvider.PLAYER_OCCUPATION_ATTRIBUTE_PROVIDER)
                    .map(attributes -> attributes.getOccupationId() != null && !attributes.getOccupationId().isBlank())
                    .orElse(false);
        }
    }
}
