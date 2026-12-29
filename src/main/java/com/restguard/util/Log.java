package com.restguard.util;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 轻量日志工具：控制台输出 + 追加写入 {@code ~/.restguard/restguard.log}。
 * 后台通过 javaw 启动时控制台不可见，日志文件便于排查问题。
 */
public final class Log {

    private static final DateTimeFormatter CONSOLE_FMT = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final DateTimeFormatter FILE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final long MAX_LOG_BYTES = 2L * 1024L * 1024L;

    private static final Path LOG_FILE = Paths.get(System.getProperty("user.home"), ".restguard", "restguard.log");
    private static final Object FILE_LOCK = new Object();

    static {
        try {
            Files.createDirectories(LOG_FILE.getParent());
            if (Files.exists(LOG_FILE) && Files.size(LOG_FILE) > MAX_LOG_BYTES) {
                Files.move(LOG_FILE, LOG_FILE.resolveSibling("restguard.log.1"), StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (Exception ignore) {
            // 日志不可写不应影响主流程
        }
    }

    private Log() {
    }

    private static void out(String level, String msg) {
        LocalDateTime now = LocalDateTime.now();
        System.out.println("[" + now.format(CONSOLE_FMT) + "] [" + level + "] " + msg);
        appendToFile("[" + now.format(FILE_FMT) + "] [" + level + "] " + msg);
    }

    private static void appendToFile(String line) {
        synchronized (FILE_LOCK) {
            try {
                Files.createDirectories(LOG_FILE.getParent());
                Files.writeString(LOG_FILE, line + System.lineSeparator(), StandardCharsets.UTF_8,
                        StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            } catch (Exception ignore) {
                // 日志不可写不应影响主流程
            }
        }
    }

    public static void info(String m) {
        out("INFO", String.valueOf(m));
    }

    public static void warn(String m) {
        out("WARN", String.valueOf(m));
    }

    public static void error(String m, Throwable t) {
        out("ERROR", String.valueOf(m));
        if (t != null) {
            t.printStackTrace(System.err);
            StringWriter sw = new StringWriter();
            t.printStackTrace(new PrintWriter(sw));
            appendToFile(sw.toString());
        }
    }

    /** 日志文件位置，便于排查后台运行问题。 */
    public static Path logFile() {
        return LOG_FILE;
    }
}
