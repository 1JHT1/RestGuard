package com.restguard.config;

import com.restguard.util.Log;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;

/**
 * RestGuard 配置。
 *
 * <p>读取顺序：内置默认值 → 用户配置文件 {@code ~/.restguard/config.properties} → 命令行参数。
 * 首次运行时会自动生成带注释的默认配置文件，方便直接修改。</p>
 */
public final class AppConfig {

    public static final long DEFAULT_INTERVAL_MINUTES = 45L;
    public static final long DEFAULT_REMINDER_SECONDS = 20L;

    /** 提醒间隔允许范围：1 分钟 ~ 24 小时 */
    private static final long MIN_INTERVAL_MINUTES = 1L;
    private static final long MAX_INTERVAL_MINUTES = 24L * 60L;
    /** 单次提醒时长允许范围：1 秒 ~ 1 小时 */
    private static final long MIN_REMINDER_SECONDS = 1L;
    private static final long MAX_REMINDER_SECONDS = 3600L;

    /** 提醒间隔（秒），默认 45 分钟 */
    public long intervalSeconds = DEFAULT_INTERVAL_MINUTES * 60L;
    /** 提醒持续时间（秒），默认 20 秒 */
    public long reminderSeconds = DEFAULT_REMINDER_SECONDS;
    /** true = 所有屏幕都显示，false = 仅主屏 */
    public boolean allScreens = false;
    /** 是否置顶 */
    public boolean alwaysOnTop = true;
    /** 是否播放提示音 */
    public boolean sound = true;

    /** 用户配置目录 {@code ~/.restguard} */
    public static Path configDir() {
        return Paths.get(System.getProperty("user.home"), ".restguard");
    }

    /** 用户配置文件 {@code ~/.restguard/config.properties} */
    public static Path configFile() {
        return configDir().resolve("config.properties");
    }

    public static AppConfig load(String[] args) {
        AppConfig cfg = new AppConfig();

        // 1) 读取用户配置文件 ~/.restguard/config.properties
        Path file = configFile();
        try {
            if (Files.exists(file)) {
                try (InputStream in = Files.newInputStream(file)) {
                    Properties p = new Properties();
                    p.load(new InputStreamReader(in, StandardCharsets.UTF_8));
                    cfg.apply(p);
                }
            } else {
                cfg.writeDefaultConfig(file);
            }
        } catch (Exception e) {
            Log.warn("读取配置失败，使用默认值: " + e.getMessage());
        }

        // 2) 命令行参数覆盖：--interval=30 --reminder=15 --all-screens --no-sound
        if (args != null) {
            cfg.applyArgs(args);
        }
        return cfg;
    }

    /** 应用配置文件中的键值对，非法取值会被忽略并记录警告。 */
    private void apply(Properties p) {
        String v;
        if ((v = p.getProperty("interval.minutes")) != null) {
            Long minutes = parseLong(v);
            if (minutes == null || minutes < MIN_INTERVAL_MINUTES || minutes > MAX_INTERVAL_MINUTES) {
                Log.warn("配置项 interval.minutes 无效（允许 1~1440 的整数）: " + v.trim() + "，已忽略");
            } else {
                intervalSeconds = minutes * 60L;
            }
        }
        if ((v = p.getProperty("reminder.seconds")) != null) {
            Long seconds = parseLong(v);
            if (seconds == null || seconds < MIN_REMINDER_SECONDS || seconds > MAX_REMINDER_SECONDS) {
                Log.warn("配置项 reminder.seconds 无效（允许 1~3600 的整数）: " + v.trim() + "，已忽略");
            } else {
                reminderSeconds = seconds;
            }
        }
        if ((v = p.getProperty("all.screens")) != null) {
            Boolean b = parseBoolean(v);
            if (b == null) {
                Log.warn("配置项 all.screens 无效（true/false）: " + v.trim() + "，已忽略");
            } else {
                allScreens = b;
            }
        }
        if ((v = p.getProperty("always.on.top")) != null) {
            Boolean b = parseBoolean(v);
            if (b == null) {
                Log.warn("配置项 always.on.top 无效（true/false）: " + v.trim() + "，已忽略");
            } else {
                alwaysOnTop = b;
            }
        }
        if ((v = p.getProperty("sound")) != null) {
            Boolean b = parseBoolean(v);
            if (b == null) {
                Log.warn("配置项 sound 无效（true/false）: " + v.trim() + "，已忽略");
            } else {
                sound = b;
            }
        }
    }

