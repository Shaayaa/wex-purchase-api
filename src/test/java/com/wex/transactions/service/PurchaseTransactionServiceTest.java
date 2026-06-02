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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("PurchaseTransactionService")
class PurchaseTransactionServiceTest {

    @Mock
    private PurchaseTransactionRepository repository;

    @Mock
    private TreasuryExchangeRateClient treasuryClient;

    @Mock
    private PurchaseTransactionMapper mapper;

    @InjectMocks
    private PurchaseTransactionService service;

    private static final UUID TRANSACTION_ID = UUID.randomUUID();
    private static final LocalDate PURCHASE_DATE = LocalDate.of(2024, 3, 15);
    private static final String CURRENCY = "Canada-Dollar";

    private PurchaseTransaction sampleTransaction;
    private CreatePurchaseRequest sampleRequest;

    @BeforeEach
    void setUp() {
        sampleTransaction = PurchaseTransaction.builder()
                .id(TRANSACTION_ID)
                .description("Test purchase")
                .transactionDate(PURCHASE_DATE)
                .purchaseAmount(new BigDecimal("149.99"))
                .build();

        sampleRequest = CreatePurchaseRequest.builder()
                .description("Test purchase")
                .transactionDate(PURCHASE_DATE)
                .purchaseAmount(new BigDecimal("149.99"))
                .build();
    }

    @Nested
    @DisplayName("storePurchase()")
    class StorePurchase {

        @Test
        @DisplayName("should persist transaction and return response with generated ID")
        void shouldStoreTransactionAndReturnResponse() {
            PurchaseResponse expectedResponse = PurchaseResponse.builder()
                    .id(TRANSACTION_ID)
                    .description("Test purchase")
                    .transactionDate(PURCHASE_DATE)
                    .purchaseAmount(new BigDecimal("149.99"))
                    .build();

            when(mapper.toEntity(sampleRequest)).thenReturn(sampleTransaction);
            when(repository.save(sampleTransaction)).thenReturn(sampleTransaction);
            when(mapper.toResponse(sampleTransaction)).thenReturn(expectedResponse);

            PurchaseResponse result = service.storePurchase(sampleRequest);

            assertThat(result).isEqualTo(expectedResponse);
            assertThat(result.getId()).isEqualTo(TRANSACTION_ID);
            verify(repository, times(1)).save(sampleTransaction);
        }

        @Test
        @DisplayName("should delegate entity construction and response mapping to mapper")
        void shouldUseMappingLayer() {
            when(mapper.toEntity(any())).thenReturn(sampleTransaction);
            when(repository.save(any())).thenReturn(sampleTransaction);
            when(mapper.toResponse(any())).thenReturn(new PurchaseResponse());

            service.storePurchase(sampleRequest);

            verify(mapper).toEntity(sampleRequest);
            verify(mapper).toResponse(sampleTransaction);
        }
    }

    @Nested
    @DisplayName("retrieveWithConversion()")
    class RetrieveWithConversion {

        @Test
        @DisplayName("should return converted response when valid exchange rate exists on purchase date")
        void shouldReturnConvertedResponseWhenRateOnPurchaseDate() {
            TreasuryApiResponse.ExchangeRateRecord rateRecord = buildRateRecord(
                    CURRENCY, new BigDecimal("1.354"), PURCHASE_DATE);
            ConvertedPurchaseResponse expectedResponse = buildConvertedResponse(new BigDecimal("203.14"));

            when(repository.findById(TRANSACTION_ID)).thenReturn(Optional.of(sampleTransaction));
            when(treasuryClient.fetchMostRecentRate(CURRENCY, PURCHASE_DATE)).thenReturn(Optional.of(rateRecord));
            when(mapper.toConvertedResponse(any(), any(), any(), any())).thenReturn(expectedResponse);

            ConvertedPurchaseResponse result = service.retrieveWithConversion(TRANSACTION_ID, CURRENCY);

            assertThat(result).isEqualTo(expectedResponse);
        }

        @Test
        @DisplayName("should accept exchange rate exactly 6 months before purchase date (boundary)")
        void shouldAcceptRateExactlyAtSixMonthBoundary() {
            LocalDate rateDate = PURCHASE_DATE.minusMonths(6);
            TreasuryApiResponse.ExchangeRateRecord rateRecord = buildRateRecord(
                    CURRENCY, new BigDecimal("1.354"), rateDate);

            when(repository.findById(TRANSACTION_ID)).thenReturn(Optional.of(sampleTransaction));
            when(treasuryClient.fetchMostRecentRate(CURRENCY, PURCHASE_DATE)).thenReturn(Optional.of(rateRecord));
            when(mapper.toConvertedResponse(any(), any(), any(), any())).thenReturn(buildConvertedResponse(new BigDecimal("200.00")));

            assertThatNoException().isThrownBy(() ->
                    service.retrieveWithConversion(TRANSACTION_ID, CURRENCY));
        }

