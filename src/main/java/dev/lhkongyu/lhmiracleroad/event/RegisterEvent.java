package dev.lhkongyu.lhmiracleroad.event;

import dev.lhkongyu.lhmiracleroad.LHMiracleRoad;
import dev.lhkongyu.lhmiracleroad.abnormal.capability.AbnormalProvider;
import dev.lhkongyu.lhmiracleroad.compat.IronsSpellbooksCompat;
import dev.lhkongyu.lhmiracleroad.capability.PlayerCurioProvider;
import dev.lhkongyu.lhmiracleroad.capability.PlayerOccupationAttributeProvider;
import dev.lhkongyu.lhmiracleroad.command.GetPlayerOccupationLevelCommand;
import dev.lhkongyu.lhmiracleroad.config.ShowGuiAttributeConfig;
import dev.lhkongyu.lhmiracleroad.config.SoulItemConfig;
import dev.lhkongyu.lhmiracleroad.config.curio.CurioConfig;
import dev.lhkongyu.lhmiracleroad.config.initItem.InitItemConfig;
import dev.lhkongyu.lhmiracleroad.config.occupation.OccupationConfig;
import dev.lhkongyu.lhmiracleroad.config.punishment.PunishmentConfig;
import dev.lhkongyu.lhmiracleroad.config.strengthen.StrengthenConfig;
import dev.lhkongyu.lhmiracleroad.config.strengthen.WeaponTypeConfig;
import dev.lhkongyu.lhmiracleroad.tool.data.SynchronizationData;
import dev.lhkongyu.lhmiracleroad.items.trophy.TrophyManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.OnDatapackSyncEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;

/**
 * register event 注册事件
 */
@Mod.EventBusSubscriber(modid = LHMiracleRoad.MODID,bus = Mod.EventBusSubscriber.Bus.FORGE)
public class RegisterEvent {

    /**
     * 注册能力事件
     * @param event
     */
    @SubscribeEvent
    public static void registerCapability(RegisterCapabilitiesEvent event){
        event.register(PlayerOccupationAttributeProvider.class);
    }


    /**
     * 设置实体能力事件
     * @param event
     */
    @SubscribeEvent
    public static void setUpEntityCapabilitiesEvent(AttachCapabilitiesEvent<Entity> event){
        if (event.getObject() instanceof  Player){
            event.addCapability(new ResourceLocation(LHMiracleRoad.MODID, "player_occupation_attribute"),new PlayerOccupationAttributeProvider());
            event.addCapability(new ResourceLocation(LHMiracleRoad.MODID, "player_curio_provider"),new PlayerCurioProvider());
        }

        if (event.getObject() instanceof LivingEntity) {
            event.addCapability(new ResourceLocation(LHMiracleRoad.MODID, "abnormal"), new AbnormalProvider());
        }
    }

    /**
     * 注册指令
     * @param event
     */
    @SubscribeEvent
    public static void registerCommand(RegisterCommandsEvent event){
        GetPlayerOccupationLevelCommand.register(event.getDispatcher());
    }

    /**
     * 同步数据包事件
     * @param event
     */
    @SubscribeEvent
    public static void onDataPackSync(final OnDatapackSyncEvent event) {
        if (event.getPlayer() != null) {
            SynchronizationData.synchronization(event.getPlayer());
        } else {
            event.getPlayerList().getPlayers().forEach(SynchronizationData::synchronization);
        }
    }

    @Mod.EventBusSubscriber(bus = Mod.EventBusSubscriber.Bus.MOD)
    private static class ModRegisterEvent {

        @SubscribeEvent
        public static void onCommonSetup(FMLCommonSetupEvent event) {
            TrophyManager.load();
            StrengthenConfig.load();
            WeaponTypeConfig.load();
            SoulItemConfig.load();
            CurioConfig.load();
            ShowGuiAttributeConfig.load();
            OccupationConfig.load();
            InitItemConfig.load();
            PunishmentConfig.load();
            IronsSpellbooksCompat.register();
        }
    }

}
