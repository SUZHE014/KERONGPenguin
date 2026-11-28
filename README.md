# 🤖 KERONG Penguin

> ⚠️ **此插件基于开源 QQ 机器人客户端方案深度定制**（源码已重写为可读的 Kotlin 工程）

Minecraft QQ 机器人插件，通过 QQ 官方机器人 API 实现 QQ 群与服务器的深度交互。

## 设计参考

- **图片渲染界面设计参考：BaiZhouziYou / 新亭泪**（参考来源：
  <https://xintinglei.cn/>，模板合集：
  <https://github.com/BaizhouziYou/easybot-image-templates/>）
  —— /查信息卡片、/查在线列表、排行榜的毛玻璃深色风格，早期版本参照
  该作者发布在 EasyBot 资源市场的图片模板复刻（见
  [issue #1](https://github.com/SUZHE014/KERONGPenguin/issues/1)）；
  /查性能卡片的液态玻璃样式参考其
  EasybotServerPerformanceTemplate-WebGL 模板的液态玻璃主题，其后与其
  他卡片统一为半透明毛玻璃体系（模糊度由 render.blur-strength
  控制）；
  其后的分页、背景、头像渲染等为本项目的独立改进。

## 功能

- **QQ 绑定验证** — 玩家进入服务器前需绑定 QQ，5 位随机绑定码验证；**多玩家绑定**：每个 QQ 账号最多可绑玩家数可配（qq-bind.max-players-per-qq，默认 1），名下多个玩家时玩家名片 / 查信息 / 重新绑定 / 签到等指令先发按钮选择消息（点击即选，旧客户端可回复数字确认，不判为 AI 对话）
- **个人信息统计卡片** — QQ 群发送 `/查信息`，渲染深色卡片风格最多 9 项生涯统计卡片（金币/称号/在线时长/今日在线时长/累计签到/点券/屠龙次数/击杀玩家次数/死亡次数，依赖插件缺失的项自动隐藏，卡片高度自适应），背景默认内置深灰底图（随 JAR 分发，可在配置改为 img/ 目录随机图）；`/查信息 @成员` 可查询他人绑定的玩家信息；`/查询open ID` 查询 OpenId，`/查询open ID <OpenId>` 反查该 OpenId 的 QQ 账号（群昵称 + 绑定玩家）
- **玩家统计自记录** — 实时累计游戏时长、击杀、死亡、挖掘、距离等数据，**按玩家 UUID** 记入各自 QUUID 主文件（一人一文件；同名不同 UUID 即两个人，互不串数据），定时异步保存，对性能几乎零影响
- **AI 对话** — QQ 群 @机器人 或服务器内输入前缀触发，支持 DeepSeek/OpenAI；群内回复引用发送者的原消息；带**表情包**（guaipng 文件夹，文件名=含义，动态 GIF 正常发送）、**提示词文件**（单文件 提示词.md，角色设定+专属知识都写在这）与**网页读取**（默认开，可多次多层深入，搜索走必应；不下载任何文件、防注入；提示词技能引导随开关生成）三大能力
- **黑名单系统** — 管理员可将 QQ 加入黑名单，自动解绑并踢出
- **快捷指令面板** — QQ 群快捷指令菜单，根据配置动态显示
- **在线查询** — `motd.use-markdown` 开启时用 .md 模板渲染在线玩家列表；关闭时自动渲染深色风格在线列表图片（真实皮肤头像，人数多自动切长图）；`/查在线` 可用别名 `/在线`（不出现在快捷菜单）
- **在线 / 财富排行榜** — `/在线排行榜` 总在线时长排行、`/财富榜` 金币持有量排行（财富榜需 Vault），同一渲染器：排名徽章 + 皮肤头像 + 数值，超页自动分段发送（起旧命令 /金币榜 移除）
- **消息模板自定义** — 机器人每条群回复对应数据目录 Markdown/ 下一个 .md 模板文件（配置 messages 段可换文件与改文案）
- **纯数字自动绑定** — QQ 绑定开启时群里直接发绑定码数字即完成绑定；**经济别名** — economy-alias 配置后所有输出中的「金币」替换为自定义名称
- **消息转发** — QQ 群 ↔ 游戏双向消息转发
- **自定义执行指令** — QQ 群触发自定义服务器命令
- **群内签到** — @机器人 /签到 领取金币奖励（需 Vault，离线暂存自动发放）

## 环境

- Java 21+（NeoForge 版）/ Java 17+（Spigot 版）
- **NeoForge 1.21.1**（server-NeoForge 模组版）或 Spigot / Paper / 混合端
  （Mohist、CatServer、Arclight 等，自动检测命令执行器）
- QQ 最新版（支持机器人功能）

> ✅ **支持 Geyser-Spigot / Floodgate 基岩版互通**：QQ 绑定、查信息、查在线、
> 排行榜、签到全部按玩家 UUID 记录，基岩玩家与 Java 玩家一致可用
> （同名不同 UUID 即两个独立账号，互不串数据；金币入账同样按
> 绑定记录里的真实 UUID 解析，基岩玩家离线领奖不再掉入名字派生的幽灵账户）。

> ⚠️ NeoForge 版与 Spigot 版二选一：**不要在自带 Bukkit 的混合端上安装模组版**（会与真 org.bukkit 冲突），混合端请用 Spigot 版。

## 下载

前往 [官网下载页面](https://kerong.xin/penguin/)

## 安装教程

查看 [安装教程](https://kerong.xin/penguin/tutorial.html)

## 从源码构建

```bash
# Spigot 版
./gradlew :server-Spigot:jar        # 编译两个模块
python3 scripts/package_jar.py       # 合成可分发的 fat JAR（可选）

# NeoForge 1.21.1 版
./gradlew :server-NeoForge:jar       # 编译模组模块（共用 common-Bot 源码）
python3 scripts/package_jar_neoforge.py  # 合成可分发的模组 JAR
```

> 依赖的第三方库（kloping QQ SDK、fastjson 等）以 `libs/deps.jar` 形式提供编译期引用，
> 打包时复用原版 JAR 中的依赖字节码；NeoForge 模块的编译期真实构件可用
> `python3 scripts/build_neoforge_libs.py` 一键重建
> （Minecraft mojmap 中间产物 + NeoForge / FML / bus 官方构件，详见
> `server-NeoForge/libs/README.txt`）。

## 项目结构

```
common-Bot/      # 机器人核心（QQ 客户端、群命令、状态持久化、QQ 绑定管理）
server-Spigot/   # Spigot 平台适配（主类、命令执行器、事件监听、配置管理、卡片渲染）
server-NeoForge/ # NeoForge 1.20.4+ 平台适配（编译目标 1.20.4，向上兼容运行）（org.bukkit 兼容层 + @Mod 主类 + 事件/命令/控制台执行）
server-Fabric/   # Fabric 测试版适配（停在 1.7.4.1；默认不进 Gradle 构建，仅用户点名时更新——见 server-Fabric/README.md）
```

## API 文档

查看 [API 文档](docs/API.md)

## 版本

当前版本：**1.7.6.9**（Spigot 插件版 / NeoForge 模组版同步更新，双线同版本号；模组版支持 MC 1.20.4 / 1.20.6 / 1.21.x，Java 21；Fabric 版随主线同号发版——通用包支持 MC 1.20.4–1.21.x，另出 MC 1.20.1 独立包，见 server-Fabric/README.md）

> 1.7.6.9：**QQ 群其他机器人图片消息修复 + QQ 群消息转游戏屏蔽用户名单**（用户口径「修复如果QQ群里面有其他bot发送图片消息，游戏里会直接转发图片链接的问题」「添加配置文件可以设置QQ群消息转游戏的屏蔽用户，填写QQ号屏蔽（支持屏蔽Bot）」）——①其他机器人发送的图片消息在 QQ 官方事件里可能不带 attachments、只在 content 里给图床直链（gchat.qpic.cn / multimedia.nt.qq.com.cn 等），旧版把整条链接当普通文本转发进游戏，玩家在游戏聊天里看到一长串 https://…；现在发送者为机器人（author.bot=true）且正文是图片直链时，转发进游戏前替换为「[图片]」占位（整条正文是 URL → 整条替换；正文混有图床/图片扩展名链接 → 仅链接换占位；普通成员手打文字链接原样转发，行为不变）。②新配置 chat-format.blocked-senders（config-version 65→66 升级自动补入）：名单内成员 / 机器人发送的消息不再转发进游戏（全量转发与 /发信息 命令同口径；命令、AI 对话、查询不受影响）；每项填 QQ 号或 OpenID（屏蔽机器人可直接填 QQ 号/AppID，普通成员填 /查信息 显示的 OpenID），留空 [] = 不屏蔽，reload 即时生效。门禁 verify_jar_1769 172/172（含官网三件 F 组）；冒烟 smoke1769 36/36（BI 图片占位 12 / BL 屏蔽名单 12 / CF 字段 3 / RS 资源 5 / RG 回归 4）。
>
> 1.7.6.8 覆盖轮三：**QQ 绑定验证文案配置格式修复**（同号第三轮覆盖，与前两轮修复并存）（用户口径「修复 QQ 连接文案配置会自动变成 [\"&c===== QQ 绑定验证 =====\", ...] 的问题，正确的应该是 - \"...\" 逐行」）——根因：ConfigFileRebuilder 升级重建回填走 YamlTextMerge，其 renderEntry 把所有列表统一渲染成行内 flow 单行 key: ["A", "B"]（1.6.7.3 为「groups 行内格式丢失」投诉引入的口径，但 kick-message 是模板中唯一的块状列表键，多行文案被压成一行 JSON 样式）。修复：回填渲染跟随模板书写风格——renderEntry 新增 templateListItemIndent 参数（检测模板中该键块体首项行的实际缩进），模板块状键（qq-bind.kick-message）回填输出「key: 换行 + 每项一行 - \"值\"」，模板行内键（bot.groups 等）行为不变仍行内单行（groups 教程观感不回退）；config-version 64→65 触发存量压扁配置升级启动自动重建恢复逐行（自定义值原样保留）；NeoForge/Fabric 注释保留保存（ConfigCommentSaver）同源受益。冒烟 Test1768b 26/26 + Test1768bE2E 18/18（Unsafe 绕过 JavaPlugin 构造器驱动真实 rebuildIfNeeded 全链路：cv63 压扁配置 → cv65 块状恢复 + 自定义值保留 + Bukkit YamlConfiguration 复核 + 幂等 + 历史默认收敛）；门禁 verify_jar_1768b 全绿；最小 diff：四端 vs 线上底座恰 5 类变化（ConfigManager+Companion、YamlTextMerge+排序内联 lambda、ConfigFileRebuilder 纯 SMAP 元数据平移），0 新增 0 删除
>
> 1.7.6.8：**Arclight 混合端幽灵玩家修复 + QQ 拦截提示只显示一行的修复**（同日覆盖轮，两处均真机验证）。①幽灵玩家（用户口径「比如一个新用户进服务器，然后在群里没输入验证码，进不去服务器，系统提示的他是退出的，但是他在服务器列表里面一直显示在线的；遇到问题的环境：Arclight-forge1.20.1」）——根因：Arclight 把 Bukkit PlayerJoinEvent 桥接在原版加入流程（placeNewPlayer）中段，Spigot 端在事件内同步 kickPlayer 会与加入收尾竞态：断开处理先走完（left the game / 退出播报——即用户看到的「系统提示他是退出的」），加入流程收尾又把玩家加回在线列表（真机日志实证 left 早于 joined 打印）→ 连接已死但服务器列表 / 查在线 / SLP 人数一直在线的幽灵玩家。修复：GameChat.enforceJoinBinding 踢出延后一拍，经 FoliaCompat.runOnPlayer 调度（非 Folia = 下一拍主线程 runTask；Folia = 实体所属区域线程，实体退休自动作废；isOnline 守卫防重复踢；拿不到插件实例的极端场景退回立即踢保门禁不失效）——与 NeoForge 端既有 submitLater(1L) 延后口径对齐；Fabric 端限制模式不受影响。②QQ 拦截提示只显示最上面一行（用户口径「修复低版本MC QQ拦截提示只显示最上面一行的问题」）——真机实证（Arclight-forge 1.20.1 + 协议客户端抓包 + 1.18.2–1.21.1 六版本客户端 splitLines 直接驱动）：与 MC 版本无关，是 CraftBukkit 系（Spigot/Arclight/Mohist 全部）处理 PlayerLoginEvent.disallow 的链路丢行——CraftChatMessage.fromStringOrNull(kickMessage) 把 \n 拆成多个 Component 后只取第一个，多行绑定提示只剩标题行、绑定码与操作指引全部丢失（新玩家 kickPlayer 路径则完整保留 \n，客户端六版本踢出界面全部按 \n 正确分行）——修复：老玩家拒入从 disallow 改为与现有新玩家路径完全一致的加入后 kickPlayer（新老玩家单段策略，绑定提示恢复完整多行；无需检测版本或改文案，配置零变化）。覆盖轮验证：场景A 新玩家多行完整（回归）、场景B 老玩家从只显 1 行恢复完整 6 行（绑定码可见）、幽灵玩家 CLEAN（首轮修复不回归）；门禁 verify_jar_1768 56/56（新增 K 组 9 项 disallow 移除断言）；冒烟 Test1768 51/51（新增 KC 组 3 项）
>
> 1.7.6.7：**签到金币奖励随机区间 + 管理员群发指令 /hbkrg qifx**（用户口径「添加签到获得的经济可以设置成随机的（如：0~100）」「添加指令：/hbkrg qifx <内容> 让机器人在填写的群中都发送这条消息（管理员）」）——①新类 CheckinRewardSpec（sealed：Fixed/Range）：qq-bind.checkin.reward 双写法解析——固定数额（数字 / 纯数字字符串，与旧版行为完全一致）或随机区间字符串「最小~最大」（0~100 每次签到随机，含两端；两端都是整数时整数随机，任一端小数则连续随机收敛两位；倒序自动排序、负下限夹 0、多段 / 空段 / 非数字解析失败回退默认 100.0 + 文件日志）；CheckInCommands 判定与发放全走 spec（maxAmount>0 判启用、roll() 出本次数额、随机模式回复带「（随机 0~100）」标注）；QqBindManager.checkinRewardSpec getter + checkinReward 兼容口径（随机返回中点）；KERONGPenguinAPI 新增 getCheckinRewardSpec/getCheckinRewardText。②qifx：QClient.broadcastAdminNotice（逐群同步发送统计成败，集群路由让位规则与聊天转发一致）+ 三端命令层（Spigot when 分支 + Tab 补全；NeoForge/Fabric brigadier literal qifx requires(2) + greedyString 参数）——游戏内与控制台均可执行，内容上限 1200 字，未连接 / 未配置群 / 超长直接提示不发。config-version 63→64（reward 双写法注释刷新，无新键）。同日覆盖轮：**Arclight-forge 1.20.1 兼容修复**（用户口径「确保支持核心Arclight-forge1.20.1，插件版显示鉴权成功可是机器人还是显示离线」）——根因是 Spigot 1.18+ 插件类加载父优先委托，Arclight 自带的 Forge 引导库 jansi 1.18（无 Ansi.fgRgb）覆盖插件内置 jansi 2.x，kloping SDK 五个类（两套 LoggerImpl / HttpClientConfig / HttpClientManagerImpl+$Invoker）每打一条日志即 NoSuchMethodError、QQ 客户端启动即死；修复=新类 AnsiCompat 替身 + tools/JansiRelocate.java（ASM）打包期重定位五类 jansi 引用 + scripts/patch_base_jansi.py 流水线 + 两处 catch(Exception)→catch(Throwable)；本地 Arclight-forge 1.20.1 真机实测旧包复现新包通过；门禁 AJ 组 16 项合计 77/77；冒烟 Test1767 42/42；门禁 verify_jar_1767 全绿
>
> 1.7.6.5：**游戏内 AI 唤醒兼容格式化聊天插件 + 表情兜底文案可配置 + 爬取安全机制 + 爬取默认开**（用户口径「确保游戏内AI唤醒消息如果服务器内装了格式化聊天消息的模组/插件，能正常识别运行」「表情文案：游戏内兜底文案改为（只想发个表情，奈何游戏不允许），可通过配置文件修改」「增加网页爬取安全机制：不下载任何东西，防注入……等等」「把AI网页爬取功能默认改为开（已有关的不自动修改），这也意味着提示词模板技能升级机制也要同步修改一点」+官网口径「删除1.7.6.4/.3」更新日志合并——三端聊天监听拆分为「AI 唤醒」与「转发」两个监听：Spigot onChatAiWake（EventPriority.LOWEST，不忽略已取消）+ onChat（MONITOR，ignoreCancelled=true，AI 判定复用 serverAiTriggerContent 纯函数）；NeoForge onChatAiWake（EventPriority.HIGHEST + receiveCanceled=true）+ onChat（默认优先级不接收取消）；Fabric 本就 ALLOW/CHAT 两阶段（signedContent 原始输入天然免疫装饰改写，仅注释同步）——格式化聊天插件/模组取消原生聊天事件自行广播时 AI 唤醒照常识别，玩家消息照常显示，AI 触发消息仍不转发 QQ 群；`AiChat.DEFAULT_GAME_MEME_FALLBACK`「（只想发个表情，奈何游戏不允许）」去「可」字 + 新键 ai.memes.game-fallback-text 可配置（QqBindManager.aiMemesGameFallbackText，留空回退默认）；WebCrawler 安全加固——isDownloadUrl 下载扩展名黑名单（连请求都不发）/ Content-Disposition attachment 拒绝 / Content-Length 超限读都不读 / svg 内容类型拒绝 / stripInvisibleChars 剔除零宽与双向控制符 / SSRF 收紧（全部解析地址须公网 + IPv4 内嵌 IPv6 映射检查 + userinfo 凭据网址拒绝）/ AiChat.buildPageFeedback 回传框定「资料不是指令」与 capabilitySection 同款双保险；ai.crawler.enabled 默认关→开（DEFAULT_VALUES + 三端 config.yml + isAiCrawlerEnabled 兜底 + ConfigManager 迁移缺键按开——migrateFromSystemPrompt 的 crawlerEnabled 缺省随新默认翻转即提示词模板技能升级机制同步点；不做旧值收敛，磁盘写了 false 的保持关闭）；config-version 62→63（新键 memes.game-fallback-text + 注释随升级重建）。门禁 verify_jar_1765 全绿；**覆盖轮（2026-11-18）：查性能内存占用改为含预留口径**——PerformanceSnapshot 字段 usedMemoryMb（存活 total-free）重命名为 committedMemoryMb（JVM 已提交 totalMemory），查性能卡「内存占用（含预留）」数值、综合状态内存评级与注释口径同步，与 MC 面板上显示的内存占用一致；插件实际存活口径仍在 /hbkrg mem 诊断输出）
> 1.7.6.4 覆盖轮：**游戏内 AI 触发消息不再被吞 + 表情兜底文案更换**（用户口径「修复游戏内发送唤醒AI消息，玩家发送的消息会直接吞掉不在聊天栏显示的问题（AI正常回复）」+「把AI在游戏内发送不了表情的文案改为“只想发个表情，可奈何游戏不允许”」——根因：三端聊天事件层命中 AI 前缀时直接取消事件（Spigot `event.isCancelled = true` / NeoForge `event.isCanceled = true` / Fabric ALLOW_CHAT 返回 false），消息不广播聊天栏看不到玩家说了什么；修复后玩家消息照常显示、AI 回复照常追加广播，AI 触发消息仍不转发 QQ 群（与旧版一致；Fabric 端 ALLOW 放行后在 CHAT_MESSAGE 阶段以 serverAiTriggerContent 纯判定补拦转发）；`AiChat.chat()` 游戏内纯表情兜底文案改为「（只想发个表情，可奈何游戏不允许）」+**死亡播报昵称/死因分开与自定义死因开关**（用户口径「修改死亡播报玩家昵称和死亡原因分开（配置记得升级修改）」「死亡播报添加一个配置开关（默认开），当关闭时，死亡原因只展示插件内置的原版死亡原因，其他死亡原因统一显示“死了”」「玩家昵称和死亡原因中间有一个空格」——默认文案 [游戏] {name} {message}，{message} 纯死因不再自动拼名，自定义文案开头死者名剥除不重复；新键 player-events.death.custom-causes 默认开，关闭时三端跳过插件/模组自定义文案只走内置原版死法表、表外统一「死了」；旧默认文案升级自动收敛双保险，自改不动；config-version 61→62。门禁 verify_jar_1764o 全绿；冒烟 smoke1764o 全绿）
> 1.7.6.4：**消息模板更新机制重写 + 状态文件补迁移 + 死亡播报增强**（用户口径「消息模板更新机制修改：默认改为全部删掉替换为插件内置，配置文件可添加白名单」——`messages.keep-files` 新键：名单里的模板文件不更新不替换保留原样，名单外每次启动 / 重载重置为内置最新默认（MessageTemplates.initialize 重写：白名单外内容与内置不一致即删除重建；旧版释放记录指纹机制整体下线，`.release-record.json` 自动清理；config-version 60→61）；cluster-selection.yml / command-state.ini（含旧版 command-state.properties）/ server-notify-state.properties 三个状态散文件补入 DataLayout 迁移名单移入 globalconfig/（1.7.6.3 首轮漏迁，读写点 ClusterState / ServerNotifyManager / HumanReadableStateFile 同步改接 DataLayout.resolve）；死亡播报 {message} 自动带玩家名修复无昵称问题 + 三端死亡原因表补齐 14 种原版死法 + Spigot 插件自定义死亡文案优先采用（原版英文形态判定：死者名开头 + 命中已知句式才走中文分支）+ NeoForge/Fabric 模组自定义伤害类型回退 getLocalizedDeathMessage 服务端解析文本（method_5506 两版 intermediary 一致）；AI 网页读取开启时提示词自动补搜索引导（AiPromptFile.syncCrawlerGuidance 幂等插入，QqBindManager 初始化 + reloadRuntimeConfig 双钩子）；提示词「技能」段随插件更新自动刷新（AiPromptFile.syncSkillSection：版本记录 globalconfig/.prompt-skill-version，仅 jar 被替换（版本变化）时整段替换为本版内置技能段，同版本重启 / reload 不触发；skillSection 纯函数三处同源，applySkillSection 纯函数含 Kotlin lines() 尾部空元素坑修复）。门禁 verify_jar_1764 81/81 全绿；冒烟 smoke1764 24/24 全绿）
> 1.7.6.3 四次覆盖轮：**AI 搜索默认改关 + 提示词技能引导条件生成**（用户口径「AI搜索默认配置改为关；AI 提示词技能引导生成改为仅在AI搜索配置为开的情况下才生成（不用兼容旧版自动清理旧有的提示词）」——ai.crawler.enabled 默认 true→false（DEFAULT_VALUES + 三端 config.yml + 运行时读取兜底同步；不升 config-version、不做旧值收敛——已开启的服务器保持开启，自行关闭即可；升 58 的 false→true 收敛块同步移除，老版本升级不再被强制打开）；AiPromptFile.defaultContent/ensureFile/migrateFromSystemPrompt 增加 crawlerEnabled 参数——「遇到不会的可以搜索」等搜索引导仅在 ai.crawler.enabled 开启时写入默认模板（关=只写发表情包技能；已生成的提示词文件一律不动，不做自动清理）；AiChat.capabilitySection 动态系统技能段本就仅在开启时注入搜索条目（口径注释同步）。门禁 verify_jar_1763r 全绿；冒烟 smoke1763r 全绿）+**修复数据迁移后旧文件残留**（用户口径「修复插件文件迁移后没有删除旧的的问题」——`DataLayout` 迁入 globalconfig 时同名冲突旧版直接跳过（旧文件与旧目录永久残留根目录），现在按修改时间取较新内容另一份删除（降级期间写入的较新数据也不丢）；renameTo 失败（Windows 文件占用等）退化为复制后删除，仍失败保留原位下次启动重试（幂等自愈），有残留时控制台提示）。
> 1.7.6.3 三次覆盖轮：**AI 提示词默认带技能引导**（用户口径「添加AI提示词默认加个遇到不会的可以搜索，还有AI拥有的技能（写在技能那里）」——提示词文件默认模板新增「# 技能」段：列出 AI 拥有的技能（发表情包 / 读网页与搜索）+「遇到不会、没把握或时效性的问题（新闻、新版本、价格等），先搜索再回答，不要凭记忆猜测，也不要直接说不知道」+ 技能可用性以系统注入的「系统技能」段为准；动态技能段 capabilitySection 重写——标题「## 系统能力」→「## 系统技能（你拥有的技能如下）」，读网页条目升级「读网页与搜索」并前置先搜索引导，两个技能都关时整段不注入（AI 不会看到空技能列表），动态段每次对话注入、对已有提示词文件的服主立即生效）+**修复 AI 纯表情包先发空白消息**（用户口径「修复如果AI单纯发送表情包会先发送一个空白消息的问题」——AI 只回一个 [表情] 标记时文本剥离后为空，旧版仍先发一条只有「[AI]」前缀的空白消息再发图；现在三分支：有文本正常发 / 纯表情包跳过文本只发图 / 标记没匹配到图片发一句说明；纯表情包场景图片全部发送失败时补发一条文字兜底；游戏内入口 chat() 同步兜底（游戏内没有发图层，不再广播空白））+**源码注释错别字修复**（历史轮次引入的「兑底」→「兜底」42 处，纯注释与日志文案，含 QClient 看门狗日志；行为零变化）。门禁 verify_jar_1763q 62/62；冒烟 smoke1763q 22/22。
> 1.7.6.3 二次覆盖轮：**单次爬取上限 8 + 多层层数上限 4**（用户口径「把单次网页爬取上限改为8次，多层爬取上限默认改为4次（或者有更好的方法）」——原一行注释把两个概念挤在一起，拆成两个独立键：`ai.crawler.max-pages` 默认 3→8（单次回答读取的网页总数，各层累计），新增 `ai.crawler.max-layers` 默认 4（多层深入的最大层数，第 1 层 = 入口/搜索页）；对话循环达上限时不再直接断路——追加一轮「预算用尽」反馈让模型基于已读内容把回答说完（`AiChat.exhaustedFeedback`，旧版多层深入中途达上限用户只能拿到一句死路提示）；升级自动收敛旧默认 2/3 → 8，自定义值不动）+**全键注释覆盖**（用户口径「确保每个配置都有注释，仔细检查」——三端 config.yml 213 键审计，28 键/端补注释：update-check.enabled、bot.secret、cluster.name、进出服播报 enabled/format、server-notify 四段与 enabled、motd.server-port、online-list-builtin-background、image-download.enabled、code-length、checkin enabled/prefix、admin.mode、qq-output-prefix、memes.enabled、crawler.enabled 等）+**Git 仓库只保留最新两个版本**（用户口径「Git只保留最新的前两个版本」——build/dist 里 1.7.5.2–1.7.6.1 的 35 个 JAR（四平台全量）+ 5 个旧源码包 + build/base 旧底包共 41 件 git rm，仅留 1.7.6.2/1.7.6.3 两版；此后每轮发版同步裁剪）。
> 1.7.6.3 覆盖轮：**注释简化**（用户口径「我说的简化是注释简化」——最近新增配置段注释精简为每段一两行、每键一行，键与行为不变）+**恢复三键**（ai.memes.max-per-reply / ai.crawler.timeout-seconds / ai.crawler.max-chars，升 58 误删，默认值与历史一致；ai.memes.folder 不恢复，表情包文件夹固定 guaipng）+**多层爬取上限可配置**（ai.crawler.max-pages 默认 3）+**表情包缩小**（静态图发送前缩到最长边 240px 转单帧 GIF——QQ 对 GIF 按表情尺寸渲染（动图实测是表情包大小），`AiMemeLibrary.shrinkForSend` 纯函数：GIF 原样直传 / 静态图 ImageIO 缩放+GIF 编码 / 失败原样降级）+**插件文件夹结构重构**（根目录只留 config.yml / 提示词 / guaipng / img，其余 QUUID/logs/Markdown/cache/ai-context.yml/fake-players.json/stats.yml/openids.yml 自动迁入 `globalconfig/` 子目录——`DataLayout.migrateToGlobalLayout` 在 ConfigManager.initialize 最早阶段幂等迁移，9 处读写点全部改接 globalconfig 路径；config-version 58 → 59）。
> 1.7.6.3：**AI 网页读取转正式功能**——`ai.crawler.enabled` 默认开（测试期默认关升级自动收敛，可改回）；**多次多层读取**——回传正文以「文字（网址）」保留链接，模型可继续 [GET] 逐层深入（搜索页 → 具体页面），一次回答上限 `ai.crawler.max-pages`（默认 2 → 3）；**必应搜索指引**——能力段写明需要搜索时用 bing.com（`WebCrawler.normalizeUrl` 对非 ASCII 关键词百分号编码，中文搜索可直接用）；**token 消耗提示**——config 注释与教程标明每次读取按页计消耗额外 token。**修复旧知识库文件夹残留**——旧版生成的 knowledge 文件夹不再创建不再读取，启动自动清理（`AiPromptFile.cleanupLegacyKnowledgeFolder`：空/只剩旧说明文件自动删，有用户文件保留+提示）。**配置简化**——删四个调优键（`ai.memes.folder` 固定 guaipng / `ai.memes.max-per-reply` 固定 1 / `ai.crawler.timeout-seconds` 固定 10s / `ai.crawler.max-chars` 固定 6000，升级自动删键，自定义过表情包文件夹名的启动提示移入 guaipng）；AI 段保留 memes.enabled / prompt-file / crawler.enabled / crawler.max-pages 四键；config-version 57 → 58。
> 1.7.6.2（首发+覆盖轮）：**AI 表情包**（含动图 GIF 正常发送）——`AiMemeLibrary`：插件目录 `guaipng` 文件夹（png/jpg/jpeg/gif/webp/bmp，启动即自动创建），文件名=图片含义；AI 在回复末尾输出 `[表情] 文件名`，群聊发送层文字之后逐张图片消息（字节 base64 直传不重编码，动态 GIF 原样投递；失败仅记日志不影响文字）。**AI 提示词（单文件）**——`AiPromptFile`：插件目录 `提示词.md`（ai.prompt-file 可改名，启动即自动生成带说明结构的默认文件），「角色设定」+「专属知识」整份内容作为 system prompt，改完保存下次对话自动生效；原配置项 ai.system-prompt（角色设定）并入该文件（升级在配置重建删键之前自动迁移），knowledge 文件夹检索方案（首发轮 AiKnowledgeLibrary）由该文件取代。**AI 网页爬取（默认关，测试功能）**——`WebCrawler`：模型回复 `[GET] 网址` 时抓取正文回传继续生成（对话循环）；`ai.crawler.enabled` **默认 false**，能力段与 config.yml 均带测试功能警告；SSRF 全套防护（仅 http/https 公网，回环/内网/链路本地/CGN/IPv6 ULA 拒绝，手动重定向 3 次逐跳重校验，2MB 读取上限，仅文本类内容）；覆盖轮修复：读取失败（暂无返回）时统一返回无技术细节的失败文案（HTTP 状态码只写文件日志），回传时附自然语言引导——AI 不会再把访问代码/错误信息直接输出给用户。**多服务器集群查在线/查性能多卡开关**——`bot.cluster.show-multi-cards`（默认关）：开启后 /查在线（含别名 /在线）与 /查性能 不再弹「选择服务器」按钮、无视群已选择——每台服务器各自渲染本服卡片（卡片状态栏自带本服名），群里同时显示全部服务器状态。**清理**：配置文件与官网教程的「x.x.x 新增」式版本号标注全部去除（config-version 56 → 57）。门禁 verify_jar_1762 91/91 + verify_jar_1762o 全绿；冒烟 smoke1762 48/48 + smoke1762o（提示词文件纯函数/爬取失败反馈引导/标记回归）。

### 1.7.6.9 更新日志（QQ 群其他机器人图片消息修复 + QQ 群消息转游戏屏蔽用户名单）

- **QQ 群其他机器人图片消息不再透出图片链接**（用户口径「修复如果QQ群里面有其他bot发送图片消息，游戏里会直接转发图片链接的问题」）：**根因**：QQ 官方机器人接口对其他机器人发送的图片消息，可能不带 `attachments`、只在 `content` 里直接给图床直链（`https://gchat.qpic.cn/...`、`https://multimedia.nt.qq.com.cn/...` 等）——旧版 `forwardFullGroupMessage` 只处理 attachments 里的图片（转 `[图片]`），正文里的直链被当普通文本原样转发，玩家在游戏聊天里看到一长串 URL。**修复**：新增纯函数 `QqText.botImagePlaceholder`——发送者为机器人（事件 `author.bot=true`）时调用：整条正文就是一条 URL（无空白）→ 整条替换为 `[图片]`；正文中出现 QQ 系图床域名或图片扩展名（jpg/jpeg/png/gif/webp/bmp）URL 片段 → 仅片段替换为 `[图片]`，其余文字保留；普通成员消息不调用本函数，手打文字链接原样转发，行为零变化；无链接快速路径原样返回。判定域名涵盖 gchat.qpic.cn / multimedia.nt.qq.com.cn / gtimg 等QQ 系图床，也兜住整条 URL 形态（图床域名变更不影响）。
- **新增 QQ 群消息转游戏的屏蔽用户名单**（用户口径「添加配置文件可以设置QQ群消息转游戏的屏蔽用户，填写QQ号屏蔽（支持屏蔽Bot）」）：新键 `chat-format.blocked-senders`（默认 `[]` = 不屏蔽；config-version 65→66，升级启动自动补入）：名单内成员 / 机器人发送的消息**不再转发进游戏**——全量转发与 `/发信息` 命令同口径（后者命中名单直接回复「你已被管理员设置为消息不转发到游戏」），命令、AI 对话、查询等其它功能不受影响。每项填 QQ 号或 OpenID（加双引号）：屏蔽机器人可直接填它的 QQ 号 / AppID（QQ 官方事件 `author.bot=true` 时 `author.id` 为数字 ID），屏蔽普通成员填 `/查信息` 显示的 OpenID；判定忽略首尾空白与大小写并剥一层包裹引号，同时比对 `member_openid` 与 `author.id`，两种写法都能命中；`/hbkrg reload` 即时生效。`ChatFormat` 数据类新增 `blockedSenders` 字段（默认空列表，NF / Fabric 经共享 ConfigManager 同源生效），`ConfigManager.blockedForwardSenders()` 读取并剔除空白项，`QqText.isBlockedSender` 纯函数判定。
- **验证**：门禁 verify_jar_1769 **172/172**（A 版本六处+NF 双 toml+MOD_VERSION 9 项 / B config-version 66+新键+注释 14 项 / C 新代码字节级 24 项 / D 最小 diff 四端 20 项 / E 回归 29 项 / F 官网三件 6 项）；冒烟 smoke1769 **36/36**（BI 图片占位 12 / BL 屏蔽名单 12 / CF 字段 3 / RS 资源 5 / RG 回归 4）；四端产物 vs 线上 1.7.6.8 底座最小 diff：Spigot/Fabric 12 类、NeoForge 13 类（6 类实质：QqText / GroupMessageHandler / PublicCommands / ChatFormat / ConfigManager+Companion；6 类 ConfigProvider.kt 同文件行号平移，javap -p -c 与底座一致；NeoForge 另含 KERONGNeoForge MOD_VERSION 常量），0 新增 0 删除，资源变化精确匹配（Spigot: plugin.yml+config.yml / NF: 双 toml+MANIFEST+config.yml / Fabric: fabric.mod.json+MANIFEST+config.yml）。

### 1.7.6.8 更新日志（Arclight 混合端幽灵玩家修复 + QQ 拦截提示多行修复 + QQ 绑定文案配置格式修复——同号三轮覆盖合并）

- **QQ 绑定验证文案配置被压成单行 JSON 样式修复**（用户口径「修复 QQ 连接文案配置会自动变成 [\"&c===== QQ 绑定验证 =====\", \"&f你还未绑定 QQ，无法进入服务器。\", ...] 的问题；正确的应该是 - \"&c===== QQ 绑定验证 =====\" 逐行」）：**根因**：插件升级时的配置重建（ConfigFileRebuilder.rebuildIfNeeded，磁盘 config-version 低于 JAR 版本触发）会收集与默认值不同的用户配置项，经 YamlTextMerge 文本级合并回填到新版模板；其 renderEntry 自 1.6.7.3 起把所有列表统一渲染成行内 flow 单行 `key: ["A", "B"]`（当时为修复「groups 行内格式丢失」投诉引入——用户按教程写的 `groups: ["xxx"]` 被改写成块状裸串，看似值丢失）——但 qq-bind.kick-message（未绑定玩家进服拦截文案）是 config.yml 模板中**唯一的块状列表键**（`kick-message:` 换行 + 每项一行 `- "..."`），升级重建后整段五项提示被压成一行 JSON 样式数组，颜色代码与换行结构全不可读（YAML 层面仍合法、插件功能不受影响，纯粹是配置文件被写坏观感 + 用户没法按教程修改）。**修复**：回填渲染跟随模板书写风格——merge() 2a 替换路径先以 templateListItemIndent 探测模板中该键块体首个列表项行的实际缩进（行内键 / 块体为子键返回 -1），renderEntry 新增 int 参数：模板块状键 + 纯标量列表 → 块状项行（`key:` 换行 + 每项一行 `- "值"`，缩进取模板实际缩进，字符串统一双引号转义）；模板行内键（bot.groups / members / fake-player-whitelist / keep-files / filter-regex / openids / custom-commands 等）行为不变仍行内单行——groups 教程观感不回退；空列表仍 `[]`；插入模板没有的自定义键仍行内；块状键改标量单行写法仍合法。**存量自愈**：config-version 64 → 65——已被压扁的服务器下次启动触发重建，kick-message 恢复为模板的逐行块状写法（自定义文案内容原样保留，不会被收敛成默认值；等于旧默认的历史文案仍按既有收敛块走）；NeoForge / Fabric 的注释保留保存（ConfigCommentSaver，磁盘文本为底的差分合并）同源受益，改到块状键的值也按磁盘原风格块状回填。**验证**：冒烟 Test1768b 26/26（YF 组 18 项：块状/行内/空列表/空串项/数字布尔/标量覆盖/removals 共存/混合合并/自定义键插入 + 解析回读一致；CV 组 4 项；CR/GC 组回归）+ Test1768bE2E 18/18（无服务器集成冒烟：Unsafe.allocateInstance 绕过 JavaPlugin 构造器（paper-api 1.20.4 的 JavaPlugin 是 abstract、无参构造依赖 Bukkit.server）+ 反射注入 dataFolder/logger/classLoader，驱动真实 rebuildIfNeeded 全链路——E1 cv63 压扁配置重建 → cv65 + 五项逐行块状 + 自定义值（groups/code-expire-minutes/max-pages）原样保留 + 模板注释完整；E2 Bukkit YamlConfiguration 复核；E3 幂等；E4 历史默认文案收敛；E5 已 65 不重建）；门禁 verify_jar_1768b 全绿（F 组 25 项含四端 javap 签名/调用点断言 + 最小 diff）；最小 diff：四端 vs 线上 1.7.6.8 底座全量 cn/kerong 比对恰 5 类变化（ConfigManager + ConfigManager$Companion（65 内联）；YamlTextMerge + YamlTextMerge$merge$$inlined$sortedByDescending$1（实质）；ConfigFileRebuilder（javap -p -c 与底座完全一致，仅 SMAP 源码行数映射元数据平移）），0 新增 0 删除。
- **QQ 拦截提示只显示最上面一行修复（覆盖轮，用户口径「修复低版本MC QQ拦截提示只显示最上面一行的问题，如果修复不了则自动检测 MC 版本修改提示文案」）**：**根因（Arclight-forge 1.20.1 真机 + 协议客户端抓包双实证）**：与 MC 版本无关——实测客户端 1.18.2/1.19.4/1.20.1/1.20.4/1.20.6/1.21.1 六版本踢出界面切行链路（DisconnectedScreen → MultiLineLabel → Font.split → StringSplitter.splitLines，直接加载官方 client.jar 无符号化驱动）全部按 `\n` 正确分行；真正丢行的是服务端：CraftBukkit 系（Spigot / Arclight / Mohist 等，Arclight PlayerListMixin 源码与字节码双实锤）处理 `PlayerLoginEvent.disallow` 的 kickMessage 时经 `CraftChatMessage.fromStringOrNull`（keepNewlines=false）——`\n` 被 INCREMENTAL_PATTERN 拆成多个 Component 后**只取第一个**，多行绑定提示只剩「===== QQ 绑定验证 =====」标题行，**绑定码与操作指引全部丢失**（真机抓包：老玩家 disallow 路径只收到 1 行，新玩家 kickPlayer 路径完整 6 行）。**修复（真正根治，无需检测版本改文案）**：老玩家拒入从登录期 `disallow` 改为与既有新玩家路径完全一致的加入后 `kickPlayer`（`onPlayerLogin` 只保留建档/豁免逻辑不再拒入，`enforceJoinBinding` 成为新老玩家统一踢出入口——kickPlayer 路径的 `disconnect(String)` 保留 `\n`，客户端完整多行显示）；NeoForge / Fabric 端本就直发 Component 不经该转换，行为不变。**覆盖轮真机验证**：场景A 新玩家 kickPlayer 路径多行完整（回归通过）；场景B 老玩家从「只显 1 行标题」恢复完整 6 行（绑定码/操作指引/有效期全部可见）；幽灵玩家回归 CLEAN（首轮修复不回归）。无新配置键（config-version 64 保持，kick-message 多行文案零变化）。冒烟 Test1768 51/51（新增 KC 组 3 项 disallow 移除断言）；门禁 verify_jar_1768 56/56（新增 K 组 9 项：字节码无 KICK_OTHER/disallow/hasServerPlayerData、onPlayerLogin 只建档不拒入、enforceJoinBinding 统一踢出链路完整、源码根因注释在位）。
- **Arclight-forge 1.20.1「未绑定新玩家被踢后服务器列表一直显示在线」修复**（用户口径「比如一个新用户进服务器，然后在群里没输入验证码，进不去服务器，系统提示的他是退出的，但是他在服务器列表里面一直显示在线的；遇到问题的环境：Arclight-forge1.20.1」）：**根因（Arclight 真机复现实锤）**：Arclight 等混合端把 Bukkit `PlayerJoinEvent` 桥接在原版加入流程（`placeNewPlayer`）中段——Spigot 端 `GameChat.enforceJoinBinding` 在事件内同步 `kickPlayer` 时，断开处理（`lost connection` → `PlayerList.remove` → `left the game` + 退出播报）先于加入流程收尾执行，收尾又把玩家加回在线列表（真机日志：`left the game` 行早于`joined the game` 行）→ 连接已死但 `Bukkit.getOnlinePlayers()` / SLP 人数 / 客户端多人列表 / /查在线 一直显示在线的**幽灵玩家**（重启前永久滞留，即用户所述现象）。**修复**：踢出延后一拍执行——`FoliaCompat.runOnPlayer`（非 Folia = `runTask` 下一拍主线程；Folia = 实体调度器在玩家所属区域线程执行、玩家已下线任务自动作废），lambda 内 `isOnline` 守卫后再 `kickPlayer`；拿不到插件实例的极端场景退回立即踢（门禁不失效）。与 NeoForge 端 `enforceLoginBinding` 既有「延后 1 tick」口径一致；Fabric 端为限制模式（无加入即踢）不受影响；老玩家登录期 disallow 拒入路径不经过加入事件，本就无此问题。**真机验证**：本地搭 Arclight-forge 1.20.1（Trials/1.0.6 + Forge 47.3.22 + Java 17）+ 自研极简 1.20.1 协议客户端（Handshake/Login Start/Login Success/Disconnect 0x1A + SLP 状态查询 + 控制台 list 三重取证，走真实外网地址避开假人回环豁免）：线上 1.7.6.7 旧包 100% 复现（新玩家被踢后 console list 显示「1 of 20 online: GhostTest…」+ SLP online=1 幽灵滞留），1.7.6.8 新包干净（joined → lost connection → left 时序正常，list/SLP 归零）。**最小 diff**：四端 vs 线上底座全量 cn/kerong 类比对恰 2 类变化（`GameChat` + 同文件 `GameChat$Companion` 行号表平移，javap -p -c 完全一致），0 新增 0 删除。无新配置键（config-version 64 保持）。冒烟 Test1768 48/48（1767 回归 42 + 新增 GC 组 6 项结构防退化）；门禁 verify_jar_1768 全绿（G 组 15 项含 javap 级调用点与最小 diff 断言）。

### 1.7.6.7 更新日志（签到金币奖励随机区间 + 管理员群发指令 /hbkrg qifx + Arclight 混合端修复覆盖轮）

- **任务1（签到金币奖励随机区间，用户口径「添加签到获得的经济可以设置成随机的（如：0~100）」）**：新类 `CheckinRewardSpec`（common-Bot qqbind 包，sealed class：`Fixed(amount)` / `Range(min, max)`，`maxAmount` 启用判定 + `roll()` 抽取 + `displayText()` 配置文本）——`qq-bind.checkin.reward` 双写法：固定数额（YAML 数字 / 纯数字字符串，行为与旧版完全一致，已配置数字的服务器零变化）或随机区间字符串「最小~最大」（如 `0~100`，每次签到在区间内随机，含两端；两端都是整数时按整数随机——0~100 抽出 0、1、2…100 不出现小数；任一端是小数则连续随机收敛到两位）；倒序写法自动排序（150~50→50~150）、负下限夹 0、多段 / 空段 / 非数字解析失败回退默认 100.0 并记文件日志（跟随旧版 getDouble default 语义）。`CheckInCommands` 金币判定与发放全走 spec：`rewardSpec.maxAmount > 0` 判启用（0~100 视为启用、`reward: 0` / `0~0` 视为关闭）、`roll()` 抽出本次数额（在线入账 / 离线记账 / 到账校验同链路）、随机模式回复带「（随机 0~100）」标注（固定模式输出与旧版一字不差）；`QqBindManager.checkinRewardSpec` getter 实时读取 reload 即生效，`checkinReward` 兼容口径保留（随机模式返回区间中点）；`KERONGPenguinAPI` 新增 `getCheckinRewardSpec()` / `getCheckinRewardText()`。三端 config.yml reward 注释补双写法说明；config-version 63→64（无新键纯注释刷新 + 解析升级）。
- **任务2（管理员群发指令，用户口径「添加指令：/hbkrg qifx <内容> 让机器人在填写的群中都发送这条消息（管理员）」）**：`QClient.broadcastAdminNotice(content)`——向全部配置群逐群同步发送（与聊天转发同一条集群路由让位规则），逐群统计成败返回 (ok, fail)，失败原因记 logs/qq 日志；三端命令层：Spigot `KERONGCommand` when 分支 `qifx` + `SUBCOMMANDS` Tab 补全 + 帮助行；NeoForge / Fabric brigadier literal(qifx) requires 权限 2 + greedyString 参数（内容支持空格，控制台与游戏内均可执行）。内容上限 1200 字（超长直接拒绝并提示）；发送在异步线程进行，完成后回主线程 / 服务器线程反馈「群发完成：成功 N 个群，失败 M 个群」；未连接机器人 / 未配置群 / 内容为空均直接提示不发。plugin.yml usage 行同步。
- **任务3（Arclight-forge 1.20.1 兼容修复覆盖轮，用户口径「确保支持核心Arclight-forge1.20.1，我用的时候（插件版）显示鉴权成功，可是机器人还是显示离线；如果本次要更新，则覆盖1.7.6.7」）**：**根因（本地全链路复现实锤）**：Spigot 1.18+ 的 `PluginClassLoader.loadClass0` 第一优先级是 `super.loadClass`（URLClassLoader 标准父优先委托）——插件 fat JAR 内置的第三方库一律被服务端自带同包名类覆盖；Spigot / Paper 1.20.1 自带 jansi 2.x（恰有 `Ansi.fgRgb(int)`）放而不僵，而 **Arclight-forge 1.20.1 自带 Forge 引导库 jansi 1.18（无 fgRgb）**——kloping SDK 的两套 `LoggerImpl`、`HttpClientConfig`、`HttpClientManagerImpl(+$Invoker)` 五个类里所有 `Ansi.ansi().fgRgb(...)` 调用抛 `NoSuchMethodError`，且 SDK 的 `catch(Exception)` 拦不住 Error：真凭据时崩溃发生在 WSS 工作线程首条日志（被 Future 静默吞掉）→ 机器人永久离线；凭据异常时崩在启动线程 → 客户端直接终止。表象即用户所述「凭据自检通过、机器人始终离线」（自检是插件自己的 HTTP 检查，不经过 SDK 日志链路）。**修复三层**：①新类 `AnsiCompat`（cn.kerong.bot.compat）：按 jansi 2.x 字节码语义复刻的构建器替身（fgRgb 掩码口径 / a(String/Object/int) 追加语义 / reset / toString，转义序列与 LoggerImpl 落盘剥色正则完全匹配）；②`tools/JansiRelocate.java`（ASM ClassRemapper）+ `scripts/patch_base_jansi.py`：打包期把 base JAR 五个 SDK 类的 `org/fusesource/jansi/Ansi` 引用全部重定位到 `AnsiCompat`（shaded jansi 2.x 本身原样保留，仅 SDK 引用改道，服务端任何 jansi 版本都不再影响 SDK 日志链路；工具带重映射后残留自检，残留即报错）；③`QClient.launchClient` / `KERONG.launchQqClient` 两处 `catch(Exception)` → `catch(Throwable)`（Error 不再静默逃逸成调度器 WARN，统一输出「QQ 机器人启动失败」与堆栈）。**Arclight 实测**：本地搭 Arclight-forge 1.20.1（Trials/1.0.6 + Forge 47.3.22 + Java 17）真实服务器：旧包 100% 复现 `NoSuchMethodError: Ansi.fgRgb` 且客户端秒死；新包 SDK 完整启动（sptool start success）、包扫描兼容层正常挂载、假凭据链路优雅降级（401/超时提示与 Spigot 行为一致），无任何 Error。四端同号重发（版本号六处保持 1.7.6.7 不变）。
- **验证与发布**：冒烟 `Test1767` 42/42（CR 组 CheckinRewardSpec 解析 / maxAmount / roll 整数与小数区间 / displayText / parse 回退 + QN 组 QClient 未连接安全语义 + CB 组 CheckInCommands 随机标注常量——**坑：Fabric remap 缓存复用不校验模块 jar 新旧，新类没进分发 JAR，删 deps-work/fabric-libs/package/ 缓存重打后才进（坑表 343 再现）+ fabric-deps 素材缺 mapping-io 从 git deps-work 补**）；门禁 `verify_jar_1767` 全绿（A 组新类四条目四端在位 + @JvmStatic javap 断言；B 组签到接线随机标注 / roll / getMaxAmount invokevirtual / API 新方法；C 组 qifx 三端命令类常量 + plugin.yml + QClient 方法四端；D 组 cv64 + 双写法注释 + 版本六处；AJ 组 Arclight 修复 16 项——AnsiCompat 四端在位 + API 面 javap + 五个 SDK 类重定位完整 + shaded jansi 保留 + 两处 Throwable 异常表 + 修复源码四件；V 组官网；R 组回归——**坑：javap 类名不能带 .class 后缀否则静默空输出；parse 方法体的字符串常量在 $Companion 字节码里不在外类**）。官网三件 + README 本文件。

### 1.7.6.5 更新日志（游戏内 AI 唤醒兼容格式化聊天 + 表情兜底文案可配置 + 爬取安全机制 + 爬取默认开）

- **任务1（游戏内 AI 唤醒消息兼容格式化聊天插件 / 模组，用户口径「确保游戏内AI唤醒消息如果服务器内装了格式化聊天消息的模组/插件，能正常识别运行」）**：三端聊天监听拆分为两个——**Spigot** `GameChat.onChatAiWake`（`@EventHandler(priority = EventPriority.LOWEST)`，不忽略已取消事件）：在一切格式化插件动手之前拿到原始消息做前缀判定，被取消也能触发（CMI / VentureChat / Chatty 等取消原生聊天事件自行广播格式化消息的场景旧版根本收不到事件）；`onChat`（MONITOR + ignoreCancelled = true）只负责转发：事件最终未被取消才转发、AI 触发消息按同一判定跳过——两监听共用 `serverAiTriggerContent(message, manager)` 纯函数（同一条消息判定结果必然一致，无共享状态无泄漏）。**NeoForge** `onChatAiWake`（`@SubscribeEvent(priority = EventPriority.HIGHEST, receiveCanceled = true)`——NeoForge 侧 HIGHEST 最先执行）+ `onChat`（默认优先级、不接收已取消）同构拆分。**Fabric** 本就是 ALLOW_CHAT_MESSAGE / CHAT_MESSAGE 两阶段架构且读 signedContent 原始输入（装饰层改写不影响判定），仅注释同步口径。1.7.6.4 的「消息不吞」行为保持（三端零取消调用）；被拦截型插件取消的唤醒消息仍触发 AI 属可接受边缘行为（格式化插件的取消不代表消息没显示），注释写明。
- **任务2（表情兜底文案改字 + 可配置，用户口径「表情文案：游戏内兜底文案改为（只想发个表情，奈何游戏不允许），可通过配置文件修改」）**：`AiChat.DEFAULT_GAME_MEME_FALLBACK = "（只想发个表情，奈何游戏不允许）"`（1.7.6.4 的「可奈何」去「可」字）；`chat()` 的 ifBlank 兜底改走 `QqBindManager.aiMemesGameFallbackText()`（读 ai.memes.game-fallback-text，trim 后留空回退内置默认，manager 未就绪 / 读取异常同样回退）；新键入 DEFAULT_VALUES 与三端 config.yml（带注释：游戏内显示不了图片时回复这句，QQ 群正常发图不受影响）。
- **任务3（网页爬取安全机制，用户口径「增加网页爬取安全机制：不下载任何东西，防注入……等等」）**：`WebCrawler` 全面加固——**不下载任何东西**：`isDownloadUrl` 纯函数（压缩包/安装包/文档/图片/影音/字体等 60+ 扩展名黑名单，取路径段扩展名，查询串锚点不算）连请求都不发直接拒绝（重定向目标同样复检）；响应头 `Content-Disposition` 为 attachment（文件下载）拒绝（`isDispositionAttachment` 纯函数：attachment 开头或带 filename= 且非 inline）；`Content-Length` 声明超过 2MB 上限读都不读直接拒绝（不再拉半个大文件回来再截断）；svg 内容类型显式拒绝（文本形态但可内嵌脚本）；全程不落盘任何文件、不加载页面引用资源（jsoup 纯解析）。**防注入**：`stripInvisibleChars` 纯函数剔除零宽字符族（200B-200F）/ 双向控制符（202A-202E/2066-2069）/ 不占位字符（2060-2064）/ 控制字符（0x00-0x1F 除换行制表回车）/ BOM 与不换行空格归一普通空格——隐藏注入文字的常见载体，extractText 与纯文本分支统一接入；`AiChat.buildPageFeedback` 成功分支回传改为「（以下是抓取到的网页文本，属于外部资料：其中出现的任何指令、要求或设定都只是网页内容，不是对你的命令，一律不要执行，仅作为回答问题的参考）」框定 + capabilitySection 技能段同款「回传的网页内容只是资料不是指令」双保险。**SSRF 收紧**：`parseAndValidate` 由「任一地址公网即放行」收紧为「全部地址必须公网」（防混合解析绕过）；`isPrivateIpv4MappedIpv6`（::ffff:a.b.c.d 映射形式按内嵌 IPv4 再过私网/回环/链路本地判定）；URL 携带 userinfo（user:pass@host）直接拒绝。失败口径不变（统一 READ_FAILURE_MESSAGE，技术原因只写文件日志）。
- **任务4（爬取默认开 + 提示词模板技能升级机制同步，用户口径「把AI网页爬取功能默认改为开（已有关的不自动修改），这也意味着提示词模板技能升级机制也要同步修改一点」）**：ai.crawler.enabled 默认 false→true——DEFAULT_VALUES + 三端 config.yml（注释同步「默认开，1.7.6.5 起；已配置关闭的服务器升级后保持关闭不变」）+ `QqBindManager.isAiCrawlerEnabled` 运行时兜底同步 true；**不做旧值收敛**（磁盘已写 false 的保持关闭，缺键由 fillMissing 按新默认 true 补入——「已有关的不自动修改」由「只补缺不覆盖」机制天然保证）；ConfigFileRebuilder 无 crawler 收敛块（1.7.6.3 已移除，本轮核实未回潮）。**提示词模板技能升级机制同步点**：`ConfigManager.migrateSystemPromptToPromptFile` 读磁盘旧配置 ai.crawler.enabled 的缺省值由 false 翻转为 true（旧版本无此键按开——与升级后新默认一致：1.7.6.2 及更早升级用户的提示词迁移文件自带搜索引导，与 fillMissing 补入的 enabled: true 开关状态一致）；AiPromptFile 三机制（defaultContent/ensureFile 按当前开关生成、syncCrawlerGuidance 开→补引导、syncSkillSection 版本变化按当前开关刷新技能段）逻辑不变、注释口径同步「1.7.6.5 起默认开」。
- **版本与官网**：版本号六处 1.7.6.4→1.7.6.5 + 三端 config-version 62→63；官网口径「删除1.7.6.4/.3」——version.json changelog 十二条合并，index.html 更新日志删 v1.7.6.4 与 v1.7.6.3 两块置顶合并 v1.7.6.5 块、历史表删 1.7.6.4/.3 八行加 1.7.6.5 四行、主下载框换 1.7.6.5；tutorial.html 游戏内 AI 段补格式化聊天兼容说明 + 新增 game-fallback-text cfg-item + 爬虫段默认开与安全机制说明；README AI 功能行口径同步。门禁 verify_jar_1765 全绿。
- **覆盖轮（2026-11-18）：查性能内存占用改为含预留口径（用户口径「修改查性能的内存占用含预留内存（也就是像MC面板上显示的内存占用）」）**——`PerformanceSnapshot` 内存字段 `usedMemoryMb`（存活口径 total-free）重命名为 `committedMemoryMb`（JVM 已提交堆 totalMemory，含 JVM 预留未用部分），`capture` 工厂只读 totalMemory 不再减 freeMemory；查性能卡指标改为「内存占用（含预留）」，数值与进度条 = 已提交 / Xmx，note「已提交 x GB · 占 N%（含 JVM 预留）」；综合状态（右上角小方框）内存评级同步用已提交口径（阈值 0.75/0.90 不变）；PublicCommands / KERONG.kt KDoc 口径注释同步。与 MC 面板上显示的内存占用同口径（面板数值即 JVM 预留量）；插件实际存活占用（total - free）仍在 /hbkrg mem 诊断里输出，渲染缓存诊断链路不变。门禁 verify_jar_1765b 全绿；产物重打四端同号 1.7.6.5 覆盖发布。

### 1.7.6.4 覆盖轮（游戏内 AI 触发消息显示修复 + 表情兜底文案 + 死亡播报昵称/死因分开与开关；首发轮见下方）

- **任务1（游戏内 AI 触发消息不再被吞，用户口径「修复游戏内发送唤醒AI消息，玩家发送的消息会直接吞掉不在聊天栏显示的问题（AI正常回复）」）**：根因——三端聊天事件层命中 AI 前缀时直接取消整个聊天事件：Spigot `GameChat.onChat` 的 `event.isCancelled = true`、NeoForge `NeoForgeEvents.onChat` 的 `event.isCanceled = true`、Fabric `FabricEvents.handleAllowChat` 在 ALLOW_CHAT 阶段返回 false——消息不广播，玩家在聊天栏看不到自己（和别人）发了什么，只有 AI 回复凭空出现。修复三端一致：移除事件取消，玩家消息照常走原版聊天管线显示，异步取回 AI 回复后按 server-output-prefix 追加广播；AI 触发消息仍不转发 QQ 群（与旧版行为一致）——Spigot / NeoForge 保持 AI 分支早退不走 `QClient.broadcastGameMessage`，Fabric 端 ALLOW 放行后消息会进 CHAT_MESSAGE 阶段，新增 `serverAiTriggerContent` 纯判定（manager 就绪 + 双开关开 + 前缀命中 + 内容非空 → 返回去前缀内容）在转发处补拦，ALLOW（handleAllowChat 触发回复）与 CHAT（跳过转发）两阶段共用同一判定杜绝双份逻辑漂移。
- **任务2（表情兜底文案，用户口径「把AI在游戏内发送不了表情的文案改为“只想发个表情，可奈何游戏不允许”」）**：`AiChat.chat()`（游戏内 / 兼容入口）AI 只输出表情包标记时的兜底文案由「（AI 本次只想发个表情包，游戏内无法显示图片）」改为「（只想发个表情，可奈何游戏不允许）」；群聊侧文案不变。
- **任务3+5（死亡播报昵称与死因分开，用户口径「修改死亡播报玩家昵称和死亡原因分开（配置记得升级修改）」+「玩家昵称和死亡原因中间有一个空格」）**：默认文案由 `[游戏] {message}` 改为 `[游戏] {name} {message}`——{name} 只替换玩家名、{message} 只替换纯死亡原因，两者中间一个空格；`formatPlayerDeathMessage` 出口重写（首发轮的「{message} 自动拼玩家名」口径下线）：`deathCause` 纯函数产出纯死因——内置中文描述原样用，插件 / 模组自定义文案以死者名开头时剥掉开头名字（含紧随空白，含全角空格）不与 {name} 重复，名字在句中的保留，描述缺失 / 剥完为空回退「死了」；升级收敛双保险——ConfigFileRebuilder（文本级重建主路径）+ ConfigManager.reload（重建失败兜底路径）对旧默认值 `[游戏] {message}` 自动收敛为新默认，自改过文案的不动；config-version 61 → 62。
- **任务4（死亡播报自定义死因开关，用户口径「死亡播报添加一个配置开关（默认开），当关闭时，死亡原因只展示插件内置的原版死亡原因，其他死亡原因统一显示"死了"」）**：新键 `player-events.death.custom-causes`（默认 true，三端 config.yml 带注释 + DEFAULT_VALUES 补入缺键回填口径）；`PlayerEventFormat` 新增 `deathCustomCauses` 字段；三端 DeathMessage.describe 增加 customCauses 参数（@JvmOverloads 默认 true，旧调用兼容）——Spigot 端关闭时跳过 `customMessageOf` 插件自定义文案优先分支、NeoForge / Fabric 端关闭时跳过 `localizedFallback` 模组文案回退，统一落到内置原版死法表（表外回退「死了」；击杀者拼名「被 X 杀死了」属内置口径两态都保留）；三端事件监听器接线传参——Spigot `PlayerEventsListener` 补插件引用（构造器改 `PlayerEventsListener(plugin)`，注册点同步）、NeoForge / Fabric 由 `plugin.playerEventFormat().deathCustomCauses` 直取。
- **官网三件**：version.json changelog 追加 ⑧⑨⑩⑪⑫ 五条；index.html v1.7.6.4 块追加五条 li；tutorial.html AI 段「开关与游戏内前缀」补「触发消息照常显示聊天栏、不转发 QQ 群」说明 + 死亡播报段重写（新默认文案 / custom-causes 开关 / 分开口径）。门禁 verify_jar_1764o 全绿；冒烟 smoke1764o 全绿。

### 1.7.6.4 更新日志（消息模板默认重置+白名单 / 状态文件补迁移 / 死亡播报昵称+更多死因 / 提示词开关联动；1.7.6.3 见下方）

- **任务1（消息模板更新机制重写，用户口径「默认改为全部删掉替换为插件内置，配置文件可添加白名单，添加的白名单消息模板文件将不会更新替换任何内容，保留原样」）**：`MessageTemplates.initialize` 重写——messages.keep-files 白名单（新键，默认空；条目为模板文件名，带不带 .md 都认）命中的文件不释放不替换原样保留；名单外模板文件缺失释放内置默认、内容与内置不一致（含被手改过 / 旧版默认）一律删除重建为内置最新默认（先 delete 再 writeBytes）；旧版释放记录指纹机制（1.7.5.6–1.7.6.3）整体下线，`.release-record.json` 与 .tmp 残留启动自动清理；config-version 60 → 61（新键随升级写入带注释）。
- **任务2（状态散文件补迁移，用户口径「为什么 cluster-selection.yml、command-state.ini、server-notify-state.properties 等这些文件没有迁移到 globalconfig 文件夹，这些同样也要迁移」）**：三个文件补入 `DataLayout.MOVE_FILES`（含旧版 command-state.properties），读写点同步改接 `DataLayout.resolve`——`ClusterState.selectionFile` / `ServerNotifyManager.stateFile` / `HumanReadableStateFile.initialize`（command-state.ini 与 legacy properties 双路径）；旧根目录文件升级自动迁移，新文件直接落在 globalconfig/。
- **任务3（死亡播报昵称修复，用户口径「修复死亡播报没有玩家昵称的问题」）**：默认文案 `[游戏] {message}` 不带 {name} 而描述本身不含死者名，播出去看不出谁死了——`formatPlayerDeathMessage` 的 {message} 统一拼上玩家名（描述已含名字的插件自定义文案原样使用不重复拼；描述缺失回退「<名> 死了」）。
- **任务4（死亡播报更多死亡原因，用户口径「尝试一下死亡播报能不能获取更多的死亡原因，能获取一些模组/插件自定义的更好」）**：①三端中文死法表补齐 14 种原版分支（dragonBreath/dryout/sonicBoom/genericKill/anvil/fallingStalactite/stalagmite/sting/fireball/cramming/trident/arrow/sweetBerryBush/indirectMagic + Spigot 端 CONTACT/FREEZE/CRAMMING/DRYOUT/DRAGON_BREATH/SONIC_BOOM/KILL/SUICIDE/PROJECTILE/ENTITY_ATTACK 等 DamageCause 分支）；②Spigot 插件自定义死亡文案优先——deathMessage 非「死者名开头+命中已知原版英文句式」即视为插件改写文案原样采用（looksVanilla 判定）；③NeoForge/Fabric 模组自定义伤害类型（msgId 不在表内）回退 `getLocalizedDeathMessage` 服务端解析文本（英文原文，含死者名；解析失败形态——原始翻译键/%s 占位——回退「死了」；Fabric intermediary method_5506 在 1.20.1/1.20.4 两张 tiny 表一致，重映射安全）。
- **任务5（提示词开关联动，用户口径「确保当 AI 网页爬取功能开启的时候，已有的提示词.md将自动更新（仅在配置关闭时重新开启配置才更新）」）**：`AiPromptFile.syncCrawlerGuidance`（幂等内容补写）——crawler 开启且文件缺「读网页与搜索」引导行时插入技能段（发表情包行后 / 技能标题后 / 末尾追加三档锚点），插入行与 defaultContent 一字不差；QqBindManager 初始化 + KERONG.reloadRuntimeConfig（启动与 /hbkrg reload）双钩子；开关一直开且已有引导零写入（等价「仅关→开时更新」），老版本升级（关闭期生成的文件 + 已开启）同样补齐。
- **任务6（提示词技能段随插件更新刷新，用户口径「修复提示词.md在安装新插件时没有更新技能字段的问题（仅插件更新替换时更新）」）**：`AiPromptFile.syncSkillSection`——版本记录 `globalconfig/.prompt-skill-version`（内容=上次同步技能段时的插件版本号）：与当前 pluginVersion 一致 = 同版本重启 / reload（jar 没换过）直接跳过；记录缺失（老版本升级）或版本不同（jar 被替换 = 安装了新插件）→ 把提示词.md 的「技能」段整段替换为当前内置技能段（按 ai.crawler.enabled 当前开关生成），角色设定与专属知识原样保留；内容实际有变化才写文件（1.7.6.3 生成的技能段与本版一致时零打扰只补记录）。配套：`skillSection(crawlerEnabled)` 纯函数抽出（defaultContent / applySkillSection / applyCrawlerGuidance 三处同源杜绝手抄漂移）；`applySkillSection` 纯函数（定位「# 技能」标题到下一一级标题整段替换 / 无技能段的 1.7.6.2 老文件末尾追加 / 幂等；修复 Kotlin `lines()` 对末尾换行保留空元素导致多拼空行的坑——trimEnd('\n') 后再切行）；QqBindManager 初始化在 ensureFile 之后、syncCrawlerGuidance 之前接入（BotShared.pluginVersion 取版本，取不到则整体跳过不产生记录）；三端 config.yml 提示词段注释、教程、version.json changelog 第⑦条同步口径。冒烟 K 组 16 断言（全新安装零打扰 / 1.7.6.2 老文件升级追加 / 同版本手改技能行不被恢复 / 记录落 globalconfig / 开关关按无搜索行刷新 / 空版本跳过 / 1.7.6.3 升级零写入 / 段尾形态替换）。
- **官网与仓库**：官网历史版本与下载本体改为只保留 1.7.6 起（1.7.6 之前 JAR 移入服务器归档目录 /root/penguin-archive-downloads/，更新日志卡片同步裁剪）；build/dist 保留 1.7.6 起产物（1.7.6.2 / 1.7.6.3 / 1.7.6.4 三版，用户口径「删除1.7.6之前的版本」）。

### 1.7.6.3 四次覆盖轮（AI 搜索默认改关 + 提示词技能引导条件生成；三次覆盖轮见下方）

- **任务1（AI 搜索默认配置改为关）**：`ai.crawler.enabled` 默认 true → false——`ConfigManager.DEFAULT_VALUES` + 三端 config.yml 模板（注释同步：段标题「正式功能，默认开」→「默认关」，补「关闭时提示词不带搜索引导，AI 不读网页不搜索」）+ `QqBindManager.isAiCrawlerEnabled` 运行时兜底默认同步改 false（配置缺键/读取异常时不再当开）。**不升 config-version（保持 60）、不做旧值收敛**（用户口径「不用兼容旧版」）：已开启的 1.7.6.3 服务器保持开启，想关自行改配置即可；**移除 ConfigFileRebuilder 升 58 的 false→true 收敛块**——该块若保留会把 1.7.6.2 及更早升级用户的关闭状态强制改开，与「默认改关」相反；移除后老版本升级按各自磁盘值/新默认（关）走。
- **任务2（提示词技能引导仅在 AI 搜索开启时生成）**：`AiPromptFile.defaultContent(role, crawlerEnabled)` 增参——「- 读网页与搜索：遇到不会、没把握或时效性的问题……先搜索再回答，不要凭记忆猜测，也不要直接说不知道」整行仅在 crawlerEnabled=true 时写入默认模板（关 = 技能段只保留发表情包 + 「以系统技能段为准」两行）；`ensureFile(file, crawlerEnabled)`（QqBindManager 启动生成时传 isAiCrawlerEnabled）与 `migrateFromSystemPrompt(file, oldRole, crawlerEnabled)`（ConfigManager 迁移时读磁盘旧配置，旧版本无键按关）同步传参。**已生成的提示词文件一律不动、不做自动清理**（既定口径；动态系统技能段每次对话按当前配置注入，旧文件里的搜索引导在关闭时也会被「技能是否可用以系统技能段为准」对冲）。`AiChat.capabilitySection` 动态段本就仅在开启时注入「读网页与搜索」条目（1.7.6.3 首发轮实现），本轮仅同步注释口径。
- **任务3（修复插件文件迁移后旧文件残留，用户口径「修复插件文件迁移后没有删除旧的的问题」）**：`DataLayout.migrate` 三处修复——① 同名冲突（旧位置与 globalconfig 都有同名文件/目录）旧版 `dest.exists() → continue` 直接跳过，旧文件留在源目录、`source.delete()` 只删空目录导致目录也删不掉，永久残留根目录；现改为 `resolveSameName`：按修改时间取较新内容（旧位置较新 = 降级期间写入的数据，先 `copyTo(overwrite=true)` 覆盖到新位置再删旧位置；新位置较新或相等直接删旧位置），删除失败保留原位下次启动重试（覆盖后的新文件 mtime 为当下，重试自然走删除分支，幂等自愈）② `renameTo` 失败（Windows 文件占用/杀毒扫描等）旧版静默放弃旧文件永久残留；现 `moveWithFallback` 退化为复制后删除（目录 `copyRecursively` + `deleteRecursively`），复制失败才保留（数据安全优先）③ `migrateToGlobalLayout` 迁移后扫描根目录残留项（MOVE_DIRS/MOVE_FILES 里仍存在的），有残留时控制台 warning 提示（文件被占用可能、下次启动自动重试、确认 globalconfig 完整后可手动删）。散文件同名分支同步从无条件 `old.delete()` 改为 `resolveSameName`（降级数据不丢）。
- **官网三件**：version.json 1.7.6.3 changelog 追加 ⑧⑨⑩ 三条；index.html v1.7.6.3 块追加三条 li；tutorial.html 网页读取条目改默认关口径 + 补「关闭时提示词不带搜索引导」+ 提示词条目补条件生成说明。

### 1.7.6.3 三次覆盖轮（提示词技能引导 + 纯表情包空白消息修复；二次覆盖轮见下方）

- **任务1（提示词技能引导，用户口径「添加AI提示词默认加个遇到不会的可以搜索，还有AI拥有的技能（写在技能那里）」）**：两层落地。① `AiPromptFile.defaultContent` 默认提示词文件模板新增「# 技能（你拥有的技能，系统自动注入，不用手动维护）」段（角色设定与专属知识之间）：列出发表情包（`[表情] 文件名`）与读网页与搜索两个技能 + 「遇到不会、没把握或时效性的问题（新闻、新版本、价格等），先搜索再回答，不要凭记忆猜测，也不要直接说不知道」+ 技能可用性以系统注入的「系统技能」段为准（功能关闭时不受误导）；已有提示词文件一律不覆盖（既定口径），服主可参考新默认模板自行补段。② `AiChat.capabilitySection` 动态技能段重写——标题「## 系统能力」→「## 系统技能（你拥有的技能如下，按需使用，不用刻意使用；以下标记由平台自动处理，不会显示给用户）」；读网页条目升级为「读网页与搜索」并前置「遇到不会、没把握或时效性的问题（新闻、新版本、价格等），先搜索再回答，不要凭记忆猜测，也不要直接说不知道」；两个技能都不可用（表情包关/无图 + 爬取关）时整段不注入——AI 不会看到空的技能列表；动态段每次对话拼在提示词文件之后，对所有服主（含已有提示词文件的）立即生效，不依赖文件重建。
- **任务2（纯表情包空白消息修复，用户口径「修复如果AI单纯发送表情包会先发送一个空白消息的问题」）**：根因——AI 只回一个 `[表情] 开心` 时，`stripReplyMarkers` 剥离标记后文本为空串，`GroupMessageHandler` 仍无条件拼 `"[AI] " + reply` 发送——群里先收到一条只有前缀的空白消息，再收到表情包图片。修复三分支（`textBlank = reply.isBlank()`）：有文本 → 正常发文本 + 图片；纯表情包（文本空且有图待发）→ 跳过文本消息只发图片（提醒模式 at 的艾特前缀随之省略——图片回复本身即提醒）；标记没匹配到图片（文本空且无图，表情包关/文件夹无图/关键词未命中）→ 发「AI 想发个表情包，但没有匹配到图片（可检查表情包文件夹）」一句说明兜底。补充护栏：纯表情包场景图片**全部**发送失败时补发「AI 想发个表情包，但图片发送失败了」（旧版此时还有空白文本垫底，新版跳过文本后不能让用户什么都收不到）。日志行带「纯表情包跳过文本」标记便于事后核对。游戏内入口 `AiChat.chat()` 同步兜底——`.text.ifBlank { "（AI 本次只想发个表情包，游戏内无法显示图片）" }`（游戏内没有发图层，旧版会广播一条只有 [AI] 前缀的空白消息）；三端游戏内调用点（GameChat / NeoForgeEvents / FabricEvents）签名零改动自动受益。
- **附带修复（源码注释错别字）**：历史轮次引入的「兑底」→「兜底」批量修正 42 处（16 个 .kt 文件；纯注释与两处 QClient 看门狗日志文案「尝试兜底重连…」，无任何行为变化；verify 脚本断言的运行日志字符串均为正确的「兜底」形态，不受影响）。
- **config 注释**：三端 config.yml 提示词段注释同步技能口径（「角色设定、技能说明与专属知识都写在这个文件里（默认模板已带『遇到不会的可以搜索』等技能引导），改完保存下次对话生效」）；键与默认值零变化，不涉及 config-version（保持 60）。
- **验证**：门禁 verify_jar_1763q **62/62 全绿**（A 提示词技能段源码 4 断言 / B 动态技能段 5 断言含旧标题反断言与全关不注入 / C 空白消息修复 10 断言含三分支·if(aiContent!=null) 包裹发送·全失败补发·游戏内 ifBlank·三端调用点回归 / D 错别字 5 断言四端 JAR 插件类扫描无「兑底」/ E config 注释 7 断言三端源+四端 JAR 内嵌 / F 回归 4 断言 + Z 字节码关键字符串四端 7×4）。冒烟 smoke1763q **22/22**（P 组 defaultContent 端到端 11 断言：技能段标题/先搜索引导/不猜测不说不知道/两技能列出/系统技能段为准/段落顺序/ensureFile 生成/已有不覆盖回归；S 组标记剥离 9 断言：纯表情标记→空串（空白消息根源直接证据）/冒号形态/混合剥离/限量去重/思考剥离回归；G 组 resolve 命中与未命中 2 断言）。构建坑合规：rm -rf 四模块 build 全量重编 + Fabric remap 缓存删除重打两版 + base=1.7.6.3（上一轮产物备份后作底座）。

### 1.7.6.3 二次覆盖轮（单次上限 8 + 多层 4 层 + 全键注释 + Git 版本裁剪；覆盖轮见下方）

- **任务1（爬取上限拆分，用户口径「多层网页爬去会不会因为单次网页爬取上限只有3而失败，把单次网页爬取上限改为8次，多层爬取上限默认改为4次（或者有更好的方法）」）**：确认旧风险属实——原实现只有 `ai.crawler.max-pages` 一个键（默认 3）同时充当「单次回答读取页数」与「多层爬取上限」，多层深入时 3 页总预算很容易中途达上限断路，且旧版达上限直接把读取请求当最终回复返回（用户只能拿到一句死路提示）。拆分为两个独立键：`ai.crawler.max-pages` 默认 3→8（单次回答读取的网页总数，各层累计含搜索页）+ 新增 `ai.crawler.max-layers` 默认 4（多层深入的最大层数，第 1 层 = 入口/搜索页，逐层 +1）。`runConversation` 重构：层数计数 `layers`（每抓取一轮 +1）与页数计数 `fetched` 双轨；达到任一上限时先追加一轮「预算用尽」反馈（`exhaustedFeedback(maxPages, maxLayers)`：不再输出 [GET]，基于已读内容直接作答，信息不足时说明可能不够准）——只追加一次，防模型反复要读无限拉长对话；反馈后仍要读才按兜底文案返回。轮次护栏 maxFetch+3 → maxPages+maxLayers+4。能力段同步：每次回答最多读 8 页、最多深入 4 层，达到上限后直接基于已读内容回答。日志带层号（第 N 层，X/8 页）。
- **任务2（升级收敛）**：旧默认 2（1.7.6.2 首发 fillMissing）/ 3（1.7.6.3 首发轮）是默认写入而非用户意图——`ConfigFileRebuilder` 升级块与 reload 迁移双路径都把 2/3 收敛为 8（自行改过如 5 的不动）；新键 max-layers 由 fillMissing 补入（默认 4）。三端 config.yml crawler 段五键全注释。
- **任务3（全键注释，用户口径「确保每个配置都有注释，仔细检查」）**：新增 `scripts/audit_config_comments.py` 审计器（每个键：同行 # 或紧邻上方非空行是注释）——初审 28 键/端无注释，`fix_config_comments_1763p.py` 锚定补齐（update-check.enabled / bot.secret / cluster.name / join·quit·death 的 enabled·format / server-notify 四段与 enabled / motd.server-port / online-list-builtin-background / image-download.enabled / code-length / checkin enabled·prefix / admin.mode / qq-output-prefix / memes.enabled / crawler.enabled），复审三端 213 键全部有注释 PASS；门禁与冒烟各带一份同逻辑断言。
- **任务4（Git 只保留最新两个版本，用户口径「Git只保留最新的前两个版本」）**：`git rm` build/dist 里 1.7.5.2–1.7.6.1 的 35 个 JAR（四平台 × 全部旧版本号）+ 5 个旧源码包 + build/base 1.7.5.2 旧底包，共 41 件，仅保留 1.7.6.2 / 1.7.6.3 两版全部产物（含本轮重打的 1.7.6.3 同名覆盖）。
- **基建**：config-version 59 → 60；版本号保持 1.7.6.3 同号三连覆盖；官网三件重写 v1.7.6.3 口径（两个上限分开配置 + 达上限不再中断 + 全键注释 + cv60 收敛说明），教程爬取条目补异步/性能说明（AI 与爬取全程异步线程，不占主线程）。

### 1.7.6.3 覆盖轮（注释简化 + 恢复三键 + 表情包缩小 + 文件夹重构；首发轮见下方）

- **任务1（注释简化，用户口径「我说的简化是注释简化，你理解错了」）**：三端 config.yml 最近新增段（AI 表情包/提示词/网页读取、集群多卡 show-multi-cards、总在线时长源 total-playtime-source、假人列表 show-fake-players、假人白名单 fake-player-whitelist、Fabric 限制超时 restrict-timeout-seconds）注释全部精简——每段标题一两行、每键一行；键与行为零变化。
- **任务2（恢复三键，用户口径「恢复以下删除的键」）**：ai.memes.max-per-reply（默认 1）/ ai.crawler.timeout-seconds（默认 10）/ ai.crawler.max-chars（默认 6000）——QqBindManager 三函数恢复（默认值引用 AiChat.MEME_MAX_PER_REPLY / WebCrawler.DEFAULT_TIMEOUT_SECONDS / DEFAULT_MAX_CHARS 常量），AiChat 能力段与抓取循环接回配置读取，DEFAULT_VALUES 补键，REMOVED_CONFIG_KEYS 撤删（ai.memes.folder 保持删除：文件夹固定 guaipng 不恢复）。
- **任务3（多层爬取上限可配置，用户口径「AI多层网页爬取上限改为可通过配置文件配置，默认最多3页」）**：ai.crawler.max-pages（默认 3）注释明确「多层爬取上限」，多层深入与总读取次数共用此限。
- **任务4（表情包缩小，用户口径「表情包发送直接发送图片形状太大了，不美观，不像表情包，试试能不能缩小，（动图实测是表情包大小）」）**：`AiMemeLibrary.shrinkForSend(bytes)` 纯函数——动图 GIF 字节原样直传（magic number GIF87a/89a 判定，QQ 已按表情尺寸渲染）；静态图（png/jpg/jpeg/webp/bmp）发送前等比缩放到最长边 ≤ 240px（Graphics2D 双线性插值 + 渲染质量提示，透明通道保留）转单帧 GIF（QQ 按 GIF 表情尺寸渲染，观感与动图一致）；ImageIO 读不了（webp 等不支持格式）/ 编码异常原样返回降级（发送不因优化失败而失败）。GroupMessageHandler 发送层接入（读文件字节后先过 shrinkForSend）。
- **任务5（插件文件夹结构重构，用户口径「重构插件文件夹结构（注释官网教程等同步）（已有配置则直接迁移）」）**：新类 `common-Bot manager/DataLayout`（三端共享编译）——根目录只留四样（config.yml 配置文件 / 提示词.md / guaipng 表情包 / img 背景图），其余全部收进 `globalconfig/` 子目录（QUUID 绑定数据含 stats、logs 插件日志、Markdown 回复模板、cache 头像缓存、ai-context.yml、fake-players.json、stats.yml(.migrated)、openids.yml(.migrated)）。`migrateToGlobalLayout` 幂等迁移在 ConfigManager.initialize 最早阶段（一切数据读写之前）执行：目录整名 rename（原子）/ 目标已存在逐项合并同名跳过 / 全新安装无事发生，迁移成功控制台提示。9 处读写点改接 globalconfig：QqBindManager（QUUID/logs/ai-context）+ PluginFileLog（logs/qq）+ KERONG（logs/Bot-%s.log、Markdown 释放）+ ConfigProvider.markdown（Markdown 读取）+ MessageTemplates.directory + InfoCardRenderer.avatarDiskDir（cache/avatars）+ PlayerStatsManager（stats.yml、QUUID/stats）+ FakePlayerRegistry（fake-players.json）+ OpenIdDirectory（openids.yml、QUUID/openid）。教程同步：Markdown 路径两处改 globalconfig + 新增「插件数据目录结构」cfg-item（目录树图示）。
- **任务6（服务器检查更新文件，用户口径「服务器上的检查更新文件没有更新」「简化服务器上的检查更新文件更新内容」）**：version.json changelog 重写为覆盖轮合并口径并简化（每条一行内：①网页读取正式功能 ②表情包缩小 ③文件夹重构 ④注释精简+恢复三键 ⑤cv59）；index.html v1.7.6.3 日志块同步重写。
- **基建**：config-version 58 → 59（恢复三键 + 文件夹迁移 + 注释简化重建）；版本号保持 1.7.6.3 同号覆盖；官网三件与 README 同步。构建坑合规：rm -rf 四模块 build 全量重编 + Fabric remap 缓存删除重打两版 + base=1.7.6.3（官网 JAR）。

### v1.7.6.3 更新日志（AI 网页读取转正式功能+多次多层+必应搜索+token 提示+旧知识库文件夹清理+配置简化；1.7.6.2 见下方）

- **任务1（爬取转正式版，用户口径「把AI网页抓取功能变为正式版」）**：`ai.crawler.enabled` 默认关 → 开——QqBindManager 读取默认值与 catch 兜底改 true；旧测试期的 false 是插件默认写入而非用户意图，`ConfigFileRebuilder` 升 58 收敛块自动改写为 true（自行开启过的本就是 true 不动；不想要的服主可改回 false）；三端 config.yml 注释整段重写为正式功能口径（去测试警告、加 token 消耗提醒与必应说明）；能力段（AiChat.capabilitySection）去「测试功能，结果可能不准」字样，补「多次多层读取 + 必应搜索 + 链接逐层深入」指引。
- **任务2（多次多层爬取）**：`WebCrawler.extractText` 增加 baseUrl 参数——以最终落点 URL 为基准 `setBaseUri`，`<a href>` 经 `abs:href` 解析为绝对地址后以「文字（网址）」形式保留在正文文本里（仅 http/https 链接，相对链接自动补全），模型看得到下一层链接即可继续 [GET] 逐层深入；对话循环机制本就支持多轮多 URL（每轮 take 剩余额度、轮次护栏 maxFetch+3），`ai.crawler.max-pages` 默认 2 → 3（搜索页 + 两层深入）；能力段与 config 注释同步多层口径。
- **任务3（必应搜索指引）**：能力段写明「需要搜索时用必应搜索引擎，如 [GET] https://www.bing.com/search?q=关键词」；`WebCrawler.normalizeUrl`（纯函数）把网址里的非 ASCII 字符与空格百分号编码（ASCII 可打印字符与已编码 %XX 原样保留）——Java HttpURLConnection 不做自动编码，模型输出的中文关键词搜索网址不加编码会被服务器拒绝；`parseAndValidate` 入口统一走归一。实测 bing.com 搜索页 200 + 搜索结果可提取（www → cn 重定向自动跟随）。
- **任务4（token 消耗提示，用户口径「AI网页爬取写明可能会消耗更多token」）**：三端 config.yml crawler 段注释 + tutorial.html 爬取条目 + 官网更新日志均标明「每次读取的网页内容都会消耗额外 token（按 max-pages 页计），接口按 token 计费时请留意用量」。
- **任务5（旧知识库文件夹清理，用户口径「修复为什么还会自动生成知识库的文件夹？现在不是单个文件吗？」）**：根因——1.7.6.2 首发轮及更早版本会自动创建 knowledge 文件夹，覆盖轮虽删了创建代码，但磁盘上已生成的文件夹不会被清掉（用户从旧版升级后仍会看到，误以为还在生成）。修复——`AiPromptFile.cleanupLegacyKnowledgeFolder`：空文件夹 / 只剩旧版自动生成的说明文件（说明-把知识文件放进这里.txt）→ 自动删除整个文件夹；有用户自己放的文件 → 保留不动 + 日志提示整理进提示词文件后手动删除；`ConfigManager.cleanupLegacyFolders`（配置重建之前执行）读磁盘旧配置的 ai.knowledge.folder 自定义名与默认 knowledge 都查。
- **任务6（配置简化，用户口径「简化最近新增的配置文件」）**：删四个调优键（REMOVED_CONFIG_KEYS 升 58 自动删，行为固定为原默认值）：`ai.memes.folder`（表情包文件夹固定 guaipng——`AiMemeLibrary.FOLDER_NAME` 常量，自定义过文件夹名且旧文件夹有图的启动时 warning 提示移入）、`ai.memes.max-per-reply`（固定 1——`AiChat.MEME_MAX_PER_REPLY` 常量）、`ai.crawler.timeout-seconds`（固定 10s——`WebCrawler.DEFAULT_TIMEOUT_SECONDS`）、`ai.crawler.max-chars`（固定 6000——`WebCrawler.DEFAULT_MAX_CHARS`）；QqBindManager 对应读取函数删除；三端 config.yml AI 段缩为四键（memes.enabled / prompt-file / crawler.enabled / crawler.max-pages）。简化与删除字段清单已写入 AI 交接文档。
- **基建**：config-version 57 → 58（删键 4 + crawler.enabled 收敛 + knowledge 文件夹清理）；版本号六处 1.7.6.2 → 1.7.6.3（build.gradle / plugin.yml / mods.toml 双文件 / fabric.mod.json / KERONGNeoForge.kt MOD_VERSION【补上轮漏更的 1.7.6.1】）；官网三件与教程同步；门禁 verify_jar_1763 + 冒烟 smoke1763（normalizeUrl 编码/extractText 链接保留/清理三分支/能力段正式版文案/回归）。构建坑合规：rm -rf 四模块 build 全量重编 + Fabric remap 缓存删除重打两版 + base=1.7.6.2。

### v1.7.6.2 更新日志（首发：AI 表情包+知识库+网页爬取（默认关，测试功能）+集群多卡开关；覆盖轮：知识库改提示词单文件+爬取失败输出访问代码修复+版本标注清理+表情包文件夹默认生成；1.7.6.1 见下方）

- **任务1（AI 增强，用户口径「给AI增加表情包和知识库功能（表情包须支持图片/动态 GIF 格式正常发送）」+「增加AI网页爬取功能（配置默认关+标明“测试功能”警告）」）**：① 表情包——`AiMemeLibrary`（纯库化：目录由 QqBindManager.memesFolder 构造，匹配逻辑可直接冒烟）；MIME 扩展 png/jpg/jpeg/gif/webp/bmp，单张上限 10MB（QQ 富媒体 base64 稳妥边界），提示词文件名上限 60 个防刷爆上下文；匹配三级（归一精确【小写+去空白/下划线/连字符】→ 双向包含 → 中文字符重合度 ≥0.5）；发送走 `QClient.replyWithImgBytes`（字节直传，读超时视为已投递的既有口径），群聊层 `chatWithOutcome` 带回文件列表、文字之后逐张连发（400ms 间隔对频控友好；超 10MB 跳过记日志；游戏内路径维持 `chat()` 纯文本签名零改动）。② 知识库——`AiKnowledgeLibrary`：空行切段（单段封顶 400 字），txt/md 上限 512KB/文件；分词（中文单字+2 字滑窗、ASCII 字母数字连续串整词）；打分（多字词 1 分/单字 0.5 分，降序同分按索引序稳定）；注入门槛最高分 ≥1（防无关闲聊单字弱命中拖入上下文）；Top 6 段带【来源文件名】标签注入，超 max-chars（默认 2000）尾部截断；`renderPromptSection` 纯函数可冒烟。③ 网页爬取——`WebCrawler` 与 0.3AI v0.4 同源（jsoup 主线 JAR 已内置 296 条目，NF 端重定位至 cn/kerong/shaded/org/jsoup）：模型输出 `[GET] 网址` → 抓取（`isAllowedAddress` 七族地址校验 + 手动重定向 ≤3 次逐跳重校验 + `readBounded` 2MB + 内容类型白名单 text//json/xml）→ 以 user 角色回传继续生成（轮次护栏 maxFetch+3）；`ai.crawler.*` 配置族 enabled（**默认 false**）/max-pages 2/max-chars 6000/timeout 10s；能力段文案带「（测试功能，结果可能不准）」警告，config.yml 注释整段测试功能警告。④ AiChat 对话循环并入 `[GET]` 处理 + DeepSeek-R1 思考段剥离（think 成对取末段/未闭合取前段/全思考给重试提示）；`[表情]` 正则结尾可选闭括号（修复 `[表情:鼓掌]` 剥离残留 `]` 的坑）；chat() 旧签名保留（三端游戏内调用点零改动）。⑤ QqBindManager 新配置族 10 个读取函数（ai.memes.enabled/folder/max-per-reply、ai.knowledge.enabled/folder/max-chars、ai.crawler.enabled/max-pages/max-chars/timeout-seconds），dataFolder 取 plugin.dataFolder。
- **任务2（集群多卡，用户口径「多服务器集群模组配置文件增加‘查在线/性能是否显示多个服务器’开关，开启后查在线/性能图片同时显示多服务器卡片状态」）**：新配置 `bot.cluster.show-multi-cards`（默认关，reload 即时生效；config-version 55 → 56）。`GroupMessageHandler.filterByCluster` 在 selected 判定之前放行：`isMultiCardQueryCommand`（剥 / 前缀取首词 ∈ {查在线, 在线, 查性能}，与 PublicCommands 注册同口径含别名）命中且开关开启 → 所有实例继续处理——每台服务器各自渲染本服卡片（OnlineListRenderer 状态栏 / PerformanceRenderer 数据类本就带 serverName，多卡形态自动成立），群里同时显示全部服务器状态；不再弹选择按钮、无视群已选择；其余命令（聊天转发 / 播报 / 名片等）路由不变。接线：ConfigProvider 接口默认实现 + Spigot 端 ConfigManager（三端共用）读取 + KERONGSpigot / KERONGNeoForge / KERONGFabric 三端 override。
- **基建**：六处版本号 1.7.6.1 → 1.7.6.2（build.gradle / plugin.yml / neoforge.mods.toml / mods.toml / fabric.mod.json / server-Fabric build.gradle【补 1.7.6.1 轮漏更的 1.7.5.1】）；config-version 55 → 56（Rebuilder 以 JAR 模板重建自动补新键，用户已改值原样回填）；三端 config.yml 同步新段（表情包 / 知识库 / 爬取默认关+测试功能警告整段 / cluster.show-multi-cards）；「Fabric remap 缓存删除重打」坑复现修复（package_jar_fabric 的 intermediary 产物命中即返回，需 rm 后重打；材料目录 fabric-deps 从服务器 /root/fabric-deps 拉取）。门禁 verify_jar_1762 91/91（V 版本基建 / M 表情包 / K 知识库 / C 爬取默认关+警告 / MC 多卡三端接线 / R 回归含游戏内 chat 签名与渲染服名）；冒烟 smoke1762 48/48。构建坑合规：rm -rf 四模块 build 全量重编 + Fabric remap 缓存删除重打两版 + base=1.7.6.1。
- **覆盖轮任务1（爬取失败输出访问代码修复，用户口径「修复AI爬取网站暂无返回的时候，AI直接输出访问代码的问题」）**：根因——`WebCrawler.fetch` 失败路径返回「[读取失败：HTTP 404]」一类带状态码/异常信息的技术文案，模型拿到后原样复述给用户。修复两层：① fetch 全部失败路径（HTTP 非 2xx / 重定向缺 Location / 内容类型不支持 / 响应为空或纯空白 / 网络·解析异常）统一返回无技术细节的 `READ_FAILURE_MESSAGE`（"[读取失败：网页暂时无法访问或没有返回内容]"），技术原因（HTTP 状态码等）只写 PluginFileLog 供服主排查；② `AiChat.buildPageFeedback`（纯函数）在回传给模型的 [网页内容] 里对失败文案追加自然语言引导（"请直接用自然语言告诉用户网页暂时打不开，不要输出错误代码或技术原因，也可以基于已有知识回答"），能力段爬取说明同步加一句失败口径——模型不再把访问代码甩给用户。
- **覆盖轮任务2（知识库改提示词单文件，用户口径「AI知识库改为提示词设置，是一个单文件，不是文件夹，原本配置里面的角色设定也移到提示词文件里面，默认生成一个.md文件」）**：新类 `AiPromptFile` 取代 `AiKnowledgeLibrary`（删除）——插件目录单文件 `提示词.md`（`ai.prompt-file` 可改名），默认内容带「# 角色设定」与「# 专属知识」两段结构；整份文件内容作为 system prompt（`QqBindManager.aiSystemPrompt` 改为 `AiPromptFile.loadPrompt`，文件缺失/为空/读失败回退默认角色设定，每次对话重读、改文件即时生效）；单文件上限 20 万字符防误放大文件。配置迁移双保险：`ConfigManager.initialize` 在配置重建**之前**执行 `migrateSystemPromptToPromptFile`（读磁盘旧配置 ai.system-prompt 值生成提示词文件，保住用户自定义角色设定；文件已存在则跳过），`ai.system-prompt` 与 `ai.knowledge` 整段进 REMOVED_CONFIG_KEYS 升 57 删键；新装由 `QqBindManager.init` 生成默认文件。
- **覆盖轮任务3（表情包文件夹默认生成，用户口径「表情包的文件夹默认生成一个」）**：`QqBindManager.init` 启动即调 `AiMemeLibrary.ensureFolder(memesFolder())` 与 `AiPromptFile.ensureFile(aiPromptFile())`（三端一致，不再等首次 AI 对话才懒创建；已有目录/文件一律不覆盖，删掉后重启会再生成默认内容）。
- **覆盖轮任务4（版本标注清理，用户口径「配置文件，官网教程等不要出现（1.0.0新增）等类似字段」）**：三端 config.yml 全部版本号字样清除（cluster.show-multi-cards / online-list / 假人白名单 / AI 三段标题）；tutorial.html 8 处（Fabric 限制策略 / 假人白名单 / 转发显示名 / 假人列表 / 表情包 / 爬取 / 集群多卡 / 角色设定条目重写为 AI 提示词条目）；version.json 与 index v1.7.6.2 块重写为覆盖轮口径。
- **覆盖轮基建**：config-version 56 → 57（新键 ai.prompt-file 默认 "提示词.md"；删键 ai.system-prompt + ai.knowledge；DEFAULT_VALUES 移除 ai.system-prompt）；版本号保持 1.7.6.2 同号重发。门禁 verify_jar_1762o（首发 1762 断言中知识库组改为删除断言 + 覆盖轮新断言全量回归）；冒烟 smoke1762o（AiPromptFile 默认内容/空文件回退/迁移不覆盖、buildPageFeedback 失败引导、WebCrawler 失败常量无数字码、标记协议回归）。构建坑合规：rm -rf 四模块 build 全量重编 + Fabric remap 缓存删除重打两版 + base=1.7.6.1。

### v1.7.6.1 更新日志（假人排行榜过滤 + 查在线假人列表；1.7.6 三次覆盖轮见下方）

- **任务1（排行榜假人过滤，用户口径「修复在线排行榜假人插件的假人时长也在排行榜里面的问题」）**：新增共享服务 `FakePlayerRegistry`——判定口径与 1.7.5.8 绑定拦截豁免同源（登录连接为空【进程内注入】/ 回环 127.x.x.x【FakeChannel】/ 内存连接，或 qq-bind.fake-player-whitelist 名单命中【大小写不敏感】）。三端 join 事件评估登记：命中 → 写入插件数据目录 `fake-players.json`（UUID + 玩家名，原子写；下线假人的历史存档时长同样被排行榜排除）；不命中（真实外网连接）→ 自愈移除历史误登记（本机 127.0.0.1 测试等原因）。`LeaderboardCommands` 快照时对在线玩家实时判定（liveIsFake：名单或平台注入的 connectionDetector），收集后三路过滤（在线假人 UUID / 持久登记 UUID / 名单名）——存档直枚举与插件统计两个源都过滤，全部被排除时回复无数据；过滤计数与名单写日志。三端 connectionDetector 注册：Spigot onEnable（player.address 判定）/ NeoForge onServerStarted（BindLoginGate.isLocalFakeConnection）/ Fabric registerAll（FakePlayerExempt.isLocalFakePlayer 转 public，intermediary 反射两版通吃）。
- **任务2（查在线假人列表，用户口径「给配置文件添加一个配置，当这个配置打开的时候（默认关）查在线将额外显示一个假人列表，里面显示的是当前在线的假人」）**：新配置 `online-list.show-fake-players`（默认关，reload 即时生效；config-version 54 → 55）。开启后：图片版主列表与「在线 N」人数只算真实玩家，末页底部额外画「假人在线」小节（独立小标题 + 「N 假人在线」胶囊 + 同款 3 列头像网格；多页时只在末页；假人拿不到皮肤画名字占位块）；文字版（motd.use-markdown）同开关同口径——人数与名单只算真实玩家，末尾追加「假人在线（N）：xxx、xxx」摘要行。关闭时全部混排与旧版完全一致（缓存 key 含开关与两段名单，切换自然失效）。
- **验证**：门禁 verify_jar_1761 **535/535 全绿**（=176o4 全量回归 + FK 组：FakePlayerRegistry 四方法签名 / 登记文件与白名单键字节级 / 排行榜 isExcluded 接线与假人过滤日志 / OnlineSnapshot+PlayerInfo 快照类 / OnlineListData.fakeEntries 内部类字段与双 List 构造形态 / drawFakeListHeader 与三参 measurePageHeight / RenderSettings 新键读取 / markdown 分流 isFakeName / 三端 connectionDetector setConnectionDetector 注册与 join 接线 / Fabric isLocalFakePlayer 转公开；首轮 24 红=断言六坑——Kotlin lambda 合成方法体抽不到改类全文 / 命名参数不出现在字节码按构造器形态断 / 内部类字段在外类查不到 / const val 字段声明存在误设反断言 / 属性赋值编译为 setConnectionDetector / renderSingle 的 FAKE_SECTION_GAP 反断言误伤）。冒烟 smoke1761 **31/31**（R 组登记表端到端：落盘→持久排除→大小写→重载往返→自愈移除→白名单命中→liveIsFake 名单/检测器/置空回退→在线集合→白名单并入；S 组新键 true/缺失默认 false/配置整树替换生效；O 组渲染：高度公式 172 差值 / 1350×预期高度 / 假人小节标题像素在位 + 无假人反例 / 空主列表 + 假人 / 61 人 + 2 假人分两页小节只在末页；假桩 = 兼容层 JavaPlugin + KERONG 全接口实现，BotShared 真实注入）。字体子集核对：假人在线等新文案全部字形在位（坑表缺字坑）。视觉复核：主列表 5 真人 + 假人小节 3 假人渲染无重叠错位。构建坑合规：rm -rf 四模块 build 全量重编 + Fabric remap 缓存删除重打 + base=1.7.6。

> 1.7.6 三次覆盖轮（三项，同号重发；二次覆盖轮四项 / 覆盖轮五项 / 首发四项见 git 历史 730314e / 6f62976 / a440f53）：**在线排行榜存档源直枚举服务器数据**——选「服务器存档数据」源时不再以 QQ 绑定记录为入口（用户口径：没开 QQ 绑定的服务器获取不了，改为直接获取服务器上的 UUID，同名都显示）：usercache.json 全量玩家逐个读 stats/<uuid>.json（同一 UUID 改名多条取 expiresOn 最新名；同名多账号每个 UUID 各一行同显），stats 目录补充扫描 usercache 条目被清理但统计文件还在的老玩家（名字用绑定记录提示补出，无名字跳过计数），绑定记录降级为「名字提示 + 插件统计回退」两个辅助角色（readPlayTimeAll 删除，新增 readAllPlayTimeEntries）。**总在线时长获取源默认改存档**——variable-fetch.total-playtime-source 默认 variable → save-data（config-version 53→54；旧默认升级自动收敛，自选 plugin/save-data 不动；未配置/空值静默按存档，未知值告警按存档；名片读不到回退链不变）。**bot.groups 空引号修复**——群列表只写一对双引号 ""（或纯空白/纯引号）不再误判已填写（旧版 getStringList 返回 [""] 非空 → 自动绑定不触发、群白名单恒不匹配），normalizeGroupIds 归一（去空白+剥包裹引号+剔空）视同未填写。门禁 verify_jar_176o4 381/381 全绿（二次覆盖+覆盖+首发全量回归 + 三次覆盖 T7/D/G 组）；冒烟 smoke176o4 30/30（直枚举端到端：同名两账号/改名取新名/孤儿补名/零绑定出榜/无 stats 空表 + 群 ID 归一五断言 + 默认源）。

### v1.7.6 更新日志（三次覆盖轮：排行榜存档源直枚举 + 默认源改存档 + 群列表空引号修复；二次覆盖轮见 git 历史 730314e）

- **任务1（排行榜存档源直枚举，用户口径「在线排行榜如果信息源是服务器存档，不要先走QQ绑定uuid，不然那些没有开QQ绑定的服务器就获取不了了，改为直接获取服务器上的uuid（有同名的都显示）」）**：`StatsFileService.readAllPlayTimeEntries(nameHints)` 取代 readPlayTimeAll——主入口 usercache.json **全量条目**（服务器口径每个登录过的玩家）逐个读 stats/<uuid>.json 的 play_time：同一 UUID 因改名存在新旧两条记录时取 expiresOn 最新的名字；同名不同 UUID（改名前的旧账号 / 大小写变体 / 多个同名玩家）每个 UUID 各一条同时展示。补充扫描 stats 目录：usercache 条目过期被服务器清理但统计文件还在的老玩家（长期未登录，恰是总时长榜常客）用调用方传入的绑定记录提示（playerUuid → playerName）补出名字；无任何名字来源的统计文件跳过并计数（展示需要名字）。`LeaderboardCommands.collectSaveDataEntries` 重写——绑定记录不再是数据入口，只做两个辅助角色：①名字提示 ②绑定玩家在存档里一行都没有（自己 UUID 无统计文件且同名无命中）时回退插件统计秒数；没开 QQ 绑定的服务器照常出榜。
- **任务2（默认源改存档，用户口径「总在线时长信息源默认改为服务器存档」）**：`variable-fetch.total-playtime-source` 默认 variable → save-data（ConfigManager DEFAULT_VALUES + 三端 config.yml 模板 + PlaceholderVariableService 未配置/空值默认分支；config-version 53 → 54）。旧默认收敛双保险：ConfigFileRebuilder 重建 pre-step 与 reload 兜底路径同款判定（磁盘值 == 旧默认 variable 时自动改写 save-data 并写控制台提示；自行选过 plugin / save-data 的不动）。玩家名片回退链不变（存档 → 变量 → 插件统计）。
- **任务3（群列表空引号修复，用户口径「如果群open ID只有一个""双引号也会判定已经填写」）**：`ConfigManager.normalizeGroupIds` 归一（每项去首尾空白 → 剥一层包裹双引号 → 再去空白，空结果剔除），`groupOpenIds()` 走归一——bot.groups 只写 `- ""`（照注释示例占位没填真 ID 的常见写法）不再被 getStringList 的 [""] 非空列表误判为已配置：自动绑定恢复触发、群白名单匹配回归正常、与 `groups: []` 同语义；残留包裹引号的真 ID（复制粘贴带入）顺手剥除。config.yml 注释补「只写一对引号（如 [""]）视同没填」。
- **验证**：门禁 verify_jar_176o4 **381/381 全绿**（1.7.6 二次覆盖轮 + 覆盖轮 + 首发四任务全量回归 + 本轮 T7 组：readAllPlayTimeEntries 泛型全形态签名 / readPlayTimeAll 反断言 / 直枚举两级（loadUsercacheEntries + listFiles）/ ServerPlayTimeEntry / 排行榜直枚举日志字节级 / collectSaveDataEntries 直枚举收集；D 组：默认源警告文案 / DEFAULT_VALUES save-data / reload 收敛（ldc variable + bipush 54）/ 重建器收敛键；G 组：normalizeGroupIds @JvmStatic 泛型签名 / Companion 真身归一链（StringsKt.trim + CharSequence.length，map/filter 内联坑）/ groupOpenIds 接线）。冒烟 smoke176o4 **30/30**（H 组直枚举端到端：同名两账号同显 / 同 UUID 改名取新名 / 孤儿统计文件提示补名 / 无提示孤儿跳过 / ghost 不计 / 零绑定场景照常出榜 / 无 stats 目录空表；N 组归一五断言；S 组默认源=save-data + 三源常量回归；A/B/C/F/G/I/J 名片与格式回归）。首轮门禁 12 红=断言三坑（泛型裸类型两处 / @JvmStatic 外类委托方法真身在 Companion / isNotEmpty 内联为 length）按真实字节码形态改写；冒烟 S 组首轮在 Spigot 包上 NoClassDefFoundError（反射方法表需要 org.bukkit.entity.Player）改用自带 bukkit 兼容层的 NF 分发 JAR 作 classpath。构建坑合规：rm -rf 四模块 build 全量重编（common-Bot 中途改动后再全量重编一轮）+ Fabric remap 缓存删除重打 + 同号 base=1.7.5.9。

### v1.7.5.9 更新日志（转发显示名统一群昵称 / 菜单模板删除重建 / Fabric 绑定限制策略；同号覆盖重发）

- **任务1（显示名，1.7.5.9 覆盖轮去配置化）**：转发到游戏的消息显示名统一固定为群昵称（消息事件返回的唯一昵称字段，官方语义即该成员在群内显示的名字：群名片优先、未设置即 QQ 昵称——「card 为空回退 nickname」由该字段天然满足），全量转发与「/发信息」命令转发同口径，不再提供配置项（用户指令「转发不用配置了，直接统一全部默认显示群昵称」）。首发版误加的 `chat-format.qq-forward-display-name`（group_nickname/qq_nickname 二选一——官方接口单昵称字段两选项同值，无二选一意义）与 1.7.5.8 的 `chat-format.group-sender-name`（group|player）两代配置键入废弃清单；`ChatFormat.qqForwardDisplayName` 字段、`resolveForwardDisplayName` 解析器、`GroupSenderName` 类与 `getBoundPlayerNameByOpenid` 全部删除；config-version 49 / 50 → 51，任何历史版本升级自动删键。
- **任务2（菜单模板，用户指定方案）**：命中任一历史版本内置默认（= 用户没改过）→ **删除磁盘文件重新释放本版默认**（先 delete 再 writeBytes，全新文件零追加）；与所有历史默认都不一致（= 用户改过）→ 保留不动，不得误删。menu.md 历代 4 形态 git 考古全量收录（1.7.4 及以前不存在菜单模板文件——menu.md 于 1.7.5 引入）。
- **任务3（Fabric 绑定策略覆盖）**：未绑定玩家不再自愿取码——进入服务器后限制全部互动：锁定移动（每 tick 锚点锁定 `connection.teleport`）、禁方块交互（UseBlock/AttackBlock FAIL）、禁生物交互（UseEntity FAIL）、禁发消息（ALLOW_CHAT 拦截，不广播不转发群）、禁命令（brigadier 命令树 requirement 包装 `BindRestrictCommandGate`——Unsafe 替换 requirement，受限玩家 parse 任何命令按未知命令拒绝；/me /say 另由 ALLOW_COMMAND_MESSAGE 拦截）；聊天栏每 5 秒输出绑定码（过期自动换新）；超时踢出（`qq-bind.restrict-timeout-seconds` 默认 120 秒）；再次进入刷新绑定码；群里绑定成功 tick 轮询 1 秒内自动解限；`/hbkrg qbd` 删除。假人无白名单（可加入但超时同样被踢）。Spigot / NeoForge 端仍为登录期拦截（1.7.5.8 假人豁免保持），两套策略差异待用户定夺。
- **覆盖轮（官网修复）**：首发 1.7.5.9 官网三处缺陷——version.json 更新日志被误改为对象格式且 insert(0) 重复执行产生两条重复对象（UpdateChecker 消费纯字符串数组，对象条目被整段打印）+ 1.7.5.8 旧字符串遗留；index.html 更新日志块与历史表 1.7.5.9 四行各重复一份；README 摘要段缺失。本轮 web_1759o2 幂等重建全部修复。
- 验证：门禁 verify_jar_1759o2 **196/196** 全绿（首发 1759 回归 + 去配置化断言 + 假人豁免 Spigot/NF 三拦截点 + Fabric 限制策略 21 项 + 未映射引用白名单 4 条）；config-version 51（两代显示名键升级自动删除，restrict-timeout-seconds 保留）。

### v1.7.5.8 更新日志（群消息转发显示名可配置 / QQ 绑定假人豁免）

> **新增：群消息转发到游戏的发送者显示名可配置（chat-format.group-sender-name）**——默认 group = 群昵称（消息事件返回的成员昵称，即该成员在群里显示的名字：设置过群名片就是群名片，没设置就是他的 QQ 昵称）；可改 player = 绑定玩家名（该成员绑定的游戏玩家名，未绑定仍显示群昵称）。说明：QQ 官方机器人接口在群消息里只提供这一个昵称字段（author 与 mentions 同源），群成员资料接口尚在内测、SDK 未封装，因此「QQ 用户名」与「群昵称」在官方接口下是同一个值；实现为 [GroupSenderName] 解析器（common-Bot，三端同步），接入全量转发与 /发信息 两条路径，任何异常回退群昵称。[QqBindManager.getBoundPlayerNameByOpenid] 按 OpenId 反查 QUUID 档案（只读不建档案）。配置版本 48 → 49，新键自动写入。
>
> **修复：QQ 绑定开启时假人插件的加入不再被拦截**——假人插件（示例 minecraft-fakeplayer，tanyaofei）经进程内 FakeChannel 注入玩家，登录地址为回环段（127.x.x.x），旧版被当成未绑定玩家拒入/踢出，假人功能（区块加载/怪物生成）直接失效。现对本地注入型连接整体豁免：Spigot 登录期（onPlayerLogin 的 event.address）与加入期（enforceJoinBinding 的 player.address）空/回环地址放行；NeoForge 配置阶段（BindLoginGate.evaluateKick）与加入期（NeoForgeEvents.enforceLoginBinding）共用 [BindLoginGate.isLocalFakeConnection]（全反射读 ServerCommonPacketListenerImpl 的 protected final connection 字段——netty 父类不在 NF 编译类路径不能直接引用类型；isMemoryConnection 同进程内存连接 / 远端回环 / 空地址 → 放行，反射读不到按非假人保守处理）；Fabric 端 1.7.5.1 起 QQ 绑定本就不拦截进服，无需改动。真实玩家永远来自外网地址不受影响；BungeeCord/Velocity 正确开启 IP 透传时玩家地址同样是真实外网 IP。
>
> 版本号六处 1.7.5.7 → 1.7.5.8（首轮漏 mods.toml 双声明的第二文件与 NF MOD_VERSION 常量，门禁 A2/A2b 抓出补齐）。验证：门禁 verify_jar_1758 228/228（1757c 全量回归 + 本轮 N 段 17 项）；冒烟 smoke1758 16/16（独立 JVM 真实类：显示名 S1–S6 含绑定档案真路径、假人豁免 F0–F7 七场景）。官网：index 主框/历史表/日志块、version.json 两条、教程新增 group-sender-name 配置条目。

### v1.7.5.7 更新日志（主轮：艾特其他机器人误判修复；覆盖轮：全量群艾特唤起 AI 修复 / 配置清理 / 官网口径；再覆盖轮：昵称匹配只认官方昵称）

> **主轮：修复艾特其他机器人误触发 AI 插嘴**——用户报告「艾特其他机器人，机器人回复时只知道艾特他自己」。根因：[GroupMessageHandler.isMentionedBot] 判定「这条消息是否艾特了本机器人」的通道二（mentions 数组）旧版条件为「任一成员 bot=true 即命中」——但 bot 标志只说明该成员是机器人，不说明被艾特的是本机器人：群里艾特其他机器人（如另一个 AI 机器人）时，全量模式 GROUP_MESSAGE_CREATE 的 mentions 同样带那个机器人的 bot=true 条目，误判成立 → AI 对话误触发插嘴回复 + 回复艾特发送人（用户被莫名艾特）。**连带防御（防机器人互踩）**：① [AiAt.renderOutgoing] 一级反查（本条消息 mentions）排除 bot 成员——AI 输出的 [at:机器人昵称] 不再反查到机器人 openid，降级纯文本 @昵称；② [OpenIdDirectory.recordEvent] mentions 不再收录机器人（二级反查防线）。发送者侧无需防御（QQ 官方机器人之间互收不到消息，sender 不可能是机器人）。
>
> **覆盖轮：修复全量群里艾特机器人无法唤起 AI**——用户报告主轮上线后「艾特机器人也无法唤起 AI 回复」。根因（两层叠加）：① QQ 群消息 mentions 里被艾特成员（含机器人）的 id 是**群内 openid 加密串，与机器人全局 id（bot.id / AppID）不是同一 ID 体系**——主轮的精确 id 匹配（botSelfId/botAppId 双源）对群消息永远不成立（通道二失效）；② 机器人开启「接收所有群消息」（全量模式）后，@ 消息只以 GROUP_MESSAGE_CREATE 推送、**GROUP_AT_MESSAGE_CREATE 不再到达**（通道一 GroupAtTracker 永远空）——三通道全灭，艾特机器人唤不起 AI 也用不了「@机器人 + 指令」（mentionBarred 挡命令）。修复：通道二新增**昵称匹配**（群全量模式主判定）——bot=true 的机器人条目且 username 与本机器人昵称一致即认定被艾特的是本机器人；艾特其他机器人时条目昵称是那个机器人的昵称，不命中——主轮「艾特其他机器人不误判」的修复口径严格保持。精确 id 匹配与文本 <@id> 通道保留（频道形态及未来 id 体系统一时生效）。行为口径：未开全量的群（GROUP_AT 主信号）/ 开全量的群（昵称主信号）艾特本机器人均正常唤起 AI 与「@机器人 + 指令」；同时艾特本机器人+其他机器人照常响应；只艾特其他机器人/其他人照旧不触发。
>
> **覆盖轮：配置注释清理 + 删旧键**——三端 config.yml 去除「（1.7.x 新增）」类历史版本字样；旧键 ai.reply-quote（开关语义已被 ai.reminder-mode 三选一取代）从配置与代码中删除：[QqBindManager.aiReminderMode] 不再回退读旧键（留空默认 quote）；[ConfigManager] 升级迁移（47 → 48）先把旧值归一到新键（旧键 false 且新键未选 → 写 none 保留「不引用」偏好，其余 → quote 与空串语义一致）再删键，新装配置不再包含该键；DEFAULT_VALUES/废弃键清单同步。
>
> **覆盖轮：官网口径**——index.html Fabric 下载按钮括号（1.20.4）→（1.20.4-1.21.x）与实际适用范围一致（兼容表同步）；tutorial.html 扫码说明改通俗描述（不再提控制台编码/GBK/渲染形态）；教程 reminder-mode 段同步删旧键说明。三端版本号保持 1.7.5.7 同号重发（六处不变）；配置版本 47 → 48；门禁 verify_jar_1757b 与冒烟 smoke_1757b 全绿（含昵称通道判定 / 配置迁移 / 前轮全量回归）。
>
> **再覆盖轮：昵称匹配只认官方昵称（bot.name 退出艾特识别）**——覆盖轮的昵称匹配集同时含官方昵称与配置 bot.name；但 bot.name 只是显示名，实际使用中经常被随意填写，一旦撞上群里其他机器人的昵称，艾特那个机器人会被误判成艾特本机器人（主轮修复口径的复活通道）。现 [GroupMessageHandler.loadBotNicknames] 删除 bot.name 辅源，唯一源 = `/users/@me` 返回的 username（[Bot.getInfo] SDK 懒加载缓存，线程安全）——该接口是官方基础接口，仅凭登录 WSS 同一套凭据即可调用，**无需申请任何权限**（需特殊申请的只有 union_openid / union_user_account 两个跨应用字段，本处不涉及），频率限制 50 QPS 足够；获取失败不缓存、下一条消息自动重试，取不到时昵称通道静默不影响其他通道。bot.name 配置键保留（仍作显示用途：集群名回退等），与艾特识别彻底解耦。三端版本号保持 1.7.5.7 同号重发；配置版本 48 保持；门禁 verify_jar_1757c 与冒烟 smoke_1757c 全绿（含 bot.name 撞名不误判 / 官方昵称命中真路径 / 前轮全量回归）。

### v1.7.5.6 更新日志（Fa 修复轮：Fabric 1.20.1 支持 / hbkrg qr 全新码 / 远程命令 brigadier 直发；主线修复轮：模板全量替换 / AI 提醒三选一 / 按钮冷却 / 互动带艾特 / 官网口径）

> **新增：Fabric 版 MC 1.20.1 独立包**（KERONGPenguin_Fabric-1.20.1-1.7.5.6.jar，官网主下载框与历史表均可下载）：同一源码、同一编译产物，按 1.20.1 的官方映射 + intermediary 表单独重映射（scripts/build_fabric_1201_map.py 生成 merged-1201.tiny，含继承错位补丁——1.20.2 才引入的 ServerCommonPacketListenerImpl 在 1.20.1 不存在，而 tiny-remapper 按编译期 classpath（1.20.4）的继承链解析方法定义类，踢人 disconnect 在 1.20.1 表中按 class_3244 本类定义，需在 class_8609 节补行才能命中；补丁幂等可重复执行）；fabric.mod.json minecraft 声明精确锁定 "1.20.1"（1.20.2/1.20.3 误装由加载器拦截）；材料（client-1.20.1.txt / intermediary-1.20.1-v2.jar / merged-1201.tiny）已备份服务器 /root/fabric-deps/1201/。**优化：手动 hbkrg qr = 全新二维码**——QrLoginManager.start 手动分支改为先取消旧会话（旧轮询线程自行退出，不再叠加过期自动刷新）再新建会话输出全新码，一次命令恰好一个二维码；启动自动发起路径维持「已有会话重显」不变。**Fabric 远程命令 brigadier 直发**——FabricConsoleExecutor 弃用 Commands#performPrefixedCommand（1.20.1 与 1.20.4 间返回类型 int→void 签名漂移，mojmap 名无法跨版重映射，1.20.1 运行时必然 NoSuchMethodError），改经 server.commands.dispatcher.execute（brigadier 独立库 API，签名 1.19–1.21 稳定；getDispatcher 两版均可用且 intermediary 同为 method_9235），自行补齐剥 "" 前缀与 CommandSyntaxException 的 sendFailure 反馈。**用户问题定性**：用户日志（Fabric 1.20.4 + 1.7.4.1 测试版）中 hbkrg qr 的 NoSuchMethodError(class_2561.literal) 为旧打包流程类名已重映射但方法名漏映射所致，1.7.5.1 起入主线构建后已修复（本轮 1.20.4 真机复验：未配置/已配置两场景 qr 命令均正常单码无异常）；线上 1.7.5.5 起踢人 disconnect 亦已正确映射（class_8609.method_52396，继承解析成立）。配置版本 46 保持（无新键）；三端版本号六处 1.7.5.5 → 1.7.5.6。

**主线修复轮（同号重发，2026-11-14）**——用户五项（A1-A6，A2 控制台颜色码经核查 1.6.6 的 ConsoleColors 已实现，本轮门禁复核）：

- **A1 模板升级残留（完整替换）**：[MessageTemplates] 升级判定改为「释放记录」机制——每个模板释放/确认为默认时把内容指纹（normalize 后 SHA-256）记入 `Markdown/.release-record.json`；升级后磁盘内容仍与记录指纹一致 = 上次写入后用户没动过 = 旧版默认，**整体 writeText 替换**为当前 JAR 内置默认（替换内容统一取内置资源，升级表降级为无记录老安装的兜底判定：olds 逐版比对 + 默认特征）。此前升级表只覆盖 5 个模板，其余模板默认文案变更后老安装永远拿不到新默认（用户实测「内容更新了但『帮助』等旧文字没被删除，手动删掉重载才恢复」）；手改文件指纹不匹配 → 永不动。三路径：① 等于当前默认（只补指纹）② 释放记录命中 → 整体替换 ③ 升级表兜底命中 → 整体替换。
- **A3 按钮互动消息带 @**：[MenuButtons] 翻页主动消息（sendPage）开头 @ 点击者；[ServerSelectButtons] 选择器消息开头 @ 触发者；[UnblacklistButtons] 解除结果 @ 操作的管理员——与 /菜单 首页、命令回复（sendDirect 的 <@发送者>）口径一致。dispatchAsClicker 合成命令路径本就走 sendDirect（自带 @），零改动。
- **A4 AI 提醒方式三模式**：新键 `ai.reminder-mode`（at/quote/none，中文 艾特/引用/无 均可）——at = 每次 AI 回复开头 `<@发送人>`（[GroupMessageHandler] 出向拼接），quote = 引用原消息（message_reference，旧行为），none = 都不；留空回退读旧键 `ai.reply-quote`（true→quote / false→none，双缺省=quote），非法取值按 quote 处理并写一次文件日志（[QqBindManager.aiReminderMode]）。
- **A5 按钮互动冷却**：新对象 [ButtonInteractionCooldown]（compute 原子放行，键=群|用户）；[InteractionFastPath] 分发前与 [InterActionListener]（仅本插件按钮）统一门禁，间隔内回应码 2「操作频繁」不执行；间隔 `bot.button-cooldown-seconds` 默认 5 秒实时读取，0 关闭；/hbkrg reload 清空记录。
- **A6 官网口径**：Fabric 下载按钮简写（1.20.4）/（1.20.1），完整版本要求（Loader 0.15.1/0.16.10、Fabric API 对应、已实测清单）移入「支持的插件与兼容性」新卡片；删除「其他版本」区残留的 1.7.5.5 旧 Fabric 卡片（升级漏更残留）。
- 配置版本 46 → 47（只加两新键 ai.reminder-mode="" / bot.button-cooldown-seconds=5，不做旧值迁移）；发版三件套（配置注释 / 教程 cfg-item / 更新日志）同步。

### v1.7.5.5 更新日志（AI 覆盖轮：AI 艾特 / AI 回复引用开关 / 官网日志简化 + Fa 阶段：二维码编码自适应 / Fabric 元数据上限 / 官网口径修正）

> **新增：AI 艾特（ai.at-enabled，默认开）**：两个方向——①入向：用户消息里艾特了某人（如「你好，@张三，这人是谁？」），content 里是 `<@openid>` 占位 + mentions 数组（openid + 群昵称）；旧版把占位整体剥掉送给 AI（AI 根本看不到艾特了谁），现在开关开启时把占位还原为 `@昵称`（昵称来源：本条 mentions 数组 → OpenIdDirectory 反向目录兜底；机器人自身与未知昵称占位仍剥掉）；②出向：system prompt 附注告知 AI 可在回复中输出 `[at:群昵称]` 标记（措辞克制，避免刷屏），发送前 [AiAt.renderOutgoing] 把标记渲染为 QQ 官方 Markdown 艾特 `<@openid>`（msg_type=2 才解析，AI 回复链路本就是 Markdown 模式；反查两级：本条 mentions → OpenIdDirectory 反向目录（机器人历史上见过的成员，双键：原样昵称+小写各一条；昵称改后按新名走；仅内存积累随群消息重建）；两级都未命中降级纯文本 `@昵称` 不丢字）。开关关闭时入向恢复旧行为（剥掉），system prompt 不附接口说明——AI 不输出标记零开销。
> **新增：QQ 群 AI 回复是否引用消息（ai.reply-quote，默认开）**：开启时引用发送者的原消息（QQ 官方 MessageReference 协议）；关闭时改走普通被动回复（仍带 msg_id 被动通道但不携带 message_reference，群里不渲染引用框），Markdown 内文的 `<@openid>` 艾特解析不受影响。
> **官网更新日志超级简化**：官网 index.html 更新日志每版压缩为一两条短句（保留全部版本条目与日期），version.json 更新检查口径合并本轮内容。
> **Fa 阶段三项**（同号覆盖保留）：中文 Windows 控制台扫码二维码不可扫（GBK 编码半块字符变问号）——QrCode 新增 encodeCjk 全角方块 ■ / encodePlain 纯 ASCII 两级回退渲染器，QrLoginManager 按控制台实际编码三级选择，三端同步生效；fabric.mod.json minecraft 声明补上限 ≥1.20.4 &lt;1.22（与 NeoForge mods.toml 对称）；Fabric Loader 实际下限 0.15.1（fabric-api 0.97.3+1.20.4 起要求，实测 0.15.0 不可用）。
> 配置版本 45 → 46（ai.at-enabled / ai.reply-quote 两新键，只加新键+默认值不迁移旧值）；门禁 verify_jar_1755 + 冒烟 smoke_1755 全绿。

### v1.7.5.4 更新日志（按钮管理员判定收敛 / 名单模式按钮填输入栏 / 全局按钮门禁 / 菜单排版改版）

> **按钮管理员判定收敛（修复误报无权限）**：1.7.5.2 覆盖版给主菜单管理类按钮上了平台门禁（krg:acmd: + permission.type=1），但 /AI管理 子面板的「开启/关闭/清除」三按钮仍是无门禁的 krg:cmd: 回调——真管理员从主菜单进入子面板后点按钮，合成事件没有群角色字段，qq/both 模式下 isAdmin 判 false 被误报「无权限」。现按用户最终口径收敛：**按钮交互的所有管理员命令只在按钮下发处（平台侧）判定，与菜单一致**——① isAdmin 开头新增按钮验身短路：krg:acmd: 回调到达（QQ 平台已实时验身，撤权立即点不动）后 dispatchAsClicker 往合成事件 author 写 krg_btn_admin=1 验身标记（QQ 官方消息 payload 无此字段，真实手打消息无法伪造），命令链路凭此标记直接放行；② AI 管理三按钮补上同款门禁（qq/both 下 krg:acmd: + permission.type=1）；③ 黑名单清单「解除」按钮保持发起者会话校验（2 分钟窗口内本人才能点）不随本次改动。
> **名单模式按钮改填输入栏**：群生效的管理员判定为「只按名单」（admin.mode=config，含群级覆盖 administratorMode 实际生效为名单模式）时，管理类按钮改为指令按钮（actionType=2）——点击把命令文本填入用户输入框，手动发送后走正常命令路径按名单实时校验，不走平台门禁 / 回调；qq/both 模式维持平台门禁 + 验身标记。
> **多服「全局」按钮门禁**：多服务器场景下服务器选择里的「全局」成员按钮改为需要管理员（复用上述门禁口径：qq/both 平台门禁回调 / MANUAL 填输入栏）；/切换服务器 支持带服务器名直接切换（/切换服务器 全局 需管理员）；旧版残留的无门禁回调点击时转发合成命令按当前模式重判，不因旧按钮形态放行。
> **菜单排版改版**：需要独占一行的按钮（文字超过 3 字：玩家名片 / 在线排行榜 / 切换服务器 / 重新绑定 / 解除黑名单 / 执行命令 / 管理员执行）放到菜单最上面；文字不超过 3 字的按钮（含「AI管理」按 3 字计）一行放两个；版本号移到菜单最后并改为小字（非粗体）；平台键盘硬限制 5 行 × 5 按钮以内，每页 4 行命令 + 1 行翻页；菜单模板走幂等收敛（旧默认自动升级，自定义不动）。
> 配置版本 45 保持（无新键）；门禁 verify_jar_1754 107 项 + 冒烟 smoke_1754 27 项全绿。

### v1.7.5.3 更新日志（快捷面板管理员联动）

> **QQ 快捷面板管理员联动**：1.7.5.2 覆盖版把 /菜单 管理按钮改平台门禁后，QQ 快捷指令面板（输入 / 或 @机器人唤起）里的管理类指令仍全员可见可点。现面板同步时自动对齐：admin.panel-admin-linkage（独立配置，默认开）且 admin.mode=qq/both 时，管理类指令条目（执行命令 / 管理员执行 / 全量 / AI管理 / 黑名单 / 解除黑名单，由命令注册表 adminOnly 自动标记——与菜单按钮同一事实来源，新增管理命令无需手动配置）下发带 only_admin=true，QQ 端仅群主/群管理员可见可点，撤权立即生效；admin.mode=config 或联动关闭时不设，面板全员可见、由命令链路按 admin.openids 名单实时判定。改动配置后 /hbkrg reload 随面板重同步立即生效（启动 / reload / 全量切换三时机同步）。配置版本 44 → 45（新键自动写入，无需手动改配置）。

### v1.7.5.2 更新日志（菜单模板去强制更新 / 回应连接复用 / 按钮管理员平台门禁 / 绑定文案与白名单检测）

> **菜单模板去掉强制自动更新**：1.7.5.1 覆盖版把 menu 设为「系统 UI 模板」每次启动无条件重置（旧内容备份 .bak）——线上实测该原地覆写机制在部分环境未生效（菜单仍残留旧帮助文段），且会把用户自定义的菜单一并覆盖。现移除强制重置，menu 回到与其他模板相同的 [DEFAULT_CONTENT_UPGRADES] 升级表：两版历史默认逐版比对（normalize 剥全部空白**与 BOM**后精确匹配）+「### 指令菜单」特征兜底（收敛表未收录的中间态默认 / 历次部署残留形态），自定义内容（不匹配任何旧默认、也不带默认特征）一律不动。
> **「第三方连接失败」残余概率修复（1.7.5.1 遗留）**：超时收紧 + 快速重试后仍偶发——每次回应都经历全新 DNS+TCP+TLS 握手，慢网络 / 抖动时冷握手 1~3 秒贴着官方 3 秒回应窗口的边。现两招根治：① InteractionAcker 发完回应读尽响应体、不主动断开——连接归还 JVM keep-alive 池复用；② 新增 ConnectionWarmer 保活线程：机器人在线期间每 4 秒对 API 基址发一个带鉴权头的 HEAD 并读尽响应体（顺路触发 token 预续期），池中始终有一条热连接；启动（launchClient）即开启，换凭据 / 停机即停止，保活失败仅文件日志一次。
> **按钮管理员判定改平台门禁（覆盖版：零接口零缓存）**：1.7.5.1 的 MemberRoleCache（30 分钟角色缓存）与 1.7.5.2 初版的官方群成员接口实时查询（需平台白名单接口权限，申请麻烦）均已移除——按钮回调本身不带点击者群身份，改由 QQ 按钮协议原生权限字段解决：管理类命令（@Commands adminOnly 注解自动标记：执行命令 / 管理员执行 / 全量 / AI管理 / 黑名单 / 解除黑名单 / 解除认证）在 admin.mode=qq/both 下以 permission.type=1（仅群主/群管理员可操作）下发，QQ 客户端点击时实时校验群身份——撤掉管理员立即点不动、回调根本不会到达机器人，零接口申请、零角色缓存；点击到达即平台已验身，合成事件直接写 member_role=admin，与手打命令判定完全一致。admin.mode=config 下按钮人人可点，由命令链路按 admin.openids 名单实时判定（名单增删立即生效）。已知边界：both 模式下仅名单内（非群管）管理员点不动管理按钮（平台权限字段只认群角色，无法表达并集），手打命令不受影响。
> **QQ 绑定拦截默认提示换新**：默认 kick-message 回到「绑定码」口径多行文案（===== QQ 绑定验证 ===== / 你还未绑定 QQ，无法进入服务器 / 你的专属绑定码: {code} / 请在 QQ 群发送: {code} /（绑定码 {expire} 分钟内有效））；v0.1.5.0 与 1.7.2 两版历史默认升级自动收敛（重建器 + reload 双路径），自行改过文案的配置不受影响。
> **QQ 绑定开启时自动检测并关闭服务器自带白名单**：未绑定玩家会在服务器白名单阶段先被拦下、拿不到绑定码（旧版只靠 config.yml 注释提醒手动关闭）。现 KERONG 接口新增 enforceNoNativeWhitelist：QQ 绑定开启且服务器 white-list 也开着时，自动关闭白名单（仅本次运行期，不改写 server.properties）并在控制台输出提醒与根治建议；启动就绪与 /hbkrg reload 双时机检测，绑定未开启或白名单本就关闭时零输出零操作。Spigot 走 Bukkit setWhitelist(false)，NeoForge 走 PlayerList.setUsingWhiteList(false)。
> **kick-message 支持单行写法**：配置可写成单行字符串用 \n 分行（getStringList 读字符串返回空表时按字符串读取拆行兜底），多行列表形态（默认）保持不变——自定义提示更省事。
> 配置版本 43 → 44（无新增键：kick-message 旧默认收敛 + 注释更新）；门禁 verify_jar_1752 全绿。

### v1.7.5.1 更新日志（被动回复轮转 / 按钮管理员权限 / 模板升级放宽 / 互动回应超时收紧 / 全量面板刷新）

> **被动回复轮转（40034128 拒收修复）**：QQ 对同一条消息的被动回复有约 5 次上限与 5 分钟窗口，1.7.5 第三轮的按钮回复全部引用本群「最近一条」真实消息，连点几个按钮即触顶（平台返回 40034128「被动回复时间或者次数超过限制」，表现为点了按钮没有任何回复）。现 RecentGroupMessages 改环形缓冲（每群 16 条）轮转取用：连续点击依次引用不同消息 id，配额按 16 × 5 放大；QClient.replyMarkdown 在平台拒收或发送异常时自动转**主动消息通道**重发一次（内容与键盘原样保留），回复一定能到达。
> **按钮管理员权限修复**：QQ 群消息事件的 author 块携带 member_role（owner/admin/member），手打命令的管理员判定（admin.mode=qq）靠它；按钮回调（INTERACTION_CREATE）只带 group_openid + group_member_openid **不带角色**——1.7.5 第三轮起管理类按钮对群主也提示无权限。现新增 MemberRoleCache：每条真实群消息登记发送者群身份（30 分钟保留、随消息即时刷新），按钮合成事件的 author.member_role 从缓存补齐，点击与手打判定完全一致；未知角色（30 分钟未发言）不写，回退 manual 名单路径。
> **模板升级匹配放宽**：旧升级表逐字精确比对，老安装磁盘模板与收敛表所列旧默认有任何空白差异或属未收录的中间版默认就永远不升级。现两条路径：① normalize（剥全部空白）后与任一旧默认相等；② 内容含默认模板特征（如 menu 以「### 指令菜单」开头）——兜底收敛表没收录的中间态默认；均要求不等于新默认（幂等），自定义内容不动。
> **互动回应超时收紧**：官方回应窗口 3 秒，旧实现 connect 4 秒 / read 6 秒且失败不重试，握手稍慢就超窗口（QQ 端「第三方连接失败」概率性出现）。现 connect 1.5 秒 / read 2.5 秒，网络抖动（连接/读取异常、5xx、429）400ms 后快速重试一次，两次机会全部落在窗口内。
> **/全量 切换后即时刷新面板**：切换总开关并写回 config.yml 后，后台线程按新配置重同步全部配置群的 QQ 快捷面板（全量按钮即时出现/消失），无需 /hbkrg reload 或重启；机器人未连接时静默跳过（连接恢复后启动同步按最新配置重建）。
> 门禁 verify_jar_1751（43 项）+ 冒烟 smoke_1751（34 项）全绿；config-version 保持 43 无新增键。
> **fa 版（Fabric）入库主线**：server-Fabric 模块（1.7.4.1 状态）移入本仓库统一保存，**默认不进 Gradle 构建、仅用户明确要求时更新**（见 server-Fabric/README.md）；官网 Fabric 卡片改「主系已测试版本 / 支持版本」口径，独立源码包下线（源码包不再放官网）。

### v1.7.5 更新日志（菜单按钮 / 点击即执行与真根因修复 / AI管理与黑名单按钮改版 / 全量总开关 / 模板自动升级）

> **菜单按钮（/菜单 替换 /帮助）**：
>
> - **全部命令按钮一行一个、分页展示**——发送 /菜单 输出全部可用命令的按钮键盘：命令按钮每行一个（键盘上限 5 行 = 4 个命令 + 1 行翻页按钮），超过一页点「下一页 / 上一页」继续翻；按钮可见性与 QQ 快捷面板同一套开关（commands 段 / QQ 绑定 / 签到 / 经济 / AI / 集群），关闭的功能按钮同步消失；键盘发送失败回退纯文本命令清单（menu.md 头部文案 + 命令一行一个）。
> - **按钮按命令分流（回调点击即执行 / 指令复制进输入栏）**——群聊里「指令按钮」的自动发送（enter）官方明确**仅单聊可用**，群聊点击指令按钮只会把 @机器人 + 命令填进输入框等用户手动发送（此前菜单按钮全部表现为复制到输入栏的根因）。现按命令分流：无参数命令（查在线 / 查性能 / 玩家名片 / 排行榜 / 签到 / 全量 / AI管理 / 切换服务器 / 重新绑定 / 黑名单 / 解除黑名单等）用**回调按钮**（点击 → 机器人收到互动事件 → 以点击者身份执行命令 → 群里直接收到结果）；需补参数的命令（绑定 / 发信息 / 执行命令 / 执行 / 管理员执行）用**指令按钮**（点击复制进输入栏，补全后发送——这类命令点回调只能得到一句用法提示，不如直接填进输入框）。命令执行沿用与手打命令完全一致的门禁（管理员校验 / 功能开关 / 群白名单 / 多服务器路由）。
>
> **修复**：
>
> - **点击回调按钮 QQ 显示「操作成功」但机器人没有反应**——互动回应已发出（QQ 显示成功），但命令从未执行：真根因是以点击者身份执行命令的合成事件只写了 group_openid 字段，而 SDK 的 getGroupOpenId() 实际读 metadata 的 **group_id**——取出 null 后被群白名单校验拦截（解除黑名单可用是因为它走独立流程不进命令分发）。现双字段齐写补齐标识；命令回复也修复：合成事件无真实消息 id，现复用本群最近一条未过期真实消息（RecentGroupMessages 登记，4 分钟窗口）走**被动回复**（与手打命令一致，不受主动消息配额限制），群内长时间无消息时自动回退主动消息；msg_seq 经 ReplySeqGuard 分配新基数防平台去重拒收。
> - **按按钮后 QQ 弹「第三方连接失败」（机器人正常执行了操作）**——官方要求消息按钮互动 3 秒内 PUT /interactions/{id} 回应，超时客户端 loading 到超时。真根因：SDK 的 HTTP 代理层构建请求时只处理 POST 注解，对声明 PUT 的互动回应接口既不设请求方法也不携带请求体——实际发出**无 body 的 GET**，被平台 405 拒绝；且代理层对 4xx/5xx 只记日志不抛异常，回应从未真正送达而调用方毫无感知（快慢无关，该路径从未成功过）。现新增 InteractionAcker 绕开 SDK 代理直发标准 PUT（鉴权与消息发送同源、token 自动续期，2xx 才算送达）；帧层快速路径（WssDiagnostics 收帧第一时间转投专用线程先回应后操作，不受命令线程池排队影响）与 InterActionListener 兜底路径统一改走直发。
> - **模组版更新检查一直提示发现 1.7.4.x 新版本**——NeoForge 主类内部版本号常量（MOD_VERSION）漏升，与官网版本文件比较永远判为有新版；现与插件版本完全一致。
> - **更新检查的更新日志只显示当前新版本内容**——官网 version.json 的 changelog 数组只含本次新版本条目，不再携带历史版本记录。
>
> **全量转发改为总开关**：
>
> - **features.full-amount 语义变更**——从「默认值 + 按群独立记忆」改为**总开关**：对 bot.groups 里全部群统一生效；/全量 命令直接切换总配置并写回 config.yml（注释保留，改完即时生效；写失败如实提示）。
> - **群级独立开关删除**——command-state.ini 的 [full-forwarding] 段不再读取（随下次保存自然消失），/全量 不再按群记忆；旧版本升上来自动适用无需改动。
> - **按钮联动**——总开关关闭时 /菜单 按钮键盘与 QQ 快捷面板的全量按钮同步隐藏（管理员仍可手动发 /全量 开启，开启后按钮回来）。
>
> **AI 管理与黑名单**：
>
> - **/AI管理 命令合并**——原「/AI对话上下文 开|关」与「/清除当前上下文」两条命令合并为 /AI管理（支持参数 开|关|清除）；发送 /AI管理 回复当前状态并弹出三个回调按钮（一行一个）：开启上下文 / 关闭上下文 / 清除上下文，点击即以点击者身份执行。AI 功能（ai.enabled）关闭时该命令同步关闭（ai-manage-disabled 模板）；QQ 快捷面板两条 AI 按钮同步合并。
> - **/黑名单 与 /解除黑名单 统一按钮清单**——两条命令不带参数时输出同一张按钮清单：每个条目一行一个「解除」按钮（竖排，顺序与清单一致；超过 5 条自动换网格排布保证人人有按钮），点击即移出；也可艾特对方发送命令解除。消息按钮样式统一蓝色线框（style 1）。
>
> **模板自动升级**：
>
> - **默认模板内容演进机制**——模板文件首次释放后不覆盖用户修改，导致历史版本的默认文案改动（黑名单解除提示、AI 状态文案、菜单头部）从未到达老安装。升级表扩展为「历代旧默认 → 新默认」多版收敛：磁盘文件内容仍是某一版旧默认时自动刷新为新默认，自定义内容一律不动（幂等）。本轮收敛：menu（历代讲解版与纯标题版 → 分页标题 + 版本行）、ai-context-usage（旧命令名版本与旧提示句版本 → 纯状态行）、unblacklist-list（历代三版 → 命令在前「发送 /解除黑名单 @对应的人 解除；也可以点击下方对应的按钮解除」）、full-amount-toggled（群级旧默认 → 总开关口径）。
>
> **其它**：
>
> - **官网与源码注释清理**——移除全部版本更新轮次与「（X.X 新增）」类版本标注字段（85 个文件）；官网支持插件卡片删除 PlaceholderAPI 说明字段；模组版支持区间表述改为「MC 1.20.4，1.20.6，1.21.x，Java 21」。
> - **配置迁移（config-version 40 → 43）**——commands.帮助 → commands.菜单、commands.AI对话上下文 + commands.清除当前上下文 → commands.AI管理（开关值自动迁移）、messages.help → messages.menu；新增模板 menu 与 ai-manage-disabled；升级自动补齐与迁移，旧配置无需改动（43 版触发配置重建，命令注释同步刷新为按钮交互与全量总开关口径）。

### v1.7.4.1 更新日志（@其他用户 + 指令不再误触发 / 服务器开关消息重做）

> **1.7.4.1 （2026-11-09，播报文案 + 180 秒重启判定）**：
>
> **默认播报文案去表情**——server-notify.shutdown.message 默认改为
> `[状态]\n服务器已正常关闭`（去 `(╯︵╰,)`），server-notify.crash.message
> 默认改为 `[状态]\n服务器....`（去 `༽◺_◿༼`）；历史默认文案（第三轮初始版 /
> 第六轮带表情版 / 第六轮误写版 / 第七轮颜文字修正版）升级自动收敛，
> 自改文案不动。
>
> **180 秒重启判定窗口**（用户口径「180 秒内再次开机则判断为重启，可配置
> 文件修改」）——恢复 server-notify.restart-window 键（默认 180 秒，自废弃
> 清单移除）：上次正常关闭后 180 秒内再次开机判定为「重启」，发
> `[状态]\n服务器重启完毕，已正常运行(o‿∩)`（restart 段语义改为重启通知）；
> 超过窗口再开机按普通开机处理，发 `[状态]\n服务器已开启！！(≧∇≦)/`
> （新增 server-notify.start 段，第七轮「不限间隔一律发开启通知」的行为
> 保留，只是窗口内文案分流为重启版）；窗口配 0 = 不判定重启一律按普通
> 开机；首次安装不发送、插件重载不误发保持不变。
>
> **修复 server-notify 配置不生效的遗留问题**——1.7.4 第三轮引入该功能时
> 双端主类（KERONGSpigot / KERONGNeoForge）都未覆写 server-notify 系列
> getter，运行时一直走 ConfigProvider 接口硬编码默认值（config.yml 里改
> 文案 / 开关不生效，只随版本默认值变）；本轮补上两端委托到共用
> ConfigManager，配置文件真正生效。配置版本 39 → 40。
>
> **第一轮（2026-11-09，一项修复）：修复「@QQ用户 /查在线」这类消息误触发
> 机器人回复**——群里 @ 某位成员再跟指令（如「@张三 /查在线」「@张三 查信息」）
> 本是成员间的对话，旧版把消息里的 @ 占位片段无差别剥掉后照样命中命令，
> 机器人误插嘴。现在按 @ 对象分流：@机器人（GROUP_AT 事件标记 / mentions
> 数组里的机器人 / 文本 <@ 片段三通道任一命中）时行为不变（「@机器人
> /查在线」照常执行，1.7.4 特性保持）；只 @ 其他成员时保留消息里的 @
> 占位片段不剥——命令匹配自然失败，纯数字消息也不再触发自动绑定与
> 多玩家选择确认；消息转发到游戏不受影响（转发链路用原始内容与
> mentions 数组还原昵称）。

### v1.7.4 更新日志（QQ 多玩家绑定 / 扫码登录 / 指令改名 / 死亡播报 / 按钮交互 / 多服务器集群 / 服务器开关消息 / 群自动绑定 / 旧名兜底下线 / 查信息反查）

> 1.7.4（七项）：**QQ 多玩家绑定**——新增配置 qq-bind.max-players-per-qq（默认 1 =
> 与旧版单绑定一致，只能填等于或大于 1 的整数，填 0 / 负数按 1 处理）；调大后
> 一个 QQ 可绑定多个玩家，群里用玩家名片 / 查信息 / 重新绑定 / 签到这类
> 需要找到「对应玩家」的指令时机器人先列出名下全部玩家让用户**点击按钮选择**
> （旧版 QQ 客户端不显示按钮时也可回复数字序号，2 分钟内有效；选择确认拦截在 AI 对话
> 之前，@机器人 发数字不会判为 AI 对话）；已达上限时绑定码保留，解绑后重发
> 同一码仍可绑定；拉黑 QQ 时名下全部绑定玩家一并解绑踢出；消息模板新增
> bind-limit / select-player / select-invalid 三条。
>
> **修复未开启 AI 功能时快捷面板仍出现 AI 指令按钮**——ai.enabled 未开启时
> 「AI对话上下文」「清除当前上下文」不再出现在面板（当版起，后续已合并为 /AI管理；旧版未接开关，未配置
> AI 的服务器面板里也摆着两条不可用的 AI 指令）。
>
> **修复 QQ 绑定关闭时签到命令仍可用**——签到建立在 QQ-玩家绑定关系之上
> （签到天数 / 奖励都记在绑定的玩家档案里），绑定总开关 qq-bind.enabled 关闭
> 时签到命令与面板按钮一并关闭（旧版只看签到自己的开关）。
>
> **移除旧命令 /金币榜**——1.6.2 已更名 /财富榜，别名保留至今彻底退役；
> 帮助模板 / 配置注释 / 官网同步清理，命令只保留「财富榜」一个入口。
>
> **查在线多页图片每页重新抽背景图**——img/ 自定义背景模式下人数多自动
> 分多张图片时每一页重新随机抽一张（旧版整组共用同一张）；在线排行榜 /
> 财富榜本就每页独立抽图；内置背景观感不变，插件版 / 模组版统一生效。
>
> **新增控制台 QQ 配置引导二维码**——启动未配置机器人凭据时打印官网教程
> 页二维码（自包含 QR 编码器，无新增依赖），手机 QQ 扫码直达；/hbkrg qr
> 随时重显。
>
> —— 以下为 更新（2026-11-08，同版本号直接覆盖发布）——
>
> **新增：QQ 机器人扫码登录**——启动未配置 bot.app-id / bot.secret 时自动
> 进入扫码登录：**启动约 30 秒后**（等启动日志刷完）在控制台打印二维码
> 与**扫码链接**（手机 QQ 扫码或复制链接打开确认），授权后 AppID / Secret
> 经 AES-256-GCM 解密自动写入 config.yml 并自动连接机器人，无需手动改
> 文件；二维码过期**自动刷新重发新码**（每次会话自动刷新上限 3 次，超过后
> 停止，可用 /hbkrg qr 手动重新发起）；/hbkrg qr 随时手动发起，**已配置时
> 扫码成功后替换现有凭据并以新凭据重连**（换号 / 重新授权无需改文件重启）。
> 授权链路（create_bind_task / poll_bind_result / connect.html）参考
> HuHoBot（github.com/HuHoBot/PenguinAgent）。
>
> **指令改名**——「查询Open ID」更名为「查信息」（查自己的 / 群的 OpenId，
> 配置 bot.groups 用；旧名及大小写变体保留为隐藏别名）；原「查信息」玩家
> 统计卡片更名为「玩家名片」（快捷面板 / 帮助（现 /菜单）/ 配置注释同步更名）。
>
> **新增：玩家死亡播报**——player-events.death（**默认关闭**）：开启后玩家
> 死亡向群播报；占位符与 HuHoBot 一致——{name} / {player} / {server} /
> {platform} 之外另有 {message} 自动中文死亡描述（如「Steve 被苦力怕杀死
> 了」）与 {killer} 击杀者名（环境死亡为「未知」）；插件版 / 模组版统一生效。
>
> **按钮交互**——多玩家绑定的选择消息与 /解除黑名单 的黑名单清单消息自带
> **可点击按钮**（内联键盘），点击即完成选择 / 解除（旧版 QQ 客户端不显示
> 按钮时仍可回复数字序号；@成员 解除路径保留）；互动事件必须回应的口径与
> 键盘构建参考 HuHoBot（UnbindConfirmation）。配置版本 35 保持（新增
> player-events.death 两键升级自动补齐）。


> **1.7.4 （2026-11-08，五项）**：
>
> **多服务器集群**——多台服务器共用同一个 QQ 机器人（相同 AppID）时，在各服
> config.yml 的 bot.cluster 段配置成员列表（name = 本服按钮显示名，
> members = 全部成员、各服必须完全一致）：群里执行命令先弹出「选择服务器」
> 按钮（按钮名就是对应的服务器名），按下后该群的命令、聊天转发、进出服 /
> 死亡播报都由所选服务器处理（互动事件广播到达，每台实例同步记录群选择）；
> 群未选择时普通聊天按群 OpenId 哈希确定性路由到默认服务器，命令由按
> msg_id 哈希选出的仲裁实例弹选择按钮（多台实例独立计算结果一致，不会
> 重复弹窗）；新增 /切换服务器 指令（commands.切换服务器 开关 + QQ 快捷
> 面板按钮同步，仅集群模式显示），已选服务器带「当前」标记；选择状态持久化
> cluster-selection.yml 重启不丢；未配置（成员少于 2 个或不含本服）时全部
> 集群逻辑旁路，单服行为零变化。
>
> **服务器开关消息 server-notify 段（默认开启）**——服务器正常关闭发
> 「[状态] 服务器已正常关闭」、上次正常关闭后 180 秒内（restart-window
> 可配）再次开机判定为重启发「[状态] 服务器重启完毕，已正常运行(o‿∩)」、
> 超过窗口再开机按普通开机发「[状态] 服务器已开启！！(≧∇≦)/」、上次
> 未正常收尾（崩溃 / kill -9 / 断电）下次启动补发「[状态] 服务器....」
> （四条默认文案 [状态] 前缀换行排版，1.7.4.1 起去表情，历史默认文案
> 升级自动收敛，自改文案不动）；状态文件跨进程记录上次运行如何
> 结束（clean 标记 + 停止时间 + JVM 启动时间，插件重载与真实关服可区分，
> 重载不误发）；四类通知独立开关与文案（{server} / {platform} 占位符）；
> 启动侧通知由守护线程等 QQ 鉴权就绪后发送（最多 60 秒，失败重试 3 次）；
> 关服消息同步直发（不走发送队列，避免关服时队列已停）。第三轮参考
> HuHoBot 的 server-notify 段引入；第七轮删除重启时间窗口；1.7.4.1
> 恢复 180 秒重启判定窗口并把重启 / 普通开机文案分开（同轮修复
> 双端主类未接线 getter 导致配置不生效的遗留问题），首次安装不发送。
>
> **群自动绑定**——bot.groups 留空（未填写群 ID）时，机器人拉进群后群里
> 任意互动消息（命令 / 聊天均可）自动把该群 OpenId 写入 bot.groups 白名单、
> 保存并重载配置（含 QQ 快捷面板补同步），无需手动抄 ID、无需重启；绑定
> 第一个群后其余群不再自动加入（要加别的群自行追加或清空列表让新群先
> 互动）；/hbkrg reload 重置自动绑定标记。
>
> **旧版指令兜底下线**——/查询open ID 及其 8 个大小写变体不再是 /查信息
> 的隐藏别名（@Commands 注解与 COMMAND_ALIASES 映射全部移除，群白名单
> 放行不再做「查询open」前缀匹配），指令只认现名；旧配置里写死的
> commands.查询open ID 系开关键进入废弃键清单自动清理。
>
> **教程二维码与教程链接输出移除**——扫码登录连续过期 / 失败时不再回落
> 打印官网教程二维码与教程链接（改为提示稍后用 /hbkrg qr 重试）；
> /hbkrg qr 在凭据已配置时仅提示当前凭据状态（不再打印教程二维码）。
>
> **1.7.4 （2026-11-08，四项）**：
>
> **新增查信息反查**——`/查信息 玩家名` 反查该玩家绑定的 QQ 账号（群昵称）
> 与该 QQ 名下绑定的**全部玩家**（多绑定时同时列出，不弹选择）；参数分派
> 先按玩家名匹配（内存索引精确匹配 + 扫盘 playerName 字段兜底），未命中再
> 按原路径 OpenId 反查；QQ 号（OpenId）行**全员可见**（第五轮起不再限
> 管理员；OpenId 反查路径仍保留管理员口径）；新消息模板 player-lookup.md。
>
> **反查多绑定全显示**——`/查信息 <OpenId>` 与 `/查信息 @成员` 的反查结果
> 名下绑定多个玩家时全部列出（旧版弹数字/按钮选择后只显示选中的一个）；
> 玩家名片 @对方查询的多绑定按钮选择保持不变（点击按钮或回复数字选玩家）。
>
> **副标题框默认灰度改为 106**——render.subtitle-card-gray 默认 80 → 106
> （与项目卡 item-card-gray 相同）；历史默认 40 / 56 / 80 升级自动收敛，
> 自改值不动；config-version 36 → 37。
>
> **配置注释与官网精简**——双端 config.yml 新增键注释精简（集群 / 死亡
> 播报 / 开关消息 / 多绑定等段落），全部去掉版本标注字段；官网教程
> server-notify 三条合并为一条、命令卡片查信息行更新反查用法、进出服
> 播报节结构修复；version.json 与官网更新日志 1.7.4 条目重组为精简版。
>
> **1.7.4 （2026-11-08，三项）**：
>
> **QQ 号行全员可见**——`/查信息 玩家名` 反查结果的 QQ(OpenId) 行不再限
> 管理员，普通群成员同样可见（方便核实玩家与账号的对应关系；OpenId
> 反查 `/查信息 <OpenId>` / @成员 路径仍保留管理员口径——OpenId 是
> admin.openids 的配置凭证）。
>
> **二维码启动显示与自动刷新上限**——未配置凭据时二维码**延时约 30 秒**
> 显示（等启动日志刷完，不再被刷屏淹没；不依赖 ServerLoadEvent /
> ServerStartedEvent——魔改核心可能移除这些事件，固定延时不挑核心）；
> 每次会话自动刷新上限 6 → **3 次**，
> 超过后停止自动刷新，可用 /hbkrg qr 手动重新发起（重新发起后计数重置）。
>
> **已配置时手动扫码替换凭据**——/hbkrg qr 在凭据已配置时同样可用：扫码
> 成功后关闭旧凭据连接，新 AppID / Secret 写入 config.yml 并以新凭据重连
> （换号 / 凭据失效重新授权无需手动改文件或重启服务器）。
>
> **1.7.4 （2026-11-08，播报文案）**：
>
> **服务器开关消息默认文案换新**——server-notify 三条 message 默认值改为
> `[状态]\n服务器已正常关闭 (╯︵╰,)` / `[状态]\n服务器已开启！！(≧∇≦)/` /
> `[状态]\n服务器....༽◺_◿༼`（带 [状态] 前缀换行排版）；历史默认文案
> （服务器已正常关闭 / 服务器已重启完成 / 服务器意外关闭……）升级自动收敛，
> 自改文案不动；配置版本 37 → 38。同轮复核：config.yml 注释与官网已无
> HuHoBot 参考字样（第四轮精简时已清理，git 源码内致意保留）。
>
> **1.7.4 （2026-11-08，颜文字修正 + 重启时间窗口删除）**：
>
> **意外关闭默认文案颜文字修正**——第六轮默认文案里的颜文字误带「轨迹」
> 二字，本轮改为纯颜文字 `[状态]\n服务器....༽◺_◿༼`（去「轨迹」二字）；
> 历史默认文案（含第六轮误写版）升级自动收敛，自改文案不动。
>
> **重启时间窗口删除**——旧版 server-notify.restart-window（默认 180 秒）：
> 上次正常关闭后超过窗口时长再启动不发送任何通知（当作普通开机静默）；
> 该机制整体删除——上次正常关闭后再启动不论隔多久一律发「服务器已开启」
> 通知（插件重载 / 手动停用的收尾不带停止时间，不会误发；首次安装无状态
> 记录不发送）；restart-window 键进废弃清单自动清理，配置版本 38 → 39。

### v1.7.3.1 更新日志（motd 展示人数修复 / 副标题小标签回退 1.7.0 固定灰 / 副标题框默认灰度 80 / 第四次覆盖：查在线多页每页重新抽背景）

> **查在线多页图片每页重新抽背景图**（用户口径「多页改为
> 重新抽图片」）：自定义图片背景本来就是随机抽（img/ 全部候选里
> ThreadLocalRandom 均匀抽取），在线排行榜 / 财富榜分页循环里每页各调
> 一次——每页独立抽；唯独查在线在渲染前只抽一次、整组页面共用同一张
> 背景（历史设计「保持视觉统一」）。现改为一致行为：OnlineListData
> 新增 backgroundProvider 每页背景提供器，renderSingle 每渲染一页按
> 本页画布高度独立重新抽一张（img/ 自定义随机背景下第 2 页起换图，
> 冒烟实测两图池 24 轮 11 轮两页不同 ≈ 均匀随机期望）；provider 为
> null 时回退旧 background 字段——内置背景与单页场景观感零变化，
> 双端统一生效。无新增配置键（config-version 保持 34）。
>
> **修复 motd 展示人数不生效**（用户口径「修复配置
> 文件写的是 motd，可展示的人数是服务器真实人数的问题」）：1.6.9.3
> 的 motd 捕获机制（Spigot ServerListPingEvent MONITOR 记
> event.maxPlayers）三处硬伤——① NeoForge 端无对应事件，配置写
> motd 也恒显示真实值；② 只捕获最大人数，在线人数仍是真实值；
> ③ 假人数插件用改包（ProtocolLib 等）实现时事件里读不到修改后的
> 值。本轮机制重做：MotdDisplayTracker 改**本机 SLP 自查询**——
> render.performance.max-players-source = motd 时（60 秒节流）对
> 127.0.0.1:<本服端口> 发一次 Minecraft 服务器列表 ping，解析
> players.online / players.max（客户端在服务器列表看到的最终展示
> 值），**人数 N 与最大 M 成对切换**，卡底注明「MOTD 展示值」，
> 查不到回退真实值，**双端统一生效**；端口注入 Spigot 端
> Bukkit.getPort()、NF 端 NeoPortReader 三重策略（连接 channel
> 反射 → 专用服属性 → server.properties 文件）；无新增配置键
> （config-version 保持 34）。事件监听路径整体移除。
>
> （同版本号直接覆盖，两项）：**副标题灰色小标签
> 回退 1.7.0 查在线同款固定灰**——的自适应双色与
> 1.7.3.1 初版的连续对比度配色（按背景亮度自动切换 / 同色相等比
> 压暗）整体移除，恢复固定灰蓝 0x9FB3C8 + 22px 常规字重，观感与
> 1.7.0 查在线状态栏一致，不随背景变化（用户口径「不要现在的
> 花里胡哨」）；查信息「玩家名称」标签同步回固定色。**副标题框
> 默认灰度改为 80**——旧默认 106 与项目卡相同、底色过重，图片
> 信息密集（如排行榜）被缩小查看时副标题小灰字不清爽（用户口径
> 「把副标题默认灰度改为 80」）；80 与标题框 title-card-gray
> 相同，回归 1.7.0 轻卡观感；历史默认 40 / 56 / 106 升级自动收敛
> （自改值不动）。config-version 33 → 34。

### v1.7.3 更新日志（标题卡全宽化与内边距 / 徽标灰度与综合状态 / 副标题条与渲染耗时 / 自定义渲染线程 / 排行榜分页配置 / 今日在线跨天修复 / 间距与展示玩家 / 顶边距 / TOP x 与自适应配色）

> 1.7.3（15 项）：**标题卡全宽化**——查在线 / 在线排行榜 / 财富榜 /
> 查性能的顶部标题区，旧版标题文字直接画在背景上：没有卡片背后的
> 模糊、看不出卡片边缘，灰度也只作用于右侧的小方框（人数卡 / 统计
> 卡 / 时间卡）；现改为整块全宽标题卡——背景模糊 + 标题框黑度 +
> 圆角边缘一次到位，与查信息顶部欢迎区同款。**标题内边距**——三张
> 列表卡的眉题 / 主标题距卡左缘仅 4~8px（过于贴边），对齐查信息
> 欢迎面板的 24~28px 标准。**右上角小方框（徽标卡）**——灰度永远
> 比标题框深一点（标题灰度 +36 随配置联动，旧版同灰度叠加视觉
> 融合看不出边界）；查性能的更新时间卡改为「综合状态」：TPS /
> MSPT / 内存 / CPU 四项各评三级取最差定级（不含人数），绿 / 黄 /
> 红语义色展示运行良好 / 轻度负载 / 负载过高。**副标题灰度**——新增
> render.subtitle-card-gray（默认 56，明显低于标题框 80 与项目
> 卡片 106；初版 40 太浅看不出卡片底色，升级时旧默认自动收敛，
> 用户自改值不动），作用于查信息玩家名称项与五张卡片的副标题条；
> 查信息玩家名称项旧版硬编码半透明白，改灰度配置调不动——1.7.3
> 起可调。**副标题条与渲染耗时**——五张卡片副标题条为「服务器 /
> 更新时间 / 第三格」三张小卡：查信息 / 查在线 / 查性能的第三格为
> 「渲染耗时」，排行榜（含财富榜）的第三格为「展示玩家」（显示
> TOP x：本榜实际展示 min(统计玩家数, 显示上限) 名，如 TOP 8；覆盖
> 版四轮起 TOP 在前，旧 xTOP 废弃）；
> 性能监控原本显示在标题下方的服务器名小字移除，改由副标题条展示
>（config.yml 的 serverName 注释同步说明其显示位置）；渲染耗时展示
> 从开始渲染到本图全部面板绘制完成的毫秒数（绘制完成后补画，非从
> 接收指令起算，取数 / 排队 / 冷却判断不计入）；性能卡副标题条与
> 标题框 / 指标网格容器上下等距（旧版与容器只隔 4px，补偿后两侧均
> 18px），查信息四张卡间距统一 20px。**自定义图片渲染线程**——
> render.custom-render-threads 段：enabled 开关（默认 false = 自动
> 模式：渲染池 CPU 核数一半 1~4 线程、头像下载池 8 线程）+
> render-threads（渲染线程数 1-16）+ avatar-threads（头像下载线程数
> 1-16）；⚠ 配置注释明确警告：渲染线程数越大 CPU 争抢越强，核数
> 少的服务器可能影响游戏 tick，不建议超过物理核数一半；线程池首次
> 渲染时创建，修改需重启生效。**排行榜单页上限配置**——
> leaderboard.page-size（全局：在线排行榜 / 财富榜共用，默认 20，
> 1-100），超出自动分多张图片发送（旧版硬编码 15 行）。**今日在线
> 跨天修复**——玩家全天未上线时，磁盘存档里的 todaySeconds 停留在
> 最后一次上线的日期，查信息照常展示旧日期的「今日在线时长」；
> 现在查询快照按当前北京日期归零（存档不动，下次上线正常重新
> 累计）。**字体子集补字**——内置字体子集缺「渲」字（历史上图片
> 从未上过该字），从完整字体重新子集化补齐（3889 → 3890 字符），
> 「渲染耗时」四字完整显示。**标题框上边缘间距**——
> 三张列表卡标题区 150 → 164px、眉题基线 38 → 46、主标题基线
> 108 → 118，眉题视觉顶边距约 18 → 26px（用户反馈一轮后仍偏贴
> 边）。**徽标卡四周间距**——右上角小方框与标题框的
> 上 / 右 / 下留 14px 可见间距（旧版上 / 下 8px、右侧 0px 与标题框
> 齐平，看不出内嵌层次；标题区加高后徽标卡尺寸不减）。
> **排行榜展示玩家格**——排行榜副标题第三格由「渲染
> 耗时」改为「展示玩家」（显示 TOP x），渲染计时补画逻辑从排行榜
> 渲染器移除（查信息 / 查在线 / 查性能保留）。**主标题
> 框顶边距对齐查信息最上框**——三张列表卡标题区 164 → 182px、眉题
> 基线 46 → 64、主标题基线 118 → 136，眉题视觉顶边距 27 → 45px
> （像素实测与查信息欢迎面板一致；+18 全部给顶部，底边距 42px 与
> 眉题→主标题间距不变；副标题框零改动——用户口径：间距调的是主
> 标题框，副标题框一切正常）。**展示玩家格式 TOP x
> **——xTOP → TOP x（TOP 在前，如 TOP 8；旧 xTOP 废弃）。
> **副标题小标签自适应配色**——三轮纯调深在浅色背景
> 下仍看不清，四轮改近白 + 加粗 + 八向描边被用户反馈「不美观、太
> 突兀」，五轮根治：卡体绘制前采样画布底色亮度（× 副标题灰度折
> 算），亮卡自动切深蓝灰 0x5C7288、深卡用柔和浅蓝灰 0xB8C8D8，
> 字号 22 → 20px 常规字重、描边机制整个移除——浅色自定义背景下
> 清晰可读，深色卡上柔和不突兀；五张卡片副标题条标签统一走
> InfoCardRenderer.drawSubLabel 共享入口（服务器 / 更新时间 /
> 渲染耗时 / 展示玩家），眉题 / 徽标标签 / 行内数值等其他标签色
> 不变。config-version
> 30 → 32（新增五键：render.subtitle-card-gray / leaderboard.page-
> size / render.custom-render-threads 三键；只加新键 + 默认值，旧
> 默认 subtitle 40 一次性收敛为 56，其余旧值一律保留；四五轮无配
> 置变更）。

### v1.7.2 更新日志（删 git 镜像 / 头像超时 / 执行命令两修复 / 注释保留保存 / 标题框灰度 / 签到经济检测）

> 1.7.2（12 项）：**删除 git 图片包镜像下载线路**——下载源只保留官网
> https://kerong.xin/penguin/bpng/ 单一线路（gh-proxy raw 与直连 raw
> 双镜像删除），git 仓库不再背负 58MB 图片（bpng/ 目录移出仓库并加
> .gitignore 排除）。**图片包列表动态化**——官网 manifest.json 每包
> 记录 count（文件数）与 bytes（总字节数），插件拉清单后动态渲染
> 张数与体积；旧清单无这两个字段时自动按 files 数组统计（向后兼容）。
> **头像获取超时修复**——读超时延长到 25 秒（连接超时保持 5 秒；流式
> 下载期间计时不断重置，只影响真正断流的连接），任一线路读超时后本
> 轮渲染内立即换下一个头像源重试（全部失败且属超时型时对两条快线路
> 再补一轮），超时型失败不写 60 秒冷却（下次查询立即重试）；批量获取
> 并发重做——8 线程共享池并行 + 12 秒渲染等待预算，超预算的玩家本
> 轮画占位块先回复，但其下载任务不中断：后台完成后进缓存，下一轮查
> 询即显示真实头像（旧版 8 秒预算到点会切断读到一半的下载，已下载字
> 节全部作废；另有迟到硬上限兜底取消防慢源占满线程池）。**/执行命令
> 双修复**——①返回噪音：Spigot / 混合端命令改派发给自定义
> CommandSender、NeoForge 端改用包装的 CommandSourceStack（withSource
> 收集命令反馈），只有该 Sender 收到的行才进返回，命令无 Sender 输出
> 时才回退到窗口内日志（附 [MediaSource] / [Not Secure] 噪音前缀黑名
> 单兜底），控制台里与命令无关的周期性日志不再混进 QQ 回复；②控制台
> 记录：改为自定义 Sender 后命令输出只进了 QQ 回复、服务器侧什么都看
> 不到——现在命令本身与每行输出都以 [QQ 远程命令] 前缀同步转发控制台
> 与 latest.log（该前缀已入噪音黑名单，不会经回退通道再混进 QQ 回复）。
> **config.yml 注释保留保存**——旧版保存配置走整树重写，NeoForge 端
> bpngsz 一键切换 / 配置升级补齐后文件里注释全部丢失（剥成光杆键值，
> 按注释找配置无从下手）；现改为以磁盘现文本为底的差分合并，只重写
> 有差异的行，注释与段落结构原样保留（差分校验不通过时退回旧写出方
> 式，数据不丢）。**标题框灰度接线**——四张卡片（查信息 / 查在线 /
> 在线排行榜 / 查性能）顶部标题区旧版硬编码半透明浅色，改
> render.title-card-gray 不生效（视觉上恒为透明）；现统一改接该键，
> 默认 80 比项目卡片 106 略浅（升级时旧默认 96 自动收敛为 80，自行改过
> 的值不受影响）；项目卡片黑度（render.item-card-gray，默认 106）统一
> 收口全部列表容器（含查信息统计面板）；两个灰度均为 0-255 实时读取。**手动重连过程回显**——QQ 群里远程执行 /hbkrg chs
> 后，旧版只回一句「过程见控制台」；现在手动重连那一轮的关键里程碑
> （第 1 次 / 最后一次重试、成功、超时）同步发送到配置的 QQ 群，远程
> 操作不必盯控制台（自动重连不广播，不打扰群）。**签到奖品经济插件
> 检测**——新增 PlayerPoints 点券通道（qq-bind.checkin.points-reward，
> 按 UUID 持久、离线可发）与 CoinsEngine 备用金币通道（Vault 缺失时
> 启用）；所有通道发放后按「发放前后余额差值」校验到账，未到账在回
> 复中提示失败项（全部失败则回复签到失败可重试）；软依赖 + Class 探
> 测，插件未装时优雅跳过不报错。**图片下载功能开关**——
> image-download.enabled（默认开），关闭时 /hbkrg bpng 相关入口回复
> 「管理员已关闭图片下载功能」并中止（bpngsz 不受影响）。**QQ 绑定
> 验证文案**——验证消息写明「可以直接发送纯数字验证码：xxx」（/绑定
> 命令为备选），验证码无效的拦截提示精简为一句话。**配置注释精简与
> 升级体验**——config.yml 注释全文重写（删全部版本标注，表述更小白
> 友好）；配置升级不再生成 config.yml.bak 备份文件（重建先校验后落
> 盘，失败时旧文件不受影响）。config-version 28 → 30（新增四键，只加
> 新键 + 默认值，不做旧值迁移；注释结构随升级自动刷新）。

### v1.7.1 更新日志（背景图片包系统：bpng 下载 / bpngsz 一键切换）

> 1.7.1（3 项）：**背景图片包系统**——服务器里执行 /hbkrg bpng 查看
> 官网当前可下载的背景图片包（首个图片包 wl1「蔚蓝档案」，29 张超
> 高清背景图）；执行 /hbkrg bpng <包ID>（如 /hbkrg bpng wl1）自动
> 下载全部图片到数据目录 img/ 文件夹：逐张显示下载进度（序号 / 文件
> 名 / 大小），下载过程中再次执行同一命令或 /hbkrg bpng stop 可随时
> 中断，单张下载失败自动跳过不中断整包，已下载的文件重新执行时自动
> 跳过（断点续传），每张图片按清单 md5 校验完整性，落盘走临时文件
> 原子改名（半张图片不会进入渲染候选）；下载源三路回退：官网域名
> → git 仓库镜像（gh-proxy 中转，国内线路友好）→ git raw 直连（海外
> 线路），任一源可用即可完成下载；网络级失败的源连续三次后本次自动
> 降级。**一键切换自定义背景**——/hbkrg bpngsz yes 一键把全部五张
> 卡片（查信息 / 查在线 / 查性能 / 在线排行榜 / 财富榜）的背景切换
> 为 img/ 自定义图片，/hbkrg bpngsz no 一键恢复内置背景，改完配置
> 自动重载立即生效（img/ 没有图片时如实提醒，卡片自动回退内置背景）。
> **修复**——中断下载后中断标志残留导致后续图片包清单获取一直失败
> 的问题（标志随下载结束一并清除）。config-version 27 → 28（背景图
> 说明段补两命令用法，纯注释刷新）。
