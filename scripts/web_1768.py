#!/usr/bin/env python3
"""官网三件 + README 更新（1.7.6.8：Arclight 混合端幽灵玩家修复）。

锚点精确替换（多行锚点唯一性断言，count==1 保险）：
  version.json  — version 字段 + changelog 整段重写（一条）
  index.html    — 主下载框（版本/四链接）、历史表置顶四行、更新日志置顶块
  tutorial.html — 核心兼容段补 1.7.6.8 幽灵玩家修复说明
  README.md     — 当前版本行 + 版本总结行置顶 + 更新日志节置顶
"""
import json
import os
import sys

REPO = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
WEB = os.path.join(REPO, "website")
TODAY = "2026-11-22"
VER = "1.7.6.8"

fails = []

CHANGELOG_ITEM = (
    "① Arclight 混合端幽灵玩家修复：修复 Arclight-forge 1.20.1 等混合端上"
    "「新玩家没在群里输验证码被拦下后，机器人播报了退出、但服务器列表"
    "（客户端多人列表与 /查在线）里一直显示他在线」的问题——混合端把 "
    "Bukkit 加入事件桥接在原版加入流程中段，插件在事件里同步踢出会与"
    "加入收尾竞态，把已断开的玩家又加回在线列表（幽灵玩家，重启前一直"
    "占着在线名额）；现改为踢出延后一拍、待加入流程完整结束后走正常断开"
    "路径，踢出后立即干净移除。已实测 Arclight-forge 1.20.1：旧包 100% "
    "复现幽灵、新包干净。Spigot / Paper / Folia 等常规核心行为不变"
    "（踢出约晚 50 毫秒，绑定码提示不受影响）；升级前已产生的幽灵玩家"
    "重启服务器即消失"
)


def patch(path, pairs):
    full = os.path.join(REPO, path)
    data = open(full, encoding="utf-8").read()
    for old, new in pairs:
        cnt = data.count(old)
        if cnt != 1:
            fails.append(f"{path}: 锚点计数 {cnt}（应为 1）: {old[:60]!r}...")
            continue
        data = data.replace(old, new)
    open(full, "w", encoding="utf-8").write(data)
    print(f"  {path}: {len(pairs)} 处替换")


# ---------- version.json ----------
vj_path = os.path.join(WEB, "version.json")
vj = json.load(open(vj_path, encoding="utf-8"))
vj["version"] = VER
vj["changelog"] = [CHANGELOG_ITEM]
json.dump(vj, open(vj_path, "w", encoding="utf-8"), ensure_ascii=False, indent=2)
print("  website/version.json: 版本 + changelog 一条")

# ---------- index.html ----------
idx_pairs = [
    # 主下载框：版本（日期同为 2026-11-22 不动）
    (">版本 1.7.6.7</p>", ">版本 1.7.6.8</p>"),
    # 主下载框四链接
    ("https://kerong.xin/penguin/downloads/KERONGPenguin_Spigot-1.7.6.7.jar\" class=\"dl-btn\"",
     "https://kerong.xin/penguin/downloads/KERONGPenguin_Spigot-1.7.6.8.jar\" class=\"dl-btn\""),
    ("https://kerong.xin/penguin/downloads/KERONGPenguin_NeoForge-1.20.4-1.7.6.7.jar\" class=\"dl-btn\"",
     "https://kerong.xin/penguin/downloads/KERONGPenguin_NeoForge-1.20.4-1.7.6.8.jar\" class=\"dl-btn\""),
    ("https://kerong.xin/penguin/downloads/KERONGPenguin_Fabric-1.20.4-1.7.6.7.jar\" class=\"dl-btn\"",
     "https://kerong.xin/penguin/downloads/KERONGPenguin_Fabric-1.20.4-1.7.6.8.jar\" class=\"dl-btn\""),
    ("https://kerong.xin/penguin/downloads/KERONGPenguin_Fabric-1.20.1-1.7.6.7.jar\" class=\"dl-btn\"",
     "https://kerong.xin/penguin/downloads/KERONGPenguin_Fabric-1.20.1-1.7.6.8.jar\" class=\"dl-btn\""),
]
# 历史表置顶四行
idx_old_row = "<tr><td>NeoForge 1.7.6.7</td><td>2026-11-22</td>"
idx_new_rows = (
    "<tr><td>NeoForge 1.7.6.8</td><td>2026-11-22</td><td><a href=\"https://kerong.xin/penguin/downloads/KERONGPenguin_NeoForge-1.20.4-1.7.6.8.jar\">下载</a></td></tr>\n"
    "<tr><td>Spigot 1.7.6.8</td><td>2026-11-22</td><td><a href=\"https://kerong.xin/penguin/downloads/KERONGPenguin_Spigot-1.7.6.8.jar\">下载</a></td></tr>\n"
    "<tr><td>Fabric 1.7.6.8（1.20.4 通用包）</td><td>2026-11-22</td><td><a href=\"https://kerong.xin/penguin/downloads/KERONGPenguin_Fabric-1.20.4-1.7.6.8.jar\">下载</a></td></tr>\n"
    "<tr><td>Fabric 1.7.6.8（1.20.1 独立包）</td><td>2026-11-22</td><td><a href=\"https://kerong.xin/penguin/downloads/KERONGPenguin_Fabric-1.20.1-1.7.6.8.jar\">下载</a></td></tr>\n"
    "<tr><td>NeoForge 1.7.6.7</td><td>2026-11-22</td>"
)
idx_pairs.append((idx_old_row, idx_new_rows))
# 更新日志置顶块
idx_changelog_anchor = "<div class=\"changelog\">\n<div class=\"version\"><h3>v1.7.6.7</h3>"
idx_changelog_new = (
    "<div class=\"changelog\">\n"
    f"<div class=\"version\"><h3>v{VER}</h3><span class=\"date\">{TODAY}</span><ul>\n"
    f"<li>{CHANGELOG_ITEM}</li>\n"
    "</ul></div>\n\n<div class=\"version\"><h3>v1.7.6.7</h3>"
)
idx_pairs.append((idx_changelog_anchor, idx_changelog_new))
patch("website/index.html", idx_pairs)

