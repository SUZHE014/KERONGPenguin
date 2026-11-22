#!/usr/bin/env python3
"""对比新打包 JAR 与线上 base JAR 的 cn/kerong 类字节差异(最小 diff 分析)。"""
import sys
import zipfile

new_jar = "/home/z/my-project/repo/build/dist/KERONGPenguin_Spigot-1.7.6.8.jar"
old_jar = "/home/z/my-project/arclight-setup/KERONGPenguin_Spigot-1.7.6.7_live.jar"


def classes_of(path):
    out = {}
    with zipfile.ZipFile(path) as zf:
        for n in zf.namelist():
            if n.startswith("cn/kerong/") and n.endswith(".class"):
                out[n] = zf.read(n)
    return out


old = classes_of(old_jar)
new = classes_of(new_jar)

added = sorted(set(new) - set(old))
removed = sorted(set(old) - set(new))
changed = sorted(n for n in set(old) & set(new) if old[n] != new[n])

print(f"old={len(old)} new={len(new)}")
print(f"新增({len(added)}):")
for n in added:
    print("  +", n)
print(f"删除({len(removed)}):")
for n in removed:
    print("  -", n)
print(f"变化({len(changed)}):")
for n in changed:
    print("  ~", n, f"  {len(old[n])}B -> {len(new[n])}B")
