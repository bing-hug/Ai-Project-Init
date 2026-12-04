package com.aiproject.init.service.poster;

import com.aiproject.init.service.file.FileStore;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.List;
import java.util.Random;
import javax.imageio.ImageIO;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 首次启动灌入 13 个风格模板，并生成对应底图与缩略图。
 * 提示词只描述风格，不假设人物的服装、配饰、景别或姿态，一律以参考图为准。
 */
@Configuration
public class TemplateSeeder {

    private record Seed(String name, String styleKey, String prompt, Color base, Color accent,
            String motif) {
    }

    private static final List<Seed> SEEDS = List.of(
            new Seed("卡通", "toon",
                    "以上传的参考图为唯一人物与构图依据，保留人物的身份、脸型、发型、表情、服装与姿态，不改变取景。"
                            + "将整张图转换为原创当代卡通插画：干净有力的线稿、圆润简化的形体、清楚的轮廓与有节制的细节。"
                            + "配色控制在 6 至 8 种协调颜色，以人物服装或配饰中的主色作为暖色重点；平涂加两级赛璐璐阴影，边缘清晰，光线柔和。"
                            + "人物比例自然，不夸张成大头 Q 版，不套用知名动漫或影视角色风格，不要 3D 塑料质感、照片滤镜、文字、Logo 和水印。",
                    new Color(0xFFF4DC), new Color(0xFF8A3D), "toon"),
            new Seed("像素风", "pixel",
                    "以上传的参考图为唯一人物与构图依据，保留人物身份、脸型、发型轮廓、服装特征与姿态，不改变取景。"
                            + "将画面转换为真正的 16-bit 像素艺术：可见且统一的像素网格，清楚的像素簇、阶梯状斜线和少量有序抖动。"
                            + "调色板限制在 24 至 32 色，通过明暗分组保持五官和轮廓可读。必须是最近邻像素效果，不要抗锯齿、模糊缩放、矢量曲线、渐变、照片纹理或体素 3D。"
                            + "不要改变人物身份，不要生成文字、Logo 和水印。",
                    new Color(0x101A2E), new Color(0x3DDC84), "pixel"),
            new Seed("赛博朋克", "cyber",
                    "以上传的参考图为唯一人物与构图依据，保留人物身份、五官、发型、表情、服装结构与姿态，不改变取景。"
                            + "将背景与光影改成有现实质感的赛博朋克城市夜景：磨损的基础设施、潮湿混凝土、刮花玻璃、雨雾和地面反射。"
                            + "使用受控的青色与洋红霓虹，只加入少量琥珀色对比光，保留暗部细节。画面只有一个主光源和一个明确焦点。"
                            + "不要让霓虹铺满所有表面，不要乱码招牌、科幻盔甲、彩虹光污染、额外人物、Logo 或水印。",
                    new Color(0x070B14), new Color(0x23E0F0), "cyber"),
            new Seed("水墨国风", "ink",
                    "以上传的参考图为唯一人物与构图依据，保留人物身份、脸型、发型、表情、服装特征与姿态，不改变取景。"
                            + "将画面转换为暖色宣纸上的中国写意水墨：使用有书写感的轮廓线、湿画法墨色晕染、干笔飞白和分层墨色浓度，大面积留白参与构图。"
                            + "以黑墨和柔灰为主，只保留少量朱砂红作为点睛色，落在人物服装或配饰上。构图安静、不对称，以雾气和留白分隔层次。"
                            + "不要伪书法、宫殿仙侠装饰、硬数字描边、彩虹水彩、照片滤镜、文字、Logo 或水印。",
                    new Color(0xF3EBDD), new Color(0x9E3B2E), "ink"),
            new Seed("日式和风", "japanese",
                    "以上传的参考图为唯一人物与构图依据，保留人物身份、五官、发型、表情、服装与姿态，不改变取景。"
                            + "转换为克制的当代日式和风插画：参考浮世绘式平面分层，使用细腻的墨线、简化而优雅的形体与轻微和纸纹理。"
                            + "配色采用低饱和靛蓝、茶绿、暖米色和珊瑚红；以不对称平衡和“间”的留白组织画面，阴影很轻。"
                            + "不要动漫式大眼和夸张表情，不要樱花堆砌、伪日文、游戏立绘、3D 渲染、Logo 或水印。",
                    new Color(0xEDE6D6), new Color(0x2E4A6B), "japanese"),
            new Seed("插画笔刷水彩", "watercolor",
                    "以上传的参考图为唯一人物与构图依据，保留人物身份、五官、发型、表情、服装与姿态，不改变取景。"
                            + "转换为冷压棉浆纸上的通透编辑水彩：使用透明叠色、颜料颗粒、自然水痕、干笔细节和局部消失边缘。"
                            + "让纸白直接成为高光，焦点处五官清晰，外围笔触逐渐松散。配色使用秋日金、叶绿色、低饱和蓝和少量珊瑚红。"
                            + "不要不透明喷枪阴影、硬矢量描边、全画面同样清晰、浑浊灰色或塑料数码质感。不要换人，不要文字、Logo 和水印。",
                    new Color(0xF7F3EA), new Color(0x7C9A6D), "watercolor"),
            new Seed("涂鸦风", "doodle",
                    "以上传的参考图为唯一人物与构图依据，保留人物身份、脸型、发型、表情、服装与姿态，不改变取景。"
                            + "转换为米白速写纸上的手绘涂鸦插画：使用粗细变化明显的黑色墨线、不完美的重叠线条，并在人物周围加入少量手绘箭头、星形和与人物相关的小符号。"
                            + "整体以黑白为主，只用芥末黄、钴蓝和番茄红作局部马克笔填色，并保留轻微套色偏移。"
                            + "中心人物必须清楚，不要完美几何、光滑矢量图标、涂鸦文字、混乱遮脸、照片纹理、3D 效果、Logo 或水印。",
                    new Color(0xFBF8F0), new Color(0x1F1F1F), "doodle"),
            new Seed("油画风", "oil",
                    "以上传的参考图为唯一人物与构图依据，保留人物身份、脸型、眼神、发型、表情、服装与姿态，不改变取景。"
                            + "将画面转换为亚麻画布上的传统油画：可见猪鬃笔触、分层底色、断色、局部厚涂和少量刮刀痕迹。"
                            + "使用一致的自然方向光，保留丰富中间调和透明深色阴影；配色以克制的大地色为主，加入少量冷色平衡。"
                            + "五官附近边缘清楚，背景和外围边缘逐渐柔化。不要数码喷枪、全画面照片级锐利、奇幻游戏光效、过度亮油或简单的画布滤镜。不要换人，不要文字、Logo 和水印。",
                    new Color(0xE8DCC8), new Color(0x8A5A3B), "oil"),
            new Seed("黯黑幻想", "darkfantasy",
                    "以上传的参考图为唯一人物与构图依据，保留人物身份、五官、发型、表情、服装与姿态，不改变取景。"
                            + "把场景转换为哥特式黯黑幻想绘画：加入古老风化结构、扭曲但克制的植物剪影、薄雾和轻微超自然张力。"
                            + "使用月光下的蓝黑氛围，以低饱和炭黑、深林绿、冷蓝和氧化石材色为主，只保留一个稀疏的暖色灯光。暗部仍要看得清人物。"
                            + "不要血腥、怪物贴脸、纯黑死角、紫色霓虹、随机神秘文字、额外人物、Logo 或水印。",
                    new Color(0x0A1520), new Color(0x4E7C6A), "darkfantasy"),
            new Seed("扁平插画", "flat",
                    "以上传的参考图为唯一人物与构图依据，保留人物身份、发型轮廓、表情、服装特征与姿态，不改变取景。"
                            + "转换为干净的编辑型扁平插画：使用简单几何形、明确曲线、清楚剪影和有纪律的留白。"
                            + "主色严格控制为暖黄、珊瑚红、深海军蓝、蓝绿色和米白五种实色。不要渐变，阴影只用独立的平面色块表示，仅允许极轻的纸张颗粒。"
                            + "缩略图尺寸下也要一眼看清人物。不要 UI 截图、素材网站式人物、装饰文字、光泽 3D、低对比细线、Logo 或水印。",
                    new Color(0xF6EFE2), new Color(0xE4573D), "flat"),
            new Seed("欧美复古", "retro",
                    "以上传的参考图为唯一人物与构图依据，保留人物身份、脸型、发型、表情、服装与姿态，不改变取景。"
                            + "转换为 20 世纪 50 年代欧美编辑印刷插画：使用粗犷手工墨线、简化的年代形体、粗颗粒网点、可见套印偏移和微微老化的无涂布纸。"
                            + "配色采用低饱和番茄红、汽油蓝绿、芥末黄、炭黑和暖米色，使用海报式明暗分区，不要现代电影光。"
                            + "不要标语、品牌标志、渐变、纯净矢量效果、擦边海报姿势、纯棕褐色滤镜、Logo 或水印。",
                    new Color(0xEFE3CC), new Color(0xC24B3A), "retro"),
            new Seed("3D 粘土插画", "clay",
                    "以上传的参考图为唯一人物与构图依据，把人物完整重塑为可见的手工黏土与树脂微缩人像，保留原图取景与姿态。"
                            + "通过雕塑形体保留人物的脸型、五官、发型、表情、服装结构与整体身份。脸、头发、衣服与背景都必须是实体黏土材质，"
                            + "使用圆润简化的几何形、轻微指纹、手工压痕、哑光表面和小型模型底座。采用暖色棚拍主光、柔和补光和接触阴影。"
                            + "不要真实皮肤、真实发丝、照片滤镜、平面插画、塑料玩具高光、夸张大头、漂浮物、文字、Logo 或水印。",
                    new Color(0xF2E4DA), new Color(0xD98C6A), "clay"),
            new Seed("工业纪实拼贴海报", "collage",
                    "以上传的参考图为唯一人物与构图依据，保留人物身份、脸型、发型、表情、服装特征与姿态，不改变取景。"
                            + "转换为竖版工业纪实拼贴海报：将人物处理为高对比黑白剪影，与工厂、基础设施、城市网格和技术图纸碎片叠加。"
                            + "使用撕纸边缘、复印纹理、斜向干刷色块、粗颗粒丝网印刷、套印偏移、粗糙油墨边缘和旧报纸磨损。"
                            + "配色以旧暖纸色和炭黑为主，只用钴蓝与信号红作重点。保留一块干净的标题区域，但不要在图中生成任何文字。"
                            + "不要假 Logo、光滑广告摄影、精致矢量效果、随机手账拼贴、复古擦边海报、额外人物或水印。",
                    new Color(0xE7DCC8), new Color(0x1F3A5F), "collage")
    );

