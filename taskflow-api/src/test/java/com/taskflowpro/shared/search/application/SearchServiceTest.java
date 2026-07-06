package com.taskflowpro.shared.search.application;

import com.taskflowpro.project.domain.entity.Project;
import com.taskflowpro.shared.search.dto.SearchResultsResponse;
import com.taskflowpro.task.domain.entity.Task;
import com.taskflowpro.task.domain.enums.TaskPriority;
import com.taskflowpro.task.domain.enums.TaskStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("SearchService")
class SearchServiceTest {

    @Mock
    private TaskSearchJpaRepository taskSearchRepository;

    @Mock
    private ProjectSearchJpaRepository projectSearchRepository;

    private SearchService searchService;

    @BeforeEach
    void setUp() {
        searchService = new SearchService(taskSearchRepository, projectSearchRepository);
    }

    @Nested
    @DisplayName("search")
    class Search {

        @Test
        @DisplayName("retorna tarefas e projetos correspondentes ao termo buscado")
        void deveRetornarTarefasEProjetosCorrespondentes() {
            UUID orgId = UUID.randomUUID();
            UUID projectId = UUID.randomUUID();
            Task task = Task.builder().id(UUID.randomUUID()).title("Corrigir bug de login")
                .status(TaskStatus.TODO).priority(TaskPriority.HIGH).projectId(projectId).build();
            Project project = Project.builder().id(projectId).organizationId(orgId)
                .name("Projeto Login").slug("projeto-login").build();

            when(taskSearchRepository.searchByOrg(eq(orgId), eq("%login%"), any(Pageable.class)))
                .thenReturn(List.of(task));
            when(projectSearchRepository.searchByOrg(eq(orgId), eq("%login%"), any(Pageable.class)))
                .thenReturn(List.of(project));

            SearchResultsResponse response = searchService.search(orgId.toString(), "login", 0, 10);

            assertThat(response.total()).isEqualTo(2);
            assertThat(response.tasks()).hasSize(1);
            assertThat(response.tasks().get(0).title()).isEqualTo("Corrigir bug de login");
            assertThat(response.projects()).hasSize(1);
            assertThat(response.projects().get(0).name()).isEqualTo("Projeto Login");
        }

        @Test
        @DisplayName("normaliza a query para minúsculas ao montar o padrão de busca")
        void deveNormalizarQueryParaMinusculas() {
            UUID orgId = UUID.randomUUID();
            when(taskSearchRepository.searchByOrg(eq(orgId), eq("%bug%"), any(Pageable.class)))
                .thenReturn(List.of());
            when(projectSearchRepository.searchByOrg(eq(orgId), eq("%bug%"), any(Pageable.class)))
                .thenReturn(List.of());

            searchService.search(orgId.toString(), "BUG", 0, 10);

            org.mockito.Mockito.verify(taskSearchRepository).searchByOrg(eq(orgId), eq("%bug%"), any());
        }

        @Test
        @DisplayName("limita o tamanho da página ao máximo de 10 resultados por tipo")
        void deveLimitarTamanhoDaPagina() {
            UUID orgId = UUID.randomUUID();
            when(taskSearchRepository.searchByOrg(any(), any(), any())).thenReturn(List.of());
            when(projectSearchRepository.searchByOrg(any(), any(), any())).thenReturn(List.of());

            searchService.search(orgId.toString(), "termo", 0, 100);

            org.mockito.Mockito.verify(taskSearchRepository).searchByOrg(
                eq(orgId), eq("%termo%"), eq(org.springframework.data.domain.PageRequest.of(0, 10)));
        }

        @Test
        @DisplayName("retorna resultado vazio quando nada corresponde à busca")
        void deveRetornarVazioQuandoNadaCorresponde() {
            UUID orgId = UUID.randomUUID();
            when(taskSearchRepository.searchByOrg(any(), any(), any())).thenReturn(List.of());
            when(projectSearchRepository.searchByOrg(any(), any(), any())).thenReturn(List.of());

            SearchResultsResponse response = searchService.search(orgId.toString(), "inexistente", 0, 10);

            assertThat(response.total()).isZero();
            assertThat(response.tasks()).isEmpty();
            assertThat(response.projects()).isEmpty();
        }
    }
}
