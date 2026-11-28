#!/usr/bin/env python3
"""1.7.6.9 门禁（2026-11-28：其他 Bot 图片消息不再透出链接 + QQ→游戏屏蔽用户名单）。

A 组 版本 1.7.6.9（六处 + NF 双 mods.toml + MOD_VERSION）
B 组 config-version 66 + chat-format.blocked-senders 新键与注释
C 组 新代码字节级断言（QqText 纯函数 / ChatFormat 字段 / ConfigManager 读取 / 两处消费）
D 组 最小 diff 四端 vs 1.7.6.8 底座
E 组 回归（既有方法在位 / 目录条目 / 注释行数不回退）
F 组 官网三件（web 更新后跑，--web 时执行）
"""
import hashlib
import json
import os
import re
import subprocess
import sys
import zipfile

REPO = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
DIST = os.path.join(REPO, "build", "dist")
JAVAP = "/home/z/my-project/tooling/jdk21/bin/javap"

JARS = {
    "Spigot": os.path.join(DIST, "KERONGPenguin_Spigot-1.7.6.9.jar"),
    "NeoForge": os.path.join(DIST, "KERONGPenguin_NeoForge-1.20.4-1.7.6.9.jar"),
    "Fabric-1204": os.path.join(DIST, "KERONGPenguin_Fabric-1.20.4-1.7.6.9.jar"),
    "Fabric-1201": os.path.join(DIST, "KERONGPenguin_Fabric-1.20.1-1.7.6.9.jar"),
}
BASES = {
    "Spigot": os.path.join(DIST, "KERONGPenguin_Spigot-1.7.6.8.jar"),
    "NeoForge": os.path.join(DIST, "KERONGPenguin_NeoForge-1.20.4-1.7.6.8.jar"),
    "Fabric-1204": os.path.join(DIST, "KERONGPenguin_Fabric-1.20.4-1.7.6.8.jar"),
    "Fabric-1201": os.path.join(DIST, "KERONGPenguin_Fabric-1.20.1-1.7.6.8.jar"),
}

