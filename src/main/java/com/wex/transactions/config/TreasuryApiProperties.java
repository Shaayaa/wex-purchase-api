package com.wex.transactions.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Data
@ConfigurationProperties(prefix = "treasury.api")
public class TreasuryApiProperties {

    // Base URL of the Treasury Fiscal Data API
    private String baseUrl = "https://api.fiscaldata.treasury.gov";

    // Path to the exchange rates endpoint
    private String exchangeRatesPath = "/services/api/v1/accounting/od/rates_of_exchange";

    // Connection timeout in seconds
    private int connectTimeoutSeconds = 5;

    // Read timeout in seconds
    private int readTimeoutSeconds = 10;
}
