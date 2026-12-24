package com.company.admin.framework.storage;

import com.company.admin.framework.config.AdminProperties;
import io.minio.MinioClient;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * MinIO 客户端配置。仅当 admin.file.storage-type=minio 时生效。
 */
@Configuration
@ConditionalOnProperty(name = "admin.file.storage-type", havingValue = "minio")
public class MinioConfig {

    @Bean
    public MinioClient minioClient(AdminProperties properties) {
        AdminProperties.FileStorage.Minio minio = properties.getFile().getMinio();
        return MinioClient.builder()
                .endpoint(minio.getEndpoint())
                .credentials(minio.getAccessKey(), minio.getSecretKey())
                .region(minio.getRegion())
                .build();
    }
}