#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""离线校验六张 IV 组装机配方 JSON（仅校验，不修改线上或仓库文件，不触发构建）。

用法：python tests/verify_iv_recipes.py

替代说明（按协调者材料定案，实例 debug.log 已确认）：
- 钨钢大齿轮：GTCEu 7.4.1 无 large gear TagPrefix，用钨钢齿轮 gtceu:tungsten_steel_gear。
- 铱合金板：包内无 iridium_alloy 材料，定案用钌铱合金板 gtceu:ruridit_plate。
长杆与流体管道按 TagPrefix 实际命名格式：long_%s_rod、%s_normal_fluid_pipe。
洁净条件按 CleanroomCondition CODEC：{"type": "cleanroom", "cleanroom": "cleanroom"}（可选 reverse 默认 false）。
"""

import json
import os
import sys
import zipfile
from collections import Counter
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
RECIPE_DIR = ROOT / "resources" / "data" / "gtceu" / "recipes" / "assembler"
GTCEU_JAR = Path(
    os.environ.get(
        "GTCEU_JAR",
        r"G:\MC\PCL\.minecraft\versions\Sky of Grind\mods\gtceu-1.20.1-7.4.1.jar",
    )
)

CLEANROOM_COND = {"type": "cleanroom", "cleanroom": "cleanroom"}
MAX_ITEM_INGREDIENTS = 9  # GTCEu 7.4.1 ASSEMBLER_RECIPES setMaxIOSize(9, 1, 1, 0)
VOLTAGE = 7680
AMPERAGE = 1


def item(key, count):
    return (count, {"item": key})


def tag(key, count):
    return (count, {"tag": key})


# (文件名, 输出物品ID, 时长, 物品[(数量, ingredient)], 流体ID, 流体mB, 是否洁净室)
EXPECTED = [
    (
        "precision_mixing_drive.json",
        "sog_enhanced_core:precision_mixing_drive",
        1600,
        [
            item("gtceu:iv_mixer", 3),
            item("gtceu:iv_electric_motor", 6),
            tag("gtceu:circuits/iv", 6),
            item("gtceu:tungsten_steel_gear", 12),
            item("gtceu:long_tungsten_steel_rod", 12),
            item("gtceu:ruridit_plate", 12),
        ],
        "gtceu:lubricant",
        6000,
        False,
    ),
    (
        "high_pressure_fluid_regulator.json",
        "sog_enhanced_core:high_pressure_fluid_regulator",
        1600,
        [
            item("gtceu:iv_autoclave", 3),
            item("gtceu:iv_electric_pump", 6),
            item("gtceu:iv_fluid_regulator", 3),
            tag("gtceu:circuits/iv", 6),
            item("gtceu:tungsten_steel_normal_fluid_pipe", 12),
            item("gtceu:polytetrafluoroethylene_plate", 24),
        ],
        "gtceu:polytetrafluoroethylene",
        3456,
        False,
    ),
    (
        "precision_circuit_placement.json",
        "sog_enhanced_core:precision_circuit_placement",
        1600,
        [
            item("gtceu:iv_circuit_assembler", 3),
            item("gtceu:iv_robot_arm", 6),
            item("gtceu:iv_sensor", 3),
            item("gtceu:iv_emitter", 3),
            tag("gtceu:circuits/luv", 3),
            item("gtceu:fine_platinum_wire", 96),
        ],
        "gtceu:soldering_alloy",
        3456,
        True,
    ),
    (
        "sec_precision_assembler.json",
        "gtceu:sec_precision_assembler",
        4800,
        [
            item("gtceu:large_assembler", 6),
            item("gtceu:iv_assembler", 24),
            item("gtceu:iv_robot_arm", 24),
            item("gtceu:iv_electric_piston", 24),
            tag("gtceu:circuits/luv", 12),
            item("gtceu:iv_field_generator", 6),
        ],
        "gtceu:soldering_alloy",
        13824,
        True,
    ),
    (
        "sec_high_speed_mixing_array.json",
        "gtceu:sec_high_speed_mixing_array",
        3200,
        [
            item("gtceu:large_mixer", 6),
            item("gtceu:iv_mixer", 24),
            item("gtceu:iv_electric_motor", 24),
            item("gtceu:iv_electric_pump", 24),
            tag("gtceu:circuits/iv", 24),
            item("gtceu:tungsten_steel_gear", 24),
        ],
        "gtceu:lubricant",
        24000,
        False,
    ),
    (
        "sec_multi_stage_circuit_assembler.json",
        "gtceu:sec_multi_stage_circuit_assembler",
        6400,
        [
            item("gtceu:large_circuit_assembler", 6),
            item("gtceu:iv_circuit_assembler", 24),
            item("gtceu:iv_robot_arm", 24),
            item("gtceu:iv_field_generator", 12),
            tag("gtceu:circuits/luv", 24),
            item("gtceu:hpic_chip", 48),
            item("sog_enhanced_core:precision_circuit_placement", 4),
        ],
        "gtceu:soldering_alloy",
        27648,
        True,
    ),
]

# 三控制器合计物品投入（检查多方块合计输入）
EXPECTED_CONTROLLER_ITEM_SUMS = {
    "gtceu:sec_precision_assembler": 96,
    "gtceu:sec_high_speed_mixing_array": 126,
    "gtceu:sec_multi_stage_circuit_assembler": 142,
}


def verify_recipe(entry):
    fname, out_id, duration, exp_items, fluid_id, fluid_amount, cleanroom = entry
    path = RECIPE_DIR / fname
    errors = []
    if not path.is_file():
        return [f"{fname}: 文件不存在"], None

    with path.open(encoding="utf-8") as f:
        try:
            data = json.load(f)
        except Exception as exc:
            return [f"{fname}: JSON 解析失败 {exc}"], None

    if data.get("type") != "gtceu:assembler":
        errors.append(f"{fname}: type 应为 gtceu:assembler，实际 {data.get('type')!r}")
    if data.get("duration") != duration:
        errors.append(f"{fname}: duration 应为 {duration}，实际 {data.get('duration')!r}")

    tick_eu = data.get("tickInputs", {}).get("eu")
    expected_eu = [{"content": {"voltage": VOLTAGE, "amperage": AMPERAGE}}]
    if tick_eu != expected_eu:
        errors.append(f"{fname}: tickInputs.eu 应为 {expected_eu}，实际 {tick_eu!r}")

    out_items = data.get("outputs", {}).get("item")
    expected_out = [
        {"content": {"type": "gtceu:sized", "count": 1, "ingredient": {"item": out_id}}}
    ]
    if out_items != expected_out:
        errors.append(f"{fname}: outputs.item 应为 {expected_out}，实际 {out_items!r}")

    in_items = data.get("inputs", {}).get("item", [])
    if len(in_items) > MAX_ITEM_INGREDIENTS:
        errors.append(f"{fname}: 物品输入种类 {len(in_items)} 超过 {MAX_ITEM_INGREDIENTS} 种限制")
    got_items = []
    for idx, wrapper in enumerate(in_items):
        content = wrapper.get("content", {}) if isinstance(wrapper, dict) else {}
        if content.get("type") != "gtceu:sized":
            errors.append(f"{fname}: 第 {idx} 个物品输入 content.type 不是 gtceu:sized")
        cnt = content.get("count")
        if not isinstance(cnt, int) or isinstance(cnt, bool) or cnt <= 0:
            errors.append(f"{fname}: 第 {idx} 个物品输入 count 非法 {cnt!r}")
        got_items.append((cnt, content.get("ingredient")))

    def freeze_pairs(pairs):
        return Counter((cnt, json.dumps(ing, sort_keys=True)) for cnt, ing in pairs)

    if freeze_pairs(got_items) != freeze_pairs(exp_items):
        errors.append(f"{fname}: 物品输入不匹配\n  期望: {exp_items}\n  实际: {got_items}")

    # 贴装配方细铂线必须保留为单个 count=96 的 sized 项
    if out_id == "sog_enhanced_core:precision_circuit_placement":
        wire_entries = [
            c.get("content", {})
            for c in in_items
            if c.get("content", {}).get("ingredient") == {"item": "gtceu:fine_platinum_wire"}
        ]
        if wire_entries != [
            {"type": "gtceu:sized", "count": 96, "ingredient": {"item": "gtceu:fine_platinum_wire"}}
        ]:
            errors.append(f"{fname}: 细铂线 96 未保留为 1 个 sized 项: {wire_entries!r}")

    expected_fluid = [{"content": {"amount": fluid_amount, "value": [{"fluid": fluid_id}]}}]
    got_fluid = data.get("inputs", {}).get("fluid")
    if got_fluid != expected_fluid:
        errors.append(f"{fname}: 流体输入应为 {expected_fluid}，实际 {got_fluid!r}")

    if "conditions" in data:
        errors.append(f"{fname}: GTCEu uses recipeConditions, not Forge conditions")
    conds = data.get("recipeConditions", [])
    if cleanroom:
        if conds != [CLEANROOM_COND]:
            errors.append(f"{fname}: 洁净室条件应为 {[CLEANROOM_COND]}，实际 {conds!r}")
    elif conds:
        errors.append(f"{fname}: 不应有环境条件，实际 {conds!r}")

    total_items = sum(cnt for cnt, _ in got_items)
    return errors, (out_id, total_items, got_items)


def verify_jar_references():
    """若本机有 GTCEu jar，交叉核对方块/机器 ID 的 lang 与电路 tag 文件存在（离线只读）。"""
    if not GTCEU_JAR.is_file():
        return [], ["未找到 GTCEU_JAR，跳过 jar 内 lang/tag 交叉核对"]
    errors, notes = [], []
    with zipfile.ZipFile(GTCEU_JAR) as z:
        names = set(z.namelist())
        en = json.loads(z.read("assets/gtceu/lang/en_us.json").decode("utf-8"))
        for tag_rel in ("circuits/iv", "circuits/luv"):
            tag_path = f"data/gtceu/tags/items/{tag_rel}.json"
            if tag_path not in names:
                errors.append(f"GTCEu jar 缺少标签文件 {tag_path}")
        block_ids = [
            "iv_mixer", "iv_autoclave", "iv_assembler", "iv_circuit_assembler",
            "large_assembler", "large_mixer", "large_circuit_assembler",
        ]
        for b in block_ids:
            if f"block.gtceu.{b}" not in en:
                errors.append(f"GTCEu jar lang 缺少方块 gtceu:{b}")
        item_ids = [
            "iv_electric_motor", "iv_electric_pump", "iv_fluid_regulator", "iv_robot_arm",
            "iv_sensor", "iv_emitter", "iv_electric_piston", "iv_field_generator", "hpic_chip",
        ]
        for it in item_ids:
            if f"item.gtceu.{it}" not in en:
                errors.append(f"GTCEu jar lang 缺少物品 gtceu:{it}")
        notes.append("GTCEu jar 内机器方块、电动部件、HPIC 物品 lang 与电路 tag 文件核对通过")
    return errors, notes


def main():
    all_errors = []
    results = []
    for entry in EXPECTED:
        errs, info = verify_recipe(entry)
        all_errors.extend(errs)
        if info is not None:
            results.append(info)

    by_id = {r[0]: r[1] for r in results}
    for out_id, expected_sum in EXPECTED_CONTROLLER_ITEM_SUMS.items():
        actual_sum = by_id.get(out_id)
        if actual_sum != expected_sum:
            all_errors.append(f"{out_id}: 物品合计投入应为 {expected_sum}，实际 {actual_sum}")

    jar_errors, notes = verify_jar_references()
    all_errors.extend(jar_errors)
    for n in notes:
        print("[INFO]", n)

    total_all_items = sum(r[1] for r in results)
    if all_errors:
        print(f"[FAIL] 六张配方离线校验失败，共 {len(all_errors)} 个问题：")
        for e in all_errors:
            print("  -", e)
        return 1

    print(f"[PASS] 六张 IV 组装机配方 JSON 全部通过离线校验（6 张合计物品投入 {total_all_items} 件）。")
    for out_id, total_items, _ in results:
        print(f"  - {out_id}: 物品合计 {total_items} 件，7680 EU/t @ 1A，产出 1")
    return 0


if __name__ == "__main__":
    sys.exit(main())
