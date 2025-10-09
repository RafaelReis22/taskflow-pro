package com.taskflowpro.organization.presentation;

import com.taskflowpro.organization.application.dto.request.UpdateMemberRoleRequest;
import com.taskflowpro.organization.application.dto.response.OrganizationMemberResponse;
import com.taskflowpro.organization.application.service.MemberService;
import com.taskflowpro.organization.domain.enums.OrganizationMemberRole;
import com.taskflowpro.shared.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/organizations/{orgId}/members")
@RequiredArgsConstructor
@Tag(name = "Membros", description = "Gerenciamento de membros da organização")
public class MemberController {

    private final MemberService memberService;

    @GetMapping
    @Operation(summary = "Listar membros da organização")
    public ResponseEntity<ApiResponse<List<OrganizationMemberResponse>>> listMembers(
            @PathVariable UUID orgId,
            @AuthenticationPrincipal String userId) {

        List<OrganizationMemberResponse> members =
            memberService.listMembers(orgId, UUID.fromString(userId));
        return ResponseEntity.ok(ApiResponse.ok(members));
    }

    @PostMapping
    @Operation(summary = "Adicionar membro diretamente (sem convite)")
    public ResponseEntity<ApiResponse<OrganizationMemberResponse>> addMember(
            @PathVariable UUID orgId,
            @RequestParam UUID targetUserId,
            @RequestParam OrganizationMemberRole role,
            @AuthenticationPrincipal String userId) {

        OrganizationMemberResponse member =
            memberService.addMember(orgId, targetUserId, role, UUID.fromString(userId));
        return ResponseEntity.ok(ApiResponse.ok(member));
    }

    @PutMapping("/{targetUserId}/role")
    @Operation(summary = "Alterar papel de um membro")
    public ResponseEntity<ApiResponse<OrganizationMemberResponse>> updateRole(
            @PathVariable UUID orgId,
            @PathVariable UUID targetUserId,
            @Valid @RequestBody UpdateMemberRoleRequest request,
            @AuthenticationPrincipal String userId) {

        OrganizationMemberResponse member =
            memberService.updateRole(orgId, targetUserId, request, UUID.fromString(userId));
        return ResponseEntity.ok(ApiResponse.ok(member));
    }

    @DeleteMapping("/{targetUserId}")
    @Operation(summary = "Remover membro da organização")
    public ResponseEntity<ApiResponse<Void>> removeMember(
            @PathVariable UUID orgId,
            @PathVariable UUID targetUserId,
            @AuthenticationPrincipal String userId) {

        memberService.removeMember(orgId, targetUserId, UUID.fromString(userId));
        return ResponseEntity.ok(ApiResponse.ok(null));
    }

    @DeleteMapping("/me")
    @Operation(summary = "Sair da organização")
    public ResponseEntity<ApiResponse<Void>> leaveOrganization(
            @PathVariable UUID orgId,
            @AuthenticationPrincipal String userId) {

        memberService.leaveOrganization(orgId, UUID.fromString(userId));
        return ResponseEntity.ok(ApiResponse.ok(null));
    }
}
