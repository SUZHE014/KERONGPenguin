#!/bin/bash
# 1.7.6.9 冒烟：Test1769（纯函数 / ChatFormat 字段 / JAR 资源 / 回归）
set -e
cd "$(dirname "$0")/../.."
export PATH=/home/z/my-project/tooling/jdk21/bin:$PATH
DIST=build/dist/KERONGPenguin_Spigot-1.7.6.9.jar
CPB="$DIST"
echo "==== Test1769（1.7.6.9 冒烟）===="
javac -cp "$CPB" -d scripts/smoke1769 scripts/smoke1769/Test1769.java
java -cp "$CPB:scripts/smoke1769" Test1769 "$DIST"
