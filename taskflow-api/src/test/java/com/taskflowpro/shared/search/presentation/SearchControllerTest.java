package com.taskflowpro.shared.search.presentation;

import com.taskflowpro.shared.response.ApiResponse;
import com.taskflowpro.shared.search.application.SearchService;
import com.taskflowpro.shared.search.dto.SearchResultsResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("SearchController")
class SearchControllerTest {

    @Mock
    private SearchService searchService;

    @Mock
    private Authentication authentication;

    private SearchController controller;

    @BeforeEach
    void setUp() {
        controller = new SearchController(searchService);
    }

    @Nested
    @DisplayName("search")
    class Search {

        @Test
        @DisplayName("retorna resultado vazio sem consultar o serviço quando a query é muito curta")
        void deveRetornarVazioQuandoQueryMuitoCurta() {
            ResponseEntity<ApiResponse<SearchResultsResponse>> response =
                controller.search(authentication, "a", 0, 10);

            assertThat(response.getBody().getData().total()).isZero();
            verify(searchService, never()).search(any(), any(), anyInt(), anyInt());
        }

        @Test
        @DisplayName("retorna resultado vazio quando a query é nula")
        void deveRetornarVazioQuandoQueryNula() {
            ResponseEntity<ApiResponse<SearchResultsResponse>> response =
                controller.search(authentication, null, 0, 10);

            assertThat(response.getBody().getData().total()).isZero();
        }

        @Test
        @DisplayName("delega para o serviço de busca usando o orgId dos detalhes da autenticação")
        void deveDelegarParaOServicoDeBusca() {
            String orgId = UUID.randomUUID().toString();
            when(authentication.getDetails()).thenReturn(orgId);
            SearchResultsResponse resultado = new SearchResultsResponse(List.of(), List.of(), 0);
            when(searchService.search(orgId, "bug crítico", 0, 10)).thenReturn(resultado);

            ResponseEntity<ApiResponse<SearchResultsResponse>> response =
                controller.search(authentication, "  bug crítico  ", 0, 10);

            assertThat(response.getBody().getData()).isSameAs(resultado);
        }
    }
}
