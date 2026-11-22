import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.List;

/**
 * 直接加载各版本客户端 jar 的 StringSplitter，构造 TextComponent 多行文本，
 * 调用 splitLines(FormattedText, int, Style)（DisconnectedScreen →
 * MultiLineLabel.create → Font.split → StringSplitter.splitLines 同链路），
 * 观察多行（\n）踢出消息在客户端切行算法下是否正确分为多行。
 *
 * 参数: <混淆名前缀映射> 见 main 中 MAP。
 */
public class SplitTest {
    public static void main(String[] args) throws Exception {
        // 版本 → {splitter, widthProvider, formattedText, style, textComponent}
        String[][] MAP = {
            {"1.18.2", "dze", "dze$f", "qn", "qu", "qx"},
            {"1.19.4", "emt", "emt$f", "oi", "qp", "pz"},
            {"1.20.1", "enz", "enz$f", "os", "qr", "ps"},
            {"1.20.4", "evu", "evu$f", "ox", "qv", "pt"},
            {"1.20.6", "ffs", "ffs$f", "xv", "wr", "tf"},
            {"1.21.1", "fgz", "fgz$f", "xe", "xw", "ur"},
        };
        String kickText = "&c===== QQ 绑定验证 =====\n你还未绑定 QQ，无法进入服务器\n你的专属绑定码: 12345\n请在 QQ 群发送: 12345\n（绑定码 10 分钟内有效）";
        for (String[] cfg : MAP) {
            String ver = cfg[0];
            try {
                Class<?> splitter = Class.forName(cfg[1]);
                Class<?> widthProvider = Class.forName(cfg[2]);
                Class<?> formattedText = Class.forName(cfg[3]);
                Class<?> styleCls = Class.forName(cfg[4]);
                Class<?> textComponent = Class.forName(cfg[5]);

                Object wp = Proxy.newProxyInstance(
                    SplitTest.class.getClassLoader(), new Class[]{widthProvider},
                    (proxy, method, margs) -> {
                        if (method.getName().equals("getWidth")) return 8.0f;
                        return null;
                    });
                Constructor<?> ctor = splitter.getDeclaredConstructor(widthProvider);
                ctor.setAccessible(true);
                Object instance = ctor.newInstance(wp);

                Constructor<?> tcCtor = null;
                for (Constructor<?> c : textComponent.getDeclaredConstructors()) {
                    if (c.getParameterCount() == 1 && c.getParameterTypes()[0] == String.class) {
                        tcCtor = c; tcCtor.setAccessible(true);
                    }
                }
                if (tcCtor == null) { System.out.println(ver + ": 找不到 TextComponent(String) 构造器"); continue; }

                Object emptyStyle = null;
                for (Method m : styleCls.getDeclaredMethods()) {
                    if (java.lang.reflect.Modifier.isStatic(m.getModifiers()) && m.getParameterCount() == 0
                        && m.getReturnType() == styleCls) {
                        m.setAccessible(true);
                        emptyStyle = m.invoke(null);
                        break;
                    }
                }
                Object component = tcCtor.newInstance(kickText);

                // splitLines(FormattedText, int, Style)：方法名 b，参数 (qn类, int, qu类)
                Method split = null;
                for (Method m : splitter.getDeclaredMethods()) {
                    if (m.getParameterCount() == 3
                        && formattedText.isAssignableFrom(m.getParameterTypes()[0])
                        && m.getParameterTypes()[1] == int.class
                        && m.getParameterTypes()[2] == styleCls
                        && List.class == m.getReturnType()) {
                        split = m; split.setAccessible(true);
                    }
                }
                if (split == null) { System.out.println(ver + ": 找不到 splitLines(FormattedText,int,Style)"); continue; }
                @SuppressWarnings("unchecked")
                List<Object> lines = (List<Object>) split.invoke(instance, component, 400, emptyStyle);
                StringBuilder sb = new StringBuilder();
                sb.append("【").append(ver).append("】 ").append(split.getName())
                  .append("(text,400,style) -> ").append(lines.size()).append(" 行:\n");
                int i = 0;
                for (Object line : lines) {
                    String s = getString(line, formattedText);
                    sb.append("   行").append(i++).append(": [").append(s).append("]\n");
                }
                System.out.print(sb);
            } catch (Throwable t) {
                System.out.println("【" + ver + "】 异常: " + t);
                t.printStackTrace(System.out);
            }
        }
    }

    static String getString(Object component, Class<?> formattedText) {
        try {
            for (Method m : formattedText.getMethods()) {
                if (m.getReturnType() == String.class && m.getParameterCount() == 0) {
                    try { return (String) m.invoke(component); } catch (Exception ignored) {}
                }
            }
            for (Method m : component.getClass().getMethods()) {
                if (m.getReturnType() == String.class && m.getParameterCount() == 0) {
                    try { return (String) m.invoke(component); } catch (Exception ignored) {}
                }
            }
        } catch (Throwable ignored) {}
        return component.toString();
    }
}
