package cn.kerong.bot.tools

import com.alibaba.fastjson.JSONArray
import com.alibaba.fastjson.JSONObject
import java.util.Base64

/**
 * QQ 群消息文本净化与引用消息解析。
 *
 * 修复“引用消息转发到游戏服务器乱码”。乱码根源（QQ 官方机器人平台
 * 群消息事件协议，GROUP_MESSAGE_CREATE）：
 *
 * 1. **QQ 原生表情标签内嵌在 content 里**（任意消息都可能携带，引用消息正文
 *    尤其常见）：
 *    - 新格式 `<faceType=4,faceId="",ext="base64(JSON)">`，ext 解码后为
 *      `{"text":"[微笑]"}` 之类的表情名——直接转发到游戏聊天会显示为一段
 *      base64 乱码串；
 *    - 旧格式 `[<face,id=123/>]`——转发会显示原始标签。
 *    处理：解码 ext 得到表情名输出 `[表情:微笑]`，无法解码时剔除标签。
 *
 * 2. **引用消息（message_type=103）的正文与被引内容分离**：
 *    - `content` 只含回复者输入的正文（纯引用不输入时为单个空格）；
 *    - 被引用的原文在 `msg_elements[0]`（含 content / attachments / author），
 *      引用关系在 `message_scene.ext` 的 `ref_msg_idx=REFIDX_xxx`（key=value）；
 *    - 旧实现只转发 content，引用上下文丢失（群里看是“回复某人”，游戏里
 *      只有一句没头没尾的话）。
 *    处理：解析 msg_elements[0] 构造 `[回复 昵称「被引摘要」]` 前缀一并转发，
 *      被引正文同样做表情净化，附件转成 `[图片]` / `[语音]` 摘要。
 *
 * 3. 兼容旧版平台事件把引用标记 `<reply id="..."/>` 直接嵌在 content 的形态：
 *    统一剔除残留标记。
 */
object QqText {

    /** 新格式表情标签（ext 为 base64 编码的表情描述 JSON）。 */
    private val FACE_TAG_NEW = Regex("""<faceType=\d+[^>]*>""")

    /** 旧格式表情标签。 */
    private val FACE_TAG_OLD = Regex("""\[<face,id=\d+/?>]""")

    /** 引用残留标记（兼容旧平台事件）。 */
    private val REPLY_TAG = Regex("""<reply[^>]*/?>""")

    /** 被引正文转发时的最大长度（超长截断加省略号，保持游戏聊天一行内可读）。 */
    private const val QUOTE_MAX_LENGTH = 50

    /**
 * 行首 @ 占位片段。
     *
     * QQ 群消息全量模式（GROUP_MESSAGE_CREATE）的 content 会**原样保留**
     * 行首的 `<@openid>` 占位片段（群格式；频道为 `<@!id>`）——用户
     * @机器人 再输命令时 content 形如 `<@BOTID> /查性能`，直接拿去做命令
     * 前缀匹配永远失败（看似「@了没反应」）。剥离后再进命令分发。
     * 只剥行首（可能多个连续片段），正文中间的 @ 其他人的占位不受影响。
     */
    private val LEADING_MENTION_PLACEHOLDER = Regex("""^(?:\s*<@!?[A-Za-z0-9_-]+>)+\s*""")

    /**
 * 剥离行首 @ 占位片段。
     * 无行首片段时原样返回同一实例（零开销快速路径——正则先做廉价
     * contains 预检）。
     */
    fun stripLeadingMentionPlaceholders(text: String): String {
        if (!text.contains("<@")) return text
        return LEADING_MENTION_PLACEHOLDER.replace(text, "")
    }

    /** 任意位置的 @ 占位片段（AI 对话正文清理用，1.6.7.5）。 */
    private val ANY_MENTION_PLACEHOLDER = Regex("""<@!?[A-Za-z0-9_-]+>""")

    /**
 * 剔除全文所有 @ 占位片段：送给 AI 的正文不应残留
     * `<@openid>` / `<@!id>` 标签（对模型是乱码 token）。
     */
    fun removeMentionPlaceholders(text: String): String {
        if (!text.contains("<@")) return text
        return ANY_MENTION_PLACEHOLDER.replace(text, "")
    }

    /**
     * 净化消息文本：表情标签解码 / 剔除，引用残留标记剔除。
     * 不含标签时原样返回（零开销快速路径）。
     */
    fun sanitize(text: String): String {
        if (text.isEmpty()) return text
        var result = text
        if (result.contains("<faceType")) {
            result = FACE_TAG_NEW.replace(result) { decodeFaceTag(it.value) }
        }
        if (result.contains("[<face")) {
            result = FACE_TAG_OLD.replace(result, "")
        }
        if (result.contains("<reply")) {
            result = REPLY_TAG.replace(result, "")
        }
        return result
    }

