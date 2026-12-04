package com.aiproject.init.service.poster;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ImageComposerHeartTest {

    @Test
    void heartLayoutKeepsEveryPoster() throws Exception {
        ImageComposer composer = new ImageComposer();
        Method heartLayout = ImageComposer.class.getDeclaredMethod("heartLayout", int.class);
        heartLayout.setAccessible(true);
        Method cells = Class.forName("com.aiproject.init.service.poster.ImageComposer$HeartLayout")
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
}
