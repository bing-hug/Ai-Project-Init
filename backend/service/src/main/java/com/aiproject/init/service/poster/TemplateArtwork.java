package com.aiproject.init.service.poster;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import javax.imageio.ImageIO;
import org.springframework.stereotype.Component;

/**
 * 运行时新增模板的默认底图：按风格标识生成一套稳定的配色与几何装饰，
 * 保证前端新建模板后打卡机立刻有缩略图和可叠加照片的底图。
 */
@Component
public class TemplateArtwork {

    private static final Color[][] PALETTES = {
            { new Color(0xFFF4DC), new Color(0xFF8A3D) },
            { new Color(0x101A2E), new Color(0x3DDC84) },
            { new Color(0x070B14), new Color(0x23E0F0) },
            { new Color(0xF3EBDD), new Color(0x9E3B2E) },
            { new Color(0xEDE6D6), new Color(0x2E4A6B) },
            { new Color(0xF7F3EA), new Color(0x7C9A6D) },
            { new Color(0xFBF8F0), new Color(0x1F1F1F) },
            { new Color(0xE8DCC8), new Color(0x8A5A3B) },
            { new Color(0x0A1520), new Color(0x4E7C6A) },
            { new Color(0xF6EFE2), new Color(0xE4573D) },
            { new Color(0xEFE3CC), new Color(0xC24B3A) },
            { new Color(0xF2E4DA), new Color(0xD98C6A) },
            { new Color(0xE7DCC8), new Color(0x1F3A5F) }
    };

    public byte[] render(String name, String styleKey, int width, int height) {
        int hash = Math.abs((styleKey == null ? "" : styleKey).hashCode());
        Color[] palette = PALETTES[hash % PALETTES.length];
        Color base = palette[0];
        Color accent = palette[1];
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        double scale = width / 1080.0;

        g.setPaint(new GradientPaint(0, 0, base, width, height,
                blend(base, accent, 0.26)));
        g.fillRect(0, 0, width, height);
        paintDecoration(g, width, height, scale, accent, hash);

        int bandTop = (int) (1230 * scale);
        g.setColor(new Color(0xF8F6F1));
        g.fillRect(0, bandTop, width, height - bandTop);
        g.setColor(accent);
        g.fillRect(0, bandTop, width, Math.max(2, (int) (5 * scale)));

        int x = (int) (90 * scale);
        int y = (int) (230 * scale);
        int w = (int) (900 * scale);
        int h = (int) (980 * scale);
        int pad = Math.max(2, (int) (10 * scale));
        g.setColor(new Color(255, 255, 255, 242));
        g.fillRoundRect(x - pad, y - pad, w + pad * 2, h + pad * 2,
                (int) (26 * scale), (int) (26 * scale));
        g.setColor(accent);
        g.setStroke(new BasicStroke(Math.max(1.5f, (float) (5 * scale))));
        g.drawRoundRect(x - pad, y - pad, w + pad * 2, h + pad * 2,
                (int) (26 * scale), (int) (26 * scale));

        // 自定义模板没有 AI 样片，用抽象人像剪影占位；真实照片会完整覆盖这个区域。
        int cx = x + w / 2;
        int head = (int) (150 * scale);
        g.setColor(alpha(accent, 42));
        g.fillOval(cx - head, y + (int) (185 * scale), head * 2, head * 2);
        g.fillRoundRect(cx - (int) (255 * scale), y + (int) (380 * scale),
                (int) (510 * scale), (int) (520 * scale), (int) (220 * scale), (int) (220 * scale));
        g.setColor(alpha(accent, 160));
        g.setFont(new Font("Microsoft YaHei", Font.PLAIN, Math.max(7, (int) (20 * scale))));
        drawCentered(g, "上传照片 · 自动生成", cx, y + (int) (940 * scale));

        boolean dark = luminance(base) < 135;
        g.setColor(dark ? Color.WHITE : new Color(0x1F2A37));
        g.setFont(new Font("Microsoft YaHei", Font.BOLD, Math.max(9, (int) (34 * scale))));
        drawCentered(g, "2026 · 校友年会", width / 2, (int) (130 * scale));

        g.setColor(dark ? new Color(255, 255, 255, 185) : new Color(0x6B7280));
        g.setFont(new Font("Microsoft YaHei", Font.PLAIN, Math.max(7, (int) (24 * scale))));
        drawCentered(g, (name == null || name.isBlank() ? "自定义" : name) + " 主题",
                width / 2, (int) (180 * scale));

        g.dispose();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try {
            ImageIO.write(image, width <= 270 ? "jpg" : "png", out);
        } catch (IOException ex) {
            throw new IllegalStateException("模板底图生成失败", ex);
        }
        return out.toByteArray();
    }

    private void paintDecoration(Graphics2D g, int width, int height, double scale, Color accent,
            int hash) {
        g.setColor(alpha(accent, 38));
        g.fillOval((int) (-80 * scale), (int) (-60 * scale), (int) (340 * scale), (int) (340 * scale));
        g.fillOval(width - (int) (260 * scale), (int) (30 * scale), (int) (300 * scale),
                (int) (300 * scale));

        g.setStroke(new BasicStroke(Math.max(1f, (float) (2 * scale))));
        g.setColor(alpha(Color.WHITE, 70));
        for (int i = 0; i < 4; i++) {
            int y = (int) ((40 + i * 34 + hash % 17) * scale);
            g.drawLine((int) (40 * scale), y, width - (int) (60 * scale), y);
        }

        g.setColor(alpha(accent, 150));
        int side = (int) (150 * scale);
        int sx = hash % 2 == 0 ? width - side - (int) (80 * scale) : (int) (80 * scale);
        g.fillRoundRect(sx, (int) (72 * scale), side, (int) (12 * scale),
                (int) (6 * scale), (int) (6 * scale));
    }

    private void drawCentered(Graphics2D g, String text, int centerX, int baselineY) {
        int textWidth = g.getFontMetrics().stringWidth(text);
        g.drawString(text, centerX - textWidth / 2, baselineY);
    }

    private Color alpha(Color color, int a) {
        return new Color(color.getRed(), color.getGreen(), color.getBlue(), a);
    }

    private int luminance(Color color) {
        return (int) (color.getRed() * 0.299 + color.getGreen() * 0.587 + color.getBlue() * 0.114);
    }

    private Color blend(Color a, Color b, double ratio) {
        int r = (int) (a.getRed() * (1 - ratio) + b.getRed() * ratio);
        int g = (int) (a.getGreen() * (1 - ratio) + b.getGreen() * ratio);
        int bl = (int) (a.getBlue() * (1 - ratio) + b.getBlue() * ratio);
        return new Color(r, g, bl);
    }
}