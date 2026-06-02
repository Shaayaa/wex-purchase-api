package com.wex.transactions.controller;

import com.wex.transactions.dto.request.CreatePurchaseRequest;
import com.wex.transactions.dto.response.ApiErrorResponse;
import com.wex.transactions.dto.response.ConvertedPurchaseResponse;
import com.wex.transactions.dto.response.PurchaseResponse;
import com.wex.transactions.service.PurchaseTransactionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/v1/purchases")
@RequiredArgsConstructor
@Tag(name = "Purchase Transactions", description = "Store and retrieve purchase transactions with currency conversion")
public class PurchaseTransactionController {

    private final PurchaseTransactionService service;

    @Operation(
        summary = "Store a purchase transaction",
        description = """
            Accepts and persists a purchase transaction.
            
            - Description must not exceed 50 characters
            - Transaction date must be a valid past or present date (yyyy-MM-dd)
            - Purchase amount must be positive, stored rounded to the nearest cent
            
            Returns the stored transaction with its generated unique identifier (UUID).
            """
    )
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Transaction stored successfully",
            content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                schema = @Schema(implementation = PurchaseResponse.class))),
        @ApiResponse(responseCode = "400", description = "Validation error",
            content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                schema = @Schema(implementation = ApiErrorResponse.class),
                examples = @ExampleObject(value = """
                    {
                      "timestamp": "2024-03-15T10:30:00",
                      "status": 400,
                      "error": "VALIDATION_ERROR",
                      "message": "Request validation failed. See fieldErrors for details.",
                      "path": "/api/v1/purchases",
                      "fieldErrors": [
                        {
                          "field": "description",
                          "rejectedValue": "This is a very long description that clearly exceeds fifty chars",
                          "message": "Description must not exceed 50 characters"
                        }
                      ]
                    }
                    """)))
    })
    @PostMapping(
        consumes = MediaType.APPLICATION_JSON_VALUE,
        produces = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<PurchaseResponse> storePurchase(
            @Valid @RequestBody CreatePurchaseRequest request) {

        log.debug("POST /api/v1/purchases - request received");
        PurchaseResponse response = service.storePurchase(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @Operation(
        summary = "Retrieve a purchase transaction with currency conversion",
        description = """
            Retrieves a stored purchase transaction and converts the USD amount
            to the specified currency using the Treasury Reporting Rates of Exchange API.
            
            The currency parameter must match a valid `country_currency_desc` value from the
            Treasury API (e.g., "Canada-Dollar", "Mexico-Peso", "Euro Zone-Euro").
            
            Exchange rate rules:
            - The rate used is the most recent rate that is on or before the purchase date
            - The rate must be within 6 months of the purchase date
            - If no valid rate exists, a 422 error is returned
            """
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Transaction retrieved and converted successfully",
            content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                schema = @Schema(implementation = ConvertedPurchaseResponse.class))),
        @ApiResponse(responseCode = "404", description = "Transaction not found",
            content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                schema = @Schema(implementation = ApiErrorResponse.class))),
        @ApiResponse(responseCode = "422", description = "Currency conversion unavailable",
            content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                schema = @Schema(implementation = ApiErrorResponse.class),
                examples = @ExampleObject(value = """
                    {
                      "timestamp": "2024-03-15T10:30:00",
                      "status": 422,
                      "error": "CURRENCY_CONVERSION_UNAVAILABLE",
                      "message": "The purchase cannot be converted to the target currency 'Unknown-Currency'. No exchange rate is available within 6 months on or before the purchase date: 2024-03-15",
                      "path": "/api/v1/purchases/550e8400-e29b-41d4-a716-446655440000"
                    }
                    """))),
        @ApiResponse(responseCode = "503", description = "Treasury API unavailable",
            content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @GetMapping(
        value = "/{id}",
        produces = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<ConvertedPurchaseResponse> retrievePurchase(
            @Parameter(description = "UUID of the stored transaction", required = true,
                example = "550e8400-e29b-41d4-a716-446655440000")
            @PathVariable UUID id,

            @Parameter(description = "Target currency (Treasury API country_currency_desc value)",
                required = true, example = "Canada-Dollar")
            @RequestParam String currency) {

        log.debug("GET /api/v1/purchases/{} - currency={}", id, currency);
        ConvertedPurchaseResponse response = service.retrieveWithConversion(id, currency);
        return ResponseEntity.ok(response);
    }
}
