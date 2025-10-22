package com.example.jwtsso.dto.common;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;

/**
 * Standardized API response wrapper used across the application.
 *
 * @param <T> The type of data (can be null for error responses)
 */
@Schema(description = "Standard structure for all API responses")
public record ApiResponse<T>(

        @Schema(description = "Indicates if the operation was successful", example = "true")
        boolean success,

        @Schema(description = "Descriptive message about the response", example = "Operation completed successfully")
        String message,

        @Schema(description = "Optional payload or result data")
        T data,

        @Schema(description = "Timestamp of the response in UTC", example = "2025-10-21T11:32:45Z")
        Instant timestamp
) {
    // Static factory methods for clarity and convenience
    public static <T> ApiResponse<T> success(String message, T data) {
        return new ApiResponse<>(true, message, data, Instant.now());
    }

    public static <T> ApiResponse<T> success(String message) {
        return new ApiResponse<>(true, message, null, Instant.now());
    }

    public static <T> ApiResponse<T> failure(String message) {
        return new ApiResponse<>(false, message, null, Instant.now());
    }

    public static <T> ApiResponse<T> failure(String message, T data) {
        return new ApiResponse<>(false, message, data, Instant.now());
    }
}
