#!/usr/bin/env python3
"""给反编译后的 DSH-Android 在 Composer 的菜单里插入一条「目标」。

前置事实（踩过的坑，别再踩）：
  · classes3.dex 有 66021 条字符串（> 65535），往它里面加字符串字面量会让既有
    const-string 的 16 位索引溢出，apktool 报 "Unsigned short value out of range: 65539"。
    因此 classes3 只允许新增「类型引用」，文案与回调类全部放 classes4.dex。
  · range 调用 {v4..v14} 只能用 v0..v15；p13 在 .locals 17 下映射成 v30，必须先搬进 v12。

用法：python3 patch.py <反编译出来的 dshsm 目录>
"""
import os
import shutil
import sys

COMPOSER = "smali_classes3/io/github/jackwener/dsh/feature/conversation/ComposerKt.smali"
CLASS_DIR = "io/github/jackwener/dsh/feature/conversation"

ANCHOR = """    invoke-static/range {v4 .. v14}, Lio/github/jackwener/dsh/core/designsystem/PrimitivesKt;->MenuItem(Ljava/lang/String;Lkotlin/jvm/functions/Function0;Ljava/lang/Integer;Ljava/lang/String;ZZZLkotlin/jvm/functions/Function2;Landroidx/compose/runtime/Composer;II)V

    move-object v8, v12"""

INJECT = """    invoke-static/range {v4 .. v14}, Lio/github/jackwener/dsh/core/designsystem/PrimitivesKt;->MenuItem(Ljava/lang/String;Lkotlin/jvm/functions/Function0;Ljava/lang/Integer;Ljava/lang/String;ZZZLkotlin/jvm/functions/Function2;Landroidx/compose/runtime/Composer;II)V

    # ===== dsh-goal-xposed 注入开始 =====
    # range 槽位：v4=标题 v5=回调 v6=图标 v7=描述
    #   v8..v10=布尔0  v11=Function2 0  v12=Composer  v13=0  v14=0xf0
    move-object/from16 v12, p13

    sget-object v4, Lio/github/jackwener/dsh/feature/conversation/GoalMenuInjector;->LABEL:Ljava/lang/String;

    sget-object v7, Lio/github/jackwener/dsh/feature/conversation/GoalMenuInjector;->DESC:Ljava/lang/String;

    sget-object v6, Lio/github/jackwener/dsh/feature/conversation/GoalMenuInjector;->ICON:Ljava/lang/Integer;

    # 回调捕获 ComposerState：本方法第 1 个参数就是它（p0），先搬进 v13 再用。
    # 不要用 v0 —— 它在方法中途可能已被改写成别的对象。
    move-object/from16 v13, p0

    new-instance v5, Lio/github/jackwener/dsh/feature/conversation/GoalSelect;

    invoke-direct {v5, v13}, Lio/github/jackwener/dsh/feature/conversation/GoalSelect;-><init>(Lio/github/jackwener/dsh/feature/conversation/ComposerState;)V

    const/4 v8, 0x0
    const/4 v9, 0x0
    const/4 v10, 0x0
    const/4 v11, 0x0
    const/4 v13, 0x0
    const/16 v14, 0xf0
    invoke-static/range {v4 .. v14}, Lio/github/jackwener/dsh/core/designsystem/PrimitivesKt;->MenuItem(Ljava/lang/String;Lkotlin/jvm/functions/Function0;Ljava/lang/Integer;Ljava/lang/String;ZZZLkotlin/jvm/functions/Function2;Landroidx/compose/runtime/Composer;II)V

    move-object/from16 v8, p13
    # ===== dsh-goal-xposed 注入结束 =====

    move-object v8, v12"""


def main(root: str) -> int:
    path = os.path.join(root, COMPOSER)
    if not os.path.isfile(path):
        print(f"missing: {path}", file=sys.stderr)
        return 2

    text = open(path, encoding="utf-8").read()
    if "dsh-goal-xposed" in text:
        print("already patched")
    else:
        if ANCHOR not in text:
            print("anchor not found (App version changed?)", file=sys.stderr)
            return 1
        open(path, "w", encoding="utf-8").write(text.replace(ANCHOR, INJECT, 1))
        print("patched ComposerKt")

    here = os.path.dirname(os.path.abspath(__file__))
    dest = os.path.join(root, "smali_classes4", CLASS_DIR)
    os.makedirs(dest, exist_ok=True)
    for name in ("GoalMenuInjector.smali", "GoalSelect.smali"):
        shutil.copyfile(os.path.join(here, name), os.path.join(dest, name))
        print("copied", name)
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1] if len(sys.argv) > 1 else "dshsm"))
