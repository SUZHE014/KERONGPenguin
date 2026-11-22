#!/usr/bin/env python3
"""Arclight-forge 1.20.1 幽灵玩家复现 harness。

流程: 启动服务器 → 等 Done → (可选)控制台命令 → 模拟新玩家加入(离线协议)
→ 读取踢出包 → 等待清理 → 控制台 list + SLP 双重取证 → 关服 → 输出判决。

用法:
  python3 harness.py --tag baseline        # 首次(或任意次)复现
  python3 harness.py --tag fix --jar /path/to/KERONGPenguin_Spigot-1.7.6.8.jar
环境须已由 setup.sh 布局。首次启动会下载 Forge/MC 依赖(慢)。
"""
import argparse
import json
import os
import re
import subprocess
import sys
import threading
import time

BASE = "/home/z/my-project"
RUN = os.path.join(BASE, "arclight-run")
JAVA = os.path.join(BASE, "arclight-setup/jre17x/jdk-17.0.21+9-jre/bin/java")
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import mcclient  # noqa: E402

HOST, PORT = "21.0.5.120", 25565


class Server:
    def __init__(self):
        self.proc = subprocess.Popen(
            [JAVA, "-Xmx1200M", "-jar", "arclight-forge-1.20.1-1.0.6.jar", "nogui"],
            cwd=RUN, stdin=subprocess.PIPE, stdout=subprocess.PIPE,
            stderr=subprocess.STDOUT, bufsize=0,
        )
        self.lines = []
        self.lock = threading.Lock()
        self.alive = True
        self.thread = threading.Thread(target=self._pump, daemon=True)
        self.thread.start()

    def _pump(self):
        for raw in iter(self.proc.stdout.readline, b""):
            try:
                line = raw.decode("utf-8", "replace").rstrip("\n")
            except Exception:
                continue
            with self.lock:
                self.lines.append(line)
        self.alive = False

    def tail(self, n=15):
        with self.lock:
            return list(self.lines[-n:])

    def wait_done(self, timeout):
        deadline = time.time() + timeout
        pat = re.compile(r"Done \([0-9.]+s\)")
        while time.time() < deadline:
            with self.lock:
                for line in self.lines:
                    if pat.search(line):
                        return True
                    if "Failed to start" in line or "Error" in line[:20]:
                        pass
            if self.proc.poll() is not None and not self.alive:
                return False
            time.sleep(1.5)
        return False

    def send(self, cmd):
        try:
            self.proc.stdin.write((cmd + "\n").encode())
            self.proc.stdin.flush()
            return True
        except Exception:
            return False

    def read_after(self, marker_idx, wait=3.0):
        """返回 marker_idx 之后新出现的行。"""
        time.sleep(wait)
        with self.lock:
            return list(self.lines[marker_idx:])

    def idx(self):
        with self.lock:
            return len(self.lines)

    def stop(self, timeout=90):
        if self.proc.poll() is None:
            self.send("stop")
            try:
                self.proc.wait(timeout=timeout)
            except subprocess.TimeoutExpired:
                self.proc.kill()
                self.proc.wait(timeout=10)
        try:
            self.proc.stdout.close()
            self.proc.stdin.close()
        except Exception:
            pass


def console_list(server: Server, label: str):
    """控制台 list 命令,返回 (行列表, 玩家数文本)。"""
    i = server.idx()
    server.send("list")
    time.sleep(3)
    out = server.read_after(i, wait=0.5)
    joined = [ln for ln in out if ("players online" in ln or "个玩家" in ln or "名玩家" in ln)]
    print(f"[{label}] console list -> {joined}")
    return out, joined


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--tag", required=True)
    ap.add_argument("--jar", default=None)
    ap.add_argument("--boot-timeout", type=int, default=420)
    ap.add_argument("--skip-join", action="store_true")
    args = ap.parse_args()

    # 插件 JAR 替换(默认用 setup.sh 已放的)
    if args.jar:
        dst = os.path.join(RUN, "plugins", "KERONGPenguin.jar")
        subprocess.run(["cp", args.jar, dst], check=True)
        print(f"[jar] {args.jar} -> {dst}")

    log_path = os.path.join(BASE, f"arclight-setup/harness-{args.tag}.log")
    print(f"[boot] starting Arclight...")
    server = Server()
    ok = server.wait_done(args.boot_timeout)
    if not ok:
        print("[FATAL] server did not reach Done. tail:")
        for ln in server.tail(40):
            print("   ", ln)
        server.stop()
        sys.exit(2)
    print(f"[boot] Done reached ({len(server.lines)} lines). log -> {log_path}")

    result = {"tag": args.tag}

    # ---- 基线: 当前在线 ----
    _, base_list = console_list(server, "baseline")
    slp0 = mcclient.slp_query(HOST, PORT)
    print(f"[baseline] SLP players = {slp0.get('players')}")
    result["baseline_slp"] = slp0.get("players")

    if not args.skip_join:
        # ---- 新玩家加入(未绑定 → 应被踢) ----
        name = f"GhostTest{int(time.time()) % 100000}"
        result["name"] = name
        print(f"[join] simulating new player: {name}")
        jr = mcclient.login_join(HOST, PORT, name, timeout=25)
        result["login_ok"] = jr["login_ok"]
        result["joined_play"] = jr["joined_play"]
        result["kick_packet"] = jr["disconnect_packet"]
        result["kick_text_head"] = jr["disconnect_text"][:200]
        kicked_by_bind = ("绑定" in jr["disconnect_text"]) or ("绑定".encode() in jr["raw_tail"])
        result["kicked_by_bind_gate"] = kicked_by_bind
        print(f"[join] login_ok={jr['login_ok']} joined_play={jr['joined_play']} "
              f"kick_packet={jr['disconnect_packet']} bind_kick={kicked_by_bind}")
        if jr["disconnect_text"]:
            print(f"[join] kick text head: {jr['disconnect_text'][:160]}")

        # ---- 等待清理后取证 ----
        time.sleep(5)
        _, after_list = console_list(server, "after")
        result["after_console_list"] = after_list
        slp1 = mcclient.slp_query(HOST, PORT)
        result["after_slp"] = slp1.get("players")
        print(f"[after] SLP players = {slp1.get('players')}")

        sample = (slp1.get("players") or {}).get("sample") or []
        names = [p.get("name") for p in sample]
        online = (slp1.get("players") or {}).get("online")
        ghost_slp = name in names
        ghost_console = name in " ".join(after_list)
        result["ghost_slp"] = ghost_slp
        result["ghost_console"] = ghost_console
        result["verdict"] = "GHOST" if (ghost_slp or ghost_console) else "CLEAN"
        print(f"[verdict] ghost_in_serp_list={ghost_slp} ghost_in_console_list={ghost_console} "
              f"=> {result['verdict']}")

    server.stop()
    print("[stop] server stopped")
    with open(log_path, "w") as f:
        f.write("\n".join(server.lines))
    print(f"[log] full server log -> {log_path} ({len(server.lines)} lines)")
    out_json = os.path.join(BASE, f"arclight-setup/harness-{args.tag}.json")
    with open(out_json, "w") as f:
        json.dump(result, f, ensure_ascii=False, indent=1)
    print(f"[done] result -> {out_json}")


if __name__ == "__main__":
    main()
