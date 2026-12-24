package com.company.admin.framework.storage;

import com.company.admin.common.enums.ResultCode;
import com.company.admin.common.exception.BizException;
import com.company.admin.framework.config.AdminProperties;
import io.minio.BucketExistsArgs;
import io.minio.CopyObjectArgs;
import io.minio.CopySource;
import io.minio.GetObjectArgs;
import io.minio.ListObjectsArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import io.minio.Result;
import io.minio.StatObjectArgs;
import io.minio.StatObjectResponse;
import io.minio.errors.ErrorResponseException;
import io.minio.messages.Item;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * MinIO 对象存储实现。bucket 为私有，读写全部由后端代理。
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "admin.file.storage-type", havingValue = "minio")
public class MinioFileStorage implements FileStorage {

    private final MinioClient client;
    private final AdminProperties properties;

    private String bucket() {
        return properties.getFile().getMinio().getBucket();
    }

    @PostConstruct
    void init() {
        try {
            boolean exists = client.bucketExists(BucketExistsArgs.builder().bucket(bucket()).build());
            if (!exists) {
                client.makeBucket(MakeBucketArgs.builder().bucket(bucket()).build());
                log.info("MinIO bucket 不存在，已自动创建: {}", bucket());
            }
        } catch (Exception e) {
            // 不阻塞应用启动，首次文件操作会给出明确业务错误
            log.error("MinIO 初始化失败，请检查 endpoint / 凭证 / 网络: {}", e.getMessage());
        }
    }

    @Override
    public String type() {
        return "minio";
    }

    @Override
    public void store(String key, InputStream in, long size, String contentType) {
        try {
            client.putObject(PutObjectArgs.builder()
                    .bucket(bucket())
                    .object(key)
                    .stream(in, size, -1)
                    .contentType(contentType == null ? "application/octet-stream" : contentType)
                    .build());
        } catch (Exception e) {
            log.error("MinIO 上传失败: key={}", key, e);
            throw new BizException(ResultCode.FAIL, "文件存储失败");
        }
    }

    @Override
    public InputStream load(String key) {
        try {
            return client.getObject(GetObjectArgs.builder().bucket(bucket()).object(key).build());
        } catch (ErrorResponseException e) {
            throw new BizException(ResultCode.DATA_NOT_EXIST, "文件不存在或已被清理");
        } catch (Exception e) {
            log.error("MinIO 读取失败: key={}", key, e);
            throw new BizException(ResultCode.FAIL, "文件读取失败");
        }
    }

    @Override
    public FileObject stat(String key) {
        try {
            StatObjectResponse resp = client.statObject(
                    StatObjectArgs.builder().bucket(bucket()).object(key).build());
            return new FileObject(key, resp.size(), resp.contentType(), true);
        } catch (ErrorResponseException e) {
            return FileObject.missing(key);
        } catch (Exception e) {
            log.warn("MinIO 元信息读取失败: key={}, msg={}", key, e.getMessage());
            return FileObject.missing(key);
        }
    }

    @Override
    public boolean exists(String key) {
        return stat(key).exists();
    }

    @Override
    public void delete(String key) {
        try {
            client.removeObject(RemoveObjectArgs.builder().bucket(bucket()).object(key).build());
        } catch (Exception e) {
            log.warn("MinIO 删除失败: key={}, msg={}", key, e.getMessage());
        }
    }

    @Override
    public void copy(String sourceKey, String targetKey) {
        try {
            client.copyObject(CopyObjectArgs.builder()
                    .bucket(bucket())
                    .object(targetKey)
                    .source(CopySource.builder().bucket(bucket()).object(sourceKey).build())
                    .build());
        } catch (Exception e) {
            log.error("MinIO 复制失败: {} -> {}", sourceKey, targetKey, e);
            throw new BizException(ResultCode.FAIL, "文件复制失败");
        }
    }

    @Override
    public List<String> listKeys(String prefix) {
        List<String> keys = new ArrayList<>();
        try {
            Iterable<Result<Item>> results = client.listObjects(ListObjectsArgs.builder()
                    .bucket(bucket())
                    .prefix(prefix == null ? "" : prefix)
                    .recursive(true)
                    .build());
            for (Result<Item> result : results) {
                keys.add(result.get().objectName());
            }
        } catch (Exception e) {
            log.warn("MinIO 列举失败: prefix={}, msg={}", prefix, e.getMessage());
        }
        return keys;
    }
}