    @Bean
    public ApplicationRunner seedTemplates(PosterTemplateRepo repo, FileStore fileStore) {
        return args -> {
            if (repo.count() > 0) {
                return;
            }
            int sort = 0;
            for (Seed seed : SEEDS) {
                PosterTemplateDoc doc = new PosterTemplateDoc();
                doc.name = seed.name();
                doc.styleKey = seed.styleKey();
                doc.prompt = seed.prompt();
                doc.overlay = new PosterTemplateDoc.Overlay(90, 230, 900, 980);
                doc.textStyle = "bold-center";
                doc.enabled = true;
                doc.sort = sort++;
                doc.backgroundPath = fileStore.save("template", render(seed, 1080, 1440), "png");
                byte[] thumb = seedThumb(seed);
                doc.thumbPath = fileStore.save("template",
                        thumb != null ? thumb : render(seed, 270, 360), "jpg");
                repo.save(doc);
            }
        };
    }

    /** 风格样片随包发布，打卡机选风格时能直接看出效果；缺失时退回程序绘制的底图缩略图。 */
    private byte[] seedThumb(Seed seed) throws Exception {
        try (InputStream in = getClass().getResourceAsStream("/seed/thumbs/" + seed.styleKey() + ".jpg")) {
            return in == null ? null : in.readAllBytes();
        }
    }

