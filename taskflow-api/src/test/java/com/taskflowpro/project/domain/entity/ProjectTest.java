package com.taskflowpro.project.domain.entity;

import com.taskflowpro.project.domain.enums.ProjectStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Project")
class ProjectTest {

    @Nested
    @DisplayName("isDeleted")
    class IsDeleted {

        @Test
        @DisplayName("retorna true quando deletedAt está preenchido")
        void retornaTrueQuandoDeletedAtPreenchido() {
            Project project = Project.builder().deletedAt(Instant.now()).build();

            assertThat(project.isDeleted()).isTrue();
        }

        @Test
        @DisplayName("retorna false quando deletedAt é nulo")
        void retornaFalseQuandoDeletedAtNulo() {
            Project project = Project.builder().build();

            assertThat(project.isDeleted()).isFalse();
        }
    }

    @Nested
    @DisplayName("isOwner")
    class IsOwner {

        @Test
        @DisplayName("retorna true quando ownerId é o usuário informado")
        void retornaTrueQuandoOwnerEhOUsuario() {
            UUID ownerId = UUID.randomUUID();
            Project project = Project.builder().ownerId(ownerId).build();

            assertThat(project.isOwner(ownerId)).isTrue();
        }

        @Test
        @DisplayName("retorna false quando ownerId é outro usuário")
        void retornaFalseQuandoOwnerEhOutroUsuario() {
            Project project = Project.builder().ownerId(UUID.randomUUID()).build();

            assertThat(project.isOwner(UUID.randomUUID())).isFalse();
        }
    }

    @Nested
    @DisplayName("isActive")
    class IsActive {

        @Test
        @DisplayName("retorna true quando status é ACTIVE")
        void retornaTrueQuandoStatusAtivo() {
            Project project = Project.builder().status(ProjectStatus.ACTIVE).build();

            assertThat(project.isActive()).isTrue();
        }

        @Test
        @DisplayName("retorna false quando status não é ACTIVE")
        void retornaFalseQuandoStatusNaoAtivo() {
            Project project = Project.builder().status(ProjectStatus.ARCHIVED).build();

            assertThat(project.isActive()).isFalse();
        }
    }

    @Nested
    @DisplayName("onCreate")
    class OnCreate {

        @Test
        @DisplayName("preenche createdAt e updatedAt com o mesmo instante")
        void preencheTimestampsDeCriacao() {
            Project project = Project.builder().build();

            ReflectionTestUtils.invokeMethod(project, "onCreate");

            assertThat(project.getCreatedAt()).isNotNull();
            assertThat(project.getUpdatedAt()).isEqualTo(project.getCreatedAt());
        }
    }

    @Nested
    @DisplayName("onUpdate")
    class OnUpdate {

        @Test
        @DisplayName("atualiza updatedAt")
        void atualizaUpdatedAt() {
            Project project = Project.builder().updatedAt(Instant.EPOCH).build();

            ReflectionTestUtils.invokeMethod(project, "onUpdate");

            assertThat(project.getUpdatedAt()).isAfter(Instant.EPOCH);
        }
    }
}
