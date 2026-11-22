#!/usr/bin/env python3
"""
0.3AI v0.12 打包脚本（沿 v0.5-v0.11 精准覆写范式）：
以 v0.11 产物 0.3AI-0.11.jar 为底座：
- 覆写：v0.12 重编译的 cn/kerong/** 全部类（其中 10 个与底座不同：
  AiManager autoSetupModelFamily + isOfficiallySupportedModel + 自检双模型口径；
  AiLocalRuntime 家族常量 + normalizeModelFamily + modelTierFor 家族化 +
  expectedModelSizeGb 春梦蝶 + runSetup 带家族日志；ConfigManager cv4→5 +
  model-family 新键默认值；KERONGCommand /hbkrg ai 状态页「模型选择」行；
  其余 6 个为同文件嵌套类行号平移（$Companion×2/$PreflightOutcome/
  $ChatMessage/$FileStamp/$LocalAiStatus））
- 覆写：plugin.yml（版本 0.12）、config.yml（v0.12 说明 + model-family
  新键 + config-version 4→5）
- 其余条目（含 io/airlift/**、34 个基础设施类、目录条目、MANIFEST、
  kotlin_module、第三方依赖）原样保留

断言：
- 条目数收支账目精确 / 无重复 / 新增 0 / 删除 0
- v0.12 新符号齐全（FAMILY_CHUNGMENGDIE / CHUNGMENGDIE_MODEL /
  normalizeModelFamily / autoSetupModelFamily / isOfficiallySupportedModel /
  model-family / 春梦蝶 / 模型选择 / config-version: 5 / version: '0.12'）
- v0.11/v0.10/v0.9/v0.8/v0.7 核心符号全部保持
- 底座未触条目原样、aircompressor 逐条目字节一致（来自底座）
- 覆写类与产物逐字节一致
"""
import os
import sys
import zipfile

BASE = "/home/z/my-project/ai-v12/build/0.3AI-0.11.jar"
AIR = "/home/z/my-project/tooling/ai-libs/aircompressor-0.27.jar"
CLASSES = "/home/z/my-project/ai-v12/build/classes"
RESOURCES = "/home/z/my-project/ai-v12/resources"
OUT = "/home/z/my-project/ai-v12/build/0.3AI-0.12.jar"

# v0.12 无删除条目（本轮纯增量功能）
REMOVED_ENTRIES = set()
REPLACED_RESOURCES = {"plugin.yml", "config.yml"}

# v0.12 新增类（本轮无新类：新逻辑全部落在既有类的方法上）
EXPECTED_ADDED = set()

# v0.12 预期与底座不同的重编译类（5 个实质变更 + 6 个同文件嵌套类行号平移）
EXPECTED_CHANGED = {
    # 实质变更
    "cn/kerong/penguin/spigot/qqbind/AiManager.class",
    "cn/kerong/penguin/spigot/qqbind/AiLocalRuntime.class",
    "cn/kerong/penguin/spigot/manager/ConfigManager.class",
    "cn/kerong/penguin/spigot/commands/KERONGCommand.class",
    "cn/kerong/penguin/spigot/qqbind/AiChat.class",  # reasoning 字段兼容（ollama 0.40+）
    # 同文件嵌套类（行号平移）
    "cn/kerong/penguin/spigot/qqbind/AiManager$ChatMessage.class",
    "cn/kerong/penguin/spigot/qqbind/AiManager$FileStamp.class",
    "cn/kerong/penguin/spigot/qqbind/AiManager$LocalAiStatus.class",
    "cn/kerong/penguin/spigot/qqbind/AiLocalRuntime$PreflightOutcome.class",
    "cn/kerong/penguin/spigot/manager/ConfigManager$Companion.class",
    "cn/kerong/penguin/spigot/commands/KERONGCommand$Companion.class",
}

