package com.taskflowpro.shared.search.application;

import com.taskflowpro.shared.search.dto.ProjectSearchResult;
import com.taskflowpro.shared.search.dto.SearchResultsResponse;
import com.taskflowpro.shared.search.dto.TaskSearchResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class SearchService {

    private static final int MAX_RESULTS_PER_TYPE = 10;

    private final TaskSearchJpaRepository taskSearchRepository;
    private final ProjectSearchJpaRepository projectSearchRepository;

    @Transactional(readOnly = true)
    public SearchResultsResponse search(String orgId, String query, int page, int size) {
        UUID orgUuid = UUID.fromString(orgId);
        String pattern = "%" + query.toLowerCase() + "%";
        int limit = Math.min(size, MAX_RESULTS_PER_TYPE);

        List<TaskSearchResult> tasks = taskSearchRepository
            .searchByOrg(orgUuid, pattern, PageRequest.of(page, limit))
            .stream().map(TaskSearchResult::from).toList();

        List<ProjectSearchResult> projects = projectSearchRepository
            .searchByOrg(orgUuid, pattern, PageRequest.of(page, limit))
            .stream().map(ProjectSearchResult::from).toList();

        return new SearchResultsResponse(tasks, projects, tasks.size() + projects.size());
    }
}
