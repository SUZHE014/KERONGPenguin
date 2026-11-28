package cn.kerong.penguin.spigot.manager

import cn.kerong.bot.provider.AdminMode
import cn.kerong.bot.provider.ChatFormat
import cn.kerong.bot.provider.ConfigUpgrader
import cn.kerong.bot.provider.CustomCommandDetail
import cn.kerong.bot.provider.Motd
import cn.kerong.bot.provider.PlayerEventFormat
import cn.kerong.penguin.spigot.qqbind.AiMemeLibrary
import cn.kerong.penguin.spigot.qqbind.AiPromptFile
import org.bukkit.configuration.ConfigurationSection
import org.bukkit.configuration.file.FileConfiguration
import org.bukkit.configuration.file.YamlConfiguration
import org.bukkit.plugin.java.JavaPlugin
import java.io.File
import java.util.LinkedHashMap

/**
 * 配置管理器：加载 config.yml、补齐缺失键、提供类型安全的配置访问。
 *
 * 配置结构修复：查在线与在线排行榜不依赖 QQ 绑定，相关配置从
 * qq-bind 段移出——渲染设置迁至顶层 render 段（含新增性能键
 * command-cooldown-seconds）、排行榜迁至顶层 leaderboard 段、新增金币排行榜
 * coins-leaderboard 段与经济别名 economy-alias、新增消息模板 messages 段
 * （每条机器人回复对应一个 .md 模板文件）。旧值经版本迁移 16→17 自动搬家。
 */
class ConfigManager(private val plugin: JavaPlugin) {

    /** 配置文件路径。 */
    fun getConfigFile(): File = File(plugin.dataFolder, "config.yml")

    /** 初始化：版本升级时先以 JAR 新版重建，再释放默认配置并装载。 */
    fun initialize() {
 // 数据目录重构迁移（1.7.6.3 覆盖轮）：旧版散在根目录的绑定数据/日志/
 // 模板/缓存等自动挪入 globalconfig/ 子目录——必须在任何数据文件读写
 // 之前执行（QUUID 装载、日志写入、模板释放都发生在此之后）
        try {
            DataLayout.migrateToGlobalLayout(plugin)
        } catch (_: Throwable) {
        }
 // 先恢复损坏的配置文件（语法错误 → 轻量修复或备份重建默认，
        // 修复旧版「解析失败 → 空配置 → 机器人不启动」的死胡同，
        // 见 ConfigBrokenRecovery KDoc）
        try {
            ConfigBrokenRecovery.recoverIfBroken(plugin)
        } catch (_: Throwable) {
        }
 // AI 提示词迁移：旧配置 ai.system-prompt（角色设定）并入提示词文件。
 // 必须在配置重建（会删 ai.system-prompt 键）之前执行——读的是磁盘
 // 旧文件，先迁移再删键，用户自定义的角色设定才不会丢；提示词文件
 // 已存在（用户编辑过）则跳过；全新安装无 config.yml 不触发
        try {
            migrateSystemPromptToPromptFile()
        } catch (_: Throwable) {
        }
 // 1.7.6.3：清理旧知识库文件夹残留 + 表情包文件夹改固定名提示。
 // 同样必须在配置重建之前执行——读磁盘旧配置的 ai.knowledge.folder /
 // ai.memes.folder 自定义值（重建删键后就读不到了）
        try {
            cleanupLegacyFolders()
        } catch (_: Throwable) {
        }
 // 磁盘 config-version 低于 JAR 内置时，以 JAR 新版
        // config.yml（注释完整）为底重建用户文件（保留自定义值；重建
        // 先校验后落盘，失败时旧文件不受影响）——修复旧版只追加裸键、
        // 注释与结构永不更新的问题；全新安装不触发，由下方 saveDefaultConfig
        // 原样释放
        ConfigFileRebuilder.rebuildIfNeeded(
            plugin,
            CURRENT_CONFIG_VERSION,
            LEGACY_PATH_MOVES,
            REMOVED_CONFIG_KEYS,
        )
        plugin.saveDefaultConfig()
        reload()
    }

    /**
     * 升级迁移（必须在配置重建之前执行）：读磁盘旧配置的 ai.system-prompt
     * 值，提示词文件不存在时以其值生成文件（作为「角色设定」段），
     * 保住用户自定义内容；文件名优先读磁盘旧配置的 ai.prompt-file，
     * 没有则用默认 提示词.md。
     */
    private fun migrateSystemPromptToPromptFile() {
        val file = File(plugin.dataFolder, "config.yml")
        if (!file.isFile) return
        val disk = YamlConfiguration()
        disk.load(file)
        if (!disk.isSet("ai.system-prompt")) return
        val oldRole = disk.getString("ai.system-prompt") ?: return
        val rawName = disk.getString("ai.prompt-file")
        val name = if (rawName.isNullOrBlank()) AiPromptFile.DEFAULT_FILE_NAME else rawName
        val promptFile = File(plugin.dataFolder, name)
        // 1.7.6.5：迁移生成的默认提示词按磁盘旧配置的 ai.crawler.enabled
        // 决定是否写入搜索引导（旧版本无此键**按开**——与升级后新默认一致：
        // 缺键由 fillMissing 按新默认 true 补入；1.7.6.3~1.7.6.4 期间缺省
        // 曾按关，1.7.6.5 默认改开后同步翻转，这就是提示词模板技能升级
        // 机制的同步修改点）
        val crawlerEnabled = try {
            disk.getBoolean("ai.crawler.enabled", true)
        } catch (_: Throwable) {
            true
        }
        if (AiPromptFile.migrateFromSystemPrompt(promptFile, oldRole, crawlerEnabled)) {
            plugin.logger.info(
                "配置升级：AI 角色设定已迁入提示词文件 $name（原 ai.system-prompt 配置项已移除；后续直接改文件，保存后下次对话自动生效）"
            )
        }
    }

    /**
     * 1.7.6.3 升级清理（必须在配置重建之前执行，读的是磁盘旧配置）：
     * - 旧知识库文件夹（1.7.6.2 首发轮及更早自动创建的 knowledge 目录，
     *   或用户自定义的 ai.knowledge.folder 名）：空 / 只剩旧说明文件自动
     *   删除，有用户文件保留并提示整理进提示词文件——修复「升级后
     *   还会看到知识库文件夹」的困惑（新版已不再创建也不再读取）；
     * - ai.memes.folder 自定义过文件夹名（≠ guaipng）且该文件夹里有图片：
     *   提示把图片移入 guaipng（文件夹名已固定，不再走配置）。
     */
    private fun cleanupLegacyFolders() {
        val file = File(plugin.dataFolder, "config.yml")
        if (!file.isFile) return
        val disk = YamlConfiguration()
        disk.load(file)
        // ①旧知识库文件夹清理（自定义名 + 默认名都查）
        val knowledgeNames = linkedSetOf("knowledge")
        disk.getString("ai.knowledge.folder")?.takeIf { it.isNotBlank() }?.let { knowledgeNames.add(it) }
        for (name in knowledgeNames) {
            AiPromptFile.cleanupLegacyKnowledgeFolder(File(plugin.dataFolder, name))
        }
        // ②表情包文件夹改固定名提示
        val memeFolderName = disk.getString("ai.memes.folder")?.trim().orEmpty()
        if (memeFolderName.isNotBlank() && memeFolderName != AiMemeLibrary.FOLDER_NAME) {
            val oldDir = File(plugin.dataFolder, memeFolderName)
            val hasImages = oldDir.isDirectory && oldDir.listFiles()
                ?.any { it.isFile && it.extension.lowercase() in AiMemeLibrary.IMAGE_EXTENSIONS } == true
            if (hasImages) {
                plugin.logger.warning(
                    "配置升级：表情包文件夹已固定为 ${AiMemeLibrary.FOLDER_NAME}（ai.memes.folder 配置项已移除）；" +
                        "检测到旧文件夹 $memeFolderName 里有图片，请把它们移入 ${AiMemeLibrary.FOLDER_NAME} 文件夹后删除旧文件夹"
                )
            }
        }
    }

