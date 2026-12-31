import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.GenericStack;
import appeng.util.CraftingRecipeUtil;
import com.extrarawstyle.sogcore.circuit.*;
import com.gregtechceu.gtceu.api.capability.recipe.ItemRecipeCapability;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.content.Content;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.NonNullList;
import net.minecraft.core.DefaultedRegistryImpl;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.material.Fluid;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Offline regression for AE pattern universal-circuit conversion. Uses test fixtures for
 * Minecraft/AE2/EMI/GT types. Covers processing and crafting fills, original-recipe rules,
 * NBT/quantity/position preservation, self-cycle notification, toggles and player/save scope.
 */
public class CircuitTest {
    static final Fluid WATER = new Fluid();
    static final DefaultedRegistryImpl<Item> REGISTRY = BuiltInRegistries.IMPL;
    static final Item IV_CIRCUIT = circuitItem("gtceu", "iv_processor", "iv");
    static final Item LV_CIRCUIT = circuitItem("gtceu", "lv_processor", "lv");
    static final Item IV_UNIVERSAL = universal("iv");
    static final Item LV_UNIVERSAL = universal("lv");
    static final Item PLATE = item("gtceu", "steel_plate");
    static final Item CIRCUIT_ITEM = item("gtceu", "programmed_circuit");

    static Item item(String ns, String id) {
        Item item = new Item(new ResourceLocation(ns, id));
        REGISTRY.register(new ResourceLocation(ns, id), item);
        return item;
    }

    static Item circuitItem(String ns, String id, String tier) {
        Item item = item(ns, id);
        item.sec$tags.add(new TagKey<>(new ResourceLocation("gtceu", "circuits/" + tier)));
        return item;
    }

    static Item universal(String tier) {
        Item item = item("kubejs", tier + "_universal_circuit");
        item.sec$tags.add(new TagKey<>(new ResourceLocation("gtceu", "circuits/" + tier)));
        return item;
    }

    static void bindTags() {
        REGISTRY.bindTag("gtceu:circuits/iv", IV_CIRCUIT, IV_UNIVERSAL);
        REGISTRY.bindTag("gtceu:circuits/lv", LV_CIRCUIT, LV_UNIVERSAL);
    }

    static final class TestRecipe implements EmiRecipe {
        final List<EmiIngredient> inputs;
        final List<EmiStack> outputs;
        GTRecipe gtRecipe;
        TestRecipe(List<EmiIngredient> inputs, List<EmiStack> outputs) {
            this.inputs = inputs;
            this.outputs = outputs;
        }
        public List<EmiIngredient> getInputs() { return inputs; }
        public List<EmiStack> getOutputs() { return outputs; }
    }

    static final class VanillaCrafting implements Recipe<Object> {
        public ItemStack m_8043_(net.minecraft.core.RegistryAccess access) {
            return new ItemStack(PLATE);
        }
    }

    static List<EmiIngredient> inputs(EmiIngredient... values) {
        List<EmiIngredient> list = new ArrayList<>();
        for (EmiIngredient value : values) list.add(value);
        return list;
    }

    static EmiIngredient emiItems(Item... items) {
        List<EmiStack> list = new ArrayList<>();
        for (Item item : items) list.add(EmiStack.of(new ItemStack(item)));
        return () -> list;
    }

    static List<GenericStack> slot(GenericStack... values) {
        return List.of(values);
    }

    static GenericStack stack(Item item, long amount) {
        return new GenericStack(AEItemKey.of(new ItemStack(item)), amount);
    }

    static List<List<GenericStack>> slots(GenericStack... onePerSlot) {
        List<List<GenericStack>> list = new ArrayList<>();
        for (GenericStack stack : onePerSlot) list.add(slot(stack));
        return list;
    }

    static TestRecipe recipe(GTRecipe gt, List<EmiIngredient> inputs, List<EmiStack> outputs) {
        TestRecipe r = new TestRecipe(inputs, outputs);
        r.gtRecipe = gt;
        return r;
    }

    static GTRecipe gtRecipe(Content... contents) {
        GTRecipe gt = new GTRecipe();
        gt.inputs.put(ItemRecipeCapability.CAP, List.of(contents));
        return gt;
    }

