#!/usr/bin/env python3
"""1.7.6.8 门禁（2026-11-22：Arclight 混合端「未绑定新玩家被踢后服务器
列表一直显示在线」幽灵玩家修复）。

G 组 幽灵玩家修复（首轮核心，Spigot 端——Arclight 跑的正是 Spigot 构建）
  G1 GameChat 类字节含 runOnPlayer / isOnline / kickPlayer / KERONGPenguin
     / generateCode / formatKickMessage（延后一拍结构 + 绑定码链路）
  G2 javap：enforceJoinBinding 方法体含 FoliaCompat.runOnPlayer 调用
     与兜底直接 kickPlayer（拿不到插件实例时门禁不失效）
  G3 javap：lambda 合成方法（enforceJoinBinding$lambda$*）先 isOnline
     守卫再 kickPlayer（玩家已下线不重复踢）
  G4 最小 diff：四端 vs 线上 1.7.6.7 底座——恰 2 类变化（GameChat +
     同文件 Companion 行号平移），0 新增 0 删除（Spigot 端全量比对）
  G5 Companion javap -p -c 与底座完全一致（行号平移无实质变化）
  G6 FoliaCompat.runOnPlayer 方法在位（四端；下一拍 + 实体线程语义）
  G7 修复源码在位：GameChat.kt 延后注释 + runOnPlayer 调用；
     NeoForge 端既有延后口径（submitLater(1L)）未回退；Fabric 端
     限制模式（BindRestrict）未变化

K 组 QQ 拦截提示多行修复（1.7.6.8 覆盖轮：disallow 丢行 → 统一加入后踢出）
  根因（真机实证 Arclight-forge 1.20.1 + 协议客户端抓包）：CraftBukkit 系
  （Spigot/Arclight/Mohist 全部）处理 PlayerLoginEvent.disallow 时经
  CraftChatMessage.fromStringOrNull(kickMessage)——\n 被拆成多个 Component
  后只取第一个，多行绑定提示只剩标题行、绑定码不可见；而 kickPlayer 路径
  （disconnect(String)）保留 \n，客户端 1.18.2–1.21.1 的踢出界面（已六版本
  实测 DisconnectedScreen→MultiLineLabel→Font.split→StringSplitter）全部按
  \n 正确分行。修复 = 老玩家拒入从 disallow 改为统一走 enforceJoinBinding
  的加入后 kickPlayer（新老玩家单段策略）。
  K1 字节码层 disallow 拒入路径移除（无 KICK_OTHER/disallow/hasServerPlayerData）
  K2 onPlayerLogin 只建档不拒入（无踢出/生成码调用，保留建档+假人豁免）
  K3 enforceJoinBinding 统一踢出链路完整（generateCode+formatKickMessage+kickPlayer）
  K4 源码根因注释在位（fromStringOrNull 丢行 / 统一路径说明，防退化）

A/B/C 组 1.7.6.7 功能回归（签到随机奖励 + qifx 群发）
AJ 组 1.7.6.7 覆盖轮 jansi 重定位回归
D 组 版本 1.7.6.8 四处 + config-version 64 保持（本轮无新配置键）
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
BASE_1767 = "/home/z/my-project/arclight-setup/KERONGPenguin_Spigot-1.7.6.7_live.jar"

JARS = {
    "Spigot": os.path.join(DIST, "KERONGPenguin_Spigot-1.7.6.8.jar"),
    "NeoForge": os.path.join(DIST, "KERONGPenguin_NeoForge-1.20.4-1.7.6.8.jar"),
    "Fabric-1204": os.path.join(DIST, "KERONGPenguin_Fabric-1.20.4-1.7.6.8.jar"),
    "Fabric-1201": os.path.join(DIST, "KERONGPenguin_Fabric-1.20.1-1.7.6.8.jar"),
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
    print("== G 组：幽灵玩家修复（Spigot 端延后一拍踢出）==")
    gc_utf8 = class_utf8(JARS["Spigot"], "GameChat")
    check("G1 GameChat 字节含延后一拍结构（runOnPlayer/isOnline/kickPlayer/KERONGPenguin/绑定码链路）",
          all(k in gc_utf8 for k in ("runOnPlayer", "isOnline", "kickPlayer", "KERONGPenguin",
                                     "generateCode", "formatKickMessage")))
    gc_entry = find_class(JARS["Spigot"], "GameChat")
    jv = javap_text(JARS["Spigot"], gc_entry, ("-p", "-c"))
    m_start = jv.find("private final void enforceJoinBinding(")
    m_end = jv.find("private final void", m_start + 10)
    body = jv[m_start:m_end if m_end > 0 else m_start + 4000]
    check("G2a enforceJoinBinding 调 FoliaCompat.runOnPlayer",
          "FoliaCompat.runOnPlayer" in body)
    check("G2b enforceJoinBinding 含兜底直接 kickPlayer（插件实例缺失时）",
          "Player.kickPlayer" in body)
    check("G2c enforceJoinBinding 无同步踢出的旧形态（kickPlayer 全部经守卫/调度）",
          body.count("kickPlayer") == 1)

    # lambda 合成方法：isOnline 守卫 + kickPlayer
    lam = re.search(r"private static final void (enforceJoinBinding\$lambda\$\d+)\(", jv)
    check("G3a lambda 合成方法存在", lam is not None)
    if lam:
        l_start = jv.find(lam.group(0))
        l_end = jv.find("private static final void", l_start + 10)
        l_body = jv[l_start:l_end if l_end > 0 else l_start + 800]
        check("G3b lambda 先 isOnline 守卫再 kickPlayer",
              "Player.isOnline" in l_body and "Player.kickPlayer" in l_body
              and l_body.find("isOnline") < l_body.find("kickPlayer"))

    # G4 最小 diff（Spigot 全量 cn/kerong 比对；双覆盖轮合并后 = 幽灵修复
    # GameChat+Companion + 文案配置格式修复 ConfigManager×2/YamlTextMerge×2/
    # ConfigFileRebuilder，共 7 类，0 增 0 删）
    old = classes_of(BASE_1767)
    new = classes_of(JARS["Spigot"])
    added = set(new) - set(old)
    removed = set(old) - set(new)
    changed = {n for n in set(old) & set(new) if old[n] != new[n]}
    check("G4 最小 diff：恰 7 类变化（幽灵 GameChat+Companion + 文案格式 5 类），0 增 0 删",
          added == set() and removed == set()
          and changed == {
              "cn/kerong/penguin/spigot/events/GameChat.class",
              "cn/kerong/penguin/spigot/events/GameChat$Companion.class",
              "cn/kerong/penguin/spigot/manager/ConfigManager.class",
              "cn/kerong/penguin/spigot/manager/ConfigManager$Companion.class",
              "cn/kerong/penguin/spigot/manager/YamlTextMerge.class",
              "cn/kerong/penguin/spigot/manager/YamlTextMerge$merge$$inlined$sortedByDescending$1.class",
              "cn/kerong/penguin/spigot/manager/ConfigFileRebuilder.class",
          },
          )

    # G5 Companion 实质一致（javap -p -c 对比底座）
    comp_entry = find_class(JARS["Spigot"], "GameChat$Companion")
    jv_new = javap_text(JARS["Spigot"], comp_entry, ("-p", "-c"))
    comp_entry_old = find_class(BASE_1767, "GameChat$Companion")
    jv_old = javap_text(BASE_1767, comp_entry_old, ("-p", "-c"))
    check("G5 Companion javap 与底座一致（仅行号表平移）", jv_new == jv_old)

    for label, jar in JARS.items():
        fc = class_utf8(jar, "FoliaCompat")
        check(f"G6 {label} FoliaCompat.runOnPlayer 在位", "runOnPlayer" in fc)

    gc_src = open(os.path.join(REPO, "server-Spigot/src/main/kotlin/cn/kerong/penguin/spigot/events/GameChat.kt"),
                  encoding="utf-8").read()
    check("G7a 源码：延后一拍注释 + runOnPlayer 调用 + isOnline 守卫",
          "延后一拍" in gc_src and "FoliaCompat.runOnPlayer" in gc_src
          and "player.isOnline" in gc_src)
    nf_src = open(os.path.join(REPO, "server-NeoForge/src/main/kotlin/cn/kerong/penguin/neoforge/NeoForgeEvents.kt"),
                  encoding="utf-8").read()
    check("G7b NeoForge 端延后口径未回退（submitLater(1L)）", "submitLater(1L)" in nf_src)
    fa_utf8 = class_utf8(JARS["Fabric-1204"], "BindRestrict")
    check("G7c Fabric 端限制模式未变化（BindRestrict 在位含超时踢出）",
          "BindRestrict" and "绑定超时" in fa_utf8)

    print("== K 组：QQ 拦截提示多行修复（1.7.6.8 覆盖轮：disallow 丢行→统一加入后踢出）==")
    # K1 disallow 拒入路径整体移除（字节码层：无 KICK_OTHER / disallow / hasServerPlayerData）
    check("K1a GameChat 字节无 KICK_OTHER（disallow 拒入移除）",
          "KICK_OTHER" not in gc_utf8)
    check("K1b GameChat 字节无 hasServerPlayerData（老玩家判定随 disallow 分支删除）",
          "hasServerPlayerData" not in gc_utf8)
    check("K1c GameChat 字节无 PlayerLoginEvent.disallow 调用",
          "disallow" not in jv)
    # K2 onPlayerLogin 方法体：不放行拒入、不生成码、不踢人（只建档）
    m2_start = jv.find("public final void onPlayerLogin(")
    m2_end = jv.find("public final void", m2_start + 10) if m2_start > 0 else -1
    login_body = jv[m2_start:m2_end if m2_end > 0 else m2_start + 4000] if m2_start > 0 else ""
    check("K2a onPlayerLogin 方法体存在", m2_start > 0)
    check("K2b onPlayerLogin 不含 kickPlayer / generateCode / formatKickMessage / isBoundByUuid",
          login_body != "" and not any(k in login_body for k in
                                       ("kickPlayer", "generateCode", "formatKickMessage", "isBoundByUuid")))
    check("K2c onPlayerLogin 保留建档（getOrCreateQuuidByUuid）与假人豁免（isLocalFakeLogin）",
          "getOrCreateQuuidByUuid" in login_body and "isLocalFakeLogin" in login_body)
    # K3 enforceJoinBinding 统一路径：新老玩家都在此踢出（绑定码链路完整）
    check("K3 enforceJoinBinding 含 generateCode + formatKickMessage + kickPlayer（统一踢出链路）",
          all(k in body for k in ("generateCode", "formatKickMessage", "kickPlayer")))
    # K4 源码根因注释在位（防退化：后续改动能追溯为什么不用 disallow）
    check("K4a 源码含根因注释（fromStringOrNull 丢行 / 只显示最上面一行）",
          "fromStringOrNull" in gc_src and "只显示最上面一行" in gc_src)
    check("K4b 源码 enforceJoinBinding KDoc 含统一路径说明",
          "统一路径" in gc_src and "新老玩家都在此拦截" in gc_src)


    print("== A/B/C 组：1.7.6.7 功能回归 ==")
    for label, jar in JARS.items():
        with zipfile.ZipFile(jar) as zf:
            names = zf.namelist()
            ok = all(any(n.endswith("/qqbind/" + e) for n in names) for e in
                     ["CheckinRewardSpec.class", "CheckinRewardSpec$Fixed.class", "CheckinRewardSpec$Range.class"])
        check(f"A1 {label} CheckinRewardSpec 条目在位", ok)
    spec_cls = find_class(JARS["Spigot"], "CheckinRewardSpec")
    jv_spec = javap_text(JARS["Spigot"], spec_cls)
    flat = " ".join(jv_spec.split())
    check("A2 @JvmStatic parse/parseQuietly 静态直挂外类",
          "static final cn.kerong.penguin.spigot.qqbind.CheckinRewardSpec parse(" in flat
          and "static final cn.kerong.penguin.spigot.qqbind.CheckinRewardSpec parseQuietly(" in flat)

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

    print("== D 组：版本与配置 ==")
    root_gradle = open(os.path.join(REPO, "build.gradle.kts"), encoding="utf-8").read()
    check("D1a 根 gradle 1.7.6.8", 'version = "1.7.6.8"' in root_gradle)
    pyml = read_entry(JARS["Spigot"], "plugin.yml").decode("utf-8")
    check("D1b plugin.yml 1.7.6.8", "version: '1.7.6.8'" in pyml)
    fmj = json.loads(read_entry(JARS["Fabric-1204"], "fabric.mod.json").decode("utf-8"))
    check("D1c fabric.mod.json 1.7.6.8", fmj.get("version") == "1.7.6.8")
    nft = read_entry(JARS["NeoForge"], "META-INF/neoforge.mods.toml").decode("utf-8")
    check("D1d neoforge.mods.toml 1.7.6.8", 'version = "1.7.6.8"' in nft)
    for label, jar in [("Spigot", JARS["Spigot"]), ("NeoForge", JARS["NeoForge"]),
                       ("Fabric-1204", JARS["Fabric-1204"])]:
        cfg = read_entry(jar, "config.yml").decode("utf-8")
        check(f"D2 {label} config-version 65（文案格式覆盖轮升 65 触发存量压扁配置自愈）",
              re.search(r"^config-version: 65$", cfg, re.M) is not None)

    print("== V 组：官网三件 ==")
    vj_path = os.path.join(REPO, "website", "version.json")
    if os.path.isfile(vj_path):
        vj = json.load(open(vj_path, encoding="utf-8"))
        check("V1 version.json 1.7.6.8 + changelog ≥1 条",
              vj.get("version") == "1.7.6.8" and len(vj.get("changelog", [])) >= 1)
        joined = "".join(vj["changelog"])
        check("V1b changelog 含幽灵玩家修复关键词", "在线" in joined and ("幽灵" in joined or "Arclight" in joined))
        check("V1c changelog 含拦截提示多行修复关键词（覆盖轮）",
              "拦截" in joined and "一行" in joined and "绑定码" in joined)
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
