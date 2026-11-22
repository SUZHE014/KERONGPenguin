#!/usr/bin/env python3
"""1.7.6.8 覆盖轮门禁（2026-11-22：QQ 绑定验证文案配置被压成单行 JSON 样式修复）。

F 组 本轮核心（YamlTextMerge 回填跟随模板书写风格 + cv65）
  F1 四端 YamlTextMerge 类字节含新方法 templateListItemIndent
  F2 四端 javap：renderEntry 方法签名多出 int 参数（模板项行缩进）
  F3 四端 javap：merge 方法体含 templateListItemIndent 调用（替换路径传风格）
  F4 四端 JAR config.yml：config-version 65 + kick-message 块状模板
  F5 源码：ConfigManager CURRENT_CONFIG_VERSION = 65 + 三份 config.yml = 65
     + renderEntry 块状分支在位
  F6 最小 diff 四端 vs 线上 1.7.6.8 底座：恰 5 类变化
     （ConfigManager + Companion 实质；YamlTextMerge + 排序内联 lambda 实质；
     ConfigFileRebuilder 纯 SMAP 元数据——javap -p -c 与底座一致），
     0 新增 0 删除；资源恰 config.yml 变化
G 组 1.7.6.8 幽灵玩家修复回归（GameChat 结构 + 未再变化由 F6 覆盖）
A/B/C/AJ 组 1.7.6.7 功能回归（签到随机 + qifx + jansi 重定位）
D 组 版本 1.7.6.8 四处（覆盖轮同号）
V 组 官网三件（web 更新后跑）
R 组 通用回归
"""
import json
import os
import re
import subprocess
import sys
import zipfile

REPO = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
DIST = os.path.join(REPO, "build", "dist")
JAVAP = "/home/z/my-project/tooling/jdk-full/bin/javap"
BASE_DIR = os.path.join(REPO, "build", "dist-base-1768")

JARS = {
    "Spigot": os.path.join(DIST, "KERONGPenguin_Spigot-1.7.6.8.jar"),
    "NeoForge": os.path.join(DIST, "KERONGPenguin_NeoForge-1.20.4-1.7.6.8.jar"),
    "Fabric-1204": os.path.join(DIST, "KERONGPenguin_Fabric-1.20.4-1.7.6.8.jar"),
    "Fabric-1201": os.path.join(DIST, "KERONGPenguin_Fabric-1.20.1-1.7.6.8.jar"),
}
BASES = {
    "Spigot": os.path.join(BASE_DIR, "KERONGPenguin_Spigot-1.7.6.8.jar"),
    "NeoForge": os.path.join(BASE_DIR, "KERONGPenguin_NeoForge-1.20.4-1.7.6.8.jar"),
    "Fabric-1204": os.path.join(BASE_DIR, "KERONGPenguin_Fabric-1.20.4-1.7.6.8.jar"),
    "Fabric-1201": os.path.join(BASE_DIR, "KERONGPenguin_Fabric-1.20.1-1.7.6.8.jar"),
}
EXPECTED_CHANGED = {
    # 双覆盖轮合并：对方轮（拦截提示多行修复，04e4e8e）改 GameChat+Companion；
    # 本轮（文案配置格式修复）改 ConfigManager×2 / YamlTextMerge×2 / ConfigFileRebuilder
    "cn/kerong/penguin/spigot/events/GameChat.class",
    "cn/kerong/penguin/spigot/events/GameChat$Companion.class",
    "cn/kerong/penguin/spigot/manager/ConfigManager.class",
    "cn/kerong/penguin/spigot/manager/ConfigManager$Companion.class",
    "cn/kerong/penguin/spigot/manager/ConfigFileRebuilder.class",
    "cn/kerong/penguin/spigot/manager/YamlTextMerge.class",
    "cn/kerong/penguin/spigot/manager/YamlTextMerge$merge$$inlined$sortedByDescending$1.class",
}

pass_n = 0
fail_n = 0
fails = []


def check(name, ok):
    global pass_n, fail_n
    if ok:
        pass_n += 1
        print(f"  PASS {name}")
    else:
        fail_n += 1
        fails.append(name)
        print(f"  FAIL {name}")


def read_entry(jar_path, entry):
    with zipfile.ZipFile(jar_path) as zf:
        return zf.read(entry)


def entry_exists(jar_path, entry):
    with zipfile.ZipFile(jar_path) as zf:
        return entry in zf.namelist()


def find_class(jar_path, class_basename):
    with zipfile.ZipFile(jar_path) as zf:
        names = [n for n in zf.namelist() if n.endswith("/" + class_basename + ".class")]
        return names[0] if names else None


def class_utf8(jar_path, class_basename):
    entry = find_class(jar_path, class_basename)
    if entry is None:
        return ""
    return read_entry(jar_path, entry).decode("utf-8", "surrogateescape")