    /** 重新加载配置（含损坏自动恢复、格式错误保护与缺失键补齐）。 */
    fun reload() {
 // 运行期重载同样先做损坏恢复（/hbkrg reload 时改坏的文件
        // 也能自动救回，不再「跳过保存」空配置硬跑）
        try {
            ConfigBrokenRecovery.recoverIfBroken(plugin)
        } catch (_: Throwable) {
        }
        try {
            plugin.reloadConfig()
        } catch (t: Throwable) {
            plugin.logger.warning("配置文件格式错误，跳过重载以避免数据丢失: ${t.message}")
            return
        }
        val config: FileConfiguration = plugin.config
        if (config == null || config.getKeys(false).isEmpty()) {
            plugin.logger.warning("配置文件为空或格式错误，跳过保存以避免数据丢失")
            return
        }

        var changed = false
        // 补齐缺失键（isSet 不穿透 JAR 内置默认值，确保新键真正写入用户配置文件，
        // 否则 contains 会因 defaults 回退恒为 true，导致新键对用户不可见）
        changed = ConfigUpgrader.fillMissing(DEFAULT_VALUES, { config.isSet(it) }) { path, value ->
            config.set(path, value)
        } || changed

        var oldVersion = config.getInt(CONFIG_VERSION_PATH, 0)
        if (oldVersion != CURRENT_CONFIG_VERSION) {
            config.set(CONFIG_VERSION_PATH, CURRENT_CONFIG_VERSION)
            changed = true
        }
 // 游戏→群 转发默认格式带上玩家名（旧默认值未含发送者，群友看不出
        // 是谁说的话；仅仍是旧默认值的配置升级，用户自定义值不动）
        if (oldVersion in 1 until 19 &&
            "[游戏] {message}" == config.getString("chat-format.from-game")
        ) {
            config.set("chat-format.from-game", "[游戏] <{name}> {message}")
            plugin.logger.info("聊天转发：游戏→群默认格式已升级为 [游戏] <{name}> {message}（带上玩家名，可自行修改）")
            changed = true
        }
 // 命令更名 /金币榜 → /财富榜（commands 段开关同步迁移保留用户取值；
 // 别名彻底移除，命令只保留 /财富榜）
        if (oldVersion in 1 until 18 && config.isSet("commands.金币榜")) {
            config.set("commands.财富榜", config.get("commands.金币榜"))
            config.set("commands.金币榜", null)
            plugin.logger.info("命令更名：/金币榜 → /财富榜（原 commands.金币榜 开关取值已迁移）")
            changed = true
        }
 // 排行榜每张图片展示玩家数 20 → 15（旧默认值 20 属 1.5.5 自动补齐，
        // 非用户手动意图，升级时同步改为新默认；用户自定义的其他值（如 30）不动）
        if (oldVersion in 1 until 15 && config.getInt("qq-bind.leaderboard.top", 15) == 20) {
            config.set("qq-bind.leaderboard.top", 15)
            plugin.logger.info("在线排行榜每张图片展示玩家数：20 → 15（新默认，可在 leaderboard.top 改回）")
            changed = true
        }
 // random-background（默认 false = 内置图）反向更名 builtin-background
        //（默认 true = 内置图）—— 旧配置手动开启过随机的用户升级后保持随机效果
        if (oldVersion in 1 until 16 && config.isSet("qq-bind.leaderboard.random-background") &&
            config.getBoolean("qq-bind.leaderboard.random-background", false)
        ) {
            config.set("qq-bind.leaderboard.builtin-background", false)
            plugin.logger.info("在线排行榜背景：已按旧配置随机使用 img/ 目录图片（leaderboard.builtin-background=false）")
            changed = true
        }
 // 渲染与排行榜配置移出 qq-bind 段（查在线 / 排行榜不依赖 QQ 绑定）：
        // 路径平移 + 保留用户已改值 + 清掉迁空的旧子段
        if (oldVersion in 1 until 17) {
            var movedAny = false
            for ((old, new) in LEGACY_PATH_MOVES) {
                if (config.isSet(old)) {
                    config.set(new, config.get(old))
                    config.set(old, null)
                    movedAny = true
                }
            }
            if (movedAny) {
                // 移空后的旧子段一并清掉（两个子段的全部子键都已迁走）
                config.set("qq-bind.render", null)
                config.set("qq-bind.leaderboard", null)
                plugin.logger.info("配置结构升级：渲染与排行榜设置已从 qq-bind 段移至顶层 render / leaderboard 段（原有取值全部保留）")
                changed = true
            }
        }
 // 性能数据缓存默认 5 → 60（仍是旧默认 5 的配置升级；
        // 用户自定义值不动；配置重建器内同款收敛，这里是重建失败兜底路径的
        // 双保险）
        if (oldVersion in 1 until 21 &&
            config.isSet("render.performance.cache-seconds") &&
            config.getInt("render.performance.cache-seconds", -1) == 5
        ) {
            config.set("render.performance.cache-seconds", 60)
            changed = true
        }
 // 标题框接线改版（四张卡片顶部标题区从硬编码改接
        // render.title-card-gray，默认 96 → 80）——升级时旧默认 96 自动收敛
        // 为新默认 80；自行改过该值的配置不受影响（重建器内同款收敛，
        // 这里是重建失败兜底路径的双保险）
        if (oldVersion in 1 until 30 &&
            config.isSet("render.title-card-gray") &&
            config.getInt("render.title-card-gray", -1) == 96
        ) {
            config.set("render.title-card-gray", 80)
            plugin.logger.info("标题框黑度默认值调整：96 → 80（render.title-card-gray，可自行改回）")
            changed = true
        }
        // 副标题灰度改为 106（用户口径「副标题灰度默认值改为 106」，106
        // 与项目卡 item-card-gray 相同）——升级时历史默认 40 / 56 / 80 自动
        // 收敛为新默认 106；自行改过该值的配置不受影响（重建器内同款
        // 收敛，这里是重建失败兜底路径的双保险）
        if (oldVersion in 1 until 37 &&
            config.isSet("render.subtitle-card-gray")
        ) {
            val subGray = config.getInt("render.subtitle-card-gray", -1)
            if (subGray == 40 || subGray == 56 || subGray == 80) {
                config.set("render.subtitle-card-gray", 106)
                plugin.logger.info("副标题灰度默认值调整：$subGray → 106（render.subtitle-card-gray，与项目卡片相同，可自行改回）")
                changed = true
            }
        }
 // 服务器开关消息默认文案换新（去表情 + 重启 / 开机文案
        // 分开）——历史默认文案（第三轮初始版 / 第六轮带表情版 / 第六轮误写版 /
        // 第七轮颜文字修正版）都是默认写入而非用户意图，升级时自动收敛为新
        // 默认；自行改过文案的配置不受影响（重建器内同款收敛，这里是重建失败
        // 兜底路径的双保险）
        if (oldVersion in 1 until 40) {
            var notifyTextUpdated = false
            val shutdownText = config.getString("server-notify.shutdown.message")
            if (shutdownText == "服务器已正常关闭" ||
                shutdownText == "[状态]\n服务器已正常关闭 (╯︵╰,)"
            ) {
                config.set("server-notify.shutdown.message", "[状态]\n服务器已正常关闭")
                notifyTextUpdated = true
            }
            val restartText = config.getString("server-notify.restart.message")
            if (restartText == "服务器已重启完成" ||
                restartText == "[状态]\n服务器已开启！！(≧∇≦)/"
            ) {
                config.set("server-notify.restart.message", "[状态]\n服务器重启完毕，已正常运行(o‿∩)")
                notifyTextUpdated = true
            }
            // 意外关闭：全部历史默认（初始版 / 第六轮误写版 / 第七轮颜文字修正版）一并收敛
            val crashText = config.getString("server-notify.crash.message")
            if (crashText == "服务器意外关闭（崩溃或被强制结束），请管理员检查控制台" ||
                crashText == "[状态]\n服务器....༽◺_轨迹༼" ||
                crashText == "[状态]\n服务器....༽◺_◿༼"
            ) {
                config.set("server-notify.crash.message", "[状态]\n服务器....")
                notifyTextUpdated = true
            }
            if (notifyTextUpdated) {
                plugin.logger.info("服务器开关消息默认文案已换新（server-notify 各 message 去表情 / 重启与开机文案分开，可自行改回）")
                changed = true
            }
        }
 // QQ 绑定拦截文案回到「绑定码」口径（1.7.5.2：验证码 → 绑定码，
        // 引导改为「请在 QQ 群发送 绑定码」）——历史默认文案（v0.1.5.0 绑定码版 /
        // 1.7.2 验证码版）都是默认写入而非用户意图，升级时自动收敛为新默认；
        // 自行改过文案的配置不受影响（重建器内同款收敛，这里是重建失败
        // 兕底路径的双保险）
        if (oldVersion in 1 until 44 && config.isSet("qq-bind.kick-message")) {
            // 单行字符串写法（非列表）读出来是空表，不匹配任何旧默认，自然不动
            val current = config.getStringList("qq-bind.kick-message").joinToString("\n")
            val oldDefaults = setOf(
                // v0.1.5.0 ~ 1.7.1 默认（绑定码口径）
                "&c===== QQ 绑定验证 =====\n&f你还未绑定 QQ，无法进入服务器。\n\n&e你的专属绑定码: &a&l{code}\n&7请在 QQ 群发送: &f/绑定 {code}\n&7（绑定码 {expire} 分钟内有效）",
                // 1.7.2 ~ 1.7.5.1 默认（验证码口径）
                "&c===== QQ 绑定验证 =====\n&f你还未绑定 QQ，无法进入服务器。\n\n&e你的专属验证码: &a&l{code}\n&7可以直接发送纯数字验证码: &f{code}\n&7（也可发送 /绑定 {code}；验证码 {expire} 分钟内有效）",
            )
            if (current in oldDefaults) {
                config.set("qq-bind.kick-message", java.util.Arrays.asList(
                    "&c===== QQ 绑定验证 =====",
                    "&f你还未绑定 QQ，无法进入服务器",
                    "",
                    "&e你的专属绑定码: &a&l{code}",
                    "&7请在 QQ 群发送: &f{code}",
                    "&7（绑定码 {expire} 分钟内有效）",
                ))
                plugin.logger.info("QQ 绑定拦截文案已更新为新默认（绑定码口径；自行改过 kick-message 的配置不受影响）")
                changed = true
            }
        }
 // 总在线时长获取源默认改存档（1.7.6 三次覆盖轮，用户口径「总在线时长
        // 信息源默认改为服务器存档」）——variable 是 1.7.6 首发 fillMissing
        // 写入的默认而非用户意图，升级时自动收敛为新默认 save-data；自行选
        // 过 plugin 或存档的配置不受影响（重建器内同款收敛，这里是重建失败
        // 兕底路径的双保险）
        if (oldVersion in 1 until 54 &&
            config.getString("variable-fetch.total-playtime-source") == "variable"
        ) {
            config.set("variable-fetch.total-playtime-source", "save-data")
            plugin.logger.info("总在线时长获取源默认已改为服务器存档（variable-fetch.total-playtime-source: save-data，可自行改回）")
            changed = true
        }
        // 清理已废弃的配置段
 // 移除 query-online 段（图片输出改为 markdown 关闭时自动启用）与 motd.text（文本模板已删除）
 // 移除 commands.个人信息（该命令已更名为 查信息）
 // 移除 qq-bind.leaderboard.random-background（反向更名为 builtin-background，
        // 手动开启过随机的用户已在上方迁移逻辑中保留意图）
 // 升 48：删除旧键 ai.reply-quote（开关语义已被 ai.reminder-mode 三选一
        // 取代）——先把旧开关偏好归一到 reminder-mode（旧键为 false 且新键
        // 未选择 → 写 none 保留「不引用」偏好；其余 → 写 quote，与空串语义
        // 一致），再由下方废弃键清单统一删除旧键本体
        if (oldVersion in 1 until 48) {
            val reminder = config.getString("ai.reminder-mode", "")?.trim() ?: ""
            if (reminder.isEmpty() && config.isSet("ai.reply-quote")) {
                config.set(
                    "ai.reminder-mode",
                    if (config.getBoolean("ai.reply-quote", true)) "quote" else "none",
                )
                plugin.logger.info("配置升级：ai.reply-quote 开关已并入 ai.reminder-mode（三选一 at/quote/none），旧键已删除")
                changed = true
            }
        }
 // 移除 ai.context-global（旧默认值误写进用户配置，实际无任何功能——
        // AI 上下文自 1.5.3 起即为全局一份记忆，不存在按群/按人切换）
 // 移除 render.gc-after-render（渲染后 GC 提示已废除——System.gc
        // 触发的 Full GC 停顿伤 tick，内存释放改为确定性 flush，见 CardRenderPool）
 // 移除 render.idle-gc-hint（空闲 GC 提示——Full GC 全停顿
        // 可能落在玩家游玩时刻造成卡顿，内存归还交给 JVM 自然节奏）
 // 单次回答读取上限 3→8（1.7.6.3 二次覆盖轮，用户口径「单次网页爬取
        // 上限改为8次」）——历史默认 2（1.7.6.2 首发）/ 3（1.7.6.3 首发）是
        // 默认写入而非用户意图，升级自动收敛为新默认 8；自行改过（如改成 5）
        // 的不动；新键 ai.crawler.max-layers 由 fillMissing 补入（默认 4）
        //（ConfigFileRebuilder 内同款收敛是文本级重建主路径，此处是
        // 重建失败兜底路径的双保险）
        if (oldVersion in 1 until 60) {
            val oldPages = config.getInt("ai.crawler.max-pages", -1)
            if (oldPages == 2 || oldPages == 3) {
                config.set("ai.crawler.max-pages", 8)
                plugin.logger.info("AI 网页读取：单次回答读取上限已升级为新默认 8 页（旧默认 2/3 自动收敛，自定义值不受影响）")
                changed = true
            }
        }
 // 死亡播报默认文案昵称与死因分开（1.7.6.4 覆盖轮，用户口径「修改死亡
        // 播报玩家昵称和死亡原因分开（配置记得升级修改）」）——旧默认
        // [游戏] {message} 是默认写入而非用户意图，升级自动收敛为新默认
        // [游戏] {name} {message}（昵称与死因中间一个空格）；自改过文案的
        // 配置不受影响（重建器内同款收敛是文本级重建主路径，此处是重建
        // 失败兜底路径的双保险）
        if (oldVersion in 1 until 62 &&
            "[游戏] {message}" == config.getString("player-events.death.format")
        ) {
            config.set("player-events.death.format", "[游戏] {name} {message}")
            plugin.logger.info("死亡播报：默认文案已升级为昵称与死因分开（[游戏] {name} {message}，可自行修改）")
            changed = true
        }
 // 移除 render.performance.show-*（查性能卡片指标固定四项
        // TPS / MSPT / 内存 / CPU，不再提供单项显隐；在线人数卡已删）
        for (removed in REMOVED_CONFIG_KEYS) {
            if (config.contains(removed)) {
                config.set(removed, null)
                changed = true
            }
        }
        if (changed) {
            plugin.saveConfig()
            plugin.logger.info("配置文件已升级到版本 $CURRENT_CONFIG_VERSION（旧版本：$oldVersion）")
        }
    }

