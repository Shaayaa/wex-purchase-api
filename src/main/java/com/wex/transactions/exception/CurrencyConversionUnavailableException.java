package com.wex.transactions.exception;

import java.time.LocalDate;

public class CurrencyConversionUnavailableException extends RuntimeException {

    private final String currency;
    private final LocalDate purchaseDate;

    public CurrencyConversionUnavailableException(String currency, LocalDate purchaseDate) {
        super(String.format(
            "The purchase cannot be converted to the target currency '%s'. " +
            "No exchange rate is available within 6 months on or before the purchase date: %s",
            currency, purchaseDate
        ));
        this.currency = currency;
        this.purchaseDate = purchaseDate;
    }

    public String getCurrency() {
        return currency;
    }

    public LocalDate getPurchaseDate() {
        return purchaseDate;
    }
}
