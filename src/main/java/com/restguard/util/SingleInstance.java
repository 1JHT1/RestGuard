package com.restguard.util;

import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;

/**
 * 基于文件锁的单实例控制：重复启动时第二个进程立即退出。
 */
public final class SingleInstance {

    private static FileChannel channel;
    private static FileLock lock;

    private SingleInstance() {
    }

    public static void acquireOrExit() {
        try {
            Path p = Paths.get(System.getProperty("user.home"), ".restguard", "restguard.lock");
            Files.createDirectories(p.getParent());
            channel = FileChannel.open(p, StandardOpenOption.CREATE, StandardOpenOption.WRITE);
            lock = channel.tryLock();
            if (lock == null) {
                Log.info("检测到 RestGuard 已在运行，本次启动退出（新参数不会生效；如需调整请先从托盘退出后重新启动）");
                System.err.println("RestGuard 已在运行，本次启动退出。");
                System.exit(0);
            }
        } catch (Exception e) {
            // 锁文件异常不阻断主流程
            Log.warn("单实例锁异常: " + e.getMessage());
        }
    }

    public static void release() {
        try {
            if (lock != null) {
                lock.release();
            }
        } catch (Exception ignore) {
        }
        try {
            if (channel != null) {
                channel.close();
            }
        } catch (Exception ignore) {
        }
        lock = null;
        channel = null;
    }
}
