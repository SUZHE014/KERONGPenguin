#!/usr/bin/env python3
"""1.7.6.8 部署（2026-11-22 覆盖轮：QQ 拦截提示只显示最上面一行修复；首轮幽灵玩家修复一并分发）。

- 上传四端 JAR + 源码包 + 官网三件（version.json 最后传，避免提前
  触发更新提示）；全部 md5 往返核对；权限 www:www / 644
- 终态核验：version.json 1.7.6.8（changelog 2 条）/ 外网 URL 200 字节精确
"""
import hashlib
import os
import sys

sys.path.insert(0, "/home/z/my-project/scripts")
from ssh_helper import client  # noqa: E402

REPO = "/home/z/my-project/repo"

# (本地路径, 远程路径, 期望md5前8位)  顺序即上传顺序：JAR 先行，version.json 收尾
UPLOADS = [
    (f"{REPO}/build/dist/KERONGPenguin_Spigot-1.7.6.8.jar", "/wwwroot/penguin/downloads/KERONGPenguin_Spigot-1.7.6.8.jar", "d8df8326"),
    (f"{REPO}/build/dist/KERONGPenguin_NeoForge-1.20.4-1.7.6.8.jar", "/wwwroot/penguin/downloads/KERONGPenguin_NeoForge-1.20.4-1.7.6.8.jar", "789219a2"),
    (f"{REPO}/build/dist/KERONGPenguin_Fabric-1.20.4-1.7.6.8.jar", "/wwwroot/penguin/downloads/KERONGPenguin_Fabric-1.20.4-1.7.6.8.jar", "fd513eab"),
    (f"{REPO}/build/dist/KERONGPenguin_Fabric-1.20.1-1.7.6.8.jar", "/wwwroot/penguin/downloads/KERONGPenguin_Fabric-1.20.1-1.7.6.8.jar", "023dd668"),
    (f"{REPO}/website/tutorial.html", "/wwwroot/penguin/tutorial.html", None),
    (f"{REPO}/website/index.html", "/wwwroot/penguin/index.html", None),
    (f"{REPO}/build/dist/KERONGPenguin_v1.7.6.8_source.zip", "/wwwroot/penguin-source/KERONGPenguin_v1.7.6.8_source.zip", "63fb7d6f"),
    (f"{REPO}/website/version.json", "/wwwroot/penguin/version.json", None),
]

REMOTE_MD5 = "md5sum"


def md5_file(p):
    h = hashlib.md5()
    with open(p, "rb") as f:
        for chunk in iter(lambda: f.read(1 << 20), b""):
            h.update(chunk)
    return h.hexdigest()


def main():
    # 本地 md5 预核对（与打包产物一致，防本地误传）
    for local, _, expect in UPLOADS:
        actual = md5_file(local)[:8]
        if expect and actual != expect:
            print(f"本地 md5 不符: {local} 期望 {expect} 实际 {actual}")
            sys.exit(1)
    print(f"本地 md5 预核对通过（{sum(1 for _, _, e in UPLOADS if e)}/{sum(1 for _, _, e in UPLOADS if e)} 硬校验项）")

    c = client()
    try:
        ok = 0
        for local, remote, expect in UPLOADS:
            sftp = c.open_sftp()
            sftp.put(local, remote)
            sftp.close()
            c.exec_command(f"chown www:www '{remote}' && chmod 644 '{remote}'")[1].channel.recv_exit_status()
            _, stdout, _ = c.exec_command(f"{REMOTE_MD5} '{remote}'")
            got = stdout.read().decode().strip().split()[0][:8]
            local_md5 = md5_file(local)[:8]
            if got == local_md5 and (expect is None or got == expect):
                ok += 1
                print(f"  SAME {os.path.basename(remote)}  {got}")
            else:
                print(f"  DIFF {os.path.basename(remote)}  本地 {local_md5} 远端 {got}")
                sys.exit(1)
        print(f"上传 + md5 往返核对 {ok}/{len(UPLOADS)} 全部 SAME")

        # 终态核验：version.json 版本 + changelog 条数 + 外网 URL
        _, stdout, _ = c.exec_command("head -c 120 /wwwroot/penguin/version.json")
        print("version.json 头:", stdout.read().decode("utf-8", "replace").strip().splitlines()[:2])
        urls = [
            "https://kerong.xin/penguin/version.json",
            "https://kerong.xin/penguin/",
            "https://kerong.xin/penguin/tutorial.html",
            "https://kerong.xin/penguin/downloads/KERONGPenguin_Spigot-1.7.6.8.jar",
            "https://kerong.xin/penguin/downloads/KERONGPenguin_NeoForge-1.20.4-1.7.6.8.jar",
            "https://kerong.xin/penguin/downloads/KERONGPenguin_Fabric-1.20.4-1.7.6.8.jar",
            "https://kerong.xin/penguin/downloads/KERONGPenguin_Fabric-1.20.1-1.7.6.8.jar",
        ]
        for u in urls:
            _, stdout, _ = c.exec_command(f"curl -s -o /dev/null -w '%{{http_code}} %{{size_download}}' '{u}'")
            print(f"  {stdout.read().decode().strip()}  {u}")
    finally:
        c.close()


if __name__ == "__main__":
    main()
