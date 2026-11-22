package cn.kerong.penguin.spigot.manager

import org.bukkit.configuration.ConfigurationSection
import org.bukkit.configuration.file.YamlConfiguration
import org.bukkit.plugin.java.JavaPlugin
import java.io.ByteArrayInputStream
import java.io.File
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/**
 * 配置文件版本重建器：磁盘 config-version 低于 JAR 内置版本时，
 * 以 JAR 的新版 config.yml 全文（注释完整）为底重建用户文件。
 *
 * 流程：
 * 1. 历史路径搬家与废弃键清理先行套用；
 * 2. 用户已有的值逐项回填（旧文件中与 JAR 默认不同的项 + 旧文件
 *   特有的自定义键，如 markdown.* 自定义模板、自定义 commands.* 开关）；
 * 3. 回填走 [YamlTextMerge] 文本级合并——逐行替换值、保留全部注释与
 *   段落结构，不经 YAML 序列化重写，双端行为一致；
 * 4. 合并结果先试解析校验（解析失败 / 版本号不对则放弃重建走旧流程，
 *   用户旧文件不受影响），再原子替换落盘。
 *
 * 升级备份文件已移除（用户要求）——重建本身先校验后落盘，
 * 失败时旧文件分毫不动，无需额外备份文件。
 *
 * **旧默认值 → 新默认值的升级机制已移除**（用户要求）——
 * 升级只重建文件结构与注释，用户文件里已有的值一律原样保留，
 * 不再因「仍等于旧默认」而被换成新默认。
 *
 * 触发时机：ConfigManager.initialize() 在 saveDefaultConfig 之前调用；
 * 全新安装（无 config.yml）不触发，由 saveDefaultConfig 原样释放。
 */
internal object ConfigFileRebuilder {

