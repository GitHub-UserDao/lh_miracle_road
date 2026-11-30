package dev.lhkongyu.lhmiracleroad.registry;

import com.mojang.serialization.Codec;
import dev.lhkongyu.lhmiracleroad.LHMiracleRoad;
import dev.lhkongyu.lhmiracleroad.data.loot.RandomizeCurioEnhance;
import dev.lhkongyu.lhmiracleroad.data.loot.RandomizeEquipmentLoot;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctionType;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class LootRegistry {

    public static final DeferredRegister<LootItemFunctionType> LOOT_FUNCTIONS = DeferredRegister.create(Registries.LOOT_FUNCTION_TYPE, LHMiracleRoad.MODID);

    public static final RegistryObject<LootItemFunctionType> RANDOMIZE_CURIO_ENHANCE = LOOT_FUNCTIONS.register("randomize_curio_enhance",
            () -> new LootItemFunctionType(new RandomizeCurioEnhance.Serializer()));

    private static final DeferredRegister<Codec<? extends IGlobalLootModifier>> LOOT_MODIFIERS =
            DeferredRegister.create(ForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, LHMiracleRoad.MODID);

    static {
        LOOT_MODIFIERS.register("randomize_equipment", () -> RandomizeEquipmentLoot.CODEC);
    }

    public static void register(IEventBus eventBus) {
        LOOT_FUNCTIONS.register(eventBus);
    }

    public static void registerModifiers(IEventBus eventBus) {
        LOOT_MODIFIERS.register(eventBus);
    }
}
