package com.taskflowpro.attachment.application.service;

import com.taskflowpro.attachment.application.dto.response.AttachmentResponse;
import com.taskflowpro.attachment.application.port.out.AttachmentRepositoryPort;
import com.taskflowpro.attachment.application.port.out.AttachmentStoragePort;
import com.taskflowpro.attachment.domain.entity.Attachment;
import com.taskflowpro.attachment.domain.enums.AttachmentEntityType;
import com.taskflowpro.billing.application.port.out.SubscriptionRepository;
import com.taskflowpro.billing.domain.entity.Subscription;
import com.taskflowpro.billing.domain.enums.PlanTier;
import com.taskflowpro.organization.application.port.out.OrganizationMemberRepositoryPort;
import com.taskflowpro.organization.domain.entity.OrganizationMember;
import com.taskflowpro.organization.domain.enums.OrganizationMemberRole;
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
import org.springframework.mock.web.MockMultipartFile;

import java.io.ByteArrayInputStream;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("AttachmentService")
class AttachmentServiceTest {

    @Mock AttachmentRepositoryPort attachmentRepository;
    @Mock AttachmentStoragePort storagePort;
    @Mock OrganizationMemberRepositoryPort orgMemberRepository;
    @Mock TaskRepositoryPort taskRepository;
    @Mock SubscriptionRepository subscriptionRepository;
    @Mock AppProperties appProperties;

    private AttachmentService service;

    private final UUID orgId = UUID.randomUUID();
    private final UUID taskId = UUID.randomUUID();
    private final UUID userId = UUID.randomUUID();
    private final UUID attachmentId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        Subscription businessSub = Subscription.builder()
            .organizationId(orgId)
            .plan(PlanTier.BUSINESS)
            .build();
        lenient().when(subscriptionRepository.findByOrganizationId(any()))
            .thenReturn(java.util.Optional.of(businessSub));
        lenient().when(attachmentRepository.getTotalSizeByOrganization(any())).thenReturn(0L);

