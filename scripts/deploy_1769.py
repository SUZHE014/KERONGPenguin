#!/usr/bin/env python3
"""1.7.6.9 部署：四端 JAR + 源码包 + 官网三件（paramiko，md5 往返 + curl 验证）。"""
import hashlib
import os
import sys
import time

import paramiko

HOST = "156.233.228.248"
USER = "root"
PWD = "wxxjARAA6815"

REPO = "/home/z/my-project/penguin-git"
DIST = f"{REPO}/build/dist"
DOWNLOADS = "/wwwroot/penguin/downloads"
SOURCE = "/wwwroot/penguin-source"
WEB = "/wwwroot/penguin"

JARS = [
    "KERONGPenguin_Spigot-1.7.6.9.jar",
    "KERONGPenguin_NeoForge-1.20.4-1.7.6.9.jar",
    "KERONGPenguin_Fabric-1.20.4-1.7.6.9.jar",
    "KERONGPenguin_Fabric-1.20.1-1.7.6.9.jar",
]
WEB_FILES = ["version.json", "index.html", "tutorial.html"]
SRC_ZIP = "KERONGPenguin_v1.7.6.9_source.zip"


def md5(path):
    h = hashlib.md5()
    with open(path, "rb") as f:
        for chunk in iter(lambda: f.read(1 << 20), b""):
            h.update(chunk)
    return h.hexdigest()


def run(cli, cmd, timeout=120):
    _, out, err = cli.exec_command(cmd, timeout=timeout)
    text = out.read().decode("utf-8", "replace")
    error = err.read().decode("utf-8", "replace")
    rc = out.channel.recv_exit_status()
    return rc, text, error


def main():
    cli = paramiko.SSHClient()
    cli.set_missing_host_key_policy(paramiko.AutoAddPolicy())
    cli.connect(HOST, port=22, username=USER, password=PWD, timeout=30,
                banner_timeout=30, auth_timeout=30)
    sftp = cli.open_sftp()

    uploads = []
    for name in JARS:
        uploads.append((f"{DIST}/{name}", f"{DOWNLOADS}/{name}"))
    uploads.append((f"{DIST}/{SRC_ZIP}", f"{SOURCE}/{SRC_ZIP}"))
    for name in WEB_FILES:
        uploads.append((f"{REPO}/website/{name}", f"{WEB}/{name}"))

    print(f"== 上传 {len(uploads)} 个文件 ==", flush=True)
    for local, remote in uploads:
        sftp.put(local, remote)
        print(f"  PUT {os.path.basename(local)} → {remote}", flush=True)
    sftp.close()

    rc, out, err = run(cli, "chown www:www /wwwroot/penguin/downloads/*.jar /wwwroot/penguin-source/*.zip "
                            "/wwwroot/penguin/*.json /wwwroot/penguin/*.html && "
                            "chmod 644 /wwwroot/penguin/downloads/*.jar /wwwroot/penguin-source/*.zip "
                            "/wwwroot/penguin/*.json /wwwroot/penguin/*.html && echo OK")
    print("chown/chmod:", out.strip(), err.strip(), flush=True)

    print("== md5 往返核对 ==", flush=True)
    local_md5 = {}
    for local, remote in uploads:
        local_md5[remote] = md5(local)
    rc, out, err = run(cli, "md5sum " + " ".join(r for _, r in uploads))
    remote_md5 = {}
    for line in out.strip().splitlines():
        parts = line.split()
        if len(parts) == 2:
            remote_md5[parts[1]] = parts[0]
    ok = True
    for local, remote in uploads:
        same = local_md5[remote] == remote_md5.get(remote)
        ok = ok and same
        print(f"  {'SAME' if same else 'DIFF'} {os.path.basename(local)} {local_md5[remote]} / {remote_md5.get(remote)}", flush=True)

    print("== 清理旧源码包（留最新 3 个）==", flush=True)
    rc, out, err = run(cli, f"cd {SOURCE} && ls -1t KERONGPenguin_v*_source.zip | tail -n +4 | xargs -r rm -v")
    print(out.strip() or "  无需清理", err.strip(), flush=True)
    rc, out, err = run(cli, f"ls -la {SOURCE}/")
    print(out, flush=True)

    print("== 本机 curl 验证 ==", flush=True)
    rc, out, err = run(cli, "curl -sk -H 'Host: kerong.xin' https://127.0.0.1/penguin/version.json | head -c 200; echo")
    print("version.json:", out.strip()[:160], flush=True)
    checks = [
        ("version.json 版本", "curl -sk -H 'Host: kerong.xin' https://127.0.0.1/penguin/version.json | grep -c '\"version\": \"1.7.6.9\"'"),
        ("index.html 版本三处", "curl -sk -H 'Host: kerong.xin' https://127.0.0.1/penguin/index.html | grep -c '1.7.6.9'"),
        ("tutorial 含新键", "curl -sk -H 'Host: kerong.xin' https://127.0.0.1/penguin/tutorial.html | grep -c 'blocked-senders'"),
    ]
    for label, cmd in checks:
        rc, out, err = run(cli, cmd)
        print(f"  {label}: {out.strip()}", flush=True)
    for name in JARS + ["penguin-source/" + SRC_ZIP]:
        path = f"/penguin/downloads/{name}" if name.endswith(".jar") else f"/penguin-source/{os.path.basename(name)}"
        rc, out, err = run(cli, f"curl -sk -o /dev/null -w '%{{http_code}} %{{size_download}}' -H 'Host: kerong.xin' 'https://127.0.0.1{path}'")
        print(f"  HTTP {path}: {out.strip()}", flush=True)

    rc, out, err = run(cli, "ls /wwwroot/penguin/downloads/ | grep -c upload_ || true")
    print("upload_ 前缀残留:", out.strip(), flush=True)

    cli.close()
    print("md5 全部一致" if ok else "存在 md5 不一致！", flush=True)
    sys.exit(0 if ok else 1)


if __name__ == "__main__":
    main()
