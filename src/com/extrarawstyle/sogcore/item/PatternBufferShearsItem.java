package com.extrarawstyle.sogcore.item;

import appeng.api.inventories.InternalInventory;
import com.gregtechceu.gtceu.api.blockentity.MetaMachineBlockEntity;
import com.gregtechceu.gtceu.api.machine.MetaMachine;
import com.gregtechceu.gtceu.api.machine.trait.NotifiableFluidTank;
import com.gregtechceu.gtceu.api.machine.trait.NotifiableItemStackHandler;
import com.gregtechceu.gtceu.integration.ae2.machine.MEPatternBufferPartMachine;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.registries.ForgeRegistries;
import net.neganote.gtutilities.integration.ae2.machine.ExpandedPatternBufferPartMachine;

/**
 * Pattern Buffer Shears: sneak + right-click cuts all patterns and item/fluid catalysts from a
 * pattern buffer host into the tool; normal right-click pastes into empty target slots only.
 * Only gtceu:me_pattern_buffer and gtmutils:expanded_me_pattern_buffer are valid targets (no proxies).
 */
public final class PatternBufferShearsItem extends Item {
    private static final String TAG_KEY = "PatternShears";
    private static final String KEY_PATTERNS = "Patterns";
    private static final String KEY_ITEMS = "ItemCatalysts";
    private static final String KEY_FLUIDS = "FluidCatalysts";

    private static final String PREFIX = "item.sog_enhanced_core.pattern_buffer_shears.";
    private static final String MSG_PREFIX = "sog_enhanced_core.msg.pattern_shears.";

    public PatternBufferShearsItem() {
        super(new Item.Properties().m_41487_(1));
    }