    /**
     * 磁盘版本低于 [currentVersion] 时以 JAR 新版 config.yml 重建用户配置。
     *
     * @param legacyPathMoves 历史路径搬家表（旧路径 → 新路径，来自 ConfigManager）
     * @param removedKeys 历史废弃键清单（回填时跳过，来自 ConfigManager）
     * @return true = 已重建落盘（调用方后续 reload 即见新文件）
     */
    fun rebuildIfNeeded(
        plugin: JavaPlugin,
        currentVersion: Int,
        legacyPathMoves: List<Pair<String, String>>,
        removedKeys: List<String>,
    ): Boolean {
        val file = File(plugin.dataFolder, "config.yml")
        if (!file.isFile) return false
        val jarStream = try {
            plugin.getResource("config.yml")
        } catch (_: Throwable) {
            null
        } ?: return false
        val jarText = try {
            jarStream.use { it.readBytes().toString(StandardCharsets.UTF_8) }
        } catch (_: Throwable) {
            return false
        }

        // 磁盘树（无 defaults，纯用户文件内容；格式坏 → 放弃重建走旧流程）
        val disk = YamlConfiguration()
        try {
            disk.load(file)
        } catch (_: Throwable) {
            return false
        }
        val diskVersion = disk.getInt("config-version", 0)
        if (diskVersion >= currentVersion) return false

        // JAR 版本核对（与传入 currentVersion 不一致说明资源与代码不同步，保守放弃）
        val jar = try {
            loadYaml(jarText)
        } catch (_: Throwable) {
            null
        } ?: return false
        val jarVersion = jar.getInt("config-version", 0)
        if (jarVersion != currentVersion) {
            plugin.logger.warning("配置重建跳过：JAR 内置 config.yml 版本($jarVersion)与代码版本($currentVersion)不一致")
            return false
        }

        // 1. 历史路径搬家 + 废弃键清理（等价旧迁移逻辑，防止旧路径键被当自定义键回填）
        for ((old, new) in legacyPathMoves) {
            if (disk.isSet(old)) {
                disk.set(new, disk.get(old))
                disk.set(old, null)
            }
        }
        for (removed in removedKeys) {
            if (disk.contains(removed)) disk.set(removed, null)
        }

 // 标题框接线改版的旧默认收敛（96 → 80）——四张卡片顶部
        // 标题区从硬编码改接 render.title-card-gray，默认值 96 → 80；旧版
 // 的 96 是默认写入而非用户意图，升级时自动收敛为新默认
        // （自行改过该值的配置不受影响；重建仅在磁盘版本低于 30 时触发）
        if (disk.getInt("render.title-card-gray", -1) == 96) {
            disk.set("render.title-card-gray", 80)
        }

        // 副标题灰度改为 106（40 / 56 / 80 → 106）——用户口径「副标题灰度
        // 默认值改为 106」，106 与项目卡 render.item-card-gray 相同；
        // 历史默认 40 / 56 / 80 是默认写入而非用户意图，升级时自动收敛
        // 为新默认（自行改过该值的配置不受影响；重建仅在磁盘版本低于 37 时触发）
        val subGrayValue = disk.getInt("render.subtitle-card-gray", -1)
        if (subGrayValue == 40 || subGrayValue == 56 || subGrayValue == 80) {
            disk.set("render.subtitle-card-gray", 106)
        }

 // 服务器开关消息默认文案换新（去表情 + 重启 / 开机
        // 文案分开）——全部历史默认文案（第三轮初始版 / 第六轮带表情版 /
        // 第六轮误写版 / 第七轮颜文字修正版）都是默认写入而非用户意图，
        // 升级时自动收敛为新默认（自行改过文案的配置不受影响；重建仅在
        // 磁盘版本低于 40 时触发）
        if (disk.getString("server-notify.shutdown.message") == "服务器已正常关闭" ||
            disk.getString("server-notify.shutdown.message") == "[状态]\n服务器已正常关闭 (╯︵╰,)"
        ) {
            disk.set("server-notify.shutdown.message", "[状态]\n服务器已正常关闭")
        }
        val restartTextValue = disk.getString("server-notify.restart.message")
        if (restartTextValue == "服务器已重启完成" ||
            restartTextValue == "[状态]\n服务器已开启！！(≧∇≦)/"
        ) {
            disk.set("server-notify.restart.message", "[状态]\n服务器重启完毕，已正常运行(o‿∩)")
        }
        val crashText = disk.getString("server-notify.crash.message")
        if (crashText == "服务器意外关闭（崩溃或被强制结束），请管理员检查控制台" ||
            crashText == "[状态]\n服务器....༽◺_轨迹༼" ||
            crashText == "[状态]\n服务器....༽◺_◿༼"
        ) {
            disk.set("server-notify.crash.message", "[状态]\n服务器....")
        }

 // QQ 绑定拦截文案回到「绑定码」口径（1.7.5.2）——历史默认
        // 文案（v0.1.5.0 绑定码版 / 1.7.2 验证码版）都是默认写入而非
        // 用户意图，升级时自动收敛为新默认（自行改过 kick-message 的
        // 配置不受影响；重建仅在磁盘版本低于 44 时触发）
        // 单行字符串写法（非列表）读出来是空表，不匹配任何旧默认，自然不动
        val kickMessageValue = disk.getStringList("qq-bind.kick-message").joinToString("\n")
        if (kickMessageValue == "&c===== QQ 绑定验证 =====\n&f你还未绑定 QQ，无法进入服务器。\n\n&e你的专属绑定码: &a&l{code}\n&7请在 QQ 群发送: &f/绑定 {code}\n&7（绑定码 {expire} 分钟内有效）" ||
            kickMessageValue == "&c===== QQ 绑定验证 =====\n&f你还未绑定 QQ，无法进入服务器。\n\n&e你的专属验证码: &a&l{code}\n&7可以直接发送纯数字验证码: &f{code}\n&7（也可发送 /绑定 {code}；验证码 {expire} 分钟内有效）"
        ) {
            disk.set("qq-bind.kick-message", java.util.Arrays.asList(
                "&c===== QQ 绑定验证 =====",
                "&f你还未绑定 QQ，无法进入服务器",
                "",
                "&e你的专属绑定码: &a&l{code}",
                "&7请在 QQ 群发送: &f{code}",
                "&7（绑定码 {expire} 分钟内有效）",
            ))
        }

 // AI 网页读取升 58 的 false→true 收敛块已移除（1.7.6.3 四次覆盖轮，
        // 用户口径「AI搜索默认配置改为关」）：升 58 曾把 ai.crawler.enabled
        // 默认关→开并对测试期的 false 做升级收敛；四次覆盖轮默认改回关，
        // 该收敛若保留会把老版本（1.7.6.2 及更早）升级用户的关闭状态强制
        // 改开，与新默认相反——移除后：老版本升级按各自磁盘值/新默认（关）
        // 走，已开的 1.7.6.3 用户不受影响（config-version 保持 60 不触发
        // 重建，不做旧值收敛）

 // 单次回答读取上限 3→8（1.7.6.3 二次覆盖轮，用户口径「单次网页爬取
        // 上限改为8次」）——历史默认 2（1.7.6.2 首发 fillMissing）/ 3
        //（1.7.6.3 首发轮）都是默认写入而非用户意图，升级自动收敛为新
        // 默认 8；自行改过（如改成 5）的不动；新键 ai.crawler.max-layers
        //（默认 4）由缺键回填路径补入（reload 内同款收敛是重建失败
        // 兜底路径的双保险）
        val oldPages = disk.getInt("ai.crawler.max-pages", -1)
        if (oldPages == 2 || oldPages == 3) {
            disk.set("ai.crawler.max-pages", 8)
        }

 // 总在线时长获取源默认改存档（1.7.6 三次覆盖轮，用户口径「总在线时长
        // 信息源默认改为服务器存档」）——variable 是 1.7.6 首发 fillMissing
        // 写入的默认而非用户意图，升级时自动收敛为新默认 save-data；自行选
        // 过 plugin 或存档的配置不受影响（重建仅在磁盘版本低于 54 时触发；
        // reload 内同款收敛是重建失败兜底路径的双保险）
        if (disk.getString("variable-fetch.total-playtime-source") == "variable") {
            disk.set("variable-fetch.total-playtime-source", "save-data")
        }

 // 死亡播报默认文案昵称与死因分开（1.7.6.4 覆盖轮，用户口径「修改死亡
        // 播报玩家昵称和死亡原因分开（配置记得升级修改）」）——旧默认
        // [游戏] {message} 是默认写入而非用户意图，升级自动收敛为新默认
        // [游戏] {name} {message}（昵称与死因中间一个空格，{message} 不再
        // 自动拼玩家名）；自改过文案的配置不受影响（reload 内同款收敛是
        // 重建失败兜底路径的双保险）；新键 player-events.death.custom-causes
        // 由模板重建 / 缺键回填路径补入（默认 true）
        if (disk.getString("player-events.death.format") == "[游戏] {message}") {
            disk.set("player-events.death.format", "[游戏] {name} {message}")
        }

 // 旧默认值→新默认值的升级收敛已移除（用户要求）——
        // 用户文件里已有的值一律原样回填保留，不做「等于旧默认则换成
        // 新默认」的识别（历史上有 from-group / idle-release-minutes /
        // performance.cache-seconds 三处，现全部不再自动升级）

        // 2. 收集用户已有值：与 JAR 新默认不同的项 + JAR 不存在的自定义键
        val diskLeaves = LinkedHashMap<String, Any?>()
        collectLeaves(disk, "", diskLeaves)
        diskLeaves.remove("config-version")
        val carry = LinkedHashMap<String, Any?>()
        for ((path, value) in diskLeaves) {
            if (value == null) continue
            val jarValue = jarLeaf(jar, path)
            if (jarValue == null || value != jarValue) carry[path] = value
        }

        // 4. 文本级合并（保留 JAR 注释与结构）
        val merged = try {
            YamlTextMerge.merge(jarText, carry)
        } catch (t: Throwable) {
            plugin.logger.warning("配置重建放弃：文本合并异常(${t.message})")
            return false
        }

        // 5. 合并结果先校验（解析失败 / 版本号不对 → 不落盘，旧文件不受影响）
        val verify = try {
            loadYaml(merged)
        } catch (_: Throwable) {
            null
        }
        if (verify == null || verify.getInt("config-version", 0) != currentVersion) {
            plugin.logger.warning("配置重建放弃：合并结果校验未通过")
            return false
        }

 // 6. 原子写入（不再另存升级备份文件）
        try {
            val tmp = File(file.parentFile, "config.yml.tmp")
            Files.write(tmp.toPath(), merged.toByteArray(StandardCharsets.UTF_8))
            Files.move(tmp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING)
        } catch (t: Throwable) {
            plugin.logger.warning("配置重建写盘失败：${t.message}")
            return false
        }
        plugin.logger.info(
            "配置文件已从 v$diskVersion 重建为 v$currentVersion（保留全部注释与已有设置）"
        )
        return true
    }

