# 客户端踢出界面多行渲染实证（1.7.6.8 覆盖轮排查留档）

目的：判定「QQ 拦截提示只显示最上面一行」是客户端还是服务端问题。

方法：从 launchermeta 下载 1.18.2 / 1.19.4 / 1.20.1 / 1.20.4 / 1.20.6 / 1.21.1
六版本官方 client.jar（去签名），加载 DisconnectedScreen 渲染链路同款
StringSplitter（混淆名映射见 SplitTest2.java 的 MAP 表），构造含 \n 的多行
踢出文本，调用 splitLines(FormattedText, width, Style) 观察切行结果。

结论：六版本全部正确按 \n 分行（5 行全保留）——客户端无问题；
真机抓包（arc/kicklines.py）实锤丢行发生在服务端 disallow 路径
（CraftChatMessage.fromStringOrNull 取数组首个），修复见 GameChat.kt
onPlayerLogin KDoc。

SplitTest.java 为初版（仅 1.18.2 映射正确）；SplitTest2.java 为修正版
（六版本正确混淆名 + Component.literal 工厂 + Bootstrap 初始化）。
运行方式见 SplitTest2.java 头注（classpath = 各版本 client-unsigned.jar
+ 版本 JSON libraries 全量 jar + 编译输出）。
