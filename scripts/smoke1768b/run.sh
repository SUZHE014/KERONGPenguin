#!/bin/bash
# 1.7.6.8 覆盖轮冒烟：Test1768b（纯函数/结构）+ Test1768bE2E（重建全链路）
set -e
cd /home/z/my-project/repo
export PATH=/home/z/my-project/tooling/jdk-full/bin:$PATH
DIST=build/dist/KERONGPenguin_Spigot-1.7.6.8.jar
G=/home/z/my-project/tooling/gradle-home/caches/modules-2/files-2.1
PAPER=$G/io.papermc.paper/paper-api/1.20.4-R0.1-SNAPSHOT/8b9cca4e56ef91855140e918ec50cb4ed5189d81/paper-api-1.20.4-R0.1-SNAPSHOT.jar
SY=scripts/deps-work/snakeyaml-2.2.jar
ADVENTURE=$(ls $G/net.kyori/adventure-api/4.16.0/*/adventure-api-4.16.0.jar \
  $G/net.kyori/examination-api/1.3.0/*/examination-api-1.3.0.jar \
  $G/net.kyori/examination-string/1.3.0/*/examination-string-1.3.0.jar \
  $G/net.kyori/adventure-key/4.16.0/*/adventure-key-4.16.0.jar \
  $G/net.kyori/adventure-text-serializer-gson/4.16.0/*/adventure-text-serializer-gson-4.16.0.jar \
  $G/net.kyori/adventure-text-serializer-legacy/4.16.0/*/adventure-text-serializer-legacy-4.16.0.jar \
  $G/net.kyori/adventure-text-serializer-plain/4.16.0/*/adventure-text-serializer-plain-4.16.0.jar \
  $G/net.kyori/adventure-text-serializer-json/4.16.0/*/adventure-text-serializer-json-4.16.0.jar \
  $G/net.kyori/adventure-text-logger-slf4j/4.16.0/*/adventure-text-logger-slf4j-4.16.0.jar \
  $G/net.kyori/option/1.0.0/*/option-1.0.0.jar \
  $G/net.md-5/bungeecord-chat/1.20-R0.2-deprecated+build.18/*/bungeecord-chat-1.20-R0.2-deprecated+build.18.jar \
  $G/com.google.code.gson/gson/2.10.1/*/gson-2.10.1.jar \
  $G/com.google.guava/guava/32.1.2-jre/*/guava-32.1.2-jre.jar \
  $G/org.slf4j/slf4j-api/2.0.9/*/slf4j-api-2.0.9.jar 2>/dev/null | tr '\n' ':')
CPB="$DIST:$SY"                                # Test1768b 类路径
CPE="$DIST:$PAPER:${ADVENTURE}$SY"             # Test1768bE2E 类路径（+Bukkit API）

echo "==== Test1768b（纯函数/结构冒烟）===="
javac -cp "$CPB" -d scripts/smoke1768b scripts/smoke1768b/Test1768b.java
java -cp "$CPB:scripts/smoke1768b" Test1768b
echo
echo "==== Test1768bE2E（重建全链路集成冒烟）===="
javac -cp "$CPE" -d scripts/smoke1768b scripts/smoke1768b/Test1768bE2E.java
java -cp "$CPE:scripts/smoke1768b" Test1768bE2E
