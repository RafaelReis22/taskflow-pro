package com.taskflowpro.shared.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Data
@ConfigurationProperties(prefix = "app")
public class AppProperties {

    private String frontendUrl = "http://localhost:3000";
    private Jwt jwt = new Jwt();
    private Security security = new Security();
    private Opa opa = new Opa();
    private Redis redis = new Redis();
    private Storage storage = new Storage();
    private Export export = new Export();
    private RabbitMQ rabbitmq = new RabbitMQ();

    @Data
    public static class Jwt {
        private String privateKeyPath;
        private String publicKeyPath;
        private int accessTokenExpiryMinutes = 15;
        private int refreshTokenExpiryDays = 7;
        private String issuer = "taskflow-pro";
        private String audience = "taskflow-pro-api";
    }

    @Data
    public static class Security {
        private int bcryptStrength = 12;
        private String allowedOrigins = "http://localhost:3000";
        private RateLimit rateLimit = new RateLimit();
        private AccountLockout accountLockout = new AccountLockout();
        private Cookie cookie = new Cookie();

        @Data
        public static class RateLimit {
            private Bucket login = new Bucket(5, 5, 15);
            private Bucket api = new Bucket(100, 100, 1);

            @Data
            public static class Bucket {
                private long capacity;
                private long refillTokens;
                private long refillPeriodMinutes;

                public Bucket(long capacity, long refillTokens, long refillPeriodMinutes) {
                    this.capacity = capacity;
                    this.refillTokens = refillTokens;
                    this.refillPeriodMinutes = refillPeriodMinutes;
                }
            }
        }

        @Data
        public static class AccountLockout {
            private int maxFailedAttempts = 5;
            private int lockoutDurationMinutes = 30;
        }

        @Data
        public static class Cookie {
            private String domain = "localhost";
            private boolean secure = false;
            private String sameSite = "Lax";
        }
    }

    @Data
    public static class Opa {
        private String baseUrl = "http://localhost:8181";
        private String policyPath = "/v1/data/taskflow";
        private int timeoutMs = 2000;
        private int cacheTtlSeconds = 30;
    }

    @Data
    public static class Redis {
        private String keyPrefix = "taskflow:";
        private int refreshTokenTtlDays = 7;
        private int otpTtlMinutes = 10;
        private String rateLimitKeyPrefix = "rl:";
    }

    @Data
    public static class Storage {
        private String type = "local";
        private String location = "/tmp/taskflow-attachments";
        private long maxFileSizeBytes = 52428800L;
        private java.util.List<String> allowedMimeTypes = java.util.List.of(
            "image/jpeg", "image/png", "image/webp", "image/gif",
            "application/pdf"
        );
        private S3 s3 = new S3();

        @Data
        public static class S3 {
            private String bucket;
            private String region = "auto";
            private String endpoint;
            private String accessKey;
            private String secretKey;
        }
    }

    @Data
    public static class Export {
        private int maxConcurrentExportsPerOrg = 5;
        private int exportFileTtlHours = 1;
    }

    @Data
    public static class RabbitMQ {
        private Exchanges exchanges = new Exchanges();
        private Queues queues = new Queues();

        @Data
        public static class Exchanges {
            private String notifications = "taskflow.notifications";
            private String emails = "taskflow.emails";
            private String webhooks = "taskflow.webhooks";
            private String audit = "taskflow.audit";
            private String deadLetter = "taskflow.dlx";
        }

        @Data
        public static class Queues {
            private String email = "emails.queue";
            private String emailDlq = "emails.dlq";
            private String notificationPush = "notifications.push.queue";
            private String notificationInapp = "notifications.inapp.queue";
            private String webhook = "webhooks.queue";
            private String webhookDlq = "webhooks.dlq";
            private String audit = "audit.queue";
        }
    }
}
