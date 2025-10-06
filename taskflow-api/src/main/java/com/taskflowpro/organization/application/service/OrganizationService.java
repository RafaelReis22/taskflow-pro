package com.taskflowpro.organization.application.service;

import com.taskflowpro.organization.application.dto.request.CreateOrganizationRequest;
import com.taskflowpro.organization.application.dto.request.UpdateOrganizationRequest;
import com.taskflowpro.organization.application.dto.response.OrganizationResponse;
import com.taskflowpro.organization.application.port.out.OrganizationMemberRepositoryPort;
import com.taskflowpro.organization.application.port.out.OrganizationRepositoryPort;
import com.taskflowpro.organization.domain.entity.Organization;
import com.taskflowpro.organization.domain.entity.OrganizationMember;
import com.taskflowpro.organization.domain.enums.OrganizationMemberRole;
import com.taskflowpro.shared.exception.BusinessException;
import com.taskflowpro.shared.exception.ResourceNotFoundException;
import com.taskflowpro.user.application.port.out.UserRepositoryPort;
import com.taskflowpro.user.domain.entity.User;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrganizationService {

    private final OrganizationRepositoryPort organizationRepository;
    private final OrganizationMemberRepositoryPort memberRepository;
    private final UserRepositoryPort userRepository;

    @Transactional
    public OrganizationResponse create(CreateOrganizationRequest request, UUID ownerId) {
        if (organizationRepository.existsBySlug(request.slug())) {
            throw new BusinessException("Slug já está em uso", HttpStatus.CONFLICT);
        }

        User owner = userRepository.findById(ownerId)
            .orElseThrow(() -> new ResourceNotFoundException("Usuário não encontrado"));

        Organization org = Organization.builder()
            .name(request.name())
            .slug(request.slug().toLowerCase())
            .ownerId(ownerId)
            .logoUrl(request.logoUrl())
            .website(request.website())
            .createdBy(ownerId)
            .updatedBy(ownerId)
            .build();

        org = organizationRepository.save(org);

        OrganizationMember ownerMember = OrganizationMember.builder()
            .organization(org)
            .user(owner)
            .role(OrganizationMemberRole.OWNER)
            .build();

        memberRepository.save(ownerMember);

        log.info("Organização criada: orgId={} slug={} ownerId={}", org.getId(), org.getSlug(), ownerId);
        return OrganizationResponse.from(org);
    }

    @Transactional(readOnly = true)
    public OrganizationResponse findById(UUID orgId, UUID requesterId) {
        Organization org = getActiveOrganization(orgId);
        assertMember(orgId, requesterId);
        return OrganizationResponse.from(org);
    }

    @Transactional(readOnly = true)
    public OrganizationResponse findBySlug(String slug, UUID requesterId) {
        Organization org = organizationRepository.findBySlug(slug)
            .orElseThrow(() -> new ResourceNotFoundException("Organização não encontrada"));
        assertMember(org.getId(), requesterId);
        return OrganizationResponse.from(org);
    }

    @Transactional(readOnly = true)
    public List<OrganizationResponse> findUserOrganizations(UUID userId) {
        return memberRepository.findAllByUserId(userId).stream()
            .map(m -> OrganizationResponse.from(m.getOrganization()))
            .toList();
    }

    @Transactional
    public OrganizationResponse update(UUID orgId, UpdateOrganizationRequest request, UUID requesterId) {
        Organization org = getActiveOrganization(orgId);
        assertAdminOrOwner(orgId, requesterId);

        if (request.name() != null && !request.name().isBlank()) {
            org.setName(request.name());
        }
        if (request.logoUrl() != null) {
            org.setLogoUrl(request.logoUrl());
        }
        if (request.website() != null) {
            org.setWebsite(request.website());
        }
        org.setUpdatedBy(requesterId);

        return OrganizationResponse.from(organizationRepository.save(org));
    }

    @Transactional
    public void delete(UUID orgId, UUID requesterId) {
        Organization org = getActiveOrganization(orgId);

        if (!org.isOwner(requesterId)) {
            throw new BusinessException("Somente o proprietário pode excluir a organização",
                HttpStatus.FORBIDDEN);
        }

        organizationRepository.softDelete(orgId, requesterId);
        log.info("Organização excluída: orgId={} by={}", orgId, requesterId);
    }

    private Organization getActiveOrganization(UUID orgId) {
        return organizationRepository.findById(orgId)
            .orElseThrow(() -> new ResourceNotFoundException("Organização não encontrada"));
    }

    private void assertMember(UUID orgId, UUID userId) {
        if (!memberRepository.existsByOrganizationIdAndUserId(orgId, userId)) {
            throw new BusinessException("Acesso negado", HttpStatus.FORBIDDEN);
        }
    }

    private void assertAdminOrOwner(UUID orgId, UUID userId) {
        OrganizationMember member = memberRepository.findByOrganizationIdAndUserId(orgId, userId)
            .orElseThrow(() -> new BusinessException("Acesso negado", HttpStatus.FORBIDDEN));

        if (!member.canManageMembers()) {
            throw new BusinessException("Permissão insuficiente", HttpStatus.FORBIDDEN);
        }
    }
}