    /** 解码单条新格式表情标签为 [表情:名称]；无法解析时剔除（返回空串）。 */
    private fun decodeFaceTag(tag: String): String = try {
        val extMatch = Regex("""ext="([^"]*)"""").find(tag)
        if (extMatch == null) "" else {
            val decoded = String(Base64.getDecoder().decode(extMatch.groupValues[1]), Charsets.UTF_8)
            val text = JSONObject.parseObject(decoded)?.getString("text")?.trim() ?: ""
            if (text.isNotEmpty()) "[表情:$text]" else ""
        }
    } catch (_: Throwable) {
        ""
    }

    /** 引用消息摘要（被引者昵称 + 净化后的被引正文/附件摘要）。 */
    data class Quote(
        /** 被引用消息的发送者昵称（平台未下发时为 null）。 */
        val senderName: String?,
        /** 被引正文（含附件摘要，已净化与截断）。 */
        val text: String,
    )

    /**
     * 从群消息事件原始 JSON（metadata）解析引用消息。
     *
     * 判定条件（满足其一即视为引用消息）：
     * - `message_type == 103`（官方文档：引用消息）；
     * - `message_scene.ext` 含 `ref_msg_idx=`（旧事件无 message_type 字段时的兼容判定）。
     *
     * 被引内容取 `msg_elements[0]`（官方文档：引用消息时 [0] 为被引用的原始消息）；
     * 解析失败或字段缺失时返回 null（调用方按普通消息处理，不影响转发）。
     */
    fun extractQuote(metadata: JSONObject?): Quote? {
        if (metadata == null) return null
        return try {
            val isReplyType = metadata.getIntValue("message_type") == 103
            val hasRefInScene = hasRefInScene(metadata)
            if (!isReplyType && !hasRefInScene) return null
            val elements = metadata.getJSONArray("msg_elements")
            if (elements.isNullOrEmpty()) return null
            val quoted = elements.getJSONObject(0) ?: return null

            val senderName = quoted.getJSONObject("author")?.getString("username")?.takeIf { it.isNotBlank() }
            val content = sanitize(quoted.getString("content") ?: "").trim()
            val attachmentSummary = summarizeAttachments(quoted.getJSONArray("attachments"))
            val text = when {
                content.isNotEmpty() && attachmentSummary != null -> "$content $attachmentSummary"
                content.isNotEmpty() -> content
                attachmentSummary != null -> attachmentSummary
                else -> return null // 被引内容不可得：不构造引用前缀
            }
            Quote(senderName, ellipsize(text))
        } catch (_: Throwable) {
            null
        }
    }

    /** message_scene.ext 是否含 ref_msg_idx（key=value 形式的引用索引）。 */
    private fun hasRefInScene(metadata: JSONObject): Boolean = try {
        val ext: JSONArray? = metadata.getJSONObject("message_scene")?.getJSONArray("ext")
        if (ext == null) false
        else ext.any { it is String && it.startsWith("ref_msg_idx=") }
    } catch (_: Throwable) {
        false
    }

    /** 附件摘要（引用消息的被引附件：图片 / 语音 / 文件）。 */
    private fun summarizeAttachments(attachments: JSONArray?): String? = try {
        if (attachments.isNullOrEmpty()) null
        else attachments.joinToString(" ") { item ->
            val attachment = item as? JSONObject
            val contentType = attachment?.getString("content_type") ?: ""
            when {
                contentType.startsWith("image/") -> "[图片]"
                "voice" == contentType -> "[语音]"
                contentType.startsWith("video/") -> "[视频]"
                else -> "[文件: ${attachment?.getString("filename") ?: "文件"}]"
            }
        }.takeIf { it.isNotBlank() }
    } catch (_: Throwable) {
        null
    }

    /** 超长截断（引用摘要展示上限）。 */
    private fun ellipsize(text: String): String =
        if (text.length <= QUOTE_MAX_LENGTH) text else text.take(QUOTE_MAX_LENGTH) + "…"

    /**
     * 构造转发到游戏的引用前缀：`[回复 昵称「被引摘要」] `。
     * 昵称未知时省略昵称段（`[回复「被引摘要」] `）。
     */
    fun quotePrefix(quote: Quote): String {
        val target = if (quote.senderName != null) "${quote.senderName}「${quote.text}」" else "「${quote.text}」"
        return "[回复 $target] "
    }

    /**
 * 判定 QQ 合并转发消息（聊天记录）（简化）。
     *
     * 背景（QQ 官方群消息事件协议 + 实测）：群成员转发合并聊天记录时，
     * QQ 服务端会把整段记录渲染成多行文本模板串下发——
     * `[群聊的聊天记录]` 标题 + 每条消息一段 `=== 消息 N ===` /
     * `[消息内容]` / `[发送者]` / `[消息类型]`（嵌套转发内层用 `--- 第N条 ---`），
     * 一次几十上百行；旧版整段原样转发到游戏聊天，一次刷好几屏。
     *
     * 判定条件（满足其一即视为合并转发）：
     * 1. 事件 `message_type == 102`（官方文档 MsgElement：102 = 聊天记录）；
     * 2. 正文本身带 QQ 聊天记录模板标记（`=== 消息 N ===` 与 `[发送者]`
     *    同时出现，或出现 `[消息类型] 合并转发消息`）——两个标记同时
     *    出现在正常闲聊里的概率为零，避免误伤。
     *
 * 不再解析条数（的「[聊天记录 共N条]」改为固定
     * 占位「[合并聊天记录]」，内容与条数都不透出到游戏聊天）。
     *
     * @return true = 合并转发（调用方以固定占位单行转发）
     */
    fun isMergedForward(metadata: JSONObject?, content: String?): Boolean {
        val isChatRecordType = try {
            metadata?.getIntValue("message_type") == 102
        } catch (_: Throwable) {
            false
        }
        if (isChatRecordType) return true
        val text = content ?: ""
        return (text.contains("=== 消息 ") && text.contains("[发送者]")) ||
            text.contains("[消息类型] 合并转发消息")
    }

    /** URL 字符集：排除空白、尖括号/引号与中文标点（避免把链接后的中文正文一起吞掉）。 */
    private const val URL_CHARS = """[^\s<>"'，。；！？、）】》」』]"""

    /** 整条正文就是一条 URL（无任何空白）——机器人图片消息最常见形态。 */
    private val BARE_URL = Regex("""^https?://$URL_CHARS+$""", RegexOption.IGNORE_CASE)

    /** 正文中的 URL 片段（图片直链替换用）。 */
    private val URL_TOKEN = Regex("""https?://$URL_CHARS+""", RegexOption.IGNORE_CASE)

    /** 图片扩展名结尾（路径或查询串里的 .jpg/.png/... 算图片直链）。 */
    private val IMAGE_EXTENSION = Regex("""\.(?:jpe?g|png|gif|webp|bmp)(?:[?#]|$)""", RegexOption.IGNORE_CASE)

    /** QQ 系图床域名后缀（gchat.qpic.cn / multimedia.nt.qq.com.cn / gtimg 等）。 */
    private val QQ_IMAGE_HOST_SUFFIXES = listOf("qpic.cn", "qq.com", "qq.com.cn", "gtimg.cn")

    /**
     * 机器人图片消息的图床直链转占位（1.7.6.9）。
     *
     * 背景：QQ 官方机器人接口里，其他机器人发送的图片消息可能以 `content`
     * 直接携带图片直链（没有 attachments）下发——旧版把整条链接当普通文本
     * 转发进游戏，玩家在游戏聊天里看到一长串 `https://gchat.qpic.cn/...`。
     *
     * 判定两类：
     * 1. 整条正文就是一条 URL（无空白）→ 整条替换为 `[图片]`（图片消息的
     *    典型形态，即使图床域名不在已知清单内也能兜住）；
     * 2. 正文中出现 QQ 系图床域名 / 图片扩展名的 URL 片段 → 片段替换为
     *    `[图片]`，其余文字保留。
     *
     * 只对「发送者是机器人」的消息调用（普通成员手打的文字链接原样转发，
     * 行为不变）；不含链接时原样返回（零开销快速路径）。
     */
    fun botImagePlaceholder(content: String): String {
        val text = content.trim()
        if (text.isEmpty()) return content
        if (BARE_URL.matches(text)) return "[图片]"
        if (!text.contains("http", ignoreCase = true)) return content
        return URL_TOKEN.replace(text) { match ->
            if (isImageUrl(match.value)) "[图片]" else match.value
        }
    }

    /** URL 是否图片直链：QQ 系图床域名，或路径/查询串以图片扩展名结尾。 */
    private fun isImageUrl(url: String): Boolean {
        val host = try {
            java.net.URI(url).host?.lowercase()
        } catch (_: Throwable) {
            null
        }
        if (host != null && QQ_IMAGE_HOST_SUFFIXES.any { host == it || host.endsWith(".$it") }) return true
        return IMAGE_EXTENSION.containsMatchIn(url)
    }

    /**
     * 发送者是否在「群消息转游戏」屏蔽名单内（1.7.6.9）。
     *
     * 名单项填 QQ 号 / OpenID：普通成员写 `/查信息` 显示的 OpenID，机器人写它的
     * QQ 号 / AppID（QQ 官方事件里机器人 author.id 是数字 ID，普通成员是
     * OpenID）。判定忽略首尾空白与大小写，并剥一层包裹引号；发送者的
     * `member_openid` 与 `author.id` 都参与比对，两种写法都能命中。
     *
     * @param blocked 配置名单（空 = 不屏蔽）
     * @param openid 发送者 member_openid（可空）
     * @param id 发送者 author.id（可空）
     */
    fun isBlockedSender(blocked: List<String>, openid: String?, id: String?): Boolean {
        if (blocked.isEmpty()) return false
        val targets = ArrayList<String>(2)
        openid?.normalizeIdentity()?.let { targets.add(it) }
        id?.normalizeIdentity()?.let { targets.add(it) }
        if (targets.isEmpty()) return false
        for (raw in blocked) {
            val value = raw.normalizeIdentity() ?: continue
            if (value in targets) return true
        }
        return false
    }

    /** 身份串归一：去首尾空白、剥一层包裹引号、转小写；空值返回 null。 */
    private fun String.normalizeIdentity(): String? {
        val value = trim().trim('"').trim('\'').lowercase()
        return value.ifEmpty { null }
    }
}