V012_MUST_PRESENT = {
    # v0.12 新符号（本轮主题：双模型选择 + 首次默认 deepseek）
    "FAMILY_CHUNGMENGDIE",
    "FAMILY_DEEPSEEK",
    "CHUNGMENGDIE_MODEL",
    "hf.co/XingChina/ChunMengDie-0.8B-Qwen3.5-v1.2:Q8_0",
    "normalizeModelFamily",
    "autoSetupModelFamily",
    "isOfficiallySupportedModel",
    "model-family",
    "春梦蝶",
    "模型选择：",
    "chunmengdie",
    "官方支持 DeepSeek 系列与春梦蝶",
    "v0.12（2026-11-22）更新",
    "本地部署双模型选择",
    "怎么换成春梦蝶（猫娘）模型",
    "https://huggingface.co/XingChina/ChunMengDie-0.8B-Qwen3.5-v1.2",
    # v0.11 符号保持（回归）
    "migrateLegacyPromptFile",
    "cleanupLegacyUserCards",
    "resetLegacyLabeledContextOnce",
    ".v011-context-reset",
    "你是一个友好的游戏群助手，请简洁回答。",
    "已自动更新为与主线一致",
    "v0.11（2026-11-19）更新",
    # v0.10 符号保持（回归）
    "findLlamaServer",
    "versionedLibLinkNames",
    "repairRuntimeLibLinks",
    "preflightLlamaServer",
    "missingLibsFromLoaderError",
    "llama-server 自检通过",
    "v0.10（2026-11-19）修复",
    # v0.9 符号保持（回归）
    "hbkrg",
    "QrLoginManager",
    "QrCode",
    "closeSessionForCredentialSwap",
    "chatLines",
    "扫码登录",
    # v0.8 符号保持（回归）
    "shouldAbortPull",
    "断点续传",
    "io/airlift/compress/zstd/ZstdInputStream",
    "stripInvisibleChars",
    "crawlerMaxLayers",
    "max-layers",
}

# v0.12 必须退场的符号（旧「仅支持 DeepSeek」口径）
V012_MUST_ABSENT = {
    "当前仅官方支持 DeepSeek 系列模型",  # 旧自检告警文案
}