    // ---------- 内部工具 ----------

    /**
     * 解析 YAML 文本（解析失败抛异常，由调用方捕获判定；双端同名 API）。
     *
 * 改用 load(Reader) 实例方法（解析失败抛出）——
     * 旧写法 loadConfiguration(Reader) 是“吞异常打 ERROR 返回空配置”的
     * 容错 API，解析失败永远走不到调用方的 catch，只能靠版本号不一致
     * 兼底，且会在控制台刷一大段吓人的异常堆栈。
     */
    private fun loadYaml(text: String): YamlConfiguration {
        val reader = java.io.InputStreamReader(ByteArrayInputStream(text.toByteArray(StandardCharsets.UTF_8)), StandardCharsets.UTF_8)
        val config = YamlConfiguration()
        reader.use { config.load(it) }
        return config
    }

    /** 递归收集叶子键值（路径 → 值；列表与标量均按叶子处理）。 */
    private fun collectLeaves(section: ConfigurationSection?, prefix: String, out: LinkedHashMap<String, Any?>) {
        if (section == null) return
        for (key in section.getKeys(false)) {
            val path = if (prefix.isEmpty()) key else "$prefix.$key"
            val child = section.getConfigurationSection(key)
            if (child != null) {
                collectLeaves(child, path, out)
            } else {
                out[path] = section.get(key)
            }
        }
    }

