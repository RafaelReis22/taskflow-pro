package com.taskflowpro.user.application.service;

import com.taskflowpro.organization.infrastructure.persistence.OrganizationMemberJpaRepository;
import com.taskflowpro.shared.exception.BusinessException;
import com.taskflowpro.user.application.dto.response.UserDataExportResponse;
import com.taskflowpro.user.application.port.out.UserRepositoryPort;
import com.taskflowpro.user.domain.entity.User;
import com.taskflowpro.user.domain.enums.UserStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserPrivacyService {

    private final UserRepositoryPort userRepository;
    private final OrganizationMemberJpaRepository orgMemberRepository;

    @Transactional(readOnly = true)
    public UserDataExportResponse exportarDadosPessoais(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException("Usuário não encontrado", HttpStatus.NOT_FOUND));

        List<UserDataExportResponse.OrganizacaoData> organizacoes = orgMemberRepository
                .findAllByUserId(userId)
                .stream()
                .map(m -> new UserDataExportResponse.OrganizacaoData(
                        m.getOrganization().getId(),
                        m.getOrganization().getName(),
                        m.getOrganization().getSlug(),
                        m.getRole().name(),
                        m.getJoinedAt()))
                .toList();

        UserDataExportResponse.PerfilData perfil = new UserDataExportResponse.PerfilData(
                user.getId(),
                user.getEmail(),
                user.getFirstName(),
                user.getLastName(),
                user.getAvatarUrl(),
                user.getCreatedAt(),
                user.getLastLoginAt());

        log.info("Exportação de dados pessoais solicitada: userId={}", userId);
        return new UserDataExportResponse(perfil, organizacoes, Instant.now());
    }

    @Transactional
    public void anonimizarConta(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException("Usuário não encontrado", HttpStatus.NOT_FOUND));

        if (user.getDeletedAt() != null) {
            throw new BusinessException("Conta já foi removida", HttpStatus.CONFLICT);
        }

        String placeholder = "anonymized-" + userId + "@deleted.taskflow.local";

        user.setEmail(placeholder);
        user.setEmailNormalized(placeholder);
        user.setFirstName("Conta");
        user.setLastName("Removida");
        user.setAvatarUrl(null);
        user.setLastLoginIp(null);
        user.setMfaEnabled(false);
        user.setPasswordHash("[REMOVIDO]");
        user.setStatus(UserStatus.DEACTIVATED);
        user.setDeletedAt(Instant.now());

        userRepository.save(user);
        log.info("Conta anonimizada por solicitação LGPD: userId={}", userId);
    }
}
