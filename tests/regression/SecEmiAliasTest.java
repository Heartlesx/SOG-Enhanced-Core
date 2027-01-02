import com.extrarawstyle.sogcore.emi.SecEmiAliases;
import com.extrarawstyle.sogcore.emi.SecEmiPlugin;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.stack.EmiIngredient;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.ForgeRegistries;

/** 离线核对 EMI 搜索别名：插件形态、物品识别、登记结果。 */
public class SecEmiAliasTest {
    static class FakeRegistry implements EmiRegistry {
        final Map<String, List<String>> aliases = new LinkedHashMap<>();

        @Override
        public void addAlias(EmiIngredient stack, Component text) {
            String id = stack.getEmiStacks().get(0).getId().toString();
            aliases.computeIfAbsent(id, key -> new ArrayList<>()).add(text.getText());
        }
    }

    public static void main(String[] args) throws Exception {
        // EMI 靠注解扫描 + 反射无参构造加载插件。@EmiEntrypoint 是 CLASS 保留（运行时反射看不到），
        // Forge 的扫描读的是类文件，所以这里直接查类文件里有没有这条注解。
        byte[] classBytes;
        try (java.io.InputStream in = SecEmiPlugin.class.getResourceAsStream("SecEmiPlugin.class")) {
            classBytes = in.readAllBytes();
        }
        String classText = new String(classBytes, java.nio.charset.StandardCharsets.ISO_8859_1);
        assert classText.contains("Ldev/emi/emi/api/EmiEntrypoint;") : "class file lacks @EmiEntrypoint";
        assert EmiPlugin.class.isAssignableFrom(SecEmiPlugin.class);
        assert Modifier.isPublic(SecEmiPlugin.class.getDeclaredConstructor().getModifiers());

        // 物品识别：本模组命名空间 + gtceu:sec_*，其余一律不算
        assert SecEmiAliases.isSecItem("sog_enhanced_core", "precision_mixing_drive");
        assert SecEmiAliases.isSecItem("sog_enhanced_core", "high_pressure_fluid_regulator");
        assert SecEmiAliases.isSecItem("gtceu", "sec_multi_stage_circuit_assembler");
        assert SecEmiAliases.isSecItem("gtceu", "sec_precision_assembler");
        assert !SecEmiAliases.isSecItem("gtceu", "large_circuit_assembler");
        assert !SecEmiAliases.isSecItem("gtceu", "iv_circuit_assembler");
        assert !SecEmiAliases.isSecItem("minecraft", "stone");
        assert !SecEmiAliases.isSecItem("sog_enhanced_corex", "sec_fake");
        assert !SecEmiAliases.isSecItem("GTCEU", "sec_x");
        assert !SecEmiAliases.isSecItem(null, "sec_x");
        assert !SecEmiAliases.isSecItem("gtceu", null);

        // 登记结果：只有我们的物品拿到全部别名
        ForgeRegistries.sec$items.add(new Item(new ResourceLocation("gtceu", "sec_multi_stage_circuit_assembler")));
        ForgeRegistries.sec$items.add(new Item(new ResourceLocation("gtceu", "sec_precision_assembler")));
        ForgeRegistries.sec$items.add(new Item(new ResourceLocation("gtceu", "large_circuit_assembler")));
        ForgeRegistries.sec$items.add(new Item(new ResourceLocation("sog_enhanced_core", "precision_circuit_placement")));
        ForgeRegistries.sec$items.add(new Item(new ResourceLocation("minecraft", "stone")));
        FakeRegistry registry = new FakeRegistry();
        new SecEmiPlugin().register(registry);

        LinkedHashSet<String> expected = new LinkedHashSet<>(List.of(
                "gtceu:sec_multi_stage_circuit_assembler",
                "gtceu:sec_precision_assembler",
                "sog_enhanced_core:precision_circuit_placement"));
        assert registry.aliases.keySet().equals(expected) : registry.aliases.keySet();
        List<String> aliases = Arrays.asList(SecEmiAliases.ALIASES);
        for (Map.Entry<String, List<String>> entry : registry.aliases.entrySet()) {
            assert entry.getValue().equals(aliases) : entry;
        }
        System.out.println("PASS EMI aliases: " + registry.aliases.size() + " items, aliases " + aliases);
    }
}
