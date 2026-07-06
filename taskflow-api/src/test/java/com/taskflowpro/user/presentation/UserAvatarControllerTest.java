package com.taskflowpro.user.presentation;

import com.taskflowpro.user.application.service.UserProfileService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.ResponseEntity;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("UserAvatarController")
class UserAvatarControllerTest {

    @Mock
    private UserProfileService userProfileService;

    private UserAvatarController controller;

    @BeforeEach
    void setUp() {
        controller = new UserAvatarController(userProfileService);
    }

    @Nested
    @DisplayName("getAvatar")
    class GetAvatar {

        @Test
        @DisplayName("retorna o stream da foto com content-type e cache configurados")
        void deveRetornarStreamComContentTypeECache() {
            UUID userId = UUID.randomUUID();
            InputStream stream = new ByteArrayInputStream("dados".getBytes());
            when(userProfileService.getAvatarStream(userId))
                .thenReturn(new UserProfileService.AvatarContent(stream, "image/png"));

            ResponseEntity<InputStreamResource> response = controller.getAvatar(userId);

            assertThat(response.getStatusCode().is2xxSuccessful()).isTrue();
            assertThat(response.getHeaders().getContentType().toString()).isEqualTo("image/png");
            assertThat(response.getHeaders().getCacheControl()).isEqualTo("private, max-age=3600");
        }
    }
}
