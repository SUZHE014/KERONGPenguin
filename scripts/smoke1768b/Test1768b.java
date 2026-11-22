import java.io.InputStream;
import java.util.*;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * 1.7.6.8 覆盖轮冒烟（独立 JVM，真实类，Spigot 分发 JAR 做类路径）：
 *
 * YF 组 YamlTextMerge 回填跟随模板书写风格（本轮核心修复——用户口径
 * 「QQ 连接文案配置会自动变成 ["&c===== QQ 绑定验证 =====", ...]，
 * 正确的应该是 - "..." 逐行」）：
 *   块状列表键（qq-bind.kick-message，模板中唯一）回填输出块状项行
 *     （key: 换行 + 每项一行 - "值"，缩进取模板实际项行缩进）；
 *   行内键（bot.groups 等）行为不变仍行内单行 ["A", "B"]；
 *   空列表 []；块状键改标量合法；合并结果可解析且值回读一致
 *     （重建校验路径不因新格式翻车）；removals 路径共存。
 * CV 组 config-version 65（触发存量压扁配置自动重建修复）：
 *   分发 JAR 内 config.yml = 65 且 kick-message 模板为块状；
 *   YamlTextMerge 类字节含新方法 templateListItemIndent。
 * CR/GC 组 1.7.6.7/1.7.6.8 回归（签到随机 + 幽灵玩家修复结构防退化）。
 *
 * 编译运行：javac/java -cp Spigot 分发 JAR（类与依赖全在包内）。
 */
public class Test1768b {
    static int pass = 0, fail = 0;
    static final java.util.List<String> fails = new java.util.ArrayList<>();

    static void check(String name, boolean ok) {
        if (ok) { pass++; System.out.println("  PASS " + name); }
        else { fail++; fails.add(name); System.out.println("  FAIL " + name); }
    }

    // 用户口径的压扁值（升级重建前磁盘上的行内单行形态，解析出的列表）
    static final java.util.List<String> USER_KICK = java.util.Arrays.asList(
        "&c===== QQ 绑定验证 =====",
        "&f你还未绑定 QQ，无法进入服务器。",
        "&e你的专属绑定码: &a&l{code}",
        "&7请在 QQ 群发送: &f/绑定 {code}",
        "&7（绑定码 {expire} 分钟内有效）"
    );

    static String cpJar() {
        return System.getProperty("java.class.path").split(":")[0];
    }

    static byte[] jarBytes(String jar, String name) throws Exception {
        try (ZipFile zf = new ZipFile(jar)) {
            ZipEntry e = zf.getEntry(name);
            if (e == null) return null;
            try (InputStream in = zf.getInputStream(e)) { return in.readAllBytes(); }
        }
    }

