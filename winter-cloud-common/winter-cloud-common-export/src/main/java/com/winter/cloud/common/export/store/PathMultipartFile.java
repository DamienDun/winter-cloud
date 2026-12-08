package com.winter.cloud.common.export.store;

import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * 基于本地 Path 的 MultipartFile，供 Feign / IFileService 上传。
 */
public class PathMultipartFile implements MultipartFile {

    private final Path path;
    private final String name;
    private final String originalFilename;
    private final String contentType;

    public PathMultipartFile(Path path, String originalFilename) {
        this(path, "file", originalFilename, "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
    }

    public PathMultipartFile(Path path, String name, String originalFilename, String contentType) {
        this.path = path;
        this.name = name;
        this.originalFilename = originalFilename;
        this.contentType = contentType;
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public String getOriginalFilename() {
        return originalFilename;
    }

    @Override
    public String getContentType() {
        return contentType;
    }

    @Override
    public boolean isEmpty() {
        try {
            return !Files.exists(path) || Files.size(path) <= 0;
        } catch (IOException e) {
            return true;
        }
    }

    @Override
    public long getSize() {
        try {
            return Files.size(path);
        } catch (IOException e) {
            return 0L;
        }
    }

    @Override
    public byte[] getBytes() throws IOException {
        return Files.readAllBytes(path);
    }

    @Override
    public InputStream getInputStream() throws IOException {
        return Files.newInputStream(path);
    }

    @Override
    public void transferTo(File dest) throws IOException {
        Files.copy(path, dest.toPath());
    }
}
