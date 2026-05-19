package com.taskflowpro.user.application.dto.response;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record UserDataExportResponse(
        PerfilData perfil,
        List<OrganizacaoData> organizacoes,
        Instant geradoEm) {

    public UserDataExportResponse {
        organizacoes = List.copyOf(organizacoes);
    }

    public record PerfilData(
            UUID id,
            String email,
            String firstName,
            String lastName,
            String avatarUrl,
            Instant createdAt,
            Instant lastLoginAt) {}

    public record OrganizacaoData(
            UUID id,
            String nome,
            String slug,
            String papel,
            Instant ingressouEm) {}
}
