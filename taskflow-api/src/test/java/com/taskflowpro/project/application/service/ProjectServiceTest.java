package com.taskflowpro.project.application.service;

import com.taskflowpro.organization.application.port.out.OrganizationMemberRepositoryPort;
import com.taskflowpro.organization.application.port.out.OrganizationRepositoryPort;
import com.taskflowpro.organization.domain.entity.Organization;
import com.taskflowpro.organization.domain.enums.OrganizationPlan;
import com.taskflowpro.project.application.dto.request.CreateProjectRequest;
import com.taskflowpro.project.application.dto.request.UpdateProjectRequest;
import com.taskflowpro.project.application.dto.response.ProjectResponse;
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
import org.mockito.ArgumentCaptor;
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
@DisplayName("ProjectService")
class ProjectServiceTest {

    @Mock ProjectRepositoryPort projectRepository;
    @Mock ProjectMemberRepositoryPort projectMemberRepository;
    @Mock OrganizationRepositoryPort organizationRepository;
    @Mock OrganizationMemberRepositoryPort orgMemberRepository;
    @Mock UserRepositoryPort userRepository;
    @Mock com.taskflowpro.auth.application.port.out.AuditLogPort auditLog;

    private ProjectService service;

    @BeforeEach
    void setUp() {
        service = new ProjectService(projectRepository, projectMemberRepository,
            organizationRepository, orgMemberRepository, userRepository, auditLog);
    }

    @Nested
    @DisplayName("create()")
    class Create {

