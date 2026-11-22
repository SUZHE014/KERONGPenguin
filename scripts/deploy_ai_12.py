#!/usr/bin/env python3
"""0.3AI v0.12 部署：JAR + 官网 index.html（0.3AI 卡片 v0.6→v0.12）+ 源码包归档，
chown/chmod + md5 往返核对 + 外网 HTTP 校验。"""
import hashlib
import os
import sys

import paramiko

HOST = "156.233.228.248"
USER = "root"
PASS = os.environ.get("PENGUIN_SSH_PASS", "wxxjARAA6815")

LOCAL_JAR = "/home/z/my-project/ai-v12/build/0.3AI-0.12.jar"
LOCAL_HTML = "/home/z/my-project/ai-v12/website/index.html"
LOCAL_SRC = "/home/z/my-project/ai-v12/build/0.3AI_v0.12_source.zip"

UPLOADS = [
    (LOCAL_JAR, "/wwwroot/penguin/downloads/0.3AI-0.12.jar"),
    (LOCAL_HTML, "/wwwroot/penguin/index.html"),
    (LOCAL_SRC, "/root/ai-source/0.3AI_v0.12_source.zip"),
]

WEB_FILES = "/wwwroot/penguin/downloads/0.3AI-0.12.jar /wwwroot/penguin/index.html"


def md5_file(path):
    with open(path, "rb") as fp:
        return hashlib.md5(fp.read()).hexdigest()


def main():
    for local, _ in UPLOADS:
        if not os.path.isfile(local):
            raise SystemExit(f"本地缺失 {local}")
    c = paramiko.SSHClient()
    c.set_missing_host_key_policy(paramiko.AutoAddPolicy())
    c.connect(HOST, 22, USER, PASS, timeout=30)
    ok = fail = 0

    def run(cmd, timeout=60):
        _, out, err = c.exec_command(cmd, timeout=timeout)
        text = out.read().decode("utf-8", "replace")
        rc = out.channel.recv_exit_status()
        return rc, text, err.read().decode("utf-8", "replace")

    try:
        # 0. 备份线上 index.html
        rc, text, err = run("cp /wwwroot/penguin/index.html "
                            "/wwwroot/penguin/index.html.bak-20261122-ai012 && echo BACKUP_OK")
        print(f"[备份] {text.strip() or err.strip()}")

        # 1. 上传
        sftp = c.open_sftp()
        for local, remote in UPLOADS:
            sftp.put(local, remote)
            print(f"[PUT] {os.path.basename(local)} -> {remote} ({os.path.getsize(local)}B)")

        # 2. 属主与权限
        rc, _, err = run(f"chown www:www {WEB_FILES} && chmod 644 {WEB_FILES} && echo PERM_OK")
        print(f"[权限] rc={rc} {err.strip()[:80]}")

        # 3. md5 往返
        for local, remote in UPLOADS:
            local_md5 = md5_file(local)
            rc, text, _ = run(f"md5sum {remote}")
            remote_md5 = text.split()[0] if text else ""
            if local_md5 == remote_md5:
                print(f"[OK-md5] {os.path.basename(remote)} {remote_md5}")
                ok += 1
            else:
                print(f"[FAIL-md5] {os.path.basename(remote)} local={local_md5} remote={remote_md5}")
                fail += 1

        # 4. 外网 HTTP 校验（kerong.xin 公网回路）
        checks = [
            ("JAR 外网 200 + 字节数", "curl -s -o /dev/null -w '%{http_code} %{size_download}' "
             "https://kerong.xin/penguin/downloads/0.3AI-0.12.jar", f"200 {os.path.getsize(LOCAL_JAR)}"),
            ("index 外网 200 + 含 v0.12 卡片（标题+按钮两处）", "curl -s https://kerong.xin/penguin/index.html | "
             "grep -c '0.3AI v0.12'", "2"),
            ("index 外网含下载链接", "curl -s https://kerong.xin/penguin/index.html | "
             "grep -c '0.3AI-0.12.jar'", "1"),
            ("index 外网旧 v0.6 卡片已退场", "curl -s https://kerong.xin/penguin/index.html | "
             "grep -c '0.3AI v0.6'", "0"),
        ]
        for label, cmd, expect in checks:
            rc, text, _ = run(cmd, timeout=90)
            got = text.strip().splitlines()[-1] if text.strip() else ""
            good = expect in got if label.startswith("index 外网含") else got == expect
            if good:
                print(f"[OK-http] {label} ({got})")
                ok += 1
            else:
                print(f"[FAIL-http] {label} got={got} expect={expect}")
                fail += 1

        # 5. 旧版本 JAR 仍在（不删历史）
        rc, text, _ = run("ls /wwwroot/penguin/downloads/ | grep -c '^0.3AI-'")
        print(f"[历史] 0.3AI JAR 共 {text.strip()} 个版本在位")
    finally:
        c.close()
    print(f"\n========== 部署汇总: OK={ok} FAIL={fail} ==========")
    return 0 if fail == 0 else 1


if __name__ == "__main__":
    sys.exit(main())
