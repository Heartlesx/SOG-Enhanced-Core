"""Offline verification of IVPatterns.java against BBA coords.json (no Minecraft needed)."""
import json
import pathlib
import re
import sys

ROOT = pathlib.Path(__file__).resolve().parents[1]
JAVA = ROOT / "src/com/extrarawstyle/sogcore/multiblock/IVPatterns.java"
GT = "gtceu:"
SOG = "sog_enhanced_core:"

SPECS = [
    (0, "precision", ROOT / "多方块模型存放/iv_precision_v2/coords.json", "N", GT + "large_scale_assembler_casing"),
    (1, "mixer", ROOT / "多方块模型存放/iv_mixer_v1/design_E/coords.json", "IC", GT + "inert_machine_casing"),
    (2, "circuit", ROOT / "多方块模型存放/iv_circuit_v1/design_R2/coords.json", "W", GT + "computer_casing"),
]


def extract_methods(src: str) -> dict:
    result = {}
    for name in ("precision", "mixer", "circuit"):
        m = re.search(r"private static BlockPattern " + name + r"\([^)]*\) \{(.*?)\n    \}", src, re.S)
        assert m, f"missing method {name}"
        result[name] = m.group(1)
    return result


def parse_grid(body: str):
    aisle_blocks = re.findall(r"pattern\.aisle\((.*?)\);", body, re.S)
    aisles = []
    for block in aisle_blocks:
        rows = re.findall(r'"([^"]*)"', block)
        aisles.append(rows)  # aisles: z from D-1 down to 0; rows: y from 0 up
    D = len(aisles)
    H = len(aisles[0])
    W = len(aisles[0][0])
    for rows in aisles:
        assert len(rows) == H
        for r in rows:
            assert len(r) == W, (rows, len(r), W)
    # to grid[(x, y, z)] = char with z ascending 0..D-1
    grid = {}
    for a_idx, rows in enumerate(aisles):
        z = D - 1 - a_idx
        for y, row in enumerate(rows):
            for x, ch in enumerate(row):
                grid[(x, y, z)] = ch
    return W, H, D, grid


def parse_bindings(body: str) -> dict:
    bindings = {}
    for m in re.finditer(r"\.where\('(.)', (.*?)\)\s*(?=\n|$)", body):
        ch, expr = m.group(1), m.group(2)
        blocks = [GT + p for p in re.findall(r'SECMachines\.block\("([^"]+)"\)', expr)]
        blocks += [SOG + p for p in re.findall(r'sogBlock\("([^"]+)"\)', expr)]
        bindings[ch] = (expr, blocks)
    return bindings


