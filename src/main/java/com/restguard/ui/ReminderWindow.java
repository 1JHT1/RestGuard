package com.restguard.ui;

import com.restguard.config.AppConfig;
import com.restguard.util.Log;

import javax.swing.JWindow;
import javax.swing.SwingUtilities;
import java.awt.Color;
import java.awt.GraphicsDevice;
import java.awt.GraphicsEnvironment;
import java.awt.Rectangle;
import java.awt.Toolkit;
import java.awt.Window;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 提醒窗口：按配置在所有屏幕或仅主屏创建全屏透明的置顶 JWindow，
 * 显示 ReminderPanel 并阻塞调度线程，直到用户点击任意处、超时自动关闭或线程被中断。
 */
public final class ReminderWindow {

    private ReminderWindow() {
    }

    /**
     * 显示提醒窗口并阻塞，直到用户关闭或超时。
     * 必须在非 EDT 线程调用（调度线程调用即可）。
     */
    public static void showAndWait(AppConfig cfg) throws Exception {
        GraphicsEnvironment ge = GraphicsEnvironment.getLocalGraphicsEnvironment();
        GraphicsDevice[] all = ge.getScreenDevices();
        GraphicsDevice[] targets = cfg.allScreens ? all : new GraphicsDevice[]{ge.getDefaultScreenDevice()};

        CountDownLatch latch = new CountDownLatch(1);
        List<JWindow> windows = new ArrayList<>();
        List<ReminderPanel> panels = new ArrayList<>();
        AtomicBoolean closing = new AtomicBoolean(false);

        // 可在 EDT（鼠标点击 / Swing Timer）或调度线程（被中断）调用
        Runnable closeAll = () -> {
            if (!closing.compareAndSet(false, true)) {
                return;
            }
            Runnable disposeTask = () -> {
                for (ReminderPanel p : panels) {
                    p.stop();
                }
                for (JWindow w : windows) {
                    w.setVisible(false);
                    w.dispose();
                }
                latch.countDown();
            };
            if (SwingUtilities.isEventDispatchThread()) {
                disposeTask.run();
            } else {
                // 统一派发到 EDT 执行销毁：不依赖调用线程的中断状态，
                // 避免线程已中断时 Window.dispose() 内部等待被中止而残留在屏幕上
                SwingUtilities.invokeLater(disposeTask);
                try {
                    latch.await(2, TimeUnit.SECONDS);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                }
            }
        };

        try {
            SwingUtilities.invokeAndWait(() -> {
                for (GraphicsDevice dev : targets) {
                    Rectangle bounds = dev.getDefaultConfiguration().getBounds();

                    JWindow w = new JWindow();
                    w.setType(Window.Type.UTILITY);
                    w.setBackground(new Color(0, 0, 0, 0)); // 全透明背景
                    w.setBounds(bounds);
                    w.setAlwaysOnTop(cfg.alwaysOnTop);
                    w.setFocusableWindowState(true);
                    w.addWindowListener(new WindowAdapter() {
                        @Override
                        public void windowClosing(WindowEvent e) {
                            closeAll.run();
                        }

                        @Override
                        public void windowClosed(WindowEvent e) {
                            closeAll.run();
                        }
                    });

                    ReminderPanel panel = new ReminderPanel(cfg.reminderSeconds * 1000L, closeAll);
                    w.setContentPane(panel);

                    windows.add(w);
                    panels.add(panel);
                }

                for (JWindow w : windows) {
                    w.setVisible(true);
                    w.toFront();
                    w.requestFocus();
                    w.getContentPane().requestFocusInWindow();
                }
                Log.info("提醒窗口已显示（" + cfg.reminderSeconds + " 秒后自动关闭）");
            });
            if (cfg.sound) {
                playBeep();
            }
        } catch (Exception e) {
            // 创建窗口失败时清理已创建的资源
            closeAll.run();
            throw e;
        }

        // 若系统不支持透明，退化为不透明窗口也不会崩溃
        try {
            latch.await();
        } catch (InterruptedException e) {
            // 调度器 shutdown 时中断等待，主动关闭提醒窗口
            Thread.interrupted();
            closeAll.run();
            try {
                latch.await(2, TimeUnit.SECONDS);
            } catch (InterruptedException ignore) {
                Thread.currentThread().interrupt();
            }
        }

        Log.info("提醒已结束");
    }

    private static void playBeep() {
        try {
            Toolkit.getDefaultToolkit().beep();
        } catch (Exception ignore) {
        }
    }
}
