package dev.lhkongyu.lhmiracleroad.client.screen.weaponPodium;

import com.mojang.datafixers.util.Pair;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import dev.lhkongyu.lhmiracleroad.config.strengthen.StrengthenConfig;
import dev.lhkongyu.lhmiracleroad.items.gem.AttributeGem;
import dev.lhkongyu.lhmiracleroad.items.gem.StrengthenGem;
import dev.lhkongyu.lhmiracleroad.registry.BlockRegistry;
import dev.lhkongyu.lhmiracleroad.registry.ItemsRegistry;
import dev.lhkongyu.lhmiracleroad.registry.MenuRegistry;
import dev.lhkongyu.lhmiracleroad.registry.TagsRegistry;
import dev.lhkongyu.lhmiracleroad.tool.GemTool;
import dev.lhkongyu.lhmiracleroad.tool.EquipmentLevelBonus;
import dev.lhkongyu.lhmiracleroad.data.loot.LootEquipmentUpgrades;
import net.minecraft.world.inventory.ClickType;
import dev.lhkongyu.lhmiracleroad.tool.LHMiracleRoadTool;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.ItemCombinerMenu;
import net.minecraft.world.inventory.ItemCombinerMenuSlotDefinition;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

public class WeaponPodiumMenu extends ItemCombinerMenu {
    private final int equipmentStart;
    private static final int FRAME_BOTTOM = 137;
    private static final int FRAME_SIZE = 18;

    private boolean runestoneReady;
    public WeaponPodiumMenu(int pContainerId, Inventory inventory, ContainerLevelAccess containerLevelAccess) {
        super(MenuRegistry.WEAPON_PODIUM_MENU.get(), pContainerId, inventory, containerLevelAccess);
        equipmentStart = slots.size();
        int armor = InventoryMenu.ARMOR_SLOT_START;
        addEquipmentSlot(armor, -FRAME_SIZE, 3);
        addEquipmentSlot(armor + 1, -FRAME_SIZE, 2);
        addEquipmentSlot(InventoryMenu.SHIELD_SLOT, -FRAME_SIZE, 1);
        addEquipmentSlot(armor + 2, 176, 2);
        addEquipmentSlot(armor + 3, 176, 1);
    }

