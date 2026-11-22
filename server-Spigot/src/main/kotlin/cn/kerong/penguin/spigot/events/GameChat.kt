package cn.kerong.penguin.spigot.events

import cn.kerong.bot.QClient
import cn.kerong.bot.events.commands.BindCommands
import cn.kerong.bot.tools.PluginFileLog
import cn.kerong.penguin.spigot.commands.QqCommand
import cn.kerong.penguin.spigot.qqbind.AiChat
import cn.kerong.penguin.spigot.qqbind.QqBindManager
import cn.kerong.penguin.spigot.scheduler.FoliaCompat
import org.bukkit.Bukkit
import org.bukkit.OfflinePlayer
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.player.AsyncPlayerChatEvent
import org.bukkit.event.player.PlayerJoinEvent
import org.bukkit.event.player.PlayerLoginEvent
import org.bukkit.event.player.PlayerQuitEvent
import org.bukkit.plugin.Plugin
import java.util.UUID

/**
 * 游戏事件监听：
 * - 聊天转发到 QQ 群（含服务器内 AI 对话前缀）；
 * - 玩家进入/退出播报（进入时补发离线签到奖励）；
 * - 未绑定 QQ 的玩家登录时拒入并发绑定码（本地注入型假人连接豁免，1.7.5.8）；
 * - 抑制 Forge 网络日志刷屏。
 *
 * Bot SDK 日志接管统一在运行时初始化（initializeRuntime）中完成
 * （错误上控制台、其余写文件），此处不再重复重定向。
 */
class GameChat : Listener {
    internal companion object {
        @Volatile
        private var bindRegistered = false
        private var retryCount = 0
        private const val MAX_RETRIES = 8

        /**
         * Vault 入账（反射，避免编译期依赖）。
 * 入账目标改用 [resolveOfflinePlayer] 按真实玩家 UUID 解析
         * （Geyser/Floodgate 基岩玩家兼容，见该方法注释）。
 * 改经 EconomyRewardService.depositVaultVerified 发放——
         * 增加「发放前后余额差值」到账校验（签到奖励发放检测的补发链路）。
         */
        @JvmStatic
        fun depositToPlayer(playerName: String, amount: Double): Boolean =
            try {
                cn.kerong.penguin.spigot.qqbind.EconomyRewardService.depositVaultVerified(
                    playerName, amount, resolveOfflinePlayer(playerName)
                )
            } catch (_: Throwable) {
                false
            }

        /**
         * 解析金币入账目标 OfflinePlayer（1.5.7.2：Geyser-Spigot / Floodgate
         * 基岩版兼容）。
         *
         * 背景：装了 Geyser-Spigot + Floodgate 的服务器，基岩玩家 UUID 是
         * Floodgate UUID（00000000-0000-0009-…，由 XUID 派生，与名字无关），
         * 而 `Bukkit.getOfflinePlayer(名字)` 在玩家离线时返回的是“按名字派生的
         * 离线 UUID”（在线模式还会先查 Mojang 档案缓存，基岩名字必然查不到）
         * —— 两者不同，按名字入账会把金币发进一个“幽灵账户”（Vault 经济插件
         * 按 UUID 记账，玩家真实余额不变，钱凭空消失）。
         *
         * 解析顺序：
         * 1. 在线玩家（含基岩）精确匹配即本人（与旧版 getOfflinePlayer 内部
         *    第一步一致，行为不变）；
         * 2. 离线且已绑定 QQ：用绑定记录里存的 playerUuid（基岩玩家即
         *    Floodgate UUID）入账 —— Java 玩家两种 UUID 一致，结果不变；
         * 3. 离线且未绑定 / 旧记录无 UUID：沿用按名字解析（离线模式
         *    Java 玩家派生 UUID 即本人，与旧版行为一致）。
         */
        @JvmStatic
        fun resolveOfflinePlayer(playerName: String): OfflinePlayer {
            // 1) 在线（含基岩）：精确匹配即本人
            try {
                Bukkit.getPlayerExact(playerName)?.let { return it }
            } catch (_: Throwable) {
            }
            // 2) 已绑定：绑定记录中的真实玩家 UUID
            try {
                val uuidText = QqBindManager.getInstance().findPlayerUuidByName(playerName)
                if (!uuidText.isNullOrEmpty()) {
                    return Bukkit.getOfflinePlayer(UUID.fromString(uuidText))
                }
            } catch (_: Throwable) {
                // 绑定管理器未就绪 / UUID 文本损坏等：退回按名字解析
            }
            // 3) 未绑定或无 UUID 记录：按名字解析（旧版行为）
            return Bukkit.getOfflinePlayer(playerName)
        }

        /** 金额显示（整数去掉小数点）。 */
        @JvmStatic
        fun formatMoney(amount: Double): String =
            if (amount == amount.toLong().toDouble()) amount.toLong().toString() else amount.toString()
    }

