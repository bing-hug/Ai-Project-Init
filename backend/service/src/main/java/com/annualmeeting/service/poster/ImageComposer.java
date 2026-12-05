package com.annualmeeting.service.poster;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Paint;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.MemoryCacheImageOutputStream;
import org.springframework.stereotype.Component;

/**
 * 本地拼图：把风格化结果叠进模板底图，或把全场上百张原图铺成网格底图。
 * 只做裁剪、缩放、文字与色块，不做抠图。
 */
@Component
public class ImageComposer {

    public static final int POSTER_WIDTH = 1080;
    public static final int POSTER_HEIGHT = 1440;

    private static final int HEART_WIDTH = 1600;
    private static final int HEART_MARGIN_X = 120;
    private static final int HEART_TOP = 160;
    private static final int HEART_AREA_H = 1500;
    private static final int HEART_TILE_GAP = 10;

    /**
     * 成品只保留 AI 画面本身：不铺模板背景、不画外框、不写底部文案。
     * 按 AI 图片原始宽高比等比缩放，竖图保持 1440 高，横图保持 1920 宽，不再 cover 裁切。
     */
    public byte[] composePoster(byte[] styled) {
        try {
            BufferedImage photo = ImageIO.read(new ByteArrayInputStream(styled));
            if (photo == null) {
                throw new IllegalStateException("成品图无法解析");
            }
            int[] dimensions = posterDimensions(photo.getWidth(), photo.getHeight());
            BufferedImage canvas = new BufferedImage(dimensions[0], dimensions[1], BufferedImage.TYPE_INT_RGB);
            Graphics2D g = canvas.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g.drawImage(photo, 0, 0, dimensions[0], dimensions[1], null);
            g.dispose();
            return jpeg(canvas, 0.92f);
        } catch (Exception ex) {
            throw new AiImageException("成品合成失败，请重试", ex);
        }
    }

