package com.wex.transactions.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import com.wex.transactions.dto.request.CreatePurchaseRequest;
import com.wex.transactions.repository.PurchaseTransactionRepository;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

import java.math.BigDecimal;
import java.time.LocalDate;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@DisplayName("Purchase Transaction Integration Tests")
class PurchaseTransactionIntegrationTest {

    private static WireMockServer wireMock;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private PurchaseTransactionRepository repository;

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

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("treasury.api.base-url", () -> "http://localhost:" + wireMock.port());
    }

    @BeforeEach
    void setUp() {
        wireMock.resetAll();
        repository.deleteAll();
    }

    // Requirement #1: Store a Purchase Transaction (full flow)
    @Test
    @DisplayName("REQ-1: should store transaction and return 201 with generated UUID")
    void shouldStorePurchaseAndReturn201() throws Exception {
        CreatePurchaseRequest request = validRequest();

        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/purchases")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.description").value("Office supplies"))
                .andExpect(jsonPath("$.transactionDate").value("2024-03-15"))
                .andExpect(jsonPath("$.purchaseAmount").value(149.99));

        assertThat(repository.count()).isEqualTo(1);
    }

    @Test
    @DisplayName("REQ-1: should round amount to nearest cent on storage")
    void shouldRoundAmountToNearestCent() throws Exception {
        CreatePurchaseRequest request = validRequest();
        request.setPurchaseAmount(new BigDecimal("149.996")); // rounds to 150.00

        MvcResult result = mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/purchases")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn();

        String responseBody = result.getResponse().getContentAsString();
        assertThat(responseBody).contains("150.00");
    }

    @Test
    @DisplayName("REQ-1: each stored transaction gets a distinct UUID")
    void eachTransactionGetsDistinctUuid() throws Exception {
        String id1 = storeAndGetId(validRequest());
        String id2 = storeAndGetId(validRequest());
        assertThat(id1).isNotEqualTo(id2);
    }

    @Test
    @DisplayName("REQ-1: should reject description longer than 50 characters")
    void shouldRejectLongDescription() throws Exception {
        CreatePurchaseRequest request = validRequest();
        request.setDescription("A".repeat(51));

        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/purchases")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[?(@.field=='description')]").exists());

        assertThat(repository.count()).isZero();
    }

    @Test
    @DisplayName("REQ-1: should accept description of exactly 50 characters (boundary)")
    void shouldAcceptDescriptionOfExactly50Characters() throws Exception {
        CreatePurchaseRequest request = validRequest();
        request.setDescription("A".repeat(50));

        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/purchases")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());

        assertThat(repository.count()).isEqualTo(1);
    }

    @Test
    @DisplayName("REQ-1: should accept future transaction dates (spec requires valid format, not past-only)")
    void shouldAcceptFutureTransactionDate() throws Exception {
        CreatePurchaseRequest request = validRequest();
        request.setTransactionDate(LocalDate.now().plusMonths(3));

        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/purchases")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());
    }

    // Requirement #2: Retrieve with Currency Conversion (full flow)
    @Test
    @DisplayName("REQ-2: should convert to target currency using Treasury rate")
    void shouldConvertToCurrency() throws Exception {
        String id = storeAndGetId(validRequest()); // purchaseDate = 2024-03-15, amount = 149.99

        // rate must be on or before 2024-03-15
        stubTreasuryRate("Canada-Dollar", "1.354", "2024-03-15");

        mockMvc.perform(MockMvcRequestBuilders.get("/api/v1/purchases/{id}", id)
                        .param("currency", "Canada-Dollar"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.originalAmountUsd").value(149.99))
                .andExpect(jsonPath("$.currency").value("Canada-Dollar"))
                .andExpect(jsonPath("$.exchangeRate").value(1.354))
                // 149.99 * 1.354 = 203.086... rounded to 203.09
                .andExpect(jsonPath("$.convertedAmount").value(203.09))
                .andExpect(jsonPath("$.exchangeRateDate").value("2024-03-15"));
    }

    @Test
    @DisplayName("REQ-2: should use exchange rate on the purchase date (same day)")
    void shouldUseRateOnPurchaseDate() throws Exception {
        String id = storeAndGetId(validRequest()); // purchaseDate = 2024-03-15

        stubTreasuryRate("Mexico-Peso", "17.15", "2024-03-15"); // same day

        mockMvc.perform(MockMvcRequestBuilders.get("/api/v1/purchases/{id}", id)
                        .param("currency", "Mexico-Peso"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.exchangeRateDate").value("2024-03-15"));
    }

    @Test
    @DisplayName("REQ-2: should accept rate exactly 6 months before purchase date")
    void shouldAcceptRateAtSixMonthBoundary() throws Exception {
        String id = storeAndGetId(validRequest()); // purchaseDate = 2024-03-15

        // 6 months before 2024-03-15 = 2023-09-15
        stubTreasuryRate("Euro Zone-Euro", "0.920", "2023-09-15");

        mockMvc.perform(MockMvcRequestBuilders.get("/api/v1/purchases/{id}", id)
                        .param("currency", "Euro Zone-Euro"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.exchangeRateDate").value("2023-09-15"));
    }

    @Test
    @DisplayName("REQ-2: should return 422 when rate is older than 6 months")
    void shouldReturn422WhenRateOlderThanSixMonths() throws Exception {
        String id = storeAndGetId(validRequest()); // purchaseDate = 2024-03-15

        // 6 months + 1 day before = 2023-09-14 → should be rejected
        stubTreasuryRate("Japan-Yen", "150.0", "2023-09-14");

        mockMvc.perform(MockMvcRequestBuilders.get("/api/v1/purchases/{id}", id)
                        .param("currency", "Japan-Yen"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.error").value("CURRENCY_CONVERSION_UNAVAILABLE"))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("Japan-Yen")));
    }

    @Test
    @DisplayName("REQ-2: should return 422 when no exchange rate found for currency")
    void shouldReturn422WhenNoCurrencyRateFound() throws Exception {
        String id = storeAndGetId(validRequest());

        // Treasury returns empty data
        wireMock.stubFor(get(urlPathEqualTo(RATES_PATH))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("{\"data\":[],\"meta\":{\"count\":0}}")));

        mockMvc.perform(MockMvcRequestBuilders.get("/api/v1/purchases/{id}", id)
                        .param("currency", "Unknown-Currency"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.error").value("CURRENCY_CONVERSION_UNAVAILABLE"));
    }

    @Test
    @DisplayName("REQ-2: should return 404 when transaction does not exist")
    void shouldReturn404ForNonExistentTransaction() throws Exception {
        mockMvc.perform(MockMvcRequestBuilders.get("/api/v1/purchases/{id}", "00000000-0000-0000-0000-000000000000")
                        .param("currency", "Canada-Dollar"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("NOT_FOUND"));
    }

    @Test
    @DisplayName("REQ-2: converted amount is rounded to 2 decimal places")
    void convertedAmountRoundedToTwoDecimalPlaces() throws Exception {
        // purchaseAmount = 10.00, rate = 3.333 → 33.33
        CreatePurchaseRequest request = validRequest();
        request.setPurchaseAmount(new BigDecimal("10.00"));
        String id = storeAndGetId(request);

        stubTreasuryRate("Test-Currency", "3.333", "2024-03-15");

        mockMvc.perform(MockMvcRequestBuilders.get("/api/v1/purchases/{id}", id)
                        .param("currency", "Test-Currency"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.convertedAmount").value(33.33));
    }

    @Test
    @DisplayName("REQ-2: should return 503 when Treasury API is unavailable")
    void shouldReturn503WhenTreasuryApiDown() throws Exception {
        String id = storeAndGetId(validRequest());

        wireMock.stubFor(get(urlPathEqualTo(RATES_PATH))
                .willReturn(aResponse().withStatus(500)));

        mockMvc.perform(MockMvcRequestBuilders.get("/api/v1/purchases/{id}", id)
                        .param("currency", "Canada-Dollar"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.error").value("EXTERNAL_SERVICE_ERROR"));
    }

    private CreatePurchaseRequest validRequest() {
        return CreatePurchaseRequest.builder()
                .description("Office supplies")
                .transactionDate(LocalDate.of(2024, 3, 15))
                .purchaseAmount(new BigDecimal("149.99"))
                .build();
    }

    private String storeAndGetId(CreatePurchaseRequest request) throws Exception {
        MvcResult result = mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/purchases")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn();

        return objectMapper.readTree(result.getResponse().getContentAsString())
                .get("id").asText();
    }

    private void stubTreasuryRate(String currency, String rate, String recordDate) {
        String body = String.format("""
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
                        .withBody(body)));
    }
}