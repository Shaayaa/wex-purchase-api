package com.wex.transactions.dto.response;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Stored purchase transaction details")
public class PurchaseResponse {

    @Schema(description = "Unique identifier of the transaction", example = "550e8400-e29b-41d4-a716-446655440000")
    private UUID id;

    @Schema(description = "Description of the purchase", example = "Office supplies purchase")
    private String description;

    @JsonFormat(pattern = "yyyy-MM-dd")
    @Schema(description = "Date the purchase occurred", example = "2024-03-15")
    private LocalDate transactionDate;

    @Schema(description = "Purchase amount in USD", example = "149.99")
    private BigDecimal purchaseAmount;
}
