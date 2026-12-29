package com.restguard.render;

import java.awt.Color;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/**
 * 像素粒子系统：青蓝色系小方块与十字星点从角色周围不断上浮、消散。
 */
public final class ParticleSystem {

    private static final class P {
        double x, y, vx, vy, life, maxLife, size;
        boolean sparkle;
        Color color;
    }

    private final List<P> particles = new ArrayList<>();
    private final Random rnd = new Random();

    /** 从 (cx, baseY) 附近向上喷射 count 个粒子 */
    public void spawn(double cx, double baseY, int count, int spawnRadius) {
        for (int i = 0; i < count; i++) {
            P p = new P();
            p.x = cx + (rnd.nextDouble() - 0.5) * spawnRadius * 2;
            p.y = baseY - rnd.nextDouble() * spawnRadius * 0.3;
            p.vx = (rnd.nextDouble() - 0.5) * 52;
            p.vy = -42 - rnd.nextDouble() * 96;
            p.maxLife = 1.4 + rnd.nextDouble() * 1.6;
            p.life = p.maxLife;
            p.size = 3.0 + rnd.nextDouble() * 5.5;
            p.sparkle = rnd.nextDouble() < 0.22;
            if (p.sparkle || rnd.nextDouble() < 0.14) {
                p.color = new Color(226, 245, 255);
            } else {
                // 青蓝系色相 186 ~ 238
                int hue = 186 + rnd.nextInt(53);
                p.color = Color.getHSBColor(hue / 360f, 0.45f + rnd.nextFloat() * 0.30f, 1f);
            }
            particles.add(p);
        }
    }

    public void update(double dt) {
        Iterator<P> it = particles.iterator();
        while (it.hasNext()) {
            P p = it.next();
            p.life -= dt;
            if (p.life <= 0) {
                it.remove();
                continue;
            }
            p.x += p.vx * dt;
            p.y += p.vy * dt;
            p.vy -= 14 * dt; // 轻微上浮加速
            p.vx *= 0.994;
        }
    }

    public void draw(Graphics2D g) {
        for (P p : particles) {
            float t = (float) (p.life / p.maxLife);
            int alpha = (int) (255 * Math.min(1f, t * 1.6f));
            g.setColor(new Color(p.color.getRed(), p.color.getGreen(), p.color.getBlue(), alpha));
            int s = (int) Math.max(1, p.size * t);
            int x = (int) Math.round(p.x);
            int y = (int) Math.round(p.y);
            if (p.sparkle && s >= 3) {
                // 十字星点
                int q = Math.max(1, s / 3);
                g.fillRect(x - q / 2, y - s / 2, q, s);
                g.fillRect(x - s / 2, y - q / 2, s, q);
            } else {
                g.fillRect(x - s / 2, y - s / 2, s, s);
            }
        }
    }

    public void clear() {
        particles.clear();
    }
}
