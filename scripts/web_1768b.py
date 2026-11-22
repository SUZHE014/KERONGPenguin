#!/usr/bin/env python3
"""官网三件 + README 更新（1.7.6.8 覆盖轮：QQ 绑定验证文案配置格式修复）。

同号覆盖（版本仍 1.7.6.8）：
  version.json — changelog 由 1 条变 2 条（追加 ② 文案配置格式修复 + 重新下载提示）
  index.html   — v1.7.6.8 更新日志块追加 ② 条目
  tutorial.html — kick-message 配置说明处补「压扁自动恢复」说明
  README.md    — 版本总结 quote 置顶覆盖轮 + 1.7.6.8 日志节追加条目 + 标题改覆盖轮
"""
import json
import os
import sys

REPO = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
WEB = os.path.join(REPO, "website")
TODAY = "2026-11-22"
VER = "1.7.6.8"

fails = []

CHANGELOG_ITEM_2 = (
    "② QQ 绑定验证文案配置格式修复：修复配置升级重建后 qq-bind.kick-message"
    "（未绑定玩家进服的拦截文案）等多行列表被压成一行 JSON 样式"
    "（[\"&c===== QQ 绑定验证 =====\", ...]）的问题——此前升级重建回填时所有列表"
    "一律写成行内单行，五段提示挤在一行、颜色代码与换行结构全不可读；现改为回填"
    "跟随 config.yml 模板的书写风格（块状逐行 - \"...\"，与默认文件同观感）。已被"
    "压扁过的服务器升级启动时自动重建恢复为逐行写法（自定义文案内容原样保留，"
    "不会被改成默认值）；此前下载的 1.7.6.8 旧构建请重新下载"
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
assert vj.get("version") == VER, f"version.json 当前版本异常: {vj.get('version')}"
assert len(vj.get("changelog", [])) == 1, "version.json changelog 应为 1 条（1768 首发）"
vj["changelog"] = [vj["changelog"][0], CHANGELOG_ITEM_2]
json.dump(vj, open(vj_path, "w", encoding="utf-8"), ensure_ascii=False, indent=2)
print("  website/version.json: changelog 1 → 2 条（同号覆盖）")

# ---------- index.html ----------
idx_pairs = [
    # v1.7.6.8 更新日志块追加 ② 条目（① 幽灵玩家修复条目保持不动）
    ("重启服务器即消失</li>\n</ul></div>",
     "重启服务器即消失</li>\n"
     f"<li>{CHANGELOG_ITEM_2}</li>\n"
     "</ul></div>"),
]
patch("website/index.html", idx_pairs)

# ---------- tutorial.html ----------
tut_pairs = [
    ("未绑定玩家进服看到的界面文案，一行一项（列表）；也可写成一行用 <code>\\n</code> 分行（如 <code>kick-message: \"&c第一行\\n&f第二行\"</code>）。支持 <code>&amp;</code> 颜色代码，变量 <code>{code}</code> 绑定码 / <code>{name}</code> 玩家名 / <code>{expire}</code> 有效期分钟。完整默认文案见 config.yml。",
     "未绑定玩家进服看到的界面文案，一行一项（列表）；也可写成一行用 <code>\\n</code> 分行（如 <code>kick-message: \"&c第一行\\n&f第二行\"</code>）。支持 <code>&amp;</code> 颜色代码，变量 <code>{code}</code> 绑定码 / <code>{name}</code> 玩家名 / <code>{expire}</code> 有效期分钟。完整默认文案见 config.yml。说明：1.7.6.8 之前的版本升级时该列表会被压成一行 JSON 样式（仍能正常生效，只是不好改），1.7.6.8 修复版升级启动时会自动恢复为逐行写法（自定义文案内容原样保留）。"),
]
patch("website/tutorial.html", tut_pairs)

# ---------- README.md ----------
readme_quote = (
    f"> {VER} 覆盖轮：**QQ 绑定验证文案配置格式修复**（用户口径「修复 QQ 连接文案配置"
    "会自动变成 [\\\"&c===== QQ 绑定验证 =====\\\", ...] 的问题，正确的应该是 - \\\"...\\\" 逐行」）"
    "——根因：ConfigFileRebuilder 升级重建回填走 YamlTextMerge，其 renderEntry 把所有"
    "列表统一渲染成行内 flow 单行 key: [\"A\", \"B\"]（1.6.7.3 为「groups 行内格式丢失」"
    "投诉引入的口径，但 kick-message 是模板中唯一的块状列表键，多行文案被压成一行 JSON "
    "样式）。修复：回填渲染跟随模板书写风格——renderEntry 新增 templateListItemIndent 参数"
    "（检测模板中该键块体首项行的实际缩进），模板块状键（qq-bind.kick-message）回填输出"
    "「key: 换行 + 每项一行 - \\\"值\\\"」，模板行内键（bot.groups 等）行为不变仍行内单行"
    "（groups 教程观感不回退）；config-version 64→65 触发存量压扁配置升级启动自动重建"
    "恢复逐行（自定义值原样保留）；NeoForge/Fabric 注释保留保存（ConfigCommentSaver）"
    "同源受益。冒烟 Test1768b 26/26 + Test1768bE2E 18/18（Unsafe 绕过 JavaPlugin 构造器"
    "驱动真实 rebuildIfNeeded 全链路：cv63 压扁配置 → cv65 块状恢复 + 自定义值保留 + "
    "Bukkit YamlConfiguration 复核 + 幂等 + 历史默认收敛）；门禁 verify_jar_1768b 全绿；"
    "最小 diff：四端 vs 线上底座恰 5 类变化（ConfigManager+Companion、YamlTextMerge+排序"
    "内联 lambda、ConfigFileRebuilder 纯 SMAP 元数据平移），0 新增 0 删除\n"
    ">\n"
)
readme_log = (
    "- **QQ 绑定验证文案配置被压成单行 JSON 样式修复**（用户口径「修复 QQ 连接文案配置"
    "会自动变成 [\\\"&c===== QQ 绑定验证 =====\\\", \\\"&f你还未绑定 QQ，无法进入服务器。\\\", ...] "
    "的问题；正确的应该是 - \\\"&c===== QQ 绑定验证 =====\\\" 逐行」）：**根因**：插件升级时"
    "的配置重建（ConfigFileRebuilder.rebuildIfNeeded，磁盘 config-version 低于 JAR 版本"
    "触发）会收集与默认值不同的用户配置项，经 YamlTextMerge 文本级合并回填到新版模板；"
    "其 renderEntry 自 1.6.7.3 起把所有列表统一渲染成行内 flow 单行 `key: [\"A\", \"B\"]`"
    "（当时为修复「groups 行内格式丢失」投诉引入——用户按教程写的 `groups: [\"xxx\"]` 被"
    "改写成块状裸串，看似值丢失）——但 qq-bind.kick-message（未绑定玩家进服拦截文案）"
    "是 config.yml 模板中**唯一的块状列表键**（`kick-message:` 换行 + 每项一行 `- \"...\"`），"
    "升级重建后整段五项提示被压成一行 JSON 样式数组，颜色代码与换行结构全不可读（YAML "
    "层面仍合法、插件功能不受影响，纯粹是配置文件被写坏观感 + 用户没法按教程修改）。"
    "**修复**：回填渲染跟随模板书写风格——merge() 2a 替换路径先以 templateListItemIndent "
    "探测模板中该键块体首个列表项行的实际缩进（行内键 / 块体为子键返回 -1），renderEntry "
    "新增 int 参数：模板块状键 + 纯标量列表 → 块状项行（`key:` 换行 + 每项一行 `- \"值\"`，"
    "缩进取模板实际缩进，字符串统一双引号转义）；模板行内键（bot.groups / members / "
    "fake-player-whitelist / keep-files / filter-regex / openids / custom-commands 等）行为"
    "不变仍行内单行——groups 教程观感不回退；空列表仍 `[]`；插入模板没有的自定义键仍行内；"
    "块状键改标量单行写法仍合法。**存量自愈**：config-version 64 → 65——已被压扁的服务器"
    "下次启动触发重建，kick-message 恢复为模板的逐行块状写法（自定义文案内容原样保留，"
    "不会被收敛成默认值；等于旧默认的历史文案仍按既有收敛块走）；NeoForge / Fabric 的"
    "注释保留保存（ConfigCommentSaver，磁盘文本为底的差分合并）同源受益，改到块状键的"
    "值也按磁盘原风格块状回填。**验证**：冒烟 Test1768b 26/26（YF 组 18 项：块状/行内/空"
    "列表/空串项/数字布尔/标量覆盖/removals 共存/混合合并/自定义键插入 + 解析回读一致；"
    "CV 组 4 项；CR/GC 组回归）+ Test1768bE2E 18/18（无服务器集成冒烟：Unsafe."
    "allocateInstance 绕过 JavaPlugin 构造器（paper-api 1.20.4 的 JavaPlugin 是 abstract、"
    "无参构造依赖 Bukkit.server）+ 反射注入 dataFolder/logger/classLoader，驱动真实 "
    "rebuildIfNeeded 全链路——E1 cv63 压扁配置重建 → cv65 + 五项逐行块状 + 自定义值"
    "（groups/code-expire-minutes/max-pages）原样保留 + 模板注释完整；E2 Bukkit "
    "YamlConfiguration 复核；E3 幂等；E4 历史默认文案收敛；E5 已 65 不重建）；门禁 "
    "verify_jar_1768b 全绿（F 组 25 项含四端 javap 签名/调用点断言 + 最小 diff）；最小 "
    "diff：四端 vs 线上 1.7.6.8 底座全量 cn/kerong 比对恰 5 类变化（ConfigManager + "
    "ConfigManager$Companion（65 内联）；YamlTextMerge + YamlTextMerge$merge$$inlined$"
    "sortedByDescending$1（实质）；ConfigFileRebuilder（javap -p -c 与底座完全一致，仅 "
    "SMAP 源码行数映射元数据平移）），0 新增 0 删除。\n"
)
patch_pairs = [
    # 版本总结 quote 置顶（覆盖轮插在首发轮之上）
    ("> 1.7.6.8：**Arclight 混合端幽灵玩家修复**",
     readme_quote + "> 1.7.6.8：**Arclight 混合端幽灵玩家修复**"),
    # 1.7.6.8 日志节标题改覆盖轮 + 追加条目置顶
    ("### 1.7.6.8 更新日志（Arclight 混合端幽灵玩家修复）",
     "### 1.7.6.8 更新日志（Arclight 混合端幽灵玩家修复 + QQ 绑定文案配置格式修复覆盖轮）"),
    ("- **Arclight-forge 1.20.1「未绑定新玩家被踢后服务器列表一直显示在线」修复**",
     readme_log + "- **Arclight-forge 1.20.1「未绑定新玩家被踢后服务器列表一直显示在线」修复**"),
]
patch("README.md", patch_pairs)

if fails:
    print("\n失败项:")
    for f in fails:
        print("  -", f)
    sys.exit(1)
print("全部替换完成")
