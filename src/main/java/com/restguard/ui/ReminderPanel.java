package com.restguard.ui;

import com.restguard.render.ParticleSystem;
import com.restguard.render.PixelCharacter;

import javax.swing.JPanel;
import javax.swing.Timer;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Point2D;

/**
 * 提醒面板：全屏暗色遮罩 + 光晕/光环 + 3D 像素小人 + 上升粒子 + 标题与倒计时。
 * 点击任意位置开始淡出关闭；到达 deadline 后自动淡出关闭。
 */
public final class ReminderPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private static final int TICK_MS = 25;
    private static final double TICK_SECONDS = 0.025;
    private static final int COUNTDOWN_SEGMENTS = 24;
    private static final int BURST_COUNT = 52;

    private final long durationMillis;
    private final long deadline;
    private final Runnable onClose;

    private double phase = 0;
    private float alpha = 0f;
    private boolean closing = false;
    private boolean burstDone = false;
    private double spawnAcc = 0;

    private final ParticleSystem particles = new ParticleSystem();
    private final Timer timer;

    private int lastCx, lastFootY, lastScale;

    public ReminderPanel(long durationMillis, Runnable onClose) {
        this.durationMillis = Math.max(1L, durationMillis);
        this.deadline = System.currentTimeMillis() + this.durationMillis;
        this.onClose = onClose;

        setOpaque(false);
        setFocusable(true);
        setBackground(new Color(0, 0, 0, 0));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                beginClose();
            }
        });

        timer = new Timer(TICK_MS, e -> onTick());
        timer.setCoalesce(true);
        timer.start();
    }

    private void onTick() {
        long now = System.currentTimeMillis();

        if (!closing) {
            if (alpha < 1f) {
                alpha = Math.min(1f, alpha + 0.06f);
            }
            if (now >= deadline) {
                beginClose();
            }
        } else {
            alpha -= 0.08f;
            if (alpha <= 0f) {
                alpha = 0f;
                stop();
                if (onClose != null) {
                    onClose.run();
                }
                return;
            }
        }

        phase += 0.06;

        // 首次出现时来一波粒子爆发，之后持续从角色周围升腾
        if (!burstDone && lastScale > 0) {
            burstDone = true;
            particles.spawn(lastCx, lastFootY - PixelCharacter.H * lastScale * 0.42, BURST_COUNT, lastScale * 9);
        }
        spawnAcc += TICK_SECONDS;
        if (spawnAcc >= 0.08 && lastScale > 0) {
            spawnAcc = 0;
            particles.spawn(lastCx, lastFootY - PixelCharacter.H * lastScale * 0.25, 3, lastScale * 8);
        }
        particles.update(TICK_SECONDS);
        // 驱动淡入淡出、小人浮动、光环脉动与粒子动画
        repaint();
    }

    private void beginClose() {
        if (closing) {
            return;
        }
        closing = true;
    }

    public void stop() {
        if (timer != null && timer.isRunning()) {
            timer.stop();
        }
        particles.clear();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) {
            return;
        }

        Graphics2D g2 = (Graphics2D) g.create();
        try {
            float a = Math.max(0f, Math.min(1f, alpha));
            g2.setComposite(AlphaComposite.SrcOver.derive(a));

            int cx = w / 2;
            int cy = h / 2;

            // 全屏暗色遮罩
            g2.setColor(new Color(0, 0, 0, 150));
            g2.fillRect(0, 0, w, h);

            int scale = Math.max(6, Math.min(w, h) / 66);
            int footY = cy + (int) (PixelCharacter.H * scale * 0.52);
            lastCx = cx;
            lastFootY = footY;
            lastScale = scale;

            int charCy = footY - (PixelCharacter.H * scale) / 2;

            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

            // 光晕、脉动光环、地面投影
            drawGlow(g2, cx, charCy, scale);
            drawHalo(g2, cx, charCy, scale);
            drawShadow(g2, cx, footY, scale);

            // 像素小人（关闭抗锯齿以保持像素锐利）
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
            PixelCharacter.draw(g2, cx, footY, scale, phase);

            // 粒子
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            particles.draw(g2);

            // 文字与倒计时
            drawText(g2, cx, footY, scale);
        } finally {
            g2.dispose();
        }
    }

    private void drawGlow(Graphics2D g2, int cx, int cy, int scale) {
        int radius = (int) (PixelCharacter.W * scale * 1.95);
        float pulse = (float) (0.58 + 0.18 * Math.sin(phase * 2));
        RadialGradientPaint p = new RadialGradientPaint(
                new Point2D.Float(cx, cy), radius,
                new float[]{0f, 0.50f, 1f},
                new Color[]{
                        new Color(125, 208, 255, clampAlpha(128 * pulse)),
                        new Color(76, 148, 255, clampAlpha(50 * pulse)),
                        new Color(76, 148, 255, 0)
                });
        g2.setPaint(p);
        g2.fillOval(cx - radius, cy - radius, radius * 2, radius * 2);
    }

    /** 围绕小人的两层脉动光环，半径与透明度随时间呼吸。 */
    private void drawHalo(Graphics2D g2, int cx, int cy, int scale) {
        float pulse = (float) (0.5 + 0.5 * Math.sin(phase * 1.6));
        int base = (int) (PixelCharacter.W * scale * 0.88);
        int r1 = (int) (base * (0.92 + 0.05 * Math.sin(phase * 1.1)));
        int r2 = (int) (base * (1.04 + 0.035 * Math.sin(phase * 1.1 - 1.2)));

        g2.setStroke(new BasicStroke(Math.max(1.5f, scale * 0.14f), BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER));
        g2.setColor(new Color(135, 222, 255, clampAlpha(60 + 48 * pulse)));
        g2.drawOval(cx - r1, cy - r1, r1 * 2, r1 * 2);

        g2.setStroke(new BasicStroke(Math.max(1f, scale * 0.10f), BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER));
        g2.setColor(new Color(150, 228, 255, clampAlpha(26 + 22 * (1 - pulse))));
        g2.drawOval(cx - r2, cy - r2, r2 * 2, r2 * 2);
    }

    private void drawShadow(Graphics2D g2, int cx, int footY, int scale) {
        int sw = (int) (PixelCharacter.W * scale * 1.02);
        int sh = Math.max(8, Math.round(scale * 1.9f));
        RadialGradientPaint shadow = new RadialGradientPaint(
                new Point2D.Float(cx, footY), Math.max(1, sw / 2f),
                new float[]{0f, 1f},
                new Color[]{new Color(0, 0, 0, 160), new Color(0, 0, 0, 0)});
        g2.setPaint(shadow);
        g2.fillOval(cx - sw / 2, footY - sh / 2, sw, sh);
    }

    private void drawText(Graphics2D g2, int cx, int footY, int scale) {
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        int titleSize = Math.max(26, scale * 4);
        Font titleFont = new Font("Microsoft YaHei", Font.BOLD, titleSize);
        g2.setFont(titleFont);
        FontMetrics fm = g2.getFontMetrics();

        String title = "该休息一下啦！";
        int tw = fm.stringWidth(title);
        int tx = cx - tw / 2;
        int ty = footY + titleSize + scale * 3;

        // 标题：多层投影 + 纯白字面，保证任何桌面背景上都有清晰对比
        g2.setColor(new Color(0, 0, 0, 90));
        g2.drawString(title, tx + 5, ty + 5);
        g2.setColor(new Color(0, 0, 0, 180));
        g2.drawString(title, tx + 3, ty + 3);
        g2.setColor(Color.WHITE);
        g2.drawString(title, tx, ty);

        long remainMs = Math.max(0L, deadline - System.currentTimeMillis());
        long remain = (remainMs + 999L) / 1000L;
        String sub = "剩余 " + remain + " 秒  ·  点击任意位置关闭";
        int subSize = Math.max(14, scale * 2);
        g2.setFont(new Font("Microsoft YaHei", Font.PLAIN, subSize));
        FontMetrics fm2 = g2.getFontMetrics();
        int sw = fm2.stringWidth(sub);
        int sx = cx - sw / 2;
        int sy = ty + subSize + scale * 2;
        g2.setColor(new Color(0, 0, 0, 150));
        g2.drawString(sub, sx + 2, sy + 2);
        g2.setColor(new Color(205, 226, 255, 238));
        g2.drawString(sub, sx, sy);

        drawCountdownBar(g2, cx, sy, scale, remainMs);
    }

    /** 像素风倒计时进度条：剩余时间不足 5 秒时变为暖黄色提醒。 */
    private void drawCountdownBar(Graphics2D g2, int cx, int subBaseline, int scale, long remainMs) {
        double progress = Math.max(0.0, Math.min(1.0, (double) remainMs / (double) durationMillis));
        int segW = Math.max(6, scale);
        int segH = Math.max(3, Math.round(scale / 3.2f));
        int gap = Math.max(2, scale / 4);
        int totalW = COUNTDOWN_SEGMENTS * segW + (COUNTDOWN_SEGMENTS - 1) * gap;
        int bx = cx - totalW / 2;
        int by = subBaseline + Math.round(scale * 1.9f);
        int filled = (int) Math.ceil(progress * COUNTDOWN_SEGMENTS);
        boolean urgent = remainMs > 0 && remainMs <= 5000L;
        Color onColor = urgent ? new Color(255, 196, 92, 240) : new Color(122, 224, 255, 240);
        Color offColor = new Color(185, 215, 255, 38);
        Color shadowColor = new Color(0, 0, 0, 120);

        for (int i = 0; i < COUNTDOWN_SEGMENTS; i++) {
            int x = bx + i * (segW + gap);
            g2.setColor(shadowColor);
            g2.fillRect(x + 2, by + 2, segW, segH);
            g2.setColor(i < filled ? onColor : offColor);
            g2.fillRect(x, by, segW, segH);
        }
    }

    private static int clampAlpha(float value) {
        return Math.max(0, Math.min(255, Math.round(value)));
    }
}
