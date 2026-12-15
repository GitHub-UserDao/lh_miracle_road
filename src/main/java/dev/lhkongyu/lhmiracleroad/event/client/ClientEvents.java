package dev.lhkongyu.lhmiracleroad.event.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.lhkongyu.lhmiracleroad.LHMiracleRoad;
import dev.lhkongyu.lhmiracleroad.capability.PlayerOccupationAttributeProvider;
import dev.lhkongyu.lhmiracleroad.client.render.DustCoatingAnimation;
import dev.lhkongyu.lhmiracleroad.client.screen.occupation.OccupationChooseScreen;
import dev.lhkongyu.lhmiracleroad.client.screen.occupation.OccupationLoadingScreen;
import dev.lhkongyu.lhmiracleroad.client.screen.occupation.UpgradeInterfaceScreen;
import dev.lhkongyu.lhmiracleroad.data.ClientData;
import dev.lhkongyu.lhmiracleroad.config.curio.CurioConfig;
import dev.lhkongyu.lhmiracleroad.config.strengthen.StrengthenConfig;
import dev.lhkongyu.lhmiracleroad.items.skill.WeaponSkillItem;
import dev.lhkongyu.lhmiracleroad.items.trophy.TrophyManager;
import dev.lhkongyu.lhmiracleroad.packet.PlayerChannel;
import dev.lhkongyu.lhmiracleroad.packet.PlayerOccupationMessage;
import dev.lhkongyu.lhmiracleroad.packet.WeaponSkillRequest;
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
import net.minecraftforge.client.settings.KeyConflictContext;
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
    private static final KeyMapping WEAPON_SKILL_KEY =
            new KeyMapping(WeaponSkillItem.KEY_ID, KeyConflictContext.IN_GAME,
                    InputConstants.Type.MOUSE, GLFW.GLFW_MOUSE_BUTTON_RIGHT, "key.categories." + LHMiracleRoad.MODID);

    @SubscribeEvent
    public static void registerKeyMappingsEvent(RegisterKeyMappingsEvent event) {
        event.register(LH_MIRACLE_ROAD_TREE_KEY);
        event.register(WEAPON_SKILL_KEY);
    }

    public static void submitOccupation(String occupationId) {
        PlayerChannel.sendToServer(new PlayerOccupationMessage(occupationId));
        InputEvents.pendingHint = OccupationHint.UPGRADE;
    }

    public static void queueOccupationChoiceHint() {
        InputEvents.pendingHint = OccupationHint.CHOOSE;
    }

    private enum OccupationHint { CHOOSE, UPGRADE }

    @Mod.EventBusSubscriber(modid = LHMiracleRoad.MODID, value = Dist.CLIENT)
    private static class InputEvents {
        private static final int HINT_DURATION = 60;
        private static final int HINT_FADE_TICKS = 20;
        private static final int HINT_COLOR = 0xFFD45A;
        private static final float HINT_SCALE = 2.0F;

        private static Component occupationHint;
        private static int hintTicks;
        private static OccupationHint pendingHint;
        private static boolean waitingForInitialTerrain;
        private static WeaponSkillRequest pendingSkill;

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
            occupationHint = null;
            hintTicks = 0;
            pendingHint = null;
            waitingForInitialTerrain = false;
            pendingSkill = null;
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

            if (hasOccupation(player)) {
                minecraft.setScreen(new UpgradeInterfaceScreen());
            } else if (!ClientData.OCCUPATION_CATALOG.isEmpty()) {
                minecraft.setScreen(new OccupationChooseScreen(id -> {
                    submitOccupation(id);
                    minecraft.setScreen(null);
                }, () -> {
                    queueOccupationChoiceHint();
                    minecraft.setScreen(null);
                }));
            }
        }

        @SubscribeEvent
        public static void onWeaponSkillKey(InputEvent.Key event) {
            if (event.getAction() == GLFW.GLFW_PRESS) {
                queueWeaponSkill(InputConstants.getKey(event.getKey(), event.getScanCode()));
            }
        }

        @SubscribeEvent(priority = EventPriority.HIGHEST)
        public static void onWeaponSkillMouse(InputEvent.MouseButton.Pre event) {
            if (event.getAction() == GLFW.GLFW_PRESS
                    && queueWeaponSkill(InputConstants.Type.MOUSE.getOrCreate(event.getButton()))) {
                event.setCanceled(true);
            }
        }

        private static boolean queueWeaponSkill(InputConstants.Key key) {
            Minecraft minecraft = Minecraft.getInstance();
            if (!WEAPON_SKILL_KEY.isActiveAndMatches(key) || !canRequestWeaponSkill(minecraft)) return false;
            if (pendingSkill != null || DustCoatingAnimation.blocksSkill(minecraft.player)) return true;
            pendingSkill = WeaponSkillRequest.forPlayer(minecraft.player);
            return pendingSkill != null;
        }

        private static boolean canRequestWeaponSkill(Minecraft minecraft) {
            Player player = minecraft.player;
            return minecraft.screen == null && minecraft.getOverlay() == null && minecraft.mouseHandler.isMouseGrabbed()
                    && player != null && player.isAlive() && !player.isSpectator() && !player.isUsingItem();
        }

        @SubscribeEvent
        public static void sendWeaponSkillRequest(TickEvent.ClientTickEvent event) {
            if (event.phase != TickEvent.Phase.END || pendingSkill == null) return;
            WeaponSkillRequest request = pendingSkill;
            pendingSkill = null;
            Minecraft minecraft = Minecraft.getInstance();
            if (canRequestWeaponSkill(minecraft) && request.equals(WeaponSkillRequest.forPlayer(minecraft.player))) {
                DustCoatingAnimation.interruptFlourish(minecraft.player);
                PlayerChannel.sendToServer(request);
            }
        }

        @SubscribeEvent
        public static void showOccupationHint(TickEvent.ClientTickEvent event) {
            if (event.phase != TickEvent.Phase.END) return;
            if (hintTicks > 0) hintTicks--;
            if (pendingHint == null) return;
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.screen != null || minecraft.options.hideGui || minecraft.player == null
                    || LH_MIRACLE_ROAD_TREE_KEY.isUnbound()) return;

            boolean choose = pendingHint == OccupationHint.CHOOSE;
            boolean hasOccupation = hasOccupation(minecraft.player);
            if (choose && hasOccupation) {
                pendingHint = null;
                return;
            }
            if (!choose && !hasOccupation) return;
            pendingHint = null;
            occupationHint = Component.translatable(choose ? "lhmiracleroad.gui.selection.choose_hint"
                    : "lhmiracleroad.gui.upgrade_hint", LH_MIRACLE_ROAD_TREE_KEY.getTranslatedKeyMessage())
                    .withStyle(ChatFormatting.BOLD);
            hintTicks = HINT_DURATION;
        }

        @SubscribeEvent
        public static void renderOccupationHint(RenderGuiEvent.Post event) {
            if (hintTicks <= 0) return;
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.screen != null || minecraft.player == null || minecraft.options.hideGui) return;

            var graphics = event.getGuiGraphics();
            var font = minecraft.font;
            int textWidth = font.width(occupationHint);
            float scale = Math.min(HINT_SCALE,
                    Math.max(1, graphics.guiWidth() - 16) / (float) Math.max(1, textWidth));
            int alpha = Math.min(255, hintTicks * 255 / HINT_FADE_TICKS);
            int color = (alpha << 24) | HINT_COLOR;

            var pose = graphics.pose();
            pose.pushPose();
            pose.translate(graphics.guiWidth() / 2.0F, graphics.guiHeight() / 2.0F, 0);
            pose.scale(scale, scale, 1.0F);
            pose.translate(-textWidth / 2.0F, -font.lineHeight / 2.0F, 0);
            graphics.drawString(font, occupationHint, 0, 0, color, true);
            pose.popPose();
        }

        private static boolean hasOccupation(Player player) {
            return player.getCapability(PlayerOccupationAttributeProvider.PLAYER_OCCUPATION_ATTRIBUTE_PROVIDER)
                    .map(attributes -> attributes.getOccupationId() != null && !attributes.getOccupationId().isBlank())
                    .orElse(false);
        }
    }
}