    static TagKey<Item> tag(String tier) {
        return new TagKey<>(new ResourceLocation("gtceu", "circuits/" + tier));
    }

    static void positive() {
        bindTags();
        Ingredient ivIngredient = Ingredient.tag(tag("iv"), new ItemStack(IV_CIRCUIT), new ItemStack(IV_UNIVERSAL));
        Ingredient lvIngredient = Ingredient.tag(tag("lv"), new ItemStack(LV_CIRCUIT), new ItemStack(LV_UNIVERSAL));
        // processing path with two circuit slots, different amounts
        GTRecipe gtTwo = gtRecipe(new Content(ivIngredient), new Content(ivIngredient));
        TestRecipe recipe2 = recipe(gtTwo,
                inputs(EmiStack.of(new ItemStack(IV_CIRCUIT)), EmiStack.of(new ItemStack(IV_CIRCUIT))),
                List.of(EmiStack.of(new ItemStack(PLATE))));
        CircuitPreference.set(true);
        var res = CircuitConversionEngine.convertProcessing(recipe2,
                slots(stack(IV_CIRCUIT, 1), stack(IV_CIRCUIT, 4)));
        assert res.changed() && res.convertedSlots() == 2;
        GenericStack first = res.inputs().get(0).get(0);
        GenericStack second = res.inputs().get(1).get(0);
        assert first.what() instanceof AEItemKey k && k.toStack().m_41720_() == IV_UNIVERSAL && first.amount() == 1;
        assert second.what() instanceof AEItemKey k2 && k2.toStack().m_41720_() == IV_UNIVERSAL && second.amount() == 4;
        // input list is copied, not mutated in place
        List<List<GenericStack>> original = new ArrayList<>();
        original.add(slot(stack(IV_CIRCUIT, 1)));
        original.add(slot(stack(IV_CIRCUIT, 4)));
        var resCopy = CircuitConversionEngine.convertProcessing(recipe2, original);
        assert resCopy.changed();
        assert original.get(0).get(0).what() instanceof AEItemKey orig && orig.toStack().m_41720_() == IV_CIRCUIT;
        // NBT preserved (not converted)
        ItemStack tagged = new ItemStack(IV_CIRCUIT, 1, new CompoundTag());
        GTRecipe gtOne = gtRecipe(new Content(ivIngredient));
        TestRecipe recipe3 = recipe(gtOne,
                inputs(EmiStack.of(new ItemStack(IV_CIRCUIT))), List.of(EmiStack.of(new ItemStack(PLATE))));
        var nbtRes = CircuitConversionEngine.convertProcessing(recipe3,
                slots(new GenericStack(AEItemKey.of(tagged), 1)));
        assert !nbtRes.changed();
        // multi-tier EMI slot (ingredient lists two tier values): skip
        Ingredient twoTagIngredient = new Ingredient(new Ingredient.Value[]{
                new Ingredient.TagValue(tag("iv")), new Ingredient.TagValue(tag("lv"))},
                new ItemStack[]{new ItemStack(IV_CIRCUIT), new ItemStack(LV_CIRCUIT)});
        GTRecipe gtMulti = gtRecipe(new Content(twoTagIngredient));
        TestRecipe multiRecipe = recipe(gtMulti, inputs(EmiStack.of(new ItemStack(IV_CIRCUIT))),
                List.of(EmiStack.of(new ItemStack(PLATE))));
        assert !CircuitConversionEngine.convertProcessing(multiRecipe, slots(stack(IV_CIRCUIT, 1))).changed();
        // specific item ingredient: skip
        GTRecipe gtItem = gtRecipe(new Content(Ingredient.item(new ItemStack(IV_CIRCUIT))));
        TestRecipe itemRecipe = recipe(gtItem, inputs(EmiStack.of(new ItemStack(IV_CIRCUIT))),
                List.of(EmiStack.of(new ItemStack(PLATE))));
        assert !CircuitConversionEngine.convertProcessing(itemRecipe, slots(stack(IV_CIRCUIT, 1))).changed();
        // programmed circuit: skip
        GTRecipe gtProg = gtRecipe(new Content(Ingredient.item(new ItemStack(CIRCUIT_ITEM))));
        TestRecipe progRecipe = recipe(gtProg, inputs(EmiStack.of(new ItemStack(CIRCUIT_ITEM))),
                List.of(EmiStack.of(new ItemStack(PLATE))));
        assert !CircuitConversionEngine.convertProcessing(progRecipe, slots(stack(CIRCUIT_ITEM, 1))).changed();
        // different tier circuit in an IV-only slot: skip
        assert !CircuitConversionEngine.convertProcessing(recipe3, slots(stack(LV_CIRCUIT, 1))).changed();
        // self-cycle output universal circuit for iv -> leave original
        GTRecipe gtCycle = gtRecipe(new Content(ivIngredient));
        TestRecipe cycleRecipe = recipe(gtCycle, inputs(EmiStack.of(new ItemStack(IV_CIRCUIT))),
                List.of(EmiStack.of(new ItemStack(IV_UNIVERSAL))));
        var cycleRes = CircuitConversionEngine.convertProcessing(cycleRecipe, slots(stack(IV_CIRCUIT, 1)));
        assert !cycleRes.changed();
        // universal input already in fill: not a tiered allowed item id -> leave original
        assert !CircuitConversionEngine.convertProcessing(recipe3, slots(stack(IV_UNIVERSAL, 1))).changed();
        // multi-candidate slot: IV circuit + IV universal collapse to one universal entry,
        // keeping the (equal) first amount; positions of other slots are preserved
        List<List<GenericStack>> multiSlot = new ArrayList<>();
        multiSlot.add(slot(stack(IV_CIRCUIT, 2), stack(IV_UNIVERSAL, 2)));
        multiSlot.add(slot(stack(PLATE, 1)));
        GTRecipe gtMultiCand = gtRecipe(new Content(ivIngredient), new Content(Ingredient.item(new ItemStack(PLATE))));
        TestRecipe multiCandRecipe = recipe(gtMultiCand,
                inputs(emiItems(IV_CIRCUIT, IV_UNIVERSAL), EmiStack.of(new ItemStack(PLATE))),
                List.of(EmiStack.of(new ItemStack(PLATE))));
        var multiCandRes = CircuitConversionEngine.convertProcessing(multiCandRecipe, multiSlot);
        assert multiCandRes.changed() && multiCandRes.convertedSlots() == 1;
        assert multiCandRes.inputs().get(0).size() == 1;
        GenericStack collapsed = multiCandRes.inputs().get(0).get(0);
        assert collapsed.what() instanceof AEItemKey mk && mk.toStack().m_41720_() == IV_UNIVERSAL && collapsed.amount() == 2;
        assert multiCandRes.inputs().get(1).get(0).what() instanceof AEItemKey pk2 && pk2.toStack().m_41720_() == PLATE;
        // multi-candidate slot with differing amounts: skip the whole slot (no arbitrary merge)
        List<List<GenericStack>> diffAmountSlot = new ArrayList<>();
        diffAmountSlot.add(slot(stack(IV_CIRCUIT, 2), stack(IV_UNIVERSAL, 3)));
        var diffAmountRes = CircuitConversionEngine.convertProcessing(multiCandRecipe, diffAmountSlot);
        assert !diffAmountRes.changed();
        // multi-candidate slot containing a foreign item not allowed by the recipe ingredient: skip
        List<List<GenericStack>> foreignSlot = new ArrayList<>();
        foreignSlot.add(slot(stack(IV_CIRCUIT, 2), stack(LV_CIRCUIT, 2)));
        var foreignRes = CircuitConversionEngine.convertProcessing(multiCandRecipe, foreignSlot);
        assert !foreignRes.changed();
        // multi-candidate slot of same tier circuits collapses to one universal entry
        List<List<GenericStack>> sameTierSlot = new ArrayList<>();
        sameTierSlot.add(slot(stack(IV_CIRCUIT, 2), stack(IV_CIRCUIT, 2)));
        sameTierSlot.add(slot(stack(PLATE, 1)));
        var sameTierRes = CircuitConversionEngine.convertProcessing(multiCandRecipe, sameTierSlot);
        assert sameTierRes.changed() && sameTierRes.inputs().get(0).size() == 1;
        assert sameTierRes.inputs().get(0).get(0).what() instanceof AEItemKey sk
                && sk.toStack().m_41720_() == IV_UNIVERSAL && sameTierRes.inputs().get(0).get(0).amount() == 2;
        // no EMI inputs mismatch: uncertain layout -> skip
        TestRecipe noInputs = recipe(gtOne, inputs(), List.of(EmiStack.of(new ItemStack(PLATE))));
        assert !CircuitConversionEngine.convertProcessing(noInputs, slots(stack(IV_CIRCUIT, 1))).changed();
        // non-GT EMI recipe: skip
        TestRecipe flat = new TestRecipe(inputs(EmiStack.of(new ItemStack(IV_CIRCUIT))),
                List.of(EmiStack.of(new ItemStack(PLATE))));
        assert !CircuitConversionEngine.convertProcessing(flat, slots(stack(IV_CIRCUIT, 1))).changed();
        // fluid ingredient slot left untouched, item slot matched in order
        TestRecipe fluidRecipe = recipe(gtOne,
                inputs(EmiStack.of(WATER), EmiStack.of(new ItemStack(IV_CIRCUIT))),
                List.of(EmiStack.of(new ItemStack(PLATE))));
        List<List<GenericStack>> fluidSlots = new ArrayList<>();
        fluidSlots.add(slot(stack(PLATE, 3)));
        fluidSlots.add(slot(stack(IV_CIRCUIT, 2)));
        var fluidRes = CircuitConversionEngine.convertProcessing(fluidRecipe, fluidSlots);
        assert fluidRes.changed() && fluidRes.convertedSlots() == 1;
        assert fluidRes.inputs().get(0).get(0).what() instanceof AEItemKey fk && fk.toStack().m_41720_() == PLATE;
        assert fluidRes.inputs().get(1).get(0).what() instanceof AEItemKey ck && ck.toStack().m_41720_() == IV_UNIVERSAL;
        // hidden catalyst (chance==0) is excluded from slot alignment: GT hides it from EMI,
        // so the EMI input list has only the circuit slot and it still converts
        Ingredient itemIngredient = Ingredient.item(new ItemStack(PLATE));
        GTRecipe gtCatalyst = gtRecipe(new Content(ivIngredient), new Content(itemIngredient, 0));
        TestRecipe catalystRecipe = recipe(gtCatalyst,
                inputs(EmiStack.of(new ItemStack(IV_CIRCUIT))),
                List.of(EmiStack.of(new ItemStack(PLATE))));
        var catalystRes = CircuitConversionEngine.convertProcessing(catalystRecipe,
                slots(stack(IV_CIRCUIT, 1)));
        assert catalystRes.changed() && catalystRes.convertedSlots() == 1;
        assert catalystRes.inputs().get(0).get(0).what() instanceof AEItemKey ck0
                && ck0.toStack().m_41720_() == IV_UNIVERSAL;
        // extra visible EMI item not backed by a consumable GT input: layout uncertain -> skip
        TestRecipe catalystMismatch = recipe(gtCatalyst,
                inputs(EmiStack.of(new ItemStack(IV_CIRCUIT)), EmiStack.of(new ItemStack(PLATE))),
                List.of(EmiStack.of(new ItemStack(PLATE))));
        assert !CircuitConversionEngine.convertProcessing(catalystMismatch,
                slots(stack(IV_CIRCUIT, 1), stack(PLATE, 1))).changed();
        // crafting path uses CircuitCraftingHelper.convertGrid (grid cells rewritten, inputs copied)
        NonNullList<Ingredient> grid = NonNullList.m_122779_();
        grid.add(ivIngredient);
        for (int i = 1; i < 9; i++) grid.add(Ingredient.item(new ItemStack(PLATE)));
        // The helper refuses direct calls (StackWalker guard) and only converts when called
        // from EmiEncodePatternHandler.transferRecipe, which the fixture reproduces.
        assert CircuitCraftingHelper.convertGrid(grid, new VanillaCrafting()) == grid;
        List<NonNullList<Ingredient>> holder = new ArrayList<>();
        appeng.integration.modules.emi.EmiEncodePatternHandler.transferRecipe(() -> {
            holder.add(CircuitCraftingHelper.convertGrid(grid, new VanillaCrafting()));
            return null;
        });
        var convertedGrid = holder.get(0);
        assert convertedGrid != grid;
        assert convertedGrid.get(0) != grid.get(0);
        assert convertedGrid.get(0).m_43908_()[0].m_41720_() == IV_UNIVERSAL;
        assert grid.get(0).m_43908_()[0].m_41720_() == IV_CIRCUIT;
        // crafting grid with lv and iv cells only converts the matching tier
        NonNullList<Ingredient> grid2 = NonNullList.m_122779_();
        grid2.add(ivIngredient);
        grid2.add(lvIngredient);
        for (int i = 2; i < 9; i++) grid2.add(Ingredient.item(new ItemStack(PLATE)));
        List<NonNullList<Ingredient>> holder2 = new ArrayList<>();
        appeng.integration.modules.emi.EmiEncodePatternHandler.transferRecipe(() -> {
            holder2.add(CircuitCraftingHelper.convertGrid(grid2, new VanillaCrafting()));
            return null;
        });
        var convertedGrid2 = holder2.get(0);
        assert convertedGrid2.get(0).m_43908_()[0].m_41720_() == IV_UNIVERSAL;
        assert convertedGrid2.get(1).m_43908_()[0].m_41720_() == LV_UNIVERSAL;
        // universal target item is resolvable from the item registry
        Item target = BuiltInRegistries.f_257033_.m_7745_(new ResourceLocation("kubejs", "iv_universal_circuit"));
        assert target == IV_UNIVERSAL;
        CraftingRecipeUtil.grid = null;
        System.out.println("PASS positive: IV/LV processing and crafting grid, amount/NBT/position preserved, skips self-cycle/specific/multi/programmed/uncertain");
    }