    init {
        try {
            QqBindManager.getInstance()
        } catch (t: Throwable) {
            QqBindManager.logQuiet("QqBindManager 初始化失败: ${safeMessage(t)}")
        }
        suppressForgeNetworkLogs()
        tryRegisterBind()

        var plugin: Plugin? = Bukkit.getPluginManager().getPlugin("KERONGPenguin")
        if (plugin == null) {
            plugin = Bukkit.getPluginManager().getPlugin("KERONGPENGUIN")
        }
        if (plugin != null) {
            try {
                if (plugin is cn.kerong.penguin.spigot.KERONGSpigot) {
                    plugin.getCommand("qq")?.let { command ->
                        val qqCommand = QqCommand(plugin)
                        command.setExecutor(qqCommand)
                        command.setTabCompleter(qqCommand)
                        QqBindManager.logVerbose("[GameChat] /qq 服务器命令已注册")
                    }
                }
            } catch (t: Throwable) {
                QqBindManager.logQuiet("[GameChat] /qq 注册失败: ${safeMessage(t)}")
            }
            // 延迟补注册 /绑定 命令（等待 QQ 客户端启动）
 // 经 FoliaCompat 桥接（Folia 全局区域线程延迟）
            FoliaCompat.runSyncLater(plugin, 40L) {
                if (!bindRegistered) tryRegisterBind()
            }
            // 延迟检测经济插件（签到功能依赖）
            FoliaCompat.runSyncLater(plugin, 60L) { checkEconomyForCheckin() }
        }
    }

    /** 尝试向 QQ 客户端注册 /绑定 命令。 */
    @Synchronized
    private fun tryRegisterBind() {
        if (bindRegistered || retryCount >= MAX_RETRIES) return
        retryCount++
        try {
            QClient.registerCommand(BindCommands())
            bindRegistered = true
 // 注册例行信息仅写文件留档，不再刷控制台（用户需求）
            QqBindManager.logFileOnly("/绑定 命令已注册 (第 $retryCount 次尝试)")
        } catch (_: Throwable) {
        }
    }

    /**
     * 判定消息是否命中游戏内 AI 前缀触发（唤醒）：命中返回去前缀后的
     * 对话内容，未命中（AI 关闭 / 前缀不匹配 / 内容为空）返回 null。
     *
     * 纯判定无副作用——[onChatAiWake] 与 [onChat] 两个监听共用同一条件
     *（同一条消息在两个监听里判定结果必然一致，AI 触发消息不会漏进
     * 转发、普通消息不会误触发 AI）。
     */
    internal fun serverAiTriggerContent(message: String, manager: QqBindManager): String? {
        if (!manager.isServerAiEnabled || !manager.isAiEnabled) return null
        val prefix = manager.serverAiPrefix()
        if (prefix.isEmpty() || !message.lowercase().startsWith("$prefix ")) return null
        val content = message.substring(prefix.length + 1).trim()
        return content.ifEmpty { null }
    }