    /** 解析命令行参数，同时兼容 {@code --interval=30} 与 {@code --interval 30} 两种写法。 */
    private void applyArgs(String[] args) {
        for (int i = 0; i < args.length; i++) {
            String a = args[i];
            if (a == null || a.isEmpty()) {
                continue;
            }
            if (a.startsWith("--interval=")) {
                applyIntervalArg(a.substring("--interval=".length()));
            } else if (a.equals("--interval")) {
                if (i + 1 < args.length && !args[i + 1].startsWith("--")) {
                    applyIntervalArg(args[++i]);
                } else {
                    Log.warn("参数 --interval 缺少取值（分钟），已忽略");
                }
            } else if (a.startsWith("--reminder=")) {
                applyReminderArg(a.substring("--reminder=".length()));
            } else if (a.equals("--reminder")) {
                if (i + 1 < args.length && !args[i + 1].startsWith("--")) {
                    applyReminderArg(args[++i]);
                } else {
                    Log.warn("参数 --reminder 缺少取值（秒），已忽略");
                }
            } else if (a.equals("--all-screens")) {
                allScreens = true;
            } else if (a.equals("--no-sound")) {
                sound = false;
            }
        }
    }

    private void applyIntervalArg(String raw) {
        Long minutes = parseLong(raw);
        if (minutes == null || minutes < MIN_INTERVAL_MINUTES || minutes > MAX_INTERVAL_MINUTES) {
            Log.warn("无效的 --interval 参数（允许 1~1440 的整数分钟）: " + String.valueOf(raw).trim() + "，已忽略");
            return;
        }
        intervalSeconds = minutes * 60L;
    }

    private void applyReminderArg(String raw) {
        Long seconds = parseLong(raw);
        if (seconds == null || seconds < MIN_REMINDER_SECONDS || seconds > MAX_REMINDER_SECONDS) {
            Log.warn("无效的 --reminder 参数（允许 1~3600 的整数秒）: " + String.valueOf(raw).trim() + "，已忽略");
            return;
        }
        reminderSeconds = seconds;
    }

    private void writeDefaultConfig(Path file) {
        try {
            Files.createDirectories(file.getParent());
            String content = "# RestGuard 电脑使用安全管家配置文件\n"
                    + "# 修改后重启 RestGuard 即可生效\n"
                    + "\n"
                    + "# 提醒间隔（分钟），默认 45\n"
                    + "interval.minutes=" + DEFAULT_INTERVAL_MINUTES + "\n"
                    + "# 单次提醒持续时长（秒），超时自动关闭，默认 20\n"
                    + "reminder.seconds=" + DEFAULT_REMINDER_SECONDS + "\n"
                    + "# 多屏策略：true = 所有屏幕都显示，false = 仅主屏\n"
                    + "all.screens=false\n"
                    + "# 是否置顶显示\n"
                    + "always.on.top=true\n"
                    + "# 是否播放提示音\n"
                    + "sound=true\n";
            Files.writeString(file, content, StandardCharsets.UTF_8);
        } catch (IOException e) {
            Log.warn("写入默认配置失败: " + e.getMessage());
        }
    }

    private static Long parseLong(String raw) {
        if (raw == null) {
            return null;
        }
        try {
            return Long.parseLong(cleanValue(raw));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static Boolean parseBoolean(String raw) {
        if (raw == null) {
            return null;
        }
        String s = cleanValue(raw);
        if ("true".equalsIgnoreCase(s)) {
            return Boolean.TRUE;
        }
        if ("false".equalsIgnoreCase(s)) {
            return Boolean.FALSE;
        }
        return null;
    }

    /**
     * 去掉首尾空白及命令行/配置文件末尾误带的分号（{@code ;} / {@code ；}），
     * 例如 {@code --reminder=15;} 仍按 {@code 15} 处理。
     */
    private static String cleanValue(String raw) {
        String s = raw.trim();
        while (s.endsWith(";") || s.endsWith("；")) {
            s = s.substring(0, s.length() - 1).trim();
        }
        return s;
    }
}
