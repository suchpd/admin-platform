package com.company.admin.framework.storage;

import com.company.admin.common.enums.ResultCode;
import com.company.admin.common.exception.BizException;
import com.company.admin.framework.config.AdminProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.stream.Stream;

/**
 * 本地磁盘存储实现，文件落在 admin.file.local-path 下。
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "admin.file.storage-type", havingValue = "local", matchIfMissing = true)
public class LocalFileStorage implements FileStorage {

    private final AdminProperties properties;

    @Override
    public String type() {
        return "local";
    }

    @Override
    public void store(String key, InputStream in, long size, String contentType) {
        Path target = resolve(key);
        try {
            Files.createDirectories(target.getParent());
            Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            log.error("本地文件写入失败: key={}", key, e);
            throw new BizException(ResultCode.FAIL, "文件存储失败");
        }
    }

    @Override
    public InputStream load(String key) {
        Path target = resolve(key);
        if (!Files.exists(target)) {
            throw new BizException(ResultCode.DATA_NOT_EXIST, "文件不存在或已被清理");
        }
        try {
            return Files.newInputStream(target);
        } catch (IOException e) {
            log.error("本地文件读取失败: key={}", key, e);
            throw new BizException(ResultCode.FAIL, "文件读取失败");
        }
    }

    @Override
    public FileObject stat(String key) {
        Path target = resolve(key);
        if (!Files.exists(target)) {
            return FileObject.missing(key);
        }
        try {
            String contentType = Files.probeContentType(target);
            return new FileObject(key, Files.size(target), contentType, true);
        } catch (IOException e) {
            log.warn("本地文件元信息读取失败: key={}", key, e);
            return FileObject.missing(key);
        }
    }

    @Override
    public boolean exists(String key) {
        return Files.exists(resolve(key));
    }

    @Override
    public void delete(String key) {
        try {
            Files.deleteIfExists(resolve(key));
        } catch (IOException e) {
            log.warn("本地文件删除失败: key={}", key, e);
        }
    }

    @Override
    public void copy(String sourceKey, String targetKey) {
        Path source = resolve(sourceKey);
        Path target = resolve(targetKey);
        if (!Files.exists(source)) {
            throw new BizException(ResultCode.DATA_NOT_EXIST, "文件不存在或已被清理");
        }
        try {
            Files.createDirectories(target.getParent());
            Files.copy(source, target, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            log.error("本地文件复制失败: {} -> {}", sourceKey, targetKey, e);
            throw new BizException(ResultCode.FAIL, "文件复制失败");
        }
    }

    @Override
    public List<String> listKeys(String prefix) {
        Path root = root();
        Path scope = resolve(prefix == null ? "" : prefix);
        if (!Files.exists(scope)) {
            return List.of();
        }
        try (Stream<Path> stream = Files.walk(scope)) {
            return stream.filter(Files::isRegularFile)
                    .map(p -> root.relativize(p).toString().replace('\\', '/'))
                    .toList();
        } catch (IOException e) {
            log.warn("本地文件列举失败: prefix={}", prefix, e);
            return List.of();
        }
    }

    private Path root() {
        return Paths.get(properties.getFile().getLocalPath()).toAbsolutePath().normalize();
    }

    private Path resolve(String key) {
        if (!StringUtils.hasText(key)) {
            throw new BizException(ResultCode.PARAM_ERROR, "文件路径不能为空");
        }
        String clean = key.replace('\\', '/');
        if (clean.startsWith("/") || clean.contains("..")) {
            throw new BizException(ResultCode.PARAM_ERROR, "非法的文件路径");
        }
        Path root = root();
        Path target = root.resolve(clean).normalize();
        if (!target.startsWith(root)) {
            throw new BizException(ResultCode.PARAM_ERROR, "非法的文件路径");
        }
        return target;
    }
}