        @Test
        @DisplayName("deve criar projeto e adicionar criador como MANAGER")
        void deveCriarProjetoComSucesso() {
            UUID orgId = UUID.randomUUID();
            UUID ownerId = UUID.randomUUID();
            Organization org = org(orgId, ownerId, 3);
            User owner = user(ownerId);

            when(organizationRepository.findById(orgId)).thenReturn(Optional.of(org));
            when(orgMemberRepository.existsByOrganizationIdAndUserId(orgId, ownerId)).thenReturn(true);
            when(projectRepository.findAllByOrganizationId(orgId)).thenReturn(List.of());
            when(projectRepository.existsByOrganizationIdAndSlug(orgId, "meu-projeto")).thenReturn(false);
            when(userRepository.findById(ownerId)).thenReturn(Optional.of(owner));
            when(projectRepository.save(any())).thenAnswer(inv -> {
                Project p = inv.getArgument(0);
                return Project.builder()
                    .id(UUID.randomUUID())
                    .organizationId(p.getOrganizationId())
                    .ownerId(p.getOwnerId())
                    .name(p.getName())
                    .slug(p.getSlug())
                    .status(ProjectStatus.ACTIVE)
                    .visibility(ProjectVisibility.ORGANIZATION)
                    .createdAt(Instant.now())
                    .updatedAt(Instant.now())
                    .build();
            });
            when(projectMemberRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            CreateProjectRequest request = new CreateProjectRequest("Meu Projeto", "meu-projeto", null, null);
            ProjectResponse response = service.create(orgId, request, ownerId);

            assertThat(response.name()).isEqualTo("Meu Projeto");
            assertThat(response.slug()).isEqualTo("meu-projeto");
            assertThat(response.status()).isEqualTo(ProjectStatus.ACTIVE);

            ArgumentCaptor<ProjectMember> memberCaptor = ArgumentCaptor.forClass(ProjectMember.class);
            verify(projectMemberRepository).save(memberCaptor.capture());
            assertThat(memberCaptor.getValue().getRole()).isEqualTo(ProjectMemberRole.MANAGER);
        }

        @Test
        @DisplayName("deve lançar exceção quando slug já está em uso")
        void deveLancarExcecaoSlugDuplicado() {
            UUID orgId = UUID.randomUUID();
            UUID ownerId = UUID.randomUUID();
            Organization org = org(orgId, ownerId, 3);

            when(organizationRepository.findById(orgId)).thenReturn(Optional.of(org));
            when(orgMemberRepository.existsByOrganizationIdAndUserId(orgId, ownerId)).thenReturn(true);
            when(projectRepository.findAllByOrganizationId(orgId)).thenReturn(List.of());
            when(projectRepository.existsByOrganizationIdAndSlug(orgId, "slug-existente")).thenReturn(true);

            CreateProjectRequest request = new CreateProjectRequest("Projeto", "slug-existente", null, null);

            assertThatThrownBy(() -> service.create(orgId, request, ownerId))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Slug já está em uso");

            verify(projectRepository, never()).save(any());
        }

        @Test
        @DisplayName("deve lançar exceção quando limite de projetos é atingido")
        void deveLancarExcecaoLimiteProjetos() {
            UUID orgId = UUID.randomUUID();
            UUID ownerId = UUID.randomUUID();
            Organization org = org(orgId, ownerId, 1);
            Project existing = project(orgId, ownerId);

            when(organizationRepository.findById(orgId)).thenReturn(Optional.of(org));
            when(orgMemberRepository.existsByOrganizationIdAndUserId(orgId, ownerId)).thenReturn(true);
            when(projectRepository.findAllByOrganizationId(orgId)).thenReturn(List.of(existing));

            CreateProjectRequest request = new CreateProjectRequest("Projeto 2", "projeto-2", null, null);

            assertThatThrownBy(() -> service.create(orgId, request, ownerId))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Limite de projetos");
        }

        @Test
        @DisplayName("deve lançar exceção quando usuário não é membro da organização")
        void deveLancarExcecaoNaoMembro() {
            UUID orgId = UUID.randomUUID();
            UUID userId = UUID.randomUUID();
            Organization org = org(orgId, UUID.randomUUID(), 3);

            when(organizationRepository.findById(orgId)).thenReturn(Optional.of(org));
            when(orgMemberRepository.existsByOrganizationIdAndUserId(orgId, userId)).thenReturn(false);

            CreateProjectRequest request = new CreateProjectRequest("Projeto", "projeto", null, null);

            assertThatThrownBy(() -> service.create(orgId, request, userId))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("não é membro");
        }

        @Test
        @DisplayName("deve lançar exceção quando organização não existe")
        void deveLancarExcecaoOrganizacaoNaoExiste() {
            UUID orgId = UUID.randomUUID();
            UUID userId = UUID.randomUUID();
            when(organizationRepository.findById(orgId)).thenReturn(Optional.empty());

            CreateProjectRequest request = new CreateProjectRequest("Projeto", "projeto", null, null);

            assertThatThrownBy(() -> service.create(orgId, request, userId))
                .isInstanceOf(ResourceNotFoundException.class);
        }

        @Test
        @DisplayName("deve lançar exceção quando organização está inativa")
        void deveLancarExcecaoOrganizacaoInativa() {
            UUID orgId = UUID.randomUUID();
            UUID ownerId = UUID.randomUUID();
            Organization org = org(orgId, ownerId, 3);
            org.setDeletedAt(Instant.now());

            when(organizationRepository.findById(orgId)).thenReturn(Optional.of(org));
            when(orgMemberRepository.existsByOrganizationIdAndUserId(orgId, ownerId)).thenReturn(true);

            CreateProjectRequest request = new CreateProjectRequest("Projeto", "projeto", null, null);

            assertThatThrownBy(() -> service.create(orgId, request, ownerId))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Organização inativa");
        }

        @Test
        @DisplayName("deve lançar exceção quando usuário criador não é encontrado")
        void deveLancarExcecaoCriadorNaoEncontrado() {
            UUID orgId = UUID.randomUUID();
            UUID ownerId = UUID.randomUUID();
            Organization org = org(orgId, ownerId, 3);

            when(organizationRepository.findById(orgId)).thenReturn(Optional.of(org));
            when(orgMemberRepository.existsByOrganizationIdAndUserId(orgId, ownerId)).thenReturn(true);
            when(projectRepository.findAllByOrganizationId(orgId)).thenReturn(List.of());
            when(projectRepository.existsByOrganizationIdAndSlug(orgId, "projeto")).thenReturn(false);
            when(userRepository.findById(ownerId)).thenReturn(Optional.empty());

            CreateProjectRequest request = new CreateProjectRequest("Projeto", "projeto", null, null);

            assertThatThrownBy(() -> service.create(orgId, request, ownerId))
                .isInstanceOf(ResourceNotFoundException.class);
        }
    }

