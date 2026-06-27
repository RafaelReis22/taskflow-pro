package com.taskflowpro.user.application.service;

import com.taskflowpro.attachment.application.port.out.AttachmentStoragePort;
import com.taskflowpro.shared.exception.BusinessException;
import com.taskflowpro.shared.exception.ResourceNotFoundException;
import com.taskflowpro.user.application.dto.request.ChangePasswordRequest;
import com.taskflowpro.user.application.dto.request.UpdateProfileRequest;
import com.taskflowpro.user.application.dto.response.UserProfileResponse;
import com.taskflowpro.user.application.port.out.UserRepositoryPort;
import com.taskflowpro.user.domain.entity.User;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserProfileService {

    private static final long MAX_AVATAR_BYTES = 5L * 1024 * 1024;
    private static final List<String> ALLOWED_AVATAR_TYPES =
        List.of("image/jpeg", "image/png", "image/webp", "image/gif");

    private final UserRepositoryPort userRepository;
    private final AttachmentStoragePort storagePort;
    private final PasswordEncoder passwordEncoder;

    @Transactional(readOnly = true)
    public UserProfileResponse getProfile(UUID userId) {
        User user = findUser(userId);
        return UserProfileResponse.from(user);
    }

    @Transactional
    public UserProfileResponse updateProfile(UUID userId, UpdateProfileRequest request) {
        User user = findUser(userId);
        user.setFirstName(request.firstName().strip());
        user.setLastName(request.lastName().strip());
        return UserProfileResponse.from(userRepository.save(user));
    }

    @Transactional
    public UserProfileResponse updateAvatar(UUID userId, MultipartFile file) {
        User user = findUser(userId);
        validateAvatar(file);

        String previousKey = user.getAvatarUrl();
        String storageKey = "avatars/" + userId + "/" + UUID.randomUUID() + extensionOf(file);

        try (InputStream stream = file.getInputStream()) {
            storagePort.store(storageKey, stream, file.getSize(), file.getContentType());
        } catch (IOException e) {
            throw new BusinessException("Falha ao armazenar a foto: " + e.getMessage(),
                HttpStatus.INTERNAL_SERVER_ERROR);
        }

        user.setAvatarUrl(storageKey);
        UserProfileResponse response = UserProfileResponse.from(userRepository.save(user));

        if (previousKey != null && !previousKey.isBlank()) {
            storagePort.delete(previousKey);
        }

        return response;
    }

    @Transactional(readOnly = true)
    public AvatarContent getAvatarStream(UUID userId) {
        User user = findUser(userId);
        String storageKey = user.getAvatarUrl();
        if (storageKey == null || storageKey.isBlank()) {
            throw new ResourceNotFoundException("Usuário não tem foto de perfil");
        }
        return new AvatarContent(storagePort.retrieve(storageKey), mimeTypeFromKey(storageKey));
    }

    // AttachmentStoragePort só devolve bytes — o content-type original não
    // é persistido em lugar nenhum, então é inferido pela extensão salva na
    // storage key. Sem isso, o navegador recebe application/octet-stream e
    // se recusa a decodificar como imagem numa tag <img>.
    private String mimeTypeFromKey(String storageKey) {
        String lower = storageKey.toLowerCase();
        if (lower.endsWith(".png")) {
            return "image/png";
        }
        if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) {
            return "image/jpeg";
        }
        if (lower.endsWith(".webp")) {
            return "image/webp";
        }
        if (lower.endsWith(".gif")) {
            return "image/gif";
        }
        return "application/octet-stream";
    }

    public record AvatarContent(InputStream stream, String mimeType) {}

    private void validateAvatar(MultipartFile file) {
        if (file.isEmpty()) {
            throw new BusinessException("Arquivo vazio", HttpStatus.BAD_REQUEST);
        }
        if (file.getSize() > MAX_AVATAR_BYTES) {
            throw new BusinessException(
                "A foto deve ter no máximo " + (MAX_AVATAR_BYTES / 1024 / 1024) + " MB",
                HttpStatus.BAD_REQUEST);
        }
        if (!ALLOWED_AVATAR_TYPES.contains(file.getContentType())) {
            throw new BusinessException(
                "Formato não suportado. Use JPEG, PNG, WEBP ou GIF.", HttpStatus.BAD_REQUEST);
        }
    }

    private String extensionOf(MultipartFile file) {
        String name = file.getOriginalFilename();
        if (name != null && name.contains(".")) {
            return name.substring(name.lastIndexOf('.'));
        }
        return "";
    }

    @Transactional
    public void changePassword(UUID userId, ChangePasswordRequest request) {
        User user = findUser(userId);

        if (user.getPasswordHash() == null) {
            throw new BusinessException(
                "Conta OAuth — use o provedor de identidade para alterar a senha",
                HttpStatus.BAD_REQUEST);
        }

        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new BusinessException("Senha atual incorreta", HttpStatus.BAD_REQUEST);
        }

        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);
        log.info("Senha alterada para userId={}", userId);
    }

    private User findUser(UUID userId) {
        return userRepository.findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("Usuário não encontrado"));
    }
}
