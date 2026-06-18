package com.taskflowpro.auth.application.service;

import com.taskflowpro.auth.application.port.out.ActivityFeedPort;
import com.taskflowpro.auth.domain.entity.AuditLog;
import com.taskflowpro.auth.domain.enums.AuditAction;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("ActivityFeedService")
class ActivityFeedServiceTest {

    @Mock
    private ActivityFeedPort activityFeedPort;

    @InjectMocks
    private ActivityFeedService activityFeedService;

    @Test
    @DisplayName("deve delegar busca para a porta")
    void deveDelegarParaPorta() {
        UUID resourceId = UUID.randomUUID();
        Pageable pageable = PageRequest.of(0, 20);

        AuditLog log = AuditLog.builder()
            .id(UUID.randomUUID())
            .action(AuditAction.LOGIN)
            .outcome("SUCCESS")
            .resourceId(resourceId)
            .build();

        Page<AuditLog> page = new PageImpl<>(List.of(log));
        when(activityFeedPort.findByResourceId(resourceId, pageable)).thenReturn(page);

        Page<AuditLog> result = activityFeedService.findByResourceId(resourceId, pageable);

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0).getAction()).isEqualTo(AuditAction.LOGIN);
    }

    @Test
    @DisplayName("deve retornar página vazia quando não há atividades")
    void deveRetornarPaginaVazia() {
        UUID resourceId = UUID.randomUUID();
        Pageable pageable = PageRequest.of(0, 20);

        when(activityFeedPort.findByResourceId(resourceId, pageable))
            .thenReturn(Page.empty());

        Page<AuditLog> result = activityFeedService.findByResourceId(resourceId, pageable);

        assertThat(result.isEmpty()).isTrue();
    }
}
