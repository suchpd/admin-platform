package com.company.admin.framework.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 系统自定义配置，前缀 admin。
 */
@Data
@ConfigurationProperties(prefix = "admin")
public class AdminProperties {

    private Jwt jwt = new Jwt();
    private Security security = new Security();
    private Wechat wechat = new Wechat();
    private FileStorage file = new FileStorage();

    @Data
    public static class Jwt {
        /** 签名密钥，必须 32 字节以上，生产环境从环境变量注入 */
        private String secret = "please-change-this-secret-in-production-32bytes";
        /** 访问令牌有效期（秒），默认 2 小时 */
        private long accessTokenExpire = 7200;
        /** 刷新令牌有效期（秒），默认 7 天 */
        private long refreshTokenExpire = 604800;
    }

    @Data
    public static class Security {
        /** 连续登录失败锁定次数 */
        private int loginFailLockCount = 5;
        /** 锁定时长（分钟） */
        private int loginFailLockMinutes = 10;
        /** 是否单会话：开启后同账号只保留最新登录 */
        private boolean singleSession = false;
    }

    @Data
    public static class Wechat {
        /** 公众号能力开关。未认证阶段保持 false，消息走站内信 */
        private boolean enabled = false;
    }

    @Data
    public static class FileStorage {
        /** local / minio */
        private String storageType = "local";
        private String localPath = "./uploads";
        private Minio minio = new Minio();

        @Data
        public static class Minio {
            private String endpoint = "http://127.0.0.1:9000";
            private String accessKey = "minioadmin";
            private String secretKey = "minioadmin";
            private String bucket = "admin-platform";
            private String region = "us-east-1";
            private int presignExpireSeconds = 300;
        }
    }
}
