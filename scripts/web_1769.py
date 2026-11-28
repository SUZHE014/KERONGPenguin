#!/usr/bin/env python3
"""1.7.6.9 官网三件更新（幂等）。

- version.json：版本 1.7.6.9 + 本版两条 changelog（置顶替换，只保留 1.7.0 起）
- index.html：主下载框版本/日期/四链接 + 历史版本表四行置顶 + 更新日志新段置顶
- tutorial.html：常用设置新增 chat-format.blocked-senders 小条目（.cfg-item 格式）

幂等：每步先探测目标态（已达成则 SKIP），未达成再断言旧形态（不匹配即报错）。
"""
import json
import re
import sys

REPO = "/home/z/my-project/penguin-git/website"
DATE = "2026-11-28"
VERSION = "1.7.6.9"

CHANGELOG = [
    "① QQ 群其他机器人图片消息修复：修复群里其他机器人发送图片时，游戏内直接显示整条图片链接（https://gchat.qpic.cn/... 或 multimedia.nt.qq.com.cn/...）的问题——QQ 官方事件对机器人图片有时不带附件、只在正文里给图床直链，旧版把整条链接当普通文本转发进游戏；现在发送者为机器人且正文是图片直链时，转发进游戏前自动替换为「[图片]」占位（普通成员手打文字链接原样转发，行为不变），游戏聊天不再出现长串链接",
    "② 新增 QQ 群消息转游戏的屏蔽用户名单：新配置 chat-format.blocked-senders（config-version 65→66，升级自动补入），名单内的成员 / 机器人发送的消息不再转发进游戏（全量转发与「/发信息」命令同口径；命令、AI 对话、查询等功能不受影响）。每项填 QQ 号或 OpenID（加双引号）：屏蔽机器人可直接填它的 QQ 号 / AppID，屏蔽普通成员填 /查信息 显示的 OpenID；留空 [] = 不屏蔽任何人；改完 /hbkrg reload 即时生效",
]

NEW_LOG_ITEMS = [
    "<li>① QQ 群其他机器人图片消息修复：修复群里其他机器人发送图片时，游戏内直接显示整条图片链接（https://gchat.qpic.cn/... 或 multimedia.nt.qq.com.cn/...）的问题——QQ 官方事件对机器人图片有时不带附件、只在正文里给图床直链，旧版把整条链接当普通文本转发进游戏；现在发送者为机器人且正文是图片直链时，转发进游戏前自动替换为「[图片]」占位（普通成员手打文字链接原样转发，行为不变），游戏聊天不再出现长串链接</li>",
    "<li>② 新增 QQ 群消息转游戏的屏蔽用户名单：新配置 chat-format.blocked-senders（config-version 65→66，升级自动补入），名单内的成员 / 机器人发送的消息不再转发进游戏（全量转发与「/发信息」命令同口径；命令、AI 对话、查询等功能不受影响）。每项填 QQ 号或 OpenID（加双引号）：屏蔽机器人可直接填它的 QQ 号 / AppID，屏蔽普通成员填 /查信息 显示的 OpenID；留空 [] = 不屏蔽任何人；改完 /hbkrg reload 即时生效</li>",
]


def read(name):
    return open(f"{REPO}/{name}", encoding="utf-8").read()


def write(name, text):
    open(f"{REPO}/{name}", "w", encoding="utf-8").write(text)


def patch(text, old, new, name, idem_mark):
    if idem_mark in text:
        print(f"  SKIP {name}（目标态已达成）")
        return text
    if old not in text:
        raise SystemExit(f"  ERROR {name}：旧锚点未命中，拒绝修改（防误覆盖）")
    return text.replace(old, new, 1)


