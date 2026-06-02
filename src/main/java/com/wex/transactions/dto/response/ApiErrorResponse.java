package com.wex.transactions.dto.response;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "Standard error response")
public class ApiErrorResponse {

    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    @Schema(description = "Timestamp when the error occurred")
    private LocalDateTime timestamp;

    @Schema(description = "HTTP status code", example = "400")
    private int status;

    @Schema(description = "Short error category", example = "VALIDATION_ERROR")
    private String error;

    @Schema(description = "Human-readable error message", example = "Description must not exceed 50 characters")
    private String message;

    @Schema(description = "Request path that caused the error", example = "/api/v1/purchases")
    private String path;

    @Schema(description = "Field-level validation errors (present only for 400 validation errors)")
    private List<FieldError> fieldErrors;

    @Data
    @Builder
    @Schema(description = "Individual field validation error")
    public static class FieldError {

        @Schema(description = "Field name that failed validation", example = "description")
        private String field;

        @Schema(description = "Rejected value", example = "This description is way too long and exceeds the maximum")
        private Object rejectedValue;

        @Schema(description = "Reason the value was rejected", example = "must not exceed 50 characters")
        private String message;
    }
}
