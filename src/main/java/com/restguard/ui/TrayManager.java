package com.restguard.ui;

import com.restguard.config.AppConfig;
import com.restguard.timer.RestScheduler;
import com.restguard.util.Log;

import java.awt.AWTException;
import java.awt.CheckboxMenuItem;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.MenuItem;
import java.awt.PopupMenu;
import java.awt.RenderingHints;
import java.awt.SystemTray;
import java.awt.TrayIcon;
import java.awt.image.BufferedImage;

/**
 * 系统托盘：安装 16×16 代码绘制图标，提供「立即休息 / 暂停提醒 / 退出」菜单。
 */
public final class TrayManager {

    private static SystemTray tray;
    private static TrayIcon icon;

    private TrayManager() {
    }

    public static void install(AppConfig cfg, RestScheduler scheduler) {
        if (!SystemTray.isSupported()) {
            Log.warn("当前系统不支持系统托盘，程序仍会定时提醒。");
            return;
        }
        try {
            tray = SystemTray.getSystemTray();

            PopupMenu menu = new PopupMenu();

            MenuItem restNow = new MenuItem("立即休息");
            restNow.addActionListener(e -> {
                Log.info("托盘菜单：立即休息");
                scheduler.restNow();
            });

            CheckboxMenuItem pause = new CheckboxMenuItem("暂停提醒");
            pause.addItemListener(e -> scheduler.setPaused(pause.getState()));

            MenuItem exit = new MenuItem("退出");
            exit.addActionListener(e -> {
                Log.info("托盘菜单：退出");
                scheduler.shutdown();
                System.exit(0);
            });

            menu.add(restNow);
            menu.add(pause);
            menu.addSeparator();
            menu.add(exit);

            icon = new TrayIcon(createIcon(), "RestGuard · 电脑使用安全管家", menu);
            icon.setImageAutoSize(true);
            // 双击托盘图标也可立即休息（Windows 下 ActionListener 由双击触发）
            icon.addActionListener(e -> {
                Log.info("托盘图标：双击立即休息");
                scheduler.restNow();
            });
            tray.add(icon);

            Log.info("托盘图标已安装");
        } catch (AWTException e) {
            Log.error("托盘安装失败", e);
        } catch (Throwable t) {
            Log.error("托盘安装异常", t);
        }
    }

    /** 用代码绘制一个 16×16 的时钟图标，避免依赖外部图片资源 */
    private static Image createIcon() {
        BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(79, 142, 247));
        g.fillOval(1, 1, 14, 14);
        g.setColor(Color.WHITE);
        g.setStroke(new java.awt.BasicStroke(1.6f));
        g.drawOval(3, 3, 10, 10);
        g.drawLine(8, 8, 8, 4);
        g.drawLine(8, 8, 11, 9);
        g.dispose();
        return img;
    }
}
