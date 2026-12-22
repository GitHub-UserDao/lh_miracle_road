package dev.lhkongyu.lhmiracleroad.items.curio.talisman;

import com.google.common.collect.Multimap;
import dev.lhkongyu.lhweaponstrengthen.attributes.LHWeaponStrengthenAttributes;
import dev.lhkongyu.lhmiracleroad.config.curio.CurioConfig.Stat;
import dev.lhkongyu.lhmiracleroad.items.curio.TalismanItem;
import dev.lhkongyu.lhmiracleroad.tool.LHMiracleRoadTool;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;

import java.util.*;

public class BigShieldTalisman extends TalismanItem {

    public static final double DAMAGE_REDUCTION = .3;

    private static final UUID MODIFIER_ID = UUID.fromString("5949d5b2-0626-195d-984a-8929510d1a0d");

    public BigShieldTalisman(Properties properties, Multimap<Attribute, AttributeModifier> defaultModifiers) {
        super(properties, defaultModifiers);
    }

    @Override
    public void onEquip(SlotContext slotContext, ItemStack prevStack, ItemStack stack) {
        LivingEntity entity = slotContext.entity();

        Optional<ICuriosItemHandler> iCurioOptional = CuriosApi.getCuriosInventory(entity).resolve();
        if (iCurioOptional.isEmpty()) return;
        ICuriosItemHandler iCuriosItemHandler = iCurioOptional.get();
        Map<String, ICurioStacksHandler> iCurioStacksHandlerMap = iCuriosItemHandler.getCurios();
        int count = 0;
        for (String key:iCurioStacksHandlerMap.keySet()){
            for (int i = 0; i < iCurioStacksHandlerMap.get(key).getSlots(); i++) {
                ItemStack itemStack = iCurioStacksHandlerMap.get(key).getStacks().getStackInSlot(i);
                if (itemStack.getDescriptionId().equals(stack.getDescriptionId())){
                    count++;
                }
            }
        }
        if (count == 1) applyModifier(entity, false);
    }

    @Override
    public void onUnequip(SlotContext slotContext, ItemStack newStack, ItemStack stack) {
        LivingEntity entity = slotContext.entity();
        Optional<ICuriosItemHandler> iCurioOptional = CuriosApi.getCuriosInventory(entity).resolve();
        if (iCurioOptional.isEmpty()) return;
        ICuriosItemHandler iCuriosItemHandler = iCurioOptional.get();
        Map<String, ICurioStacksHandler> iCurioStacksHandlerMap = iCuriosItemHandler.getCurios();
        int count = 0;
        for (String key:iCurioStacksHandlerMap.keySet()){
            for (int i = 0; i < iCurioStacksHandlerMap.get(key).getSlots(); i++) {
                ItemStack itemStack = iCurioStacksHandlerMap.get(key).getStacks().getStackInSlot(i);
                if (itemStack.getDescriptionId().equals(stack.getDescriptionId())){
                    count++;
                }
            }
        }

        if (count == 0){
            var attribute = entity.getAttribute(LHWeaponStrengthenAttributes.DAMAGE_REDUCTION);
            if (attribute != null) attribute.removeModifier(MODIFIER_ID);
        }
    }

    public static void refreshModifier(LivingEntity entity) {
        applyModifier(entity, true);
    }

    private static void applyModifier(LivingEntity entity, boolean onlyIfPresent) {
        var attribute = entity.getAttribute(LHWeaponStrengthenAttributes.DAMAGE_REDUCTION);
        if (attribute == null) return;
        AttributeModifier current = attribute.getModifier(MODIFIER_ID);
        if (onlyIfPresent && current == null) return;
        double amount = Stat.BIG_SHIELD_TALISMAN_DAMAGE_REDUCTION.amount(entity.level().isClientSide);
        if (current != null) {
            if (current.getAmount() == amount) return;
            attribute.removeModifier(current);
        }
        attribute.addTransientModifier(new AttributeModifier(MODIFIER_ID, "", amount, AttributeModifier.Operation.MULTIPLY_TOTAL));
    }

    /**
     *
     * @param stack
     * @param pLevel
     * @param lines
     * @param pIsAdvanced
     */
    @Override
    public void appendHoverText(ItemStack stack, Level pLevel, List<Component> lines, TooltipFlag pIsAdvanced) {
        super.appendHoverText(stack, pLevel, lines, pIsAdvanced);
        Item item = stack.getItem();
        Font font = Minecraft.getInstance().font;
        int baseMaxWidth = font.width("K");

        MutableComponent detailsA = Component.translatable(item.getDescriptionId() + ".tooltip.details.1");
        List<String> strings = LHMiracleRoadTool.baseTextWidthSplitText(font,detailsA,baseMaxWidth * 32,0,0);
        for (String string : strings){
            lines.add(Component.literal(string));
        }
        MutableComponent detailsB = Component.translatable(item.getDescriptionId() + ".tooltip.details.2");
        strings = LHMiracleRoadTool.baseTextWidthSplitText(font,detailsB,baseMaxWidth * 32,0,0);
        for (String string : strings){
            lines.add(Component.literal(string).withStyle(ChatFormatting.YELLOW));
        }

        MutableComponent detailsC = Component.translatable(item.getDescriptionId() + ".tooltip.details.3");
        strings = LHMiracleRoadTool.baseTextWidthSplitText(font,detailsC,baseMaxWidth * 32,0,0);
        for (String string : strings){
            lines.add(Component.literal(string).withStyle(ChatFormatting.RED));
        }
    }
}