    /**
     * 游戏内 AI 唤醒监听（1.7.6.5 起独立拆出）：
     *
     * - **最早优先级（LOWEST）+ 不忽略已取消事件**——服务器装了格式化
     *   聊天插件 / 模组（CMI、VentureChat、Chatty 等会取消原生聊天事件、
     *   再自行广播格式化后的消息）时，旧版 `ignoreCancelled = true` 的
     *   单监听根本收不到事件，AI 唤醒消息识别不到；现在本监听在一切
     *   格式化插件动手之前拿到**原始消息**做前缀判定，被取消也能触发；
     * - 1.7.6.4 覆盖轮起不再取消聊天事件（玩家消息照常显示，异步取回
     *   AI 回复后追加广播），本监听只读不写不取消；
     * - 被其他插件取消（拦截发言）的消息仍会触发 AI——格式化插件的
     *   取消不代表消息没显示（它们取消后自行广播），拦截型插件取消
     *   的唤醒消息触发 AI 属可接受的边缘行为；
     * - AI 触发消息不转发 QQ 群（由 [onChat] 按同一判定跳过）。
     */
    @EventHandler(priority = EventPriority.LOWEST)
    fun onChatAiWake(event: AsyncPlayerChatEvent) {
        val manager = try {
            QqBindManager.getInstance()
        } catch (_: Throwable) {
            null
        } ?: return
        val content = serverAiTriggerContent(event.message, manager) ?: return
        val playerName = event.player.name
        val bukkitPlugin = Bukkit.getPluginManager().getPlugin("KERONGPenguin") ?: return
        FoliaCompat.runAsync(bukkitPlugin) {
            try {
                val reply = AiChat.chat(content, manager, "server", playerName)
                val outputPrefix = manager.serverAiOutputPrefix()
                FoliaCompat.runSync(bukkitPlugin) {
                    Bukkit.broadcastMessage("$outputPrefix $reply")
                }
            } catch (t: Throwable) {
                QqBindManager.logVerbose("[AI对话] 服务器调用失败: ${t.message}")
                val outputPrefix = manager.serverAiOutputPrefix()
                FoliaCompat.runSync(bukkitPlugin) {
                    Bukkit.broadcastMessage("$outputPrefix AI 对话失败: ${t.message}")
                }
            }
        }
    }

    /**
     * 聊天转发到 QQ 群（MONITOR 优先级 = 事件最终状态）：只在事件最终
     * 未被取消时转发（格式化插件取消后自行广播的消息维持 1.7.6.4 起的
     * 既有口径——不重复转发）；AI 触发消息不转发（与 [onChatAiWake]
     * 共用同一判定，见 [serverAiTriggerContent]）。
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun onChat(event: AsyncPlayerChatEvent) {
        val message = event.message
        val playerName = event.player.name
        val manager = try {
            QqBindManager.getInstance()
        } catch (_: Throwable) {
            null
        }
        if (manager != null && serverAiTriggerContent(message, manager) != null) return
        QClient.broadcastGameMessage(playerName, message)
    }

    /** 玩家进入：播报 + 补发离线签到奖励 + 未绑定新玩家建档后踢出。 */
    @EventHandler
    fun onPlayerJoin(event: PlayerJoinEvent) {
        val playerName = event.player.name
        val playerUuid = event.player.uniqueId.toString()
        QClient.broadcastPlayerJoin(playerName)
        val plugin = Bukkit.getPluginManager().getPlugin("KERONGPenguin") ?: return

 // 未绑定的新玩家在此踢出（登录期已放行，服务器已建档 UUID/
        // 玩家数据，之后在 QQ 群完成绑定即可正常进服）
        enforceJoinBinding(event.player)

        FoliaCompat.runAsync(plugin) {
            try {
                val manager = QqBindManager.getInstance()
                var quuid = manager.getQuuidByUuid(playerName, playerUuid)
                if (quuid.isNullOrEmpty()) {
                    // 兼容旧版：按纯玩家名查找
                    quuid = manager.getQuuid(playerName)
                }
                if (quuid.isNullOrEmpty()) return@runAsync

                // 补发离线签到奖励
                val pending = manager.takePendingCoins(quuid)
                if (pending > 0) {
 // 入账经桥接（Folia 全局区域线程，Vault 线程安全）
                    FoliaCompat.runSync(plugin) {
                        try {
                            val player = Bukkit.getPlayerExact(playerName)
                            if (player != null && player.isOnline) {
                                val ok = depositToPlayer(playerName, pending)
                                if (ok) {
                                    player.sendMessage("§a[签到奖励] 领取签到奖励 ${formatMoney(pending)} 金币")
                                } else {
                                    QqBindManager.logQuiet("[签到奖励] 给予玩家 $playerName 金币失败（Vault）")
                                }
                            }
                        } catch (t: Throwable) {
                            QqBindManager.logQuiet("[签到奖励] 玩家上线领取异常: ${safeMessage(t)}")
                        }
                    }
                }
            } catch (_: Throwable) {
            }
        }
    }