# ---------- tutorial.html ----------
tut_pairs = [
    ("Arclight-forge 1.20.1 已实测支持——2026-11-22 起重新构建的 1.7.6.7 修复了混合端上「凭据自检通过但机器人显示离线」的问题，此前下载的旧构建请重新下载",
     "Arclight-forge 1.20.1 已实测支持——1.7.6.7 修复了混合端上「凭据自检通过但机器人显示离线」的问题，1.7.6.8 修复了混合端上「未绑定新玩家被踢后在服务器列表中一直显示在线」的幽灵玩家问题（两处均已实测通过；此前下载的旧构建请重新下载）"),
]
patch("website/tutorial.html", tut_pairs)

# ---------- README.md ----------
readme_summary = (
    f"> {VER}：**Arclight 混合端幽灵玩家修复**"
    "（用户口径「比如一个新用户进服务器，然后在群里没输入验证码，进不去服务器，"
    "系统提示的他是退出的，但是他在服务器列表里面一直显示在线的；遇到问题的环境："
    "Arclight-forge1.20.1」）——根因：Arclight 把 Bukkit PlayerJoinEvent 桥接在原版"
    "加入流程（placeNewPlayer）中段，Spigot 端在事件内同步 kickPlayer 会与加入收尾"
    "竞态：断开处理先走完（left the game / 退出播报——即用户看到的「系统提示他是"
    "退出的」），加入流程收尾又把玩家加回在线列表（真机日志实证 left 早于 joined "
    "打印）→ 连接已死但服务器列表 / 查在线 / SLP 人数一直在线的幽灵玩家。修复："
    "GameChat.enforceJoinBinding 踢出延后一拍，经 FoliaCompat.runOnPlayer 调度"
    "（非 Folia = 下一拍主线程 runTask；Folia = 实体所属区域线程，实体退休自动作废；"
    "isOnline 守卫防重复踢；拿不到插件实例的极端场景退回立即踢保门禁不失效）——"
    "与 NeoForge 端既有 submitLater(1L) 延后口径对齐；Fabric 端限制模式不受影响。"
    "Arclight-forge 1.20.1（Trials/1.0.6 + Forge 47.3.22 + Java 17 + Temurin JRE）"
    "真机复现与验证：自研极简 1.20.1 协议客户端（离线登录 + SLP 查询 + 控制台 list "
    "取证）驱动——线上 1.7.6.7 旧包新玩家被绑定门禁踢出后 console list 显示 1 在线"
    "幽灵滞留 + SLP online=1，新包干净移除（joined→lost connection→left 时序正常）。"
    "最小 diff：四端 vs 线上底座恰 2 类变化（GameChat + 同文件 Companion 行号平移），"
    "0 新增 0 删除，其余 259 类逐字节一致。无新配置键（config-version 64 保持）。"
    "冒烟 Test1768 48/48；门禁 verify_jar_1768 全绿\n"
    ">\n"
)
readme_log = (
    f"### {VER} 更新日志（Arclight 混合端幽灵玩家修复）\n\n"
    "- **Arclight-forge 1.20.1「未绑定新玩家被踢后服务器列表一直显示在线」修复**"
    "（用户口径「比如一个新用户进服务器，然后在群里没输入验证码，进不去服务器，"
    "系统提示的他是退出的，但是他在服务器列表里面一直显示在线的；遇到问题的环境："
    "Arclight-forge1.20.1」）：**根因（Arclight 真机复现实锤）**：Arclight 等混合端"
    "把 Bukkit `PlayerJoinEvent` 桥接在原版加入流程（`placeNewPlayer`）中段——"
    "Spigot 端 `GameChat.enforceJoinBinding` 在事件内同步 `kickPlayer` 时，断开处理"
    "（`lost connection` → `PlayerList.remove` → `left the game` + 退出播报）先于"
    "加入流程收尾执行，收尾又把玩家加回在线列表（真机日志：`left the game` 行早于"
    "`joined the game` 行）→ 连接已死但 `Bukkit.getOnlinePlayers()` / SLP 人数 / "
    "客户端多人列表 / /查在线 一直显示在线的**幽灵玩家**（重启前永久滞留，即用户"
    "所述现象）。**修复**：踢出延后一拍执行——`FoliaCompat.runOnPlayer`（非 Folia = "
    "`runTask` 下一拍主线程；Folia = 实体调度器在玩家所属区域线程执行、玩家已下线"
    "任务自动作废），lambda 内 `isOnline` 守卫后再 `kickPlayer`；拿不到插件实例的"
    "极端场景退回立即踢（门禁不失效）。与 NeoForge 端 `enforceLoginBinding` 既有"
    "「延后 1 tick」口径一致；Fabric 端为限制模式（无加入即踢）不受影响；老玩家"
    "登录期 disallow 拒入路径不经过加入事件，本就无此问题。**真机验证**：本地搭 "
    "Arclight-forge 1.20.1（Trials/1.0.6 + Forge 47.3.22 + Java 17）+ 自研极简 "
    "1.20.1 协议客户端（Handshake/Login Start/Login Success/Disconnect 0x1A + SLP "
    "状态查询 + 控制台 list 三重取证，走真实外网地址避开假人回环豁免）：线上 "
    "1.7.6.7 旧包 100% 复现（新玩家被踢后 console list 显示「1 of 20 online: "
    "GhostTest…」+ SLP online=1 幽灵滞留），1.7.6.8 新包干净（joined → lost "
    "connection → left 时序正常，list/SLP 归零）。**最小 diff**：四端 vs 线上底座"
    "全量 cn/kerong 类比对恰 2 类变化（`GameChat` + 同文件 `GameChat$Companion` "
    "行号表平移，javap -p -c 完全一致），0 新增 0 删除。无新配置键"
    "（config-version 64 保持）。冒烟 Test1768 48/48（1767 回归 42 + 新增 GC 组 "
    "6 项结构防退化）；门禁 verify_jar_1768 全绿（G 组 15 项含 javap 级调用点与"
    "最小 diff 断言）。\n"
)
patch_pairs = [
    # 当前版本行
    ("当前版本：**1.7.6.7**（Spigot 插件版 / NeoForge 模组版同步更新，双线同版本号；",
     "当前版本：**1.7.6.8**（Spigot 插件版 / NeoForge 模组版同步更新，双线同版本号；"),
    # 版本总结 quote 置顶
    ("> 1.7.6.7：**签到金币奖励随机区间 + 管理员群发指令 /hbkrg qifx**",
     readme_summary + "> 1.7.6.7：**签到金币奖励随机区间 + 管理员群发指令 /hbkrg qifx**"),
    # 更新日志节置顶
    ("### 1.7.6.7 更新日志（签到金币奖励随机区间 + 管理员群发指令 /hbkrg qifx + Arclight 混合端修复覆盖轮）",
     readme_log + "\n### 1.7.6.7 更新日志（签到金币奖励随机区间 + 管理员群发指令 /hbkrg qifx + Arclight 混合端修复覆盖轮）"),
]
patch("README.md", patch_pairs)

if fails:
    print("\n失败项:")
    for f in fails:
        print("  -", f)
    sys.exit(1)
print("全部替换完成")
