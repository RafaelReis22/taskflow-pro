package com.taskflowpro.project.application.service;

import com.taskflowpro.organization.application.port.out.OrganizationMemberRepositoryPort;
import com.taskflowpro.project.application.dto.request.AddProjectMemberRequest;
import com.taskflowpro.project.application.dto.request.UpdateProjectMemberRoleRequest;
import com.taskflowpro.project.application.dto.response.ProjectMemberResponse;
import com.taskflowpro.project.application.port.out.ProjectMemberRepositoryPort;
import com.taskflowpro.project.application.port.out.ProjectRepositoryPort;
import com.taskflowpro.project.domain.entity.Project;
import com.taskflowpro.project.domain.entity.ProjectMember;
import com.taskflowpro.project.domain.enums.ProjectMemberRole;
import com.taskflowpro.project.domain.enums.ProjectStatus;
import com.taskflowpro.project.domain.enums.ProjectVisibility;
import com.taskflowpro.shared.exception.BusinessException;
import com.taskflowpro.shared.exception.ResourceNotFoundException;
import com.taskflowpro.user.application.port.out.UserRepositoryPort;
import com.taskflowpro.user.domain.entity.User;
import com.taskflowpro.user.domain.enums.UserStatus;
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
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("ProjectMemberService")
class ProjectMemberServiceTest {

    @Mock ProjectRepositoryPort projectRepository;
    @Mock ProjectMemberRepositoryPort projectMemberRepository;
    @Mock OrganizationMemberRepositoryPort orgMemberRepository;
    @Mock UserRepositoryPort userRepository;
    @Mock ApplicationEventPublisher eventPublisher;

    private ProjectMemberService service;

    @BeforeEach
    void setUp() {
        service = new ProjectMemberService(projectRepository, projectMemberRepository,
            orgMemberRepository, userRepository, eventPublisher);
    }

    @Nested
    @DisplayName("addMember()")
    class AddMember {