    private byte[] render(Seed seed, int width, int height) throws Exception {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        double scale = width / 1080.0;

        g.setPaint(new GradientPaint(0, 0, seed.base(), width, height,
                blend(seed.base(), seed.accent(), 0.22)));
        g.fillRect(0, 0, width, height);

        paintMotif(g, seed, width, height, scale);

        int bandTop = (int) (1230 * scale);
        g.setColor(new Color(0xF8F6F1));
        g.fillRect(0, bandTop, width, height - bandTop);
        g.setColor(seed.accent());
        g.fillRect(0, bandTop, width, Math.max(2, (int) (5 * scale)));

        int x = (int) (90 * scale);
        int y = (int) (230 * scale);
        int w = (int) (900 * scale);
        int h = (int) (980 * scale);
        int pad = Math.max(2, (int) (10 * scale));
        g.setColor(new Color(255, 255, 255, 240));
        g.fillRoundRect(x - pad, y - pad, w + pad * 2, h + pad * 2,
                (int) (26 * scale), (int) (26 * scale));
        g.setColor(seed.accent());
        g.setStroke(new BasicStroke(Math.max(1.5f, (float) (5 * scale))));
        g.drawRoundRect(x - pad, y - pad, w + pad * 2, h + pad * 2,
                (int) (26 * scale), (int) (26 * scale));

        boolean dark = luminance(seed.base()) < 135;
        g.setColor(dark ? Color.WHITE : new Color(0x1F2A37));
        g.setFont(new Font("Microsoft YaHei", Font.BOLD, Math.max(9, (int) (34 * scale))));
        drawCentered(g, "2026 · 校友年会", width / 2, (int) (130 * scale), width);

        g.setColor(dark ? new Color(255, 255, 255, 185) : new Color(0x6B7280));
        g.setFont(new Font("Microsoft YaHei", Font.PLAIN, Math.max(7, (int) (24 * scale))));
        drawCentered(g, seed.name() + " 主题", width / 2, (int) (180 * scale), width);

        g.dispose();

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(image, width == 270 ? "jpg" : "png", out);
        return out.toByteArray();
    }