    static int[] posterDimensions(int width, int height) {
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("图片尺寸无效");
        }
        double ratio = width / (double) height;
        if (ratio > 1.05) {
            return new int[] {1920, Math.max(1, (int) Math.round(1920 / ratio))};
        }
        if (ratio < 0.95) {
            return new int[] {Math.max(1, (int) Math.round(1440 * ratio)), 1440};
        }
        return new int[] {1440, 1440};
    }

    public byte[] composeGrid(java.util.List<byte[]> photos, int columns) {
        try {
            return composeGridInternal(photos, columns);
        } catch (Exception ex) {
            throw new AiImageException("大合照底图合成失败，请重试", ex);
        }
    }

    private byte[] composeGridInternal(java.util.List<byte[]> photos, int columns) throws Exception {
        int count = photos.size();
        int cols = Math.max(1, columns);
        int rows = (int) Math.ceil(count / (double) cols);
        int cellW = 320;
        int cellH = 400;
        int gap = 16;
        int width = Math.min(4096, cols * cellW + gap * (cols + 1));
        int height = Math.min(4096, rows * cellH + gap * (rows + 1));
        BufferedImage canvas = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = canvas.createGraphics();
        g.setColor(new Color(0x0F172A));
        g.fillRect(0, 0, width, height);
        int index = 0;
        for (BufferedImage photo : photos.stream().map(this::read).toList()) {
            if (photo == null) {
                index++;
                continue;
            }
            int col = index % cols;
            int row = index / cols;
            int x = gap + col * (cellW + gap);
            int y = gap + row * (cellH + gap);
            g.drawImage(cover(photo, cellW, cellH), x, y, null);
            index++;
        }
        g.dispose();
        return jpeg(canvas, 0.85f);
    }

    /**
     * 把本场全部个人成品海报铺成一个心形照片墙。
     * 海报原样使用：新海报无框无字，旧海报保留原有框和文案；整张合照不再叠标题。
     * 不再二次调用 AI：个人海报本身已经完成风格化，重绘会把每个人的脸再改一次。
     */
    public byte[] composeHeart(List<byte[]> posters) {
        if (posters == null || posters.isEmpty()) {
            throw new AiImageException("没有可用的海报");
        }
        try {
            HeartLayout layout = heartLayout(posters.size());
            int bottom = layout.cells().stream()
                    .mapToInt(cell -> cell.y() + cell.h())
                    .max()
                    .orElse(HEART_TOP + HEART_AREA_H);
            int height = bottom + 80;

            BufferedImage canvas = new BufferedImage(HEART_WIDTH, height, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = canvas.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);

            g.setPaint(new GradientPaint(0, 0, new Color(0x0B1B30), 0, height, new Color(0x040A13)));
            g.fillRect(0, 0, HEART_WIDTH, height);
            drawGlow(g, HEART_WIDTH / 2, (int) (height * 0.42), 760, new Color(58, 180, 236, 54));
            drawGlow(g, HEART_WIDTH / 2, (int) (height * 0.35), 520, new Color(228, 179, 99, 24));

            for (int i = 0; i < layout.cells().size(); i++) {
                drawHeartTile(g, posters.get(i), layout.cells().get(i));
            }

            g.dispose();
            return jpeg(canvas, 0.9f);
        } catch (Exception ex) {
            throw new AiImageException("大合照合成失败，请重试", ex);
        }
    }

    private void drawHeartTile(Graphics2D g, byte[] bytes, HeartCell cell) {
        int x = cell.x();
        int y = cell.y();
        int w = cell.w();
        int h = cell.h();

        BufferedImage image = read(bytes);
        if (image == null) {
            return;
        }
        // 横版多人海报也完整入格，剩余空间使用心形底色，不再裁掉两侧人物。
        g.setColor(new Color(0x0B1B30));
        g.fillRect(x, y, w, h);
        double scale = Math.min(w / (double) image.getWidth(), h / (double) image.getHeight());
        int drawW = Math.max(1, (int) Math.round(image.getWidth() * scale));
        int drawH = Math.max(1, (int) Math.round(image.getHeight() * scale));
        g.drawImage(image, x + (w - drawW) / 2, y + (h - drawH) / 2, drawW, drawH, null);
    }

    private void drawGlow(Graphics2D g, int centerX, int centerY, int radius, Color color) {
        Color transparent = new Color(color.getRed(), color.getGreen(), color.getBlue(), 0);
        Paint old = g.getPaint();
        g.setPaint(new RadialGradientPaint(
                new Point2D.Float(centerX, centerY),
                radius,
                new float[] { 0f, 1f },
                new Color[] { color, transparent }));
        g.fillOval(centerX - radius, centerY - radius, radius * 2, radius * 2);
        g.setPaint(old);
    }

    private HeartLayout heartLayout(int count) {
        int rows;
        int[] counts;
        if (count < 8) {
            rows = count <= 4 ? 1 : 2;
            counts = new int[rows];
            for (int i = 0; i < rows; i++) {
                counts[i] = count / rows + (i < count % rows ? 1 : 0);
            }
        } else {
            rows = Math.max(5, Math.min(12, (int) Math.round(Math.sqrt(count) + 0.5)));
            counts = allocate(count, heartWeights(rows));
            // 心形上缘：顶行拆成左右两瓣，数量取偶数；比第二行多一张，保证两瓣最宽。
            if ((counts[0] & 1) == 1 && count > rows) {
                int widest = -1;
                for (int i = 2; i < rows; i++) {
                    if (counts[i] > 1 && (widest < 0 || counts[i] > counts[widest])) {
                        widest = i;
                    }
                }
                if (widest >= 0) {
                    counts[0]++;
                    counts[widest]--;
                }
            }
        }

        int maxCount = Arrays.stream(counts).max().orElse(1);
        int widthLimit = (HEART_WIDTH - HEART_MARGIN_X * 2 - HEART_TILE_GAP * (maxCount - 1)) / maxCount;
        int heightLimit = (HEART_AREA_H - HEART_TILE_GAP * (rows - 1)) / rows;
        // 格子沿用 3:4 以保持心形稳定；横版图片在格内等比完整显示，不裁切两侧人物。
        double tileRatio = (double) POSTER_HEIGHT / POSTER_WIDTH;
        int tileW = Math.min(260, Math.min(widthLimit, (int) (heightLimit / tileRatio)));
        tileW = Math.max(18, tileW);
        int tileH = (int) Math.round(tileW * tileRatio);

        int stackH = rows * tileH + (rows - 1) * HEART_TILE_GAP;
        int startY = HEART_TOP + Math.max(0, (HEART_AREA_H - stackH) / 2);
        List<HeartCell> cells = new ArrayList<>(count);
        boolean splitTop = rows > 1 && counts[0] > 1;

        for (int row = 0; row < rows; row++) {
            int y = startY + row * (tileH + HEART_TILE_GAP);
            if (row == 0 && splitTop) {
                int leftCount = counts[0] / 2;
                int rightCount = counts[0] - leftCount;
                int leftWidth = leftCount * tileW + Math.max(0, leftCount - 1) * HEART_TILE_GAP;
                int rightWidth = rightCount * tileW + Math.max(0, rightCount - 1) * HEART_TILE_GAP;
                int notch = Math.max((int) (tileW * 0.3), HEART_TILE_GAP * 2);
                int rowWidth = leftWidth + notch + rightWidth;
                int leftX = (HEART_WIDTH - rowWidth) / 2;
                int rightX = leftX + leftWidth + notch;
                for (int i = 0; i < leftCount; i++) {
                    cells.add(new HeartCell(leftX + i * (tileW + HEART_TILE_GAP), y, tileW, tileH));
                }
                for (int i = 0; i < rightCount; i++) {
                    cells.add(new HeartCell(rightX + i * (tileW + HEART_TILE_GAP), y, tileW, tileH));
                }
            } else {
                int rowWidth = counts[row] * tileW + Math.max(0, counts[row] - 1) * HEART_TILE_GAP;
                int startX = (HEART_WIDTH - rowWidth) / 2;
                for (int i = 0; i < counts[row]; i++) {
                    cells.add(new HeartCell(startX + i * (tileW + HEART_TILE_GAP), y, tileW, tileH));
                }
            }
        }
        return new HeartLayout(tileW, tileH, cells);
    }

    private double[] heartWeights(int rows) {
        return switch (rows) {
            case 5 -> new double[] { 1.0, 1.0, 0.85, 0.45, 0.15 };
            case 6 -> new double[] { 1.0, 1.0, 1.0, 0.85, 0.5, 0.18 };
            case 7 -> new double[] { 1.0, 1.0, 1.0, 0.95, 0.75, 0.45, 0.18 };
            case 8 -> new double[] { 1.0, 1.0, 1.0, 0.95, 0.8, 0.55, 0.3, 0.1 };
            case 9 -> new double[] { 1.0, 1.0, 1.0, 1.0, 0.9, 0.75, 0.55, 0.3, 0.1 };
            case 10 -> new double[] { 1.0, 1.0, 1.0, 1.0, 0.9, 0.8, 0.65, 0.45, 0.25, 0.08 };
            case 11 -> new double[] { 1.0, 1.0, 1.0, 1.0, 0.95, 0.85, 0.7, 0.5, 0.3, 0.14, 0.05 };
            default -> new double[] { 1.0, 1.0, 1.0, 1.0, 1.0, 0.9, 0.75, 0.6, 0.45, 0.3, 0.15, 0.05 };
        };
    }

    private int[] allocate(int total, double[] weights) {
        int[] counts = new int[weights.length];
        double sum = Arrays.stream(weights).sum();
        int used = 0;
        for (int i = 0; i < weights.length; i++) {
            counts[i] = Math.max(1, (int) Math.floor(total * weights[i] / sum));
            used += counts[i];
        }
        while (used < total) {
            int pick = 0;
            double best = Double.NEGATIVE_INFINITY;
            for (int i = 0; i < weights.length; i++) {
                double gap = total * weights[i] / sum - counts[i];
                if (gap > best) {
                    best = gap;
                    pick = i;
                }
            }
            counts[pick]++;
            used++;
        }
        while (used > total) {
            int pick = -1;
            for (int i = 0; i < weights.length; i++) {
                if (counts[i] > 1 && (pick < 0 || counts[i] > counts[pick])) {
                    pick = i;
                }
            }
            if (pick < 0) {
                break;
            }
            counts[pick]--;
            used--;
        }
        return counts;
    }

    private record HeartCell(int x, int y, int w, int h) {
    }

    private record HeartLayout(int tileW, int tileH, List<HeartCell> cells) {
    }

    public byte[] decorateGroup(byte[] base, String themeText, String eventName) {
        try {
            BufferedImage image = ImageIO.read(new ByteArrayInputStream(base));
            if (image == null) {
                throw new IllegalStateException("合照底图无法解析");
            }
            int width = image.getWidth();
            int height = image.getHeight();
            int bandHeight = Math.max(120, height / 8);
            BufferedImage canvas = new BufferedImage(width, height + bandHeight, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = canvas.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.drawImage(image, 0, bandHeight, null);
            g.setColor(new Color(0x0F172A));
            g.fillRect(0, 0, width, bandHeight);
            g.setColor(new Color(0x3AB4EC));
            g.fillRect(0, bandHeight - 8, width, 8);
            drawCentered(g, themeText == null || themeText.isBlank() ? "2026 校友年会" : themeText,
                    bandHeight / 2 - 10, 54, Color.WHITE, Font.BOLD);
            drawCentered(g, eventName == null ? "" : eventName, bandHeight / 2 + 44, 26,
                    new Color(0x9CA3AF), Font.PLAIN);
            g.dispose();
            return jpeg(canvas, 0.85f);
        } catch (Exception ex) {
            throw new AiImageException("大合照合成失败，请重试", ex);
        }
    }

    private BufferedImage read(byte[] bytes) {
        try {
            return ImageIO.read(new ByteArrayInputStream(bytes));
        } catch (Exception ex) {
            return null;
        }
    }

    /**
     * 等比裁切填充到目标尺寸，不拉伸变形。
     */
    public BufferedImage cover(BufferedImage source, int width, int height) {
        double scale = Math.max(width / (double) source.getWidth(), height / (double) source.getHeight());
        int drawW = (int) Math.ceil(source.getWidth() * scale);
        int drawH = (int) Math.ceil(source.getHeight() * scale);
        int offsetX = (drawW - width) / 2;
        int offsetY = (drawH - height) / 2;
        BufferedImage target = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = target.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(source, -offsetX, -offsetY, drawW, drawH, null);
        g.dispose();
        return target;
    }

    private void drawCentered(Graphics2D g, String text, int baselineY, int size, Color color, int style) {
        drawCentered(g, text, POSTER_WIDTH / 2, baselineY, size, color, style);
    }

    private void drawCentered(Graphics2D g, String text, int centerX, int baselineY, int size,
            Color color, int style) {
        if (text == null || text.isBlank()) {
            return;
        }
        Font font = new Font("Microsoft YaHei", style, size);
        g.setFont(font);
        g.setColor(color);
        int width = g.getFontMetrics().stringWidth(text);
        g.drawString(text, centerX - width / 2, baselineY);
    }

    private byte[] jpeg(BufferedImage image, float quality) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageWriter writer = ImageIO.getImageWritersByFormatName("jpg").next();
        ImageWriteParam param = writer.getDefaultWriteParam();
        param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
        param.setCompressionQuality(quality);
        try (MemoryCacheImageOutputStream stream = new MemoryCacheImageOutputStream(out)) {
            writer.setOutput(stream);
            writer.write(null, new IIOImage(image, null, null), param);
        }
        writer.dispose();
        return out.toByteArray();
    }
}

