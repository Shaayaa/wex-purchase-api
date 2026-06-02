package com.wex.transactions.client;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import com.wex.transactions.config.TreasuryApiProperties;
import com.wex.transactions.config.WebClientConfig;
import com.wex.transactions.exception.TreasuryApiException;
import org.junit.jupiter.api.*;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.LocalDate;
import java.util.Optional;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static org.assertj.core.api.Assertions.*;

@DisplayName("TreasuryExchangeRateClient")
class TreasuryExchangeRateClientTest {

    private static WireMockServer wireMock;
    private TreasuryExchangeRateClient client;

    private static final LocalDate PURCHASE_DATE = LocalDate.of(2024, 3, 15);
    private static final String CURRENCY = "Canada-Dollar";
    private static final String RATES_PATH = "/services/api/v1/accounting/od/rates_of_exchange";

    @BeforeAll
    static void startWireMock() {
        wireMock = new WireMockServer(WireMockConfiguration.wireMockConfig().dynamicPort());
        wireMock.start();
    }

    @AfterAll
    static void stopWireMock() {
        wireMock.stop();
    }

    @BeforeEach
    void setUp() {
        wireMock.resetAll();

        TreasuryApiProperties properties = new TreasuryApiProperties();
        properties.setBaseUrl("http://localhost:" + wireMock.port());
        properties.setExchangeRatesPath(RATES_PATH);
        properties.setConnectTimeoutSeconds(2);
        properties.setReadTimeoutSeconds(3);

        WebClientConfig webClientConfig = new WebClientConfig(properties);
        WebClient webClient = webClientConfig.treasuryWebClient();

        client = new TreasuryExchangeRateClient(webClient, properties);
    }

    @Test
    @DisplayName("should return exchange rate record when API returns valid data")
    void shouldReturnRateWhenApiRespondsWithData() {
        stubSuccessfulResponse(CURRENCY, "1.354", "2024-03-31");

        Optional<TreasuryApiResponse.ExchangeRateRecord> result =
                client.fetchMostRecentRate(CURRENCY, PURCHASE_DATE);

        assertThat(result).isPresent();
        assertThat(result.get().getCountryCurrencyDesc()).isEqualTo(CURRENCY);
        assertThat(result.get().getExchangeRate()).isEqualByComparingTo("1.354");
        assertThat(result.get().getRecordDate()).isEqualTo(LocalDate.of(2024, 3, 31));
    }

    @Test
    @DisplayName("should return empty Optional when API returns empty data array")
    void shouldReturnEmptyWhenNoDataReturned() {
        wireMock.stubFor(get(urlPathEqualTo(RATES_PATH))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("{\"data\":[], \"meta\":{\"count\":0}}")));

        Optional<TreasuryApiResponse.ExchangeRateRecord> result =
                client.fetchMostRecentRate(CURRENCY, PURCHASE_DATE);

        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("should return empty Optional when API returns null data")
    void shouldReturnEmptyWhenNullDataReturned() {
        wireMock.stubFor(get(urlPathEqualTo(RATES_PATH))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("{\"data\":null, \"meta\":{\"count\":0}}")));

        Optional<TreasuryApiResponse.ExchangeRateRecord> result =
                client.fetchMostRecentRate(CURRENCY, PURCHASE_DATE);

        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("should throw TreasuryApiException when API returns 500")
    void shouldThrowWhenApiReturnsServerError() {
        wireMock.stubFor(get(urlPathEqualTo(RATES_PATH))
                .willReturn(aResponse().withStatus(500)));

        assertThatThrownBy(() -> client.fetchMostRecentRate(CURRENCY, PURCHASE_DATE))
                .isInstanceOf(TreasuryApiException.class)
                .hasMessageContaining("Treasury API");
    }

    @Test
    @DisplayName("should throw TreasuryApiException when API is unreachable (connection refused)")
    void shouldThrowWhenApiIsUnreachable() {
        // Stop the mock server temporarily
        wireMock.stop();

        try {
            assertThatThrownBy(() -> client.fetchMostRecentRate(CURRENCY, PURCHASE_DATE))
                    .isInstanceOf(TreasuryApiException.class);
        } finally {
            wireMock.start();
        }
    }

    @Test
    @DisplayName("should send correct query parameters to Treasury API")
    void shouldSendCorrectQueryParameters() {
        stubSuccessfulResponse(CURRENCY, "1.354", "2024-03-31");

        client.fetchMostRecentRate(CURRENCY, PURCHASE_DATE);

        wireMock.verify(getRequestedFor(urlPathEqualTo(RATES_PATH))
                .withQueryParam("fields", equalTo("country_currency_desc,exchange_rate,record_date"))
                .withQueryParam("sort", equalTo("-record_date"))
                .withQueryParam("page[size]", equalTo("1")));
    }

    @Test
    @DisplayName("should include currency and date in filter query parameter")
    void shouldIncludeCurrencyAndDateInFilter() {
        stubSuccessfulResponse(CURRENCY, "1.354", "2024-03-31");

        client.fetchMostRecentRate(CURRENCY, PURCHASE_DATE);

        wireMock.verify(getRequestedFor(urlPathEqualTo(RATES_PATH))
                .withQueryParam("filter", containing("Canada-Dollar"))
                .withQueryParam("filter", containing("2024-03-15")));
    }

    private void stubSuccessfulResponse(String currency, String rate, String recordDate) {
        String responseBody = String.format("""
            {
              "data": [
                {
                  "country_currency_desc": "%s",
                  "exchange_rate": "%s",
                  "record_date": "%s"
                }
              ],
              "meta": { "count": 1 }
            }
            """, currency, rate, recordDate);

        wireMock.stubFor(get(urlPathEqualTo(RATES_PATH))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody(responseBody)));
    }
}
