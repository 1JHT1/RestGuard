package com.restguard.timer;

import com.restguard.config.AppConfig;
import com.restguard.ui.ReminderWindow;
import com.restguard.util.Log;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 单线程定时调度器。
 *
 * <p>使用 scheduleWithFixedDelay：tick 内部阻塞等待提醒窗口关闭，
 * 因此下一次提醒始终从「这次提醒结束」开始计时，避免用户正在休息时又被弹窗。</p>
 */
public final class RestScheduler {

    private final AppConfig cfg;
    private final ScheduledExecutorService exec =
            Executors.newSingleThreadScheduledExecutor(r -> {
                Thread t = new Thread(r, "rest-scheduler");
                t.setDaemon(true);
                return t;
            });

    /** 防止「立即休息」与自动调度同时弹出多个提醒 */
    private final AtomicBoolean active = new AtomicBoolean(false);

    private volatile boolean paused = false;
    private volatile ScheduledFuture<?> future;

    public RestScheduler(AppConfig cfg) {
        this.cfg = cfg;
    }

    public void start() {
        // 首次延迟一个间隔，之后每次「上次提醒结束后」再延迟一个间隔
        future = exec.scheduleWithFixedDelay(
                this::scheduledTick,
                cfg.intervalSeconds,
                cfg.intervalSeconds,
                TimeUnit.SECONDS);
        Log.info("调度已启动，间隔 " + cfg.intervalSeconds + " 秒，下次提醒约在 "
                + LocalDateTime.now().plusSeconds(cfg.intervalSeconds)
                        .format(DateTimeFormatter.ofPattern("HH:mm:ss")));
    }

    private void scheduledTick() {
        if (paused) {
            return;
        }
        showReminder();
    }

    /** 实际弹出提醒并阻塞至关闭；active 保证同一时刻只有一个提醒。 */
    private void showReminder() {
        if (!active.compareAndSet(false, true)) {
            return;
        }
        try {
            ReminderWindow.showAndWait(cfg);
        } catch (Throwable t) {
            Log.error("提醒窗口异常", t);
        } finally {
            active.set(false);
        }
    }

    /** 托盘菜单「立即休息」：无视暂停状态，立刻弹出提醒。 */
    public void restNow() {
        if (exec.isShutdown()) {
            return;
        }
        if (active.get()) {
            Log.info("提醒已在显示中，忽略重复触发");
            return;
        }
        exec.submit(() -> {
            if (active.get()) {
                return;
            }
            if (paused) {
                Log.info("已暂停状态下收到「立即休息」，仍立即弹出提醒");
            }
            showReminder();
        });
    }

    public void setPaused(boolean p) {
        if (this.paused == p) {
            return;
        }
        this.paused = p;
        Log.info(p ? "提醒已暂停" : "提醒已恢复");
    }

    public boolean isPaused() {
        return paused;
    }

    public boolean isShowing() {
        return active.get();
    }

    public void shutdown() {
        paused = true;
        ScheduledFuture<?> f = future;
        if (f != null) {
            // 不在此处中断工作线程，统一由 shutdownNow 中断一次，避免连续中断打断窗口清理
            f.cancel(false);
        }
        exec.shutdownNow();
    }
}