    static void toggleAndScope() throws Exception {
        Minecraft mc = new Minecraft();
        Minecraft.instance = mc;
        LocalPlayer alice = new LocalPlayer(UUID.fromString("00000000-0000-0000-0000-000000000001"));
        LocalPlayer bob = new LocalPlayer(UUID.fromString("00000000-0000-0000-0000-000000000002"));
        mc.f_91074_ = alice;
        mc.serverData = new ServerData("server-a", "A");
        assert CircuitPreference.enabled();
        CircuitPreference.set(false);
        assert !CircuitPreference.enabled();
        mc.f_91074_ = bob;
        assert CircuitPreference.enabled();
        mc.f_91074_ = alice;
        mc.serverData = new ServerData("server-b", "B");
        assert CircuitPreference.enabled();
        mc.serverData = new ServerData("server-a", "A");
        assert !CircuitPreference.enabled();
        CircuitPreference.set(true);
        assert CircuitPreference.enabled();
        Ingredient ivIngredient = Ingredient.tag(tag("iv"), new ItemStack(IV_CIRCUIT), new ItemStack(IV_UNIVERSAL));
        GTRecipe gt = gtRecipe(new Content(ivIngredient));
        TestRecipe recipe = recipe(gt, inputs(EmiStack.of(new ItemStack(IV_CIRCUIT))),
                List.of(EmiStack.of(new ItemStack(PLATE))));
        CircuitPreference.set(false);
        assert !CircuitConversionEngine.convertProcessing(recipe, slots(stack(IV_CIRCUIT, 1))).changed();
        CircuitPreference.set(true);
        assert CircuitConversionEngine.convertProcessing(recipe, slots(stack(IV_CIRCUIT, 1))).changed();
        Minecraft.instance = null;
        // reset cached static state so the toggle test stays isolated
        Field key = CircuitPreference.class.getDeclaredField("currentKey");
        key.setAccessible(true);
        key.set(null, "");
        System.out.println("PASS toggle: default on, per-player and per-server isolation, disabled skips conversion");
    }

