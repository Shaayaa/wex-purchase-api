package com.wex.transactions.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public class TreasuryApiResponse {

    // Top-level response wrapper from the Treasury Fiscal Data API.
    @Data
    @NoArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ExchangeRateResponse {

        @JsonProperty("data")
        private List<ExchangeRateRecord> data;

        @JsonProperty("meta")
        private Meta meta;

        public boolean hasData() {
            return data != null && !data.isEmpty();
        }
    }

    // A single exchange rate record from the Treasury API.
    @Data
    @NoArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ExchangeRateRecord {

        @JsonProperty("country_currency_desc")
        private String countryCurrencyDesc;

        @JsonProperty("exchange_rate")
        private BigDecimal exchangeRate;

        @JsonProperty("record_date")
        private LocalDate recordDate;
    }

    // Metadata from the API response.
    @Data
    @NoArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Meta {

        @JsonProperty("count")
        private int count;
    }
}
