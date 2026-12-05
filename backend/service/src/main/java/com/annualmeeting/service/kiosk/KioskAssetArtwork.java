package com.annualmeeting.service.kiosk;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.util.Random;
import javax.imageio.ImageIO;
import org.springframework.stereotype.Component;

/**
 * 预置素材的示意图：只用几何图形与渐变，不写文字，避免被模型当成海报文字参考。
 */
@Component
public class KioskAssetArtwork {

    public byte[] outfit(String motif, Color base, Color accent) {
        int width = 900;
        int height = 1200;
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setPaint(new GradientPaint(0, 0, base.brighter(), 0, height, base.darker()));
        g.fillRect(0, 0, width, height);

        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.18f));
        g.setColor(Color.WHITE);
        g.fill(new Ellipse2D.Double(150, 90, 600, 600));
        g.setComposite(AlphaComposite.SrcOver);

        g.setColor(new Color(0, 0, 0, 70));
        g.fill(new Ellipse2D.Double(210, 1030, 480, 70));

        switch (motif) {
            case "suit" -> drawSuit(g, base, accent);
            case "dress" -> drawDress(g, base, accent);
            default -> drawKnit(g, base, accent);
        }

        g.dispose();
        return jpeg(image);
    }

    public byte[] background(String motif, Color base, Color accent) {
        int width = 1200;
        int height = 1600;
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setPaint(new GradientPaint(0, 0, base, 0, height, base.darker().darker()));
        g.fillRect(0, 0, width, height);
        switch (motif) {
            case "ballroom" -> drawBallroom(g, width, height, accent);
            case "terrace" -> drawTerrace(g, width, height, accent);
            default -> drawStudy(g, width, height, accent);
        }
        g.dispose();
        return jpeg(image);
    }

    private void drawSuit(Graphics2D g, Color base, Color accent) {
        Color jacket = base.darker();
        Path2D body = new Path2D.Double();
        body.moveTo(250, 360);
        body.lineTo(370, 300);
        body.lineTo(530, 300);
        body.lineTo(650, 360);
        body.lineTo(620, 790);
        body.lineTo(580, 1040);
        body.lineTo(320, 1040);
        body.lineTo(280, 790);
        body.closePath();
        g.setColor(jacket);
        g.fill(body);

        Path2D shirt = new Path2D.Double();
        shirt.moveTo(390, 310);
        shirt.lineTo(450, 620);
        shirt.lineTo(510, 310);
        shirt.closePath();
        g.setColor(new Color(245, 243, 238));
        g.fill(shirt);

        Path2D leftLapel = new Path2D.Double();
        leftLapel.moveTo(370, 305);
        leftLapel.lineTo(450, 620);
        leftLapel.lineTo(370, 700);
        leftLapel.lineTo(330, 390);
        leftLapel.closePath();
        g.setColor(jacket.brighter());
        g.fill(leftLapel);

        Path2D rightLapel = new Path2D.Double();
        rightLapel.moveTo(530, 305);
        rightLapel.lineTo(450, 620);
        rightLapel.lineTo(530, 700);
        rightLapel.lineTo(570, 390);
        rightLapel.closePath();
        g.fill(rightLapel);

        Path2D tie = new Path2D.Double();
        tie.moveTo(435, 380);
        tie.lineTo(465, 380);
        tie.lineTo(475, 520);
        tie.lineTo(450, 600);
        tie.lineTo(425, 520);
        tie.closePath();
        g.setColor(accent);
        g.fill(tie);

        g.setColor(accent.brighter());
        g.setStroke(new BasicStroke(5f));
        g.draw(new java.awt.geom.Line2D.Double(450, 620, 450, 1020));
        for (int y = 760; y <= 940; y += 90) {
            g.fill(new Ellipse2D.Double(440, y, 20, 20));
        }
    }

    private void drawDress(Graphics2D g, Color base, Color accent) {
        Path2D bodice = new Path2D.Double();
        bodice.moveTo(330, 340);
        bodice.lineTo(390, 300);
        bodice.lineTo(510, 300);
        bodice.lineTo(570, 340);
        bodice.lineTo(540, 640);
        bodice.lineTo(360, 640);
        bodice.closePath();
        g.setColor(base.brighter());
        g.fill(bodice);

        Path2D skirt = new Path2D.Double();
        skirt.moveTo(360, 630);
        skirt.lineTo(540, 630);
        skirt.lineTo(680, 1040);
        skirt.lineTo(220, 1040);
        skirt.closePath();
        g.setPaint(new GradientPaint(0, 630, base.brighter(), 0, 1040, base.darker()));
        g.fill(skirt);

        g.setColor(accent);
        g.fill(new RoundRectangle2D.Double(355, 610, 190, 34, 18, 18));
        g.setStroke(new BasicStroke(4f));
        g.draw(new java.awt.geom.Line2D.Double(450, 640, 450, 1026));
        g.setColor(new Color(255, 255, 255, 60));
        for (int x = 300; x <= 600; x += 60) {
            g.draw(new java.awt.geom.Line2D.Double(x, 700, x - 40, 1010));
        }
    }

    private void drawKnit(Graphics2D g, Color base, Color accent) {
        g.setColor(base.brighter());
        g.fill(new RoundRectangle2D.Double(300, 340, 300, 700, 90, 90));
        g.setColor(base);
        g.fill(new RoundRectangle2D.Double(220, 380, 120, 520, 60, 60));
        g.fill(new RoundRectangle2D.Double(560, 380, 120, 520, 60, 60));
        g.setColor(accent);
        g.fill(new RoundRectangle2D.Double(360, 300, 180, 70, 30, 30));
        g.setStroke(new BasicStroke(3f));
        g.setColor(new Color(255, 255, 255, 50));
        for (int y = 440; y < 980; y += 36) {
            g.draw(new java.awt.geom.Line2D.Double(330, y, 570, y));
        }
    }

    private void drawBallroom(Graphics2D g, int width, int height, Color accent) {
        for (int x = 80; x < width; x += 170) {
            g.setColor(new Color(255, 255, 255, 18));
            g.fillRect(x, 420, 70, 620);
        }
        g.setPaint(new GradientPaint(0, 1040, new Color(0, 0, 0, 0), 0, height,
                new Color(0, 0, 0, 150)));
        g.fillRect(0, 1040, width, height - 1040);

        int cx = width / 2;
        int cy = 250;
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.22f));
        g.setColor(accent);
        g.fill(new Ellipse2D.Double(cx - 260, cy - 200, 520, 520));
        g.setComposite(AlphaComposite.SrcOver);
        g.setColor(accent);
        g.setStroke(new BasicStroke(6f));
        g.draw(new java.awt.geom.Line2D.Double(cx, 0, cx, cy - 80));
        g.draw(new Ellipse2D.Double(cx - 150, cy - 90, 300, 70));
        for (int i = 0; i < 9; i++) {
            double angle = Math.PI * i / 8;
            int x = cx - (int) (Math.cos(angle) * 130);
            int y = cy - 40 + (int) (Math.sin(angle) * 30);
            g.fill(new Ellipse2D.Double(x - 16, y, 32, 32));
        }
        for (int i = 0; i < 12; i++) {
            int x = 90 + i * 95;
            g.setColor(new Color(255, 214, 150, 55 + (i % 3) * 20));
            g.fill(new Ellipse2D.Double(x, 220 + (i % 4) * 90, 14, 14));
        }
    }

    private void drawTerrace(Graphics2D g, int width, int height, Color accent) {
        Random random = new Random(2026);
        g.setColor(new Color(230, 236, 255, 220));
        g.fill(new Ellipse2D.Double(880, 160, 150, 150));
        for (int i = 0; i < 160; i++) {
            int x = random.nextInt(width);
            int y = random.nextInt(900);
            int size = random.nextInt(3) + 1;
            g.setColor(new Color(255, 255, 255, 60 + random.nextInt(140)));
            g.fill(new Ellipse2D.Double(x, y, size, size));
        }
        int skyline = 1120;
        for (int x = 0; x < width; x += 70) {
            int h = 90 + random.nextInt(180);
            g.setColor(new Color(8, 12, 24));
            g.fillRect(x, skyline - h, 58, h);
            g.setColor(new Color(255, 205, 120, 110));
            for (int wy = skyline - h + 18; wy < skyline - 10; wy += 28) {
                for (int wx = x + 10; wx < x + 50; wx += 18) {
                    if (random.nextBoolean()) {
                        g.fillRect(wx, wy, 6, 9);
                    }
                }
            }
        }
        g.setColor(new Color(12, 16, 26));
        g.fillRect(0, 1220, width, height - 1220);
        g.setColor(accent);
        g.setStroke(new BasicStroke(7f));
        g.draw(new java.awt.geom.Line2D.Double(0, 1280, width, 1280));
        g.draw(new java.awt.geom.Line2D.Double(0, 1350, width, 1350));
        for (int x = 40; x < width; x += 130) {
            g.draw(new java.awt.geom.Line2D.Double(x, 1280, x, 1500));
        }
    }

    private void drawStudy(Graphics2D g, int width, int height, Color accent) {
        g.setColor(new Color(38, 24, 16));
        g.fillRect(80, 240, 640, 980);
        g.setColor(new Color(20, 12, 8));
        for (int y = 360; y < 1180; y += 210) {
            g.fillRect(80, y, 640, 18);
            for (int x = 110; x < 680; x += 34) {
                int h = 120 + ((x * 7) % 60);
                g.setColor(new Color(90 + (x % 80), 30 + (x % 50), 24));
                g.fillRect(x, y - h, 20, h);
            }
        }
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.30f));
        g.setColor(accent);
        g.fill(new Ellipse2D.Double(760, 280, 380, 380));
        g.setComposite(AlphaComposite.SrcOver);
        g.setColor(new Color(232, 196, 140));
        g.fill(new java.awt.Polygon(new int[] {860, 1040, 980}, new int[] {420, 420, 330}, 3));
        g.fillRect(966, 420, 28, 220);
        g.setColor(new Color(22, 14, 10));
        g.fillRect(0, 1260, width, height - 1260);
        g.setColor(new Color(120, 74, 40));
        g.fillRect(0, 1240, width, 30);
    }

    private byte[] jpeg(BufferedImage image) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            ImageIO.write(image, "jpg", out);
            return out.toByteArray();
        } catch (Exception ex) {
            throw new IllegalStateException("生成预置素材失败", ex);
        }
    }
}
