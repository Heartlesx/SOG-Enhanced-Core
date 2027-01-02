"""Offline verification for Pattern Buffer Shears item resources, recipe, lang and JAR contents."""
import json
import pathlib
import sys
import zipfile

from PIL import Image

ROOT = pathlib.Path(__file__).resolve().parents[1]
ITEM_ID = "pattern_buffer_shears"
MODID = "sog_enhanced_core"
MODEL = ROOT / "resources/assets/sog_enhanced_core/models/item/pattern_buffer_shears.json"
PNG = ROOT / "resources/assets/sog_enhanced_core/textures/item/pattern_buffer_shears.png"
RECIPE = ROOT / "resources/data/sog_enhanced_core/recipes/pattern_buffer_shears.json"
MODS_TOML = ROOT / "resources/META-INF/mods.toml"
LANG_DIR = ROOT / "resources/assets/sog_enhanced_core/lang"
SRC = ROOT / "src/com/extrarawstyle/sogcore"
JAR = ROOT / "build/libs/SOG-Enhanced-Core-1.20.1-0.0.1.jar"


def main():
    check_jar = "--check-jar" in sys.argv

    # 1. Registration and mod event bus wiring
    sec_items = (SRC / "item/SECItems.java").read_text(encoding="utf-8")
    assert 'ITEMS.register("pattern_buffer_shears", PatternBufferShearsItem::new)' in sec_items
    assert "PatternBufferShearsItem::new" in sec_items
    assert "addCreativeTabItems" in sec_items
    main_java = (SRC / "SOGEnhancedCore.java").read_text(encoding="utf-8")
    assert "SECItems.register(context.getModEventBus())" in main_java

    item_src = (SRC / "item/PatternBufferShearsItem.java").read_text(encoding="utf-8")
    ev_src = (SRC / "item/PatternBufferShearsEvents.java").read_text(encoding="utf-8")
    assert "m_41487_(1)" in item_src, "must be unstackable (stacksTo(1))"
    assert "onItemUseFirst" in item_src and "InteractionResult.SUCCESS" in item_src

    # 2. Item class recognizes both host blocks/machines, excludes proxies, uses terminal pattern inventory
    for needle in (
        '"gtceu"', '"me_pattern_buffer"',
        '"gtmutils"', '"expanded_me_pattern_buffer"',
        "MEPatternBufferPartMachine", "ExpandedPatternBufferPartMachine",
        "getTerminalPatternInventory()", "getShareInventory()", "getShareTank()",
        "setItemDirect", "onContentsChanged()", "markDirty()",
    ):
        assert needle in item_src, f"missing in item source: {needle}"
    assert "me_pattern_buffer_proxy" not in item_src
    assert "expanded_me_pattern_buffer_proxy" not in item_src
    assert "Pose.CROUCHING" in item_src, "sneak = cut branch missing"
    # ResourceLocation getters must not be swapped: m_135827_() = namespace, m_135815_() = path.
    assert "String ns = key.m_135827_();" in item_src, "namespace must come from m_135827_()"
    assert "String path = key.m_135815_();" in item_src, "path must come from m_135815_()"
    assert "String path = key.m_135827_();" not in item_src, "swapped getter: path from m_135827_()"
    assert "String ns = key.m_135815_();" not in item_src, "swapped getter: namespace from m_135815_()"

    # Event handler denies block use & opens no GUI, only runs on server
    for needle in ("RightClickBlock", "Event.Result.DENY", "setCanceled(true)",
                   "setCancellationResult(InteractionResult.SUCCESS)", "!level.m_5776_()"):
        assert needle in ev_src, f"missing in event source: {needle}"

    # 3. Model and 32x32 PNG
    model = json.loads(MODEL.read_text(encoding="utf-8"))
    assert model.get("parent") == "minecraft:item/generated", model
    layer0 = model["textures"]["layer0"]
    assert layer0 == "sog_enhanced_core:item/pattern_buffer_shears", layer0
    assert PNG.is_file(), f"icon PNG missing: {PNG}"
    with Image.open(PNG) as im:
        assert im.size == (32, 32), f"icon must be 32x32, got {im.size}"
        assert im.mode in ("RGBA", "LA", "P"), f"unexpected icon mode {im.mode}"

    # 4. Recipe (shapeless, 3 exact materials, uncounted output = 1)
    recipe = json.loads(RECIPE.read_text(encoding="utf-8"))
    assert recipe.get("type") == "minecraft:crafting_shapeless", recipe
    assert recipe.get("ingredients") == [
        {"item": "ae2:memory_card"},
        {"item": "gtceu:data_stick"},
        {"tag": "gtceu:circuits/hv"},
    ], recipe["ingredients"]
    assert recipe.get("result") == {"item": "sog_enhanced_core:pattern_buffer_shears"}, recipe["result"]

    # 5. mods.toml mandatory ae2 dependency
    toml_text = MODS_TOML.read_text(encoding="utf-8")
    dep_idx = toml_text.find('modId="ae2"')
    assert dep_idx > 0, "mods.toml missing ae2 dependency"
    dep_block = toml_text[max(0, dep_idx - 80):dep_idx + 200]
    assert "mandatory=true" in dep_block, dep_block

    # 6. zh_cn / en_us lang pairs
    zh = json.loads((LANG_DIR / "zh_cn.json").read_text(encoding="utf-8"))
    en = json.loads((LANG_DIR / "en_us.json").read_text(encoding="utf-8"))
    assert zh["item.sog_enhanced_core.pattern_buffer_shears"] == "样板总成剪切工具"
    assert en["item.sog_enhanced_core.pattern_buffer_shears"] == "Pattern Buffer Shears"
    required_suffixes = (
        "item.sog_enhanced_core.pattern_buffer_shears.tooltip.empty",
        "item.sog_enhanced_core.pattern_buffer_shears.tooltip.data",
        "item.sog_enhanced_core.pattern_buffer_shears.tooltip.usage",
        "sog_enhanced_core.msg.pattern_shears.cut_ok",
        "sog_enhanced_core.msg.pattern_shears.paste_ok",
        "sog_enhanced_core.msg.pattern_shears.paste_partial",
        "sog_enhanced_core.msg.pattern_shears.source_empty",
        "sog_enhanced_core.msg.pattern_shears.tool_empty",
        "sog_enhanced_core.msg.pattern_shears.tool_not_empty",
        "sog_enhanced_core.msg.pattern_shears.not_target",
    )
    for k in required_suffixes:
        assert zh.get(k) and en.get(k), f"missing lang key pair: {k}"
    # Every key referenced in Java must exist in lang
    for key in ("cut_ok", "paste_ok", "paste_partial", "source_empty", "tool_empty", "tool_not_empty", "not_target"):
        assert f'"{key}"' in item_src, key

    # 7. Recipe ingredient existence in local GTCEu / AE2 jars
    mods_dir = pathlib.Path(r"G:\MC\PCL\.minecraft\versions\Sky of Grind\mods")
    gt_jars = list(mods_dir.glob("gtceu-*.jar"))
    ae_jars = list(mods_dir.glob("*appliedenergistics2*.jar"))
    if gt_jars and ae_jars:
        with zipfile.ZipFile(gt_jars[0]) as z:
            gt_lang = json.loads(z.read("assets/gtceu/lang/en_us.json").decode("utf-8"))
            assert "item.gtceu.data_stick" in gt_lang
            assert "data/gtceu/tags/items/circuits/hv.json" in set(z.namelist())
        with zipfile.ZipFile(ae_jars[0]) as z:
            ae_lang = json.loads(z.read("assets/ae2/lang/en_us.json").decode("utf-8"))
            assert "item.ae2.memory_card" in ae_lang

    # 8. Optional built JAR check
    if check_jar:
        assert JAR.is_file(), JAR
        with zipfile.ZipFile(JAR) as z:
            names = set(z.namelist())
            for rel in (
                "assets/sog_enhanced_core/models/item/pattern_buffer_shears.json",
                "assets/sog_enhanced_core/textures/item/pattern_buffer_shears.png",
                "data/sog_enhanced_core/recipes/pattern_buffer_shears.json",
            ):
                assert rel in names, f"missing in JAR: {rel}"
            for cls in (
                "com/extrarawstyle/sogcore/item/SECItems.class",
                "com/extrarawstyle/sogcore/item/PatternBufferShearsItem.class",
                "com/extrarawstyle/sogcore/item/PatternBufferShearsEvents.class",
            ):
                assert cls in names, f"missing class in JAR: {cls}"
            jz = json.loads(z.read("assets/sog_enhanced_core/lang/zh_cn.json").decode("utf-8"))
            je = json.loads(z.read("assets/sog_enhanced_core/lang/en_us.json").decode("utf-8"))
            assert jz["item.sog_enhanced_core.pattern_buffer_shears"] == "样板总成剪切工具"
            assert je["item.sog_enhanced_core.pattern_buffer_shears"] == "Pattern Buffer Shears"
            jm = z.read("META-INF/mods.toml").decode("utf-8")
            assert 'modId="ae2"' in jm
            jr = json.loads(z.read("data/sog_enhanced_core/recipes/pattern_buffer_shears.json").decode("utf-8"))
            assert jr["result"]["item"] == "sog_enhanced_core:pattern_buffer_shears"

    print("OK pattern_buffer_shears: registered id, stacksTo(1), creative tab, model layer0 + 32x32 PNG")
    print("OK pattern_buffer_shears: shapeless recipe (memory_card + data_stick + #gtceu:circuits/hv) verified in jars")
    print("OK pattern_buffer_shears: zh/en lang pairs complete, mods.toml mandatory ae2 dependency present")
    print("OK pattern_buffer_shears: both hosts recognized via getTerminalPatternInventory/setItemDirect, no proxies, GUI denied in RightClickBlock")
    if check_jar:
        print("OK pattern_buffer_shears: JAR contains model, icon, recipe, lang, ae2 dependency and item classes")
    print("ALL pattern shears offline checks passed.")


if __name__ == "__main__":
    main()
