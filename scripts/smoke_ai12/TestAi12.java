import cn.kerong.penguin.spigot.commands.KERONGCommand;
import cn.kerong.penguin.spigot.qqbind.AiChat;
import cn.kerong.penguin.spigot.qqbind.AiLocalRuntime;
import cn.kerong.penguin.spigot.qqbind.AiManager;
import cn.kerong.penguin.spigot.qqbind.RecentGroupMessages;
import cn.kerong.penguin.spigot.qqbind.TarExtractor;
import cn.kerong.penguin.spigot.qqbind.WebCrawler;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 0.3AI v0.12 冒烟测试（独立 JVM，不依赖 Bukkit 服务器）。
 *
 * 本轮主题（用户指令：本地部署增加春梦蝶模型选择 + 首次默认 deepseek）：
 *
 * MF 组（模型家族归一化）：normalizeModelFamily 全语义——
 *   chunmengdie 精确命中 / 大小写与首尾空白宽容 / 任意非法值回落
 *   deepseek（保证任何配置都能落到已知家族）。
 * MT 组（家族化档位）：modelTierFor(budget, family)——deepseek 家族
 *   四档回归（24G/11G/6G/其余，与 v0.11 行为一致）；非法家族回落
 *   deepseek 档位；chunmengdie 家族任意预算都是春梦蝶单档
 *   （CHUNGMENGDIE_MODEL 常量与配置口径一字不差）。
 * MS 组（模型体积估算）：expectedModelSizeGb 春梦蝶 ≈1GB；
 *   deepseek 各档回归不变。
 * OS 组（官方支持模型判定）：isOfficiallySupportedModel——deepseek
 *   系列 / 春梦蝶 / hf.co 前缀（直拉通道）为 true，其余 false
 *   （仅提示不阻断）。
 * CFG 组：plugin.yml 0.12 / config.yml v0.12 说明段、model-family
 *   新键（默认 deepseek = 首次默认）、config-version 5、春梦蝶
 *   模型名与 HuggingFace 主页链接、v0.11 说明保持。
 * RG 组：v0.11 核心回归（默认提示词主线一致 / 名片清理 / 能力段
 *   同序）+ v0.7~v0.10 纯函数抽样回归。
 *
 * 编译运行 classpath：v0.12 classes + 0.3AI-0.11.jar（依赖底座）+
 * aircompressor-0.27.jar + paper-api + adventure 四件。
 */
public class TestAi12 {

    static int pass = 0, fail = 0;
    static final List<String> fails = new ArrayList<>();

    static void check(String name, boolean ok) { check(name, ok, null); }

    static void check(String name, boolean ok, String detail) {
        if (ok) { pass++; System.out.println("  [PASS] " + name); }
        else { fail++; fails.add(name + (detail == null ? "" : ("  << " + detail))); System.out.println("  [FAIL] " + name + (detail == null ? "" : ("  << " + detail))); }
    }

    static byte[] b(String s) { return s.getBytes(StandardCharsets.UTF_8); }

    static final long GB = 1024L * 1024 * 1024;

