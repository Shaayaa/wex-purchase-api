package com.wex.transactions.client;

import com.wex.transactions.config.TreasuryApiProperties;
import com.wex.transactions.exception.TreasuryApiException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Optional;

@Slf4j
@Component
@RequiredArgsConstructor
public class TreasuryExchangeRateClient {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ISO_LOCAL_DATE;

    private final WebClient treasuryWebClient;
    private final TreasuryApiProperties properties;

    // Fetches most recent exchange rate for currency on or before date.
    public Optional<TreasuryApiResponse.ExchangeRateRecord> fetchMostRecentRate(
            String currency,
            LocalDate onOrBefore) {

        String dateStr = onOrBefore.format(DATE_FORMATTER);
        log.debug("Fetching exchange rate for currency='{}' on or before date='{}'", currency, dateStr);

        try {
            TreasuryApiResponse.ExchangeRateResponse response = treasuryWebClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path(properties.getExchangeRatesPath())
                            .queryParam("fields", "country_currency_desc,exchange_rate,record_date")
                            .queryParam("filter",
                                    "country_currency_desc:eq:" + currency +
                                    ",record_date:lte:" + dateStr)
                            .queryParam("sort", "-record_date")
                            .queryParam("page[size]", "1")
                            .build())
                    .retrieve()
                    .bodyToMono(TreasuryApiResponse.ExchangeRateResponse.class)
                    .block();

            if (response == null || !response.hasData()) {
                log.debug("No exchange rate found for currency='{}' on or before '{}'", currency, dateStr);
                return Optional.empty();
            }

            TreasuryApiResponse.ExchangeRateRecord record = response.getData().get(0);
            log.debug("Found exchange rate: currency='{}', rate={}, date='{}'",
                    record.getCountryCurrencyDesc(), record.getExchangeRate(), record.getRecordDate());
            return Optional.of(record);

        } catch (WebClientResponseException e) {
            log.error("Treasury API returned HTTP {} for currency='{}': {}",
                    e.getStatusCode(), currency, e.getMessage());
            throw new TreasuryApiException(
                    "Treasury API returned an error: " + e.getStatusCode(), e);
        } catch (Exception e) {
            log.error("Failed to call Treasury API for currency='{}': {}", currency, e.getMessage(), e);
            throw new TreasuryApiException(
                    "Unable to reach the Treasury exchange rate service", e);
        }
    }
}