def main():
    src = JAVA.read_text(encoding="utf-8")
    methods = extract_methods(src)
    bindings_all = {name: parse_bindings(methods[name]) for name in methods}

    # Global rules on predicates and forbidden IV singleblocks.
    full_no_ws = re.sub(r"\s+", "", src)
    assert "PartAbility.INPUT_LASER" not in src, "INPUT_LASER must not be allowed"
    assert "PartAbility.INPUT_ENERGY).setMinGlobalLimited(1).setMaxGlobalLimited(2)" in full_no_ws
    assert "PartAbility.MAINTENANCE).setExactLimit(1)" in full_no_ws
    assert "PartAbility.PARALLEL_HATCH).setMaxGlobalLimited(1)" in full_no_ws
    assert "SECMachines.ports()" in full_no_ws
    # 精密组装机 v2：机身与基座共用一条仓室能力链，全局数量限制跨符号累计
    assert "TraceabilityPredicatehatches=Predicates.abilities(PartAbility.MAINTENANCE).setExactLimit(1)" in full_no_ws
    assert ".or(Predicates.abilities(PartAbility.INPUT_ENERGY).setMinGlobalLimited(1).setMaxGlobalLimited(2))" in full_no_ws
    assert ".or(Predicates.abilities(PartAbility.PARALLEL_HATCH).setMaxGlobalLimited(1))" in full_no_ws
    assert ".or(SECMachines.ports())" in full_no_ws
    for forbidden in ("iv_mixer", "iv_autoclave", "iv_circuit_assembler"):
        assert forbidden not in src, f"forbidden IV singleblock {forbidden} in IVPatterns.java"
    for idx in (0, 1, 2):
        assert f"case {idx} ->" in src

    for idx, name, path, nk, casing_id in SPECS:
        d = json.loads(path.read_text(encoding="utf-8"))
        W, H, D = d["dims_xyz"]
        jw, jh, jd, grid = parse_grid(methods[name])
        assert (jw, jh, jd) == (W, H, D), (name, (jw, jh, jd), (W, H, D))

        by = {(c["x"], c["y"], c["z"]): c for c in (d.get("coords") or d.get("blocks"))}
        bindings = bindings_all[name]
        used_chars = set(grid.values())
        for ch in used_chars:
            assert ch == " " or ch in bindings, f"{name}: char {ch!r} unbound"

        ctrl_pos = tuple(d["ctrl"])

        if idx == 0:
            # v2 结构：只有基座 B（脱氧钢）接受仓室，机身 N 与其余方块固定
            steel = {"N": GT + "large_scale_assembler_casing", "B": GT + "solid_machine_casing"}
            steel_count = 0
            hatch_cells = 0
            for pos in [(x, y, z) for x in range(W) for y in range(H) for z in range(D)]:
                ch = grid[pos]
                if pos == ctrl_pos:
                    assert ch == "C", f"{name}: controller at {ctrl_pos} is {ch}"
                    assert "Predicates.controller" in bindings["C"][0]
                    continue
                assert ch != "C", f"{name}: extra controller at {pos}"
                c = by.get(pos)
                if ch == " ":
                    assert c is None, f"{name}: air cell {pos} has a block in coords.json"
                    assert "Predicates.air" in bindings[" "][0]
                    continue
                if ch == "#":
                    assert c is None, f"{name}: recess cell {pos} has a block in coords.json"
                    assert "Predicates.any" in bindings["#"][0]
                    continue
                assert c is not None, f"{name}: cell {pos} char {ch} missing in coords.json"
                if ch in steel:
                    assert c["block"] == steel[ch], (pos, c["block"], steel[ch])
                    steel_count += 1
                    if ch == "B":
                        assert ".or(hatches)" in bindings[ch][0], (pos, bindings[ch][0])
                        hatch_cells += 1
                    else:
                        assert ".or(hatches)" not in bindings[ch][0], (pos, bindings[ch][0])
                else:
                    assert bindings[ch][1] == [c["block"]], (pos, c["block"], bindings[ch][1])
            assert steel_count == 114, steel_count
            assert hatch_cells == 45, hatch_cells
            hpos = {(h["x"], h["y"], h["z"]) for h in d["default_hatches"]}
            assert len(hpos) == 8
            assert all(grid[p] == "B" for p in hpos), "default hatches must sit on base cells"
            print(f"OK {name} v2: {W}x{H}x{D}, steel={steel_count}, hatch cells={hatch_cells}, "
                  f"fixed cells={len(by) - steel_count}, controllers=1")
            continue

        if idx == 1:
            # v2 三罐结构：只有正面基座一排 B（惰性机壳，9 格）接受仓室，其余全部固定
            expect = {"B": 9, "K": 36, "N": 59, "T": 36, "P": 15, "U": 6, "G": 6, "D": 3, "R": 2, "C": 1, " ": 187}
            assert ctrl_pos == (4, 1, 1), f"mixer controller expected at (4,1,1), got {ctrl_pos}"
            got = {}
            for pos in [(x, y, z) for x in range(W) for y in range(H) for z in range(D)]:
                ch = grid[pos]
                got[ch] = got.get(ch, 0) + 1
                assert ch != "#", f"{name}: recess char not used"
                if pos == ctrl_pos:
                    assert ch == "C", f"{name}: controller at {ctrl_pos} is {ch}"
                    assert "Predicates.controller" in bindings["C"][0]
                    continue
                assert ch != "C", f"{name}: extra controller at {pos}"
                c = by.get(pos)
                if ch == " ":
                    assert c is None, f"{name}: any cell {pos} has a block in coords.json"
                    assert "Predicates.any" in bindings[" "][0]
                    continue
                assert c is not None, f"{name}: cell {pos} char {ch} missing in coords.json"
                assert bindings[ch][1] == [c["block"]], (pos, c["block"], bindings[ch][1])
                if ch == "B":
                    assert ".or(hatches)" in bindings[ch][0], (pos, bindings[ch][0])
                else:
                    assert ".or(hatches)" not in bindings[ch][0], (pos, bindings[ch][0])
            assert got == expect, (name, got, expect)
            assert all(grid[(x, 0, 0)] == "B" for x in range(W)), "hatch row must be the front base row"
            assert all(grid[(x, y, z)] != "B" for (x, y, z) in grid if not (y == 0 and z == 0))
            hpos = {(h["x"], h["y"], h["z"]) for h in d["default_hatches"]}
            assert len(hpos) == 8
            assert all(grid[p] == "B" for p in hpos), "default hatches must sit on the front base row"
            assert all(h["facing"] == "north" for h in d["default_hatches"])
            print(f"OK {name} v2: {W}x{H}x{D}, hatch cells={got['B']}, fixed cells={len(by) - got['B']}, controllers=1")
            continue

        if idx == 2:
            # v7 拱形洁净隧道：机身 W（计算机外壳，116 格）全部可放仓室，其余零件固定
            expect = {"W": 116, "A": 3, "F": 5, "G": 1, "T": 6, "L": 1, "C": 1, " ": 42}
            got = {}
            for pos in [(x, y, z) for x in range(W) for y in range(H) for z in range(D)]:
                ch = grid[pos]
                got[ch] = got.get(ch, 0) + 1
                assert ch != "#", f"{name}: recess char not used"
                if pos == ctrl_pos:
                    assert ch == "C", f"{name}: controller at {ctrl_pos} is {ch}"
                    assert "Predicates.controller" in bindings["C"][0]
                    continue
                assert ch != "C", f"{name}: extra controller at {pos}"
                c = by.get(pos)
                if ch == " ":
                    assert c is None, f"{name}: any cell {pos} has a block in coords.json"
                    assert "Predicates.any" in bindings[" "][0]
                    continue
                assert c is not None, f"{name}: cell {pos} char {ch} missing in coords.json"
                assert bindings[ch][1] == [c["block"]], (pos, c["block"], bindings[ch][1])
                if ch == "W":
                    assert ".or(hatches)" in bindings[ch][0], (pos, bindings[ch][0])
                else:
                    assert ".or(hatches)" not in bindings[ch][0], (pos, bindings[ch][0])
            assert got == expect, (name, got, expect)
            # 拱形：y=0..2 是 7×5 满机身；y=3 只剩中间 3 层；y=4 只剩中间 1 层过滤器
            assert all(grid[(x, y, z)] != " " for y in range(3) for x in range(W) for z in range(D))
            assert all(grid[(x, 3, z)] != " " for x in range(W) for z in (1, 2, 3))
            assert all(grid[(x, 3, z)] == " " for x in range(W) for z in (0, D - 1))
            assert [grid[(x, 4, 2)] for x in range(W)] == list("WFFFFFW")
            assert all(grid[(x, 4, z)] == " " for x in range(W) for z in (0, 1, 3, 4))
            # 传送带口：左右两端 y=1、z=1..3
            assert all(grid[(x, 1, z)] == "T" for x in (0, W - 1) for z in (1, 2, 3))
            print(f"OK {name} v7: {W}x{H}x{D}, hatch cells={got['W']}, fixed cells={len(by) - got['W']}, controllers=1")
            continue

        hs = d.get("default_hatches") or d.get("hatch_slots") or d.get("hatches")
        hpos = {(h["x"], h["y"], h["z"]) for h in hs if h.get("key") != "K" and h.get("category") != "controller"}
        assert len(hpos) == 8
        slotset = set(hpos) | {
            (x, y, z) for (x, y, z), c in by.items()
            if c["key"] == nk and z > 0 and (x == 0 or x == W - 1 or z == D - 1)
        }
        assert len(slotset) == expected_slots[idx]

        h_actual = {pos for pos, ch in grid.items() if ch == "H"}
        assert h_actual == slotset, f"{name}: H slot mismatch {h_actual ^ slotset}"

        ws_expected = {}
        for (x, y, z), c in by.items():
            k = c["key"]
            if k == "MXI":
                ws_expected[(x, y, z)] = SOG + "precision_mixing_drive"
            elif k in ("ACW", "ACE"):
                ws_expected[(x, y, z)] = SOG + "high_pressure_fluid_regulator"
            elif k in ("S", "SH"):
                assert idx == 2, "SH/S placement only expected in circuit"
                ws_expected[(x, y, z)] = SOG + "precision_circuit_placement"

        for pos in [(x, y, z) for x in range(W) for y in range(H) for z in range(D)]:
            ch = grid[pos]
            if pos == ctrl_pos:
                assert ch == "C", f"{name}: controller at {ctrl_pos} is {ch}"
                assert "Predicates.controller" in bindings["C"][0]
                continue
            assert ch != "C", f"{name}: extra controller at {pos}"
            if pos in slotset:
                assert ch == "H"
                expr = bindings["H"][0]
                assert f'"{casing_id.removeprefix(GT)}"' in expr
                continue
            if pos not in by:
                assert ch == " ", f"{name}: empty cell {pos} filled with {ch}"
                continue
            # non-slot real block: its binding block list must be exactly [expected block]
            expected_block = ws_expected.get(pos, by[pos]["block"])
            actual_blocks = bindings[ch][1]
            assert actual_blocks == [expected_block], (
                f"{name} pos {pos} key {by[pos]['key']}: expected {expected_block}, got {actual_blocks} (char {ch})"
            )

        # also check fixed normal casing char binding
        n_blocks = bindings["N"][1]
        assert n_blocks == [casing_id], (name, n_blocks)
        print(f"OK {name}: {W}x{H}x{D}, slots={len(h_actual)}, controllers=1, ws={len(ws_expected)}, fixed blocks match coords.json")

    print("ALL IVPatterns offline checks passed.")


if __name__ == "__main__":
    main()
