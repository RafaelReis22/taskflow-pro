package com.taskflowpro.project.application.service;

import com.taskflowpro.project.application.dto.request.LabelRequest;
import com.taskflowpro.project.application.dto.response.LabelResponse;
import com.taskflowpro.project.application.port.out.LabelRepositoryPort;
import com.taskflowpro.project.application.port.out.ProjectMemberRepositoryPort;
import com.taskflowpro.project.application.port.out.ProjectRepositoryPort;
import com.taskflowpro.project.domain.entity.Label;
import com.taskflowpro.project.domain.entity.Project;
import com.taskflowpro.project.domain.entity.ProjectMember;
import com.taskflowpro.project.domain.enums.ProjectMemberRole;
import com.taskflowpro.project.domain.enums.ProjectStatus;
import com.taskflowpro.project.domain.enums.ProjectVisibility;
import com.taskflowpro.shared.exception.BusinessException;
import com.taskflowpro.shared.exception.ResourceNotFoundException;
import com.taskflowpro.user.domain.entity.User;
import com.taskflowpro.user.domain.enums.UserStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("LabelService")
class LabelServiceTest {

    @Mock LabelRepositoryPort labelRepository;
    @Mock ProjectRepositoryPort projectRepository;
    @Mock ProjectMemberRepositoryPort projectMemberRepository;

    private LabelService service;

    @BeforeEach
    void setUp() {
        service = new LabelService(labelRepository, projectRepository, projectMemberRepository);
    }

    @Nested
    @DisplayName("createLabel()")
    class CreateLabel {

        @Test
        @DisplayName("deve criar label quando manager faz a requisição")
        void deveCriarLabel() {
            UUID orgId = UUID.randomUUID();
            UUID managerId = UUID.randomUUID();
            Project project = project(orgId, managerId);
            ProjectMember manager = memberOf(project, managerId, ProjectMemberRole.MANAGER);

            when(projectRepository.findById(project.getId())).thenReturn(Optional.of(project));
            when(projectMemberRepository.findByProjectIdAndUserId(project.getId(), managerId))
                .thenReturn(Optional.of(manager));
            when(labelRepository.existsByProjectIdAndNameIgnoreCase(project.getId(), "Bug")).thenReturn(false);
            when(labelRepository.save(any())).thenAnswer(inv -> {
                Label l = inv.getArgument(0);
                l.setId(UUID.randomUUID());
                return l;
            });

            LabelRequest request = new LabelRequest("Bug", "#ef4444");
            LabelResponse response = service.createLabel(orgId, project.getId(), request, managerId);

            assertThat(response.name()).isEqualTo("Bug");
            assertThat(response.color()).isEqualTo("#ef4444");
        }

        @Test
        @DisplayName("deve usar cor padrão quando cor não é informada")
        void deveUsarCorPadrao() {
            UUID orgId = UUID.randomUUID();
            UUID managerId = UUID.randomUUID();
            Project project = project(orgId, managerId);
            ProjectMember manager = memberOf(project, managerId, ProjectMemberRole.MANAGER);

            when(projectRepository.findById(project.getId())).thenReturn(Optional.of(project));
            when(projectMemberRepository.findByProjectIdAndUserId(project.getId(), managerId))
                .thenReturn(Optional.of(manager));
            when(labelRepository.existsByProjectIdAndNameIgnoreCase(project.getId(), "Feature"))
                .thenReturn(false);
            when(labelRepository.save(any())).thenAnswer(inv -> {
                Label l = inv.getArgument(0);
                l.setId(UUID.randomUUID());
                return l;
            });

            LabelRequest request = new LabelRequest("Feature", null);
            LabelResponse response = service.createLabel(orgId, project.getId(), request, managerId);

            assertThat(response.color()).isEqualTo("#6366f1");
        }

        @Test
        @DisplayName("deve lançar exceção quando label duplicada")
        void deveLancarExcecaoLabelDuplicada() {
            UUID orgId = UUID.randomUUID();
            UUID managerId = UUID.randomUUID();
            Project project = project(orgId, managerId);
            ProjectMember manager = memberOf(project, managerId, ProjectMemberRole.MANAGER);

            when(projectRepository.findById(project.getId())).thenReturn(Optional.of(project));
            when(projectMemberRepository.findByProjectIdAndUserId(project.getId(), managerId))
                .thenReturn(Optional.of(manager));
            when(labelRepository.existsByProjectIdAndNameIgnoreCase(project.getId(), "Bug")).thenReturn(true);

            LabelRequest request = new LabelRequest("Bug", "#ef4444");

            assertThatThrownBy(() -> service.createLabel(orgId, project.getId(), request, managerId))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Já existe uma label");

            verify(labelRepository, never()).save(any());
        }
    }

