package com.taskflowpro.project.presentation;

import com.taskflowpro.project.application.dto.request.AddProjectMemberRequest;
import com.taskflowpro.project.application.dto.request.UpdateProjectMemberRoleRequest;
import com.taskflowpro.project.application.dto.response.ProjectMemberResponse;
import com.taskflowpro.project.application.service.ProjectMemberService;
import com.taskflowpro.project.domain.enums.ProjectMemberRole;
import com.taskflowpro.shared.response.ApiResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("ProjectMemberController")
class ProjectMemberControllerTest {

    @Mock
    private ProjectMemberService projectMemberService;

    private ProjectMemberController controller;

    @BeforeEach
    void setUp() {
        controller = new ProjectMemberController(projectMemberService);
    }

    private ProjectMemberResponse member(ProjectMemberRole role) {
        return new ProjectMemberResponse(
            UUID.randomUUID(), UUID.randomUUID(), "Ana", "Silva", "ana@test.com", role, Instant.now());
    }

    @Nested
    @DisplayName("listMembers")
    class ListMembers {

        @Test
        @DisplayName("delega listagem de membros para o serviço")
        void deveDelegarParaOServico() {
            UUID orgId = UUID.randomUUID();
            UUID projectId = UUID.randomUUID();
            UUID userId = UUID.randomUUID();
            when(projectMemberService.listMembers(orgId, projectId, userId))
                .thenReturn(List.of(member(ProjectMemberRole.MEMBER)));

            ResponseEntity<ApiResponse<List<ProjectMemberResponse>>> response =
                controller.listMembers(orgId, projectId, userId.toString());

            assertThat(response.getBody().getData()).hasSize(1);
        }
    }

    @Nested
    @DisplayName("addMember")
    class AddMember {

        @Test
        @DisplayName("delega adição de membro e retorna 201 Created")
        void deveDelegarERetornar201() {
            UUID orgId = UUID.randomUUID();
            UUID projectId = UUID.randomUUID();
            UUID userId = UUID.randomUUID();
            AddProjectMemberRequest request = new AddProjectMemberRequest(
                UUID.randomUUID(), ProjectMemberRole.MEMBER);
            ProjectMemberResponse resposta = member(ProjectMemberRole.MEMBER);
            when(projectMemberService.addMember(orgId, projectId, request, userId)).thenReturn(resposta);

            ResponseEntity<ApiResponse<ProjectMemberResponse>> response =
                controller.addMember(orgId, projectId, request, userId.toString());

            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
            assertThat(response.getBody().getData()).isEqualTo(resposta);
        }
    }

    @Nested
    @DisplayName("updateRole")
    class UpdateRole {

        @Test
        @DisplayName("delega atualização de papel para o serviço")
        void deveDelegarParaOServico() {
            UUID orgId = UUID.randomUUID();
            UUID projectId = UUID.randomUUID();
            UUID targetUserId = UUID.randomUUID();
            UUID userId = UUID.randomUUID();
            UpdateProjectMemberRoleRequest request = new UpdateProjectMemberRoleRequest(ProjectMemberRole.VIEWER);
            ProjectMemberResponse resposta = member(ProjectMemberRole.VIEWER);
            when(projectMemberService.updateRole(orgId, projectId, targetUserId, request, userId))
                .thenReturn(resposta);

            ResponseEntity<ApiResponse<ProjectMemberResponse>> response =
                controller.updateRole(orgId, projectId, targetUserId, request, userId.toString());

            assertThat(response.getBody().getData()).isEqualTo(resposta);
        }
    }

    @Nested
    @DisplayName("removeMember")
    class RemoveMember {

        @Test
        @DisplayName("delega remoção de membro para o serviço")
        void deveDelegarParaOServico() {
            UUID orgId = UUID.randomUUID();
            UUID projectId = UUID.randomUUID();
            UUID targetUserId = UUID.randomUUID();
            UUID userId = UUID.randomUUID();

            controller.removeMember(orgId, projectId, targetUserId, userId.toString());

            verify(projectMemberService).removeMember(orgId, projectId, targetUserId, userId);
        }
    }

    @Nested
    @DisplayName("leaveProject")
    class LeaveProject {

        @Test
        @DisplayName("delega saída do projeto para o serviço")
        void deveDelegarParaOServico() {
            UUID orgId = UUID.randomUUID();
            UUID projectId = UUID.randomUUID();
            UUID userId = UUID.randomUUID();

            controller.leaveProject(orgId, projectId, userId.toString());

            verify(projectMemberService).leaveProject(orgId, projectId, userId);
        }
    }
}