    public static void main(String[] args) throws Exception {
        File work = Files.createTempDirectory("ai12").toFile();
        AiLocalRuntime rt = AiLocalRuntime.INSTANCE;
        AiManager am = AiManager.INSTANCE;

        // ================= MF 组：模型家族归一化 =================
        System.out.println("== MF 组：normalizeModelFamily 全语义 ==");
        check("mf1 chunmengdie 精确命中", rt.normalizeModelFamily("chunmengdie").equals("chunmengdie"));
        check("mf2 大小写不敏感", rt.normalizeModelFamily("ChunMengDie").equals("chunmengdie")
                && rt.normalizeModelFamily("CHUNMENGDIE").equals("chunmengdie"));
        check("mf3 首尾空白宽容", rt.normalizeModelFamily("  chunmengdie ").equals("chunmengdie"));
        check("mf4 deepseek 保持", rt.normalizeModelFamily("deepseek").equals("deepseek"));
        check("mf5 空串回落 deepseek", rt.normalizeModelFamily("").equals("deepseek"));
        check("mf6 非法值回落 deepseek", rt.normalizeModelFamily("猫娘").equals("deepseek")
                && rt.normalizeModelFamily("chunmengdie2").equals("deepseek"));
        check("mf7 常量口径：家族值", AiLocalRuntime.FAMILY_DEEPSEEK.equals("deepseek")
                && AiLocalRuntime.FAMILY_CHUNGMENGDIE.equals("chunmengdie"));

        // ================= MT 组：家族化档位 =================
        System.out.println("== MT 组：modelTierFor 家族化档位 ==");
        String t24 = rt.modelTierFor(24 * GB, "deepseek");
        String t11 = rt.modelTierFor(11 * GB, "deepseek");
        String t6 = rt.modelTierFor(6 * GB, "deepseek");
        String t1 = rt.modelTierFor(1 * GB, "deepseek");
        check("mt1 deepseek 家族四档回归", t24.equals("deepseek-r1:32b") && t11.equals("deepseek-r1:14b")
                && t6.equals("deepseek-r1:7b") && t1.equals("deepseek-r1:1.5b"),
                t24 + "/" + t11 + "/" + t6 + "/" + t1);
        check("mt2 非法家族回落 deepseek 档位",
                rt.modelTierFor(24 * GB, "不存在的家族").equals("deepseek-r1:32b")
                        && rt.modelTierFor(1 * GB, "").equals("deepseek-r1:1.5b"));
        String cm = AiLocalRuntime.CHUNGMENGDIE_MODEL;
        check("mt3 春梦蝶模型名与口径一字不差",
                cm.equals("hf.co/XingChina/ChunMengDie-0.8B-Qwen3.5-v1.2:Q8_0"), cm);
        check("mt4 春梦蝶家族：小预算单档", rt.modelTierFor(1 * GB, "chunmengdie").equals(cm));
        check("mt5 春梦蝶家族：大预算仍是单档", rt.modelTierFor(64 * GB, "chunmengdie").equals(cm));
        check("mt6 春梦蝶家族：大小写宽容", rt.modelTierFor(8 * GB, "ChunMengDie").equals(cm));

        // ================= MS 组：模型体积估算 =================
        System.out.println("== MS 组：expectedModelSizeGb ==");
        check("ms1 春梦蝶 ≈1GB", rt.expectedModelSizeGb(cm) == 1, String.valueOf(rt.expectedModelSizeGb(cm)));
        check("ms2 春梦蝶大小写不敏感", rt.expectedModelSizeGb("HF.CO/XINGCHINA/CHUNMENGDIE-0.8B") == 1);
        check("ms3 deepseek 档位回归", rt.expectedModelSizeGb("deepseek-r1:32b") == 20
                && rt.expectedModelSizeGb("deepseek-r1:14b") == 9
                && rt.expectedModelSizeGb("deepseek-r1:7b") == 5
                && rt.expectedModelSizeGb("deepseek-r1:1.5b") == 2);
        check("ms4 未知模型兜底 2", rt.expectedModelSizeGb("llama3.2:1b") == 2);

        // ================= OS 组：官方支持模型判定 =================
        System.out.println("== OS 组：isOfficiallySupportedModel ==");
        check("os1 deepseek 系列 true", am.isOfficiallySupportedModel("deepseek-r1:7b")
                && am.isOfficiallySupportedModel("DEEPSEEK-R1:1.5B"));
        check("os2 春梦蝶 true", am.isOfficiallySupportedModel(cm));
        check("os3 hf.co 前缀（直拉通道）true", am.isOfficiallySupportedModel("hf.co/bartowski/gemma-2-2b-it-GGUF:Q4_K_M"));
        check("os4 首尾空白宽容", am.isOfficiallySupportedModel("  deepseek-r1:7b "));
        check("os5 其他模型 false（仅提示不阻断）", !am.isOfficiallySupportedModel("llama3.2:1b"));
        check("os6 空串 false", !am.isOfficiallySupportedModel(""));

        // ================= CFG 组：资源文件 =================
        System.out.println("== CFG 组：plugin.yml / config.yml ==");
        String pluginYml = Files.readString(Path.of("/home/z/my-project/ai-v12/resources/plugin.yml"));
        String configYml = Files.readString(Path.of("/home/z/my-project/ai-v12/resources/config.yml"));
        check("cf1 plugin.yml 版本 0.12", pluginYml.contains("version: '0.12'"));
        check("cf2 plugin.yml 主命令 hbkrg 保持", pluginYml.contains("hbkrg:"));
        check("cf3 plugin.yml 旧命令 kerong 不存在", !pluginYml.contains("kerong:"));
        check("cf4 plugin.yml v0.12 注释段", pluginYml.contains("v0.12：本地部署双模型选择"));
        check("cf5 config.yml v0.12 说明段", configYml.contains("v0.12（2026-11-22）更新"));
        check("cf6 config.yml 新键 model-family 默认 deepseek（首次默认）",
                configYml.contains("model-family: \"deepseek\""));
        check("cf7 config.yml config-version 5", configYml.contains("config-version: 5"));
        check("cf8 config.yml 春梦蝶模型名（Ollama 拉取名）",
                configYml.contains("hf.co/XingChina/ChunMengDie-0.8B-Qwen3.5-v1.2:Q8_0"));
        check("cf9 config.yml HuggingFace 模型主页链接",
                configYml.contains("https://huggingface.co/XingChina/ChunMengDie-0.8B-Qwen3.5-v1.2"));
        check("cf10 config.yml 双家族说明（deepseek 默认 + chunmengdie 新选择）",
                configYml.contains("deepseek（默认，首次安装就是它") && configYml.contains("chunmengdie（春梦蝶"));
        check("cf11 config.yml 换模型 FAQ", configYml.contains("怎么换成春梦蝶（猫娘）模型"));
        check("cf12 config.yml v0.11 说明保持", configYml.contains("v0.11（2026-11-19）更新"));
        check("cf13 config.yml v0.10 说明保持", configYml.contains("v0.10（2026-11-19）修复"));
        check("cf14 ai.local.model 注释含双模型口径",
                configYml.contains("DeepSeek 系列（默认）") && configYml.contains("春梦蝶（v0.12 新选择）"));

        // ================= RG 组：v0.11 核心 + v0.7~v0.10 抽样回归 =================
        System.out.println("== RG 组：v0.11 核心 + v0.7~v0.10 抽样回归 ==");
        String d = am.getDEFAULT_SYSTEM_PROMPT();
        check("rg1 默认提示词保持主线一致", d.contains("# 角色设定")
                && d.contains("你是一个友好的游戏群助手，请简洁回答。")
                && d.contains("# 专属知识（服务器规则、玩法说明、常见问题等，写在这里 AI 对话时会参考）"));
        String legacy = am.getLEGACY_DEFAULT_PROMPT();
        File rgDir = new File(work, "rg");
        rgDir.mkdirs();
        Files.write(new File(rgDir, "ais.md").toPath(), b(legacy + "\n"));
        check("rg2 旧默认提示词迁移仍工作", am.migrateLegacyPromptFile(new File(rgDir, "ais.md")));
        Files.write(new File(rgDir, "ai-users.yml").toPath(), b("next-index: 3\n"));
        check("rg3 名片文件清理仍工作", am.cleanupLegacyUserCards(rgDir) == 1);
        RecentGroupMessages.INSTANCE.record("g1", "m1", "r1", "userA", "你好");
        String section = RecentGroupMessages.INSTANCE.renderSection("g1");
        check("rg4 最近消息无名片标注", section.contains("#1 你好") && !section.contains("【"));
        String cs = AiChat.INSTANCE.capabilitySection(true, "（表情：开心.png）", 1, true, 8, 4);
        check("rg5 能力段主线同序（发表情包在前）",
                cs.contains("发表情包") && cs.contains("读网页与搜索")
                        && cs.indexOf("发表情包") < cs.indexOf("读网页与搜索"));
        AiChat ai = AiChat.INSTANCE;
        WebCrawler wc = WebCrawler.INSTANCE;
        List<String> urls = new ArrayList<>();
        ai.parseGetUrls("[GET] https://example.com/a?x=1").forEach(urls::add);
        check("rg6 parseGetUrls 回归", urls.size() == 1 && urls.get(0).equals("https://example.com/a?x=1"));
        check("rg7 parseMemeKeywords 回归", ai.parseMemeKeywords("[表情] 开心 [表情:鼓掌]", 2).equals(Arrays.asList("开心", "鼓掌")));
        check("rg8 stripThink 回归", "正文".equals(ai.stripThink("正文")));
        check("rg9 isDownloadUrl 回归", wc.isDownloadUrl("https://example.com/a.exe") && !wc.isDownloadUrl("https://example.com/page.html"));
        byte[] hdr = new byte[512];
        System.arraycopy("0000644\0".getBytes(StandardCharsets.UTF_8), 0, hdr, 100, 8);
        check("rg10 TarExtractor.parseOctal 回归", TarExtractor.INSTANCE.parseOctal(hdr, 100, 8) == 420L);
        List<String> l1 = KERONGCommand.chatLines("第一行\n\n第二行", "[AI]");
        check("rg11 chatLines 回归", l1.size() == 2 && l1.get(0).equals("[AI] 第一行"));
        check("rg12 拉取重试等待回归", rt.pullRetryWaitSeconds(1) == 10 && rt.pullRetryWaitSeconds(3) == 0);
        check("rg13 下载地址构造回归",
                rt.downloadUrlFor("linux", "amd64", "https://ollama.com/download")
                        .equals("https://ollama.com/download/ollama-linux-amd64.tar.zst"));

        // ---------- 汇总 ----------
        System.out.println();
        System.out.println("TOTAL: " + (pass + fail) + "  PASS: " + pass + "  FAIL: " + fail);
        if (!fails.isEmpty()) {
            System.out.println("FAILED ITEMS:");
            for (String f : fails) System.out.println("  - " + f);
        }
        System.out.println("RESULT: " + (fail == 0 ? "ALL GREEN" : "HAS FAILURES"));
        System.out.println("WORKDIR: " + work);
        System.exit(fail == 0 ? 0 : 1);
    }
}
