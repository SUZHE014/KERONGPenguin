import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * 1.7.6.9 冒烟（独立 JVM，真实类，Spigot 分发 JAR 做类路径）。
 *
 * BI 组 机器人图片链接占位（QqText.botImagePlaceholder，本轮核心①）：
 *   整条正文是 URL → [图片]；正文带图床/图片扩展名 URL → 仅 URL 换成 [图片]；
 *   普通文字链接与纯文本不动；空串原样。
 * BL 组 屏蔽名单判定（QqText.isBlockedSender，本轮核心②）：
 *   空名单 / 空身份 → false；openid 命中；大小写不敏感；剥引号与空白；
 *   author.id 命中（机器人 AppID / QQ 号）；不命中 → false。
 * CF 组 ChatFormat.blockedSenders 字段（默认空列表 + 显式名单原样保存）。
 * RS 组 分发 JAR 资源：config-version 66 + chat-format.blocked-senders 新键与注释。
 * RG 组 既有行为回归：sanitize / stripLeadingMentionPlaceholders / isMergedForward。
 *
 * 编译运行：javac/java -cp Spigot 分发 JAR（类与依赖全在包内）。
 */
public class Test1769 {
    static int pass = 0, fail = 0;
    static final List<String> fails = new java.util.ArrayList<>();

    static void check(String name, boolean ok) {
        if (ok) { pass++; System.out.println("  PASS " + name); }
        else { fail++; fails.add(name); System.out.println("  FAIL " + name); }
    }

    static void eq(String name, Object expected, Object actual) {
        check(name + "（期望 " + expected + "，实际 " + actual + "）",
              expected == null ? actual == null : expected.equals(actual));
    }