    @Nested
    @DisplayName("deleteLabel()")
    class DeleteLabel {

        @Test
        @DisplayName("deve excluir label quando manager faz a requisição")
        void deveExcluirLabel() {
            UUID orgId = UUID.randomUUID();
            UUID managerId = UUID.randomUUID();
            Project project = project(orgId, managerId);
            ProjectMember manager = memberOf(project, managerId, ProjectMemberRole.MANAGER);
            Label label = label(project);

            when(projectRepository.findById(project.getId())).thenReturn(Optional.of(project));
            when(projectMemberRepository.findByProjectIdAndUserId(project.getId(), managerId))
                .thenReturn(Optional.of(manager));
            when(labelRepository.findByProjectIdAndId(project.getId(), label.getId()))
                .thenReturn(Optional.of(label));

            service.deleteLabel(orgId, project.getId(), label.getId(), managerId);

            verify(labelRepository).delete(label);
        }

        @Test
        @DisplayName("deve lançar exceção quando label não pertence ao projeto")
        void deveLancarExcecaoLabelNaoEncontrada() {
            UUID orgId = UUID.randomUUID();
            UUID managerId = UUID.randomUUID();
            UUID labelId = UUID.randomUUID();
            Project project = project(orgId, managerId);
            ProjectMember manager = memberOf(project, managerId, ProjectMemberRole.MANAGER);

            when(projectRepository.findById(project.getId())).thenReturn(Optional.of(project));
            when(projectMemberRepository.findByProjectIdAndUserId(project.getId(), managerId))
                .thenReturn(Optional.of(manager));
            when(labelRepository.findByProjectIdAndId(project.getId(), labelId))
                .thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.deleteLabel(orgId, project.getId(), labelId, managerId))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Label não encontrada");
        }
    }

    @Nested
    @DisplayName("listLabels()")
    class ListLabels {

        @Test
        @DisplayName("deve listar labels quando requisitante é membro do projeto")
        void deveListarLabels() {
            UUID orgId = UUID.randomUUID();
            UUID userId = UUID.randomUUID();
            Project project = project(orgId, userId);
            Label label = label(project);

            when(projectRepository.findById(project.getId())).thenReturn(Optional.of(project));
            when(projectMemberRepository.existsByProjectIdAndUserId(project.getId(), userId))
                .thenReturn(true);
            when(labelRepository.findAllByProjectId(project.getId())).thenReturn(List.of(label));

            List<LabelResponse> result = service.listLabels(orgId, project.getId(), userId);

            assertThat(result).hasSize(1);
            assertThat(result.get(0).name()).isEqualTo("Bug");
        }
    }

    private Project project(UUID orgId, UUID ownerId) {
        return Project.builder()
            .id(UUID.randomUUID())
            .organizationId(orgId)
            .ownerId(ownerId)
            .name("Projeto Teste")
            .slug("projeto-teste")
            .status(ProjectStatus.ACTIVE)
            .visibility(ProjectVisibility.ORGANIZATION)
            .createdAt(Instant.now())
            .updatedAt(Instant.now())
            .build();
    }

    private ProjectMember memberOf(Project project, UUID userId, ProjectMemberRole role) {
        return ProjectMember.builder()
            .id(UUID.randomUUID())
            .project(project)
            .user(user(userId))
            .role(role)
            .joinedAt(Instant.now())
            .build();
    }

    private Label label(Project project) {
        return Label.builder()
            .id(UUID.randomUUID())
            .project(project)
            .name("Bug")
            .color("#ef4444")
            .createdAt(Instant.now())
            .build();
    }

    private User user(UUID id) {
        return User.builder()
            .id(id).firstName("João").lastName("Silva")
            .email("user@example.com").emailNormalized("user@example.com")
            .passwordHash("hash").status(UserStatus.ACTIVE)
            .emailVerifiedAt(Instant.now()).build();
    }
}