def main():
    base = zipfile.ZipFile(BASE, "r")
    air = zipfile.ZipFile(AIR, "r")
    names = base.namelist()

    new_classes = {}
    for root, _dirs, files in os.walk(os.path.join(CLASSES, "cn/kerong")):
        for f in files:
            full = os.path.join(root, f)
            arc = os.path.relpath(full, CLASSES).replace(os.sep, "/")
            new_classes[arc] = full

    added = sorted(a for a in new_classes if a not in names)
    base_dirs = [n for n in names if n.endswith("/")]
    file_names = [n for n in names if not n.endswith("/")]
    replaced = [n for n in file_names if n in new_classes and n not in added]
    untouched = [n for n in file_names
                 if n not in REMOVED_ENTRIES and n not in new_classes and n not in REPLACED_RESOURCES]

    out = zipfile.ZipFile(OUT, "w", zipfile.ZIP_DEFLATED)
    for n in base_dirs:  # 本轮无新增包路径，目录条目与底座一致
        out.writestr(zipfile.ZipInfo(n), b"")
    for n in untouched:
        info = base.getinfo(n)
        data = base.read(n)
        new_info = zipfile.ZipInfo(n, date_time=info.date_time)
        new_info.compress_type = info.compress_type
        new_info.external_attr = info.external_attr
        new_info.create_system = info.create_system
        out.writestr(new_info, data)
    for arc, full in sorted(new_classes.items()):
        out.write(full, arc)
    for res in sorted(REPLACED_RESOURCES):
        out.write(os.path.join(RESOURCES, res), res)
    out.close()

    # ---- 断言 ----
    result = zipfile.ZipFile(OUT, "r")
    rnames = result.namelist()
    rdirs = [n for n in rnames if n.endswith("/")]
    cn_classes = [n for n in rnames if n.startswith("cn/kerong/") and n.endswith(".class")]

    ok = True
    def check(label, cond, detail=""):
        nonlocal ok
        print(("  PASS " if cond else "  FAIL ") + label + (f"  [{detail}]" if not cond and detail else ""))
        ok = ok and cond

    print("== 结构 ==")
    check("目录条目与底座一致（本轮无新增包路径）", set(rdirs) == set(base_dirs))
    check("条目数收支账目", len(rnames) == len(base_dirs) + len(untouched) + len(replaced) + len(added) + len(REPLACED_RESOURCES))
    check("条目数 = 底座 + 新增 0 - 删除 0（资源覆写同位）", len(rnames) == len(names) + len(added) - len(REMOVED_ENTRIES))
    check("无重复条目", len(rnames) == len(set(rnames)))
    check("MANIFEST 保留", "META-INF/MANIFEST.MF" in rnames)
    check("第三方依赖保留（fastjson）", any(n.startswith("com/alibaba/fastjson/") for n in rnames))
    check("第三方依赖保留（kloping SDK）", any(n.startswith("io/github/kloping/") for n in rnames))
    check("第三方依赖保留（kotlin-stdlib）", any(n == "kotlin/Pair.class" for n in rnames))
    check("第三方依赖保留（aircompressor，来自底座）",
          "io/airlift/compress/zstd/ZstdInputStream.class" in rnames)
    check("基础设施类继承（BotShared / KERONG / FoliaCompat 等 34 个未触类在位）",
          all(n in rnames for n in [
              "cn/kerong/bot/provider/BotShared.class",
              "cn/kerong/bot/KERONG.class",
              "cn/kerong/bot/ReconnectManager.class",
              "cn/kerong/penguin/spigot/scheduler/FoliaCompat.class",
              "cn/kerong/bot/tools/PluginFileLog.class",
          ]))

    print("== aircompressor 完整性（经底座继承） ==")
    air_all_ok = True
    air_count = 0
    for info in air.infolist():
        n = info.filename
        if n.startswith("META-INF/") or n.endswith("/"):
            continue
        air_count += 1
        if n not in rnames or result.read(n) != air.read(n):
            air_all_ok = False
            print(f"    差异: {n}")
    check(f"aircompressor {air_count} 条目逐条目字节一致", air_all_ok)

    print("== v0.12 新增/删除账目 ==")
    check("新增类恰好为 0 个（新逻辑落在既有类）", set(added) == EXPECTED_ADDED,
          f"实际: {sorted(set(added) ^ EXPECTED_ADDED)}")
    check("删除条目为 0 个", all(arc not in rnames for arc in REMOVED_ENTRIES) and len(REMOVED_ENTRIES) == 0)

    print("== v0.12 内容 ==")
    for symbol in [
        "FAMILY_CHUNGMENGDIE",
        "FAMILY_DEEPSEEK",
        "CHUNGMENGDIE_MODEL",
        "hf.co/XingChina/ChunMengDie-0.8B-Qwen3.5-v1.2:Q8_0",
        "normalizeModelFamily",
        "autoSetupModelFamily",
        "isOfficiallySupportedModel",
    ]:
        check(f"AiLocalRuntime/AiManager 含 {symbol[:34]}",
              symbol.encode() in result.read("cn/kerong/penguin/spigot/qqbind/AiLocalRuntime.class")
              or symbol.encode() in result.read("cn/kerong/penguin/spigot/qqbind/AiManager.class"))
    for symbol in ["chunmengdie", "春梦蝶 ChunMengDie-0.8B"]:
        check(f"KERONGCommand 含 {symbol[:22]}",
              symbol.encode() in result.read("cn/kerong/penguin/spigot/commands/KERONGCommand.class"))
    check("ConfigManager 含 model-family 键与默认值",
          b"ai.auto-setup.model-family" in result.read("cn/kerong/penguin/spigot/manager/ConfigManager.class")
          and b"deepseek" in result.read("cn/kerong/penguin/spigot/manager/ConfigManager.class"))
    check("AiChat 含 reasoning 字段兼容（ollama 0.40+）",
          b"reasoning" in result.read("cn/kerong/penguin/spigot/qqbind/AiChat.class"))
    for symbol in V012_MUST_PRESENT:
        found = any(symbol.encode() in result.read(n) for n in rnames
                    if n.startswith("cn/kerong/") and n.endswith(".class"))
        if not found:
            found = symbol.encode() in result.read("config.yml") or symbol.encode() in result.read("plugin.yml")
        check(f"符号在位 {symbol[:36]}", found)

    print("== v0.12 退场符号 ==")
    for symbol in V012_MUST_ABSENT:
        check(f"旧口径已退场 {symbol[:26]}",
              all(symbol.encode() not in result.read(n) for n in cn_classes))

    print("== 资源 ==")
    check("plugin.yml 版本 0.12", b"version: '0.12'" in result.read("plugin.yml"))
    check("plugin.yml 名称 0.3AI", b"name: 0.3AI" in result.read("plugin.yml"))
    check("plugin.yml 主类不变", b"main: cn.kerong.penguin.spigot.KERONGSpigot" in result.read("plugin.yml"))
    check("plugin.yml 主命令 hbkrg 保持", b"hbkrg:" in result.read("plugin.yml"))
    check("plugin.yml 旧命令 kerong 移除", b"kerong:" not in result.read("plugin.yml"))
    check("plugin.yml usage 保持", b"/hbkrg reload|chs|info|ai|panel|qr|help" in result.read("plugin.yml"))
    check("plugin.yml description 双模型口径",
          b"DeepSeek/ChunMengDie" in result.read("plugin.yml"))
    check("config.yml config-version 升 5", b"config-version: 5" in result.read("config.yml"))
    check("config.yml v0.12 说明段在位", "v0.12（2026-11-22）更新".encode() in result.read("config.yml"))
    check("config.yml model-family 新键默认 deepseek（首次默认）",
        'model-family: "deepseek"'.encode() in result.read("config.yml"))
    check("config.yml 春梦蝶模型名", b"hf.co/XingChina/ChunMengDie-0.8B-Qwen3.5-v1.2:Q8_0" in result.read("config.yml"))
    check("config.yml HuggingFace 主页链接",
          b"https://huggingface.co/XingChina/ChunMengDie-0.8B-Qwen3.5-v1.2" in result.read("config.yml"))
    check("config.yml v0.11 说明保持", "v0.11（2026-11-19）更新".encode() in result.read("config.yml"))
    check("config.yml v0.10 说明保持", "v0.10（2026-11-19）修复".encode() in result.read("config.yml"))
    check("config.yml v0.9 说明保持", "与主线 KERONGPenguin 1.7.6.5 同步".encode() in result.read("config.yml"))
    check("config.yml v0.8 说明保持", "模型下载 3 秒即失败".encode() in result.read("config.yml"))
    check("config.yml max-layers 在位", b"max-layers: 4" in result.read("config.yml"))

    print("== 覆写完整性 ==")
    for arc in new_classes:
        if not arc.endswith(".class"):
            continue
        check(f"类已更新 {arc}", result.read(arc) == open(new_classes[arc], "rb").read())

    print("== 变更范围（v0.12 最小 diff 保证） ==")
    changed = [n for n in new_classes if n in names and result.read(n) != base.read(n)]
    check("与底座不同的重编译类恰好为预期 11 个", set(changed) == EXPECTED_CHANGED,
          f"实际: {sorted(set(changed) ^ EXPECTED_CHANGED)}")
    base_file_names = {n for n in base.namelist() if not n.endswith("/")}
    out_file_names = {n for n in rnames if not n.endswith("/")}
    check("无底座条目被误删", base_file_names.issubset(out_file_names))
    check("新增条目恰好为 0 个（无新类）", out_file_names - base_file_names == EXPECTED_ADDED)
    check("删除条目恰好为 0 个", base_file_names - out_file_names == set())
    check("v0.10 新增类原样继承（TarExtractor $PendingLink / AiLocalRuntime $PreflightOutcome 经重编译）",
          "cn/kerong/penguin/spigot/qqbind/TarExtractor$PendingLink.class" in rnames
          and result.read("cn/kerong/penguin/spigot/qqbind/TarExtractor$PendingLink.class")
          == base.read("cn/kerong/penguin/spigot/qqbind/TarExtractor$PendingLink.class"))
    check("v0.9 扫码类原样继承（QrCode 8 类不被重编译影响）",
          all(result.read(n) == base.read(n) for n in [
              "cn/kerong/bot/QrLoginManager.class",
              "cn/kerong/bot/tools/QrCode.class",
          ]))
    check("v0.11 删除账目保持（AiUserDirectory 不复活）",
          "cn/kerong/penguin/spigot/qqbind/AiUserDirectory.class" not in rnames)

    result.close()
    air.close()
    base.close()

    size = os.path.getsize(OUT)
    print(f"\nOUT: {OUT} ({size / 1024 / 1024:.1f} MB)")
    print("RESULT:", "ALL GREEN" if ok else "HAS FAILURES")
    return 0 if ok else 1


if __name__ == "__main__":
    sys.exit(main())