 // 凭据读取自动清洗首尾空白与不可见
    // 字符——用户从网页/聊天工具复制 app-id 与 secret 时极易带上零宽空格
    // （\u200B）、BOM（\uFEFF）、全角空格等，肉眼不可见但平台按字面校验
    // 直接拒绝（appid invalid 100007，且报错不含糊其辞地指向「凭据错了」，
    // 用户反复核对肉眼可见的字符永远找不到原因）。读取时统一剥掉，
    // 检测到污染时醒目提示一次并说明去哪里修正。
    fun botAppId(): String = sanitizeCredential(plugin.config.getString("bot.app-id"), "bot.app-id")

    fun botSecret(): String = sanitizeCredential(plugin.config.getString("bot.secret"), "bot.secret")

    /**
 * 凭据清洗：剥除首尾空白与不可见字符，检测到污染时
     * 控制台 warning 提示（带原长/清理后长度对照）。
     */
    private fun sanitizeCredential(raw: String?, key: String): String {
        val value = raw ?: return ""
        val cleaned = trimInvisible(value)
        if (cleaned != value) {
            plugin.logger.warning(
                "配置 $key 读到首尾空白/不可见字符（原长 ${value.length} → 清理后 ${cleaned.length}），已自动清理；" +
                    "请修正 config.yml 中该行的多余空格/引号内空白，避免凭据被平台拒绝（appid invalid）"
            )
        }
        return cleaned
    }

    /**
     * 剥除首尾空白与不可见字符（空格/制表符等常规空白 + 全角空格/BOM/
     * 零宽字符/窄窄空格等 20 个不可见码位）。
     */
    private fun trimInvisible(value: String): String {
        val invisible = charArrayOf(
            '\u3000', '\u00A0', '\u2000', '\u2001', '\u2002', '\u2003', '\u2004', '\u2005',
            '\u2006', '\u2007', '\u2008', '\u2009', '\u200A', '\u200B', '\u200C', '\u200D',
            '\u202F', '\u205F', '\uFEFF', '\u2060',
        )
        var start = 0
        var end = value.length
        while (start < end && (value[start].isWhitespace() || value[start] in invisible)) start++
        while (end > start && (value[end - 1].isWhitespace() || value[end - 1] in invisible)) end--
        return value.substring(start, end)
    }

    fun botName(): String = plugin.config.getString("bot.name", "KERONGPenguin") ?: "KERONGPenguin"

    fun serverName(): String = plugin.config.getString("serverName", botName()) ?: botName()

    fun groupOpenIds(): List<String> = normalizeGroupIds(plugin.config.getStringList("bot.groups"))

 /** 多服务器集群：本服显示名（未配置时用 bot.name）。 */
    fun clusterName(): String = plugin.config.getString("bot.cluster.name", "") ?: ""

    /** 多服务器集群：全部成员服务器名列表（各服必须一致；少于 2 个不启用）。 */
    fun clusterMembers(): List<String> = plugin.config.getStringList("bot.cluster.members")

    /** 多服务器集群（1.7.6.2）：查在线 / 查性能是否同时显示多个服务器（默认关）。 */
    fun clusterShowMultiCards(): Boolean = try {
        plugin.config.getBoolean("bot.cluster.show-multi-cards", false)
    } catch (_: Throwable) {
        false
    }

 // ---------- 服务器开关消息（引入；180 秒重启判定窗口 + 重启 / 普通开机文案分开） ----------

    fun isServerNotifyEnabled(): Boolean = plugin.config.getBoolean("server-notify.enabled", true)

    /**
 * 重启判定窗口（秒，恢复该键，默认 180）：
     * 上次正常关闭后在这个秒数内再次开机判定为「重启」（发 restart 重启文案），
     * 超过这个时长再开机按普通开机处理（发 start 开机文案）；
     * 配 0 = 不判定重启，一律按普通开机播报；负数按 0 处理。
     */
    fun serverNotifyRestartWindow(): Int =
        plugin.config.getInt("server-notify.restart-window", 180).coerceAtLeast(0)

    fun isServerNotifyShutdownEnabled(): Boolean =
        isServerNotifyEnabled() && plugin.config.getBoolean("server-notify.shutdown.enabled", true)

    fun serverNotifyShutdownMessage(): String =
        plugin.config.getString("server-notify.shutdown.message", "[状态]\n服务器已正常关闭") ?: "[状态]\n服务器已正常关闭"

    /** 重启通知开关（上次正常关闭后在 restart-window 秒内再次开机时发送）。 */
    fun isServerNotifyRestartEnabled(): Boolean =
        isServerNotifyEnabled() && plugin.config.getBoolean("server-notify.restart.enabled", true)

    /** 重启通知文案（占位符 {server} / {platform}）。 */
    fun serverNotifyRestartMessage(): String =
        plugin.config.getString("server-notify.restart.message", "[状态]\n服务器重启完毕，已正常运行(o‿∩)") ?: "[状态]\n服务器重启完毕，已正常运行(o‿∩)"

    /** 普通开机通知开关（上次正常关闭后超过 restart-window 秒再开机时发送）。 */
    fun isServerNotifyStartEnabled(): Boolean =
        isServerNotifyEnabled() && plugin.config.getBoolean("server-notify.start.enabled", true)

    /** 普通开机通知文案（占位符 {server} / {platform}；首次安装不发送）。 */
    fun serverNotifyStartMessage(): String =
        plugin.config.getString("server-notify.start.message", "[状态]\n服务器已开启！！(≧∇≦)/") ?: "[状态]\n服务器已开启！！(≧∇≦)/"

    fun isServerNotifyCrashEnabled(): Boolean =
        isServerNotifyEnabled() && plugin.config.getBoolean("server-notify.crash.enabled", true)

    fun serverNotifyCrashMessage(): String =
        plugin.config.getString("server-notify.crash.message", "[状态]\n服务器....") ?: "[状态]\n服务器...."

    /**
     * 命令执行器配置。
     * 可取值：Auto（自动检测，推荐）/ Hybrid（混合控制台）/ 其他（模拟控制台）。
     */
    fun commandSender(): String = plugin.config.getString("command-sender", "Auto") ?: "Auto"

    fun chatFormat(): ChatFormat = ChatFormat(
        plugin.config.getString("chat-format.from-game", "[游戏] <{name}> {message}") ?: "[游戏] <{name}> {message}",
        plugin.config.getString("chat-format.from-group", "[§bQQ§r] {name}: {message}") ?: "[§bQQ§r] {name}: {message}",
        plugin.config.getBoolean("chat-format.post-chat", true),
        plugin.config.getString("chat-format.start-with", "") ?: "",
        // 1.7.6.9：群消息转游戏的屏蔽用户名单（空 = 不屏蔽）——空白项剔除
        blockedForwardSenders(),
    )

    /**
     * QQ 群消息转发到游戏的屏蔽用户名单（chat-format.blocked-senders，1.7.6.9）。
     * 每项填 QQ 号 / OpenID（机器人可用 QQ 号 / AppID）；空白项剔除，空列表 = 不屏蔽。
     * reload 即时生效（随 [chatFormat] 每次读取）。
     */
    fun blockedForwardSenders(): List<String> =
        plugin.config.getStringList("chat-format.blocked-senders")
            .mapNotNull { it.trim().takeIf(String::isNotEmpty) }

    /** Fabric 端未绑定限制的超时秒数（qq-bind.restrict-timeout-seconds，1.7.5.9；其余端不消费）。 */
    fun restrictTimeoutSeconds(): Int =
        plugin.config.getInt("qq-bind.restrict-timeout-seconds", 120).coerceAtLeast(10)

