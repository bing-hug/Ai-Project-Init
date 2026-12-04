package com.aiproject.init.service.poster;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import javax.imageio.ImageIO;
import org.springframework.stereotype.Component;

/**
 * 本地假实现：不联网、不烧额度，用像素变换模拟四种风格。
 * 真实供应商接入时替换为 http 实现，接口不变。
 */
@Component
public class MockAiImageClient implements AiImageClient {

    @Override
    public String name() {
        return "mock";
    }

    @Override
    public byte[] stylize(byte[] source, String styleKey, String prompt) {
        try {
            BufferedImage image = ImageIO.read(new ByteArrayInputStream(source));
            if (image == null) {
                throw new IllegalStateException("图片无法解析");
            }
            BufferedImage rgb = new BufferedImage(image.getWidth(), image.getHeight(),
                    BufferedImage.TYPE_INT_RGB);
            rgb.getGraphics().drawImage(image, 0, 0, null);
            String key = styleKey == null ? "" : styleKey.toLowerCase();
            switch (key) {
                case "toon", "cartoon" -> posterize(rgb);
                case "aged", "vintage" -> sepia(rgb);
                case "retro" -> retro(rgb);
                case "tech" -> tech(rgb);
                default -> retro(rgb);
            }
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            ImageIO.write(rgb, "jpg", out);
            return out.toByteArray();
        } catch (Exception ex) {
            throw new AiImageException("生成失败，请重试", ex);
        }
    }

    private void posterize(BufferedImage image) {
        int levels = 6;
        int step = 255 / (levels - 1);
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                int pixel = image.getRGB(x, y);
                int r = quantize((pixel >> 16) & 0xFF, step);
                int g = quantize((pixel >> 8) & 0xFF, step);
                int b = quantize(pixel & 0xFF, step);
                r = clamp((int) (r * 1.08));
                g = clamp((int) (g * 1.02));
                image.setRGB(x, y, (r << 16) | (g << 8) | b);
            }
        }
    }

    private int quantize(int value, int step) {
        return clamp((value / step) * step + step / 2);
    }

    private void sepia(BufferedImage image) {
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                int pixel = image.getRGB(x, y);
                int r = (pixel >> 16) & 0xFF;
                int g = (pixel >> 8) & 0xFF;
                int b = pixel & 0xFF;
                int nr = clamp((int) (0.393 * r + 0.769 * g + 0.189 * b));
                int ng = clamp((int) (0.349 * r + 0.686 * g + 0.168 * b));
                int nb = clamp((int) (0.272 * r + 0.534 * g + 0.131 * b));
                double vignette = vignette(x, y, image.getWidth(), image.getHeight());
                nr = clamp((int) (nr * vignette));
                ng = clamp((int) (ng * vignette));
                nb = clamp((int) (nb * vignette));
                image.setRGB(x, y, (nr << 16) | (ng << 8) | nb);
            }
        }
    }

    private void retro(BufferedImage image) {
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                int pixel = image.getRGB(x, y);
                int r = clamp((int) (((pixel >> 16) & 0xFF) * 1.12 + 12));
                int g = clamp((int) (((pixel >> 8) & 0xFF) * 1.02 + 4));
                int b = clamp((int) ((pixel & 0xFF) * 0.86));
                image.setRGB(x, y, (r << 16) | (g << 8) | b);
            }
        }
    }

    private void tech(BufferedImage image) {
        for (int y = 0; y < image.getHeight(); y++) {
            int lineShade = (y % 6 == 0) ? 18 : 0;
            for (int x = 0; x < image.getWidth(); x++) {
                int pixel = image.getRGB(x, y);
                int r = clamp((int) (((pixel >> 16) & 0xFF) * 0.72));
                int g = clamp((int) (((pixel >> 8) & 0xFF) * 0.92 + 10));
                int b = clamp((int) ((pixel & 0xFF) * 1.18 + 22) - lineShade);
                image.setRGB(x, y, (r << 16) | (g << 8) | b);
            }
        }
    }

    private double vignette(int x, int y, int width, int height) {
        double dx = (x - width / 2.0) / (width / 2.0);
        double dy = (y - height / 2.0) / (height / 2.0);
        double distance = Math.sqrt(dx * dx + dy * dy);
        return distance > 1 ? 0.65 : 1 - 0.35 * distance * distance;
    }

    private int clamp(int value) {
        return Math.max(0, Math.min(255, value));
    }
}