    // 直接绑定玩家背包，沿用原版装备槽的穿戴限制、绑定诅咒和装备回调。
    private void addEquipmentSlot(int inventoryMenuIndex, int frameX, int rowFromBottom) {
        Slot original = player.inventoryMenu.getSlot(inventoryMenuIndex);
        int frameY = FRAME_BOTTOM - rowFromBottom * FRAME_SIZE;
        addSlot(new Slot(original.container, original.getContainerSlot(), frameX + 1, frameY + 1) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return original.mayPlace(stack);
            }

            @Override
            public boolean mayPickup(Player actor) {
                return original.mayPickup(actor);
            }

            @Override
            public int getMaxStackSize() {
                return original.getMaxStackSize();
            }

            @Override
            public void setByPlayer(ItemStack stack) {
                original.setByPlayer(stack);
            }

            @Override
            public Pair<ResourceLocation, ResourceLocation> getNoItemIcon() {
                return original.getNoItemIcon();
            }
        });
    }

    List<Slot> equipmentSlots() {
        return slots.subList(equipmentStart, equipmentStart + 5);
    }

    @Override
    public ItemStack quickMoveStack(Player actor, int index) {
        if (index < equipmentStart) return super.quickMoveStack(actor, index);
        Slot source = getSlot(index);
        if (!source.hasItem() || !source.mayPickup(actor)) return ItemStack.EMPTY;
        ItemStack stack = source.getItem();
        ItemStack before = stack.copy();
        // 优先送入强化台，输入槽不匹配或已满时退回背包。
        if (!moveItemStackTo(stack, 0, getResultSlot(), false)
                && !moveItemStackTo(stack, getResultSlot() + 1, equipmentStart, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) source.setByPlayer(ItemStack.EMPTY);
        else source.setChanged();
        source.onTake(actor, stack);
        return before;
    }

    private final List<ItemStack> additionalDrops = new ArrayList<>();

    public WeaponPodiumMenu(int pContainerId, Inventory inventory, FriendlyByteBuf extraData) {
        this(pContainerId, inventory, ContainerLevelAccess.NULL);
    }

    private WeaponPodiumError error = WeaponPodiumError.NONE;

    private int soutCount = 0;

    public WeaponPodiumError getError() {
        return error;
    }

    public int getSoutCount() {
        return soutCount;
    }

    @Override
    protected boolean mayPickup(Player pPlayer, boolean pHasStack) {
        return true;
    }

    @Override
    protected void onTake(Player player, ItemStack itemStack) {
        ItemStack sword =inputSlots.getItem(0);

        ItemStack gem = inputSlots.getItem(1);

        if (gem.is(ItemsRegistry.MYSTERIOUS_RUNESTONE.get())) {
            gem.shrink(1);
        } else if (gem.is(TagsRegistry.STRENGTHEN_GEM)) {
            CompoundTag tag = sword.getOrCreateTag().getCompound("lh_gem");
            int strengthenLV = tag.getInt("strengthen_lv");

            Integer needed = StrengthenGem.getStrengthenGemCount(gem, strengthenLV);
            if (needed !=null) gem.shrink(needed);
            else gem.shrink(1);
        }

        sword.shrink(1);
        ItemStack hammer = inputSlots.getItem(2);
        hammer.hurtAndBreak(200, player, p -> p.broadcastBreakEvent(player.getUsedItemHand()));

        if (soutCount > 0){
            GemTool.deductSoul(player,soutCount);
        }

        this.access.execute((level, pos) -> {
            level.playSound(null, pos, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, .8f, 1f);
            additionalDrops.forEach(stack -> {
                if (!stack.isEmpty()) {
                    level.addFreshEntity(new ItemEntity(level, pos.getX() + .5, pos.getY() + 1, pos.getZ() + .5, stack));
                }
            });
            additionalDrops.clear();

        });
        createResult();
    }

    @Override
    protected boolean isValidBlock(BlockState pState) {
        return pState.is(BlockRegistry.WEAPON_PODIUM.get());
    }

    @Override
    public void createResult() {
        runestoneReady = false;
        ItemStack result = ItemStack.EMPTY;
        this.additionalDrops.clear();
        ItemStack baseItemStack = inputSlots.getItem(0);
        ItemStack gemItemStack = inputSlots.getItem(1);
        ItemStack hammerItemStack = inputSlots.getItem(2);
        error = WeaponPodiumError.NONE;
        soutCount = 0;
        if (baseItemStack.isEmpty() || gemItemStack.isEmpty() || hammerItemStack.isEmpty()){
            resultSlots.setItem(0, ItemStack.EMPTY);
            return;
        }
        if (gemItemStack.is(ItemsRegistry.MYSTERIOUS_RUNESTONE.get()) || gemItemStack.is(ItemsRegistry.WHETSTONE.get())) {
            createStoneResult(baseItemStack, gemItemStack, hammerItemStack);
            return;
        }
        if (gemItemStack.is(TagsRegistry.GEM) && GemTool.hasFixedInfusion(baseItemStack)) {
            error = WeaponPodiumError.NOT_METAMORPHOSIS;
            resultSlots.setItem(0, ItemStack.EMPTY);
            return;
        }

        //判断重锤等级是否符合要求
        if (gemItemStack.is(TagsRegistry.GEM) && hammerItemStack.is(ItemsRegistry.HAMMER_IRON.get())) {
            error = WeaponPodiumError.HAMMER_LEVEL_LOW;
            resultSlots.setItem(0, ItemStack.EMPTY);
            return;
        }else if (gemItemStack.is(TagsRegistry.ADVANCED_GEM) && hammerItemStack.is(ItemsRegistry.HAMMER_NETHERITE.get())){
            error = WeaponPodiumError.HAMMER_LEVEL_LOW;
            resultSlots.setItem(0, ItemStack.EMPTY);
            return;
        }

        //根据宝石进行强化
        if (gemItemStack.is(TagsRegistry.STRENGTHEN_GEM)){
            CompoundTag tag = baseItemStack.getOrCreateTag().getCompound("lh_gem");
            int strengthenLV = tag.getInt("strengthen_lv");

            //判断强化等级是否超过最大等级
            if (strengthenLV >= StrengthenConfig.MAX_LEVEL) {
                error = WeaponPodiumError.MAX_LEVEL;
                resultSlots.setItem(0, ItemStack.EMPTY);
                return;
            }

            //判断强化宝石数量是否达标,并且判断是否需要更高级的强化宝石
            Integer needed = StrengthenGem.getStrengthenGemCount(gemItemStack, strengthenLV);
            int have = gemItemStack.getCount();
            if (needed == null){
                error = WeaponPodiumError.STRENGTHEN_LV_DEFICIENCY;
                resultSlots.setItem(0, ItemStack.EMPTY);
                return;
            }else if (have < needed) {
                error = WeaponPodiumError.GEM_NOT_ENOUGH;
                resultSlots.setItem(0, ItemStack.EMPTY);
                return;
            }

            //判断是否能进行强化
            if (!(LHMiracleRoadTool.itemIsWeaponsAndEquipmentAll(baseItemStack))) {
                error = WeaponPodiumError.NOT_STRENGTHEN;
                resultSlots.setItem(0, ItemStack.EMPTY);
                return;
            }

            soutCount = GemTool.getStrengthenGemSoulCount(strengthenLV);
            if (GemTool.isSoulSufficient(player,soutCount)){
                error = WeaponPodiumError.SOUL_NOT_SUFFICIENT;
                resultSlots.setItem(0, ItemStack.EMPTY);
                return;
            }

            result = StrengthenGem.strengthen(baseItemStack);
        }else if (gemItemStack.is(TagsRegistry.GEM)) {
            //判断是否属于武器
            if (!LHMiracleRoadTool.canInfuseWeapon(baseItemStack)) {
                error = WeaponPodiumError.NOT_METAMORPHOSIS;
                resultSlots.setItem(0, ItemStack.EMPTY);
                return;
            }

            // 已质变的武器不能再次质变。
            CompoundTag tag = baseItemStack.getOrCreateTag().getCompound("lh_gem");
            if (tag.contains("type")){
                error = WeaponPodiumError.REPEAT_METAMORPHOSIS;
                resultSlots.setItem(0, ItemStack.EMPTY);
                return;
            }

            soutCount = GemTool.getAttributeGemSoulCount(gemItemStack);
            if (GemTool.isSoulSufficient(player,soutCount)){
                error = WeaponPodiumError.SOUL_NOT_SUFFICIENT;
                resultSlots.setItem(0, ItemStack.EMPTY);
                return;
            }

            result = AttributeGem.attributeStrengthen(baseItemStack,gemItemStack);
        }else if (gemItemStack.is(ItemsRegistry.ANCIENT_CORE.get())){

            if (!baseItemStack.is(ItemsRegistry.HAMMER_NETHERITE.get())){
                error = WeaponPodiumError.HAMMER_NETHERITE;
                resultSlots.setItem(0, ItemStack.EMPTY);
                return;
            }

            soutCount = 5000;
            if (GemTool.isSoulSufficient(player,soutCount)){
                error = WeaponPodiumError.SOUL_NOT_SUFFICIENT;
                resultSlots.setItem(0, ItemStack.EMPTY);
                return;
            }
            result = new ItemStack(ItemsRegistry.HAMMER_ANCIENT.get());
            CompoundTag tag = baseItemStack.getTag();
            if (tag != null) {
                result.setTag(tag.copy()); // 复制 NBT
            }
        }

        resultSlots.setItem(0, result);
    }


    private void createStoneResult(ItemStack base, ItemStack stone, ItemStack hammer) {
        if (!LHMiracleRoadTool.itemIsWeaponsAndEquipmentAll(base)) {
            rejectStone(WeaponPodiumError.NOT_STRENGTHEN);
            return;
        }
        if (!hammer.is(ItemsRegistry.HAMMER_NETHERITE.get()) && !hammer.is(ItemsRegistry.HAMMER_ANCIENT.get())) {
            rejectStone(WeaponPodiumError.HAMMER_LEVEL_LOW);
            return;
        }
        boolean hasBonus = base.getTagElement(EquipmentLevelBonus.TAG) != null;
        if (stone.is(ItemsRegistry.MYSTERIOUS_RUNESTONE.get())) {
            if (hasBonus) {
                rejectStone(WeaponPodiumError.HAS_OCCUPATION_BONUS);
                return;
            }
            soutCount = 5000;
            if (GemTool.isSoulSufficient(player, soutCount)) {
                rejectStone(WeaponPodiumError.SOUL_NOT_SUFFICIENT);
                return;
            }
            // 等待点击时不在结果栏存放物品，客户端也不会收到真实词条。
            runestoneReady = true;
            resultSlots.setItem(0, ItemStack.EMPTY);
            return;
        }

        boolean removableInfusion = !GemTool.hasFixedInfusion(base) && !GemTool.getInfusion(base).isEmpty();
        if (!hasBonus && !removableInfusion) {
            rejectStone(WeaponPodiumError.NOTHING_TO_CLEAR);
            return;
        }
        ItemStack cleaned = base.copyWithCount(1);
        if (hasBonus) cleaned.removeTagKey(EquipmentLevelBonus.TAG);
        if (removableInfusion) cleaned.getOrCreateTagElement("lh_gem").remove("type");
        soutCount = GemTool.getAttributeGemSoulCount(stone);
        if (GemTool.isSoulSufficient(player, soutCount)) {
            rejectStone(WeaponPodiumError.SOUL_NOT_SUFFICIENT);
            return;
        }
        resultSlots.setItem(0, cleaned);
    }

    public boolean isRunestoneReady() {
        return runestoneReady;
    }

    @Override
    public void clicked(int slot, int button, ClickType type, Player actor) {
        // 打开界面后灵魂余额和强化配置仍可能改变，取出前在服务端重算。
        if (slot == getResultSlot() && !actor.level().isClientSide && inputSlots.getItem(1).is(TagsRegistry.STRENGTHEN_GEM)) {
            createResult();
            if (resultSlots.getItem(0).isEmpty()) return;
        }
        if (slot != getResultSlot() || !inputSlots.getItem(1).is(ItemsRegistry.MYSTERIOUS_RUNESTONE.get())) {
            super.clicked(slot, button, type, actor);
            return;
        }
        if (actor.level().isClientSide || !getCarried().isEmpty() || (button != 0 && button != 1)
                || (type != ClickType.PICKUP && type != ClickType.QUICK_MOVE)) return;

        // 服务端重新核对装备、重锤和符石。仅本次取出操作能看到抽取结果。
        createResult();
        if (!runestoneReady) return;
        ItemStack rolled = LootEquipmentUpgrades.rollOccupationBonus(inputSlots.getItem(0).copyWithCount(1),
                actor.getRandom(), actor.getLuck());
        if (rolled.getTagElement(EquipmentLevelBonus.TAG) == null) return;
        resultSlots.setItem(0, rolled);
        try {
            // 沿用原版取出和快速移动流程，只有成功取出才会调用 onTake。
            super.clicked(slot, button, type, actor);
        } finally {
            // 背包已满等情况下也不能留下可查看的词条。
            resultSlots.setItem(0, ItemStack.EMPTY);
        }
    }

    private void rejectStone(WeaponPodiumError reason) {
        error = reason;
        resultSlots.setItem(0, ItemStack.EMPTY);
    }

    @Override
    protected ItemCombinerMenuSlotDefinition createInputSlotDefinitions() {
        return ItemCombinerMenuSlotDefinition.create()
                .withSlot(0, 26, 40, LHMiracleRoadTool::itemIsWeaponsAndEquipmentAll)
                .withSlot(1, 75, 40,  stack -> stack.is(TagsRegistry.GEM) || stack.is(TagsRegistry.STRENGTHEN_GEM)
                        || stack.is(ItemsRegistry.MYSTERIOUS_RUNESTONE.get()) || stack.is(ItemsRegistry.ANCIENT_CORE.get()))
                .withSlot(2, 51, 20, stack -> stack.is(TagsRegistry.HAMMERS))
                .withResultSlot(3, 133, 40).build();
    }

    @Override
    public boolean canTakeItemForPickAll(ItemStack stack, Slot pSlot) {
        return pSlot.container != this.resultSlots && super.canTakeItemForPickAll(stack, pSlot);
    }
}
