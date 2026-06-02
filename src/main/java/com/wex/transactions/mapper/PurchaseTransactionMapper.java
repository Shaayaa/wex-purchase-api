package com.wex.transactions.mapper;

import com.wex.transactions.dto.request.CreatePurchaseRequest;
import com.wex.transactions.dto.response.ConvertedPurchaseResponse;
import com.wex.transactions.dto.response.PurchaseResponse;
import com.wex.transactions.model.PurchaseTransaction;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

@Component
public class PurchaseTransactionMapper {

    // Creates entity from request, rounds amount.
    public PurchaseTransaction toEntity(CreatePurchaseRequest request) {
        return PurchaseTransaction.builder()
                .description(request.getDescription().trim())
                .transactionDate(request.getTransactionDate())
                .purchaseAmount(request.getPurchaseAmount().setScale(2, RoundingMode.HALF_UP))
                .build();
    }

    // Converts entity to basic response DTO.
    public PurchaseResponse toResponse(PurchaseTransaction entity) {
        return PurchaseResponse.builder()
                .id(entity.getId())
                .description(entity.getDescription())
                .transactionDate(entity.getTransactionDate())
                .purchaseAmount(entity.getPurchaseAmount())
                .build();
    }

    // Builds converted response from entity and exchange rate details.
    public ConvertedPurchaseResponse toConvertedResponse(
            PurchaseTransaction entity,
            String currency,
            BigDecimal exchangeRate,
            LocalDate rateDate) {

        BigDecimal convertedAmount = entity.getPurchaseAmount()
                .multiply(exchangeRate)
                .setScale(2, RoundingMode.HALF_UP);

        return ConvertedPurchaseResponse.builder()
                .id(entity.getId())
                .description(entity.getDescription())
                .transactionDate(entity.getTransactionDate())
                .originalAmountUsd(entity.getPurchaseAmount())
                .currency(currency)
                .exchangeRate(exchangeRate)
                .exchangeRateDate(rateDate)
                .convertedAmount(convertedAmount)
                .build();
    }
}