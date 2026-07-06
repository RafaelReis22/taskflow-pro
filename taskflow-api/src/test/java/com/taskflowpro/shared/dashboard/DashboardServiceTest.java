package com.taskflowpro.shared.dashboard;

import com.taskflowpro.organization.application.port.out.OrganizationMemberRepositoryPort;
import com.taskflowpro.organization.domain.entity.Organization;
import com.taskflowpro.organization.domain.entity.OrganizationMember;
import com.taskflowpro.task.domain.entity.Task;
import com.taskflowpro.task.domain.enums.TaskPriority;
import com.taskflowpro.task.domain.enums.TaskStatus;
import com.taskflowpro.task.infrastructure.persistence.TaskJpaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("DashboardService")
class DashboardServiceTest {

    @Mock
    private OrganizationMemberRepositoryPort orgMemberRepository;

    @Mock
    private TaskJpaRepository taskRepository;

    @Mock
    private JdbcTemplate jdbcTemplate;

    private DashboardService dashboardService;

    @BeforeEach
    void setUp() {
        dashboardService = new DashboardService(orgMemberRepository, taskRepository, jdbcTemplate);
    }

    private OrganizationMember membershipFor(UUID orgId) {
        Organization org = Organization.builder().id(orgId).name("Org Teste").build();
        return OrganizationMember.builder().organization(org).build();
    }

    @Nested
    @DisplayName("buildSummary")
    class BuildSummary {

        @Test
        @DisplayName("retorna resumo zerado quando usuário não pertence a nenhuma organização")
        void deveRetornarResumoZeradoSemOrganizacoes() {
            UUID userId = UUID.randomUUID();
            when(orgMemberRepository.findAllByUserId(userId)).thenReturn(List.of());

            DashboardSummaryResponse response = dashboardService.buildSummary(userId);

            assertThat(response.openTasksToday()).isZero();
            assertThat(response.overdueTasks()).isZero();
            assertThat(response.activeProjects()).isZero();
            assertThat(response.teamMembers()).isZero();
            assertThat(response.myTasksToday()).isEmpty();
            assertThat(response.recentActivity()).isEmpty();
        }

        @Test
        @DisplayName("calcula contadores de tarefas do dia, atrasadas e membros da equipe")
        void deveCalcularContadoresCorretamente() {
            UUID userId = UUID.randomUUID();
            UUID orgId = UUID.randomUUID();
            UUID projectId = UUID.randomUUID();
            LocalDate hoje = LocalDate.now();

            when(orgMemberRepository.findAllByUserId(userId)).thenReturn(List.of(membershipFor(orgId)));
            when(orgMemberRepository.countByOrganizationId(orgId)).thenReturn(7);
            when(jdbcTemplate.queryForObject(anyString(), eq(Long.class), eq(orgId))).thenReturn(3L);
            when(jdbcTemplate.queryForList(anyString(), eq(UUID.class), eq(orgId)))
                .thenReturn(List.of(projectId));

            Task tarefaHojeAberta = Task.builder()
                .id(UUID.randomUUID()).title("Tarefa hoje").status(TaskStatus.TODO)
                .priority(TaskPriority.HIGH).dueDate(hoje).build();
            Task tarefaAtrasada = Task.builder()
                .id(UUID.randomUUID()).title("Tarefa atrasada").status(TaskStatus.IN_PROGRESS)
                .priority(TaskPriority.URGENT).dueDate(hoje.minusDays(2)).build();
            Task tarefaConcluidaHoje = Task.builder()
                .id(UUID.randomUUID()).title("Tarefa concluída").status(TaskStatus.DONE)
                .priority(TaskPriority.LOW).dueDate(hoje).build();
            Task tarefaSemPrazo = Task.builder()
                .id(UUID.randomUUID()).title("Sem prazo").status(TaskStatus.TODO)
                .priority(TaskPriority.NONE).dueDate(null).build();

            when(taskRepository.findAllByProjectIdAndAssigneeId(projectId, userId))
                .thenReturn(List.of(tarefaHojeAberta, tarefaAtrasada, tarefaConcluidaHoje, tarefaSemPrazo));
            when(jdbcTemplate.query(anyString(), any(RowMapper.class), eq(userId), eq(10)))
                .thenReturn(List.of());

            DashboardSummaryResponse response = dashboardService.buildSummary(userId);

            assertThat(response.openTasksToday()).isEqualTo(1);
            assertThat(response.overdueTasks()).isEqualTo(1);
            assertThat(response.activeProjects()).isEqualTo(3);
            assertThat(response.teamMembers()).isEqualTo(7);
            assertThat(response.myTasksToday()).hasSize(1);
            assertThat(response.myTasksToday().get(0).title()).isEqualTo("Tarefa hoje");
        }

