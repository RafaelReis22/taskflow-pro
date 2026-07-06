package com.taskflowpro.user.infrastructure.security;

import com.taskflowpro.user.application.port.out.UserRepositoryPort;
import com.taskflowpro.user.domain.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("UserDetailsServiceImpl")
class UserDetailsServiceImplTest {

    @Mock
    private UserRepositoryPort userRepository;

    private UserDetailsServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new UserDetailsServiceImpl(userRepository);
    }

    @Nested
    @DisplayName("loadUserByUsername")
    class LoadUserByUsername {

        @Test
        @DisplayName("normaliza o e-mail e retorna o UserPrincipal correspondente")
        void deveNormalizarEmailERetornarPrincipal() {
            User user = User.builder().id(UUID.randomUUID()).email("Dest@Test.com").build();
            when(userRepository.findByEmailNormalized("dest@test.com")).thenReturn(Optional.of(user));

            UserDetails details = service.loadUserByUsername("  Dest@Test.com  ");

            assertThat(details).isInstanceOf(UserPrincipal.class);
            assertThat(((UserPrincipal) details).user()).isEqualTo(user);
        }

        @Test
        @DisplayName("lança exceção quando usuário não é encontrado")
        void deveLancarExcecaoQuandoUsuarioNaoEncontrado() {
            when(userRepository.findByEmailNormalized("ausente@test.com")).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.loadUserByUsername("ausente@test.com"))
                .isInstanceOf(UsernameNotFoundException.class)
                .hasMessageContaining("ausente@test.com");
        }
    }
}
