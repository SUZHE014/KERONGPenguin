import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.InputStream;
import java.nio.file.Files;
import java.util.*;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * 1.7.6.8 覆盖轮集成冒烟（无服务器，真实 ConfigFileRebuilder 全链路）：
 *
 * 用存活的 spigot-1.20.1.jar（Bukkit API + JavaPlugin + YamlConfiguration）
 * 伪造插件实例（dataFolder / getResource("config.yml") / logger 三项覆写），
 * 直接驱动 ConfigFileRebuilder.rebuildIfNeeded——覆盖「读盘 → 版本判定 →
 * 收敛块 → 回填收集 → YamlTextMerge 文本合并 → 解析校验 → 原子落盘」
 * 完整重建路径（与线上升级启动时的真实执行完全同码）。
 *
 * E2E 组场景：
 *   E1 用户压扁配置（cv63 + kick-message 行内单行 + 若干自定义值）升级
 *      重建 → cv65 + kick-message 恢复块状逐行 + 自定义值原样保留；
 *   E2 重建结果经 Bukkit YamlConfiguration 复核（版本/列表值）；
 *   E3 幂等：已 65 再触发 → false 不动文件；
 *   E4 历史默认文案收敛 → 新默认（= JAR 模板块状，内容收敛）；
 *   E5 无版本差异（磁盘 65）→ false；
 *
 * 编译运行：-cp Spigot 分发 JAR + spigot-1.20.1.jar（Bukkit API）。
 */
public class Test1768bE2E {
    static int pass = 0, fail = 0;
    static final java.util.List<String> fails = new java.util.ArrayList<>();

    static void check(String name, boolean ok) {
        if (ok) { pass++; System.out.println("  PASS " + name); }
        else { fail++; fails.add(name); System.out.println("  FAIL " + name); }
    }

    static class FakePlugin extends org.bukkit.plugin.java.JavaPlugin { }

    /**
     * 无服务器构造 JavaPlugin：Unsafe.allocateInstance 具体空子类（JavaPlugin
     * 是 abstract，且其无参构造器依赖 Bukkit.server），绕过构造器后反射注入
     * dataFolder / logger / classLoader（getResource 走 classLoader
     * .getResourceAsStream；logger 字段类型就是 java.util.logging.Logger）。
     */
    static org.bukkit.plugin.java.JavaPlugin fakePlugin(File dir, byte[] cfg) throws Exception {
        java.lang.reflect.Field uf = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
        uf.setAccessible(true);
        sun.misc.Unsafe U = (sun.misc.Unsafe) uf.get(null);
        org.bukkit.plugin.java.JavaPlugin p =
            (org.bukkit.plugin.java.JavaPlugin) U.allocateInstance(FakePlugin.class);
        Class<org.bukkit.plugin.java.JavaPlugin> jc = org.bukkit.plugin.java.JavaPlugin.class;
        java.lang.reflect.Field f;
        f = jc.getDeclaredField("dataFolder"); f.setAccessible(true); f.set(p, dir);
        f = jc.getDeclaredField("logger"); f.setAccessible(true);
        f.set(p, java.util.logging.Logger.getLogger("FakePenguin"));
        final byte[] bytes = cfg;
        ClassLoader cl = new ClassLoader() {
            @Override public InputStream getResourceAsStream(String name) {
                return "config.yml".equals(name) ? new ByteArrayInputStream(bytes) : null;
            }
        };
        f = jc.getDeclaredField("classLoader"); f.setAccessible(true); f.set(p, cl);
        return p;
    }

    static byte[] jarBytes(String jar, String name) throws Exception {
        try (ZipFile zf = new ZipFile(jar)) {
            ZipEntry e = zf.getEntry(name);
            if (e == null) return null;
            try (InputStream in = zf.getInputStream(e)) { return in.readAllBytes(); }
        }
    }

    static void write(File f, String text) throws Exception {
        Files.createDirectories(f.getParentFile().toPath());
        Files.write(f.toPath(), text.getBytes("UTF-8"));
    }

    static String read(File f) throws Exception {
        return new String(Files.readAllBytes(f.toPath()), "UTF-8");
    }