    /** 读 JAR 树的叶子值（路径不存在返回 null；仅用于等值比较）。 */
    private fun jarLeaf(jar: YamlConfiguration, path: String): Any? {
        return try {
            if (jar.isSet(path)) jar.get(path) else null
        } catch (_: Throwable) {
            null
        }
    }
}

/**
 * YAML 文本合并器：以带注释的模板文本为底，逐行替换 /
 * 插入指定键值，不经 YAML 序列化重写——全部注释与段落结构原样保留。
 *
 * 仅支持本插件 config.yml 的书写风格（块缩进、每行一个 key: value、
 * 列表为行内 [] 或块状 - 项），不追求通用 YAML 编辑能力。
 */
internal object YamlTextMerge {

    /** 一次文本编辑：删除 [atLine] 起的 [removeLines] 行，插入 [insert]。 */
    private data class Edit(val atLine: Int, val removeLines: Int, val insert: List<String>)

    /** 行类别：键行（缩进 / 键名 / 是否行内值）、列表项行、其他（注释 / 空行）。 */
    private sealed interface LineKind

    private data class KeyLine(val indent: Int, val key: String, val hasInlineValue: Boolean) : LineKind
    private data class ItemLine(val indent: Int) : LineKind
    private data class OtherLine(val text: String) : LineKind