        @Test
        @DisplayName("should throw CurrencyConversionUnavailableException when rate is older than 6 months")
        void shouldThrowWhenRateOlderThanSixMonths() {
            LocalDate tooOldDate = PURCHASE_DATE.minusMonths(6).minusDays(1);
            TreasuryApiResponse.ExchangeRateRecord rateRecord = buildRateRecord(
                    CURRENCY, new BigDecimal("1.354"), tooOldDate);

            when(repository.findById(TRANSACTION_ID)).thenReturn(Optional.of(sampleTransaction));
            when(treasuryClient.fetchMostRecentRate(CURRENCY, PURCHASE_DATE)).thenReturn(Optional.of(rateRecord));

            assertThatThrownBy(() -> service.retrieveWithConversion(TRANSACTION_ID, CURRENCY))
                    .isInstanceOf(CurrencyConversionUnavailableException.class)
                    .hasMessageContaining(CURRENCY)
                    .hasMessageContaining(PURCHASE_DATE.toString());
        }

        @Test
        @DisplayName("should throw CurrencyConversionUnavailableException when no rate is available")
        void shouldThrowWhenNoRateFound() {
            when(repository.findById(TRANSACTION_ID)).thenReturn(Optional.of(sampleTransaction));
            when(treasuryClient.fetchMostRecentRate(CURRENCY, PURCHASE_DATE)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.retrieveWithConversion(TRANSACTION_ID, CURRENCY))
                    .isInstanceOf(CurrencyConversionUnavailableException.class)
                    .hasMessageContaining(CURRENCY);
        }

        @Test
        @DisplayName("should throw PurchaseTransactionNotFoundException when transaction ID does not exist")
        void shouldThrowWhenTransactionNotFound() {
            when(repository.findById(TRANSACTION_ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.retrieveWithConversion(TRANSACTION_ID, CURRENCY))
                    .isInstanceOf(PurchaseTransactionNotFoundException.class)
                    .hasMessageContaining(TRANSACTION_ID.toString());

            verifyNoInteractions(treasuryClient);
        }

        @Test
        @DisplayName("should not call Treasury API if transaction is not found first")
        void shouldNotCallTreasuryApiWhenTransactionMissing() {
            when(repository.findById(any())).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.retrieveWithConversion(UUID.randomUUID(), CURRENCY))
                    .isInstanceOf(PurchaseTransactionNotFoundException.class);

            verifyNoInteractions(treasuryClient);
        }
    }

    @Nested
    @DisplayName("isWithinLookbackWindow()")
    class IsWithinLookbackWindow {

        @Test
        @DisplayName("same day as purchase date → valid")
        void sameDayIsValid() {
            assertThat(service.isWithinLookbackWindow(PURCHASE_DATE, PURCHASE_DATE)).isTrue();
        }

        @Test
        @DisplayName("one day before purchase date → valid")
        void oneDayBeforeIsValid() {
            assertThat(service.isWithinLookbackWindow(PURCHASE_DATE.minusDays(1), PURCHASE_DATE)).isTrue();
        }

        @Test
        @DisplayName("exactly 6 months before → valid (inclusive boundary)")
        void exactlySixMonthsBeforeIsValid() {
            assertThat(service.isWithinLookbackWindow(PURCHASE_DATE.minusMonths(6), PURCHASE_DATE)).isTrue();
        }

        @Test
        @DisplayName("6 months and 1 day before → invalid")
        void sixMonthsAndOneDayBeforeIsInvalid() {
            assertThat(service.isWithinLookbackWindow(
                    PURCHASE_DATE.minusMonths(6).minusDays(1), PURCHASE_DATE)).isFalse();
        }

        @Test
        @DisplayName("one day after purchase date → invalid")
        void oneDayAfterIsInvalid() {
            assertThat(service.isWithinLookbackWindow(PURCHASE_DATE.plusDays(1), PURCHASE_DATE)).isFalse();
        }
    }

    private TreasuryApiResponse.ExchangeRateRecord buildRateRecord(
            String currency, BigDecimal rate, LocalDate date) {
        TreasuryApiResponse.ExchangeRateRecord record = new TreasuryApiResponse.ExchangeRateRecord();
        record.setCountryCurrencyDesc(currency);
        record.setExchangeRate(rate);
        record.setRecordDate(date);
        return record;
    }

    private ConvertedPurchaseResponse buildConvertedResponse(BigDecimal convertedAmount) {
        return ConvertedPurchaseResponse.builder()
                .id(TRANSACTION_ID)
                .description("Test purchase")
                .transactionDate(PURCHASE_DATE)
                .originalAmountUsd(new BigDecimal("149.99"))
                .currency(CURRENCY)
                .exchangeRate(new BigDecimal("1.354"))
                .convertedAmount(convertedAmount)
                .build();
    }
}