    static void notifier() {
        Minecraft mc = new Minecraft();
        LocalPlayer player = new LocalPlayer(UUID.fromString("00000000-0000-0000-0000-000000000001"));
        mc.f_91074_ = player;
        Minecraft.instance = mc;
        int before = Component.rendered.size();
        CircuitFillNotifier.notifySelfCycle();
        assert Component.rendered.size() == before + 1;
        assert Component.rendered.get(before).contains("[SEC]");
        assert player.messages.size() == 1 && player.messages.get(0).contains("[SEC]");
        // Conversion engine keeps the original fill when the universal output is also an input
        // (self-cycle guard); the reminder itself is emitted by the mixins after slot fill.
        Ingredient ivIngredient = Ingredient.tag(tag("iv"), new ItemStack(IV_CIRCUIT), new ItemStack(IV_UNIVERSAL));
        GTRecipe gt = gtRecipe(new Content(ivIngredient));
        TestRecipe cycle = recipe(gt, inputs(EmiStack.of(new ItemStack(IV_CIRCUIT))),
                List.of(EmiStack.of(new ItemStack(IV_UNIVERSAL))));
        int beforeCycle = Component.rendered.size();
        var res = CircuitConversionEngine.convertProcessing(cycle, slots(stack(IV_CIRCUIT, 2)));
        assert !res.changed();
        var res2 = CircuitConversionEngine.convertProcessing(cycle, slots(stack(IV_UNIVERSAL, 2)));
        assert !res2.changed();
        assert Component.rendered.size() == beforeCycle;
        // Processing reminder tracking: outside EMI handlers beginProcessing is inactive and
        // emits nothing even when the selected input matches an output universal circuit.
        int beforeTrack = Component.rendered.size();
        CircuitFillNotifier.beginProcessing(List.of(stack(IV_UNIVERSAL, 1)));
        CircuitFillNotifier.noteBestMatchingCall();
        CircuitFillNotifier.noteSelectedInput(stack(IV_UNIVERSAL, 1));
        CircuitFillNotifier.finishProcessing();
        assert Component.rendered.size() == beforeTrack;
        // Inside the AE EMI handler call stack the tracker activates: a selected input universal
        // circuit matching an output universal circuit reminds exactly once at finishProcessing.
        List<Integer> insideEmi = new ArrayList<>();
        appeng.integration.modules.emi.EmiEncodePatternHandler.transferRecipe(() -> {
            int base = Component.rendered.size();
            CircuitFillNotifier.beginProcessing(List.of(stack(IV_UNIVERSAL, 1)));
            CircuitFillNotifier.noteBestMatchingCall();
            CircuitFillNotifier.noteSelectedInput(stack(IV_UNIVERSAL, 1));
            CircuitFillNotifier.finishProcessing();
            insideEmi.add(Component.rendered.size() - base);
            // second fill: differing tier input must not remind
            int base2 = Component.rendered.size();
            CircuitFillNotifier.beginProcessing(List.of(stack(IV_UNIVERSAL, 1)));
            CircuitFillNotifier.noteBestMatchingCall();
            CircuitFillNotifier.noteSelectedInput(stack(LV_UNIVERSAL, 1));
            CircuitFillNotifier.finishProcessing();
            insideEmi.add(Component.rendered.size() - base2);
            // third fill: second encodeBestMatchingStacksIntoSlots call (outputs) is ignored
            int base3 = Component.rendered.size();
            CircuitFillNotifier.beginProcessing(List.of(stack(IV_UNIVERSAL, 1)));
            CircuitFillNotifier.noteBestMatchingCall();
            CircuitFillNotifier.noteBestMatchingCall();
            CircuitFillNotifier.noteSelectedInput(stack(IV_UNIVERSAL, 1));
            CircuitFillNotifier.finishProcessing();
            insideEmi.add(Component.rendered.size() - base3);
            return null;
        });
        assert insideEmi.get(0) == 1 && insideEmi.get(1) == 0 && insideEmi.get(2) == 0;
        // conversion engine itself never emits the processing reminder
        int beforeEngineCycle = Component.rendered.size();
        var engineCycle = CircuitConversionEngine.convertProcessing(cycle, slots(stack(IV_UNIVERSAL, 1)));
        assert !engineCycle.changed() && Component.rendered.size() == beforeEngineCycle;
        // direct notify remains the crafting-path reminder entry point
        int beforeDirect = Component.rendered.size();
        CircuitFillNotifier.notifySelfCycle();
        assert Component.rendered.size() == beforeDirect + 1;
        Minecraft.instance = null;
        System.out.println("PASS notifier: chat reminder emitted, self-cycle leaves fill unchanged, processing tracker reminds once only in EMI stack");
    }

    public static void main(String[] args) throws Exception {
        positive();
        toggleAndScope();
        notifier();
        System.out.println("PASS all circuit conversion regressions");
    }
}