    private val dumperOptions = org.yaml.snakeyaml.DumperOptions().apply {
        defaultFlowStyle = org.yaml.snakeyaml.DumperOptions.FlowStyle.BLOCK
        isAllowUnicode = true
        width = Int.MAX_VALUE
    }

    /** 行内 flow 风格（1.6.7.3：复杂列表项如 custom-commands 的 Map 单行渲染）。 */
    private val flowDumperOptions = org.yaml.snakeyaml.DumperOptions().apply {
        defaultFlowStyle = org.yaml.snakeyaml.DumperOptions.FlowStyle.FLOW
        isAllowUnicode = true
        width = Int.MAX_VALUE
    }

    /** 值 → YAML 文本（标量单行；空列表 []；非空列表多行块）。 */
    private fun dump(value: Any?): String {
        return org.yaml.snakeyaml.Yaml(dumperOptions).dump(value)?.trim() ?: "null"
    }

    /**
     * 合并入口。
     *
     * @param templateText JAR 内新版 config.yml 全文（注释完整）
     * @param overrides 要回填的键值（路径 → 值）
     */
    fun merge(templateText: String, overrides: Map<String, Any?>): String =
        merge(templateText, overrides, emptySet())

    /**
 * 合并入口（ removals）：在替换 / 插入之外，把指定
     * 路径的键行连同块体与紧贴上方的注释块一并删除（供注释保留保存的
     * 「内存树已删除键 → 文本同步删除」差分使用）。
     *
     * @param removals 要删除的键路径集合（与 overrides 不含同一键及其子键）
     */
    fun merge(templateText: String, overrides: Map<String, Any?>, removals: Set<String>): String {
        if (overrides.isEmpty() && removals.isEmpty()) return templateText
        val text = if (templateText.startsWith("﻿")) templateText.substring(1) else templateText
        val lines = text.split('\n').toMutableList()

        // 第一遍：逐行归类并建立 路径 → 行号 索引（缩进栈推导层级）
        val pathIndex = HashMap<String, Int>()
        val kinds = ArrayList<LineKind>(lines.size)
        val stack = ArrayDeque<Pair<Int, String>>() // (indent, key)
        for ((index, raw) in lines.withIndex()) {
            val kind = classify(raw)
            kinds.add(kind)
            if (kind is KeyLine) {
                while (stack.isNotEmpty() && stack.last().first >= kind.indent) stack.removeLast()
                val path = if (stack.isEmpty()) kind.key else stack.joinToString(".") { it.second } + "." + kind.key
                pathIndex[path] = index
                stack.addLast(kind.indent to kind.key)
            }
        }

        // 第二遍：生成编辑（替换已有键 + 插入模板没有的自定义键 + 删除指定键）
        val edits = ArrayList<Edit>()
        val remaining = LinkedHashMap<String, Any?>(overrides)

        // 2a. 替换已有键：行内值 → 整行重写；块状键 → 连同其列表项整块重写
        // （回填渲染跟随模板书写风格：模板块状列表键如 qq-bind.kick-message
        // 按块状项行回填，模板行内键如 bot.groups 按行内单行回填——
        // 1.7.6.8 覆盖轮修复：此前列表一律行内 ["A", "B"] 单行，多行文案
        // 配置升级重建后被压成一行 JSON 样式，用户口径「QQ 连接文案配置
        // 会自动变成 [\"&c===== QQ 绑定验证 =====\", ...]」）
        val replaceIterator = remaining.entries.iterator()
        while (replaceIterator.hasNext()) {
            val (path, value) = replaceIterator.next()
            val line = pathIndex[path] ?: continue
            val keyLine = kinds[line] as KeyLine
            val rendered = renderEntry(
                " ".repeat(keyLine.indent),
                keyLine.key,
                value,
                templateListItemIndent(kinds, line, keyLine),
            )
            if (keyLine.hasInlineValue) {
                edits.add(Edit(line, 1, rendered))
            } else {
                val end = blockEndLine(kinds, line, keyLine.indent)
                edits.add(Edit(line, end - line, rendered))
            }
            replaceIterator.remove()
        }

        // 2b. 插入模板中不存在的自定义键（挂到最深已存在祖先段末尾）
        for ((path, value) in remaining) {
            findInsertion(lines, kinds, pathIndex, path, value)?.let { edits.add(it) }
        }

 // 2c. 删除指定键：键行 + 块体 + 紧贴上方无空行间隔的
        // 注释块（那些注释属于该键）；被删键的子键若还在 overrides 里一律跳过
        for (path in removals) {
            val line = pathIndex[path] ?: continue
            val keyLine = kinds[line] as KeyLine
            var start = line
            while (start > 0) {
                val prev = lines[start - 1].trimStart()
                if (prev.startsWith("#") && prev.isNotBlank()) start-- else break
            }
            val end = blockEndLine(kinds, line, keyLine.indent)
            edits.add(Edit(start, end - start, emptyList()))
        }

        // 第三遍：按行号倒序应用（插入点取段尾行 +1，避免与同行替换冲突）
        edits.sortedByDescending { it.atLine }.forEach { edit ->
            for (i in 0 until edit.removeLines) lines.removeAt(edit.atLine)
            lines.addAll(edit.atLine, edit.insert)
        }
        return lines.joinToString("\n")
    }

