import java.io.*;
import java.net.*;
import java.util.*;
import net.minecraft.launchwrapper.*;
import org.spongepowered.asm.launch.MixinBootstrap;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.transformer.Proxy;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;

public class Check {
    static void checkWirePaths(byte[] result) {
        ClassNode type = new ClassNode();
        new ClassReader(result).accept(type, ClassReader.SKIP_DEBUG);
        for (String path : List.of("getParallelAmount", "getParallelAmountWithoutEU")) {
            int calls = 0;
            for (var method : type.methods) {
                if (!method.name.equals(path)) continue;
                for (var instruction : method.instructions) {
                    if (instruction instanceof MethodInsnNode call && call.name.contains("sec$wireParallel")) calls++;
                }
            }
            if (calls != 2) throw new AssertionError(path + " wire checks: " + calls);
        }
    }

    public static void main(String[] args) throws Exception {
        List<URL> urls = new ArrayList<>();
        for (String entry : System.getProperty("java.class.path").split(";"))
            urls.add(new File(entry).toURI().toURL());
        Launch.blackboard = new HashMap<>();
        Launch.blackboard.put("TweakClasses",new ArrayList<String>());
        Launch.blackboard.put("Tweaks",new ArrayList<>());
        Launch.classLoader = new LaunchClassLoader(urls.toArray(URL[]::new));
        Thread.currentThread().setContextClassLoader(Launch.classLoader);
        MixinBootstrap.init();
        com.llamalad7.mixinextras.MixinExtrasBootstrap.init();
        boolean client = args.length > 0 && args[0].equals("client");
        MixinEnvironment.getDefaultEnvironment().setSide(client ? MixinEnvironment.Side.CLIENT : MixinEnvironment.Side.SERVER);
        Mixins.addConfiguration("sog_enhanced_core.mixins.json");
        var phase = MixinEnvironment.class.getDeclaredMethod("gotoPhase",MixinEnvironment.Phase.class);
        phase.setAccessible(true);
        phase.invoke(null,MixinEnvironment.Phase.DEFAULT);
        Proxy proxy = new Proxy();
        List<String> targets = new ArrayList<>(List.of("com.gregtechceu.gtceu.api.recipe.lookup.GTRecipeLookup"));
        targets.add("com.gregtechceu.gtceu.api.machine.trait.RecipeHandlerList");
        targets.add("com.gregtechceu.gtceu.api.recipe.RecipeRunner");
        targets.add("com.gregtechceu.gtceu.api.recipe.modifier.ParallelLogic");
        String hatch = "com.gregtechceu.gtceu.integration.ae2.machine.MEOutputHatchPartMachine";
        targets.add(hatch);
        targets.add(hatch + "$FluidStorageDelegate");
        targets.add("com.lowdragmc.lowdraglib.async.AsyncThreadData");
        targets.add("com.gregtechceu.gtceu.api.machine.multiblock.WorkableMultiblockMachine");
        String torch = "torcherino.block.entity.TorcherinoBlockEntity";
        if (Launch.classLoader.getClassBytes(torch) != null) targets.add(torch);
        for (String type : List.of("Item","Fluid")) {
            targets.add("com.gregtechceu.gtceu.api.capability.recipe."+type+"RecipeCapability");
            targets.add("com.gregtechceu.gtceu.integration.ae2.machine.trait.InternalSlotRecipeHandler$Slot"+type+"RecipeHandler");
            targets.add("net.neganote.gtutilities.integration.ae2.machine.trait.ExpandedInternalSlotRecipeHandler$Slot"+type+"RecipeHandler");
            targets.add("com.gregtechceu.gtceu.integration.ae2.machine.trait.ProxySlotRecipeHandler$Proxy"+type+"RecipeHandler");
            targets.add("net.neganote.gtutilities.integration.ae2.machine.trait.ExpandedProxySlotRecipeHandler$Proxy"+type+"RecipeHandler");
        }
        if (client) targets = List.of("com.gregtechceu.gtceu.integration.emi.recipe.Ae2PatternTerminalHandler",
                "appeng.integration.modules.emi.EmiEncodePatternHandler",
                "appeng.integration.modules.jeirei.EncodingHelper",
                "appeng.client.gui.AEBaseScreen");
        for (String name : targets) {
            byte[] raw=Launch.classLoader.getClassBytes(name);
            byte[] result=proxy.transform(name,name,raw);
            String code = new String(result, java.nio.charset.StandardCharsets.ISO_8859_1);
            if (name.equals(hatch) && !code.contains("sec$fluidOutputBuffer")) throw new AssertionError(name);
            if (name.equals(hatch + "$FluidStorageDelegate")) {
                ClassNode type = new ClassNode();
                new ClassReader(result).accept(type, ClassReader.SKIP_DEBUG);
                int injections = 0;
                for (var method : type.methods) {
                    if (!method.name.equals("fill")) continue;
                    for (var insn : method.instructions) {
                        if (insn instanceof MethodInsnNode call && call.name.contains("sec$fillFluidOutput")) injections++;
                    }
                }
                if (injections != 1) throw new AssertionError("Fluid output injections: " + injections);
            }
            if (name.endsWith("AsyncThreadData") && !code.contains("sec$stopSync")) throw new AssertionError(name);
            if (name.endsWith("WorkableMultiblockMachine") && !code.contains("sec$unsubscribeSnapshot")) throw new AssertionError(name);
            if (name.equals(torch) && !code.contains("sec$stopNeighborUpdate")) throw new AssertionError(name);
            if (client && name.equals("com.gregtechceu.gtceu.integration.emi.recipe.Ae2PatternTerminalHandler")
                    && !(code.contains("sec$multiblockOutput") && code.contains("MultiblockInfoEmiRecipe")
                    && code.contains("SECController") && code.contains("f_42690_")
                    && code.contains("sec$convertProcessingInputs") && code.contains("CircuitConversionEngine")))
                throw new AssertionError(name);
            if (client && name.equals("appeng.integration.modules.emi.EmiEncodePatternHandler")
                    && !(code.contains("sec$multiblockOutput") && code.contains("MultiblockInfoEmiRecipe")
                    && code.contains("SECController") && code.contains("f_42690_")
                    && code.contains("sec$convertProcessingInputs")
                    && code.contains("CircuitConversionEngine")))
                throw new AssertionError(name);
            if (client && name.equals("appeng.integration.modules.jeirei.EncodingHelper")
                    && !(code.contains("sec$resetCircuitCraftingFill") && code.contains("sec$convertCraftingGrid")
                    && code.contains("sec$observeSelectedCraftingStack") && code.contains("CircuitCraftingHelper")
                    && code.contains("sec$beginProcessingFill") && code.contains("sec$countBestMatchingCall")
                    && code.contains("sec$observeSelectedProcessingStack") && code.contains("sec$finishProcessingFill")
                    && code.contains("CircuitFillNotifier")))
                throw new AssertionError(name);
            if (client && name.equals("appeng.client.gui.AEBaseScreen")
                    && !(code.contains("sec$addCircuitToggleButton") && code.contains("PatternEncodingTermScreen")
                    && code.contains("CircuitToggleButton") && code.contains("sec$circuitToggleAdded")
                    && code.contains("addToLeftToolbar")))
                throw new AssertionError(name);
            if (name.contains("$Slot") && !code.contains("sec$empty")) throw new AssertionError(name);
            if (name.endsWith("RecipeCapability") && !(code.contains("sec$read") && code.contains("sec$include")))
                throw new AssertionError(name);
            if (name.endsWith("RecipeHandlerList") && !code.contains("sec$handle")) throw new AssertionError(name);
            if (name.endsWith("RecipeRunner") && !code.contains("sec$simulateBus")) throw new AssertionError(name);
            if (name.endsWith("ParallelLogic")) checkWirePaths(result);
            if (name.contains("$Proxy") && !new String(result,java.nio.charset.StandardCharsets.ISO_8859_1).contains("sec$inventory"))
                throw new AssertionError(name);
            java.nio.file.Files.write(java.nio.file.Path.of(name+".class"), result);
            if(Arrays.equals(raw,result)) throw new AssertionError(name);
            System.out.println("Transformed "+name+" "+raw.length+" -> "+result.length);
        }
    }
}
