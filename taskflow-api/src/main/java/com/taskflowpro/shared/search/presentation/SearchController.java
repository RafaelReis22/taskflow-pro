package com.taskflowpro.shared.search.presentation;

import com.taskflowpro.shared.response.ApiResponse;
import com.taskflowpro.shared.search.application.SearchService;
import com.taskflowpro.shared.search.dto.SearchResultsResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Busca", description = "Busca global")
@RestController
@RequestMapping("/api/v1/search")
@RequiredArgsConstructor
public class SearchController {

    private static final int MIN_QUERY_LENGTH = 2;

    private final SearchService searchService;

    @Operation(summary = "Busca global de tarefas e projetos")
    @GetMapping
    public ResponseEntity<ApiResponse<SearchResultsResponse>> search(
            Authentication auth,
            @RequestParam String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        if (q == null || q.trim().length() < MIN_QUERY_LENGTH) {
            return ResponseEntity.ok(ApiResponse.ok(SearchResultsResponse.empty()));
        }

        String orgId = (String) auth.getDetails();
        SearchResultsResponse results = searchService.search(orgId, q.trim(), page, size);
        return ResponseEntity.ok(ApiResponse.ok(results));
    }
}
