package com.taskflowpro;

import com.taskflowpro.billing.application.port.out.SubscriptionRepository;
import com.taskflowpro.billing.domain.entity.Subscription;
import com.taskflowpro.billing.domain.enums.PlanTier;
import com.taskflowpro.billing.domain.enums.SubscriptionStatus;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

import java.util.UUID;

// Padrão singleton: containers iniciados uma vez para toda a JVM.
// Sem @Testcontainers/@Container para evitar que o JUnit 5 extension
// pare os containers entre classes de teste concorrentes.
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@ActiveProfiles("test")
public abstract class AbstractIntegrationTest {

    @SuppressWarnings("resource")
    static final PostgreSQLContainer<?> POSTGRES =
        new PostgreSQLContainer<>(DockerImageName.parse("postgres:16-alpine"))
            .withDatabaseName("taskflow_test")
            .withUsername("taskflow_test")
            .withPassword("test_password");

    @SuppressWarnings("resource")
    static final GenericContainer<?> REDIS =
        new GenericContainer<>(DockerImageName.parse("redis:7-alpine"))
            .withExposedPorts(6379);

    static {
        POSTGRES.start();
        REDIS.start();
    }

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("spring.data.redis.host", REDIS::getHost);
        registry.add("spring.data.redis.port",
            () -> REDIS.getMappedPort(6379).toString());
    }

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    @Autowired
    private SubscriptionRepository subscriptionRepository;

    // Organizações novas nascem no plano FREE (sem registro em subscriptions
    // — o plano é resolvido por padrão quando não há assinatura). Testes que
    // exercitam recursos pagos (export CSV/PDF, webhooks etc.) precisam
    // subir o plano da org explicitamente antes de chamar o endpoint.
    protected void upgradeOrganizationPlan(UUID organizationId, PlanTier plan) {
        Subscription subscription = subscriptionRepository.findByOrganizationId(organizationId)
            .map(existing -> existing.withPlan(plan, SubscriptionStatus.ACTIVE))
            .orElseGet(() -> Subscription.builder()
                .organizationId(organizationId)
                .plan(plan)
                .status(SubscriptionStatus.ACTIVE)
                .build());
        subscriptionRepository.save(subscription);
    }

    // TransactionTemplate garante COMMIT mesmo com hikari.auto-commit=false
    @BeforeEach
    protected void truncarTabelas() {
        new TransactionTemplate(transactionManager).execute(status -> {
            jdbcTemplate.execute(
                "TRUNCATE TABLE drip_email_log, nfse_emissions, api_keys, sso_configs, " +
                "webhook_deliveries, webhooks, exports, attachments, " +
                "task_comments, task_assignees, tasks, labels, " +
                "project_members, projects, invitations, " +
                "organization_members, activity_logs, subscriptions, organizations, " +
                "notifications, audit_logs, refresh_tokens, password_reset_tokens, " +
                "email_verification_tokens, users RESTART IDENTITY CASCADE"
            );
            return null;
        });
    }

    @AfterEach
    void limparRedis() {
        try {
            var keys = redisTemplate.keys("taskflow:*");
            if (keys != null && !keys.isEmpty()) {
                redisTemplate.delete(keys);
            }
        } catch (Exception e) {
            throw new RuntimeException("Falha ao limpar Redis após teste", e);
        }
    }
}