    public static void main(String[] args) throws Exception {
        String jar = System.getProperty("java.class.path").split(":")[0];
        System.out.println("类路径 JAR: " + jar);
        byte[] jarCfg = jarBytes(jar, "config.yml");
        if (jarCfg == null) { System.out.println("FATAL: 分发 JAR 缺 config.yml"); System.exit(2); }

        cn.kerong.penguin.spigot.manager.ConfigFileRebuilder reb =
            cn.kerong.penguin.spigot.manager.ConfigFileRebuilder.INSTANCE;

        // ============ E1：用户压扁配置升级重建 ============
        File tmp = new File("/tmp/penguin-e2e-1768b");
        if (tmp.exists()) { for (File f : tmp.listFiles()) f.delete(); tmp.delete(); }
        tmp.mkdirs();
        File dir = new File(tmp, "plugindir");
        dir.mkdirs();

        List<String> userKick = java.util.Arrays.asList(
            "&c===== QQ 绑定验证 =====",
            "&f你还未绑定 QQ，无法进入服务器。",
            "&e你的专属绑定码: &a&l{code}",
            "&7请在 QQ 群发送: &f/绑定 {code}",
            "&7（绑定码 {expire} 分钟内有效）"
        );
        StringBuilder oldCfg = new StringBuilder();
        oldCfg.append("config-version: 63\n");
        oldCfg.append("bot:\n");
        oldCfg.append("  groups: [\"123456\"]\n");
        oldCfg.append("qq-bind:\n");
        oldCfg.append("  enabled: true\n");
        // 压扁形态：整段列表挤成一行（用户口径的问题现场）
        oldCfg.append("  kick-message: [\"&c===== QQ 绑定验证 =====\", \"&f你还未绑定 QQ，无法进入服务器。\", \"&e你的专属绑定码: &a&l{code}\", \"&7请在 QQ 群发送: &f/绑定 {code}\", \"&7（绑定码 {expire} 分钟内有效）\"]\n");
        oldCfg.append("  code-expire-minutes: 15\n");
        oldCfg.append("ai:\n");
        oldCfg.append("  crawler:\n");
        oldCfg.append("    max-pages: 5\n");
        write(new File(dir, "config.yml"), oldCfg.toString());

        org.bukkit.plugin.java.JavaPlugin plugin = fakePlugin(dir, jarCfg);
        boolean rebuilt = reb.rebuildIfNeeded(plugin, 65,
            Collections.emptyList(), Collections.emptyList());
        check("E1a cv63 压扁配置触发重建", rebuilt);

        String after = read(new File(dir, "config.yml"));
        List<String> lines = java.util.Arrays.asList(after.split("\n"));
        int ki = -1;
        for (int i = 0; i < lines.size(); i++) if (lines.get(i).equals("  kick-message:")) ki = i;
        check("E1b 重建后 kick-message 键行独立成行", ki >= 0);
        check("E1c 重建后五项逐行块状（用户自定义内容原样保留）", ki >= 0 && ki + 5 < lines.size()
            && lines.get(ki + 1).equals("    - \"&c===== QQ 绑定验证 =====\"")
            && lines.get(ki + 2).equals("    - \"&f你还未绑定 QQ，无法进入服务器。\"")
            && lines.get(ki + 3).equals("    - \"&e你的专属绑定码: &a&l{code}\"")
            && lines.get(ki + 4).equals("    - \"&7请在 QQ 群发送: &f/绑定 {code}\"")
            && lines.get(ki + 5).equals("    - \"&7（绑定码 {expire} 分钟内有效）\""));
        check("E1d 不再有行内压扁形态", !after.contains("kick-message: ["));
        check("E1e config-version 升到 65", after.contains("\nconfig-version: 65\n"));
        check("E1f 自定义 groups 行内保留", after.contains("groups: [\"123456\"]"));
        check("E1g 自定义 code-expire-minutes: 15 保留", after.contains("code-expire-minutes: 15"));
        check("E1h 自定义 max-pages: 5 保留（不被收敛 8）", after.contains("max-pages: 5"));
        check("E1i JAR 模板注释完整保留（拦截文案注释在位）",
            after.contains("未绑定玩家进服的拦截文案"));

        // ============ E2：重建结果经 Bukkit YamlConfiguration 复核 ============
        org.bukkit.configuration.file.YamlConfiguration ycfg =
            new org.bukkit.configuration.file.YamlConfiguration();
        ycfg.load(new File(dir, "config.yml"));
        check("E2a Bukkit 复核版本 65", ycfg.getInt("config-version", 0) == 65);
        check("E2b Bukkit 复核 kick-message 列表与用户值一致", userKick.equals(ycfg.getStringList("qq-bind.kick-message")));
        check("E2c Bukkit 复核 groups 一致", ycfg.getStringList("bot.groups").equals(java.util.Arrays.asList("123456")));
        check("E2d Bukkit 复核 code-expire-minutes 15", ycfg.getInt("qq-bind.code-expire-minutes", 0) == 15);

        // ============ E3：幂等（已 65 再触发不动文件） ============
        String before3 = after;
        boolean again = reb.rebuildIfNeeded(plugin, 65,
            Collections.emptyList(), Collections.emptyList());
        check("E3 已 65 再触发返回 false（不重复重建）", !again);
        check("E3b 文件未被改动", before3.equals(read(new File(dir, "config.yml"))));

        // ============ E4：历史默认文案收敛（1.7.5.2 口径收敛块） ============
        File dir4 = new File(tmp, "plugindir4");
        dir4.mkdirs();
        StringBuilder oldCfg4 = new StringBuilder();
        oldCfg4.append("config-version: 63\n");
        oldCfg4.append("qq-bind:\n");
        oldCfg4.append("  kick-message:\n    - \"&c===== QQ 绑定验证 =====\"\n    - \"&f你还未绑定 QQ，无法进入服务器。\"\n    - \"\"\n    - \"&e你的专属绑定码: &a&l{code}\"\n    - \"&7请在 QQ 群发送: &f/绑定 {code}\"\n    - \"&7（绑定码 {expire} 分钟内有效）\"\n");
        oldCfg4.append("  code-expire-minutes: 10\n");
        write(new File(dir4, "config.yml"), oldCfg4.toString());
        org.bukkit.plugin.java.JavaPlugin plugin4 = fakePlugin(dir4, jarCfg);
        boolean rebuilt4 = reb.rebuildIfNeeded(plugin4, 65,
            Collections.emptyList(), Collections.emptyList());
        check("E4a 历史默认文案触发重建", rebuilt4);
        String after4 = read(new File(dir4, "config.yml"));
        List<String> l4 = java.util.Arrays.asList(after4.split("\n"));
        int ki4 = -1;
        for (int i = 0; i < l4.size(); i++) if (l4.get(i).equals("  kick-message:")) ki4 = i;
        check("E4b 收敛为新默认且为块状（无法进入服务器不带句号 + 空串项 + {code} 不带 /绑定 前缀）",
            ki4 >= 0 && ki4 + 6 < l4.size()
            && l4.get(ki4 + 1).equals("    - \"&c===== QQ 绑定验证 =====\"")
            && l4.get(ki4 + 2).equals("    - \"&f你还未绑定 QQ，无法进入服务器\"")
            && l4.get(ki4 + 3).equals("    - \"\"")
            && l4.get(ki4 + 5).equals("    - \"&7请在 QQ 群发送: &f{code}\""));

        // ============ E5：磁盘已是 65 → 不重建 ============
        File dir5 = new File(tmp, "plugindir5");
        dir5.mkdirs();
        write(new File(dir5, "config.yml"), "config-version: 65\nbot:\n  groups: []\n");
        org.bukkit.plugin.java.JavaPlugin plugin5 = fakePlugin(dir5, jarCfg);
        boolean r5 = reb.rebuildIfNeeded(plugin5, 65,
            Collections.emptyList(), Collections.emptyList());
        check("E5 磁盘 65 ≥ 65 不触发重建", !r5);

        System.out.println();
        System.out.println("== 集成冒烟汇总: PASS " + pass + " / FAIL " + fail + " ==");
        if (!fails.isEmpty()) { System.out.println("失败项: " + fails); System.exit(1); }
    }
}
