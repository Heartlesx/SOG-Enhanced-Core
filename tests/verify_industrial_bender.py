"""Offline verification of IndustrialBender.java against bender_v2 scheme 3 coords.json."""
import json
import pathlib
import re

ROOT = pathlib.Path(__file__).resolve().parents[1]
JAVA = ROOT / "src/com/extrarawstyle/sogcore/multiblock/IndustrialBender.java"
SEC_JAVA = ROOT / "src/com/extrarawstyle/sogcore/multiblock/SECMachines.java"
LASER_JAVA = ROOT / "src/com/extrarawstyle/sogcore/multiblock/AdvancedIndustrialLaserEngraver.java"
MODEL_JSON = ROOT / "resources/assets/gtceu/models/block/machine/sec_industrial_bender.json"
LANG_DIR = ROOT / "resources/assets/sog_enhanced_core/lang"
DESIGN_DIR = ROOT / "多方块模型存放/bender_v2/3_渐进斜辊卷弧机"
GT = "gtceu:"

EXPECTED_FIXED = {
    "M": [GT + "secure_maceration_casing"],
    "G": [GT + "steel_gearbox"],
    "R": [GT + "titanium_gearbox"],
    "P": [GT + "assembly_line_grating"],
    "Y": [GT + "yellow_stripes_block_a"],
}


def parse_grid(body: str):
    blocks = re.findall(r"pattern\.aisle\((.*?)\);", body, re.S)
    assert len(blocks) == 5, f"aisle count {len(blocks)} != 5"
    grid = {}
    for a_idx, block in enumerate(blocks):
        rows = re.findall(r'"([^"]*)"', block)
        assert len(rows) == 5, f"aisle {a_idx} rows {len(rows)} != 5"
        for y, row in enumerate(rows):
            assert len(row) == 11, f"aisle {a_idx} y={y} len {len(row)} != 11"
            for x, ch in enumerate(row):
                grid[(x, y, a_idx)] = ch  # first aisle z=0 back, last aisle z=4 front
    return grid


def parse_bindings(body: str):
    bindings = {}
    for m in re.finditer(r"\.where\('(.)', (.*?)\)\s*\n", body):
        ch, expr = m.group(1), m.group(2)
        blocks = [GT + p for p in re.findall(r'SECMachines\.block\("([^"]+)"\)', expr)]
        bindings[ch] = (expr, blocks)
    return bindings


def colors_count(src: str) -> int:
    m = re.search(r"COLORS = \{(.*?)\};", src, re.S)
    assert m
    return len(re.findall(r"ChatFormatting\.\w+", m.group(1)))


