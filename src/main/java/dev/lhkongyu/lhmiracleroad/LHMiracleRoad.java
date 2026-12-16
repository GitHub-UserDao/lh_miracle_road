package dev.lhkongyu.lhmiracleroad;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.logging.LogUtils;
import dev.lhkongyu.lhmiracleroad.abnormal.sync.AbnormalNetwork;
import dev.lhkongyu.lhmiracleroad.attributes.LHMiracleRoadAttributes;
import dev.lhkongyu.lhmiracleroad.client.screen.weaponPodium.WeaponPodiumScreen;
import dev.lhkongyu.lhmiracleroad.config.LHMiracleRoadConfig;
import dev.lhkongyu.lhmiracleroad.config.editor.ForgeTomlConfigEditor;
import net.minecraftforge.fml.loading.FMLPaths;
import dev.lhkongyu.lhmiracleroad.generator.RegistryDataGenerator;
import dev.lhkongyu.lhmiracleroad.registry.*;
import dev.lhkongyu.lhmiracleroad.packet.PlayerChannel;
import dev.lhkongyu.lhmiracleroad.client.shaders.LHInternalShaders;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.DataGenerator;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.common.data.ExistingFileHelper;
import net.minecraftforge.data.event.GatherDataEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

import java.io.IOException;
import java.util.concurrent.CompletableFuture;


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
        AbnormalNetwork.register();
        LHMiracleRoadAttributes.register();

        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        bus.addListener(LHMiracleRoadAttributes::registerPlayerAttribute);
        ItemsRegistry.register(bus);
        BlockRegistry.register(bus);
        MenuRegistry.register(bus);
        EnchantmentRegistry.register(bus);
        TabsRegistry.register(bus);
        EffectRegistry.register(bus);
        EntityRegistry.register(bus);
        ParticleRegistry.register(bus);
        SoundRegistry.register(bus);
        LootRegistry.registerModifiers(bus);

        bus.addListener(this::registerShaders);
        bus.addListener(this::clientSetup);
    }

    private void registerShaders(final RegisterShadersEvent e) {
        try {
            e.registerShader(new ShaderInstance(e.getResourceProvider(), new ResourceLocation(MODID, "rendertype_magic"), DefaultVertexFormat.NEW_ENTITY), LHInternalShaders::setRenderTypeMagic);
            e.registerShader(new ShaderInstance(e.getResourceProvider(), new ResourceLocation(MODID, "rendertype_item_outline"), DefaultVertexFormat.NEW_ENTITY), LHInternalShaders::setRenderTypeItemOutline);
            e.registerShader(new ShaderInstance(e.getResourceProvider(), new ResourceLocation(MODID, "gui_dust_border"),
                    DefaultVertexFormat.POSITION_COLOR_TEX), LHInternalShaders::setGuiDustBorder);
            e.registerShader(new ShaderInstance(e.getResourceProvider(), new ResourceLocation(MODID, "rendertype_powder"),
                    DefaultVertexFormat.NEW_ENTITY), LHInternalShaders::setPowder);
            e.registerShader(new ShaderInstance(e.getResourceProvider(), new ResourceLocation(MODID, "powder_rim_mask"),
                    DefaultVertexFormat.POSITION_TEX), LHInternalShaders::setPowderMask);
            e.registerShader(new ShaderInstance(e.getResourceProvider(), new ResourceLocation(MODID, "powder_rim_distance"),
                    DefaultVertexFormat.POSITION), LHInternalShaders::setPowderDistance);
            e.registerShader(new ShaderInstance(e.getResourceProvider(), new ResourceLocation(MODID, "powder_rim"),
                    DefaultVertexFormat.POSITION), LHInternalShaders::setPowderRim);
        } catch (IOException exception) {
            exception.printStackTrace();
        }
    }

    @SubscribeEvent
    public static void gatherData(GatherDataEvent event) {
        DataGenerator generator = event.getGenerator();
        PackOutput output = event.getGenerator().getPackOutput();
        CompletableFuture<HolderLookup.Provider> provider = event.getLookupProvider();
        ExistingFileHelper helper = event.getExistingFileHelper();

        RegistryDataGenerator.addProviders(event.includeServer(), generator, output, provider, helper);
    }

    @SuppressWarnings("removal")
    private void clientSetup(final FMLClientSetupEvent e) {
        MenuScreens.register(MenuRegistry.WEAPON_PODIUM_MENU.get(), WeaponPodiumScreen::new);
    }
}