    /** 玩家退出：播报。 */
    @EventHandler
    fun onPlayerQuit(event: PlayerQuitEvent) {
        QClient.broadcastPlayerQuit(event.player.name)
    }

    /**
 * 未绑定 QQ 玩家登录拦截（双段策略，与 NeoForge 版同源）：
     * - 老玩家（服务器已有档案）→ 登录期直接拒入，绑定提示直接显示在
     *   “无法连接到服务器”界面（等价原版白名单/封禁提示的显示路径，
     *   不会被加入流程或“服务器连接失败”覆盖）；
     * - 新玩家（服务器还没建档案）→ 放行进入加入流程（服务器创建 UUID
     *   与玩家数据），加入事件里再踢出并展示绑定码（见 [enforceJoinBinding]，
     *   新玩家必须先建档否则绑定后进服无档案）。
     */
    @EventHandler(priority = EventPriority.LOW)
    fun onPlayerLogin(event: PlayerLoginEvent) {
        if (!bindRegistered) {
            tryRegisterBind()
        }
        val manager = try {
            QqBindManager.getInstance()
        } catch (_: Throwable) {
            return
        }
        if (!manager.isEnabled) return
 // 假人豁免（1.7.5.8）：假人插件（如 minecraft-fakeplayer）注入的玩家不经
 // 真实外网连接——登录地址为回环段（minecraft-fakeplayer 的 FakeChannel
 // 生成 127.x.x.x）或为空（进程内直接注入，无网络通道）；真实玩家永远来自
 // 外网地址，两者不会重叠（BungeeCord/Velocity 正确开启 IP 透传时玩家地址
 // 同样是真实外网 IP，不受影响）。绑定拦截对此类连接整体放行，否则假人会被
 // 当成未绑定玩家拒入，插件功能（性块加载/怪物生成等）直接失效
        if (isLocalFakeLogin(event)) return
        val playerName = event.player.name
        val playerUuid = event.player.uniqueId.toString()
        if (manager.isSkipped(playerName)) return

        // 确保绑定记录存在（UUID 机制，含旧数据迁移）
        manager.getOrCreateQuuidByUuid(playerName, playerUuid)
        if (manager.isBoundByUuid(playerName, playerUuid)) return

        if (hasServerPlayerData(event.player)) {
            // 老玩家：登录期拒入（断开界面直接显示绑定提示）
            val code = manager.generateCode(playerName, playerUuid)
            event.disallow(PlayerLoginEvent.Result.KICK_OTHER, manager.formatKickMessage(code, playerName))
        }
        // 新玩家：放行 → onPlayerJoin 的 enforceJoinBinding 拦截
    }

    /**
 * 服务器是否已有该玩家的档案（老玩家判定）：
     * usercache 有记录（hasPlayedBefore）或世界存档目录存在 playerdata/<uuid>.dat。
     * 两者任一成立即视为老玩家（usercache 被清理时文件判定兜底）。
     */
    private fun hasServerPlayerData(player: org.bukkit.entity.Player): Boolean {
        if (player.hasPlayedBefore()) return true
        return try {
            val world = Bukkit.getWorlds().firstOrNull() ?: return false
            java.io.File(world.worldFolder, "playerdata/${player.uniqueId}.dat").exists()
        } catch (_: Throwable) {
            false
        }
    }

