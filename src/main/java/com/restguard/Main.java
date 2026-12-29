package com.restguard;

import com.restguard.config.AppConfig;
import com.restguard.timer.RestScheduler;
import com.restguard.ui.TrayManager;
import com.restguard.util.Log;
import com.restguard.util.SingleInstance;

import javax.swing.SwingUtilities;
import java.util.concurrent.CountDownLatch;

/**
 * RestGuard 启动入口：加载配置 → 单实例锁 → 启动调度 → 安装托盘 → 后台常驻。
 */
public final class Main {

    public static final String VERSION = "1.0.0";

    private Main() {
    }

    public static void main(String[] args) throws Exception {
        for (String a : args) {
            if ("--help".equals(a) || "-h".equals(a)) {
                System.out.println(usage());
                return;
            }
            if ("--version".equals(a) || "-V".equals(a)) {
                System.out.println("RestGuard " + VERSION);
                return;
            }
        }

        AppConfig cfg = AppConfig.load(args);

        SingleInstance.acquireOrExit();

        RestScheduler scheduler = new RestScheduler(cfg);

        SwingUtilities.invokeLater(() -> {
            try {
                TrayManager.install(cfg, scheduler);
            } catch (Throwable t) {
                Log.error("托盘安装异常", t);
            }
        });

        scheduler.start();

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            scheduler.shutdown();
            SingleInstance.release();
            Log.info("RestGuard 已退出");
        }, "restguard-shutdown"));

        Log.info("RestGuard 启动成功：每 " + (cfg.intervalSeconds / 60)
                + " 分钟提醒一次，每次 " + cfg.reminderSeconds + " 秒");
        Log.info("配置文件：" + AppConfig.configFile() + "；运行日志：" + Log.logFile());

        // 主线程挂起，保持进程存活
        new CountDownLatch(1).await();
    }

    private static String usage() {
        return "RestGuard " + VERSION + " · 电脑使用安全管家\n"
                + "\n"
                + "用法：java -jar restguard.jar [选项]\n"
                + "\n"
                + "选项：\n"
                + "  --interval=N      提醒间隔（分钟，默认 45）\n"
                + "  --reminder=N      单次提醒持续时长（秒，默认 20）\n"
                + "  --all-screens     在所有屏幕显示提醒（默认仅主屏）\n"
                + "  --no-sound        关闭提示音\n"
                + "  --help, -h        显示本帮助\n"
                + "  --version, -V     显示版本号\n"
                + "\n"
                + "配置文件：~/.restguard/config.properties（首次运行自动生成）\n"
                + "后台启动：start \"\" javaw -jar restguard.jar  或双击 run.bat\n"
                + "npm 启动：npm run dev -- --interval=30 --reminder=15";
    }
}