    public static void main(String[] args) throws Exception {
        cn.kerong.bot.tools.QqText qq = cn.kerong.bot.tools.QqText.INSTANCE;

        System.out.println("== BI 组：机器人图片链接占位 ==");
        eq("BI1 整条正文是图床直链 → [图片]",
                "[图片]", qq.botImagePlaceholder("https://gchat.qpic.cn/download?appid=1406&fileid=abc&rkey=xyz&spec=0"));
        eq("BI2 整条正文是 multimedia 直链 → [图片]",
                "[图片]", qq.botImagePlaceholder("https://multimedia.nt.qq.com.cn/download?appid=1&fileid=2"));
        eq("BI3 首尾空白容忍",
                "[图片]", qq.botImagePlaceholder("  https://gchat.qpic.cn/gchatpic_new/1/1-0/0  "));
        eq("BI4 正文带图床链接 → 仅链接换占位",
                "看这张图 [图片] 很好看",
                qq.botImagePlaceholder("看这张图 https://gchat.qpic.cn/gchatpic_new/1/1-0/0 很好看"));
        eq("BI5 图片扩展名直链 → 占位",
                "图 [图片]", qq.botImagePlaceholder("图 https://example.com/photo.jpg"));
        eq("BI6 普通文字链接不动",
                "官网 https://kerong.xin/penguin/index.html 看看",
                qq.botImagePlaceholder("官网 https://kerong.xin/penguin/index.html 看看"));
        eq("BI7 纯文本不动", "大家早上好", qq.botImagePlaceholder("大家早上好"));
        eq("BI8 空串原样", "", qq.botImagePlaceholder(""));
        eq("BI9 纯空白原样", "   ", qq.botImagePlaceholder("   "));
        eq("BI10 非图片查询串 URL 不动",
                "接口 https://example.com/api?file=a.png&id=1 结束",
                qq.botImagePlaceholder("接口 https://example.com/api?file=a.png&id=1 结束"));
        eq("BI11 多条图床链接全换",
                "[图片] [图片]",
                qq.botImagePlaceholder("https://gchat.qpic.cn/a https://multimedia.nt.qq.com.cn/b"));
        eq("BI12 大写协议头识别",
                "[图片]", qq.botImagePlaceholder("HTTPS://GCHAT.QPIC.CN/download?x=1"));
        eq("BI13 中文标点后的正文不被吞",
                "[图片]，后面正文保留",
                qq.botImagePlaceholder("https://gchat.qpic.cn/a，后面正文保留"));
        eq("BI14 普通链接后接中文正文不动",
                "https://example.com/page，这是说明",
                qq.botImagePlaceholder("https://example.com/page，这是说明"));

        System.out.println("== BL 组：屏蔽名单判定 ==");
        check("BL1 空名单 → false", !qq.isBlockedSender(Collections.emptyList(), "ABC", "123"));
        check("BL2 空名单 + 空身份 → false", !qq.isBlockedSender(Collections.emptyList(), null, null));
        check("BL3 名单有项但身份全空 → false", !qq.isBlockedSender(Arrays.asList("ABC"), null, ""));
        check("BL4 openid 精确命中", qq.isBlockedSender(Arrays.asList("ABCDEF"), "ABCDEF", null));
        check("BL5 openid 大小写不敏感", qq.isBlockedSender(Arrays.asList("abcdef"), "ABCDEF", null));
        check("BL6 名单项带引号与空白命中", qq.isBlockedSender(Arrays.asList("  \"ABCDEF\" "), "abcdef", null));
        check("BL7 author.id 命中（机器人 AppID / QQ 号）",
                qq.isBlockedSender(Arrays.asList("1029384756"), "OPENID-XYZ", "1029384756"));
        check("BL8 不命中 → false", !qq.isBlockedSender(Arrays.asList("OTHER"), "ABCDEF", "123"));
        check("BL9 空白项忽略，第二项命中",
                qq.isBlockedSender(Arrays.asList("   ", "ABCDEF"), "ABCDEF", "123"));
        check("BL10 名单含单引号包裹命中",
                qq.isBlockedSender(Arrays.asList("'ABCDEF'"), "abcdef", null));
        check("BL11 身份带空白容忍", qq.isBlockedSender(Arrays.asList("ABCDEF"), " ABCDEF ", null));
        check("BL12 多项名单任一命中",
                qq.isBlockedSender(Arrays.asList("X", "Y", "ABCDEF"), "ABCDEF", "123"));

        System.out.println("== CF 组：ChatFormat 字段 ==");
        cn.kerong.bot.provider.ChatFormat cf = new cn.kerong.bot.provider.ChatFormat(
                "[游戏] <{name}> {message}", "[QQ] {name}: {message}", true, "#",
                Arrays.asList("111", "222"));
        eq("CF1 getBlockedSenders 原样", Arrays.asList("111", "222"), cf.getBlockedSenders());
        cn.kerong.bot.provider.ChatFormat cfEmpty = new cn.kerong.bot.provider.ChatFormat(
                "[游戏] <{name}> {message}", "[QQ] {name}: {message}", true, "#", Collections.emptyList());
        eq("CF2 空名单保持空", Collections.emptyList(), cfEmpty.getBlockedSenders());
        check("CF3 postChat 等既有字段不变", cf.getPostChat() && "#".equals(cf.getStartWith())
                && "[游戏] <{name}> {message}".equals(cf.getFromGame()));

        System.out.println("== RS 组：分发 JAR 资源 ==");
        try (java.util.zip.ZipFile zf = new java.util.zip.ZipFile(args[0])) {
            java.util.zip.ZipEntry e = zf.getEntry("config.yml");
            check("RS1 config.yml 在位", e != null);
            String cfg = new String(zf.getInputStream(e).readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
            check("RS2 config-version 66", java.util.regex.Pattern.compile("^config-version: 66$", java.util.regex.Pattern.MULTILINE).matcher(cfg).find());
            check("RS3 新键 blocked-senders: [] 在位", cfg.contains("  blocked-senders: []"));
            check("RS4 注释含屏蔽 Bot / QQ 号 / OpenID 说明",
                    cfg.contains("屏蔽机器人可直接填它的 QQ 号/AppID") && cfg.contains("/查信息 显示的 OpenID"));
            long commentLines = cfg.lines().filter(l -> l.stripLeading().startsWith("#")).count();
            check("RS5 注释行数充足（> 200）", commentLines > 200);
        }

        System.out.println("== RG 组：既有行为回归 ==");
        eq("RG1 sanitize 剥表情标签", "你好", qq.sanitize("你好<faceType=4,faceId=\"\",ext=\"e30=\">"));
        eq("RG2 stripLeadingMentionPlaceholders", "/查在线",
                qq.stripLeadingMentionPlaceholders("<@BOTID> /查在线"));
        check("RG3 isMergedForward 识别聊天记录类型",
                qq.isMergedForward(null, "=== 消息 1 ===\n[消息内容] hi\n[发送者] 张三"));
        check("RG4 isMergedForward 普通文本 false",
                !qq.isMergedForward(null, "今天天气不错"));

        System.out.println();
        System.out.println("结果：" + pass + " PASS / " + fail + " FAIL");
        if (!fails.isEmpty()) {
            System.out.println("失败项：");
            for (String f : fails) System.out.println("  - " + f);
            System.exit(1);
        }
    }
}
