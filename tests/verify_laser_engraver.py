"""Offline verification of AdvancedIndustrialLaserEngraver.java against A_龙门式_改版 coords.json."""
import json
import pathlib
import re

ROOT = pathlib.Path(__file__).resolve().parents[1]
JAVA = ROOT / "src/com/extrarawstyle/sogcore/multiblock/AdvancedIndustrialLaserEngraver.java"
MODEL_JSON = ROOT / "resources/assets/gtceu/models/block/machine/sec_advanced_industrial_laser_engraver.json"
LANG_DIR = ROOT / "resources/assets/sog_enhanced_core/lang"
DESIGN_DIR = ROOT / "多方块模型存放/zpm_laser_v2/designs/A_龙门式_改版"
GT = "gtceu:"

EXPECTED_FIXED = {
    "D": [GT + "plascrete"],
    "W": [GT + "high_power_casing"],
    "V": [GT + "computer_heat_vent"],
    "A": [GT + "assembly_line_grating"],
    "G": [GT + "cleanroom_glass"],
    "K": [GT + "solid_machine_casing"],
    "H": [GT + "laser_hazard_sign_block"],
    "L": [GT + "magenta_borderless_lamp"],
    "P": [GT + "superconducting_coil"],
    "T": [GT + "hssg_coil_block"],
}


def parse_grid(body: str):
    blocks = re.findall(r"pattern\.aisle\((.*?)\);", body, re.S)
    assert len(blocks) == 7, f"aisle count {len(blocks)} != 7"
    grid = {}
    for a_idx, block in enumerate(blocks):
        rows = re.findall(r'"([^"]*)"', block)
        assert len(rows) == 7, f"aisle {a_idx} rows {len(rows)} != 7"
        for y, row in enumerate(rows):
            assert len(row) == 7, f"aisle {a_idx} y={y} len {len(row)} != 7"
            for x, ch in enumerate(row):
                grid[(x, y, a_idx)] = ch  # first aisle = back z=0, last aisle = front z=6
    return grid


def parse_bindings(body: str):
    bindings = {}
    for m in re.finditer(r"\.where\('(.)', (.*?)\)\s*\n", body):
        ch, expr = m.group(1), m.group(2)
        blocks = [GT + p for p in re.findall(r'SECMachines\.block\("([^"]+)"\)', expr)]
        bindings[ch] = (expr, blocks)
    return bindings