    private void paintMotif(Graphics2D g, Seed seed, int width, int height, double scale) {
        Color accent = seed.accent();
        switch (seed.motif()) {
            case "toon" -> {
                g.setColor(alpha(accent, 42));
                g.fillOval((int) (-70 * scale), (int) (-50 * scale), (int) (330 * scale), (int) (330 * scale));
                g.fillOval((int) (830 * scale), (int) (40 * scale), (int) (300 * scale), (int) (300 * scale));
                g.setColor(alpha(Color.WHITE, 150));
                star(g, (int) (120 * scale), (int) (130 * scale), (int) (34 * scale));
                star(g, (int) (980 * scale), (int) (160 * scale), (int) (26 * scale));
            }
            case "pixel" -> {
                int cell = Math.max(6, (int) (26 * scale));
                for (int row = 0; row < 8; row++) {
                    for (int col = 0; col < 42; col++) {
                        if ((row * 31 + col * 17) % 11 < 4) {
                            g.setColor(alpha((row + col) % 3 == 0 ? accent : Color.WHITE, 55));
                            g.fillRect(col * cell, row * cell, cell - 1, cell - 1);
                        }
                    }
                }
                g.setColor(alpha(accent, 90));
                g.fillRect(0, (int) (208 * scale), width, Math.max(2, (int) (6 * scale)));
            }
            case "cyber" -> {
                g.setStroke(new BasicStroke(Math.max(1f, (float) (1.4 * scale))));
                for (int i = 0; i < 7; i++) {
                    int y = (int) ((30 + i * 26) * scale);
                    g.setColor(alpha(i % 2 == 0 ? accent : new Color(0xE0409A), 70));
                    g.drawLine(0, y, width, y);
                }
                g.setColor(alpha(accent, 120));
                g.fillRect((int) (-40 * scale), (int) (70 * scale), (int) (260 * scale), Math.max(2, (int) (5 * scale)));
                g.setColor(alpha(new Color(0xE0409A), 110));
                g.fillRect(width - (int) (230 * scale), (int) (150 * scale), (int) (230 * scale), Math.max(2, (int) (4 * scale)));
                g.setStroke(new BasicStroke(Math.max(3f, (float) (10 * scale))));
                g.setColor(alpha(accent, 30));
                g.drawLine(0, (int) (220 * scale), width, (int) (220 * scale));
            }
            case "ink" -> {
                Random random = new Random(7);
                for (int i = 0; i < 6; i++) {
                    int size = (int) ((180 + random.nextInt(220)) * scale);
                    int px = (int) ((random.nextInt(1100) - 150) * scale);
                    int py = (int) ((random.nextInt(240) - 90) * scale);
                    g.setColor(new Color(28, 28, 28, 12 + random.nextInt(12)));
                    g.fillOval(px, py, size, size);
                }
                g.setStroke(new BasicStroke(Math.max(2f, (float) (5 * scale))));
                g.setColor(new Color(30, 30, 30, 55));
                g.drawLine((int) (60 * scale), (int) (196 * scale), (int) (420 * scale), (int) (186 * scale));
                g.drawLine((int) (700 * scale), (int) (205 * scale), (int) (1010 * scale), (int) (198 * scale));
            }
            case "japanese" -> {
                g.setStroke(new BasicStroke(Math.max(1f, (float) (1.4 * scale))));
                g.setColor(alpha(accent, 55));
                for (int r = 40; r <= 320; r += 40) {
                    g.drawArc((int) ((-r) * scale), (int) ((120 - r) * scale), (int) (2 * r * scale),
                            (int) (2 * r * scale), 0, 180);
                    g.drawArc(width - (int) (r * scale), (int) ((120 - r) * scale), (int) (2 * r * scale),
                            (int) (2 * r * scale), 0, 180);
                }
            }
            case "watercolor" -> {
                Color[] palette = { accent, new Color(0x6E8FA8), new Color(0xD98C7A), new Color(0xD9B45B) };
                Random random = new Random(13);
                for (int i = 0; i < 9; i++) {
                    Color color = palette[i % palette.length];
                    int size = (int) ((160 + random.nextInt(240)) * scale);
                    int px = (int) ((random.nextInt(1150) - 140) * scale);
                    int py = (int) ((random.nextInt(250) - 80) * scale);
                    g.setColor(alpha(color, 20));
                    g.fillOval(px, py, size, size);
                }
            }
            case "doodle" -> {
                g.setStroke(new BasicStroke(Math.max(1.5f, (float) (3.4 * scale))));
                g.setColor(new Color(26, 26, 26, 190));
                arrow(g, (int) (60 * scale), (int) (200 * scale), (int) (180 * scale), (int) (120 * scale));
                arrow(g, (int) (930 * scale), (int) (110 * scale), (int) (1020 * scale), (int) (200 * scale));
                star(g, (int) (860 * scale), (int) (40 * scale), (int) (26 * scale));
                star(g, (int) (150 * scale), (int) (70 * scale), (int) (20 * scale));
            }
            case "oil" -> {
                Random random = new Random(23);
                g.setStroke(new BasicStroke(Math.max(6f, (float) (26 * scale)), BasicStroke.CAP_ROUND,
                        BasicStroke.JOIN_ROUND));
                for (int i = 0; i < 9; i++) {
                    int y = (int) ((20 + random.nextInt(210)) * scale);
                    int x1 = (int) ((random.nextInt(300) - 80) * scale);
                    int x2 = (int) ((random.nextInt(600) + 180) * scale);
                    g.setColor(alpha(i % 2 == 0 ? accent : new Color(0xD9B45B), 45));
                    g.drawLine(x1, y, x2, y + (int) ((random.nextInt(40) - 20) * scale));
                }
            }
            case "darkfantasy" -> {
                g.setColor(new Color(214, 226, 232, 70));
                g.fillOval((int) (860 * scale), (int) (40 * scale), (int) (170 * scale), (int) (170 * scale));
                g.setStroke(new BasicStroke(Math.max(3f, (float) (7 * scale))));
                g.setColor(new Color(6, 12, 18, 150));
                g.drawArc((int) (-80 * scale), (int) (-140 * scale), (int) (420 * scale), (int) (520 * scale), 0, 180);
                g.drawArc(width - (int) (340 * scale), (int) (-140 * scale), (int) (420 * scale), (int) (520 * scale), 0, 180);
                g.drawLine((int) (130 * scale), (int) (115 * scale), (int) (130 * scale), (int) (230 * scale));
                g.drawLine(width - (int) (130 * scale), (int) (115 * scale), width - (int) (130 * scale), (int) (230 * scale));
            }
            case "flat" -> {
                g.setColor(alpha(accent, 170));
                g.fillRect((int) (-40 * scale), (int) (40 * scale), (int) (300 * scale), (int) (150 * scale));
                g.setColor(alpha(new Color(0x1F3A5F), 170));
                g.fillOval((int) (880 * scale), (int) (20 * scale), (int) (220 * scale), (int) (220 * scale));
                g.setColor(alpha(new Color(0xE8B34B), 170));
                Polygon triangle = new Polygon(
                        new int[] { width - (int) (300 * scale), width - (int) (80 * scale), width - (int) (190 * scale) },
                        new int[] { (int) (220 * scale), (int) (220 * scale), (int) (80 * scale) }, 3);
                g.fillPolygon(triangle);
            }
            case "retro" -> {
                int step = Math.max(5, (int) (12 * scale));
                for (int y = 16; y < 230; y += step) {
                    for (int x = 0; x < width; x += step) {
                        if ((x / step + y / step) % 3 == 0) {
                            g.setColor(alpha(accent, 55));
                            g.fillOval(x, y, Math.max(2, (int) (4 * scale)), Math.max(2, (int) (4 * scale)));
                        }
                    }
                }
            }
            case "clay" -> {
                int[][] circles = { { -40, -30, 260 }, { 860, 20, 240 }, { 940, 120, 140 } };
                for (int[] c : circles) {
                    g.setColor(alpha(accent, 55));
                    g.fillOval((int) (c[0] * scale), (int) (c[1] * scale), (int) (c[2] * scale), (int) (c[2] * scale));
                    g.setColor(alpha(Color.WHITE, 90));
                    g.fillOval((int) ((c[0] + c[2] * 0.18) * scale), (int) ((c[1] + c[2] * 0.16) * scale),
                            (int) (c[2] * 0.55 * scale), (int) (c[2] * 0.55 * scale));
                }
            }
            case "collage" -> {
                g.setStroke(new BasicStroke(Math.max(1f, (float) (1.2 * scale))));
                g.setColor(new Color(40, 40, 40, 35));
                int grid = Math.max(10, (int) (60 * scale));
                for (int x = 0; x < width; x += grid) {
                    g.drawLine(x, 0, x, (int) (230 * scale));
                }
                for (int y = 0; y < 230; y += grid) {
                    g.drawLine(0, y, width, y);
                }
                g.setColor(alpha(new Color(0xF1E7D6), 220));
                g.fillRect((int) (30 * scale), (int) (70 * scale), (int) (250 * scale), (int) (130 * scale));
                g.setColor(alpha(new Color(0x1F3A5F), 190));
                g.fillRect((int) (860 * scale), (int) (40 * scale), (int) (180 * scale), (int) (150 * scale));
                g.setColor(alpha(new Color(0xD8412F), 190));
                g.fillRect((int) (900 * scale), (int) (150 * scale), (int) (150 * scale), (int) (70 * scale));
            }
            default -> {
            }
        }
    }

    private void star(Graphics2D g, int cx, int cy, int radius) {
        int inner = Math.max(2, radius / 2);
        int[] xs = new int[8];
        int[] ys = new int[8];
        for (int i = 0; i < 8; i++) {
            double angle = Math.PI / 4 * i - Math.PI / 2;
            int r = i % 2 == 0 ? radius : inner;
            xs[i] = cx + (int) Math.round(Math.cos(angle) * r);
            ys[i] = cy + (int) Math.round(Math.sin(angle) * r);
        }
        g.fillPolygon(new Polygon(xs, ys, 8));
    }

    private void arrow(Graphics2D g, int x1, int y1, int x2, int y2) {
        g.drawLine(x1, y1, x2, y2);
        double angle = Math.atan2(y2 - y1, x2 - x1);
        int head = 16;
        g.drawLine(x2, y2, (int) (x2 - head * Math.cos(angle - 0.5)),
                (int) (y2 - head * Math.sin(angle - 0.5)));
        g.drawLine(x2, y2, (int) (x2 - head * Math.cos(angle + 0.5)),
                (int) (y2 - head * Math.sin(angle + 0.5)));
    }

    private void drawCentered(Graphics2D g, String text, int centerX, int baselineY, int width) {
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
