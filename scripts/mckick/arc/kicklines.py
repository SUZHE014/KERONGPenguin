#!/usr/bin/env python3
"""Arclight-forge 1.20.1 踢出消息多行行为真机取证。

两条路径(同一玩家名连两次):
  场景A 新玩家(无档案) → 登录放行 → enforceJoinBinding kickPlayer(多行) → play Disconnect (0x1A)
  场景B 老玩家(已建档) → PlayerLoginEvent.disallow(多行) → login Disconnect (0x00)

对每个场景打印客户端实际收到的 Disconnect 包 JSON,验证多行(\n)保留情况。
"""
import json
import os
import subprocess
import sys
import time

BASE = "/home/z/my-project"
RUN = os.path.join(BASE, "arclight-run")
JAVA = os.path.join(BASE, "arclight-setup/jre17x/jdk-17.0.21+9-jre/bin/java")
sys.path.insert(0, os.path.join(BASE, "repo", "scripts", "arc1768"))
import mcclient  # noqa: E402
from harness import Server  # noqa: E402

HOST, PORT = "21.0.5.120", 25565


def report(tag, jr):
    print(f"----- {tag} -----")
    print(f"  login_ok={jr['login_ok']} joined_play={jr['joined_play']} "
          f"disconnect_packet={jr['disconnect_packet']}")
    txt = jr["disconnect_text"]
    if txt:
        try:
            data = json.loads(txt)

            def walk(node, acc):
                if isinstance(node, dict):
                    if "text" in node:
                        acc.append(node["text"])
                    if "extra" in node and isinstance(node["extra"], list):
                        for c in node["extra"]:
                            walk(c, acc)
                elif isinstance(node, str):
                    acc.append(node)

            acc = []
            walk(data, acc)
            full = "".join(acc)
            print(f"  JSON 完整文本: {json.dumps(full, ensure_ascii=False)}")
            print(f"  \\n 出现次数: {full.count(chr(10))}  | 行数: {len(full.splitlines())}")
            print(f"  是否含绑定码字段: {'专属绑定码' in full}")
            print(f"  是否含'请在 QQ 群发送': {'请在 QQ 群发送' in full}")
            print(f"  原始 JSON: {txt[:600]}")
        except Exception as e:
            print(f"  JSON 解析失败({e}), 原文: {txt[:300]}")
    else:
        print("  无 disconnect_text!")
    return txt


def main():
    jar = sys.argv[1] if len(sys.argv) > 1 else None
    if jar:
        subprocess.run(["cp", jar, os.path.join(RUN, "plugins", "KERONGPenguin.jar")], check=True)
        print(f"[jar] {jar}")
    # 干净玩家档案(确保全新玩家)
    pd = os.path.join(RUN, "world", "playerdata")
    for f in os.listdir(pd):
        os.remove(os.path.join(pd, f))
    uc = os.path.join(RUN, "usercache.json")
    if os.path.exists(uc):
        os.remove(uc)

    print("[boot] starting Arclight...")
    server = Server()
    ok = server.wait_done(420)
    if not ok:
        print("[FATAL] boot failed")
        for ln in server.tail(30):
            print("   ", ln)
        server.stop()
        sys.exit(2)
    print("[boot] Done")

    name = f"KickLine{int(time.time()) % 100000}"

    # 场景A: 新玩家 → kickPlayer 路径
    jr1 = mcclient.login_join(HOST, PORT, name, timeout=30)
    a = report(f"场景A 新玩家(kickPlayer 路径) {name}", jr1)
    time.sleep(4)

    # 场景B: 同名再次登录(已建档) → disallow 路径
    jr2 = mcclient.login_join(HOST, PORT, name, timeout=30)
    b = report(f"场景B 老玩家(disallow 路径) {name}", jr2)
    time.sleep(2)

    server.stop()
    print("[stop] stopped")

    out = {"name": name, "A_kick_text": a, "B_disallow_text": b}
    with open(os.path.join(BASE, "arclight-setup/kicklines-result.json"), "w") as f:
        json.dump(out, f, ensure_ascii=False, indent=1)
    print("[done] -> arclight-setup/kicklines-result.json")


if __name__ == "__main__":
    main()