    @Nested
    @DisplayName("findById()")
    class FindById {

        @Test
        @DisplayName("deve retornar projeto quando requisitante é membro da organização")
        void deveRetornarProjeto() {
            UUID orgId = UUID.randomUUID();
            UUID userId = UUID.randomUUID();
            Project project = project(orgId, UUID.randomUUID());

            when(projectRepository.findById(project.getId())).thenReturn(Optional.of(project));
            when(orgMemberRepository.existsByOrganizationIdAndUserId(orgId, userId)).thenReturn(true);

            ProjectResponse response = service.findById(orgId, project.getId(), userId);

            assertThat(response.id()).isEqualTo(project.getId());
        }

        @Test
        @DisplayName("deve lançar exceção quando projeto não pertence à organização")
        void deveLancarExcecaoProjetoDeOutraOrganizacao() {
            UUID orgId = UUID.randomUUID();
            UUID userId = UUID.randomUUID();
            Project project = project(UUID.randomUUID(), UUID.randomUUID());

            when(projectRepository.findById(project.getId())).thenReturn(Optional.of(project));

            assertThatThrownBy(() -> service.findById(orgId, project.getId(), userId))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("organização");
        }

        @Test
        @DisplayName("deve lançar exceção quando projeto privado e requisitante não é membro do projeto")
        void deveLancarExcecaoProjetoPrivadoSemAcesso() {
            UUID orgId = UUID.randomUUID();
            UUID userId = UUID.randomUUID();
            Project project = Project.builder()
                .id(UUID.randomUUID()).organizationId(orgId).ownerId(UUID.randomUUID())
                .name("Privado").slug("privado").status(ProjectStatus.ACTIVE)
                .visibility(ProjectVisibility.PRIVATE).createdAt(Instant.now()).updatedAt(Instant.now())
                .build();

            when(projectRepository.findById(project.getId())).thenReturn(Optional.of(project));
            when(projectMemberRepository.existsByProjectIdAndUserId(project.getId(), userId)).thenReturn(false);

            assertThatThrownBy(() -> service.findById(orgId, project.getId(), userId))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("projeto privado");
        }
    }

    @Nested
    @DisplayName("findBySlug()")
    class FindBySlug {

        @Test
        @DisplayName("deve retornar projeto pelo slug quando requisitante tem acesso")
        void deveRetornarProjetoPeloSlug() {
            UUID orgId = UUID.randomUUID();
            UUID userId = UUID.randomUUID();
            Project project = project(orgId, UUID.randomUUID());

            when(projectRepository.findByOrganizationIdAndSlug(orgId, "projeto-teste"))
                .thenReturn(Optional.of(project));
            when(orgMemberRepository.existsByOrganizationIdAndUserId(orgId, userId)).thenReturn(true);

            ProjectResponse response = service.findBySlug(orgId, "projeto-teste", userId);

            assertThat(response.slug()).isEqualTo("projeto-teste");
        }

        @Test
        @DisplayName("deve lançar exceção quando slug não é encontrado")
        void deveLancarExcecaoSlugNaoEncontrado() {
            UUID orgId = UUID.randomUUID();
            UUID userId = UUID.randomUUID();
            when(projectRepository.findByOrganizationIdAndSlug(orgId, "inexistente"))
                .thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.findBySlug(orgId, "inexistente", userId))
                .isInstanceOf(ResourceNotFoundException.class);
        }
    }

    @Nested
    @DisplayName("findAllByOrganization()")
    class FindAllByOrganization {

        @Test
        @DisplayName("deve listar apenas projetos visíveis ao requisitante")
        void deveListarApenasProjetosVisiveis() {
            UUID orgId = UUID.randomUUID();
            UUID userId = UUID.randomUUID();
            Project publico = project(orgId, UUID.randomUUID());
            Project privadoSemAcesso = Project.builder()
                .id(UUID.randomUUID()).organizationId(orgId).ownerId(UUID.randomUUID())
                .name("Privado").slug("privado").status(ProjectStatus.ACTIVE)
                .visibility(ProjectVisibility.PRIVATE).createdAt(Instant.now()).updatedAt(Instant.now())
                .build();

            when(orgMemberRepository.existsByOrganizationIdAndUserId(orgId, userId)).thenReturn(true);
            when(projectRepository.findAllByOrganizationId(orgId))
                .thenReturn(List.of(publico, privadoSemAcesso));
            when(projectMemberRepository.existsByProjectIdAndUserId(privadoSemAcesso.getId(), userId))
                .thenReturn(false);

            List<ProjectResponse> result = service.findAllByOrganization(orgId, userId);

            assertThat(result).hasSize(1);
            assertThat(result.get(0).id()).isEqualTo(publico.getId());
        }
    }