def main():
    src = JAVA.read_text(encoding="utf-8")
    m = re.search(r"private static BlockPattern createPattern\([^)]*\) \{(.*?)\n    \}", src, re.S)
    assert m, "createPattern not found"
    body = m.group(1)
    grid = parse_grid(body)
    bindings = parse_bindings(body)

    d = json.loads((DESIGN_DIR / "coords.json").read_text(encoding="utf-8"))
    assert d["dims_xyz"] == [7, 7, 7], d["dims_xyz"]
    by = {(c["x"], c["y"], c["z"]): c["key"] for c in d["coords"]}

    for (x, y, z), ch in grid.items():
        pos = (x, y, z)
        expected_key = by.get(pos)
        assert ch == (expected_key if expected_key is not None else " "), (
            f"cell {pos} java char {ch!r} != coords.json key {expected_key!r}"
        )

    # Controller at front aisle (z=6), y=2, x=3 and unique.
    ctrl_pos = (3, 2, 6)
    assert d["ctrl"] == [3, 2, 6]
    assert [p for p, ch in grid.items() if ch == "C"] == [ctrl_pos]
    assert "Predicates.controller" in bindings["C"][0]

    # 22 hatch slots, all on y=1; all y=1 high_power_casing positions are S, none are W.
    s_pos = {p for p, ch in grid.items() if ch == "S"}
    assert len(s_pos) == 22, len(s_pos)
    assert all(y == 1 for (_, y, _) in s_pos)
    assert {tuple(p) for p in d["hatch"]} == s_pos and d["hatch_count"] == 22
    for x in range(7):
        for z in range(7):
            ch = grid[(x, 1, z)]
            if ch in ("W", "S"):
                assert ch == "S", f"y=1 casing at {(x, 1, z)} is W instead of S"
            else:
                assert ch in ("V", "A"), f"unexpected y=1 cell {(x, 1, z)} char {ch}"
    assert grid[(2, 1, 0)] == "V" and grid[(4, 1, 0)] == "V", "heat vents must stay fixed"
    w_pos = {p for p, ch in grid.items() if ch == "W"}
    assert len(w_pos) == 36 and all(y > 1 for (_, y, _) in w_pos)

    # Predicate bindings: S allows high_power_casing + whitelisted hatches; W is fixed casing only.
    s_expr, s_blocks = bindings["S"]
    assert s_expr == "hatchCasing"
    w_expr, w_blocks = bindings["W"]
    assert w_expr == 'Predicates.blocks(SECMachines.block("high_power_casing"))', w_expr
    assert w_blocks == [GT + "high_power_casing"]

    hm = re.search(r"TraceabilityPredicate hatchCasing = (.*?);", body, re.S)
    assert hm, "hatchCasing predicate not found"
    hp = re.sub(r"\s+", "", hm.group(1))
    assert hp.startswith('Predicates.blocks(SECMachines.block("high_power_casing"))')
    assert "PartAbility.MAINTENANCE).setExactLimit(1)" in hp
    assert "PartAbility.INPUT_ENERGY).setMinGlobalLimited(1).setMaxGlobalLimited(2)" in hp
    assert "PartAbility.PARALLEL_HATCH).setMaxGlobalLimited(1)" in hp
    assert "SECMachines.ports()" in hp

    assert " " in bindings and bindings[" "][0] == "Predicates.any()"
    assert bindings["D"][1] == EXPECTED_FIXED["D"]
    for ch, blocks in EXPECTED_FIXED.items():
        assert bindings[ch][1] == blocks, (ch, bindings[ch][1], blocks)
        assert "Predicates.blocks(" in bindings[ch][0]

    for forbidden in (
        "laser_target_hatch", "laser_source_hatch", "iv_4096a_laser_target_hatch",
        "PartAbility.INPUT_LASER", "PartAbility.MUFFLER", "NotifiableLaserContainer",
        "getEnergyContainer", "laser_safe_engraving_casing",
    ):
        assert forbidden not in src, f"forbidden token in Java: {forbidden}"

    # Appearance and casing texture.
    flat = re.sub(r"\s+", "", src)
    assert '.appearanceBlock(() -> SECMachines.block("high_power_casing"))'.replace(" ", "") in flat
    assert 'newResourceLocation("gtceu","block/casings/hpca/high_power_casing")' in flat
    mj = json.loads(MODEL_JSON.read_text(encoding="utf-8"))
    assert mj["texture_overrides"]["all"] == "gtceu:block/casings/hpca/high_power_casing"

    # Numeric modifiers (speed updated to 2.3x per user decision), shared UV modifier, 19-line tooltip.
    for token in ("durationMultiplier(1 / 2.3)", "eutMultiplier(0.8)", "BUILT_IN_PARALLEL = 8",
                  "SECMachines.UV_PERFECT_OVERCLOCK_SUBTICK", "BATCH_MODE", "STERILE_CLEANROOM"):
        assert token in src, token
    assert "OC_NON_PERFECT_SUBTICK" not in src and "durationMultiplier(1 / 1.5)" not in src
    mcolors = re.search(r"COLORS = \{(.*?)\};", src, re.S)
    assert mcolors and len(re.findall(r"ChatFormatting\.\w+", mcolors.group(1))) == 19
    sec_src = (ROOT / "src/com/extrarawstyle/sogcore/multiblock/SECMachines.java").read_text(encoding="utf-8")
    assert "UV_PERFECT_OVERCLOCK_SUBTICK" in sec_src and "GTValues.UV" in sec_src
    assert "SECMachines.appendOverclockAndParallelLines(this, textList, BUILT_IN_PARALLEL, parallelLimit())" in src
    for name in ("zh_cn.json", "en_us.json"):
        lang = json.loads((LANG_DIR / name).read_text(encoding="utf-8"))
        prefix = "sog_enhanced_core.machine.sec_advanced_industrial_laser_engraver.tooltip."
        vals = [lang.get(prefix + str(i)) for i in range(1, 20)]
        assert all(vals), f"missing tooltip lines in {name}"
        assert prefix + "20" not in lang
        assert "UV" in lang[prefix + "19"]

    print(f"OK laser engraver gantry: dims 7x7x7, aisles=7x7x7, ctrl={ctrl_pos}, "
          f"hatch slots S={len(s_pos)} (all y=1), fixed W={len(w_pos)}, heat vents V at (2,1,0)/(4,1,0)")
    print(f"OK Java pattern matches design A_rev coords.json cell-by-cell ({len(by)} solid cells); "
          f"no laser target/source hatch, no INPUT_LASER, no muffler, no getEnergyContainer override")
    print("ALL laser engraver offline checks passed.")


if __name__ == "__main__":
    main()
