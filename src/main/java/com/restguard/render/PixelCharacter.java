package com.restguard.render;

import java.awt.Color;
import java.awt.Graphics2D;

/**
 * 像素小人渲染：16×24 像素图 + 多层暗色挤出 + 呼吸浮动。
 * 关闭抗锯齿后使用 fillRect 逐像素绘制，保持像素边缘锐利。
 */
public final class PixelCharacter {

    public static final int W = 16;
    public static final int H = 24;

    /** 字符 → 调色板索引；'0' 或 '.' 表示透明 */
    private static final String[] SPRITE = {
            "................",
            ".....111111.....",
            "....11111111....",
            "...1111111111...",
            "...1111111111...",
            "...1122222211...",
            "...1222222221...",
            "...1222222221...",
            "...1221221221...",
            "...1222222221...",
            "...1222222221...",
            "....12222221....",
            "......2222......",
            "....33333333....",
            "...3333333333...",
            "..233333333332..",
            "..233333333332..",
            "..233333333332..",
            "..233333333332..",
            "...3333333333...",
            "...4444444444...",
            "...4444..4444...",
            "...4444..4444...",
            "...5555..5555..."
    };

    private static final int[] COLORS = {
            0x00000000, // 0 透明
            0xFF3A2A20, // 1 头发 / 眼睛
            0xFFFFD9B0, // 2 皮肤
            0xFF4F8EF7, // 3 衣服
            0xFF2F3A56, // 4 裤子
            0xFF1A1A22  // 5 鞋子
    };

    private PixelCharacter() {
    }

    /**
     * @param cx     水平中心
     * @param footY  脚底 Y 坐标
     * @param scale  每个像素放大的倍数
     * @param phase  动画相位（随时间递增）
     */
    public static void draw(Graphics2D g, int cx, int footY, int scale, double phase) {
        int originX = cx - (W * scale) / 2;
        // 呼吸浮动
        int bob = (int) Math.round(Math.sin(phase) * scale * 0.35);
        int originY = footY - H * scale + bob;
        // 挤出厚度随相位轻微变化，模拟视角旋转（按像素块大小缩放，立体感更明显）
        int depth = (int) Math.max(2, Math.round(scale * (0.52 + 0.16 * Math.sin(phase * 0.8))));

        // 第一遍：从远到近绘制多层暗色挤出块，形成有厚度的 3D 立体侧面
        for (int d = depth; d >= 1; d--) {
            float factor = 0.26f + 0.26f * (1f - (float) d / depth);
            for (int r = 0; r < H; r++) {
                String row = SPRITE[r];
                for (int c = 0; c < W; c++) {
                    int idx = row.charAt(c) - '0';
                    if (idx <= 0 || idx >= COLORS.length) {
                        continue;
                    }
                    g.setColor(darken(COLORS[idx], factor));
                    g.fillRect(originX + c * scale + d,
                            originY + r * scale + d,
                            scale, scale);
                }
            }
        }

        // 第二遍：绘制正面
        for (int r = 0; r < H; r++) {
            String row = SPRITE[r];
            for (int c = 0; c < W; c++) {
                int idx = row.charAt(c) - '0';
                if (idx <= 0 || idx >= COLORS.length) {
                    continue;
                }
                g.setColor(new Color(COLORS[idx], true));
                g.fillRect(originX + c * scale,
                        originY + r * scale,
                        scale, scale);
            }
        }
    }

    private static Color darken(int argb, float factor) {
        int a = (argb >>> 24) & 0xFF;
        int r = (int) (((argb >> 16) & 0xFF) * factor);
        int gg = (int) (((argb >> 8) & 0xFF) * factor);
        int b = (int) ((argb & 0xFF) * factor);
        return new Color(r, gg, b, a);
    }
}
