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
@Schema(description = "Purchase transaction with currency conversion applied")
public class ConvertedPurchaseResponse {

    @Schema(description = "Unique identifier of the transaction", example = "550e8400-e29b-41d4-a716-446655440000")
    private UUID id;

    @Schema(description = "Description of the purchase", example = "Office supplies purchase")
    private String description;

    @JsonFormat(pattern = "yyyy-MM-dd")
    @Schema(description = "Date the purchase occurred", example = "2024-03-15")
    private LocalDate transactionDate;

    @Schema(description = "Original purchase amount in USD", example = "149.99")
    private BigDecimal originalAmountUsd;

    @Schema(description = "Target currency label as used by the Treasury API", example = "Canada-Dollar")
    private String currency;

    @Schema(description = "Exchange rate used for conversion", example = "1.354")
    private BigDecimal exchangeRate;

    @JsonFormat(pattern = "yyyy-MM-dd")
    @Schema(description = "Date the exchange rate was effective", example = "2024-03-31")
    private LocalDate exchangeRateDate;

    @Schema(description = "Converted amount in target currency, rounded to 2 decimal places", example = "203.15")
    private BigDecimal convertedAmount;
}