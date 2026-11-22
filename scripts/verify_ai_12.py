#!/usr/bin/env python3
"""
0.3AI v0.12 门禁断言（verify_ai_12）：对产物 JAR 做结构与行为断言——
版本/资源/新功能符号/退场符号/变更范围/依赖完整性。全绿才允许部署。

v0.12 核心口径（用户指令：本地部署增加春梦蝶模型选择 + 首次默认 deepseek）：
- 新键 ai.auto-setup.model-family（默认 deepseek = 首次默认）；
- AiLocalRuntime：FAMILY_DEEPSEEK/FAMILY_CHUNGMENGDIE 常量 +
  CHUNGMENGDIE_MODEL（hf.co/XingChina/ChunMengDie-0.8B-Qwen3.5-v1.2:Q8_0）
  + normalizeModelFamily（非法值回落 deepseek）+ modelTierFor 家族化
  （chunmengdie 任意预算单档）+ expectedModelSizeGb 春梦蝶 1GB；
- AiManager：autoSetupModelFamily + isOfficiallySupportedModel
  （deepseek/春梦蝶/hf.co 为官方支持）+ 自检双模型口径；
- KERONGCommand：/hbkrg ai 状态页「模型选择」行；
- ConfigManager：config-version 4→5（新键 fillMissing 自动补齐，
  老配置升级零变化）。
v0.11/v0.10/v0.9/v0.8/v0.7 全量符号回归。
"""
import os
import sys
import zipfile

JAR = "/home/z/my-project/ai-v12/build/0.3AI-0.12.jar"
BASE = "/home/z/my-project/ai-v12/build/0.3AI-0.11.jar"
AIR = "/home/z/my-project/tooling/ai-libs/aircompressor-0.27.jar"

EXPECTED_CHANGED = {
    "cn/kerong/penguin/spigot/qqbind/AiManager.class",
    "cn/kerong/penguin/spigot/qqbind/AiLocalRuntime.class",
    "cn/kerong/penguin/spigot/manager/ConfigManager.class",
    "cn/kerong/penguin/spigot/commands/KERONGCommand.class",
    "cn/kerong/penguin/spigot/qqbind/AiChat.class",
    "cn/kerong/penguin/spigot/qqbind/AiManager$ChatMessage.class",
    "cn/kerong/penguin/spigot/qqbind/AiManager$FileStamp.class",
    "cn/kerong/penguin/spigot/qqbind/AiManager$LocalAiStatus.class",
    "cn/kerong/penguin/spigot/qqbind/AiLocalRuntime$PreflightOutcome.class",
    "cn/kerong/penguin/spigot/manager/ConfigManager$Companion.class",
    "cn/kerong/penguin/spigot/commands/KERONGCommand$Companion.class",
}

passed = 0
failed = []


def check(label, cond):
    global passed
    if cond:
        passed += 1
        print(f"  PASS {label}")
    else:
        failed.append(label)
        print(f"  FAIL {label}")