    @Nested
    @DisplayName("update()")
    class Update {

        @Test
        @DisplayName("deve atualizar projeto quando requisitante é MANAGER")
        void deveAtualizarProjeto() {
            UUID orgId = UUID.randomUUID();
            UUID managerId = UUID.randomUUID();
            Project project = project(orgId, managerId);
            ProjectMember manager = memberOf(project, managerId, ProjectMemberRole.MANAGER);

            when(projectRepository.findById(project.getId())).thenReturn(Optional.of(project));
            when(projectMemberRepository.findByProjectIdAndUserId(project.getId(), managerId))
                .thenReturn(Optional.of(manager));
            when(projectRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            UpdateProjectRequest request = new UpdateProjectRequest("Novo Nome", null, null, null);
            ProjectResponse response = service.update(orgId, project.getId(), request, managerId);

            assertThat(response.name()).isEqualTo("Novo Nome");
        }

        @Test
        @DisplayName("deve lançar exceção quando requisitante não é MANAGER")
        void deveLancarExcecaoNaoManager() {
            UUID orgId = UUID.randomUUID();
            UUID memberId = UUID.randomUUID();
            Project project = project(orgId, UUID.randomUUID());
            ProjectMember member = memberOf(project, memberId, ProjectMemberRole.MEMBER);

            when(projectRepository.findById(project.getId())).thenReturn(Optional.of(project));
            when(projectMemberRepository.findByProjectIdAndUserId(project.getId(), memberId))
                .thenReturn(Optional.of(member));

            UpdateProjectRequest request = new UpdateProjectRequest("Novo Nome", null, null, null);

            assertThatThrownBy(() -> service.update(orgId, project.getId(), request, memberId))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Permissão insuficiente");
        }

        @Test
        @DisplayName("deve atualizar descrição, visibilidade e capa quando informados")
        void deveAtualizarDescricaoVisibilidadeECapa() {
            UUID orgId = UUID.randomUUID();
            UUID managerId = UUID.randomUUID();
            Project project = project(orgId, managerId);
            ProjectMember manager = memberOf(project, managerId, ProjectMemberRole.MANAGER);

            when(projectRepository.findById(project.getId())).thenReturn(Optional.of(project));
            when(projectMemberRepository.findByProjectIdAndUserId(project.getId(), managerId))
                .thenReturn(Optional.of(manager));
            when(projectRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            UpdateProjectRequest request = new UpdateProjectRequest(
                null, "Nova descrição", ProjectVisibility.PRIVATE, "https://cdn/cover.png");
            service.update(orgId, project.getId(), request, managerId);

            assertThat(project.getDescription()).isEqualTo("Nova descrição");
            assertThat(project.getVisibility()).isEqualTo(ProjectVisibility.PRIVATE);
            assertThat(project.getCoverImageUrl()).isEqualTo("https://cdn/cover.png");
        }
    }

    @Nested
    @DisplayName("archive()/restore()")
    class ArchiveRestore {

        @Test
        @DisplayName("deve arquivar projeto ativo")
        void deveArquivarProjeto() {
            UUID orgId = UUID.randomUUID();
            UUID managerId = UUID.randomUUID();
            Project project = project(orgId, managerId);
            ProjectMember manager = memberOf(project, managerId, ProjectMemberRole.MANAGER);

            when(projectRepository.findById(project.getId())).thenReturn(Optional.of(project));
            when(projectMemberRepository.findByProjectIdAndUserId(project.getId(), managerId))
                .thenReturn(Optional.of(manager));
            when(projectRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            service.archive(orgId, project.getId(), managerId);

            assertThat(project.getStatus()).isEqualTo(ProjectStatus.ARCHIVED);
        }

        @Test
        @DisplayName("deve lançar exceção ao arquivar projeto já arquivado")
        void deveLancarExcecaoJaArquivado() {
            UUID orgId = UUID.randomUUID();
            UUID managerId = UUID.randomUUID();
            Project project = project(orgId, managerId);
            project.setStatus(ProjectStatus.ARCHIVED);
            ProjectMember manager = memberOf(project, managerId, ProjectMemberRole.MANAGER);

            when(projectRepository.findById(project.getId())).thenReturn(Optional.of(project));
            when(projectMemberRepository.findByProjectIdAndUserId(project.getId(), managerId))
                .thenReturn(Optional.of(manager));

            assertThatThrownBy(() -> service.archive(orgId, project.getId(), managerId))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("já está arquivado");
        }

        @Test
        @DisplayName("deve restaurar projeto arquivado")
        void deveRestaurarProjeto() {
            UUID orgId = UUID.randomUUID();
            UUID managerId = UUID.randomUUID();
            Project project = project(orgId, managerId);
            project.setStatus(ProjectStatus.ARCHIVED);
            ProjectMember manager = memberOf(project, managerId, ProjectMemberRole.MANAGER);

            when(projectRepository.findById(project.getId())).thenReturn(Optional.of(project));
            when(projectMemberRepository.findByProjectIdAndUserId(project.getId(), managerId))
                .thenReturn(Optional.of(manager));
            when(projectRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            service.restore(orgId, project.getId(), managerId);

            assertThat(project.getStatus()).isEqualTo(ProjectStatus.ACTIVE);
        }

        @Test
        @DisplayName("deve lançar exceção ao restaurar projeto que não está arquivado")
        void deveLancarExcecaoAoRestaurarNaoArquivado() {
            UUID orgId = UUID.randomUUID();
            UUID managerId = UUID.randomUUID();
            Project project = project(orgId, managerId);
            ProjectMember manager = memberOf(project, managerId, ProjectMemberRole.MANAGER);

            when(projectRepository.findById(project.getId())).thenReturn(Optional.of(project));
            when(projectMemberRepository.findByProjectIdAndUserId(project.getId(), managerId))
                .thenReturn(Optional.of(manager));

            assertThatThrownBy(() -> service.restore(orgId, project.getId(), managerId))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("não está arquivado");
        }
    }

    @Nested
    @DisplayName("delete()")
    class Delete {

        @Test
        @DisplayName("deve excluir projeto quando requisitante é o owner")
        void deveExcluirProjeto() {
            UUID orgId = UUID.randomUUID();
            UUID ownerId = UUID.randomUUID();
            Project project = project(orgId, ownerId);

            when(projectRepository.findById(project.getId())).thenReturn(Optional.of(project));

            service.delete(orgId, project.getId(), ownerId);

            verify(projectRepository).softDelete(project.getId(), ownerId);
        }

        @Test
        @DisplayName("deve lançar exceção quando não é o owner")
        void deveLancarExcecaoNaoOwner() {
            UUID orgId = UUID.randomUUID();
            UUID outroId = UUID.randomUUID();
            Project project = project(orgId, UUID.randomUUID());

            when(projectRepository.findById(project.getId())).thenReturn(Optional.of(project));

            assertThatThrownBy(() -> service.delete(orgId, project.getId(), outroId))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("proprietário");
        }

        @Test
        @DisplayName("deve lançar exceção quando projeto não existe")
        void deveLancarExcecaoProjetoNaoEncontrado() {
            UUID orgId = UUID.randomUUID();
            UUID projectId = UUID.randomUUID();
            UUID userId = UUID.randomUUID();

            when(projectRepository.findById(projectId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.delete(orgId, projectId, userId))
                .isInstanceOf(ResourceNotFoundException.class);
        }
    }

    private Organization org(UUID orgId, UUID ownerId, int maxProjects) {
        return Organization.builder()
            .id(orgId).name("Empresa").slug("empresa").ownerId(ownerId)
            .plan(OrganizationPlan.FREE).maxMembers(5).maxProjects(maxProjects)
            .createdAt(Instant.now()).updatedAt(Instant.now()).build();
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
