package com.taskflowpro.user.presentation;

import com.taskflowpro.user.application.service.UserProfileService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/users/{userId}/avatar")
@RequiredArgsConstructor
@Tag(name = "Perfil", description = "Foto de perfil de qualquer usuário autenticado")
public class UserAvatarController {

    private final UserProfileService userProfileService;

    @GetMapping
    @Operation(summary = "Serve a foto de perfil de um usuário")
    public ResponseEntity<InputStreamResource> getAvatar(@PathVariable UUID userId) {
        UserProfileService.AvatarContent avatar = userProfileService.getAvatarStream(userId);
        HttpHeaders headers = new HttpHeaders();
        headers.setCacheControl("private, max-age=3600");
        return ResponseEntity.ok()
            .headers(headers)
            .contentType(MediaType.parseMediaType(avatar.mimeType()))
            .body(new InputStreamResource(avatar.stream()));
    }
}