        @Test
        @DisplayName("limita myTasksToday a 5 itens mesmo com mais tarefas vencendo hoje")
        void deveLimitarMyTasksTodayA5Itens() {
            UUID userId = UUID.randomUUID();
            UUID orgId = UUID.randomUUID();
            UUID projectId = UUID.randomUUID();
            LocalDate hoje = LocalDate.now();

            when(orgMemberRepository.findAllByUserId(userId)).thenReturn(List.of(membershipFor(orgId)));
            when(orgMemberRepository.countByOrganizationId(orgId)).thenReturn(1);
            when(jdbcTemplate.queryForObject(anyString(), eq(Long.class), eq(orgId))).thenReturn(0L);
            when(jdbcTemplate.queryForList(anyString(), eq(UUID.class), eq(orgId)))
                .thenReturn(List.of(projectId));

            List<Task> tarefas = java.util.stream.IntStream.range(0, 8)
                .mapToObj(i -> Task.builder()
                    .id(UUID.randomUUID()).title("Tarefa " + i).status(TaskStatus.TODO)
                    .priority(TaskPriority.MEDIUM).dueDate(hoje).build())
                .toList();
            when(taskRepository.findAllByProjectIdAndAssigneeId(projectId, userId)).thenReturn(tarefas);
            when(jdbcTemplate.query(anyString(), any(RowMapper.class), eq(userId), eq(10)))
                .thenReturn(List.of());

            DashboardSummaryResponse response = dashboardService.buildSummary(userId);

            assertThat(response.openTasksToday()).isEqualTo(8);
            assertThat(response.myTasksToday()).hasSize(5);
        }

        @Test
        @DisplayName("usa a primeira organização quando o usuário pertence a várias")
        void deveUsarPrimeiraOrganizacaoQuandoHaVarias() {
            UUID userId = UUID.randomUUID();
            UUID orgId1 = UUID.randomUUID();
            UUID orgId2 = UUID.randomUUID();

            when(orgMemberRepository.findAllByUserId(userId))
                .thenReturn(List.of(membershipFor(orgId1), membershipFor(orgId2)));
            when(orgMemberRepository.countByOrganizationId(orgId1)).thenReturn(2);
            when(jdbcTemplate.queryForObject(anyString(), eq(Long.class), eq(orgId1))).thenReturn(1L);
            when(jdbcTemplate.queryForList(anyString(), eq(UUID.class), eq(orgId1))).thenReturn(List.of());
            when(jdbcTemplate.query(anyString(), any(RowMapper.class), eq(userId), eq(10)))
                .thenReturn(List.of());

            DashboardSummaryResponse response = dashboardService.buildSummary(userId);

            assertThat(response.activeProjects()).isEqualTo(1);
            assertThat(response.teamMembers()).isEqualTo(2);
        }

        @Test
        @DisplayName("retorna zero projetos ativos quando a query de contagem falha")
        void deveRetornarZeroProjetosQuandoContagemFalha() {
            UUID userId = UUID.randomUUID();
            UUID orgId = UUID.randomUUID();

            when(orgMemberRepository.findAllByUserId(userId)).thenReturn(List.of(membershipFor(orgId)));
            when(orgMemberRepository.countByOrganizationId(orgId)).thenReturn(0);
            when(jdbcTemplate.queryForObject(anyString(), eq(Long.class), eq(orgId)))
                .thenThrow(new org.springframework.dao.DataAccessResourceFailureException("indisponível"));
            when(jdbcTemplate.queryForList(anyString(), eq(UUID.class), eq(orgId)))
                .thenReturn(List.of());
            when(jdbcTemplate.query(anyString(), any(RowMapper.class), eq(userId), eq(10)))
                .thenReturn(List.of());

            DashboardSummaryResponse response = dashboardService.buildSummary(userId);

            assertThat(response.activeProjects()).isZero();
        }

        @Test
        @DisplayName("retorna lista vazia de projetos quando a busca de ids falha")
        void deveRetornarListaVaziaQuandoBuscaDeProjetosFalha() {
            UUID userId = UUID.randomUUID();
            UUID orgId = UUID.randomUUID();

            when(orgMemberRepository.findAllByUserId(userId)).thenReturn(List.of(membershipFor(orgId)));
            when(orgMemberRepository.countByOrganizationId(orgId)).thenReturn(0);
            when(jdbcTemplate.queryForObject(anyString(), eq(Long.class), eq(orgId))).thenReturn(0L);
            when(jdbcTemplate.queryForList(anyString(), eq(UUID.class), eq(orgId)))
                .thenThrow(new org.springframework.dao.DataAccessResourceFailureException("indisponível"));
            when(jdbcTemplate.query(anyString(), any(RowMapper.class), eq(userId), eq(10)))
                .thenReturn(List.of());

            DashboardSummaryResponse response = dashboardService.buildSummary(userId);

            assertThat(response.myTasksToday()).isEmpty();
            assertThat(response.openTasksToday()).isZero();
        }