def javap_text(jar_path, cls_path, extra=("-p",)):
    cls_name = cls_path.replace("/", ".")
    if cls_name.endswith(".class"):
        cls_name = cls_name[: -len(".class")]
    r = subprocess.run([JAVAP, "-cp", jar_path] + list(extra) + [cls_name],
                       capture_output=True, text=True, timeout=120)
    return r.stdout


def classes_of(path):
    out = {}
    with zipfile.ZipFile(path) as zf:
        for n in zf.namelist():
            if n.startswith("cn/kerong/") and n.endswith(".class"):
                out[n] = zf.read(n)
    return out


def main():
    print("== F 组：YamlTextMerge 块状回填修复（本轮核心）==")
    for label, jar in JARS.items():
        utf8 = class_utf8(jar, "YamlTextMerge")
        check(f"F1 {label} YamlTextMerge 含 templateListItemIndent", "templateListItemIndent" in utf8)

    for label, jar in JARS.items():
        entry = find_class(jar, "YamlTextMerge")
        jv = javap_text(jar, entry)
        check(f"F2 {label} renderEntry 签名带 int 模板项行缩进参数",
              "renderEntry(java.lang.String, java.lang.String, java.lang.Object, int)" in jv)

    for label, jar in JARS.items():
        entry = find_class(jar, "YamlTextMerge")
        jv = javap_text(jar, entry, ("-p", "-c"))
        # 2a 替换循环在 3 参 merge 主体内（2 参重载只是转发）
        start = jv.find("merge(java.lang.String, java.util.Map<java.lang.String, ? extends java.lang.Object>, java.util.Set")
        body = jv[start:start + 16000] if start >= 0 else ""
        check(f"F3 {label} merge(3 参) 方法体调用 templateListItemIndent",
              "templateListItemIndent" in body)

    for label, jar in JARS.items():
        cfg = read_entry(jar, "config.yml").decode("utf-8")
        ok = re.search(r"^config-version: 65$", cfg, re.M) is not None
        km = cfg.split("\n")
        idx = [i for i, ln in enumerate(km) if ln == "  kick-message:"]
        ok2 = bool(idx) and idx[0] + 1 < len(km) and km[idx[0] + 1].strip().startswith('- "&c===== QQ')
        check(f"F4 {label} config-version 65 + kick-message 块状模板", ok and ok2)

    cm_src = open(os.path.join(REPO, "server-Spigot/src/main/kotlin/cn/kerong/penguin/spigot/manager/ConfigManager.kt"),
                  encoding="utf-8").read()
    check("F5a 源码 CURRENT_CONFIG_VERSION = 65",
          re.search(r"CURRENT_CONFIG_VERSION = 65", cm_src) is not None)
    for sub in ("server-Spigot", "server-NeoForge", "server-Fabric"):
        cfg = open(os.path.join(REPO, sub, "src/main/resources/config.yml"), encoding="utf-8").read()
        check(f"F5b {sub} config.yml = 65", re.search(r"^config-version: 65$", cfg, re.M) is not None)
    cfr_src = open(os.path.join(REPO, "server-Spigot/src/main/kotlin/cn/kerong/penguin/spigot/manager/ConfigFileRebuilder.kt"),
                   encoding="utf-8").read()
    check("F5c 源码块状回填分支在位（跟随模板书写风格）",
          "templateListItemIndent >= 0" in cfr_src and "1.7.6.8 覆盖轮" in cfr_src)

    # F6a 最小 diff（Spigot 含对方轮 GameChat+Companion = 7 类；NF/Fa 只共享
    # manager 包无 GameChat = 5 类——对方覆盖轮也只重发了 Spigot 包）
    expected_spigot = EXPECTED_CHANGED
    expected_mod = EXPECTED_CHANGED - {
        "cn/kerong/penguin/spigot/events/GameChat.class",
        "cn/kerong/penguin/spigot/events/GameChat$Companion.class",
    }
    for label in JARS:
        old = classes_of(BASES[label])
        new = classes_of(JARS[label])
        added = set(new) - set(old)
        removed = set(old) - set(new)
        changed = {n for n in set(old) & set(new) if old[n] != new[n]}
        expected = expected_spigot if label == "Spigot" else expected_mod
        check(f"F6a {label} 最小 diff（Spigot 7 类 / NF·Fa 5 类，0 增 0 删）",
              added == set() and removed == set() and changed == expected)

    # F6b ConfigFileRebuilder 纯元数据变化（javap -p -c 与底座一致）
    cfr_new = javap_text(JARS["Spigot"], "cn/kerong/penguin/spigot/manager/ConfigFileRebuilder.class", ("-p", "-c"))
    cfr_old = javap_text(BASES["Spigot"], "cn/kerong/penguin/spigot/manager/ConfigFileRebuilder.class", ("-p", "-c"))
    check("F6b ConfigFileRebuilder javap 与底座一致（SMAP 元数据平移无实质变化）",
          cfr_new == cfr_old)

    print("== G 组：1.7.6.8 幽灵玩家修复回归 ==")
    gc_utf8 = class_utf8(JARS["Spigot"], "GameChat")
    check("G1 GameChat 延后一拍结构保持（runOnPlayer/isOnline/kickPlayer）",
          all(k in gc_utf8 for k in ("runOnPlayer", "isOnline", "kickPlayer")))

    print("== A/B/C 组：1.7.6.7 功能回归 ==")
    for label, jar in JARS.items():
        with zipfile.ZipFile(jar) as zf:
            names = zf.namelist()
            ok = all(any(n.endswith("/qqbind/" + e) for n in names) for e in
                     ["CheckinRewardSpec.class", "CheckinRewardSpec$Fixed.class", "CheckinRewardSpec$Range.class"])
        check(f"A1 {label} CheckinRewardSpec 条目在位", ok)
    for label, jar in JARS.items():
        utf8 = class_utf8(jar, "CheckInCommands")
        check(f"B1 {label} CheckInCommands 含「（随机 」标注", "（随机 " in utf8)
    for label, cls in [("Spigot", "KERONGCommand"), ("NeoForge", "NeoForgeCommands"),
                       ("Fabric-1204", "FabricCommands")]:
        utf8 = class_utf8(JARS[label], cls)
        check(f"C1 {label} 命令类含 qifx 与「群发完成」", "qifx" in utf8 and "群发完成" in utf8)

    print("== AJ 组：jansi 重定位回归 ==")
    for label, jar in JARS.items():
        ok1 = entry_exists(jar, "cn/kerong/bot/compat/AnsiCompat.class")
        ok2 = True
        with zipfile.ZipFile(jar) as zf:
            names = zf.namelist()
        targets = [n for n in names if n in (
            "io/github/kloping/qqbot/utils/LoggerImpl.class",
            "io/github/kloping/spt/impls/LoggerImpl.class",
            "io/github/kloping/qqbot/HttpClientConfig.class",
            "io/github/kloping/spt/impls/HttpClientManagerImpl.class",
            "io/github/kloping/spt/impls/HttpClientManagerImpl$Invoker.class",
        )]
        if len(targets) != 5:
            ok2 = False
        for entry in targets:
            data = read_entry(jar, entry)
            if b"cn/kerong/bot/compat/AnsiCompat" not in data or b"org/fusesource/jansi/Ansi" in data:
                ok2 = False
        check(f"AJ1 {label} AnsiCompat 在位 + 五 SDK 类重定位完整", ok1 and ok2)

    print("== D 组：版本与配置（覆盖轮同号 1.7.6.8）==")
    root_gradle = open(os.path.join(REPO, "build.gradle.kts"), encoding="utf-8").read()
    check("D1a 根 gradle 1.7.6.8", 'version = "1.7.6.8"' in root_gradle)
    pyml = read_entry(JARS["Spigot"], "plugin.yml").decode("utf-8")
    check("D1b plugin.yml 1.7.6.8", "version: '1.7.6.8'" in pyml)
    fmj = json.loads(read_entry(JARS["Fabric-1204"], "fabric.mod.json").decode("utf-8"))
    check("D1c fabric.mod.json 1.7.6.8", fmj.get("version") == "1.7.6.8")
    nft = read_entry(JARS["NeoForge"], "META-INF/neoforge.mods.toml").decode("utf-8")
    check("D1d neoforge.mods.toml 1.7.6.8", 'version = "1.7.6.8"' in nft)

    print("== V 组：官网三件（web 更新后跑）==")
    vj_path = os.path.join(REPO, "website", "version.json")
    if os.path.isfile(vj_path):
        vj = json.load(open(vj_path, encoding="utf-8"))
        check("V1 version.json 1.7.6.8 + changelog ≥2 条（幽灵 + 文案格式）",
              vj.get("version") == "1.7.6.8" and len(vj.get("changelog", [])) >= 2)
        joined = "".join(vj["changelog"])
        check("V1b changelog 含文案格式修复关键词", "绑定验证" in joined and ("逐行" in joined or "单行" in joined))
        idx = open(os.path.join(REPO, "website", "index.html"), encoding="utf-8").read()
        check("V2 index.html 1.7.6.8 下载链接", "1.7.6.8" in idx)
        rd = open(os.path.join(REPO, "README.md"), encoding="utf-8").read()
        check("V3 README 1.7.6.8", "1.7.6.8" in rd)
    else:
        print("  （version.json 未更新，V 组跳过——官网更新后重跑）")

    print("== R 组：通用回归 ==")
    perf = class_utf8(JARS["Spigot"], "PerformanceSnapshot")
    check("R1 committedMemoryMb 口径保持", "committedMemoryMb" in perf and "usedMemoryMb" not in perf)
    for label, jar in JARS.items():
        ok = os.path.isfile(jar) and os.path.getsize(jar) > 10_000_000
        check(f"R2 {label} 1.7.6.8 产物在位", ok)

    print()
    print(f"通过 {pass_n}，失败 {fail_n}")
    if fails:
        print("失败项:")
        for f in fails:
            print("  -", f)
    return 1 if fail_n else 0


if __name__ == "__main__":
    sys.exit(main())
