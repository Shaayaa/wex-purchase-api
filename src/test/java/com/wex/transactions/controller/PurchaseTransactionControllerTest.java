package com.wex.transactions.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.wex.transactions.dto.request.CreatePurchaseRequest;
import com.wex.transactions.dto.response.ConvertedPurchaseResponse;
import com.wex.transactions.dto.response.PurchaseResponse;
import com.wex.transactions.exception.CurrencyConversionUnavailableException;
import com.wex.transactions.exception.PurchaseTransactionNotFoundException;
import com.wex.transactions.service.PurchaseTransactionService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(PurchaseTransactionController.class)
@DisplayName("PurchaseTransactionController")
class PurchaseTransactionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private PurchaseTransactionService service;

    private static final UUID TRANSACTION_ID = UUID.fromString("550e8400-e29b-41d4-a716-446655440000");
    private static final LocalDate PURCHASE_DATE = LocalDate.of(2024, 3, 15);

    @Nested
    @DisplayName("POST /api/v1/purchases")
    class StorePurchase {

        @Test
        @DisplayName("201 - stores valid transaction and returns location with ID")
        void shouldReturn201ForValidRequest() throws Exception {
            CreatePurchaseRequest request = validRequest();
            PurchaseResponse response = PurchaseResponse.builder()
                    .id(TRANSACTION_ID)
                    .description("Office supplies")
                    .transactionDate(PURCHASE_DATE)
                    .purchaseAmount(new BigDecimal("149.99"))
                    .build();

            when(service.storePurchase(any())).thenReturn(response);

            mockMvc.perform(post("/api/v1/purchases")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.id").value(TRANSACTION_ID.toString()))
                    .andExpect(jsonPath("$.description").value("Office supplies"))
                    .andExpect(jsonPath("$.transactionDate").value("2024-03-15"))
                    .andExpect(jsonPath("$.purchaseAmount").value(149.99));
        }

        @Test
        @DisplayName("400 - returns validation error when description exceeds 50 characters")
        void shouldReturn400WhenDescriptionTooLong() throws Exception {
            CreatePurchaseRequest request = validRequest();
            request.setDescription("A".repeat(51));

            mockMvc.perform(post("/api/v1/purchases")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error").value("VALIDATION_ERROR"))
                    .andExpect(jsonPath("$.fieldErrors[0].field").value("description"))
                    .andExpect(jsonPath("$.fieldErrors[0].message").value(containsString("50")));
        }

        @Test
        @DisplayName("400 - returns validation error when description is blank")
        void shouldReturn400WhenDescriptionBlank() throws Exception {
            CreatePurchaseRequest request = validRequest();
            request.setDescription("   ");

            mockMvc.perform(post("/api/v1/purchases")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error").value("VALIDATION_ERROR"))
                    .andExpect(jsonPath("$.fieldErrors[?(@.field=='description')]").exists());
        }

        @Test
        @DisplayName("400 - returns validation error when transaction date is missing")
        void shouldReturn400WhenDateMissing() throws Exception {
            CreatePurchaseRequest request = validRequest();
            request.setTransactionDate(null);

            mockMvc.perform(post("/api/v1/purchases")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.fieldErrors[?(@.field=='transactionDate')]").exists());
        }

        @Test
        @DisplayName("400 - returns error when transaction date has invalid format")
        void shouldReturn400WhenDateFormatInvalid() throws Exception {
            // Raw JSON with a non-date string - Jackson cannot parse it to LocalDate
            String body = """
                    {
                      "description": "Office supplies",
                      "transactionDate": "not-a-date",
                      "purchaseAmount": 149.99
                    }
                    """;

            mockMvc.perform(post("/api/v1/purchases")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("201 - accepts future transaction date (spec only requires valid format)")
        void shouldAcceptFutureTransactionDate() throws Exception {
            CreatePurchaseRequest request = validRequest();
            request.setTransactionDate(LocalDate.now().plusYears(1));

            when(service.storePurchase(any())).thenReturn(PurchaseResponse.builder()
                    .id(TRANSACTION_ID)
                    .description("Office supplies")
                    .transactionDate(request.getTransactionDate())
                    .purchaseAmount(new BigDecimal("149.99"))
                    .build());

            mockMvc.perform(post("/api/v1/purchases")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isCreated());
        }

        @Test
        @DisplayName("400 - returns validation error when purchase amount is zero")
        void shouldReturn400WhenAmountIsZero() throws Exception {
            CreatePurchaseRequest request = validRequest();
            request.setPurchaseAmount(BigDecimal.ZERO);

            mockMvc.perform(post("/api/v1/purchases")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.fieldErrors[?(@.field=='purchaseAmount')]").exists());
        }

        @Test
        @DisplayName("400 - returns validation error when purchase amount is negative")
        void shouldReturn400WhenAmountIsNegative() throws Exception {
            CreatePurchaseRequest request = validRequest();
            request.setPurchaseAmount(new BigDecimal("-1.00"));

            mockMvc.perform(post("/api/v1/purchases")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.fieldErrors[?(@.field=='purchaseAmount')]").exists());
        }

        @Test
        @DisplayName("400 - returns error when request body is malformed JSON")
        void shouldReturn400WhenBodyMalformed() throws Exception {
            mockMvc.perform(post("/api/v1/purchases")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{invalid json}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error").value("MALFORMED_REQUEST"));
        }

        @Test
        @DisplayName("400 - response body never contains a stack trace")
        void shouldNeverExposeStackTrace() throws Exception {
            mockMvc.perform(post("/api/v1/purchases")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{invalid json}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.trace").doesNotExist());
        }
    }

    @Nested
    @DisplayName("GET /api/v1/purchases/{id}")
    class RetrievePurchase {

        @Test
        @DisplayName("200 - returns converted transaction")
        void shouldReturn200WithConvertedTransaction() throws Exception {
            ConvertedPurchaseResponse response = ConvertedPurchaseResponse.builder()
                    .id(TRANSACTION_ID)
                    .description("Office supplies")
                    .transactionDate(PURCHASE_DATE)
                    .originalAmountUsd(new BigDecimal("149.99"))
                    .currency("Canada-Dollar")
                    .exchangeRate(new BigDecimal("1.354"))
                    .exchangeRateDate(PURCHASE_DATE)
                    .convertedAmount(new BigDecimal("203.15"))
                    .build();

            when(service.retrieveWithConversion(TRANSACTION_ID, "Canada-Dollar")).thenReturn(response);

            mockMvc.perform(get("/api/v1/purchases/{id}", TRANSACTION_ID)
                            .param("currency", "Canada-Dollar"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(TRANSACTION_ID.toString()))
                    .andExpect(jsonPath("$.description").value("Office supplies"))
                    .andExpect(jsonPath("$.originalAmountUsd").value(149.99))
                    .andExpect(jsonPath("$.currency").value("Canada-Dollar"))
                    .andExpect(jsonPath("$.exchangeRate").value(1.354))
                    .andExpect(jsonPath("$.convertedAmount").value(203.15));
        }

        @Test
        @DisplayName("404 - returns not found when transaction does not exist")
        void shouldReturn404WhenTransactionNotFound() throws Exception {
            when(service.retrieveWithConversion(any(), any()))
                    .thenThrow(new PurchaseTransactionNotFoundException(TRANSACTION_ID));

            mockMvc.perform(get("/api/v1/purchases/{id}", TRANSACTION_ID)
                            .param("currency", "Canada-Dollar"))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.error").value("NOT_FOUND"))
                    .andExpect(jsonPath("$.message").value(containsString(TRANSACTION_ID.toString())));
        }

        @Test
        @DisplayName("422 - returns unprocessable when currency conversion unavailable")
        void shouldReturn422WhenCurrencyConversionUnavailable() throws Exception {
            when(service.retrieveWithConversion(any(), eq("Unknown-Currency")))
                    .thenThrow(new CurrencyConversionUnavailableException("Unknown-Currency", PURCHASE_DATE));

            mockMvc.perform(get("/api/v1/purchases/{id}", TRANSACTION_ID)
                            .param("currency", "Unknown-Currency"))
                    .andExpect(status().isUnprocessableEntity())
                    .andExpect(jsonPath("$.error").value("CURRENCY_CONVERSION_UNAVAILABLE"))
                    .andExpect(jsonPath("$.message").value(containsString("Unknown-Currency")));
        }

        @Test
        @DisplayName("400 - returns error when ID is not a valid UUID")
        void shouldReturn400WhenIdIsInvalidUuid() throws Exception {
            mockMvc.perform(get("/api/v1/purchases/not-a-uuid")
                            .param("currency", "Canada-Dollar"))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("400 - returns error when currency parameter is missing")
        void shouldReturn400WhenCurrencyParamMissing() throws Exception {
            mockMvc.perform(get("/api/v1/purchases/{id}", TRANSACTION_ID))
                    .andExpect(status().isBadRequest());
        }
    }

    private CreatePurchaseRequest validRequest() {
        return CreatePurchaseRequest.builder()
                .description("Office supplies")
                .transactionDate(PURCHASE_DATE)
                .purchaseAmount(new BigDecimal("149.99"))
                .build();
    }
}