        @Test
        @DisplayName("retorna lista vazia de atividades quando a query de auditoria falha")
        void deveRetornarListaVaziaQuandoAtividadeFalha() {
            UUID userId = UUID.randomUUID();
            UUID orgId = UUID.randomUUID();

            when(orgMemberRepository.findAllByUserId(userId)).thenReturn(List.of(membershipFor(orgId)));
            when(orgMemberRepository.countByOrganizationId(orgId)).thenReturn(0);
            when(jdbcTemplate.queryForObject(anyString(), eq(Long.class), eq(orgId))).thenReturn(0L);
            when(jdbcTemplate.queryForList(anyString(), eq(UUID.class), eq(orgId))).thenReturn(List.of());
            when(jdbcTemplate.query(anyString(), any(RowMapper.class), eq(userId), eq(10)))
                .thenThrow(new org.springframework.dao.DataAccessResourceFailureException("indisponível"));

            DashboardSummaryResponse response = dashboardService.buildSummary(userId);

            assertThat(response.recentActivity()).isEmpty();
        }

        @Test
        @DisplayName("mapeia atividades recentes retornadas pela query de auditoria")
        void deveMapearAtividadesRecentes() throws Exception {
            UUID userId = UUID.randomUUID();
            UUID orgId = UUID.randomUUID();
            UUID activityId = UUID.randomUUID();

            when(orgMemberRepository.findAllByUserId(userId)).thenReturn(List.of(membershipFor(orgId)));
            when(orgMemberRepository.countByOrganizationId(orgId)).thenReturn(0);
            when(jdbcTemplate.queryForObject(anyString(), eq(Long.class), eq(orgId))).thenReturn(0L);
            when(jdbcTemplate.queryForList(anyString(), eq(UUID.class), eq(orgId))).thenReturn(List.of());

            DashboardSummaryResponse.ActivityItem activityItem = new DashboardSummaryResponse.ActivityItem(
                activityId, "CREATE", "TASK", "Tarefa criada", java.time.Instant.now());
            when(jdbcTemplate.query(anyString(), any(RowMapper.class), eq(userId), eq(10)))
                .thenReturn(List.of(activityItem));

            DashboardSummaryResponse response = dashboardService.buildSummary(userId);

            assertThat(response.recentActivity()).hasSize(1);
            assertThat(response.recentActivity().get(0).id()).isEqualTo(activityId);
            assertThat(response.recentActivity().get(0).action()).isEqualTo("CREATE");
        }

        @Test
        @DisplayName("o RowMapper de atividade recente mapeia corretamente as colunas do ResultSet")
        void oRowMapperDeveMapearColunasCorretamente() throws Exception {
            UUID userId = UUID.randomUUID();
            UUID orgId = UUID.randomUUID();
            UUID activityId = UUID.randomUUID();

            when(orgMemberRepository.findAllByUserId(userId)).thenReturn(List.of(membershipFor(orgId)));
            when(orgMemberRepository.countByOrganizationId(orgId)).thenReturn(0);
            when(jdbcTemplate.queryForObject(anyString(), eq(Long.class), eq(orgId))).thenReturn(0L);
            when(jdbcTemplate.queryForList(anyString(), eq(UUID.class), eq(orgId))).thenReturn(List.of());
            when(jdbcTemplate.query(anyString(), any(RowMapper.class), eq(userId), eq(10)))
                .thenAnswer(invocation -> {
                    RowMapper<DashboardSummaryResponse.ActivityItem> mapper = invocation.getArgument(1);
                    java.sql.ResultSet rs = org.mockito.Mockito.mock(java.sql.ResultSet.class);
                    when(rs.getString("id")).thenReturn(activityId.toString());
                    when(rs.getString("action")).thenReturn("UPDATE");
                    when(rs.getString("resource_type")).thenReturn("PROJECT");
                    when(rs.getString("description")).thenReturn("Projeto atualizado");
                    java.sql.Timestamp timestamp = java.sql.Timestamp.from(java.time.Instant.now());
                    when(rs.getTimestamp("created_at")).thenReturn(timestamp);
                    return List.of(mapper.mapRow(rs, 0));
                });

            DashboardSummaryResponse response = dashboardService.buildSummary(userId);

            assertThat(response.recentActivity()).hasSize(1);
            DashboardSummaryResponse.ActivityItem item = response.recentActivity().get(0);
            assertThat(item.id()).isEqualTo(activityId);
            assertThat(item.action()).isEqualTo("UPDATE");
            assertThat(item.entityType()).isEqualTo("PROJECT");
            assertThat(item.description()).isEqualTo("Projeto atualizado");
        }
    }
}