def main():
    if not os.path.isfile(JAR):
        print(f"产物缺失: {JAR}")
        return 1
    z = zipfile.ZipFile(JAR, "r")
    names = z.namelist()
    cn_classes = [n for n in names if n.startswith("cn/kerong/") and n.endswith(".class")]

    print("== 结构 ==")
    check("产物条目数 = 底座（新增 0 / 删除 0）",
          len([n for n in names if not n.endswith("/")]) ==
          len([n for n in zipfile.ZipFile(BASE).namelist() if not n.endswith("/")]))
    check("无重复条目", len(names) == len(set(names)))
    check("MANIFEST 保留", "META-INF/MANIFEST.MF" in names)
    check("kotlin-stdlib 保留", "kotlin/Pair.class" in names)
    check("fastjson 保留", any(n.startswith("com/alibaba/fastjson/") for n in names))
    check("kloping SDK 保留", any(n.startswith("io/github/kloping/") for n in names))
    check("aircompressor 保留", "io/airlift/compress/zstd/ZstdInputStream.class" in names)

    print("== v0.12 符号 ==")
    must = [
        "FAMILY_CHUNGMENGDIE", "FAMILY_DEEPSEEK", "CHUNGMENGDIE_MODEL",
        "hf.co/XingChina/ChunMengDie-0.8B-Qwen3.5-v1.2:Q8_0",
        "normalizeModelFamily", "autoSetupModelFamily", "isOfficiallySupportedModel",
        "春梦蝶", "模型选择：", "官方支持 DeepSeek 系列与春梦蝶",
    ]
    for symbol in must:
        found = any(symbol.encode() in z.read(n) for n in cn_classes)
        if not found:
            found = symbol.encode() in z.read("config.yml") or symbol.encode() in z.read("plugin.yml")
        check(f"符号在位 {symbol[:40]}", found)
    check("ConfigManager 含 model-family 键与 deepseek 默认",
          b"ai.auto-setup.model-family" in z.read("cn/kerong/penguin/spigot/manager/ConfigManager.class")
          and b"deepseek" in z.read("cn/kerong/penguin/spigot/manager/ConfigManager.class"))

    print("== 退场符号 ==")
    check("旧口径「仅官方支持 DeepSeek 系列」已退场",
          all(b"\xe5\xbd\x93\xe5\x89\x8d\xe4\xbb\x85\xe5\xae\x98\xe6\x96\xb9\xe6\x94\xaf\xe6\x8c\x81 DeepSeek"
              not in z.read(n) for n in cn_classes))

    print("== 资源 ==")
    check("plugin.yml 版本 0.12", b"version: '0.12'" in z.read("plugin.yml"))
    check("plugin.yml 主类不变", b"main: cn.kerong.penguin.spigot.KERONGSpigot" in z.read("plugin.yml"))
    check("plugin.yml hbkrg 保持", b"hbkrg:" in z.read("plugin.yml"))
    check("config.yml config-version 5", b"config-version: 5" in z.read("config.yml"))
    check("config.yml model-family 默认 deepseek", 'model-family: "deepseek"'.encode() in z.read("config.yml"))
    check("config.yml 春梦蝶模型名", b"hf.co/XingChina/ChunMengDie-0.8B-Qwen3.5-v1.2:Q8_0" in z.read("config.yml"))
    check("config.yml v0.12 说明段", "v0.12（2026-11-22）更新".encode() in z.read("config.yml"))
    check("config.yml v0.11 说明保持", "v0.11（2026-11-19）更新".encode() in z.read("config.yml"))
    check("config.yml v0.10 说明保持", "v0.10（2026-11-19）修复".encode() in z.read("config.yml"))

    print("== 回归符号 ==")
    regression = [
        "migrateLegacyPromptFile", "cleanupLegacyUserCards", "resetLegacyLabeledContextOnce",
        "findLlamaServer", "repairRuntimeLibLinks", "preflightLlamaServer",
        "hbkrg", "QrLoginManager", "chatLines", "shouldAbortPull",
        "断点续传", "stripInvisibleChars", "crawlerMaxLayers",
    ]
    for symbol in regression:
        check(f"回归符号 {symbol[:36]}",
              any(symbol.encode() in z.read(n) for n in cn_classes))
    check("AiUserDirectory 不复活", "cn/kerong/penguin/spigot/qqbind/AiUserDirectory.class" not in names)

    print("== 变更范围 ==")
    base = zipfile.ZipFile(BASE, "r")
    changed = [n for n in cn_classes if n in base.namelist() and z.read(n) != base.read(n)]
    check("与底座不同的类恰好为预期 11 个" +
          ("" if set(changed) == EXPECTED_CHANGED else f"（差异: {sorted(set(changed) ^ EXPECTED_CHANGED)}）"),
          set(changed) == EXPECTED_CHANGED)
    air = zipfile.ZipFile(AIR, "r")
    check("aircompressor 逐条目一致",
          all(z.read(n) == air.read(n) for n in air.namelist()
              if not n.startswith("META-INF/") and not n.endswith("/") and n in names))

    z.close()
    base.close()
    air.close()
    print(f"\nTOTAL: {passed + len(failed)}  PASS: {passed}  FAIL: {len(failed)}")
    if failed:
        for f in failed:
            print("  - " + f)
    print("RESULT:", "ALL GREEN" if not failed else "HAS FAILURES")
    return 0 if not failed else 1


if __name__ == "__main__":
    sys.exit(main())
