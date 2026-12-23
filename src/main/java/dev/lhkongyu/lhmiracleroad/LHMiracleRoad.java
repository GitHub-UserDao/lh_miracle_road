package dev.lhkongyu.lhmiracleroad;

import dev.lhkongyu.lhweaponstrengthen.api.*;


import dev.lhkongyu.lhmiracleroad.integration.RoadIntegration;

import com.mojang.logging.LogUtils;
import dev.lhkongyu.lhmiracleroad.config.LHMiracleRoadConfig;
import dev.lhkongyu.lhmiracleroad.config.editor.ForgeTomlConfigEditor;
import net.minecraftforge.fml.loading.FMLPaths;
import dev.lhkongyu.lhmiracleroad.registry.*;
import dev.lhkongyu.lhmiracleroad.packet.PlayerChannel;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

@Mod(LHMiracleRoad.MODID)
@Mod.EventBusSubscriber(modid = LHMiracleRoad.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public class LHMiracleRoad
{

    public static final String MODID = "lhmiracleroad";
    public static final Logger LOGGER = LogUtils.getLogger();

    public LHMiracleRoad()
    {
        ForgeTomlConfigEditor.migrateLootSettings(FMLPaths.CONFIGDIR.get());
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, LHMiracleRoadConfig.COMMON_SPEC);
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, LHMiracleRoadConfig.CLIENT_SPEC);
        PlayerChannel.register();
        ConfigModules.register(MODID, "itemGroup.lhmiracleroad.items", dev.lhkongyu.lhmiracleroad.config.editor.ConfigEditorService::open);
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ItemsRegistry.register(bus);
        TabsRegistry.register(bus);
        EffectRegistry.register(bus);
        EntityRegistry.register(bus);
        LootRegistry.register(bus);
        RoadIntegration.register();
    }
}
