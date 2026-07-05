package com.taskflowpro.organization.domain.entity;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Organization")
class OrganizationTest {

    @Nested
    @DisplayName("onCreate")
    class OnCreate {

        @Test
        @DisplayName("preenche createdAt e updatedAt com o mesmo instante")
        void preencheCreatedAtEUpdatedAt() {
            Organization organization = Organization.builder().build();

            ReflectionTestUtils.invokeMethod(organization, "onCreate");

            assertThat(organization.getCreatedAt()).isNotNull();
            assertThat(organization.getUpdatedAt()).isEqualTo(organization.getCreatedAt());
        }
    }

    @Nested
    @DisplayName("onUpdate")
    class OnUpdate {

        @Test
        @DisplayName("atualiza updatedAt")
        void atualizaUpdatedAt() {
            Organization organization = Organization.builder().updatedAt(Instant.EPOCH).build();

            ReflectionTestUtils.invokeMethod(organization, "onUpdate");

            assertThat(organization.getUpdatedAt()).isAfter(Instant.EPOCH);
        }
    }

    @Nested
    @DisplayName("isDeleted")
    class IsDeleted {

        @Test
        @DisplayName("retorna true quando deletedAt está preenchido")
        void retornaTrueQuandoDeletedAtPreenchido() {
            Organization organization = Organization.builder().deletedAt(Instant.now()).build();

            assertThat(organization.isDeleted()).isTrue();
        }

        @Test
        @DisplayName("retorna false quando deletedAt é nulo")
        void retornaFalseQuandoDeletedAtNulo() {
            Organization organization = Organization.builder().build();

            assertThat(organization.isDeleted()).isFalse();
        }
    }

    @Nested
    @DisplayName("isOwner")
    class IsOwner {

        @Test
        @DisplayName("retorna true quando o usuário informado é o owner")
        void retornaTrueQuandoUsuarioEhOwner() {
            UUID ownerId = UUID.randomUUID();
            Organization organization = Organization.builder().ownerId(ownerId).build();

            assertThat(organization.isOwner(ownerId)).isTrue();
        }

        @Test
        @DisplayName("retorna false quando o usuário informado não é o owner")
        void retornaFalseQuandoUsuarioNaoEhOwner() {
            Organization organization = Organization.builder().ownerId(UUID.randomUUID()).build();

            assertThat(organization.isOwner(UUID.randomUUID())).isFalse();
        }
    }
}