        @Test
        @DisplayName("deve adicionar membro quando manager faz a requisição")
        void deveAdicionarMembro() {
            UUID orgId = UUID.randomUUID();
            UUID managerId = UUID.randomUUID();
            UUID newUserId = UUID.randomUUID();
            Project project = project(orgId, managerId);
            ProjectMember manager = memberOf(project, managerId, ProjectMemberRole.MANAGER);
            User newUser = user(newUserId);

            when(projectRepository.findById(project.getId())).thenReturn(Optional.of(project));
            when(projectMemberRepository.findByProjectIdAndUserId(project.getId(), managerId))
                .thenReturn(Optional.of(manager));
            when(orgMemberRepository.existsByOrganizationIdAndUserId(orgId, newUserId)).thenReturn(true);
            when(projectMemberRepository.existsByProjectIdAndUserId(project.getId(), newUserId))
                .thenReturn(false);
            when(userRepository.findById(newUserId)).thenReturn(Optional.of(newUser));
            when(projectMemberRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            AddProjectMemberRequest request = new AddProjectMemberRequest(newUserId, ProjectMemberRole.MEMBER);
            ProjectMemberResponse response =
                service.addMember(orgId, project.getId(), request, managerId);

            assertThat(response.role()).isEqualTo(ProjectMemberRole.MEMBER);
        }

        @Test
        @DisplayName("deve notificar o usuário adicionado — PROJECT_INVITATION existia no enum mas nunca era disparada")
        void deveNotificarUsuarioAdicionado() {
            UUID orgId = UUID.randomUUID();
            UUID managerId = UUID.randomUUID();
            UUID newUserId = UUID.randomUUID();
            Project project = project(orgId, managerId);
            ProjectMember manager = memberOf(project, managerId, ProjectMemberRole.MANAGER);
            User newUser = user(newUserId);

            when(projectRepository.findById(project.getId())).thenReturn(Optional.of(project));
            when(projectMemberRepository.findByProjectIdAndUserId(project.getId(), managerId))
                .thenReturn(Optional.of(manager));
            when(orgMemberRepository.existsByOrganizationIdAndUserId(orgId, newUserId)).thenReturn(true);
            when(projectMemberRepository.existsByProjectIdAndUserId(project.getId(), newUserId))
                .thenReturn(false);
            when(userRepository.findById(newUserId)).thenReturn(Optional.of(newUser));
            when(projectMemberRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            AddProjectMemberRequest request = new AddProjectMemberRequest(newUserId, ProjectMemberRole.MEMBER);
            service.addMember(orgId, project.getId(), request, managerId);

            verify(eventPublisher).publishEvent(any(
                com.taskflowpro.notification.application.event.NotificationEvent.class));
        }

        @Test
        @DisplayName("não notifica quando o próprio manager se adiciona (não deveria acontecer, mas por garantia)")
        void naoNotificaQuandoAdicionaSiMesmo() {
            UUID orgId = UUID.randomUUID();
            UUID managerId = UUID.randomUUID();
            Project project = project(orgId, managerId);
            ProjectMember manager = memberOf(project, managerId, ProjectMemberRole.MANAGER);

            when(projectRepository.findById(project.getId())).thenReturn(Optional.of(project));
            when(projectMemberRepository.findByProjectIdAndUserId(project.getId(), managerId))
                .thenReturn(Optional.of(manager));
            when(orgMemberRepository.existsByOrganizationIdAndUserId(orgId, managerId)).thenReturn(true);
            when(projectMemberRepository.existsByProjectIdAndUserId(project.getId(), managerId))
                .thenReturn(false);
            when(userRepository.findById(managerId)).thenReturn(Optional.of(user(managerId)));
            when(projectMemberRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            AddProjectMemberRequest request = new AddProjectMemberRequest(managerId, ProjectMemberRole.MEMBER);
            service.addMember(orgId, project.getId(), request, managerId);

            verify(eventPublisher, never()).publishEvent(any());
        }

        @Test
        @DisplayName("deve lançar exceção quando usuário já é membro do projeto")
        void deveLancarExcecaoJaMembro() {
            UUID orgId = UUID.randomUUID();
            UUID managerId = UUID.randomUUID();
            UUID existingUserId = UUID.randomUUID();
            Project project = project(orgId, managerId);
            ProjectMember manager = memberOf(project, managerId, ProjectMemberRole.MANAGER);

            when(projectRepository.findById(project.getId())).thenReturn(Optional.of(project));
            when(projectMemberRepository.findByProjectIdAndUserId(project.getId(), managerId))
                .thenReturn(Optional.of(manager));
            when(orgMemberRepository.existsByOrganizationIdAndUserId(orgId, existingUserId))
                .thenReturn(true);
            when(projectMemberRepository.existsByProjectIdAndUserId(project.getId(), existingUserId))
                .thenReturn(true);

            AddProjectMemberRequest request =
                new AddProjectMemberRequest(existingUserId, ProjectMemberRole.MEMBER);

            assertThatThrownBy(() -> service.addMember(orgId, project.getId(), request, managerId))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("já é membro");

            verify(projectMemberRepository, never()).save(any());
        }

        @Test
        @DisplayName("deve lançar exceção quando usuário não é membro da organização")
        void deveLancarExcecaoNaoMembroOrg() {
            UUID orgId = UUID.randomUUID();
            UUID managerId = UUID.randomUUID();
            UUID outsiderId = UUID.randomUUID();
            Project project = project(orgId, managerId);
            ProjectMember manager = memberOf(project, managerId, ProjectMemberRole.MANAGER);

            when(projectRepository.findById(project.getId())).thenReturn(Optional.of(project));
            when(projectMemberRepository.findByProjectIdAndUserId(project.getId(), managerId))
                .thenReturn(Optional.of(manager));
            when(orgMemberRepository.existsByOrganizationIdAndUserId(orgId, outsiderId))
                .thenReturn(false);

            AddProjectMemberRequest request =
                new AddProjectMemberRequest(outsiderId, ProjectMemberRole.MEMBER);

            assertThatThrownBy(() -> service.addMember(orgId, project.getId(), request, managerId))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("não é membro da organização");
        }
    }

    @Nested
    @DisplayName("removeMember()")
    class RemoveMember {

        @Test
        @DisplayName("deve remover membro quando manager faz a requisição")
        void deveRemoverMembro() {
            UUID orgId = UUID.randomUUID();
            UUID managerId = UUID.randomUUID();
            UUID targetId = UUID.randomUUID();
            Project project = project(orgId, UUID.randomUUID());
            ProjectMember manager = memberOf(project, managerId, ProjectMemberRole.MANAGER);
            ProjectMember target = memberOf(project, targetId, ProjectMemberRole.MEMBER);

            when(projectRepository.findById(project.getId())).thenReturn(Optional.of(project));
            when(projectMemberRepository.findByProjectIdAndUserId(project.getId(), managerId))
                .thenReturn(Optional.of(manager));
            when(projectMemberRepository.findByProjectIdAndUserId(project.getId(), targetId))
                .thenReturn(Optional.of(target));

            service.removeMember(orgId, project.getId(), targetId, managerId);

            verify(projectMemberRepository).delete(target);
        }

        @Test
        @DisplayName("deve lançar exceção ao tentar remover o owner do projeto")
        void deveLancarExcecaoRemoverOwner() {
            UUID orgId = UUID.randomUUID();
            UUID managerId = UUID.randomUUID();
            UUID ownerId = UUID.randomUUID();
            Project project = project(orgId, ownerId);
            ProjectMember manager = memberOf(project, managerId, ProjectMemberRole.MANAGER);

            when(projectRepository.findById(project.getId())).thenReturn(Optional.of(project));
            when(projectMemberRepository.findByProjectIdAndUserId(project.getId(), managerId))
                .thenReturn(Optional.of(manager));

            assertThatThrownBy(() -> service.removeMember(orgId, project.getId(), ownerId, managerId))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("proprietário do projeto não pode ser removido");

            verify(projectMemberRepository, never()).delete(any());
        }
    }

    @Nested
    @DisplayName("leaveProject()")
    class LeaveProject {

        @Test
        @DisplayName("deve permitir membro sair do projeto")
        void devePermitirSair() {
            UUID orgId = UUID.randomUUID();
            UUID userId = UUID.randomUUID();
            Project project = project(orgId, UUID.randomUUID());
            ProjectMember member = memberOf(project, userId, ProjectMemberRole.MEMBER);

            when(projectRepository.findById(project.getId())).thenReturn(Optional.of(project));
            when(projectMemberRepository.findByProjectIdAndUserId(project.getId(), userId))
                .thenReturn(Optional.of(member));

            service.leaveProject(orgId, project.getId(), userId);

            verify(projectMemberRepository).delete(member);
        }

        @Test
        @DisplayName("deve lançar exceção quando owner tenta sair")
        void deveLancarExcecaoOwnerSair() {
            UUID orgId = UUID.randomUUID();
            UUID ownerId = UUID.randomUUID();
            Project project = project(orgId, ownerId);

            when(projectRepository.findById(project.getId())).thenReturn(Optional.of(project));

            assertThatThrownBy(() -> service.leaveProject(orgId, project.getId(), ownerId))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("proprietário não pode sair");
        }
    }

    @Nested
    @DisplayName("updateRole()")
    class UpdateRole {

        @Test
        @DisplayName("deve atualizar papel do membro")
        void deveAtualizarPapel() {
            UUID orgId = UUID.randomUUID();
            UUID managerId = UUID.randomUUID();
            UUID targetId = UUID.randomUUID();
            Project project = project(orgId, managerId);
            ProjectMember manager = memberOf(project, managerId, ProjectMemberRole.MANAGER);
            ProjectMember target = memberOf(project, targetId, ProjectMemberRole.MEMBER);

            when(projectRepository.findById(project.getId())).thenReturn(Optional.of(project));
            when(projectMemberRepository.findByProjectIdAndUserId(project.getId(), managerId))
                .thenReturn(Optional.of(manager));
            when(projectMemberRepository.findByProjectIdAndUserId(project.getId(), targetId))
                .thenReturn(Optional.of(target));
            when(projectMemberRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            UpdateProjectMemberRoleRequest request =
                new UpdateProjectMemberRoleRequest(ProjectMemberRole.VIEWER);
            ProjectMemberResponse response =
                service.updateRole(orgId, project.getId(), targetId, request, managerId);

            assertThat(response.role()).isEqualTo(ProjectMemberRole.VIEWER);
        }

        @Test
        @DisplayName("deve lançar exceção ao tentar alterar próprio papel")
        void deveLancarExcecaoAlterarProprioRole() {
            UUID orgId = UUID.randomUUID();
            UUID managerId = UUID.randomUUID();
            Project project = project(orgId, managerId);
            ProjectMember manager = memberOf(project, managerId, ProjectMemberRole.MANAGER);

            when(projectRepository.findById(project.getId())).thenReturn(Optional.of(project));
            when(projectMemberRepository.findByProjectIdAndUserId(project.getId(), managerId))
                .thenReturn(Optional.of(manager));

            UpdateProjectMemberRoleRequest request =
                new UpdateProjectMemberRoleRequest(ProjectMemberRole.VIEWER);

            assertThatThrownBy(() ->
                service.updateRole(orgId, project.getId(), managerId, request, managerId))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("próprio papel");
        }
    }

    @Nested
    @DisplayName("listMembers()")
    class ListMembers {

        @Test
        @DisplayName("deve listar membros quando requisitante é membro")
        void deveListarMembros() {
            UUID orgId = UUID.randomUUID();
            UUID userId = UUID.randomUUID();
            Project project = project(orgId, userId);
            ProjectMember member = memberOf(project, userId, ProjectMemberRole.MEMBER);

            when(projectRepository.findById(project.getId())).thenReturn(Optional.of(project));
            when(projectMemberRepository.existsByProjectIdAndUserId(project.getId(), userId))
                .thenReturn(true);
            when(projectMemberRepository.findAllByProjectId(project.getId()))
                .thenReturn(List.of(member));

            List<ProjectMemberResponse> result =
                service.listMembers(orgId, project.getId(), userId);

            assertThat(result).hasSize(1);
        }

        @Test
        @DisplayName("deve lançar exceção quando não é membro do projeto")
        void deveLancarExcecaoNaoMembro() {
            UUID orgId = UUID.randomUUID();
            UUID userId = UUID.randomUUID();
            Project project = project(orgId, UUID.randomUUID());

            when(projectRepository.findById(project.getId())).thenReturn(Optional.of(project));
            when(projectMemberRepository.existsByProjectIdAndUserId(project.getId(), userId))
                .thenReturn(false);

            assertThatThrownBy(() -> service.listMembers(orgId, project.getId(), userId))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("não é membro");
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

    private User user(UUID id) {
        return User.builder()
            .id(id).firstName("João").lastName("Silva")
            .email("user@example.com").emailNormalized("user@example.com")
            .passwordHash("hash").status(UserStatus.ACTIVE)
            .emailVerifiedAt(Instant.now()).build();
    }
}