    // ---------- 行解析 ----------

    private val keyRegex = Regex("^(\\s*)([^:\\s#][^:]*?)\\s*:(?:\\s(.*))?$")
    private val itemRegex = Regex("^(\\s*)-\\s")

    private fun classify(raw: String): LineKind {
        if (raw.isBlank()) return OtherLine(raw)
        if (raw.trimStart().startsWith("#")) return OtherLine(raw)
        itemRegex.matchAt(raw, 0)?.let { return ItemLine(it.groupValues[1].length) }
        keyRegex.matchEntire(raw)?.let { match ->
            val value = match.groupValues[3]
            return KeyLine(match.groupValues[1].length, match.groupValues[2], value.isNotBlank())
        }
        return OtherLine(raw)
    }

    // ---------- 渲染 ----------

    /**
     * 键值 → 行（标量一行；空列表 []；非空列表跟随模板书写风格）。
     *
     * [templateListItemIndent] ≥ 0 表示模板中该键是块状列表（键行无行内
     * 值、块体为列表项），非空标量列表按模板风格输出块状项行：
     * `key:` 换行 + 每项一行 `- "值"`（缩进取模板项行实际缩进）——
     * 1.7.6.8 覆盖轮修复：此前所有列表统一行内 `key: ["A", "B"]` 单行，
     * 多行文案配置（qq-bind.kick-message，QQ 绑定验证拦截提示）升级
     * 重建后整段被压成一行 JSON 样式数组，五段提示挤在一行、颜色代码
     * 与换行结构全不可读（用户口径「QQ 连接文案配置会自动变成
     * ["&c===== QQ 绑定验证 =====", ...]，正确的应该是 - "..." 逐行」）。
     * 模板行内键（bot.groups 等）行为不变，仍行内单行。
     *
 * 修复：列表按类型分派，不再依赖 dump 结果是否含换行判
     * 分支——单元素列表 dump 出的是单行“- item”（不含换行），旧判式把它
     * 误当标量拼成“key: - item”非法 YAML，单群用户的 bot.groups 回填
     * 恰好踩中（合并结果解析失败 → 配置重建放弃）。
     *
 * 再修（用户反馈「配置更新后格式丢失」）：旧版回填列表统一
     * 输出块状无引号项行（groups 与缩进项分两行写），用户按教程写的
     * 行内带引号格式 `groups: ["xxx"]` 每次升级就被改写成块状裸串，
     * 看着像 groups 值丢失、只剩 OpenID 字符串值保留原样。现改为：
     * - 空列表 → `key: []`；
     * - 模板块状键（kick-message 形态）→ 块状项行 `- "值"`，风格随模板；
     * - 模板行内键的纯标量列表 → 行内 `key: ["A", "B"]`（字符串统一双引号
     *   转义，数字 / 布尔原样）——与 config.yml 顶部注释及各段示例
     *   `groups: ["ABC123456XYZ", "DEF789XYZ"]` 完全同风；
     * - 含 Map 等复杂项（custom-commands 形态）→ snakeyaml flow dump
     *   单行 `key: [{key: ..., command: ...}]`；
     * - 字符串标量 → 统一双引号 `key: "value"`（与教程「建议用引号包裹」
     *   一致；数字 / 布尔原样，避免 5 → "5" 语义漂移）。
     *
     * 行内单行对模板两种形态都正确：行内键（hasInlineValue）1 行换 1 行；
     * 块状键整块删换（Edit 的 removeLines 已覆盖块体项行）。
     */
    private fun renderEntry(
        indentStr: String,
        key: String,
        value: Any?,
        templateListItemIndent: Int = -1,
    ): List<String> {
        if (value is Collection<*>) {
            if (value.isEmpty()) return listOf("$indentStr$key: []")
            val allScalar = value.all { it == null || it is String || it is Number || it is Boolean }
            if (allScalar && templateListItemIndent >= 0) {
                // 模板块状列表键：按模板风格块状回填（key: 换行 + 每项一行）
                val itemIndent = " ".repeat(templateListItemIndent)
                return listOf("$indentStr$key:") + value.map { "$itemIndent- ${renderFlowScalar(it)}" }
            }
            if (allScalar) {
                val items = value.joinToString(", ") { renderFlowScalar(it) }
                return listOf("$indentStr$key: [$items]")
            }
            // 含 Map 等复杂项（custom-commands 形态）：flow dump 单行
            val flow = org.yaml.snakeyaml.Yaml(flowDumperOptions).dump(value)?.trim() ?: "[]"
            return listOf("$indentStr$key: $flow")
        }
        when (value) {
            is String -> return listOf("$indentStr$key: ${doubleQuote(value)}")
            null -> return listOf("$indentStr$key: null")
            is Number, is Boolean -> return listOf("$indentStr$key: $value")
        }
        val dumped = dump(value)
        if (!dumped.contains('\n')) {
            return listOf("$indentStr$key: $dumped")
        }
        // 罕见兜底（本插件配置不产生的形态）：多行块值按行加缩进续写
        return listOf("$indentStr$key:") + dumped.split('\n').map { "$indentStr$it" }
    }

