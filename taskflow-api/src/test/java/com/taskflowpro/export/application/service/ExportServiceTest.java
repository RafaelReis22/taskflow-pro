package com.taskflowpro.export.application.service;

import com.taskflowpro.attachment.application.port.out.AttachmentStoragePort;
import com.taskflowpro.billing.application.port.out.SubscriptionRepository;
import com.taskflowpro.billing.domain.entity.Subscription;
import com.taskflowpro.billing.domain.enums.PlanTier;
import com.taskflowpro.billing.domain.enums.SubscriptionStatus;
import com.taskflowpro.export.application.dto.response.ExportResponse;
import com.taskflowpro.export.application.port.out.ExportFileGeneratorPort;
import com.taskflowpro.export.application.port.out.ExportRepositoryPort;
import com.taskflowpro.export.domain.entity.Export;
import com.taskflowpro.export.domain.enums.ExportFormat;
import com.taskflowpro.export.domain.enums.ExportStatus;
import com.taskflowpro.organization.application.port.out.OrganizationMemberRepositoryPort;
import com.taskflowpro.project.application.port.out.ProjectRepositoryPort;
import com.taskflowpro.project.domain.entity.Project;
import com.taskflowpro.shared.config.AppProperties;
import com.taskflowpro.shared.exception.BusinessException;
import com.taskflowpro.shared.exception.ResourceNotFoundException;
import com.taskflowpro.task.application.port.out.TaskRepositoryPort;
import com.taskflowpro.task.domain.entity.Task;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("ExportService")
class ExportServiceTest {

    @Mock ExportRepositoryPort exportRepository;
    @Mock OrganizationMemberRepositoryPort orgMemberRepository;
    @Mock ProjectRepositoryPort projectRepository;
    @Mock TaskRepositoryPort taskRepository;
    @Mock SubscriptionRepository subscriptionRepository;
    @Mock AttachmentStoragePort storagePort;
    @Mock ExportFileGeneratorPort csvGenerator;
    @Mock AppProperties appProperties;
    @Mock ApplicationEventPublisher eventPublisher;

    private ExportService service;

