package com.taskflowpro.organization.presentation;

import com.taskflowpro.organization.application.dto.request.UpdateMemberRoleRequest;
import com.taskflowpro.organization.application.dto.response.OrganizationMemberResponse;
import com.taskflowpro.organization.application.service.MemberService;
import com.taskflowpro.organization.domain.enums.OrganizationMemberRole;
import com.taskflowpro.shared.response.ApiResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("MemberController")
class MemberControllerTest {

    @Mock
    private MemberService memberService;

    private MemberController controller;

    @BeforeEach
    void setUp() {
        controller = new MemberController(memberService);
    }

    private OrganizationMemberResponse member(OrganizationMemberRole role) {
        return new OrganizationMemberResponse(
            UUID.randomUUID(), UUID.randomUUID(), "Ana", "Silva", "ana@test.com", role, Instant.now());
    }

    @Nested
    @DisplayName("listMembers")
    class ListMembers {

        @Test
        @DisplayName("delega listagem de membros para o serviço")
        void deveDelegarParaOServico() {
            UUID orgId = UUID.randomUUID();
            UUID userId = UUID.randomUUID();
            when(memberService.listMembers(orgId, userId)).thenReturn(List.of(member(OrganizationMemberRole.MEMBER)));

            ResponseEntity<ApiResponse<List<OrganizationMemberResponse>>> response =
                controller.listMembers(orgId, userId.toString());

            assertThat(response.getBody().getData()).hasSize(1);
        }
    }

    @Nested
    @DisplayName("addMember")
    class AddMember {

        @Test
        @DisplayName("delega adição de membro para o serviço")
        void deveDelegarParaOServico() {
            UUID orgId = UUID.randomUUID();
            UUID targetUserId = UUID.randomUUID();
            UUID userId = UUID.randomUUID();
            OrganizationMemberResponse resposta = member(OrganizationMemberRole.ADMIN);
            when(memberService.addMember(orgId, targetUserId, OrganizationMemberRole.ADMIN, userId))
                .thenReturn(resposta);

            ResponseEntity<ApiResponse<OrganizationMemberResponse>> response = controller.addMember(
                orgId, targetUserId, OrganizationMemberRole.ADMIN, userId.toString());

            assertThat(response.getBody().getData()).isEqualTo(resposta);
        }
    }

    @Nested
    @DisplayName("updateRole")
    class UpdateRole {

        @Test
        @DisplayName("delega atualização de papel para o serviço")
        void deveDelegarParaOServico() {
            UUID orgId = UUID.randomUUID();
            UUID targetUserId = UUID.randomUUID();
            UUID userId = UUID.randomUUID();
            UpdateMemberRoleRequest request = new UpdateMemberRoleRequest(OrganizationMemberRole.VIEWER);
            OrganizationMemberResponse resposta = member(OrganizationMemberRole.VIEWER);
            when(memberService.updateRole(orgId, targetUserId, request, userId)).thenReturn(resposta);

            ResponseEntity<ApiResponse<OrganizationMemberResponse>> response =
                controller.updateRole(orgId, targetUserId, request, userId.toString());

            assertThat(response.getBody().getData()).isEqualTo(resposta);
        }
    }

    @Nested
    @DisplayName("removeMember")
    class RemoveMember {

        @Test
        @DisplayName("delega remoção de membro para o serviço")
        void deveDelegarParaOServico() {
            UUID orgId = UUID.randomUUID();
            UUID targetUserId = UUID.randomUUID();
            UUID userId = UUID.randomUUID();

            controller.removeMember(orgId, targetUserId, userId.toString());

            verify(memberService).removeMember(orgId, targetUserId, userId);
        }
    }

    @Nested
    @DisplayName("leaveOrganization")
    class LeaveOrganization {

        @Test
        @DisplayName("delega saída da organização para o serviço")
        void deveDelegarParaOServico() {
            UUID orgId = UUID.randomUUID();
            UUID userId = UUID.randomUUID();

            controller.leaveOrganization(orgId, userId.toString());

            verify(memberService).leaveOrganization(orgId, userId);
        }
    }
}
