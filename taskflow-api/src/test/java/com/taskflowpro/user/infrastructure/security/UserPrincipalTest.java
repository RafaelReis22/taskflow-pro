package com.taskflowpro.user.infrastructure.security;

import com.taskflowpro.user.domain.entity.User;
import com.taskflowpro.user.domain.enums.UserStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("UserPrincipal")
class UserPrincipalTest {

    @Nested
    @DisplayName("getAuthorities")
    class GetAuthorities {

        @Test
        @DisplayName("retorna ROLE_USER para usuário comum")
        void deveRetornarRoleUserParaUsuarioComum() {
            User user = User.builder().email("user@test.com").isSystemAdmin(false).build();
            UserPrincipal principal = new UserPrincipal(user);

            assertThat(principal.getAuthorities()).extracting(Object::toString).containsExactly("ROLE_USER");
        }

        @Test
        @DisplayName("retorna ROLE_SYSTEM_ADMIN para administrador do sistema")
        void deveRetornarRoleSystemAdminParaAdmin() {
            User user = User.builder().email("admin@test.com").isSystemAdmin(true).build();
            UserPrincipal principal = new UserPrincipal(user);

            assertThat(principal.getAuthorities()).extracting(Object::toString)
                .containsExactly("ROLE_SYSTEM_ADMIN");
        }
    }

    @Nested
    @DisplayName("propriedades do UserDetails")
    class Propriedades {

        @Test
        @DisplayName("expõe password, username e status a partir do usuário")
        void deveExporPasswordUsernameEStatus() {
            User user = User.builder().email("user@test.com").passwordHash("$2a$hash")
                .status(UserStatus.ACTIVE).build();
            UserPrincipal principal = new UserPrincipal(user);

            assertThat(principal.getPassword()).isEqualTo("$2a$hash");
            assertThat(principal.getUsername()).isEqualTo("user@test.com");
            assertThat(principal.isEnabled()).isTrue();
            assertThat(principal.isCredentialsNonExpired()).isTrue();
        }

        @Test
        @DisplayName("isEnabled retorna false quando usuário não está ACTIVE")
        void deveRetornarFalseQuandoNaoAtivo() {
            User user = User.builder().email("user@test.com").status(UserStatus.PENDING_VERIFICATION).build();
            UserPrincipal principal = new UserPrincipal(user);

            assertThat(principal.isEnabled()).isFalse();
        }

        @Test
        @DisplayName("isAccountNonExpired retorna false quando o usuário foi excluído")
        void deveRetornarFalseQuandoExcluido() {
            User user = User.builder().email("user@test.com").deletedAt(Instant.now()).build();
            UserPrincipal principal = new UserPrincipal(user);

            assertThat(principal.isAccountNonExpired()).isFalse();
        }

        @Test
        @DisplayName("isAccountNonExpired retorna true quando o usuário não foi excluído")
        void deveRetornarTrueQuandoNaoExcluido() {
            User user = User.builder().email("user@test.com").build();
            UserPrincipal principal = new UserPrincipal(user);

            assertThat(principal.isAccountNonExpired()).isTrue();
        }

        @Test
        @DisplayName("isAccountNonLocked retorna false quando o usuário está bloqueado")
        void deveRetornarFalseQuandoBloqueado() {
            User user = User.builder().email("user@test.com")
                .lockedUntil(Instant.now().plus(10, ChronoUnit.MINUTES)).build();
            UserPrincipal principal = new UserPrincipal(user);

            assertThat(principal.isAccountNonLocked()).isFalse();
        }

        @Test
        @DisplayName("isAccountNonLocked retorna true quando o usuário não está bloqueado")
        void deveRetornarTrueQuandoNaoBloqueado() {
            User user = User.builder().email("user@test.com").build();
            UserPrincipal principal = new UserPrincipal(user);

            assertThat(principal.isAccountNonLocked()).isTrue();
        }
    }
}