    private final UUID orgId = UUID.randomUUID();
    private final UUID projectId = UUID.randomUUID();
    private final UUID userId = UUID.randomUUID();
    private final UUID exportId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        service = new ExportService(
            exportRepository,
            orgMemberRepository,
            projectRepository,
            taskRepository,
            subscriptionRepository,
            storagePort,
            Map.of("csvExportGenerator", csvGenerator),
            appProperties,
            eventPublisher
        );
    }

    private Subscription proSubscription() {
        return Subscription.builder()
            .organizationId(orgId)
            .plan(PlanTier.PRO)
            .status(SubscriptionStatus.ACTIVE)
            .build();
    }

    private AppProperties.Export exportConfig() {
        AppProperties.Export cfg = new AppProperties.Export();
        cfg.setMaxConcurrentExportsPerOrg(5);
        cfg.setExportFileTtlHours(1);
        return cfg;
    }

    private Export pendingExport() {
        return Export.builder()
            .id(exportId)
            .organizationId(orgId)
            .projectId(projectId)
            .requestedBy(userId)
            .format(ExportFormat.CSV)
            .status(ExportStatus.PENDING)
            .createdAt(Instant.now())
            .build();
    }

    @Nested
    @DisplayName("requestExport()")
    class RequestExport {

        @Test
        @DisplayName("cria exportação com status PENDING ao solicitar")
        void deveCriarExportacaoPendente() {
            Project project = Project.builder().id(projectId).organizationId(orgId).build();

            when(orgMemberRepository.existsByOrganizationIdAndUserId(orgId, userId)).thenReturn(true);
            when(projectRepository.findById(projectId)).thenReturn(Optional.of(project));
            when(subscriptionRepository.findByOrganizationId(orgId))
                .thenReturn(Optional.of(proSubscription()));
            when(exportRepository.countByOrganizationIdAndStatus(orgId, ExportStatus.PROCESSING))
                .thenReturn(0L);
            when(exportRepository.countByOrganizationIdAndStatus(orgId, ExportStatus.PENDING))
                .thenReturn(0L);
            when(appProperties.getExport()).thenReturn(exportConfig());
            when(exportRepository.save(any())).thenAnswer(inv -> {
                Export e = inv.getArgument(0);
                e.setId(exportId);
                e.setCreatedAt(Instant.now());
                return e;
            });

            ExportResponse response = service.requestExport(orgId, projectId, ExportFormat.CSV, userId);

            assertThat(response.status()).isEqualTo(ExportStatus.PENDING);
            assertThat(response.format()).isEqualTo(ExportFormat.CSV);
            verify(exportRepository).save(any());
        }

        @Test
        @DisplayName("permite JSON no plano Free sem consultar a assinatura")
        void devePermitirJsonNoPlanoFree() {
            Project project = Project.builder().id(projectId).organizationId(orgId).build();

            when(orgMemberRepository.existsByOrganizationIdAndUserId(orgId, userId)).thenReturn(true);
            when(projectRepository.findById(projectId)).thenReturn(Optional.of(project));
            when(exportRepository.countByOrganizationIdAndStatus(orgId, ExportStatus.PROCESSING))
                .thenReturn(0L);
            when(exportRepository.countByOrganizationIdAndStatus(orgId, ExportStatus.PENDING))
                .thenReturn(0L);
            when(appProperties.getExport()).thenReturn(exportConfig());
            when(exportRepository.save(any())).thenAnswer(inv -> {
                Export e = inv.getArgument(0);
                e.setId(exportId);
                e.setCreatedAt(Instant.now());
                return e;
            });

            ExportResponse response = service.requestExport(orgId, projectId, ExportFormat.JSON, userId);

            assertThat(response.format()).isEqualTo(ExportFormat.JSON);
        }

        @Test
        @DisplayName("rejeita CSV/PDF no plano Free")
        void deveRejeitarCsvNoPlanoFree() {
            Project project = Project.builder().id(projectId).organizationId(orgId).build();

            when(orgMemberRepository.existsByOrganizationIdAndUserId(orgId, userId)).thenReturn(true);
            when(projectRepository.findById(projectId)).thenReturn(Optional.of(project));
            when(subscriptionRepository.findByOrganizationId(orgId)).thenReturn(Optional.empty());

            assertThatThrownBy(() ->
                service.requestExport(orgId, projectId, ExportFormat.CSV, userId))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Pro");
        }

        @Test
        @DisplayName("rejeita quando limite de exportações simultâneas é atingido")
        void deveRejeitarQuandoLimiteAtingido() {
            Project project = Project.builder().id(projectId).organizationId(orgId).build();

            when(orgMemberRepository.existsByOrganizationIdAndUserId(orgId, userId)).thenReturn(true);
            when(projectRepository.findById(projectId)).thenReturn(Optional.of(project));
            when(subscriptionRepository.findByOrganizationId(orgId))
                .thenReturn(Optional.of(proSubscription()));
            when(exportRepository.countByOrganizationIdAndStatus(orgId, ExportStatus.PROCESSING))
                .thenReturn(3L);
            when(exportRepository.countByOrganizationIdAndStatus(orgId, ExportStatus.PENDING))
                .thenReturn(2L);
            when(appProperties.getExport()).thenReturn(exportConfig());

            assertThatThrownBy(() ->
                service.requestExport(orgId, projectId, ExportFormat.CSV, userId))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Limite");
        }

        @Test
        @DisplayName("rejeita usuário que não é membro da organização")
        void deveRejeitarNaoMembro() {
            when(orgMemberRepository.existsByOrganizationIdAndUserId(orgId, userId)).thenReturn(false);

            assertThatThrownBy(() ->
                service.requestExport(orgId, projectId, ExportFormat.CSV, userId))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Acesso negado");
        }
    }

    @Nested
    @DisplayName("getStatus()")
    class GetStatus {

        @Test
        @DisplayName("retorna status da exportação ao consultar")
        void deveRetornarStatus() {
            Export export = pendingExport();

            when(orgMemberRepository.existsByOrganizationIdAndUserId(orgId, userId)).thenReturn(true);
            when(exportRepository.findByIdAndOrganizationId(exportId, orgId))
                .thenReturn(Optional.of(export));

            ExportResponse response = service.getStatus(orgId, exportId, userId);

            assertThat(response.id()).isEqualTo(exportId);
            assertThat(response.status()).isEqualTo(ExportStatus.PENDING);
        }

        @Test
        @DisplayName("lança exceção quando exportação não é encontrada")
        void deveLancarExcecaoQuandoNaoEncontrada() {
            when(orgMemberRepository.existsByOrganizationIdAndUserId(orgId, userId)).thenReturn(true);
            when(exportRepository.findByIdAndOrganizationId(exportId, orgId))
                .thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.getStatus(orgId, exportId, userId))
                .isInstanceOf(ResourceNotFoundException.class);
        }
    }

    @Nested
    @DisplayName("listMyExports()")
    class ListMyExports {

        @Test
        @DisplayName("retorna lista das exportações do usuário")
        void deveRetornarExportacoes() {
            when(orgMemberRepository.existsByOrganizationIdAndUserId(orgId, userId)).thenReturn(true);
            when(exportRepository.findAllByOrganizationIdAndRequestedBy(orgId, userId))
                .thenReturn(List.of(pendingExport()));

            List<ExportResponse> result = service.listMyExports(orgId, userId);

            assertThat(result).hasSize(1);
        }
    }

    @Nested
    @DisplayName("download()")
    class Download {

        @Test
        @DisplayName("rejeita download quando exportação não está DONE")
        void deveRejeitarDownloadQuandoNaoConcluida() {
            Export export = pendingExport();

            when(orgMemberRepository.existsByOrganizationIdAndUserId(orgId, userId)).thenReturn(true);
            when(exportRepository.findByIdAndOrganizationId(exportId, orgId))
                .thenReturn(Optional.of(export));

            assertThatThrownBy(() -> service.download(orgId, exportId, userId))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("não está disponível");
        }
    }
}
