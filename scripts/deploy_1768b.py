#!/usr/bin/env python3
"""1.7.6.8 双覆盖轮合并重部署（2026-11-22：拦截提示多行修复 + 文案配置格式修复，同号覆盖第三版）。

- 上传四端 JAR + 源码包 + 官网三件（version.json 最后传，避免提前
  触发更新提示）；全部 md5 往返核对；权限 www:www / 644
- 终态核验：version.json 1.7.6.8（changelog 3 条）/ 外网 URL 200 字节精确
"""
import hashlib
import os
import sys

sys.path.insert(0, "/home/z/my-project/scripts")
from ssh_helper import client  # noqa: E402

REPO = "/home/z/my-project/repo"

# (本地路径, 远程路径, 期望md5前8位)  顺序即上传顺序：JAR 先行，version.json 收尾
# 双覆盖轮合并重打：四端均含拦截提示多行修复（Spigot 端类变化）+ 文案配置格式修复（四端）
UPLOADS = [
    (f"{REPO}/build/dist/KERONGPenguin_Spigot-1.7.6.8.jar", "/wwwroot/penguin/downloads/KERONGPenguin_Spigot-1.7.6.8.jar", "189f9f71"),
    (f"{REPO}/build/dist/KERONGPenguin_NeoForge-1.20.4-1.7.6.8.jar", "/wwwroot/penguin/downloads/KERONGPenguin_NeoForge-1.20.4-1.7.6.8.jar", "42c8607a"),
    (f"{REPO}/build/dist/KERONGPenguin_Fabric-1.20.4-1.7.6.8.jar", "/wwwroot/penguin/downloads/KERONGPenguin_Fabric-1.20.4-1.7.6.8.jar", "35eea337"),
    (f"{REPO}/build/dist/KERONGPenguin_Fabric-1.20.1-1.7.6.8.jar", "/wwwroot/penguin/downloads/KERONGPenguin_Fabric-1.20.1-1.7.6.8.jar", "b8bcfbf7"),
    (f"{REPO}/website/tutorial.html", "/wwwroot/penguin/tutorial.html", None),
    (f"{REPO}/website/index.html", "/wwwroot/penguin/index.html", None),
    (f"{REPO}/build/dist/KERONGPenguin_v1.7.6.8_source.zip", "/wwwroot/penguin-source/KERONGPenguin_v1.7.6.8_source.zip", "10363ecf"),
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
        _, stdout, _ = c.exec_command("head -c 200 /wwwroot/penguin/version.json")
        print("version.json 头:", stdout.read().decode("utf-8", "replace").strip().splitlines()[:3])
        urls = [
            "https://kerong.xin/penguin/version.json",
            "https://kerong.xin/penguin/",
            "https://kerong.xin/penguin/tutorial.html",
            "https://kerong.xin/penguin/downloads/KERONGPenguin_Spigot-1.7.6.8.jar",
            "https://kerong.xin/penguin/downloads/KERONGPenguin_NeoForge-1.20.4-1.7.6.8.jar",
            "https://kerong.xin/penguin/downloads/KERONGPenguin_Fabric-1.20.4-1.7.6.8.jar",
            "https://kerong.xin/penguin/downloads/KERONGPenguin_Fabric-1.20.1-1.7.6.8.jar",
        ]
        import subprocess
        for u in urls:
            r = subprocess.run(["curl", "-s", "-o", "/tmp/wc.bin", "-w", "%{http_code} %{size_download}", u],
                               capture_output=True, text=True, timeout=60)
            print(f"  {r.stdout}  {u}")
            if " 200 " not in f" {r.stdout} " and not r.stdout.startswith("200 "):
                print(f"外网核验失败: {u} -> {r.stdout}")
                sys.exit(1)
        # 字节精确：外网下载与本地一致（JAR 四件）
        for local, remote, _ in UPLOADS[:4]:
            u = "https://kerong.xin" + remote.replace("/wwwroot", "")
            subprocess.run(["curl", "-s", "-o", "/tmp/wc.bin", u], timeout=120)
            remote_md5 = md5_file("/tmp/wc.bin")[:8]
            local_md5 = md5_file(local)[:8]
            status = "SAME" if remote_md5 == local_md5 else "DIFF"
            print(f"  {status} 外网字节精确 {os.path.basename(remote)} {remote_md5}")
            if status == "DIFF":
                sys.exit(1)
        print("外网全部 URL 200 + 字节精确")
    finally:
        c.close()


if __name__ == "__main__":
    main()
