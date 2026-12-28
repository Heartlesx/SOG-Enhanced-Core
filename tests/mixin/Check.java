import java.io.*;
import java.net.*;
import java.util.*;
import net.minecraft.launchwrapper.*;
import org.spongepowered.asm.launch.MixinBootstrap;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.transformer.Proxy;
import org.objectweb.asm.*;

public class Check {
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
        List<String> targets = new ArrayList<>(List.of("com.gregtechceu.gtceu.api.recipe.lookup.GTRecipeLookup",
                "com.gregtechceu.gtceu.api.machine.trait.RecipeLogic","com.gregtechceu.gtceu.common.data.GTRecipeModifiers"));
        targets.add("com.gregtechceu.gtceu.api.machine.trait.RecipeHandlerList");
        targets.add("com.gregtechceu.gtceu.api.recipe.RecipeRunner");
        for (String type : List.of("Item","Fluid")) {
            targets.add("com.gregtechceu.gtceu.api.capability.recipe."+type+"RecipeCapability");
            targets.add("com.gregtechceu.gtceu.integration.ae2.machine.trait.InternalSlotRecipeHandler$Slot"+type+"RecipeHandler");
            targets.add("net.neganote.gtutilities.integration.ae2.machine.trait.ExpandedInternalSlotRecipeHandler$Slot"+type+"RecipeHandler");
            targets.add("com.gregtechceu.gtceu.integration.ae2.machine.trait.ProxySlotRecipeHandler$Proxy"+type+"RecipeHandler");
            targets.add("net.neganote.gtutilities.integration.ae2.machine.trait.ExpandedProxySlotRecipeHandler$Proxy"+type+"RecipeHandler");
        }
        if (client) targets = List.of("com.gregtechceu.gtceu.integration.emi.recipe.Ae2PatternTerminalHandler",
                "appeng.integration.modules.emi.EmiEncodePatternHandler");
        for (String name : targets) {
            byte[] raw=Launch.classLoader.getClassBytes(name);
            byte[] result=proxy.transform(name,name,raw);
            String code = new String(result, java.nio.charset.StandardCharsets.ISO_8859_1);
            if (client && !(code.contains("sec$multiblockOutput") && code.contains("MultiblockInfoEmiRecipe")
                    && code.contains("SECController") && code.contains("f_42690_"))) throw new AssertionError(name);
            if (name.contains("$Slot") && !code.contains("sec$empty")) throw new AssertionError(name);
            if (name.endsWith("RecipeCapability") && !(code.contains("sec$read") && code.contains("sec$include")))
                throw new AssertionError(name);
            if (name.endsWith("RecipeHandlerList") && !code.contains("sec$handle")) throw new AssertionError(name);
            if (name.endsWith("RecipeRunner") && !code.contains("sec$simulateBus")) throw new AssertionError(name);
            if (name.contains("$Proxy") && !new String(result,java.nio.charset.StandardCharsets.ISO_8859_1).contains("sec$inventory"))
                throw new AssertionError(name);
            java.nio.file.Files.write(java.nio.file.Path.of(name+".class"), result);
            if(Arrays.equals(raw,result)) throw new AssertionError(name);
            System.out.println("Transformed "+name+" "+raw.length+" -> "+result.length);
        }
    }
}
