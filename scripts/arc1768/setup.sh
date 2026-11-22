#!/bin/bash
# Arclight-forge 1.20.1 复现环境布局(1.7.6.8 幽灵玩家问题)
set -e
BASE=/home/z/my-project
RUN=$BASE/arclight-run
SETUP=$BASE/arclight-setup

rm -rf "$RUN"
mkdir -p "$RUN/plugins"

cp "$SETUP/arclight-forge-1.20.1-1.0.6.jar" "$RUN/"
# 插件 JAR 由调用方指定(测试旧版 1.7.6.7 或修复版 1.7.6.8)
if [ -n "$1" ]; then
  cp "$1" "$RUN/plugins/KERONGPenguin.jar"
else
  cp "$SETUP/KERONGPenguin_Spigot-1.7.6.7_live.jar" "$RUN/plugins/KERONGPenguin.jar"
fi

cat > "$RUN/eula.txt" <<'EOF'
eula=true
EOF

cat > "$RUN/server.properties" <<'EOF'
online-mode=false
level-type=flat
generate-structures=false
spawn-protection=0
max-tick-time=-1
view-distance=4
simulation-distance=4
network-compression-threshold=-1
white-list=false
motd=Arclight Ghost Test
level-name=world
EOF

echo "LAYOUT OK: $RUN"
ls -la "$RUN" "$RUN/plugins"