# 本轮实质改动 6 类
SUBSTANTIVE = {
    "cn/kerong/bot/tools/QqText.class",
    "cn/kerong/bot/events/GroupMessageHandler.class",
    "cn/kerong/bot/events/commands/PublicCommands.class",
    "cn/kerong/bot/provider/ChatFormat.class",
    "cn/kerong/penguin/spigot/manager/ConfigManager.class",
    "cn/kerong/penguin/spigot/manager/ConfigManager$Companion.class",
}
# ConfigProvider.kt 同文件兄弟类：ChatFormat 增字段 → 全文件行号平移（javap -p -c 应一致）
SAME_FILE_SIBLINGS = {
    "cn/kerong/bot/provider/AdminMode$Companion.class",
    "cn/kerong/bot/provider/ConfigProvider$DefaultImpls.class",
    "cn/kerong/bot/provider/ConfigProvider.class",
    "cn/kerong/bot/provider/CustomCommandDetail.class",
    "cn/kerong/bot/provider/Motd.class",
    "cn/kerong/bot/provider/PlayerEventFormat.class",
}
EXPECTED_CHANGED = {
    "Spigot": SUBSTANTIVE | SAME_FILE_SIBLINGS,
    "NeoForge": SUBSTANTIVE | SAME_FILE_SIBLINGS | {"cn/kerong/penguin/neoforge/KERONGNeoForge.class"},
    "Fabric-1204": SUBSTANTIVE | SAME_FILE_SIBLINGS,
    "Fabric-1201": SUBSTANTIVE | SAME_FILE_SIBLINGS,
}
EXPECTED_RES_CHANGED = {
    "Spigot": {"plugin.yml", "config.yml"},
    "NeoForge": {"META-INF/mods.toml", "META-INF/neoforge.mods.toml", "META-INF/MANIFEST.MF", "config.yml"},
    "Fabric-1204": {"fabric.mod.json", "META-INF/MANIFEST.MF", "config.yml"},
    "Fabric-1201": {"fabric.mod.json", "META-INF/MANIFEST.MF", "config.yml"},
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


def class_bytes(jar_path, class_basename):
    entry = find_class(jar_path, class_basename)
    if entry is None:
        return b""
    return read_entry(jar_path, entry)


def javap_text(jar_path, cls_path, extra=("-p",)):
    cls_name = cls_path.replace("/", ".")
    if cls_name.endswith(".class"):
        cls_name = cls_name[: -len(".class")]
    r = subprocess.run([JAVAP, "-cp", jar_path] + list(extra) + [cls_name],
                       capture_output=True, text=True, timeout=180)
    return r.stdout


def classes_of(path):
    out = {}
    with zipfile.ZipFile(path) as zf:
        for n in zf.namelist():
            if n.startswith("cn/kerong/") and n.endswith(".class"):
                out[n] = hashlib.md5(zf.read(n)).hexdigest()
    return out


def resources_of(path):
    out = {}
    with zipfile.ZipFile(path) as zf:
        for n in zf.namelist():
            if not n.endswith(".class"):
                out[n] = hashlib.md5(zf.read(n)).hexdigest()
    return out


def main():
    print("== A 组：版本 1.7.6.9 ==")
    plugin_yml = read_entry(JARS["Spigot"], "plugin.yml").decode("utf-8")
    check("A1 Spigot plugin.yml version 1.7.6.9", re.search(r"^version: '1\.7\.6\.9'$", plugin_yml, re.M) is not None)
    mods = read_entry(JARS["NeoForge"], "META-INF/mods.toml").decode("utf-8")
    nmods = read_entry(JARS["NeoForge"], "META-INF/neoforge.mods.toml").decode("utf-8")
    check("A2a NF mods.toml version 1.7.6.9", 'version = "1.7.6.9"' in mods)
    check("A2b NF neoforge.mods.toml version 1.7.6.9", 'version = "1.7.6.9"' in nmods)
    check("A2c NF KERONGNeoForge.class 含 1.7.6.9 常量",
          "1.7.6.9".encode() in class_bytes(JARS["NeoForge"], "KERONGNeoForge"))
    for label in ("Fabric-1204", "Fabric-1201"):
        fmj = read_entry(JARS[label], "fabric.mod.json").decode("utf-8")
        check(f"A3 {label} fabric.mod.json version 1.7.6.9", '"version": "1.7.6.9"' in fmj)
    bg = open(os.path.join(REPO, "build.gradle.kts"), encoding="utf-8").read()
    check("A4a 源码 build.gradle.kts 1.7.6.9", 'version = "1.7.6.9"' in bg)
    check("A4b 源码 MOD_VERSION 1.7.6.9",
          'private const val MOD_VERSION = "1.7.6.9"' in open(
              os.path.join(REPO, "server-NeoForge/src/main/kotlin/cn/kerong/penguin/neoforge/KERONGNeoForge.kt"),
              encoding="utf-8").read())
    # 回归：旧版本号不应残留在版本声明处（历史注释不算）
    check("A5 Spigot plugin.yml 无 1.7.6.8", "1.7.6.8" not in plugin_yml)
    check("A5b NF 双 toml 无 1.7.6.8", "1.7.6.8" not in mods and "1.7.6.8" not in nmods)

    print("== B 组：config-version 66 + blocked-senders ==")
    for label, jar in JARS.items():
        cfg = read_entry(jar, "config.yml").decode("utf-8")
        check(f"B1 {label} config-version 66", re.search(r"^config-version: 66$", cfg, re.M) is not None)
        check(f"B2a {label} config.yml 含 blocked-senders: []", re.search(r"^  blocked-senders: \[\]$", cfg, re.M) is not None)
        check(f"B2b {label} 注释说明 QQ 号/OpenID 与屏蔽 Bot",
              "屏蔽用户名单" in cfg and "QQ 号" in cfg and "reload 即时生效" in cfg)
        # 新键必须紧跟 start-with 之后（模板顺序，避免误插到别的段）
        lines = cfg.splitlines()
        idx = [i for i, ln in enumerate(lines) if ln == "  blocked-senders: []"]
        sw = [i for i, ln in enumerate(lines) if ln == '  start-with: "#"']
        check(f"B2c {label} 新键位于 chat-format 段 start-with 之后",
              bool(idx) and bool(sw) and idx[0] > sw[0] and idx[0] - sw[0] <= 8)
    for sub in ("server-Spigot", "server-NeoForge", "server-Fabric"):
        cfg = open(os.path.join(REPO, sub, "src/main/resources/config.yml"), encoding="utf-8").read()
        check(f"B3a {sub} 源码 config-version 66", re.search(r"^config-version: 66$", cfg, re.M) is not None)
        check(f"B3b {sub} 源码含 blocked-senders", "blocked-senders: []" in cfg)
    cm_src = open(os.path.join(REPO, "server-Spigot/src/main/kotlin/cn/kerong/penguin/spigot/manager/ConfigManager.kt"),
                  encoding="utf-8").read()
    check("B4a 源码 CURRENT_CONFIG_VERSION = 66", re.search(r"CURRENT_CONFIG_VERSION = 66\b", cm_src) is not None)
    check("B4b 源码 DEFAULT_VALUES 含新键", '"chat-format.blocked-senders" to' in cm_src)

    print("== C 组：新代码字节级断言 ==")
    for label, jar in JARS.items():
        qt = class_bytes(jar, "QqText")
        check(f"C1a {label} QqText 含 botImagePlaceholder", b"botImagePlaceholder" in qt)
        check(f"C1b {label} QqText 含 isBlockedSender", b"isBlockedSender" in qt)
        check(f"C1c {label} QqText 含 normalizeIdentity", b"normalizeIdentity" in qt)
        check(f"C1d {label} QqText 含图片占位常量", "[图片]".encode("utf-8") in qt)
        cf = class_bytes(jar, "ChatFormat")
        check(f"C2 {label} ChatFormat 含 getBlockedSenders", b"getBlockedSenders" in cf)
        cm = class_bytes(jar, "ConfigManager")
        check(f"C3a {label} ConfigManager 含 chat-format.blocked-senders",
              b"chat-format.blocked-senders" in cm)
        check(f"C3b {label} ConfigManager 含 getStringList 调用", b"getStringList" in cm)
        gm = class_bytes(jar, "GroupMessageHandler")
        check(f"C4a {label} GroupMessageHandler 含 isBotSender", b"isBotSender" in gm)
        check(f"C4b {label} GroupMessageHandler 调用 isBlockedSender", b"isBlockedSender" in gm)
        check(f"C4c {label} GroupMessageHandler 调用 botImagePlaceholder", b"botImagePlaceholder" in gm)
        check(f"C4d {label} GroupMessageHandler 读取 author.bot", b"author" in gm and b"bot" in gm)
        pc = class_bytes(jar, "PublicCommands")
        check(f"C5 {label} PublicCommands /发信息 调用 isBlockedSender", b"isBlockedSender" in pc)
        # javap 结构断言（避免只在常量池出现、实际未接线）
        gm_entry = find_class(jar, "GroupMessageHandler")
        jv = javap_text(jar, gm_entry, ("-p", "-c"))
        check(f"C6a {label} isBotSender 方法在位", "isBotSender(" in jv)
        check(f"C6b {label} forwardFullGroupMessage 体内调用屏蔽判定",
              "isBlockedSender" in jv and "botImagePlaceholder" in jv)
        qt_entry = find_class(jar, "QqText")
        qj = javap_text(jar, qt_entry, ("-p",))
        check(f"C6c {label} QqText 方法签名 public 可调",
              "public final boolean isBlockedSender(java.util.List<java.lang.String>, java.lang.String, java.lang.String)" in qj)
        check(f"C6d {label} botImagePlaceholder 签名",
              "botImagePlaceholder(java.lang.String)" in qj)

    print("== D 组：最小 diff vs 1.7.6.8 底座 ==")
    for label in JARS:
        new = classes_of(JARS[label])
        base = classes_of(BASES[label])
        changed = {n for n in new if n in base and base[n] != new[n]}
        added = {n for n in new if n not in base}
        removed = {n for n in base if n not in new}
        check(f"D1a {label} 变化类集合精确匹配（{len(changed)} 类）", changed == EXPECTED_CHANGED[label])
        check(f"D1b {label} 0 新增类", not added)
        check(f"D1c {label} 0 删除类", not removed)
        nr = resources_of(JARS[label]); br = resources_of(BASES[label])
        rchanged = {n for n in nr if n in br and br[n] != nr[n]}
        radded = {n for n in nr if n not in br}
        rremoved = {n for n in br if n not in nr}
        check(f"D2 {label} 资源变化精确匹配（{sorted(rchanged)}）",
              rchanged == EXPECTED_RES_CHANGED[label] and not radded and not rremoved)
        for cls in sorted(SAME_FILE_SIBLINGS):
            a = javap_text(BASES[label], cls, ("-p", "-c"))
            b = javap_text(JARS[label], cls, ("-p", "-c"))
            check(f"D3 {label} {cls.split('/')[-1]} javap -p -c 与底座一致", a == b)

    print("== E 组：回归 ==")
    for label, jar in JARS.items():
        qt = class_bytes(jar, "QqText")
        for m in (b"sanitize", b"extractQuote", b"isMergedForward", b"stripLeadingMentionPlaceholders"):
            check(f"E1 {label} QqText 保留既有方法 {m.decode()}", m in qt)
        with zipfile.ZipFile(jar) as zf:
            dirs = sum(1 for n in zf.namelist() if n.endswith("/"))
        threshold = 700 if label == "Spigot" else 650
        check(f"E2 {label} 目录条目 {dirs} >= {threshold}", dirs >= threshold)
        cfg = read_entry(jar, "config.yml").decode("utf-8")
        base_cfg = read_entry(BASES[label], "config.yml").decode("utf-8")
        check(f"E3 {label} 注释行数不回退", sum(1 for ln in cfg.splitlines() if ln.lstrip().startswith("#"))
              >= sum(1 for ln in base_cfg.splitlines() if ln.lstrip().startswith("#")))
    check("E4 Spigot 含 GameChat 类", find_class(JARS["Spigot"], "GameChat") is not None)
    for label in ("NeoForge", "Fabric-1204", "Fabric-1201"):
        check(f"E5 {label} 不含 GameChat（Spigot 独有）", find_class(JARS[label], "GameChat") is None)

    if "--web" in sys.argv:
        print("== F 组：官网三件 ==")
        vj = open(os.path.join(REPO, "website/version.json"), encoding="utf-8").read()
        check("F1 version.json 版本 1.7.6.9", '"version": "1.7.6.9"' in vj)
        check("F2 version.json 首条 changelog 为本版图片修复",
              vj.index("图片消息修复") < vj.index("屏蔽用户名单"))
        vdata = json.loads(vj)
        check("F3 version.json 条目全为字符串且两条", len(vdata["changelog"]) == 2
              and all(isinstance(x, str) for x in vdata["changelog"]))
        ih = open(os.path.join(REPO, "website/index.html"), encoding="utf-8").read()
        check("F4 index.html 主下载框 1.7.6.9", "1.7.6.9" in ih)
        check("F5 index.html 含两个新 JAR 链接",
              "KERONGPenguin_Spigot-1.7.6.9.jar" in ih and "KERONGPenguin_NeoForge-1.20.4-1.7.6.9.jar" in ih)
        th = open(os.path.join(REPO, "website/tutorial.html"), encoding="utf-8").read()
        check("F6 tutorial.html 含 blocked-senders 教程", "blocked-senders" in th)

    print(f"\n结果：{pass_n} PASS / {fail_n} FAIL")
    if fails:
        print("失败项：")
        for f in fails:
            print("  -", f)
        sys.exit(1)


if __name__ == "__main__":
    main()
