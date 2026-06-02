package com.wex.transactions.controller;

import com.wex.transactions.exception.CurrencyConversionUnavailableException;
import com.wex.transactions.exception.PurchaseTransactionNotFoundException;
import com.wex.transactions.exception.TreasuryApiException;
import com.wex.transactions.service.PurchaseTransactionService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.UUID;

import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(PurchaseTransactionController.class)
@DisplayName("GlobalExceptionHandler")
class GlobalExceptionHandlerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private PurchaseTransactionService service;

    private static final UUID ID = UUID.fromString("00000000-0000-0000-0000-000000000001");

    @Test
    @DisplayName("404 response has correct structure and no stack trace")
    void notFoundHasCorrectStructure() throws Exception {
        when(service.retrieveWithConversion(any(), any()))
                .thenThrow(new PurchaseTransactionNotFoundException(ID));

        mockMvc.perform(get("/api/v1/purchases/{id}", ID).param("currency", "Canada-Dollar"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("NOT_FOUND"))
                .andExpect(jsonPath("$.message").isNotEmpty())
                .andExpect(jsonPath("$.path").value(containsString("/api/v1/purchases")))
                .andExpect(jsonPath("$.trace").doesNotExist());
    }

    @Test
    @DisplayName("422 response has correct structure for currency unavailable")
    void currencyUnavailableHasCorrectStructure() throws Exception {
        when(service.retrieveWithConversion(any(), any()))
                .thenThrow(new CurrencyConversionUnavailableException("Fake-Currency", LocalDate.of(2024, 1, 1)));

        mockMvc.perform(get("/api/v1/purchases/{id}", ID).param("currency", "Fake-Currency"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.status").value(422))
                .andExpect(jsonPath("$.error").value("CURRENCY_CONVERSION_UNAVAILABLE"))
                .andExpect(jsonPath("$.message").value(containsString("Fake-Currency")))
                .andExpect(jsonPath("$.trace").doesNotExist());
    }

    @Test
    @DisplayName("503 response returned when Treasury API throws TreasuryApiException")
    void treasuryApiExceptionProduces503() throws Exception {
        when(service.retrieveWithConversion(any(), any()))
                .thenThrow(new TreasuryApiException("downstream error"));

        mockMvc.perform(get("/api/v1/purchases/{id}", ID).param("currency", "Canada-Dollar"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value(503))
                .andExpect(jsonPath("$.error").value("EXTERNAL_SERVICE_ERROR"))
                // Downstream detail must NOT be leaked to client
                .andExpect(jsonPath("$.message").value(not(containsString("downstream error"))))
                .andExpect(jsonPath("$.trace").doesNotExist());
    }

    @Test
    @DisplayName("500 response for unexpected RuntimeException with no detail leaked")
    void unexpectedExceptionProduces500() throws Exception {
        when(service.retrieveWithConversion(any(), any()))
                .thenThrow(new RuntimeException("internal NPE details"));

        mockMvc.perform(get("/api/v1/purchases/{id}", ID).param("currency", "Canada-Dollar"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.error").value("INTERNAL_ERROR"))
                .andExpect(jsonPath("$.message").value(not(containsString("NPE"))))
                .andExpect(jsonPath("$.trace").doesNotExist());
    }

    @Test
    @DisplayName("400 validation error response includes fieldErrors array")
    void validationErrorIncludesFieldErrors() throws Exception {
        String body = """
                {
                  "description": "%s",
                  "transactionDate": "2024-03-15",
                  "purchaseAmount": 10.00
                }
                """.formatted("X".repeat(51));

        mockMvc.perform(post("/api/v1/purchases")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.fieldErrors").isArray())
                .andExpect(jsonPath("$.fieldErrors", hasSize(greaterThanOrEqualTo(1))))
                .andExpect(jsonPath("$.fieldErrors[0].field").isNotEmpty())
                .andExpect(jsonPath("$.fieldErrors[0].message").isNotEmpty());
    }

    @Test
    @DisplayName("400 for malformed JSON has no fieldErrors")
    void malformedJsonHasNoFieldErrors() throws Exception {
        mockMvc.perform(post("/api/v1/purchases")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{bad}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("MALFORMED_REQUEST"))
                .andExpect(jsonPath("$.fieldErrors").doesNotExist());
    }
}