    /**
     * 判断登录连接是否为本地注入型（假人插件，1.7.5.8）：
     * 登录地址为空（进程内注入，无网络通道）或回环地址（127.0.0.0/8，
     * minecraft-fakeplayer 的 FakeChannel 生成 127.x.x.x 地址）。
     * 真实玩家来自外网地址不会被误豁免；未解析地址（hostname 型，代理场景）
     * 按真实玩家处理保持拦截。
     */
    private fun isLocalFakeLogin(event: PlayerLoginEvent): Boolean {
        val address = try {
            event.address ?: event.player?.address?.address
        } catch (_: Throwable) {
            null
        }
        return address == null || address.isLoopbackAddress
    }

    /**
     * 加入阶段假人判定（1.7.5.8，与 isLocalFakeLogin 同源）：
     * 地址为空（进程内注入）或回环（127.x.x.x）→ 假人，绑定踢出路径放行。
     */
    private fun isLocalFakeJoin(player: org.bukkit.entity.Player): Boolean {
        val socketAddress = try {
            player.address
        } catch (_: Throwable) {
            null
        } ?: return true
        val address = try {
            socketAddress.address
        } catch (_: Throwable) {
            null
        } ?: return false
        return address.isLoopbackAddress
    }

    /**
     * 未绑定玩家加入后踢出（新玩家路径 + 登录期拦截失效的兜底）：
     * 服务器已完成建档（UUID/玩家数据），踢出界面展示专属绑定码。
     *
     * 踢出延后一拍执行（1.7.6.8）：不在 PlayerJoinEvent 里同步 kickPlayer——
     * Arclight 等混合端把 Bukkit 事件桥接在原版加入流程（placeNewPlayer）
     * 中段，同步踢出会与加入收尾竞态：断开处理先走完（left the game /
     * 退出播报），加入流程收尾又把玩家加回在线列表，形成连接已死但
     * 服务器列表 / 查在线一直显示在线的「幽灵玩家」（Arclight-forge
     * 1.20.1 实测复现：left the game 先于 joined the game 打印，此后
     * 玩家永久滞留在线列表）。延后一拍等加入流程完整结束后再走正常
     * 断开路径即可干净移除——与 NeoForge 端 enforceLoginBinding 的
     * 「延后 1 tick」口径一致。经 [FoliaCompat.runOnPlayer]：非 Folia
     * = 下一拍主线程（runTask），Folia = 实体所属区域线程且实体退休
     * （玩家已下线）时任务自动作废。
     */
    private fun enforceJoinBinding(player: org.bukkit.entity.Player) {
        val manager = try {
            QqBindManager.getInstance()
        } catch (_: Throwable) {
            return
        }
        if (!manager.isEnabled) return
 // 假人豁免（1.7.5.8）：本地注入型连接（空/回环地址）不是真实外网玩家，
 // 加入后踢出路径同样放行（与 onPlayerLogin 的 isLocalFakeLogin 同源）
        if (isLocalFakeJoin(player)) return
        val playerName = player.name
        val playerUuid = player.uniqueId.toString()
        if (manager.isSkipped(playerName)) return
        manager.getOrCreateQuuidByUuid(playerName, playerUuid)
        if (manager.isBoundByUuid(playerName, playerUuid)) return
        val code = manager.generateCode(playerName, playerUuid)
        val kickMessage = manager.formatKickMessage(code, playerName)
        val pluginRef = try {
            Bukkit.getPluginManager().getPlugin("KERONGPenguin")
        } catch (_: Throwable) {
            null
        }
        if (pluginRef == null) {
            // 拿不到插件实例的极端场景：退回立即踢（保持门禁不失效）
            player.kickPlayer(kickMessage)
            return
        }
        FoliaCompat.runOnPlayer(pluginRef, player) {
            try {
                if (player.isOnline) {
                    player.kickPlayer(kickMessage)
                }
            } catch (_: Throwable) {
            }
        }
    }

