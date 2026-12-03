package dev.lhkongyu.lhmiracleroad.registry;

import dev.lhkongyu.lhmiracleroad.LHMiracleRoad;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class SoundRegistry {
    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, LHMiracleRoad.MODID);

    public static final RegistryObject<SoundEvent> SOUL_CRUSH = SOUNDS.register("item.soul_crush",
            () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(LHMiracleRoad.MODID, "item.soul_crush")));
    public static final RegistryObject<SoundEvent> SOUL_CRUSH_FAIL = SOUNDS.register("item.soul_crush_fail",
            () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(LHMiracleRoad.MODID, "item.soul_crush_fail")));

    private SoundRegistry() {}

    public static void register(IEventBus modBus) {
        SOUNDS.register(modBus);
    }
}
