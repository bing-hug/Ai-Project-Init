package com.annualmeeting.service.file;

import com.annualmeeting.service.common.BizException;
import com.annualmeeting.service.config.AppProps;
import java.io.IOException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.security.SecureRandom;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * 本地文件仓：文件名是 24 位 base32 随机 publicId，公开性由随机性保证。
 * 目录固定为 uploads/{photo|poster|asset|template}；template 仅用于兼容旧数据读取。
 */
@Service
public class FileStore {

    private static final Logger log = LoggerFactory.getLogger(FileStore.class);
    private static final char[] ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567".toCharArray();
    private static final List<String> DIRS = List.of("photo", "poster", "asset", "template");

    private final Path root;
    private final List<Path> readRoots;
    private final SecureRandom random = new SecureRandom();

    public FileStore(AppProps props) {
        this.root = resolveRoot(props.storageRoot());
        this.readRoots = readRoots(root);
        for (String dir : DIRS) {
            try {
                Files.createDirectories(root.resolve(dir));
            } catch (IOException ex) {
                throw new IllegalStateException("无法创建存储目录: " + root.resolve(dir), ex);
            }
        }
        migrateLegacyFiles();
        log.info("文件存储根目录: {}", root);
    }

    /**
     * 相对存储根固定解析到 service 模块，不再随进程工作目录或启动方式变化。
     * 本地统一为 backend/service/data/uploads；容器里没有仓库标记时回退到
     * 工作目录（/app/data/uploads），继续匹配生产上传卷。
     */
    public static Path resolveRoot(String configured) {
        Path path = Paths.get(configured);
        if (path.isAbsolute()) {
            return path.normalize();
        }
        Path repository = projectRoot();
        if (repository != null) {
            Path serviceModule = repository.resolve("backend/service");
            if (Files.isDirectory(serviceModule)) {
                return serviceModule.resolve(path).normalize();
            }
            return repository.resolve(path).normalize();
        }
        return Paths.get("").toAbsolutePath().normalize().resolve(path).normalize();
    }

    private static Path projectRoot() {
        Path fromWorkingDirectory = findProjectMarker(Paths.get("").toAbsolutePath().normalize());
        if (fromWorkingDirectory != null) {
            return fromWorkingDirectory;
        }
        return findProjectMarker(codeLocation());
    }

    private static Path findProjectMarker(Path start) {
        if (start == null) {
            return null;
        }
        Path cursor = Files.isDirectory(start) ? start : start.getParent();
        for (int depth = 0; cursor != null && depth < 8; depth++, cursor = cursor.getParent()) {
            if (Files.exists(cursor.resolve(".git")) || Files.isRegularFile(cursor.resolve("docker-compose.dev.yml"))) {
                return cursor;
            }
        }
        return null;
    }

    private static Path codeLocation() {
        try {
            URL url = FileStore.class.getProtectionDomain().getCodeSource().getLocation();
            return Paths.get(url.toURI()).toAbsolutePath().normalize();
        } catch (Exception ex) {
            return null;
        }
    }

    /**
     * 旧版本按 cwd 写文件，历史上散落在仓库根、backend、backend/service 三处。
     * 启动时把能读到的旧文件复制到统一根，之后只写统一根，不再产生新分叉。
     */
    private void migrateLegacyFiles() {
        int copied = 0;
        for (Path base : readRoots) {
            if (base.equals(root)) {
                continue;
            }
            for (String dir : DIRS) {
                Path sourceDir = base.resolve(dir);
                if (!Files.isDirectory(sourceDir)) {
                    continue;
                }
                try (Stream<Path> stream = Files.list(sourceDir)) {
                    for (Path source : (Iterable<Path>) stream::iterator) {
                        if (!Files.isRegularFile(source)) {
                            continue;
                        }
                        Path target = root.resolve(dir).resolve(source.getFileName());
                        if (Files.exists(target)) {
                            continue;
                        }
                        try {
                            Files.copy(source, target, StandardCopyOption.COPY_ATTRIBUTES);
                            copied++;
                        } catch (IOException ex) {
                            log.warn("迁移旧文件失败: {} -> {}", source, target, ex);
                        }
                    }
                } catch (IOException ex) {
                    log.warn("读取旧存储目录失败: {}", sourceDir, ex);
                }
            }
        }
        if (copied > 0) {
            log.info("已从旧目录迁移 {} 个文件到 {}", copied, root);
        }
    }

    /**
     * 读取时仍兼容旧目录；写入只走 {@link #root}。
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