def main():
    # ---------- version.json ----------
    raw = read("version.json")
    data = json.loads(raw)
    if data.get("version") == VERSION and any("图片" in s for s in data.get("changelog", [])):
        print("  SKIP version.json（目标态已达成）")
    else:
        if data.get("version") != "1.7.6.8":
            raise SystemExit(f"  ERROR version.json：当前版本 {data.get('version')} 非 1.7.6.8，拒绝修改")
        data["version"] = VERSION
        data["changelog"] = CHANGELOG
        write("version.json", json.dumps(data, ensure_ascii=False, indent=2) + "\n")
        print("  OK   version.json → 1.7.6.9（changelog 2 条）")

    # ---------- index.html ----------
    html = read("index.html")

    # 主下载框
    old_main = (
        '<p style="font-size:1.3em;font-weight:bold;color:#e8edf2;margin-bottom:5px">版本 1.7.6.8</p>\n'
        '<p style="color:#7a848e;margin-bottom:20px">发布于 2026-11-22</p>\n'
        '<a href="https://kerong.xin/penguin/downloads/KERONGPenguin_Spigot-1.7.6.8.jar"'
        ' class="dl-btn" style="display:block;max-width:440px;margin:0 auto 12px;box-sizing:border-box">⬇ Spigot 插件版</a>\n'
        '<a href="https://kerong.xin/penguin/downloads/KERONGPenguin_NeoForge-1.20.4-1.7.6.8.jar"'
        ' class="dl-btn" style="display:block;max-width:440px;margin:0 auto 12px;box-sizing:border-box">⬇ NeoForge 模组版</a>\n'
        '<a href="https://kerong.xin/penguin/downloads/KERONGPenguin_Fabric-1.20.4-1.7.6.8.jar"'
        ' class="dl-btn" style="display:block;max-width:440px;margin:0 auto 12px;box-sizing:border-box">⬇ Fabric 模组版（1.20.4-1.21.x）</a>\n'
        '<a href="https://kerong.xin/penguin/downloads/KERONGPenguin_Fabric-1.20.1-1.7.6.8.jar"'
        ' class="dl-btn" style="display:block;max-width:440px;margin:0 auto 12px;box-sizing:border-box">⬇ Fabric 模组版（1.20.1）</a>'
    )
    new_main = old_main.replace("1.7.6.8", VERSION).replace("2026-11-22", DATE)
    html = patch(html, old_main, new_main, "index 主下载框", "版本 1.7.6.9")

    # 历史版本表（表头后插入四行）
    head_row = "<tr><th>版本</th><th>发布日期</th><th>下载</th></tr>"
    new_rows = (
        f'<tr><td>NeoForge {VERSION}</td><td>{DATE}</td><td><a href="https://kerong.xin/penguin/downloads/KERONGPenguin_NeoForge-1.20.4-{VERSION}.jar">下载</a></td></tr>\n'
        f'<tr><td>Spigot {VERSION}</td><td>{DATE}</td><td><a href="https://kerong.xin/penguin/downloads/KERONGPenguin_Spigot-{VERSION}.jar">下载</a></td></tr>\n'
        f'<tr><td>Fabric {VERSION}（1.20.4 通用包）</td><td>{DATE}</td><td><a href="https://kerong.xin/penguin/downloads/KERONGPenguin_Fabric-1.20.4-{VERSION}.jar">下载</a></td></tr>\n'
        f'<tr><td>Fabric {VERSION}（1.20.1 独立包）</td><td>{DATE}</td><td><a href="https://kerong.xin/penguin/downloads/KERONGPenguin_Fabric-1.20.1-{VERSION}.jar">下载</a></td></tr>'
    )
    html = patch(html, head_row, head_row + "\n" + new_rows, "index 历史版本表", f"NeoForge {VERSION}</td>")

    # 更新日志（changelog 容器内首段之前插入新版本段）
    first_log = '<div class="version"><h3>v1.7.6.8</h3>'
    new_block = (
        f'<div class="version"><h3>v{VERSION}</h3><span class="date">{DATE}</span><ul>\n'
        + "\n".join(NEW_LOG_ITEMS)
        + "\n</ul></div>\n\n"
    )
    html = patch(html, first_log, new_block + first_log, "index 更新日志", f"<h3>v{VERSION}</h3>")
    write("index.html", html)

    # ---------- tutorial.html ----------
    tut = read("tutorial.html")
    anchor = (
        '<div class="cfg-item">\n'
        '<h4>群消息转发显示名（固定，无配置项）</h4>'
    )
    new_item = (
        '<div class="cfg-item">\n'
        '<h4>群消息转游戏屏蔽用户 <span class="key">chat-format.blocked-senders</span></h4>\n'
        '<div class="config">\n'
        '<pre>chat-format:\n'
        '  blocked-senders: ["1029384756"]  # 每项双引号；留空 [] = 不屏蔽</pre>\n'
        '</div>\n'
        '<p>名单内的成员 / 机器人发送的消息<b>不会转发进游戏</b>（全量转发与「/发信息」命令同口径；命令、AI 对话、查询等功能不受影响）。每项填 QQ 号或 OpenID：<b>屏蔽机器人可直接填它的 QQ 号 / AppID</b>，屏蔽普通成员填 <code>/查信息</code> 显示的 OpenID。留空 <code>[]</code> = 不屏蔽任何人；改完 <code>/hbkrg reload</code> 即时生效。</p>\n'
        '</div>\n\n'
    )
    if "chat-format.blocked-senders" in tut:
        print("  SKIP tutorial.html（目标态已达成）")
    else:
        if anchor not in tut:
            raise SystemExit("  ERROR tutorial.html：锚点「群消息转发显示名」未命中，拒绝修改")
        tut = tut.replace(anchor, new_item + anchor, 1)
        write("tutorial.html", tut)
        print("  OK   tutorial.html 新增 blocked-senders 小条目")

    print("完成")


if __name__ == "__main__":
    main()