        service = new AttachmentService(
            attachmentRepository, storagePort, orgMemberRepository,
            taskRepository, subscriptionRepository, appProperties);
    }

    private AppProperties.Storage storageConfig() {
        AppProperties.Storage storage = new AppProperties.Storage();
        storage.setMaxFileSizeBytes(10 * 1024 * 1024L);
        storage.setAllowedMimeTypes(List.of("image/jpeg", "application/pdf"));
        return storage;
    }

    private OrganizationMember adminMember() {
        return OrganizationMember.builder()
            .id(UUID.randomUUID())
            .role(OrganizationMemberRole.ADMIN)
            .build();
    }

    private Attachment attachment(UUID uploadedBy) {
        return Attachment.builder()
            .id(attachmentId)
            .entityType(AttachmentEntityType.TASK)
            .entityId(taskId)
            .organizationId(orgId)
            .originalName("relatorio.pdf")
            .storageKey(orgId + "/task/" + taskId + "/" + UUID.randomUUID() + ".pdf")
            .mimeType("application/pdf")
            .sizeBytes(512L)
            .uploadedBy(uploadedBy)
            .createdAt(Instant.now())
            .build();
    }

    @Nested
    @DisplayName("upload()")
    class Upload {

        @Test
        @DisplayName("salva anexo e retorna resposta ao fazer upload de arquivo válido")
        void deveUploadarAnexoComSucesso() {
            MockMultipartFile file = new MockMultipartFile(
                "file", "relatorio.pdf", "application/pdf", "conteudo".getBytes());
            Task task = Task.builder().id(taskId).projectId(UUID.randomUUID()).build();

            when(orgMemberRepository.existsByOrganizationIdAndUserId(orgId, userId)).thenReturn(true);
            when(appProperties.getStorage()).thenReturn(storageConfig());
            when(taskRepository.findById(taskId)).thenReturn(Optional.of(task));
            when(storagePort.store(any(), any(), any(long.class), any())).thenAnswer(inv -> inv.getArgument(0));
            when(attachmentRepository.save(any())).thenAnswer(inv -> {
                Attachment a = inv.getArgument(0);
                a.setId(attachmentId);
                a.setCreatedAt(Instant.now());
                return a;
            });

            AttachmentResponse response = service.upload(orgId, AttachmentEntityType.TASK, taskId, file, userId);

            assertThat(response.id()).isEqualTo(attachmentId);
            assertThat(response.originalName()).isEqualTo("relatorio.pdf");
            assertThat(response.mimeType()).isEqualTo("application/pdf");
            verify(storagePort).store(any(), any(), any(long.class), any());
            verify(attachmentRepository).save(any());
        }

        @Test
        @DisplayName("rejeita arquivo quando MIME type não é permitido")
        void deveRejeitarMimeTypeNaoPermitido() {
            MockMultipartFile file = new MockMultipartFile(
                "file", "virus.exe", "application/octet-stream", "bin".getBytes());

            when(orgMemberRepository.existsByOrganizationIdAndUserId(orgId, userId)).thenReturn(true);
            when(appProperties.getStorage()).thenReturn(storageConfig());

            assertThatThrownBy(() ->
                service.upload(orgId, AttachmentEntityType.TASK, taskId, file, userId))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Tipo de arquivo não permitido");

            verify(storagePort, never()).store(any(), any(), any(long.class), any());
        }

        @Test
        @DisplayName("rejeita upload quando usuário não é membro da organização")
        void deveRejeitarUsuarioForaDaOrg() {
            MockMultipartFile file = new MockMultipartFile(
                "file", "doc.pdf", "application/pdf", "x".getBytes());

            when(orgMemberRepository.existsByOrganizationIdAndUserId(orgId, userId)).thenReturn(false);

            assertThatThrownBy(() ->
                service.upload(orgId, AttachmentEntityType.TASK, taskId, file, userId))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Acesso negado");
        }
    }

    @Nested
    @DisplayName("listByEntity()")
    class ListByEntity {

        @Test
        @DisplayName("retorna apenas anexos não deletados")
        void deveRetornarSomenteAnexosAtivos() {
            Attachment ativo = attachment(userId);
            Attachment deletado = attachment(userId);
            deletado.softDelete(userId);

            when(orgMemberRepository.existsByOrganizationIdAndUserId(orgId, userId)).thenReturn(true);
            when(attachmentRepository.findAllByEntity(AttachmentEntityType.TASK, taskId))
                .thenReturn(List.of(ativo, deletado));

            List<AttachmentResponse> result =
                service.listByEntity(orgId, AttachmentEntityType.TASK, taskId, userId);

            assertThat(result).hasSize(1);
            assertThat(result.get(0).id()).isEqualTo(attachmentId);
        }
    }

    @Nested
    @DisplayName("delete()")
    class Delete {

        @Test
        @DisplayName("dono do anexo pode remover sem ser admin")
        void donoDevePoderRemover() {
            Attachment a = attachment(userId);

            when(orgMemberRepository.existsByOrganizationIdAndUserId(orgId, userId)).thenReturn(true);
            when(attachmentRepository.findByIdAndOrganizationId(attachmentId, orgId))
                .thenReturn(Optional.of(a));
            when(attachmentRepository.save(any())).thenReturn(a);

            service.delete(orgId, attachmentId, userId);

            assertThat(a.isDeleted()).isTrue();
            verify(storagePort).delete(a.getStorageKey());
        }

        @Test
        @DisplayName("admin pode remover anexo de outro usuário")
        void adminDevePoderRemoverAnexoAlheio() {
            UUID outroUsuario = UUID.randomUUID();
            Attachment a = attachment(outroUsuario);

            when(orgMemberRepository.existsByOrganizationIdAndUserId(orgId, userId)).thenReturn(true);
            when(attachmentRepository.findByIdAndOrganizationId(attachmentId, orgId))
                .thenReturn(Optional.of(a));
            when(orgMemberRepository.findByOrganizationIdAndUserId(orgId, userId))
                .thenReturn(Optional.of(adminMember()));
            when(attachmentRepository.save(any())).thenReturn(a);

            service.delete(orgId, attachmentId, userId);

            assertThat(a.isDeleted()).isTrue();
        }

        @Test
        @DisplayName("membro sem privilégio não pode remover anexo alheio")
        void membroNaoDevePoderRemoverAnexoAlheio() {
            UUID outroUsuario = UUID.randomUUID();
            Attachment a = attachment(outroUsuario);
            OrganizationMember membro = OrganizationMember.builder()
                .id(UUID.randomUUID())
                .role(OrganizationMemberRole.MEMBER)
                .build();

            when(orgMemberRepository.existsByOrganizationIdAndUserId(orgId, userId)).thenReturn(true);
            when(attachmentRepository.findByIdAndOrganizationId(attachmentId, orgId))
                .thenReturn(Optional.of(a));
            when(orgMemberRepository.findByOrganizationIdAndUserId(orgId, userId))
                .thenReturn(Optional.of(membro));

            assertThatThrownBy(() -> service.delete(orgId, attachmentId, userId))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("administrador");
        }

        @Test
        @DisplayName("lança exceção quando anexo não encontrado")
        void deveLancarExcecaoQuandoAnexoNaoExiste() {
            when(orgMemberRepository.existsByOrganizationIdAndUserId(orgId, userId)).thenReturn(true);
            when(attachmentRepository.findByIdAndOrganizationId(attachmentId, orgId))
                .thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.delete(orgId, attachmentId, userId))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Anexo não encontrado");
        }
    }
}
