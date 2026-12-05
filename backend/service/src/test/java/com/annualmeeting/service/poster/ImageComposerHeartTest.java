package com.annualmeeting.service.poster;

import org.junit.jupiter.api.Test;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.lang.reflect.Method;
import java.util.List;
import javax.imageio.ImageIO;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ImageComposerHeartTest {

    @Test
    void heartLayoutKeepsEveryPoster() throws Exception {
        ImageComposer composer = new ImageComposer();
        Method heartLayout = ImageComposer.class.getDeclaredMethod("heartLayout", int.class);
        heartLayout.setAccessible(true);
        Method cells = Class.forName("com.annualmeeting.service.poster.ImageComposer$HeartLayout")
                .getDeclaredMethod("cells");
        cells.setAccessible(true);

        for (int count = 8; count <= 200; count++) {
            Object layout = heartLayout.invoke(composer, count);
            List<?> placed = (List<?>) cells.invoke(layout);
            assertEquals(count, placed.size(), "count=" + count);
            for (Object cell : placed) {
                Method w = cell.getClass().getDeclaredMethod("w");
                Method h = cell.getClass().getDeclaredMethod("h");
                w.setAccessible(true);
                h.setAccessible(true);
                assertTrue((int) w.invoke(cell) > 0, "width count=" + count);
                assertTrue((int) h.invoke(cell) > 0, "height count=" + count);
            }
        }
    }

    @Test
    void posterKeepsOriginalOrientationWithoutCoverCrop() throws Exception {
        ImageComposer composer = new ImageComposer();

        BufferedImage landscape = ImageIO.read(new ByteArrayInputStream(
                composer.composePoster(jpeg(1600, 900))));
        BufferedImage portrait = ImageIO.read(new ByteArrayInputStream(
                composer.composePoster(jpeg(900, 1200))));
        BufferedImage square = ImageIO.read(new ByteArrayInputStream(
                composer.composePoster(jpeg(1000, 1000))));

        assertEquals(1920, landscape.getWidth());
        assertEquals(1080, landscape.getHeight());
        assertEquals(1080, portrait.getWidth());
        assertEquals(1440, portrait.getHeight());
        assertEquals(1440, square.getWidth());
        assertEquals(1440, square.getHeight());
    }

    private static byte[] jpeg(int width, int height) throws Exception {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        ImageIO.write(image, "jpg", output);
        return output.toByteArray();
    }
}