    /**
     * 假人白名单（qq-bind.fake-player-whitelist，1.7.6 Fabric 首发；
     * 1.7.6.1 起全端生效）：玩家名列表（大小写不敏感判定在消费方），
     * 空白条目剔除。Fabric 端未绑定限制用它做豁免（与连接自动豁免互补）；
     * 1.7.6.1 起所有端的假人识别（在线排行榜过滤 / 查在线假人列表）
     * 同样消费它。
     */
    fun fakePlayerWhitelist(): List<String> = try {
        plugin.config.getStringList("qq-bind.fake-player-whitelist")
            .mapNotNull { it?.trim()?.takeIf { name -> name.isNotEmpty() } }
    } catch (_: Throwable) {
        emptyList()
    }

    fun playerEventFormat(): PlayerEventFormat = PlayerEventFormat(
        plugin.config.getBoolean("player-events.join.enabled", true),
        plugin.config.getString("player-events.join.format", "[游戏] {name} 加入了服务器") ?: "[游戏] {name} 加入了服务器",
        plugin.config.getBoolean("player-events.quit.enabled", true),
        plugin.config.getString("player-events.quit.format", "[游戏] {name} 离开了服务器") ?: "[游戏] {name} 离开了服务器",
 // 死亡播报（参考 HuHoBot，配置键与其一致；默认关闭）；1.7.6.4 覆盖轮
 // 默认文案改为昵称与死因分开（{name} + 空格 + {message}），新增
 // custom-causes 自定义死因开关（默认开，关闭时只用内置原版死因表）
        plugin.config.getBoolean("player-events.death.enabled", false),
        plugin.config.getString("player-events.death.format", "[游戏] {name} {message}") ?: "[游戏] {name} {message}",
        plugin.config.getBoolean("player-events.death.custom-causes", true),
    )

    fun markdownFiles(): Map<String, String> {
        val files = LinkedHashMap<String, String>()
        val section: ConfigurationSection = plugin.config.getConfigurationSection("markdown") ?: return files
        for (key in section.getKeys(false)) {
            val value = section.getString(key) ?: continue
            files[key] = value
        }
        if (!files.containsKey("queryOnline")) {
            files["queryOnline"] = "online.md"
        }
        return files
    }

    fun motd(): Motd = Motd(
        plugin.config.getString("motd.server-ip", "") ?: "",
        plugin.config.getInt("motd.server-port", 0),
        plugin.config.getString(
            "motd.api",
            "http://motd.txssb.cn/api/app_img?ip={ip}&port={port}&dark=true&lang=zh-CN",
        ) ?: "",
        plugin.config.getBoolean("motd.post-img", true),
 // 默认改为 false —— /查在线 默认输出渲染图片（毛玻璃卡片 + 真实皮肤头像）；
        // true = Markdown 文字列表（旧用户已保存的配置不受影响，行为不变）
        plugin.config.getBoolean("motd.use-markdown", false),
    )

    fun filterRegexList(): List<String> = plugin.config.getStringList("filter-regex")

    fun adminMode(): AdminMode = AdminMode.from(plugin.config.getString("admin.mode", "qq")) ?: AdminMode.QQ

    fun adminOpenIds(): List<String> = plugin.config.getStringList("admin.openids")

    /** QQ 快捷面板管理员联动（1.7.5.3，admin.panel-admin-linkage，默认开）。 */
    fun panelAdminLinkageEnabled(): Boolean = plugin.config.getBoolean("admin.panel-admin-linkage", true)

    fun fullForwardingByDefault(): Boolean = plugin.config.getBoolean("features.full-amount", false)

    /**
     * 设置全量转发总开关（features.full-amount）并写回配置文件
     * （1.7.5 覆盖第三轮：/全量 命令改切总配置，群级独立开关已删）。
     *
     * 写回走 plugin.saveConfig()——Spigot 端 1.18.1+ 平台自带注释往返、
     * NeoForge 端兼容层走注释保留保存（差分合并），用户注释不丢。
     * 内存值随 config.set 即时生效（fullForwardingByDefault 实时读取）。
     *
     * @return 是否写入成功（失败时内存值已生效但重启可能还原）
     */
    fun setFullAmountEnabled(enabled: Boolean): Boolean {
        return try {
            plugin.config.set("features.full-amount", enabled)
            plugin.saveConfig()
            plugin.logger.info("全量转发总开关已切换为：${if (enabled) "开启" else "关闭"}（已写回 config.yml，对全部配置群生效）")
            true
        } catch (t: Throwable) {
            plugin.logger.warning("全量转发开关写回配置文件失败（本次已生效，重启后可能还原）: ${t.message}")
            false
        }
    }

    /** 命令开关表。 */
    fun commandSwitches(): Map<String, Boolean> {
        val switches = LinkedHashMap<String, Boolean>()
        val section: ConfigurationSection = plugin.config.getConfigurationSection("commands") ?: return switches
        for (key in section.getKeys(false)) {
            val value = section.get(key)
            switches[key] = if (value is Boolean) value else true
        }
 // 命令别名共享主命令开关（别名自身不注册进 commands 段，
        // 关闭主命令时别名一并失效，快捷菜单也不展示别名按钮）
        for ((alias, main) in COMMAND_ALIASES) {
            if (!switches.containsKey(alias)) {
                switches[alias] = switches[main] ?: true
            }
        }
        return switches
    }

    fun auditBaseUrl(): String? = null

    fun auditApiKey(): String? = null

    fun auditModel(): String = "gpt-4o-mini"

    /** 自定义命令列表。 */
    fun customCommands(): List<CustomCommandDetail> {
        val commands = ArrayList<CustomCommandDetail>()
        val rawList: List<Map<*, *>> = plugin.config.getMapList("custom-commands")
        for (map in rawList) {
            if (map == null) continue
            val key = map["key"]?.toString()
            val command = map["command"]?.toString()
            val permission = map["permission"]?.toString()?.toIntOrNull() ?: 0
            if (key.isNullOrEmpty() || command.isNullOrEmpty()) continue
            commands.add(CustomCommandDetail(key, command, permission))
        }
        return commands
    }

