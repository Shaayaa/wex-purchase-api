package com.wex.transactions.exception;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Custom Exception Classes")
class ExceptionMessageTest {

    @Test
    @DisplayName("PurchaseTransactionNotFoundException contains transaction ID in message")
    void notFoundExceptionContainsId() {
        UUID id = UUID.fromString("550e8400-e29b-41d4-a716-446655440000");
        PurchaseTransactionNotFoundException ex = new PurchaseTransactionNotFoundException(id);

        assertThat(ex.getMessage()).contains(id.toString());
        assertThat(ex.getTransactionId()).isEqualTo(id);
    }

    @Test
    @DisplayName("CurrencyConversionUnavailableException contains currency and date in message")
    void currencyExceptionContainsCurrencyAndDate() {
        LocalDate date = LocalDate.of(2024, 3, 15);
        CurrencyConversionUnavailableException ex =
                new CurrencyConversionUnavailableException("Canada-Dollar", date);

        assertThat(ex.getMessage()).contains("Canada-Dollar");
        assertThat(ex.getMessage()).contains(date.toString());
        assertThat(ex.getCurrency()).isEqualTo("Canada-Dollar");
        assertThat(ex.getPurchaseDate()).isEqualTo(date);
    }

    @Test
    @DisplayName("TreasuryApiException wraps cause correctly")
    void treasuryExceptionWrapsCause() {
        RuntimeException cause = new RuntimeException("connection refused");
        TreasuryApiException ex = new TreasuryApiException("upstream failure", cause);

        assertThat(ex.getMessage()).isEqualTo("upstream failure");
        assertThat(ex.getCause()).isEqualTo(cause);
    }
}
