package com.annualmeeting.service.file;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.junit.jupiter.api.Test;

class FileStoreTest {

    @Test
    void absoluteStorageRootIsKept() {
        Path configured = Paths.get(System.getProperty("java.io.tmpdir"), "annual-meeting-storage-test")
                .toAbsolutePath()
                .normalize();

        assertEquals(configured, FileStore.resolveRoot(configured.toString()));
    }

    @Test
    void relativeStorageRootIsResolvedFromRepositoryNotWorkingDirectory() {
        Path root = FileStore.resolveRoot("./data/uploads");

        assertTrue(root.endsWith(Paths.get("backend", "service", "data", "uploads")),
                "相对路径应固定解析到 backend/service/data/uploads");
        assertTrue(Files.isRegularFile(root.getParent().getParent().resolve("pom.xml")),
                "存储根应位于 service 模块内");
    }
}