    companion object {
        private const val CONFIG_VERSION_PATH = "config-version"

        /**
         * 群 OpenId 列表归一（1.7.6 三次覆盖轮修复）：
         * 每项去首尾空白、剥一层包裹的双引号再去空白，结果为空的一律剔除。
         *
         * 用户实测问题：bot.groups 只写了一对双引号（如 `- ""`，常见于照
         * 注释示例「每项双引号」先占位没填真 ID）——旧版 getStringList
         * 返回 [""] 非空列表，被判定为「已填写群 ID」：自动绑定不再触发、
         * 群白名单匹配永远失败（机器人对所有群沉默）。归一后视同未填写
         * （留空 = 自动绑定 / 不限制，与 `groups: []` 同语义）。
         */
        @JvmStatic
        fun normalizeGroupIds(raw: List<String>): List<String> = raw
            .map { it.trim().trim('"').trim() }
            .filter { it.isNotEmpty() }

        // 升 48——1.7.5.7 覆盖轮删旧键（配置注释同步去版本字样）：
        // 删除旧键 ai.reply-quote（1.7.5.5 引入的开关，1.7.5.6 起已被
        // ai.reminder-mode 三选一取代）：升级时若 reminder-mode 仍为空且旧键
        // 为 false，先把 reminder-mode 归一写为 none（保留用户「不引用」的
        // 偏好），其余情况归一写为 quote（空串语义本就是引用）；随后从用户
        // 配置里删除 reply-quote 键。新装配置不再包含该键。
        // 升 47——1.7.5.6 覆盖轮新增两键（只加新键+默认值）：
        // ai.reminder-mode（AI 回复提醒方式三选一，可选取值 at/quote/none
        // 或中文 艾特/引用/无；at=每次回复开头艾特发送人，quote=引用原消息，
        // none=既不艾特也不引用；留空默认引用）；
        // bot.button-cooldown-seconds（QQ 按钮互动冷却秒数，默认 5——同一用户
        // 两次点击按钮的最小间隔，间隔内连点回应「操作频繁」不执行；0=关闭）。
        // 升 45——1.7.5.3 新增一键（只加新键+默认值，不做任何旧值迁移）：
        // admin.panel-admin-linkage（QQ 快捷面板管理员联动，默认 true——
        // admin.mode=qq/both 时自动把快捷面板管理类指令条目设为仅群主/
        // 群管理员可见可点，与 /菜单 管理按钮平台门禁同一口径；
        // mode=config 或联动关闭时面板全员可见，命令按名单判定；
        // /hbkrg reload 后随面板重同步生效）。
        // 升 46——1.7.5.5 新增 AI 艾特接口开关（ai.at-enabled，语义见上）。
        // 升 44——1.7.5.2 kick-message 单行字符串写法支持（无新增键）：
        // qq-bind.kick-message 允许写成一行用 \n 分行（getStringList 为空
        // 时按 getString 拆行兜底）；两版历史默认文案（v0.1.5.0 绑定码版 /
        // 1.7.2 验证码版）升级自动收敛为「绑定码」新默认，自改文案不动。

        // 升 43——1.7.5 覆盖第三轮（无新增键，注释刷新 + 语义变更）：
        // features.full-amount 语义改为全量转发**总开关**（/全量 命令切换它
        // 并写回本文件，对全部配置群统一生效；群级独立开关已删除——
        // command-state.ini 的 [full-forwarding] 段不再读取）；commands.全量
        // 与 commands.菜单 注释同步更新（菜单按钮：无参命令点击即执行、
        // 带参命令点击复制进输入栏）。
        // 升 42——菜单按钮化注释刷新（commands 段全部命令注释改为按钮
        // 交互口径：点击即执行 / 复制到输入栏补全）。
        // 升 41——指令与消息模板键迁移：commands.帮助 → commands.菜单（/帮助
        // 替换为 /菜单，旧键值保留迁移），commands.AI对话上下文 →
        // commands.AI管理（原「AI对话上下文 开|关」与「清除当前上下文」两条
        // 命令合并为 /AI管理，开关值从原 AI对话上下文 键迁移），
        // commands.清除当前上下文 / messages.help 进废弃键清单，
        // 新增模板 menu（菜单头部文案）与 ai-manage-disabled（AI 未开启提示）。
        // 升 40——服务器开关消息默认文案去表情（shutdown 去
        // (╯︵╰,) / crash 去 ༽◺_◿༼）+ restart 语义改为「重启完毕」新文案 +
        // 新增 server-notify.start（普通开机）与 server-notify.restart-window
        // （180 秒重启判定窗口，1.7.4 第三轮旧键恢复，自废弃清单移除）；
        // 全部历史默认文案升级自动收敛，自改文案不动。
 // 升 39——意外关闭默认文案颜文字修正（去掉误写的
        // 「轨迹」二字）+ 删除重启时间窗口（server-notify.restart-window 进
        // 废弃键清单；上次正常关闭后再启动一律发开启通知，不限间隔时长；
        // 历史默认文案（含第六轮误写版）升级自动收敛，自改文案不动）。
 // 升 38——服务器开关消息三条默认文案换新
        // （server-notify.shutdown / restart / crash 的 message；历史默认
        // 文案升级自动收敛，自改值不动；无新增键）。
 // 升 37——副标题灰度改为 106（render.subtitle-card-gray
        // 默认 80 → 106 = 与项目卡 item-card-gray 相同；历史默认 40 / 56 / 80
        // 升级自动收敛，自改值不动；无新增键）。
 // 升 36——新增集群与服务器开关消息键
        // （bot.cluster.name / bot.cluster.members / commands.切换服务器 /
        // server-notify 段八键）与两个消息模板（cluster-single /
        // cluster-list-fallback）；「查询open ID」旧名开关键 8 个变体进
        // 废弃键清单（别名兜底已下线）。
 // 升 35——新增两键（只加新键+默认值，不做任何旧值迁移）：
        // qq-bind.max-players-per-qq（每个 QQ 账号最多能绑定多少个玩家，默认 1，
        // 只能等于或大于 1，配 0 / 负数按 1 处理）与多玩家数字选择机制
        // （无独立配置键：选择有效期固定 2 分钟）；新增消息模板 bind-limit /
        // select-player / select-invalid；同时 QQ 绑定开启提醒不要开白名单。
 // 升 34——副标题灰度改为 80（render.subtitle-card-gray
        // 默认 106 → 80 = 与标题框 title-card-gray 相同，回归 1.7.0 轻卡观感，
        // 用户口径「把副标题默认灰度改为 80」；历史默认 40 / 56 / 106 升级
        // 自动收敛，自改值不动；无新增键）。
 // 升 33——副标题灰度对齐项目卡（render.subtitle-card-gray
        // 默认 56 → 106 = 与 render.item-card-gray 相同，用户口径「副标题框的
        // 默认灰度换成和项目框一样的灰度」；历史默认 40 / 56 升级自动收敛，
        // 自改值不动）+ 副标题小标签配色回退 1.7.0 查在线同款固定灰
        // 0x9FB3C8（五轮自适应双色 / 1.7.3.1 连续对比度配色整体回退，无配置变化）。
 // 升 32——新增三键（render.custom-render-threads 段：
        // enabled 默认 false / render-threads 默认 2 / avatar-threads 默认 8，
        // 自定义图片渲染线程开关开启后生效，改后需重启）+ 副标题灰度旧默认
        // 40 → 56 一次性收敛（初版太浅看不出卡片底色；用户自改值不动）+
        // 渲染视觉修正（标题 padding / 徽标灰度 +36 / 性能卡等距 / 综合状态 /
        // 渲染耗时副标题格，无配置变化）；
 // 升 31——新增三键（只加新键+默认值，不做任何旧值迁移）：
        // render.subtitle-card-gray（副标题灰度，默认 40 = 玩家名片玩家名称项 +
        // 五张卡片副标题条（服务器 / 更新时间 / 状态），明显低于标题卡 80 与
        // 项目卡 106）、leaderboard.page-size（排行榜单页上限，全局：在线
        // 排行榜 / 财富榜共用，默认 20，旧版硬编码 15）、同时标题卡改全宽化
        // （模糊 + 灰度 + 圆角边缘）与今日在线跨天误报修复（无配置变化）；
 // 升 29——新增四键（只加新键+默认值，不做任何旧值迁移）；
        // 同版追加注释精简刷新：升 30——无新增键，仅以新版 config.yml
        // 模板重写全部注释（删版本标注、简化表述），用户已改值一律原样保留；
        // 仅标题框旧默认 96 → 80 一次性收敛（接线改版，见重建器与 reload）
        // image-download.enabled（图片下载功能总开关，默认 true）、
        // render.title-card-gray（标题框黑度，默认 80 = 四张卡片顶部标题区，
        // 比项目卡片略浅）、
        // render.item-card-gray（项目卡片黑度，默认 106 = 中间偏深值）、
        // qq-bind.checkin.points-reward（签到点券奖励，默认 0 关闭）
 // 升 28——无新增键纯注释刷新（卡片背景图说明段补 /hbkrg bpng
        // 图片包下载与 /hbkrg bpngsz 一键切换的用法说明）
        // 升 50——1.7.5.9：①chat-format.group-sender-name（1.7.5.8）整体废弃
        // 删键，替换为 chat-format.qq-forward-display-name（默认 group_nickname）/qq_nickname 二选一，
        // 仅作用于全量转发；②qq-bind.restrict-timeout-seconds 新增（Fabric 端未绑定
        // 限制策略超时踢出秒数，默认 120）；③menu 模板比对路径改为删除重建。
        // 1.7.5.8 曾把 config-version 升到 49（group-sender-name 新键），49 安装
        // 升 50 时旧键值一并删除（历史值无迁移意义——两种方案的键语义不同，
        // group/player 取值不属于新键取值域，按新键默认 group_nickname 生效）。
        // 升 51——1.7.5.9 覆盖轮（同号重发，用户指令「转发不用配置了，直接统一
        // 全部默认显示群昵称」）：qq-forward-display-name（升 50 新增）整体废弃
        // 删键——转发显示名不再配置，全量转发与 /发信息 统一固定为群昵称
        // （消息事件返回的唯一昵称字段：群名片优先、未设置即 QQ 昵称）；
        // 无论装过 49（group-sender-name）、50（qq-forward-display-name）
        // 还是更早版本，升 51 时两个历史键都自动删除；其余升 50 变更
        // （restrict-timeout-seconds 新键 / menu 删除重建）保持不变。
        // 升 52——1.7.6：三个新键（只加不改）：①variable-fetch.total-playtime-source
        // （总在线时长获取源：save-data 服务器存档数据 / plugin 插件统计 /
        // variable 变量，默认 variable 与历史行为一致，save-data 读不到自动
        // 回退变量 → 插件统计）；②qq-bind.fake-player-whitelist（Fabric 端假人
        // 白名单名单，配合连接自动检测一并豁免未绑定限制）；
        // ③render.real-glass（真实玻璃渲染测试开关，默认关闭）。
        // 升 53——1.7.6 覆盖轮：删键 render.real-glass（真实玻璃渲染测试功能
        // 整体下线，恢复原毛玻璃渲染；无论装过 52 还是更早版本，升级时
        // 自动删除该键与注释）；其余升 52 变更保持不变。
        // 升 54——1.7.6 三次覆盖轮：①variable-fetch.total-playtime-source 默认
        // variable → save-data（用户口径「总在线时长信息源默认改为服务器存档」；
        // 旧默认 variable 是 52 首发 fillMissing 写入而非用户意图，升级自动
        // 收敛，自选 plugin/save-data 不动）；②语义变更无新键：在线排行榜
        // 存档源改为直接枚举服务器数据（usercache 全量 + stats 目录补充，
        // 不再以 QQ 绑定为入口——没开绑定的服务器也能出榜）；
        // ③bot.groups 只写一对引号 ""（或纯空白）视为未填写（自动绑定与
        // 群白名单判定不再误判已配置）。
        // 升 61——1.7.6.4（用户口径「消息模板更新机制修改：默认改为全部
        // 删掉替换为插件内置，配置文件可添加白名单」）：
        // ①新键 messages.keep-files（模板白名单，默认空）：名单里的模板
        // 文件不更新不替换保留原样，名单外的模板每次启动 / 重载重置为
        // 插件内置最新默认（MessageTemplates.initialize 机制重写，旧版
        // 释放记录指纹机制整体下线，.release-record.json 自动清理）；
        // ②无键变更：三个状态散文件（cluster-selection.yml / command-state
        // 及旧版 command-state.properties / server-notify-state.properties）
        // 补入 DataLayout 迁移名单移入 globalconfig/（读写点同步改接）；
        // 死亡播报 {message} 自动带玩家名 + 插件/模组自定义死亡文案优先
        // （无新键）；AI 网页读取开启时提示词自动补搜索引导 + 插件更新
        // 替换时「技能」段自动刷新为本版内置（globalconfig/.prompt-skill-
        // version 版本记录，无新键）。
        // 升 62——1.7.6.4 覆盖轮（用户口径「修改死亡播报玩家昵称和死亡原因
        // 分开（配置记得升级修改）」「死亡播报添加一个配置开关（默认开），
        // 当关闭时，死亡原因只展示插件内置的原版死亡原因，其他死亡原因统一
        // 显示“死了”」「玩家昵称和死亡原因中间有一个空格」）：
        // ①新键 player-events.death.custom-causes（默认 true）：开启时其他
        // 插件 / 模组改写的死亡文案优先原样采用（行为与 1.7.6.4 首发轮一致）；
        // 关闭时只用内置的原版死亡原因表，其余统一「死了」；
        // ②默认文案 player-events.death.format 由「[游戏] {message}」改为
        // 「[游戏] {name} {message}」——昵称与死因分开、中间一个空格，
        // {message} 不再自动拼玩家名（出口改为剥除自定义文案开头的死者名）；
        // 升级时旧默认值自动收敛为新默认，自改过文案的不动。
        // 升 63——1.7.6.5（用户口径「表情文案：游戏内兜底文案改为（只想
        // 发个表情，奈何游戏不允许），可通过配置文件修改」+「把AI网页爬取
        // 功能默认改为开（已有关的不自动修改）」）：
        // ①新键 ai.memes.game-fallback-text（游戏内表情兜底文案，默认
        // 「（只想发个表情，奈何游戏不允许）」——1.7.6.4 的「可奈何」去
        // 「可」字）：AI 只输出了表情包标记时游戏内无法显示图片，回复
        // 这条文案代替空白（QQ 群正常发图不受影响）；
        // ②ai.crawler.enabled 默认 false→true（1.7.6.3 四次覆盖轮至
        // 1.7.6.4 期间默认关，1.7.6.5 改回默认开）——**不做任何旧值收敛**：
        // 磁盘里已写 false 的服务器保持关闭不受影响，缺键（新装 / 老版本
        // 升级）按新默认 true 补入（fillMissing 只补缺不覆盖）；
        // ③同轮无键变化：游戏内 AI 唤醒消息兼容格式化聊天模组/插件
        // （三端监听器拆分，见 GameChat/NeoForgeEvents/FabricEvents）、
        // 网页爬取安全机制加固（不下载任何东西/防注入/SSRF 收紧，见
        // WebCrawler）、提示词迁移的缺键爬虫默认同步改开（旧版本无
        // ai.crawler.enabled 键按开，与升级后新默认一致，见
        // migrateSystemPromptToPromptFile）。
        // 升 64——1.7.6.7（用户口径「添加签到获得的经济可以设置成随机的
        // （如：0~100）」+「添加指令 /hbkrg qifx <内容> 让机器人在填写的群
        // 中都发送这条消息（管理员）」）：
        // ①qq-bind.checkin.reward 支持随机区间写法：固定数额 reward: 100.0
        // （旧写法，行为不变）之外新增随机区间 reward: 0~100（每次签到在
        // 区间内随机发放，含两端；两端都是整数时抽整数）——无新键，纯解析
        // 升级（CheckinRewardSpec），已写数字的服务器行为零变化；写错的值
        // 回退默认 100.0 并记文件日志；金币奖励是否启用按区间上界判定
        // （0~100 视为启用；reward: 0 / 0~0 视为关闭）；
        // ②无键变更：/hbkrg qifx <内容> 管理员群发消息指令（三端命令层 +
        // QClient.broadcastAdminNotice，游戏内与控制台均可执行，内容上限
        // 1200 字，超长 / 未连接 / 未配置群直接提示不发）。
        // 升 65——1.7.6.8 覆盖轮（用户口径「修复 QQ 连接文案配置会自动
        // 变成 ["&c===== QQ 绑定验证 =====", ...] 的问题，正确的应该是
        // - "..." 逐行」）：无新键，纯重建格式修复——升级重建回填时
        // 列表一律渲染成行内 JSON 样式单行，qq-bind.kick-message（模板
        // 中唯一的块状列表键）等多行文案被压成一行；YamlTextMerge 已改
        // 为回填跟随模板书写风格（块状键块状项行）。升 65 让所有存量
        // 配置（含已被压成单行的）在下次启动时触发一次重建，自动把
        // 压扁的列表恢复成模板的逐行书写风格（用户已有值原样保留）。
        // 升 66——1.7.6.9（用户口径「QQ 群里其他 bot 发图片，游戏里会直接
        // 转发图片链接」+「配置文件可以设置 QQ 群消息转游戏的屏蔽用户，填
        // QQ 号，支持屏蔽 Bot」）：①新键 chat-format.blocked-senders（名单内
        // 成员 / 机器人的消息不转发进游戏，空 = 不屏蔽，reload 即时生效）；
        // ②无新键行为修复：发送者为机器人（author.bot=true）且正文是图片
        // 直链时，转发进游戏前替换为「[图片]」占位，不再透出整条链接。
        private const val CURRENT_CONFIG_VERSION = 66
        // 升 60——1.7.6.3 二次覆盖轮（用户口径「单次网页爬取上限改为8次，
        // 多层爬取上限默认改为4次」+「确保每个配置都有注释」）：
        // ①两个上限拆成两个键分开配置：ai.crawler.max-pages 语义明确为
        // 「单次回答最多读取的网页总数（各层累计）」默认 3→8；新增
        // ai.crawler.max-layers（多层深入的最大层数，第 1 层 = 入口/搜索页，
        // 默认 4）；②对话循环达上限（页数/层数任一先到）时不再直接断路：
        // 追加一轮「预算用尽」反馈让模型基于已读内容把回答说完（旧版多层
        // 深入中途达上限时用户只能拿到一句死路提示，见 AiChat.runConversation
        // 与 AiChat.exhaustedFeedback）；③三端 config.yml 全键注释覆盖
        // （每个配置键都有注释，无注释键补齐）。
        // 升 59——1.7.6.3 覆盖轮（用户口径「简化是注释简化」+「恢复三个键」+「多层爬取上限可配置」+「重构插件文件夹结构」）：
        // ①注释简化：最近新增配置段（AI 表情包/提示词/网页读取、集群多卡、
        // 假人白名单、假人列表、总在线时长源等）注释精简为每段一两行、
        // 每键一行（键与行为不变）；②恢复三个键（升 58 误删，用户口径
        // 「恢复以下删除的键」）：ai.memes.max-per-reply（默认 1）/
        // ai.crawler.timeout-seconds（默认 10）/ai.crawler.max-chars
        //（默认 6000）——ai.memes.folder 不恢复（表情包文件夹固定 guaipng）；
        // ③ai.crawler.max-pages 为多层爬取上限（默认 3，明确注释）；
        // ④插件数据目录重构：根目录只留 config.yml/提示词/guaipng/img，
        // 其余（QUUID/logs/Markdown/cache/ai-context.yml/fake-players.json/
        // stats.yml/openids.yml）自动迁入 globalconfig/ 子目录（迁移在
        // initialize 最早阶段执行，见 DataLayout）。
        // 升 58——1.7.6.3（用户口径「把AI网页抓取功能变为正式版」+「简化最近新增的配置文件」）：
        // ①AI 网页读取转正式功能：ai.crawler.enabled 默认关→开（旧测试期的
        // 关闭默认是插件写入而非用户意图，升级自动收敛为开，自行改过的不动；
        // 不需要的服主可在配置里改回 false）——**四次覆盖轮已把默认改回关并
        // 移除该收敛块**（见 DEFAULT_VALUES 注与 ConfigFileRebuilder），老版本
        // 升级不再被强制打开；ai.crawler.max-pages 默认 2→3
        //（支持多次多层读取：搜索页 + 逐层深入）；②配置简化删四个调优键
        //（升级自动删键，行为固定为原默认值）：ai.memes.folder（表情包文件夹
        // 固定 guaipng）/ ai.memes.max-per-reply（每条回复最多 1 张）/
        // ai.crawler.timeout-seconds（超时固定 10 秒）/ ai.crawler.max-chars
        //（单页正文固定 6000 字符）；③旧知识库文件夹自动清理（1.7.6.2 首发
        // 轮及更早生成的 knowledge 文件夹：空/只剩说明文件自动删，有用户
        // 文件保留提示——见 initialize 的 cleanupLegacyKnowledgeFolders）。
        // 升 56——1.7.6.2：①ai.memes（表情包：enabled/folder/max-per-reply，
        // 默认开/guaipng/1）；②ai.knowledge（知识库文件夹检索：enabled/
        // folder/max-chars，默认开/knowledge/2000，升 57 已删）；③ai.crawler（网页爬取：
        // enabled/max-pages/max-chars/timeout-seconds，默认关/2/6000/10，
        // 测试功能，升 58 转正式）；④bot.cluster.show-multi-cards（集群查在线/查性能多卡
        // 显示开关，默认关）。
        // 升 57——1.7.6.2 覆盖轮（同号重发）：①AI 知识库改为提示词单文件：
        // ai.knowledge 整段废弃删键（knowledge 文件夹检索方案下线），
        // 新键 ai.prompt-file（默认 提示词.md，插件目录单文件，角色设定与
        // 专属知识都写在里面）；②ai.system-prompt（角色设定，历史一直存在）
        // 同步废弃删键——旧值在配置重建前自动迁入提示词文件（见
        // initialize 的 migrateSystemPromptToPromptFile，迁移先行保住用户
        // 自定义内容）；③表情包文件夹 guaipng 与提示词文件改为启动即默认
        // 生成（不再等首次 AI 对话）；④AI 网页读取失败时统一返回无技术
        // 细节的失败文案（HTTP 状态码只写文件日志，不回传模型）。
        // 升 55——1.7.6.1（用户口径「修复在线排行榜假人插件的假人时长也在
        // 排行榜里面的问题」+「查在线额外显示一个假人列表」）：①新键
        // online-list.show-fake-players（默认关，开启后 /查在线 主列表只显示
        // 真实玩家、底部额外显示「假人在线」小节）；②语义变更无新键：
        // 假人插件假人不再计入在线排行榜（连接空/回环/内存连接或
        // qq-bind.fake-player-whitelist 名单命中，登记于数据目录
        // fake-players.json）；③qq-bind.fake-player-whitelist 语义扩展为
        // 全端假人识别名单（Fabric 端未绑定限制豁免照旧）。只加新键不改旧值。

        /**
         * 历史路径搬家表（旧路径 → 新路径，1.6.0 版本 17 迁移；
         * 配置重建器与下方 reload 迁移逻辑共用同一张表）。
         */
        internal val LEGACY_PATH_MOVES = listOf(
            "qq-bind.render.gc-after-render" to "render.gc-after-render",
            "qq-bind.render.result-cache-seconds" to "render.result-cache-seconds",
            "qq-bind.render.info-card-builtin-background" to "render.info-card-builtin-background",
            "qq-bind.render.online-list-builtin-background" to "render.online-list-builtin-background",
            "qq-bind.leaderboard.top" to "leaderboard.top",
            "qq-bind.leaderboard.builtin-background" to "leaderboard.builtin-background",
            // 升 41：指令替换与合并（旧键值迁移到新键，见 CURRENT_CONFIG_VERSION 注释）
            "commands.帮助" to "commands.菜单",
            "commands.AI对话上下文" to "commands.AI管理",
            "messages.help" to "messages.menu",
        )

        /**
         * 历史废弃键清单（配置重建器回填时跳过；与 reload 里清理列表一致）。
 * 新增 render.performance.style（液态玻璃样式已移除，
         * 卡片固定原版毛玻璃深色；透明度统一走 render.global-opacity）。
         */
        internal val REMOVED_CONFIG_KEYS = listOf(
            "agent", "audit", "whitelist", "query-online", "motd.text", "commands.个人信息",
            "qq-bind.leaderboard.random-background", "ai.context-global", "render.gc-after-render",
            "render.idle-gc-hint",
 // 升 48：AI 回复引用开关已并入 ai.reminder-mode 三选一（升级时
            // 先归一用户偏好再删键，见 reload 迁移逻辑）
            "ai.reply-quote",
 // 升 50：1.7.5.8 的 group-sender-name 已被 1.7.5.9 的
            // qq-forward-display-name 取代（方案覆盖：官方接口单昵称字段口径；
            // player=绑定玩家名模式随上轮方案一并废弃），升级时直接删键
            "chat-format.group-sender-name",
 // 升 51：1.7.5.9 覆盖轮——qq-forward-display-name（升 50 新增）也废弃：
            // 转发显示名统一固定为群昵称不再配置，升 51 直接删键（含首发
            // 1.7.5.9（cv50）用户配置里的残留键）
            "chat-format.qq-forward-display-name",
 // 升 53：1.7.6 覆盖轮——真实玻璃渲染测试功能整体下线，
            // render.real-glass（升 52 新增）随源码一并移除，升级时直接删键
            "render.real-glass",
 // 升 57：1.7.6.2 覆盖轮——①ai.system-prompt（角色设定）并入提示词
            // 文件（迁移在配置重建之前执行，见 initialize；删键只清理配置本体）；
            // ②ai.knowledge 整段废弃（知识库改为提示词单文件，knowledge 文件夹
            // 检索方案下线；已放进去的 txt/md 不受影响，可把内容整理进提示词文件）
            "ai.system-prompt",
            "ai.knowledge",
 // 升 58：1.7.6.3——配置简化删四个调优键（升 59 已恢复其中三个，
 // 仅 ai.memes.folder 保持删除：表情包文件夹固定 guaipng，自定义过
 // 文件夹名的服主启动时日志提示把图片移入 guaipng）
            "ai.memes.folder",
            "render.performance.show-tps", "render.performance.show-mspt",
            "render.performance.show-memory", "render.performance.show-cpu",
            "render.performance.show-online",
            "render.performance.style",
 // /在线服务器 与 /motd 命令已删除（开关与模板映射一并清理）
            "commands.在线服务器", "commands.motd", "messages.server-status",
            "messages.motd-usage", "messages.motd-query-failed", "messages.motd-offline",
            "messages.motd-error", "messages.motd-status",
 // 「查询open ID」旧名别名已下线，旧配置里
            // 写死的开关键一并清理（现名 commands.查信息）
            "commands.查询open ID", "commands.查询Open ID", "commands.查询open id",
            "commands.查询Open id", "commands.查询openID", "commands.查询OpenID",
            "commands.查询openid", "commands.查询OPENID",
 // 本地头像获取链路移除（统一在线获取）；
            // 原版遮罩样式与整图透明度移除（只保留毛玻璃，模糊度改 blur-strength）
            "render.avatar-fetch-priority", "render.background-style", "render.global-opacity",
            // 升 41：原「清除当前上下文」命令已并入 /AI管理（开关值从
            // commands.AI对话上下文 迁移到 commands.AI管理，本键不再单独存在）
            "commands.清除当前上下文",
 // 注：server-notify.restart-window 已恢复
            //（180 秒重启判定窗口，见上方 CURRENT_CONFIG_VERSION 注释）
        )

        /**
         * 支持开关的群命令名单（1.5.2：查信息更名对应个人信息卡片命令，新增 查询open ID；
 * 新增金币榜；更名财富榜；移除 在线服务器 与 motd；
 * 查询open ID 更名为 查信息，查信息（玩家统计卡片）
 * 更名为 玩家名片；新增 切换服务器（多服务器
         * 集群指令），旧名「查询open ID」的别名兜底全部下线）。
         */
        private val COMMAND_NAMES = listOf(
            "查信息", "玩家名片", "绑定", "重新绑定", "查在线", "查性能", "在线排行榜", "财富榜", "发信息",
            "执行命令", "执行", "管理员执行", "全量", "菜单",
            "AI管理", "黑名单", "解除黑名单", "签到", "切换服务器",
        )

        /**
         * 命令别名表（别名 → 主命令）。
         * 别名与主命令共用 commands 段里的开关；别名不出现在快捷指令菜单与
         * commands 配置段（dispatch 层按别名命中后仍查主命令开关值）。
 * 「在线」为 /查在线 的输入别名；
 * 「金币榜」为 /财富榜 的旧名别名——1.7.4 移除（更名已两个
         * 大版本周期，配置迁移 1.6.2 时已完成，官网与配置注释同步清理）；
 * 「查询open ID」及其 8 个大小写变体别名全部
         * 移除（用户指令「那些旧版指令兜底都去掉」，指令只认现名）。
         */
        private val COMMAND_ALIASES = linkedMapOf(
            "在线" to "查在线",
        )

        /**
 * 全部消息模板 ID。默认文件名 = <ID>.md（位于数据目录 Markdown/ 下，
         * 首次启动自动释放默认模板；messages.<ID> 可改为自定义文件名）。
         * 与 MessageTemplates.TEMPLATE_IDS 保持一致。
         */
        private val MESSAGE_TEMPLATE_IDS = listOf(
            // 通用
            "command-disabled", "no-admin-permission", "query-too-frequent", "server-busy",
            "image-send-failed", "manager-not-ready", "manager-not-ready-bind",
            "manager-not-ready-retry", "manager-not-ready-bind-retry", "qq-unknown",
 // server-status 与 motd-* 五个模板已随 /在线服务器、/motd 命令移除
            // QQ 绑定
            "bind-usage", "bind-usage-fallback", "bind-disabled", "bind-error", "bind-success", "bind-invalid",
            "bind-limit", "select-player", "select-invalid",
            // 签到
            "checkin-disabled", "checkin-not-bound", "checkin-data-error", "checkin-time-error",
            "checkin-already", "checkin-success-no-economy", "checkin-reward-invalid",
            "checkin-success", "checkin-pay-error",
            // 查信息
            "info-bind-disabled", "info-closed", "info-not-bound", "info-target-not-bound", "info-render-failed",
            // 查在线
            "online-data-unavailable", "online-render-failed",
 // 查性能
            "performance-render-failed",
            // 在线排行榜
            "leaderboard-no-data", "leaderboard-render-failed",
            // 金币排行榜
            "coins-leaderboard-no-economy", "coins-leaderboard-no-data", "coins-leaderboard-render-failed",
            // 查询 OpenID
            "openid-self", "openid-lookup",
 // 多服务器集群（cluster-single 单服提示 /
            // cluster-list-fallback 按钮不可用时的纯文本服务器列表）
            "cluster-single", "cluster-list-fallback",
            // 发信息
            "forward-disabled",
            // AI 对话
            "ai-context-usage", "ai-context-on", "ai-context-off", "ai-context-cleared",
            "ai-manage-disabled", "ai-chat-empty", "ai-chat-error",
            // 黑名单
            "blacklist-empty", "blacklist-list", "blacklist-added-kicked", "blacklist-added",
            "blacklist-removed", "unblacklist-empty", "unblacklist-list",
            // 重新绑定
            "rebind-success", "rebind-not-bound",
            // 菜单
            "menu",
            // 命令执行
            "invalid-params", "bridge-error", "sent-request", "execute-failed", "full-amount-toggled",
        )

        /** 全部默认配置值（用于补齐缺失键；1.6.7.2：from-group 新默认带 §b 染色）。 */
        private val DEFAULT_VALUES: Map<String, Any> = linkedMapOf(
            CONFIG_VERSION_PATH to 24,
            "bot.app-id" to "",
            "bot.secret" to "",
            "bot.name" to "KERONGPenguin",
            "bot.groups" to emptyList<Any>(),
 // 多服务器集群（多台服务器共用同一 QQ 机器人
            // 凭据时配置；name = 本服在按钮上显示的名称，members = 全部成员
            // 名称列表[含自己]，各服必须完全一致；未配置 / 少于 2 个成员时
            // 集群逻辑全部旁路，单服行为零变化）
            "bot.cluster.name" to "",
            "bot.cluster.members" to emptyList<Any>(),
            "bot.button-cooldown-seconds" to 5,
 // 服务器开关消息（配置口径与 HuHoBot 的
 // server-notify 段一致，默认全部开启）；默认文案
            // 去表情 + 新增 start 段（普通开机）与 restart-window（180 秒
            // 重启判定窗口）
            "server-notify.enabled" to true,
            "server-notify.restart-window" to 180,
            "server-notify.shutdown.enabled" to true,
            "server-notify.shutdown.message" to "[状态]\n服务器已正常关闭",
            "server-notify.restart.enabled" to true,
            "server-notify.restart.message" to "[状态]\n服务器重启完毕，已正常运行(o‿∩)",
            "server-notify.start.enabled" to true,
            "server-notify.start.message" to "[状态]\n服务器已开启！！(≧∇≦)/",
            "server-notify.crash.enabled" to true,
            "server-notify.crash.message" to "[状态]\n服务器....",
 // 断线重连过程提示开关（起默认防刷屏：控制台只输出本轮第 1 次 /
            // 最后一次 / 成功 / 超时里程碑，中间过程写文件；false = 里程碑过程提示也不输出；
            // 重连成功与重连超时后的 /hbkrg chs 恢复指引不受此开关影响，始终输出）
            "bot.reconnect-notify" to true,
 // 更新检查开关（启动后异步访问官网版本文件，发现新版本时控制台提示
            // 版本号 / 下载页 / 简要日志；检测失败仅一句话提示，细节进日志）
            "update-check.enabled" to true,
 // 更新检查镜像源（官网域名不可达时回退：默认官网服务器 IP 直连；
            // 填 off 关闭镜像回退只试主源；也可填自建镜像地址）
            "update-check.mirror-url" to "",
            "serverName" to "KERONGPenguin",
            "chat-format.from-game" to "[游戏] <{name}> {message}",
 // 新默认仅染 QQ 字样（§b 青色），§r 重置后再接玩家名
            "chat-format.from-group" to "[§bQQ§r] {name}: {message}",
            "chat-format.post-chat" to true,
            "chat-format.start-with" to "#",
 // 1.7.6.9 新键：群消息转游戏的屏蔽用户名单（QQ 号 / OpenID，支持 Bot）
            "chat-format.blocked-senders" to java.util.Collections.emptyList<String>(),
            "player-events.join.enabled" to true,
            "player-events.join.format" to "[游戏] {name} 加入了服务器",
            "player-events.quit.enabled" to true,
            "player-events.quit.format" to "[游戏] {name} 离开了服务器",
 // 死亡播报三键（1.7.6.4 覆盖轮补入 DEFAULT_VALUES：此前仅靠模板 / 重建
 // 器写入，重建失败兜底路径缺键补齐时同样能补入）；enabled 默认关、
 // format 默认昵称与死因分开、custom-causes 默认开
            "player-events.death.enabled" to false,
            "player-events.death.format" to "[游戏] {name} {message}",
            "player-events.death.custom-causes" to true,
            "markdown.queryOnline" to "online.md",
 // query-online.image-output 已移除（markdown 关闭时自动启用图片输出）
            // 默认 Auto：自动检测混合端，纯 Spigot/Paper 不再误提示“已启用混合控制台”
            "command-sender" to "Auto",
            "motd.server-ip" to "",
            "motd.server-port" to 0,
            "motd.api" to "http://motd.txssb.cn/api/app_img?ip={ip}&port={port}&dark=true&lang=zh-CN",
 // motd.text（文本模板）已移除
            "motd.post-img" to true,
 // 默认 false = /查在线 走渲染图片输出（旧用户已保存值不受影响）
            "motd.use-markdown" to false,
            "filter-regex" to emptyList<Any>(),
            "admin.mode" to "qq",
            "admin.openids" to emptyList<Any>(),
            "features.full-amount" to false,
 // 图片下载功能总开关（关闭后 /hbkrg bpng 列表与下载入口
            // 直接回复「管理员已关闭图片下载功能」；bpngsz 不受影响）
            "image-download.enabled" to true,
            "custom-commands" to emptyList<Any>(),
            "qq-bind.enabled" to false,
 // 假人白名单（1.7.6 Fabric 首发用于未绑定限制豁免；1.7.6.1 起全端
 // 生效）：名单里的玩家名视为假人插件假人——Fabric 端跳过未绑定限制
 // （内存 / 回环连接自动豁免，检测不到的手动填名，大小写不敏感），
 // 所有端都不再计入在线排行榜、/查在线 开启假人列表后划入假人小节；
 // 空列表 = 仅自动检测
            "qq-bind.fake-player-whitelist" to java.util.Collections.emptyList<String>(),
            "qq-bind.personal-info" to true,
            "qq-bind.code-expire-minutes" to 10,
            "qq-bind.code-length" to 5,
 // 每个 QQ 账号最多能绑定多少个玩家（默认 1 = 旧版单绑定行为；
            // 只能等于或大于 1，配 0 / 负数按 1 处理；名下多个玩家时查信息 /
            // 查询open ID / 重新绑定 / 签到等指令会先让用户数字选择）
            "qq-bind.max-players-per-qq" to 1,
            "qq-bind.checkin.enabled" to false,
            "qq-bind.checkin.prefix" to "[签到]",
            "qq-bind.checkin.reward" to 100.0,
 // 签到点券奖励（经 PlayerPoints 发放；0 = 不发点券，
            // 未装 PlayerPoints 时优雅跳过）
            "qq-bind.checkin.points-reward" to 0,
 // 渲染设置迁至顶层 render 段（查在线 / 卡片渲染不依赖 QQ 绑定）；
 // gc-after-render 已移除（改确定性 flush 释放，见 CardRenderPool）
            "render.result-cache-seconds" to 60,
 // 头像磁盘缓存有效期（小时；默认 3，支持小数，0 = 关闭）
            "render.avatar-cache-hours" to 3,
 // 渲染空闲内存释放阈值（分钟，支持小数，0 = 关闭）
            "render.idle-release-minutes" to 15,
 // 图片渲染命令的用户冷却秒数（旧版硬编码 5 秒；0 = 关闭）
            "render.command-cooldown-seconds" to 5,
 // 全部图片渲染的内置背景开关（默认 true = 随 JAR 分发的深灰底图，
            // 关闭后随机用 img/ 目录图片，img 无可用图片时自动回退内置图）
            "render.info-card-builtin-background" to true,
            "render.online-list-builtin-background" to true,
 // 查性能卡片（/查性能，命令总开关 commands.查性能）；
 // 指标固定四项（TPS / MSPT / 内存 / CPU），show-* 单项显隐已移除
            "render.performance.builtin-background" to true,
 // 性能数据缓存默认 5 → 60（渲染慢的服推荐保持开启）
            "render.performance.cache-seconds" to 60,
 // 查性能在线人数卡的最大人数来源
            // （real = 服务器真实最大人数（默认）；motd = 其他插件修改过的展示人数，
            // 即 MOTD 里显示的人数，取自最近一次玩家 ping 服务器时的值，
            // 无人 ping 过时回退真实值；模组端无此事件恒用真实值）
            "render.performance.max-players-source" to "real",
 // 毛玻璃模糊度（0-100，越大越模糊，0 = 不模糊；只模糊卡片
            // 背后的背景，卡片外保持清晰）
            "render.blur-strength" to 50,
 // 卡片底色黑度（0-255 半透明黑 alpha）；title =
 // 四张卡片顶部标题区（默认 80 比项目卡片略浅，前这些区域
            // 硬编码半透明白调不动）；item = 列表容器（玩家名片统计面板 +
            // 查在线 / 排行榜 / 查性能容器，默认 106 = 旧值 120 与浅值 64
            // 中间偏深）
            "render.title-card-gray" to 80,
            "render.item-card-gray" to 106,
            // 副标题灰度（0-255 半透明黑 alpha）：玩家名片玩家名称项 +
            // 五张卡片副标题条（服务器 / 更新时间 / 渲染耗时）；
            // 默认 106 与项目卡片相同
            "render.subtitle-card-gray" to 106,
 // 自定义图片渲染线程（高级，默认关闭 = 自动模式：
            // 渲染池 CPU 核数一半 1~4 线程、头像下载池 8 线程）；开启后线程数
            // 用下方两键；线程池首次渲染时创建，改后需重启生效；⚠ 线程数
            // 越大 CPU 争抢越强，不建议超过物理核数一半
            "render.custom-render-threads.enabled" to false,
            "render.custom-render-threads.render-threads" to 2,
            "render.custom-render-threads.avatar-threads" to 8,
 // 在线排行榜（从 qq-bind.leaderboard 迁至顶层）
            "leaderboard.top" to 15,
 // 排行榜单页上限（全局：在线排行榜 / 财富榜共用；
            // 超出自动分多张图发送；旧版硬编码 15）
            "leaderboard.page-size" to 20,
            "leaderboard.builtin-background" to true,
 // /查在线 假人列表开关（1.7.6.1，默认关）：开启后主列表只显示
 // 真实玩家，底部额外显示「假人在线」小节（当前在线的假人插件假人；
 // 同口径的假人也不再计入在线排行榜）；关闭时全部混排与旧版一致
            "online-list.show-fake-players" to false,
 // 金币排行榜（配置与在线排行榜一致）
            "coins-leaderboard.top" to 15,
            "coins-leaderboard.builtin-background" to true,
 // 经济别名（留空 = 默认「金币」；填写后所有输出的金币字样替换为该名称）
            "economy-alias" to "",
 // 变量获取信息（查信息卡片的指定项目改读 PlaceholderAPI 变量输出；
            // 默认关闭；变量留空 / 解析失败自动回退插件自带数据）；
 // 新增 player-name（玩家名，查信息 / 排行榜生效）、
            // tps（查性能生效）与 custom-items（自定义玩家名片项目：段名=项目ID，
            // 子键 项目名称 / 获取变量；正常返回才展示）
            "variable-fetch.enabled" to false,
            "variable-fetch.total-playtime" to "",
 // 1.7.6 三次覆盖轮：总在线时长获取源默认改存档（save-data 服务器
            // 存档数据——名片读不到回退变量→插件统计、排行榜直枚举服务器
            // 全部玩家；plugin 插件统计 / variable 变量优先）
            "variable-fetch.total-playtime-source" to "save-data",
            "variable-fetch.today-playtime" to "",
            "variable-fetch.coins" to "",
            "variable-fetch.points" to "",
            "variable-fetch.title" to "",
            "variable-fetch.player-name" to "",
            "variable-fetch.tps" to "",
            "variable-fetch.custom-items" to java.util.LinkedHashMap<String, Any>(),
            "ai.enabled" to false,
            "ai.server-enabled" to false,
            "ai.server-prefix" to "ai",
            "ai.server-output-prefix" to "[AI]",
            "ai.qq-output-prefix" to "[AI]",
            "ai.base-url" to "https://api.deepseek.com",
            "ai.api-key" to "",
            "ai.model" to "deepseek-chat",
            "ai.url-auto-append" to true,
            "ai.context-limit" to 6,
            "ai.at-enabled" to true,
            "ai.reminder-mode" to "",
 // 1.7.6.3 覆盖轮恢复的三键（升 58 曾随"配置简化"删除，用户口径恢复；
 // 默认值与历史版本一致）；二次覆盖轮：max-pages 默认 3→8 +
 // 新增 max-layers（多层层数上限，默认 4，与页数上限分开两个键）；
 // 四次覆盖轮：crawler.enabled 默认 开→关（用户口径「AI搜索默认配置
 // 改为关」；不升 config-version、不做旧值收敛——已开的服务器保持
 // 开启，自行关闭即可；升 58 的 false→true 收敛块已同步移除，
 // 老版本升级不再被强制打开）
 // 1.7.6.5：crawler.enabled 默认 关→开（用户口径「把AI网页爬取功能默认
 // 改为开（已有关的不自动修改）」；不做旧值收敛——磁盘写了 false 的
 // 保持关闭，缺键 / 新装按新默认 true 补入）；新增
 // memes.game-fallback-text（游戏内表情兜底文案可配置，1.7.6.5）
            "ai.memes.enabled" to true,
            "ai.memes.max-per-reply" to 1,
            "ai.memes.game-fallback-text" to "（只想发个表情，奈何游戏不允许）",
            "ai.prompt-file" to AiPromptFile.DEFAULT_FILE_NAME,
            "ai.crawler.enabled" to true,
            "ai.crawler.max-pages" to 8,
            "ai.crawler.max-layers" to 4,
            "ai.crawler.timeout-seconds" to 10,
            "ai.crawler.max-chars" to 6000,
        ).apply {
 // 消息模板映射（每条回复 → Markdown 模板文件名，详见 config.yml 注释）
            for (id in MESSAGE_TEMPLATE_IDS) {
                put("messages.$id", "$id.md")
            }
 // 1.7.6.4 模板白名单：名单里的模板文件不更新不替换保留原样，
 // 名单外每次启动 / 重载重置为内置最新默认（见 MessageTemplates.initialize）
            put("messages.keep-files", emptyList<Any>())
            for (name in COMMAND_NAMES) {
                put("commands.$name", true)
            }
        }
    }
}