    /** 行内 flow 列表项：字符串双引号转义，数字 / 布尔原样，null 字面量。 */
    private fun renderFlowScalar(item: Any?): String = when (item) {
        is String -> doubleQuote(item)
        null -> "null"
        else -> item.toString()
    }

    /**
     * 模板中该键块状列表项的缩进列数（键行后首个列表项行；行内键 / 块体
     * 是子键而非列表项 → -1）。回填渲染跟随模板书写风格：模板块状
     * （qq-bind.kick-message）→ 块状项行；模板行内（bot.groups 等）→
     * 行内单行。缩进取模板自身项行的实际缩进，不硬编码。
     */
    private fun templateListItemIndent(kinds: List<LineKind>, keyLine: Int, key: KeyLine): Int {
        if (key.hasInlineValue) return -1
        var i = keyLine + 1
        while (i < kinds.size) {
            when (val kind = kinds[i]) {
                is ItemLine -> return kind.indent
                is KeyLine -> return -1
                is OtherLine -> i++ // 键行与首项之间隔着的注释 / 空行跳过
            }
        }
        return -1
    }

    /**
     * 字符串 → 双引号 YAML 字面量（与教程「每一项都必须加双引号」同风）。
     * 转义双引号 / 反斜杠 / 换行 / 制表 / 回车；其余字符（含中文与 § 码）
     * 原样输出（isAllowUnicode，无需转义）。
     */
    private fun doubleQuote(s: String): String {
        val sb = StringBuilder(s.length + 2).append('"')
        for (ch in s) {
            when (ch) {
                '"' -> sb.append("\\\"")
                '\\' -> sb.append("\\\\")
                '\n' -> sb.append("\\n")
                '\t' -> sb.append("\\t")
                '\r' -> sb.append("\\r")
                else -> sb.append(ch)
            }
        }
        return sb.append('"').toString()
    }