    /** Blocks vanilla/Forge useOn after RightClickBlock event; the cut/paste runs in PatternBufferShearsEvents. */
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        if (isBufferBlock(context.m_43725_().m_8055_(context.m_8083_()).m_60734_())) {
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    @Override
    public void m_7373_(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        super.m_7373_(stack, level, tooltip, flag);
        Data data = load(stack);
        if (data.isEmpty()) {
            tooltip.add(Component.m_237115_(PREFIX + "tooltip.empty").m_130940_(ChatFormatting.GRAY));
        } else {
            tooltip.add(Component.m_237110_(PREFIX + "tooltip.data",
                    data.patternCount(), data.itemCount(), data.fluidMb()).m_130940_(ChatFormatting.AQUA));
        }
        tooltip.add(Component.m_237115_(PREFIX + "tooltip.usage").m_130940_(ChatFormatting.GRAY));
    }

    static boolean isBufferBlock(Block block) {
        ResourceLocation key = ForgeRegistries.BLOCKS.getKey(block);
        if (key == null) return false;
        String ns = key.m_135827_();
        String path = key.m_135815_();
        return ("gtceu".equals(ns) && "me_pattern_buffer".equals(path))
                || ("gtmutils".equals(ns) && "expanded_me_pattern_buffer".equals(path));
    }

    public static InteractionResult handleUseOn(Player player, Level level, BlockPos pos, ItemStack tool) {
        if (!isBufferBlock(level.m_8055_(pos).m_60734_())) {
            if (!level.m_5776_()) msg(player, "not_target", ChatFormatting.RED);
            return InteractionResult.SUCCESS;
        }
        if (level.m_5776_()) {
            return InteractionResult.SUCCESS;
        }

        BlockEntity be = level.m_7702_(pos);
        if (!(be instanceof MetaMachineBlockEntity mbe)) {
            msg(player, "not_target", ChatFormatting.RED);
            return InteractionResult.SUCCESS;
        }
        MetaMachine machine = mbe.getMetaMachine();
        if (!(machine instanceof MEPatternBufferPartMachine) && !(machine instanceof ExpandedPatternBufferPartMachine)) {
            msg(player, "not_target", ChatFormatting.RED);
            return InteractionResult.SUCCESS;
        }

        boolean sneak = player.m_20089_() == Pose.CROUCHING;
        if (sneak) {
            cutFrom(machine, tool, player);
        } else {
            pasteInto(machine, tool, player);
        }
        be.m_6596_();
        machine.markDirty();
        return InteractionResult.SUCCESS;
    }

    private static void cutFrom(MetaMachine machine, ItemStack tool, Player player) {
        if (!load(tool).isEmpty()) {
            msg(player, "tool_not_empty", ChatFormatting.GOLD);
            return;
        }

        InternalInventory patterns = patternInv(machine);
        NotifiableItemStackHandler items = itemInv(machine);
        NotifiableFluidTank fluids = fluidInv(machine);
        if (patterns == null || items == null || fluids == null) {
            msg(player, "not_target", ChatFormatting.RED);
            return;
        }

        Data data = new Data();
        for (int i = 0; i < patterns.size(); i++) {
            ItemStack cur = patterns.getStackInSlot(i);
            if (cur != null && !cur.m_41619_()) {
                ItemStack extracted = patterns.extractItem(i, cur.m_41613_(), false);
                if (extracted != null && !extracted.m_41619_()) {
                    data.patterns.add(data.patterns.size(), extracted.m_41739_(new CompoundTag()));
                }
            }
        }
        if (data.patterns.isEmpty()) {
            msg(player, "source_empty", ChatFormatting.RED);
            return;
        }

        for (int i = 0; i < items.getSlots(); i++) {
            ItemStack s = items.getStackInSlot(i);
            if (s != null && !s.m_41619_()) {
                data.items.add(data.items.size(), s.m_41739_(new CompoundTag()));
                items.setStackInSlot(i, ItemStack.f_41583_);
            }
        }
        items.onContentsChanged();

        for (int i = 0; i < fluids.getTanks(); i++) {
            FluidStack fs = fluids.getFluidInTank(i);
            if (fs != null && !fs.isEmpty()) {
                FluidStack drained = fluids.drain(i, IFluidHandler.FluidAction.EXECUTE);
                if (drained != null && !drained.isEmpty()) {
                    data.fluids.add(data.fluids.size(), drained.writeToNBT(new CompoundTag()));
                }
            }
        }
        fluids.onContentsChanged();

        save(tool, data);
        player.m_5661_(Component.m_237110_(MSG_PREFIX + "cut_ok",
                data.patternCount(), data.itemCount(), data.fluidMb()).m_130940_(ChatFormatting.GREEN), false);
    }

    private static void pasteInto(MetaMachine machine, ItemStack tool, Player player) {
        Data data = load(tool);
        if (data.isEmpty()) {
            msg(player, "tool_empty", ChatFormatting.RED);
            return;
        }

        InternalInventory patterns = patternInv(machine);
        NotifiableItemStackHandler items = itemInv(machine);
        NotifiableFluidTank fluids = fluidInv(machine);
        if (patterns == null || items == null || fluids == null) {
            msg(player, "not_target", ChatFormatting.RED);
            return;
        }

        ListTag remainingPat = new ListTag();
        ListTag remainingItems = new ListTag();
        ListTag remainingFluids = new ListTag();

        for (int idx = 0; idx < data.patterns.size(); idx++) {
            ItemStack ps = ItemStack.m_41712_(data.patterns.m_128728_(idx));
            int target = firstEmptyPatternSlot(patterns);
            if (target >= 0) {
                patterns.setItemDirect(target, ps.m_41777_());
            } else {
                remainingPat.add(remainingPat.size(), ps.m_41739_(new CompoundTag()));
            }
        }

        for (int idx = 0; idx < data.items.size(); idx++) {
            ItemStack is = ItemStack.m_41712_(data.items.m_128728_(idx));
            int target = -1;
            for (int s = 0; s < items.getSlots(); s++) {
                ItemStack cur = items.getStackInSlot(s);
                if (cur == null || cur.m_41619_()) {
                    target = s;
                    break;
                }
            }
            if (target >= 0) {
                items.setStackInSlot(target, is.m_41777_());
            } else {
                remainingItems.add(remainingItems.size(), is.m_41739_(new CompoundTag()));
            }
        }
        items.onContentsChanged();

        for (int idx = 0; idx < data.fluids.size(); idx++) {
            FluidStack fs = FluidStack.loadFluidStackFromNBT(data.fluids.m_128728_(idx));
            if (fs == null || fs.isEmpty()) continue;
            FluidStack left = fs.copy();
            // Pass 1: empty tanks (or matching fluid); Pass 2: merge into same-fluid tanks with space.
            for (int pass = 0; pass < 2 && left.getAmount() > 0; pass++) {
                for (int t = 0; t < fluids.getTanks() && left.getAmount() > 0; t++) {
                    FluidStack cur = fluids.getFluidInTank(t);
                    boolean empty = (cur == null || cur.isEmpty());
                    boolean match = !empty && cur.isFluidEqual(left);
                    if (!fluids.isFluidValid(t, left) && empty) continue;
                    if ((pass == 0 && (empty || match)) || (pass == 1 && match)) {
                        int cap = fluids.getTankCapacity(t);
                        int space = empty ? cap : Math.max(0, cap - cur.getAmount());
                        if (space <= 0) continue;
                        FluidStack chunk = left.copy();
                        chunk.setAmount(Math.min(space, left.getAmount()));
                        int accepted = fluids.getStorages()[t].fill(chunk, IFluidHandler.FluidAction.EXECUTE);
                        if (accepted > 0) left.setAmount(left.getAmount() - accepted);
                    }
                }
            }
            if (left.getAmount() > 0) {
                remainingFluids.add(remainingFluids.size(), left.writeToNBT(new CompoundTag()));
            }
        }
        fluids.onContentsChanged();

        Data rem = new Data(remainingPat, remainingItems, remainingFluids);
        if (rem.isEmpty()) {
            clearTool(tool);
            player.m_5661_(Component.m_237115_(MSG_PREFIX + "paste_ok").m_130940_(ChatFormatting.GREEN), false);
        } else {
            save(tool, rem);
            player.m_5661_(Component.m_237110_(MSG_PREFIX + "paste_partial",
                    rem.patternCount(), rem.itemCount(), rem.fluidMb()).m_130940_(ChatFormatting.GOLD), false);
        }
    }

    private static int firstEmptyPatternSlot(InternalInventory inv) {
        for (int i = 0; i < inv.size(); i++) {
            ItemStack cur = inv.getStackInSlot(i);
            if (cur == null || cur.m_41619_()) return i;
        }
        return -1;
    }

    private static InternalInventory patternInv(MetaMachine m) {
        return m instanceof MEPatternBufferPartMachine gt ? gt.getTerminalPatternInventory()
                : m instanceof ExpandedPatternBufferPartMachine ex ? ex.getTerminalPatternInventory() : null;
    }

    private static NotifiableItemStackHandler itemInv(MetaMachine m) {
        return m instanceof MEPatternBufferPartMachine gt ? gt.getShareInventory()
                : m instanceof ExpandedPatternBufferPartMachine ex ? ex.getShareInventory() : null;
    }

    private static NotifiableFluidTank fluidInv(MetaMachine m) {
        return m instanceof MEPatternBufferPartMachine gt ? gt.getShareTank()
                : m instanceof ExpandedPatternBufferPartMachine ex ? ex.getShareTank() : null;
    }

    private static void msg(Player player, String key, ChatFormatting color) {
        player.m_5661_(Component.m_237115_(MSG_PREFIX + key).m_130940_(color), false);
    }

    private static Data load(ItemStack tool) {
        CompoundTag root = tool.m_41783_();
        if (root != null && root.m_128441_(TAG_KEY)) {
            return Data.read(root.m_128469_(TAG_KEY));
        }
        return new Data();
    }

    private static void save(ItemStack tool, Data data) {
        tool.m_41784_().m_128365_(TAG_KEY, data.write());
    }

    private static void clearTool(ItemStack tool) {
        CompoundTag root = tool.m_41783_();
        if (root != null) {
            root.m_128473_(TAG_KEY);
            if (root.m_128431_().isEmpty()) tool.m_41751_(null);
        }
    }

    /** Pure NBT data container for the three stored lists. */
    static final class Data {
        final ListTag patterns;
        final ListTag items;
        final ListTag fluids;

        Data() {
            this(new ListTag(), new ListTag(), new ListTag());
        }

        Data(ListTag patterns, ListTag items, ListTag fluids) {
            this.patterns = patterns;
            this.items = items;
            this.fluids = fluids;
        }

        boolean isEmpty() {
            return patterns.size() == 0 && items.size() == 0 && fluids.size() == 0;
        }

        int patternCount() {
            return patterns.size();
        }

        int itemCount() {
            return items.size();
        }

        int fluidMb() {
            int sum = 0;
            for (int i = 0; i < fluids.size(); i++) {
                sum += fluids.m_128728_(i).m_128451_("Amount");
            }
            return sum;
        }

        CompoundTag write() {
            CompoundTag tag = new CompoundTag();
            tag.m_128365_(KEY_PATTERNS, patterns.m_6426_());
            tag.m_128365_(KEY_ITEMS, items.m_6426_());
            tag.m_128365_(KEY_FLUIDS, fluids.m_6426_());
            return tag;
        }

        static Data read(CompoundTag tag) {
            return new Data(tag.m_128437_(KEY_PATTERNS, 10),
                    tag.m_128437_(KEY_ITEMS, 10),
                    tag.m_128437_(KEY_FLUIDS, 10));
        }
    }
}