    /** 启动时检测经济插件可用性（签到功能提示）。 */
    private fun checkEconomyForCheckin() {
        try {
            val manager = QqBindManager.getInstance()
            if (!manager.isCheckinEnabled) return
            val vault = Bukkit.getPluginManager().getPlugin("Vault")
            if (vault != null && vault.isEnabled) {
                val economyReady = try {
                    val economyClass = Class.forName("net.milkbowl.vault.economy.Economy")
                    val servicesManager = Bukkit.getServer().javaClass.getMethod("getServicesManager").invoke(Bukkit.getServer())
                    val rsp = servicesManager.javaClass.getMethod("getRegistration", Class::class.java)
                        .invoke(servicesManager, economyClass)
                    if (rsp != null) {
                        val registeredServiceProviderClass = Class.forName("org.bukkit.plugin.RegisteredServiceProvider")
                        registeredServiceProviderClass.getMethod("getProvider").invoke(rsp) != null
                    } else false
                } catch (_: Throwable) {
                    false
                }
                if (economyReady) {
                    Bukkit.getConsoleSender().sendMessage("§a[KERONGPenguin] 签到功能已开启，已检测到经济插件 Vault（Economy 就绪）。")
                    PluginFileLog.write("[KERONGPenguin] 签到功能已开启，已检测到经济插件 Vault（Economy 就绪）。")
                } else {
                    Bukkit.getConsoleSender().sendMessage("§c[KERONGPenguin] 签到功能已开启，但未检测到经济前置（Economy 未就绪）。请安装 Vault 及任一经济插件（如 EssentialsX）。")
                    PluginFileLog.write("[KERONGPenguin] 签到功能已开启，但未检测到经济前置（Economy 未就绪）。请安装 Vault 及任一经济插件（如 EssentialsX）。")
                }
            } else {
                Bukkit.getConsoleSender().sendMessage("§c[KERONGPenguin] 签到功能已开启，但未检测到 Vault 经济插件。请安装 Vault 及任一经济插件（如 EssentialsX）。")
                PluginFileLog.write("[KERONGPenguin] 签到功能已开启，但未检测到 Vault 经济插件。请安装 Vault 及任一经济插件（如 EssentialsX）。")
            }
        } catch (t: Throwable) {
            QqBindManager.logQuiet("[GameChat] 签到经济检测失败: ${safeMessage(t)}")
        }
    }

    private fun safeMessage(throwable: Throwable): String =
        throwable.message?.takeIf { it.isNotEmpty() } ?: throwable.toString()

    private fun suppressForgeNetworkLogs() {
        try {
            val loggers = listOf(
                "net.minecraftforge.network", "net.minecraftforge.network.NetworkEvent",
                "net.minecraftforge.network.HandshakeMessages", "net.minecraftforge.fml",
                "net.minecraftforge.fml.network", "fml", "FMLHandshakeHandler",
                "net.minecraft.network", "net.minecraftforge.fml.network.FMLNetworkConstants",
            )
            val logManager = try {
                Class.forName("org.apache.logging.log4j.LogManager")
            } catch (_: Throwable) {
                null
            } ?: return
            val levelClass = try {
                Class.forName("org.apache.logging.log4j.Level")
            } catch (_: Throwable) {
                null
            } ?: return
            val configurator = try {
                Class.forName("org.apache.logging.log4j.core.config.Configurator")
            } catch (_: Throwable) {
                null
            } ?: return
            val setLevel = configurator.getMethod("setLevel", String::class.java, levelClass)
            val warnLevel = levelClass.getField("WARN").get(null)
            for (name in loggers) {
                try {
                    setLevel.invoke(null, name, warnLevel)
                } catch (_: Throwable) {
                }
            }
            QqBindManager.logQuiet("[GameChat] 已抑制 Forge 网络日志")
        } catch (_: Throwable) {
        }
    }
}
