# Arclight-forge 1.20.1 真机复现 harness(1.7.6.8 幽灵玩家修复轮)

复现「未绑定新玩家被踢后在服务器列表一直显示在线」的端到端验证工具链。

## 背景

1.7.6.8 修复的问题(用户报告):新用户进服务器,没在群里输验证码,被绑定
门禁踢出;机器人播报了退出,但服务器列表(客户端多人列表 / /查在线 /
SLP 人数)里一直显示在线。环境:Arclight-forge 1.20.1(混合端,跑的
是 Spigot 构建插件)。

根因(真机日志实锤):Arclight 把 Bukkit PlayerJoinEvent 桥接在原版加入
流程(placeNewPlayer)中段,插件在事件内同步 kickPlayer 会与加入收尾
竞态——断开处理先走完(left the game / 退出播报),加入流程收尾又把
玩家加回在线列表,形成连接已死的幽灵玩家。修复 = 踢出延后一拍
(FoliaCompat.runOnPlayer),详见 GameChat.enforceJoinBinding KDoc。

## 文件

- `setup.sh` — 布局服务器目录(arclight-forge-1.20.1-1.0.6.jar +
  插件 JAR + eula + server.properties:offline/flat/关压缩)。
  插件配置预置 plugins/KERONGPenguin/config.yml(qq-bind.enabled=true)。
- `mcclient.py` — 极简 MC 1.20.1(协议 763)客户端:SLP 状态查询 +
  离线模式登录加入(Handshake → Login Start → Login Success →
  Play 直到 Disconnect 0x1A / EOF;兼容 Set Compression,建议
  network-compression-threshold=-1 免压缩)。
- `harness.py` — 一轮完整测试:启动服务器 → 等 Done → 基线 list/SLP →
  新玩家加入(自动全新名字)→ 读踢出包(验证是绑定门禁踢的)→ 等清理 →
  控制台 list + SLP 双重取证 → 关服 → 判决(GHOST / CLEAN)。
- `diff_jars.py` — 新旧 JAR 的 cn/kerong 类字节最小 diff 分析。

## 用法

```bash
bash setup.sh [插件JAR]                     # 默认线上 1.7.6.7
# 首次启动会下载 Forge/MC 依赖(慢);预置配置见 setup.sh
python3 harness.py --tag baseline           # 旧包复现 → GHOST
python3 harness.py --tag fix --jar build/dist/KERONGPenguin_Spigot-1.7.6.8.jar  # 新包 → CLEAN
python3 diff_jars.py                        # 最小 diff
```

## 两个关键坑

1. **假人回环豁免**:插件把回环地址(127.0.0.1)连接当本地注入假人放行
   绑定门禁(harness 从 127.0.0.1 连会测不到踢出)——必须用本机真实
   外网 IP 连接(harness.py 里的 HOST)。
2. **沙箱后台进程被杀**:服务器必须在单次工具调用内完成
   启动→测试→关服(harness.py 就是为此设计的一体化脚本)。
