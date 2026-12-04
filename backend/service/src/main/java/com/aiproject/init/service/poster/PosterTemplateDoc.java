package com.aiproject.init.service.poster;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * 海报模板：决定风格提示词、底图与照片叠放区域。
 */
@Document("poster_template")
public class PosterTemplateDoc {

    @Id
    public String id;

    public String name;

    public String styleKey;

    public String prompt;

    public String backgroundPath;

    public String thumbPath;

    public Overlay overlay;

    public String textStyle;

    public boolean enabled = true;

    public int sort;

    public static class Overlay {
        public int x;
        public int y;
        public int w;
        public int h;

        public Overlay() {
        }

        public Overlay(int x, int y, int w, int h) {
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
        }
    }
}
