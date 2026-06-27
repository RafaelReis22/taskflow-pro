package com.taskflowpro.shared.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Value;

import java.time.Instant;

@Value
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ApiResponse<T> {
    boolean success;
    T data;
    String message;
    Instant timestamp;
    PageMeta page;

    private ApiResponse(boolean success, T data, String message, PageMeta page) {
        this.success = success;
        this.data = data;
        this.message = message;
        this.timestamp = Instant.now();
        this.page = page;
    }

    public static <T> ApiResponse<T> ok(T data) {
        return new ApiResponse<>(true, data, null, null);
    }

    public static <T> ApiResponse<T> ok(T data, String message) {
        return new ApiResponse<>(true, data, message, null);
    }

    public static <T> ApiResponse<T> ok(T data, PageMeta page) {
        return new ApiResponse<>(true, data, null, page);
    }

    public static ApiResponse<Void> noContent(String message) {
        return new ApiResponse<>(true, null, message, null);
    }

    @Value
    public static class PageMeta {
        long total;
        int page;
        int size;
        int totalPages;

        public static PageMeta of(long total, int page, int size) {
            int totalPages = size > 0 ? (int) Math.ceil((double) total / size) : 0;
            return new PageMeta(total, page, size, totalPages);
        }
    }
}