    @SuppressWarnings("unchecked")
    public static void main(String[] args) throws Exception {
        String jar = cpJar();
        System.out.println("类路径 JAR: " + jar);

        // ============ 真实模板：分发 JAR 内 config.yml（注释完整） ============
        String template = new String(jarBytes(jar, "config.yml"), "UTF-8");

        // ---- YF 组：YamlTextMerge 回填跟随模板书写风格 ----
        System.out.println("== YF 组：YamlTextMerge 块状/行内回填 ==");
        cn.kerong.penguin.spigot.manager.YamlTextMerge ytm =
            cn.kerong.penguin.spigot.manager.YamlTextMerge.INSTANCE;

        // YF1 主修复断言：块状键（kick-message）回填 → 块状项行
        Map<String, Object> ov1 = new LinkedHashMap<>();
        ov1.put("qq-bind.kick-message", new ArrayList<>(USER_KICK));
        String m1 = ytm.merge(template, ov1);
        List<String> l1 = java.util.Arrays.asList(m1.split("\n"));
        int ki = -1; for (int i = 0; i < l1.size(); i++) if (l1.get(i).equals("  kick-message:")) ki = i;
        check("YF1a kick-message 键行独立成行（块状）", ki >= 0);
        check("YF1b 首项块状 - \"&c===== QQ 绑定验证 =====\"",
            ki >= 0 && l1.size() > ki + 1 && l1.get(ki + 1).equals("    - \"&c===== QQ 绑定验证 =====\""));
        check("YF1c 全部五项逐行块状", ki >= 0 && ki + 5 < l1.size()
            && l1.get(ki + 2).equals("    - \"&f你还未绑定 QQ，无法进入服务器。\"")
            && l1.get(ki + 3).equals("    - \"&e你的专属绑定码: &a&l{code}\"")
            && l1.get(ki + 4).equals("    - \"&7请在 QQ 群发送: &f/绑定 {code}\"")
            && l1.get(ki + 5).equals("    - \"&7（绑定码 {expire} 分钟内有效）\""));
        check("YF1d 不再出现行内压扁形态 kick-message: [",
            !m1.contains("kick-message: ["));
        // 模板注释保留
        int ci = -1; for (int i = 0; i < l1.size(); i++) if (l1.get(i).contains("未绑定玩家进服的拦截文案")) ci = i;
        check("YF1e kick-message 上方注释保留", ci >= 0 && ki >= 0 && ci < ki);

        // YF1f 合并结果可解析且值回读一致（重建校验路径同源语义）
        org.yaml.snakeyaml.Yaml y = new org.yaml.snakeyaml.Yaml();
        Map<String, Object> p1 = y.load(m1);
        Map<String, Object> qq = (Map<String, Object>) p1.get("qq-bind");
        check("YF1f 块状回读列表与原值一致", USER_KICK.equals(qq.get("kick-message")));

        // YF2 行内键回归（bot.groups 保持行内单行——1.6.7 风格不回退）
        Map<String, Object> ov2 = new LinkedHashMap<>();
        ov2.put("bot.groups", java.util.Arrays.asList("111222333", "444555666"));
        String m2 = ytm.merge(template, ov2);
        check("YF2a groups 行内 [\"111222333\", \"444555666\"]",
            m2.contains("groups: [\"111222333\", \"444555666\"]"));
        check("YF2b groups 未被改成块状项行", !m2.contains("groups:\n"));

        // YF3 空列表 → []
        Map<String, Object> ov3 = new LinkedHashMap<>();
        ov3.put("bot.groups", new ArrayList<String>());
        String m3 = ytm.merge(template, ov3);
        check("YF3 空列表 → groups: []", m3.contains("groups: []"));

        // YF4 块状键改标量（合法 YAML）
        Map<String, Object> ov4 = new LinkedHashMap<>();
        ov4.put("qq-bind.kick-message", "&c单行写法");
        String m4 = ytm.merge(template, ov4);
        check("YF4 块状键标量覆盖 → kick-message: \"&c单行写法\"",
            m4.contains("kick-message: \"&c单行写法\""));

        // YF5 空串项渲染（默认文案里的 "" 行）
        Map<String, Object> ov5 = new LinkedHashMap<>();
        List<String> withEmpty = new ArrayList<>(USER_KICK);
        withEmpty.add(2, "");
        ov5.put("qq-bind.kick-message", withEmpty);
        String m5 = ytm.merge(template, ov5);
        check("YF5 空串项 - \"\" 正确渲染", m5.contains("\n    - \"\"\n"));

        // YF6 数字/布尔项不引号（行内键）
        Map<String, Object> ov6 = new LinkedHashMap<>();
        ov6.put("bot.groups", java.util.Arrays.asList(123, true));
        String m6 = ytm.merge(template, ov6);
        check("YF6 行内数字/布尔原样 [123, true]", m6.contains("groups: [123, true]"));

        // YF7 removals 与块状回填共存（注释保留保存差分路径不炸）
        Map<String, Object> ov7 = new LinkedHashMap<>();
        ov7.put("qq-bind.kick-message", new ArrayList<>(USER_KICK));
        String m7 = ytm.merge(template, ov7, new HashSet<>(Collections.singletonList("qq-bind.code-expire-minutes")));
        Map<String, Object> p7 = y.load(m7);
        Map<String, Object> qq7 = (Map<String, Object>) p7.get("qq-bind");
        check("YF7a 块状回填 + 删除键共存值正确", USER_KICK.equals(qq7.get("kick-message")));
        check("YF7b 被删键消失", !qq7.containsKey("code-expire-minutes"));

        // YF8 多键混合：块状 + 行内 + 标量一次合并
        Map<String, Object> ov8 = new LinkedHashMap<>();
        ov8.put("qq-bind.kick-message", new ArrayList<>(USER_KICK));
        ov8.put("bot.groups", java.util.Arrays.asList("G1"));
        ov8.put("qq-bind.code-length", 6);
        String m8 = ytm.merge(template, ov8);
        Map<String, Object> p8 = y.load(m8);
        Map<String, Object> qq8 = (Map<String, Object>) p8.get("qq-bind");
        Map<String, Object> bot8 = (Map<String, Object>) p8.get("bot");
        check("YF8a 混合合并块状值正确", USER_KICK.equals(qq8.get("kick-message")));
        check("YF8b 混合合并行内值正确", java.util.Arrays.asList("G1").equals(bot8.get("groups")));
        check("YF8c 混合合并标量值正确", Integer.valueOf(6).equals(((Number) qq8.get("code-length")).intValue()));

        // YF9 模板没有的自定义键（插入路径）仍行内
        Map<String, Object> ov9 = new LinkedHashMap<>();
        ov9.put("bot.my-custom-list", java.util.Arrays.asList("a", "b"));
        String m9 = ytm.merge(template, ov9);
        check("YF9 自定义键插入仍行内", m9.contains("my-custom-list: [\"a\", \"b\"]"));

        // ---- CV 组：config-version 65 与新方法在位 ----
        System.out.println("== CV 组：config-version 65 与修复在位 ==");
        check("CV1 分发 JAR config.yml = config-version: 65",
            template.contains("\nconfig-version: 65\n"));
        int tki = -1; List<String> tl = java.util.Arrays.asList(template.split("\n"));
        for (int i = 0; i < tl.size(); i++) if (tl.get(i).equals("  kick-message:")) tki = i;
        check("CV2 模板 kick-message 本身为块状（首项 - \"&c=====）",
            tki >= 0 && tl.get(tki + 1).trim().startsWith("- \"&c===== QQ"));
        byte[] ytmClass = jarBytes(jar, "cn/kerong/penguin/spigot/manager/YamlTextMerge.class");
        check("CV3 YamlTextMerge 类字节含新方法 templateListItemIndent",
            ytmClass != null && new String(ytmClass, "ISO-8859-1").contains("templateListItemIndent"));
        byte[] cmClass = jarBytes(jar, "cn/kerong/penguin/spigot/manager/ConfigManager.class");
        check("CV4 ConfigManager 类在位（65 已内联进方法体）", cmClass != null);

        // ---- CR 组：1.7.6.7 签到随机回归（抽样） ----
        System.out.println("== CR 组：1.7.6.7 回归（抽样） ==");
        Object r1 = cn.kerong.penguin.spigot.qqbind.CheckinRewardSpec.Companion.parseQuietly("0~100");
        check("CR1 \"0~100\" 仍可解析", r1 != null);
        check("CR2 \"写错值\" 回退默认", cn.kerong.penguin.spigot.qqbind.CheckinRewardSpec.Companion.parse("abc") != null);

        // ---- GC 组：1.7.6.8 幽灵玩家修复结构回归 ----
        System.out.println("== GC 组：1.7.6.8 幽灵修复结构回归 ==");
        byte[] gc = jarBytes(jar, "cn/kerong/penguin/spigot/events/GameChat.class");
        String gcs = gc == null ? "" : new String(gc, "ISO-8859-1");
        check("GC1 GameChat 含 runOnPlayer 延后一拍调度", gcs.contains("runOnPlayer"));
        check("GC2 GameChat 含 isOnline 守卫 + kickPlayer", gcs.contains("isOnline") && gcs.contains("kickPlayer"));

        System.out.println();
        System.out.println("== 冒烟汇总: PASS " + pass + " / FAIL " + fail + " ==");
        if (!fails.isEmpty()) { System.out.println("失败项: " + fails); System.exit(1); }
    }
}
