package com.taskflowpro.project.presentation;

import com.taskflowpro.project.application.dto.request.CreateProjectRequest;
import com.taskflowpro.project.application.dto.request.UpdateProjectRequest;
import com.taskflowpro.project.application.dto.response.ProjectResponse;
import com.taskflowpro.project.application.service.ProjectService;
import com.taskflowpro.project.domain.enums.ProjectStatus;
import com.taskflowpro.project.domain.enums.ProjectVisibility;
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
@DisplayName("ProjectController")
class ProjectControllerTest {

    @Mock
    private ProjectService projectService;

    private ProjectController controller;

    @BeforeEach
    void setUp() {
        controller = new ProjectController(projectService);
    }

    private ProjectResponse response(UUID id, String slug) {
        return new ProjectResponse(id, UUID.randomUUID(), UUID.randomUUID(), "Projeto", slug,
            null, ProjectStatus.ACTIVE, ProjectVisibility.ORGANIZATION, null, Instant.now(), Instant.now());
    }

    @Nested
    @DisplayName("create")
    class Create {

        @Test
        @DisplayName("delega criação e retorna 201 Created")
        void deveDelegarERetornar201() {
            UUID orgId = UUID.randomUUID();
            UUID userId = UUID.randomUUID();
            CreateProjectRequest request = new CreateProjectRequest("Projeto", "projeto", null, null);
            ProjectResponse resposta = response(UUID.randomUUID(), "projeto");
            when(projectService.create(orgId, request, userId)).thenReturn(resposta);

            ResponseEntity<ApiResponse<ProjectResponse>> response =
                controller.create(orgId, request, userId.toString());

            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
            assertThat(response.getBody().getData()).isEqualTo(resposta);
        }
    }

    @Nested
    @DisplayName("listAll")
    class ListAll {

        @Test
        @DisplayName("delega listagem para o serviço")
        void deveDelegarParaOServico() {
            UUID orgId = UUID.randomUUID();
            UUID userId = UUID.randomUUID();
            List<ProjectResponse> lista = List.of(response(UUID.randomUUID(), "projeto"));
            when(projectService.findAllByOrganization(orgId, userId)).thenReturn(lista);

            ResponseEntity<ApiResponse<List<ProjectResponse>>> response =
                controller.listAll(orgId, userId.toString());

            assertThat(response.getBody().getData()).isEqualTo(lista);
        }
    }

    @Nested
    @DisplayName("findById")
    class FindById {

        @Test
        @DisplayName("delega busca por ID para o serviço")
        void deveDelegarParaOServico() {
            UUID orgId = UUID.randomUUID();
            UUID projectId = UUID.randomUUID();
            UUID userId = UUID.randomUUID();
            ProjectResponse resposta = response(projectId, "projeto");
            when(projectService.findById(orgId, projectId, userId)).thenReturn(resposta);

            ResponseEntity<ApiResponse<ProjectResponse>> response =
                controller.findById(orgId, projectId, userId.toString());

            assertThat(response.getBody().getData()).isEqualTo(resposta);
        }
    }

    @Nested
    @DisplayName("findBySlug")
    class FindBySlug {

        @Test
        @DisplayName("delega busca por slug para o serviço")
        void deveDelegarParaOServico() {
            UUID orgId = UUID.randomUUID();
            UUID userId = UUID.randomUUID();
            ProjectResponse resposta = response(UUID.randomUUID(), "meu-projeto");
            when(projectService.findBySlug(orgId, "meu-projeto", userId)).thenReturn(resposta);

            ResponseEntity<ApiResponse<ProjectResponse>> response =
                controller.findBySlug(orgId, "meu-projeto", userId.toString());

            assertThat(response.getBody().getData()).isEqualTo(resposta);
        }
    }

    @Nested
    @DisplayName("update")
    class Update {

        @Test
        @DisplayName("delega atualização para o serviço")
        void deveDelegarParaOServico() {
            UUID orgId = UUID.randomUUID();
            UUID projectId = UUID.randomUUID();
            UUID userId = UUID.randomUUID();
            UpdateProjectRequest request = new UpdateProjectRequest("Novo Nome", null, null, null);
            ProjectResponse resposta = response(projectId, "projeto");
            when(projectService.update(orgId, projectId, request, userId)).thenReturn(resposta);

            ResponseEntity<ApiResponse<ProjectResponse>> response =
                controller.update(orgId, projectId, request, userId.toString());

            assertThat(response.getBody().getData()).isEqualTo(resposta);
        }
    }

    @Nested
    @DisplayName("archive")
    class Archive {

        @Test
        @DisplayName("delega arquivamento para o serviço")
        void deveDelegarParaOServico() {
            UUID orgId = UUID.randomUUID();
            UUID projectId = UUID.randomUUID();
            UUID userId = UUID.randomUUID();

            controller.archive(orgId, projectId, userId.toString());

            verify(projectService).archive(orgId, projectId, userId);
        }
    }

    @Nested
    @DisplayName("delete")
    class Delete {

        @Test
        @DisplayName("delega exclusão para o serviço")
        void deveDelegarParaOServico() {
            UUID orgId = UUID.randomUUID();
            UUID projectId = UUID.randomUUID();
            UUID userId = UUID.randomUUID();

            controller.delete(orgId, projectId, userId.toString());

            verify(projectService).delete(orgId, projectId, userId);
        }
    }
}
