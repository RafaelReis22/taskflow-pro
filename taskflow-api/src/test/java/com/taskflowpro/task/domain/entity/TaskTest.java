package com.taskflowpro.task.domain.entity;

import com.taskflowpro.task.domain.enums.TaskPriority;
import com.taskflowpro.task.domain.enums.TaskStatus;
import com.taskflowpro.user.domain.entity.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Task")
class TaskTest {

    @Nested
    @DisplayName("isDeleted")
    class IsDeleted {

        @Test
        @DisplayName("retorna true quando deletedAt está preenchido")
        void retornaTrueQuandoDeletedAtPreenchido() {
            Task task = Task.builder().deletedAt(Instant.now()).build();

            assertThat(task.isDeleted()).isTrue();
        }

        @Test
        @DisplayName("retorna false quando deletedAt é nulo")
        void retornaFalseQuandoDeletedAtNulo() {
            Task task = Task.builder().build();

            assertThat(task.isDeleted()).isFalse();
        }
    }

    @Nested
    @DisplayName("isAssignedTo")
    class IsAssignedTo {

        @Test
        @DisplayName("retorna true quando o assignee é o usuário informado")
        void retornaTrueQuandoAssigneeEhOUsuario() {
            UUID userId = UUID.randomUUID();
            User assignee = User.builder().id(userId).build();
            Task task = Task.builder().assignee(assignee).build();

            assertThat(task.isAssignedTo(userId)).isTrue();
        }

        @Test
        @DisplayName("retorna false quando o assignee é outro usuário")
        void retornaFalseQuandoAssigneeEhOutroUsuario() {
            User assignee = User.builder().id(UUID.randomUUID()).build();
            Task task = Task.builder().assignee(assignee).build();

            assertThat(task.isAssignedTo(UUID.randomUUID())).isFalse();
        }

        @Test
        @DisplayName("retorna false quando não há assignee")
        void retornaFalseQuandoNaoHaAssignee() {
            Task task = Task.builder().build();

            assertThat(task.isAssignedTo(UUID.randomUUID())).isFalse();
        }
    }

    @Nested
    @DisplayName("isReportedBy")
    class IsReportedBy {

        @Test
        @DisplayName("retorna true quando reporterId é o usuário informado")
        void retornaTrueQuandoReporterEhOUsuario() {
            UUID reporterId = UUID.randomUUID();
            Task task = Task.builder().reporterId(reporterId).build();

            assertThat(task.isReportedBy(reporterId)).isTrue();
        }

        @Test
        @DisplayName("retorna false quando reporterId é outro usuário")
        void retornaFalseQuandoReporterEhOutroUsuario() {
            Task task = Task.builder().reporterId(UUID.randomUUID()).build();

            assertThat(task.isReportedBy(UUID.randomUUID())).isFalse();
        }
    }

    @Nested
    @DisplayName("prePersist")
    class PrePersist {

        @Test
        @DisplayName("preenche status, priority e position com defaults quando nulos")
        void preenchePadroesQuandoNulos() {
            Task task = Task.builder().build();

            ReflectionTestUtils.invokeMethod(task, "prePersist");

            assertThat(task.getStatus()).isEqualTo(TaskStatus.TODO);
            assertThat(task.getPriority()).isEqualTo(TaskPriority.NONE);
            assertThat(task.getPosition()).isEqualTo(0);
            assertThat(task.getCreatedAt()).isNotNull();
            assertThat(task.getUpdatedAt()).isNotNull();
        }

        @Test
        @DisplayName("preserva status, priority e position quando já informados")
        void preservaValoresQuandoJaInformados() {
            Task task = Task.builder()
                .status(TaskStatus.IN_PROGRESS)
                .priority(TaskPriority.HIGH)
                .position(5)
                .build();

            ReflectionTestUtils.invokeMethod(task, "prePersist");

            assertThat(task.getStatus()).isEqualTo(TaskStatus.IN_PROGRESS);
            assertThat(task.getPriority()).isEqualTo(TaskPriority.HIGH);
            assertThat(task.getPosition()).isEqualTo(5);
        }
    }

    @Nested
    @DisplayName("preUpdate")
    class PreUpdate {

        @Test
        @DisplayName("atualiza updatedAt")
        void atualizaUpdatedAt() {
            Task task = Task.builder().updatedAt(Instant.EPOCH).build();

            ReflectionTestUtils.invokeMethod(task, "preUpdate");

            assertThat(task.getUpdatedAt()).isAfter(Instant.EPOCH);
        }
    }
}
