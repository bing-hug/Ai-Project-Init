package com.annualmeeting.service.kiosk;

import com.annualmeeting.service.file.FileStore;
import java.io.IOException;
import java.io.InputStream;
import java.time.Clock;
import java.util.List;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;

/**
 * 首启预置各 3 套服装与背景；图片来自 classpath seed 目录，后台可停用、删除、替换。
 * 已有记录若图片文件丢失，会用同一张内置图自动修复，避免升级或换工作目录后出现裂图。
 */
@Configuration
public class KioskAssetSeeder {

    private record Seed(String kind, String name, String prompt, String image, int sort) {
    }

    private static final List<Seed> SEEDS = List.of(
            new Seed(KioskAssetDoc.KIND_OUTFIT, "酒红丝绒礼服",
                    "酒红色丝绒长礼服，收腰剪裁，优雅年会造型", "outfit-dress", 10),
            new Seed(KioskAssetDoc.KIND_OUTFIT, "深蓝戗驳领西装",
                    "深海军蓝戗驳领西装，白衬衫，黑色领结，利落正式", "outfit-suit", 20),
            new Seed(KioskAssetDoc.KIND_OUTFIT, "米白针织套装",
                    "米白色高领针织上衣与同色长裤，柔软质感，简洁大方", "outfit-knit", 30),
            new Seed(KioskAssetDoc.KIND_BACKGROUND, "金色宴会厅",
                    "金色宴会厅，水晶吊灯，暖色灯光，景深虚化", "background-ballroom", 10),
            new Seed(KioskAssetDoc.KIND_BACKGROUND, "星空露台",
                    "夜晚星空露台，城市灯海，冷蓝月光，电影感", "background-terrace", 20),
            new Seed(KioskAssetDoc.KIND_BACKGROUND, "复古书房",
                    "复古书房，深色木书架，暖色台灯，安静氛围", "background-study", 30));

    @Bean
    ApplicationRunner seedKioskAssets(KioskAssetRepo repo, FileStore fileStore, Clock clock) {
        return args -> {
            for (Seed seed : SEEDS) {
                List<KioskAssetDoc> existing = repo.findByKindOrderBySortAsc(seed.kind()).stream()
                        .filter(doc -> seed.name().equals(doc.name))
                        .toList();
                if (!existing.isEmpty()) {
                    for (KioskAssetDoc doc : existing) {
                        if (fileStore.tryRead(doc.imagePath).isEmpty()) {
                            doc.imagePath = fileStore.save("asset", load(seed.image()), "jpg");
                            repo.save(doc);
                        }
                    }
                    continue;
                }
                if (repo.countByKind(seed.kind()) == 0) {
                    create(repo, fileStore, clock, seed);
                }
            }
        };
    }

    private void create(KioskAssetRepo repo, FileStore fileStore, Clock clock, Seed seed) {
        KioskAssetDoc doc = new KioskAssetDoc();
        doc.kind = seed.kind();
        doc.name = seed.name();
        doc.prompt = seed.prompt();
        doc.imagePath = fileStore.save("asset", load(seed.image()), "jpg");
        doc.enabled = true;
        doc.sort = seed.sort();
        doc.createdAt = clock.instant();
        repo.save(doc);
    }

    private byte[] load(String name) {
        ClassPathResource resource = new ClassPathResource("seed/" + name + ".jpg");
        try (InputStream in = resource.getInputStream()) {
            return in.readAllBytes();
        } catch (IOException ex) {
            throw new IllegalStateException("读取预置素材失败: " + resource.getPath(), ex);
        }
    }
}
