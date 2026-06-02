package com.wex.transactions.dto.request;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Request payload for storing a new purchase transaction")
public class CreatePurchaseRequest {

    @NotBlank(message = "Description must not be blank")
    @Size(max = 50, message = "Description must not exceed 50 characters")
    @Schema(
        description = "Description of the purchase",
        example = "Example purchase",
        maxLength = 50,
        requiredMode = Schema.RequiredMode.REQUIRED
    )
    private String description;

    @NotNull(message = "Transaction date is required")
    @JsonFormat(pattern = "yyyy-MM-dd")
    @Schema(
        description = "Date the purchase occurred (yyyy-MM-dd). Must be a valid date.",
        example = "2026-06-01",
        requiredMode = Schema.RequiredMode.REQUIRED
    )
    private LocalDate transactionDate;

    @NotNull(message = "Purchase amount is required")
    @DecimalMin(value = "0.01", message = "Purchase amount must be a positive value")
    @Schema(
        description = "Purchase amount in US dollars (must be positive, rounded to nearest cent)",
        example = "55",
        requiredMode = Schema.RequiredMode.REQUIRED
    )
    private BigDecimal purchaseAmount;
}