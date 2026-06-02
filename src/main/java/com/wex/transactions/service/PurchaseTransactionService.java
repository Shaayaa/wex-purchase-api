package com.wex.transactions.service;

import com.wex.transactions.client.TreasuryApiResponse;
import com.wex.transactions.client.TreasuryExchangeRateClient;
import com.wex.transactions.dto.request.CreatePurchaseRequest;
import com.wex.transactions.dto.response.ConvertedPurchaseResponse;
import com.wex.transactions.dto.response.PurchaseResponse;
import com.wex.transactions.exception.CurrencyConversionUnavailableException;
import com.wex.transactions.exception.PurchaseTransactionNotFoundException;
import com.wex.transactions.mapper.PurchaseTransactionMapper;
import com.wex.transactions.model.PurchaseTransaction;
import com.wex.transactions.repository.PurchaseTransactionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

/**
 * Handles purchase transaction business logic.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PurchaseTransactionService {

    // Max months to look back for exchange rate
    static final long EXCHANGE_RATE_LOOKBACK_MONTHS = 6L;

    private final PurchaseTransactionRepository repository;
    private final TreasuryExchangeRateClient treasuryClient;
    private final PurchaseTransactionMapper mapper;

    /**
     * Stores a new purchase transaction.
     */
    @Transactional
    public PurchaseResponse storePurchase(CreatePurchaseRequest request) {
        log.info("Storing purchase transaction: description='{}', date={}, amount={}",
                request.getDescription(), request.getTransactionDate(), request.getPurchaseAmount());

        PurchaseTransaction entity = mapper.toEntity(request);
        PurchaseTransaction saved = repository.save(entity);

        log.info("Purchase transaction stored with id={}", saved.getId());
        return mapper.toResponse(saved);
    }

    /**
     * Retrieves a purchase with currency conversion.
     */
    @Transactional(readOnly = true)
    public ConvertedPurchaseResponse retrieveWithConversion(UUID transactionId, String currency) {
        log.info("Retrieving transaction id={} with currency conversion to '{}'", transactionId, currency);

        PurchaseTransaction transaction = repository.findById(transactionId)
                .orElseThrow(() -> new PurchaseTransactionNotFoundException(transactionId));

        Optional<TreasuryApiResponse.ExchangeRateRecord> rateRecord =
                treasuryClient.fetchMostRecentRate(currency, transaction.getTransactionDate());

        // Check rate exists and is within lookback window
        TreasuryApiResponse.ExchangeRateRecord validRate = rateRecord
                .filter(rate -> isWithinLookbackWindow(rate.getRecordDate(), transaction.getTransactionDate()))
                .orElseThrow(() -> new CurrencyConversionUnavailableException(currency, transaction.getTransactionDate()));

        log.info("Applying exchange rate={} (date={}) to transaction id={}",
                validRate.getExchangeRate(), validRate.getRecordDate(), transactionId);

        return mapper.toConvertedResponse(
                transaction,
                currency,
                validRate.getExchangeRate(),
                validRate.getRecordDate()
        );
    }

    /**
     * Checks if rate date is within 6 months of purchase date.
     */
    boolean isWithinLookbackWindow(LocalDate rateDate, LocalDate purchaseDate) {
        LocalDate earliestAllowed = purchaseDate.minusMonths(EXCHANGE_RATE_LOOKBACK_MONTHS);
        return !rateDate.isBefore(earliestAllowed) && !rateDate.isAfter(purchaseDate);
    }
}