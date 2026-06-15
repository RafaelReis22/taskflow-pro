package com.taskflowpro.shared.search.dto;

import java.util.List;

public record SearchResultsResponse(
    List<TaskSearchResult> tasks,
    List<ProjectSearchResult> projects,
    int total
) {
    public SearchResultsResponse {
        tasks = List.copyOf(tasks);
        projects = List.copyOf(projects);
    }

    public static SearchResultsResponse empty() {
        return new SearchResultsResponse(List.of(), List.of(), 0);
    }
}
