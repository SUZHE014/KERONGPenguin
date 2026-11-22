import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.List;

/**
 * 用正确混淆名直接加载各版本客户端的 StringSplitter，
 * 调用 splitLines(FormattedText, int, Style)（DisconnectedScreen →
 * MultiLineLabel.create → Font.split → StringSplitter.splitLines 同链路），
 * 观察多行（\n）踢出消息在客户端切行算法下是否正确分为多行。
 */
public class SplitTest2 {
    public static void main(String[] args) throws Exception {
        // {版本, splitter, widthProvider, formattedText, style, component类, bootstrap类}
        String[][] MAP = {
            {"1.18.2", "dze", "dze$f", "qn",  "qu", "qx",  null},
            {"1.19.4", "emt", "emt$f", "tn",  "uf", "tj",  "adf"},
            {"1.20.1", "enz", "enz$f", "ta",  "ts", "sw",  "acs"},
            {"1.20.4", "evu", "evu$f", "vk",  "wc", "vf",  "ahi"},
            {"1.20.6", "ffs", "ffs$f", "xu",  "ym", "xp",  "alh"},
            {"1.21.1", "fgz", "fgz$f", "xe",  "xw", "wz",  "akt"},
        };
        String kickText = "&c===== QQ 绑定验证 =====\n你还未绑定 QQ，无法进入服务器\n你的专属绑定码: 12345\n请在 QQ 群发送: 12345\n（绑定码 10 分钟内有效）";
        for (String[] cfg : MAP) {
            String ver = cfg[0];
            boolean legacy = "1.18.2".equals(ver);
            try {
                Class<?> splitter = Class.forName(cfg[1]);
                Class<?> widthProvider = Class.forName(cfg[2]);
                Class<?> formattedText = Class.forName(cfg[3]);
                Class<?> styleCls = Class.forName(cfg[4]);
                Class<?> componentCls = Class.forName(cfg[5]);

                // Bootstrap.bootStrap()（1.19.4+ 若需要）
                if (cfg[6] != null) {
                    try {
                        Class<?> boot = Class.forName(cfg[6]);
                        for (Method m : boot.getDeclaredMethods()) {
                            if (java.lang.reflect.Modifier.isStatic(m.getModifiers())
                                && m.getParameterCount() == 0 && m.getReturnType() == void.class
                                && !java.lang.reflect.Modifier.isPrivate(m.getModifiers())) {
                                m.setAccessible(true);
                                try { m.invoke(null); System.out.println("[" + ver + "] bootstrap: " + m.getName() + " ok"); break; } catch (Throwable ignored) {}
                            }
                        }
                    } catch (Throwable t) { System.out.println("[" + ver + "] bootstrap 跳过: " + t); }
                }

                Object wp = Proxy.newProxyInstance(
                    SplitTest2.class.getClassLoader(), new Class[]{widthProvider},
                    (proxy, method, margs) -> {
                        if (method.getName().equals("getWidth")) return 8.0f;
                        return null;
                    });
                Constructor<?> ctor = splitter.getDeclaredConstructor(widthProvider);
                ctor.setAccessible(true);
                Object instance = ctor.newInstance(wp);

                Object component;
                if (legacy) {
                    Constructor<?> tcCtor = null;
                    for (Constructor<?> c : componentCls.getDeclaredConstructors()) {
                        if (c.getParameterCount() == 1 && c.getParameterTypes()[0] == String.class) {
                            tcCtor = c; tcCtor.setAccessible(true);
                        }
                    }
                    component = tcCtor.newInstance(kickText);
                } else {
                    // Component.literal(String) -> b
                    Method literal = null;
                    for (Method m : componentCls.getDeclaredMethods()) {
                        if (java.lang.reflect.Modifier.isStatic(m.getModifiers()) && m.getParameterCount() == 1
                            && m.getParameterTypes()[0] == String.class) {
                            literal = m; literal.setAccessible(true);
                        }
                    }
                    component = literal.invoke(null, kickText);
                }

                Object emptyStyle = null;
                for (Method m : styleCls.getDeclaredMethods()) {
                    if (java.lang.reflect.Modifier.isStatic(m.getModifiers()) && m.getParameterCount() == 0
                        && m.getReturnType() == styleCls) {
                        m.setAccessible(true);
                        emptyStyle = m.invoke(null);
                        break;
                    }
                }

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
                @SuppressWarnings("unchecked")
                List<Object> lines = (List<Object>) split.invoke(instance, component, 400, emptyStyle);
                StringBuilder sb = new StringBuilder();
                sb.append("【").append(ver).append("】 ").append(split.getName())
                  .append("(text,400,style) -> ").append(lines.size()).append(" 行");
                if (lines.size() != 5) sb.append("   <<< 预期 5 行!");
                System.out.println(sb);
                int i = 0;
                for (Object line : lines) {
                    System.out.println("   行" + (i++) + ": [" + getString(line) + "]");
                }
            } catch (Throwable t) {
                Throwable root = t; while (root.getCause() != null) root = root.getCause();
                System.out.println("【" + ver + "】 异常: " + root);
            }
        }
    }

    static String getString(Object component) {
        try {
            for (Method m : component.getClass().getMethods()) {
                if (m.getReturnType() == String.class && m.getParameterCount() == 0 && !m.getName().contains("$")) {
                    try { Object r = m.invoke(component); if (r instanceof String) return (String) r; } catch (Exception ignored) {}
                }
            }
        } catch (Throwable ignored) {}
        return component.toString();
    }
}
