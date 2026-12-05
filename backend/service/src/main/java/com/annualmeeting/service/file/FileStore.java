package com.annualmeeting.service.file;

import com.annualmeeting.service.common.BizException;
import com.annualmeeting.service.config.AppProps;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.security.SecureRandom;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;

/**
 * 本地文件仓：文件名是 24 位 base32 随机 publicId，公开性由随机性保证。
 * 目录固定为 uploads/{photo|poster|asset|template}；template 仅用于兼容旧数据读取。
 */
@Service
public class FileStore {

    private static final char[] ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567".toCharArray();
    private static final List<String> DIRS = List.of("photo", "poster", "asset", "template");

    private final Path root;
    private final List<Path> readRoots;
    private final SecureRandom random = new SecureRandom();

    public FileStore(AppProps props) {
        this.root = Paths.get(props.storageRoot()).toAbsolutePath().normalize();
        this.readRoots = readRoots(root);
        for (String dir : DIRS) {
            try {
                Files.createDirectories(root.resolve(dir));
            } catch (IOException ex) {
                throw new IllegalStateException("无法创建存储目录: " + root.resolve(dir), ex);
            }
        }
    }

    /**
     * 本地开发时后端可能从仓库根、backend 或 backend/service 启动，历史图片会落在不同目录。
     * 读取时依次查找这些位置，避免仅因工作目录变化导致已入库图片 404；写入始终使用配置目录。
     */
    private static List<Path> readRoots(Path configured) {
        LinkedHashSet<Path> candidates = new LinkedHashSet<>();
        candidates.add(configured);
        Path cwd = Paths.get("").toAbsolutePath().normalize();
        candidates.add(cwd.resolve("data/uploads"));
        candidates.add(cwd.resolve("backend/data/uploads"));
        candidates.add(cwd.resolve("backend/service/data/uploads"));
        candidates.add(cwd.resolve("service/data/uploads"));
        Path parent = cwd.getParent();
        if (parent != null) {
            candidates.add(parent.resolve("data/uploads"));
            Path grandParent = parent.getParent();
            if (grandParent != null) {
                candidates.add(grandParent.resolve("data/uploads"));
            }
        }
        return List.copyOf(candidates);
    }

    public String save(String dir, byte[] bytes, String ext) {
        String publicId = randomId();
        String safeExt = ext == null || ext.isBlank() ? "bin" : ext.replace(".", "").toLowerCase();
        Path target = root.resolve(dir).resolve(publicId + "." + safeExt);
        try {
            Files.write(target, bytes, StandardOpenOption.CREATE_NEW);
        } catch (IOException ex) {
            throw new IllegalStateException("写入文件失败", ex);
        }
        return publicId;
    }

    /**
     * 按 publicId 查找文件，三个目录都找，返回字节与 content-type。
     */
    public StoredFile load(String publicId) {
        if (publicId == null || publicId.isBlank()) {
            throw BizException.notFound("图片不存在");
        }
        for (Path base : readRoots) {
            for (String dir : DIRS) {
                Path dirPath = base.resolve(dir);
                if (!Files.isDirectory(dirPath)) {
                    continue;
                }
                try (var stream = Files.list(dirPath)) {
                    Optional<Path> hit = stream
                            .filter(path -> path.getFileName().toString().startsWith(publicId + "."))
                            .findFirst();
                    if (hit.isPresent()) {
                        byte[] bytes = Files.readAllBytes(hit.get());
                        String name = hit.get().getFileName().toString();
                        return new StoredFile(bytes, contentType(name));
                    }
                } catch (IOException ex) {
                    throw new IllegalStateException("读取文件失败", ex);
                }
            }
        }
        throw BizException.notFound("图片不存在");
    }

    public Optional<byte[]> tryRead(String publicId) {
        try {
            return Optional.of(load(publicId).bytes());
        } catch (RuntimeException ex) {
            return Optional.empty();
        }
    }

    public void delete(String publicId) {
        if (publicId == null || publicId.isBlank()) {
            return;
        }
        for (Path base : readRoots) {
            for (String dir : DIRS) {
                Path dirPath = base.resolve(dir);
                if (!Files.isDirectory(dirPath)) {
                    continue;
                }
                try (var stream = Files.list(dirPath)) {
                    stream.filter(path -> path.getFileName().toString().startsWith(publicId + "."))
                            .forEach(path -> {
                                try {
                                    Files.deleteIfExists(path);
                                } catch (IOException ignored) {
                                    // 单文件删除失败不影响主流程
                                }
                            });
                } catch (IOException ignored) {
                    // 目录不存在视为已删除
                }
            }
        }
    }

    private String randomId() {
        char[] buffer = new char[24];
        for (int i = 0; i < buffer.length; i++) {
            buffer[i] = ALPHABET[random.nextInt(ALPHABET.length)];
        }
        return new String(buffer);
    }

    public static String contentType(String filename) {
        String lower = filename.toLowerCase();
        if (lower.endsWith(".png")) {
            return "image/png";
        }
        if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) {
            return "image/jpeg";
        }
        if (lower.endsWith(".webp")) {
            return "image/webp";
        }
        if (lower.endsWith(".gif")) {
            return "image/gif";
        }
        return "application/octet-stream";
    }

    public static String extensionOf(String filename, String fallback) {
        if (filename == null) {
            return fallback;
        }
        int dot = filename.lastIndexOf('.');
        if (dot < 0 || dot == filename.length() - 1) {
            return fallback;
        }
        return filename.substring(dot + 1).toLowerCase();
    }

    public record StoredFile(byte[] bytes, String contentType) {
    }
}