def main():
    src = JAVA.read_text(encoding="utf-8")
    sec_src = SEC_JAVA.read_text(encoding="utf-8")
    laser_src = LASER_JAVA.read_text(encoding="utf-8")

    m = re.search(r"private static BlockPattern createPattern\([^)]*\) \{(.*?)\n    \}", src, re.S)
    assert m, "createPattern not found"
    body = m.group(1)
    grid = parse_grid(body)
    bindings = parse_bindings(body)

    d = json.loads((DESIGN_DIR / "coords.json").read_text(encoding="utf-8"))
    assert d["dims_xyz"] == [11, 5, 5], d["dims_xyz"]
    by = {(c["x"], c["y"], c["z"]): c["key"] for c in d["coords"]}
    for pos, ch in grid.items():
        expected = by.get(pos)
        assert ch == (expected if expected is not None else " "), (
            f"cell {pos} java {ch!r} != coords.json {expected!r}"
        )

    # Controller unique at (5,1,4) on the front aisle.
    ctrl_pos = (5, 1, 4)
    assert d["ctrl"] == [5, 1, 4]
    assert [p for p, ch in grid.items() if ch == "C"] == [ctrl_pos]
    assert "Predicates.controller" in bindings["C"][0]

    # 55 hatch slots == entire y=0 layer; zero hatch-capable predicates above y=0.
    s_pos = {p for p, ch in grid.items() if ch == "S"}
    expected_s = {(x, 0, z) for x in range(11) for z in range(5)}
    assert s_pos == expected_s and len(s_pos) == 55
    assert {tuple(p) for p in d["hatch"]} == expected_s and d["hatch_count"] == 55
    assert all(grid[(x, y, z)] != "S" for (x, y, z) in grid if y > 0)
    for ch, (expr, _blocks) in bindings.items():
        if ch not in ("S",):
            assert "abilities(" not in expr and ".or(" not in expr, (
                f"non-hatch symbol {ch!r} accepts hatch predicates: {expr}"
            )

    s_expr = bindings["S"][0]
    assert s_expr == "hatchCasing", s_expr
    hm = re.search(r"TraceabilityPredicate hatchCasing = (.*?);", body, re.S)
    assert hm, "hatchCasing not found"
    hp = re.sub(r"\s+", "", hm.group(1))
    assert hp.startswith('Predicates.blocks(SECMachines.block("inert_machine_casing"))')
    assert "PartAbility.MAINTENANCE).setExactLimit(1)" in hp
    assert "PartAbility.INPUT_ENERGY).setMinGlobalLimited(1).setMaxGlobalLimited(2)" in hp
    assert "PartAbility.PARALLEL_HATCH).setMaxGlobalLimited(2)" in hp
    assert "SECMachines.ports()" in hp

    assert bindings[" "][0] == "Predicates.any()"
    for ch, blocks in EXPECTED_FIXED.items():
        assert bindings[ch][1] == blocks and "Predicates.blocks(" in bindings[ch][0], (ch, bindings[ch])

    for forbidden in (
        "laser_target_hatch", "laser_source_hatch", "PartAbility.INPUT_LASER", "PartAbility.MUFFLER",
        "black_metal_sheet", "blue_metal_sheet", "gray_metal_sheet", "light_gray_metal_sheet",
        "red_metal_sheet", "reaction_safe_mixing_casing",
    ):
        assert forbidden not in src, f"forbidden token in bender Java: {forbidden}"

    # Appearance / casing model / texture_overrides (base-layer inert casing for formed hatch blending).
    flat = re.sub(r"\s+", "", src)
    assert '.appearanceBlock(() -> SECMachines.block("secure_maceration_casing"))'.replace(" ", "") in flat
    assert 'newResourceLocation("gtceu","block/casings/gcym/secure_maceration_casing")' in flat
    mj = json.loads(MODEL_JSON.read_text(encoding="utf-8"))
    assert mj["texture_overrides"]["all"] == "gtceu:block/casings/solid/machine_casing_inert_ptfe"
    for v in mj["variants"].values():
        assert v["model"]["textures"]["all"] == "gtceu:block/casings/gcym/secure_maceration_casing"

    # User-approved numeric values & mechanics (no recipe change, no batch, no built-in cleanroom).
    for token in ("durationMultiplier(1 / 3.0)", "eutMultiplier(0.8)", "BUILT_IN_PARALLEL = 4",
                  "RotationState.NON_Y_AXIS", "GTRecipeTypes.BENDER_RECIPES"):
        assert token in src, token
    assert "SECMachines.appendOverclockAndParallelLines(this, textList, BUILT_IN_PARALLEL, parallelLimit())" in src
    assert "SECMachines.appendOverclockAndParallelLines(this, textList, BUILT_IN_PARALLEL, parallelLimit())" in laser_src
    assert "appendOverclockAndParallelLines" in sec_src and "isUvPerfectOverclock" in sec_src
    for absent in ("BATCH_MODE", "setCleanroom", "CleanroomType", "durationMultiplier(1 / 1.2)",
                   "eutMultiplier(0.9)"):
        assert absent not in src, absent

    # Shared UV lossless subtick overclock modifier used by BOTH machines, defined once in SECMachines.
    assert "SECMachines.UV_PERFECT_OVERCLOCK_SUBTICK" in src
    assert "SECMachines.UV_PERFECT_OVERCLOCK_SUBTICK" in laser_src
    assert "OC_NON_PERFECT_SUBTICK" not in src and "OC_NON_PERFECT_SUBTICK" not in laser_src
    assert "RecipeModifier UV_PERFECT_OVERCLOCK_SUBTICK" in sec_src
    for token in ("getOverclockVoltage()", "GTUtil.getOCTierByVoltage(voltage)", "GTValues.UV",
                  "GTRecipeModifiers.OC_PERFECT_SUBTICK", "GTRecipeModifiers.OC_NON_PERFECT_SUBTICK"):
        assert token in sec_src, token

    # Laser numeric target from coordinator: 2.3x speed, 0.8 EU/t kept.
    assert "durationMultiplier(1 / 2.3)" in laser_src and "eutMultiplier(0.8)" in laser_src
    assert "durationMultiplier(1 / 1.5)" not in laser_src

    # Tooltips appended at end without renumbering existing keys.
    assert colors_count(src) == 16 and colors_count(laser_src) == 19
    for name in ("zh_cn.json", "en_us.json"):
        lang = json.loads((LANG_DIR / name).read_text(encoding="utf-8"))
        bp = "sog_enhanced_core.machine.sec_industrial_bender.tooltip."
        lp = "sog_enhanced_core.machine.sec_advanced_industrial_laser_engraver.tooltip."
        assert all(lang.get(bp + str(i)) for i in range(1, 17)) and (bp + "17") not in lang
        assert all(lang.get(lp + str(i)) for i in range(1, 20)) and (lp + "20") not in lang
        assert "UV" in lang[bp + "16"] and "UV" in lang[lp + "19"]

    # Controller assembler recipe (final approved values, 240 items total, IV voltage).
    import os
    import zipfile
    recipe_path = ROOT / "resources/data/gtceu/recipes/assembler/sec_industrial_bender.json"
    rec = json.loads(recipe_path.read_text(encoding="utf-8"))
    assert rec["type"] == "gtceu:assembler"
    assert rec["duration"] == 3200
    assert rec["tickInputs"] == {"eu": [{"content": {"voltage": 7680, "amperage": 1}}]}
    assert rec["inputs"]["fluid"] == [{"content": {"amount": 16000, "value": [{"fluid": "gtceu:polybenzimidazole"}]}}]
    assert rec["outputs"]["item"] == [{"content": {"type": "gtceu:sized", "count": 1, "ingredient": {"item": "gtceu:sec_industrial_bender"}}}]
    exp_items = [
        ("item", "gtceu:large_material_press", 12),
        ("item", "gtceu:iv_bender", 24),
        ("item", "gtceu:iv_electric_motor", 48),
        ("item", "gtceu:iv_conveyor_module", 48),
        ("item", "gtceu:titanium_gearbox", 36),
        ("item", "gtceu:secure_maceration_casing", 48),
        ("tag", "gtceu:circuits/luv", 24),
    ]
    in_items = rec["inputs"]["item"]
    assert len(in_items) <= 9 and len(in_items) == 7, len(in_items)
    got_items = []
    for w in in_items:
        c = w["content"]
        assert c["type"] == "gtceu:sized"
        ing = c["ingredient"]
        kind = "item" if "item" in ing else "tag"
        got_items.append((kind, ing[kind], c["count"]))
    assert sorted(got_items) == sorted(exp_items), (got_items, exp_items)
    assert sum(c["content"]["count"] for c in in_items) == 240

    jar_path = pathlib.Path(os.environ.get(
        "GTCEU_JAR", r"G:\MC\PCL\.minecraft\versions\Sky of Grind\mods\gtceu-1.20.1-7.4.1.jar"))
    assert jar_path.is_file(), jar_path
    with zipfile.ZipFile(jar_path) as z:
        names = set(z.namelist())
        en = json.loads(z.read("assets/gtceu/lang/en_us.json").decode("utf-8"))
        for kind, iid, _cnt in exp_items:
            if kind == "tag":
                rel = iid.split(":", 1)[1]
                assert f"data/gtceu/tags/items/{rel}.json" in names, iid
            else:
                short = iid.split(":", 1)[1]
                assert ("item.gtceu." + short) in en or ("block.gtceu." + short) in en, iid
        assert "material.gtceu.polybenzimidazole" in en

    print("OK bender recipe: 7 item types (<=9) exact counts (sum=240), fluid 16000mB, "
          "7680EU/t@1A, 3200t, all item/tag/fluid references exist in GTCEu jar")

    print("OK industrial bender scheme3: dims 11x5x5, aisles 5x5x11, ctrl=(5, 1, 4), "
          "hatch slots S=55 (entire y=0 layer), y>0 hatch slots=0")
    print(f"OK bender Java matches design coords.json cell-by-cell ({len(by)} solid cells); "
          "no laser hatches, no cheap metal sheets, no industrial-blue casing, no muffler/INPUT_LASER")
    print("OK shared SECMachines.UV_PERFECT_OVERCLOCK_SUBTICK used by both bender and laser engraver; "
          "bender speed=3.0 EUt=0.8, laser speed=2.3 EUt=0.8, tooltip bender=16 / laser=19")
    print("ALL industrial bender offline checks passed.")


if __name__ == "__main__":
    main()