    /** 块状键的块尾行号（键行后连续的列表项 / 更深子键行）。 */
    private fun blockEndLine(kinds: List<LineKind>, keyLine: Int, keyIndent: Int): Int {
        var end = keyLine + 1
        while (end < kinds.size) {
            when (val kind = kinds[end]) {
                is ItemLine -> if (kind.indent >= keyIndent) end++ else return end
                is KeyLine -> if (kind.indent > keyIndent) end++ else return end
                is OtherLine -> return end
            }
        }
        return end
    }

    /** 为模板中不存在的路径寻找插入点（最深祖先段末尾；无祖先则文件尾）。 */
    private fun findInsertion(
        lines: List<String>,
        kinds: List<LineKind>,
        pathIndex: Map<String, Int>,
        path: String,
        value: Any?,
    ): Edit {
        val segments = path.split('.')

        // 最深已存在祖先（模板里能找到的最长前缀）
        var ancestorLine = -1
        var matchedDepth = 0
        var prefix = ""
        for ((index, segment) in segments.withIndex()) {
            val candidate = if (index == 0) segment else "$prefix.$segment"
            if (pathIndex.containsKey(candidate)) {
                ancestorLine = pathIndex[candidate] ?: continue
                matchedDepth = index + 1
                prefix = candidate
            } else {
                break
            }
        }

        // 无任何祖先：文件尾补缺失父段头 + 键行
        if (ancestorLine < 0) {
            val headers = segments.dropLast(1).mapIndexed { depth, seg -> "${" ".repeat(depth * 2)}$seg:" }
            val rendered = renderEntry(" ".repeat((segments.size - 1) * 2), segments.last(), value)
            return Edit(lines.size, 0, headers + rendered)
        }

        val ancestorIndent = (kinds[ancestorLine] as KeyLine).indent
        val insertAfter = sectionEndLine(kinds, ancestorLine, ancestorIndent)

        // 祖先之下若还缺中间段头（罕见），逐层补上
        val missingHeaders = ArrayList<String>()
        for (depth in matchedDepth until segments.size - 1) {
            val indent = ancestorIndent + 2 * (depth - matchedDepth + 1)
            missingHeaders.add("${" ".repeat(indent)}${segments[depth]}:")
        }
        val keyIndent = ancestorIndent + 2 * (segments.size - matchedDepth)
        val rendered = renderEntry(" ".repeat(keyIndent), segments.last(), value)
        return Edit(insertAfter + 1, 0, missingHeaders + rendered)
    }

    /** 段落块结束行（最后一个归属行：子键更深缩进 / 列表项不浅于段头；注释与空行不算）。 */
    private fun sectionEndLine(kinds: List<LineKind>, headerLine: Int, headerIndent: Int): Int {
        var last = headerLine
        var i = headerLine + 1
        while (i < kinds.size) {
            when (val kind = kinds[i]) {
                is KeyLine -> {
                    if (kind.indent <= headerIndent) return last
                    last = i
                }
                is ItemLine -> {
                    if (kind.indent < headerIndent) return last
                    last = i
                }
                is OtherLine -> {
                    // 注释 / 空行不更新 last（可能是下一段的前导注释）
                }
            }
            i++
        }
        return last
    }
}
