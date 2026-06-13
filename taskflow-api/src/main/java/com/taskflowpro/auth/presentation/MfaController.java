package com.taskflowpro.auth.presentation;

import com.taskflowpro.auth.application.service.MfaTotpService;
import com.taskflowpro.shared.exception.BusinessException;
import com.taskflowpro.shared.response.ApiResponse;
import com.taskflowpro.user.application.port.out.UserRepositoryPort;
import com.taskflowpro.user.domain.entity.User;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Tag(name = "MFA", description = "Autenticação multifator")
@RestController
@RequestMapping("/api/v1/auth/mfa")
@RequiredArgsConstructor
public class MfaController {

    private static final String ISSUER = "TaskFlow Pro";

    private final MfaTotpService totpService;
    private final UserRepositoryPort userRepository;

    @Operation(summary = "Iniciar configuração MFA")
    @PostMapping("/setup")
    public ResponseEntity<ApiResponse<Map<String, Object>>> setup(Authentication auth) {
        String secret = totpService.generateSecret();
        User user = loadUser(auth);
        String qrCodeUri = totpService.getQrCodeUri(user.getEmail(), secret, ISSUER);
        List<String> backupCodes = totpService.generateBackupCodes();

        return ResponseEntity.ok(ApiResponse.ok(Map.of(
            "secret", secret,
            "qrCodeUri", qrCodeUri,
            "backupCodes", backupCodes
        )));
    }

    @Operation(summary = "Ativar MFA com código TOTP")
    @PostMapping("/enable")
    public ResponseEntity<ApiResponse<Map<String, String>>> enable(
            Authentication auth,
            @Valid @RequestBody MfaCodeRequest request) {

        User user = loadUser(auth);
        if (user.getMfaSecret() == null || !totpService.verify(request.secret(), request.code())) {
            throw new BusinessException("Código inválido ou secret incorreto", HttpStatus.UNPROCESSABLE_ENTITY);
        }

        List<String> backupCodes = totpService.generateBackupCodes();
        user.setMfaEnabled(true);
        user.setMfaSecret(request.secret());
        user.setMfaBackupCodes(totpService.encodeBackupCodes(backupCodes));
        userRepository.save(user);

        return ResponseEntity.ok(ApiResponse.ok(Map.of("message", "MFA ativado com sucesso")));
    }

    @Operation(summary = "Desativar MFA")
    @PostMapping("/disable")
    public ResponseEntity<ApiResponse<Map<String, String>>> disable(
            Authentication auth,
            @Valid @RequestBody MfaDisableRequest request) {

        User user = loadUser(auth);
        if (!user.isMfaEnabled()) {
            throw new BusinessException("MFA não está ativado", HttpStatus.UNPROCESSABLE_ENTITY);
        }

        boolean validCode = request.code() != null
            && totpService.verify(user.getMfaSecret(), request.code());
        boolean validBackup = !validCode && request.backupCode() != null
            && useBackupCode(user, request.backupCode());

        if (!validCode && !validBackup) {
            throw new BusinessException("Código inválido", HttpStatus.UNPROCESSABLE_ENTITY);
        }

        user.setMfaEnabled(false);
        user.setMfaSecret(null);
        user.setMfaBackupCodes(null);
        userRepository.save(user);

        return ResponseEntity.ok(ApiResponse.ok(Map.of("message", "MFA desativado")));
    }

    private boolean useBackupCode(User user, String code) {
        List<String> codes = totpService.decodeBackupCodes(user.getMfaBackupCodes());
        if (codes.remove(code)) {
            user.setMfaBackupCodes(totpService.encodeBackupCodes(codes));
            userRepository.save(user);
            return true;
        }
        return false;
    }

    private User loadUser(Authentication auth) {
        String userId = (String) auth.getPrincipal();
        return userRepository.findById(UUID.fromString(userId))
            .orElseThrow(() -> new BusinessException("Usuário não encontrado", HttpStatus.NOT_FOUND));
    }

    public record MfaCodeRequest(@NotNull String secret, @NotNull Integer code) {}

    public record MfaDisableRequest(Integer code, String backupCode) {}
}
