package com.company.admin;

import com.company.admin.framework.config.AdminProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

/**
 * 应用入口。
 *
 * <p>启动前请确认 MySQL 与 Redis 已就绪，Flyway 会自动执行
 * {@code db/migration} 下的建表脚本。</p>
 */
@SpringBootApplication
@EnableConfigurationProperties(AdminProperties.class)
public class AdminApplication {

    public static void main(String[] args) {
        SpringApplication.run(AdminApplication.class, args);
    }
}
