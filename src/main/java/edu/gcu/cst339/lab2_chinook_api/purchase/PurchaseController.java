package edu.gcu.cst339.lab2_chinook_api.purchase;

import java.net.URI;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/**
 * REST controller for recording a complete purchase at
 * {@code POST /api/invoices/purchase}.
 *
 * <p>Only an ADMIN can call this endpoint; the existing
 * {@code SecurityFilterChain} already restricts every non-GET {@code /api/**}
 * request to the ADMIN authority, so no role check is needed here. The request
 * body is validated with {@code @Valid} (HTTP 400 on failure), and the work is
 * delegated to {@link PurchaseService}.</p>
 */
@Tag(name = "Purchases", description = "Record a complete purchase (an invoice and all of its lines) in one operation")
@RestController
@RequestMapping("/api/invoices")
class PurchaseController {

    private final PurchaseService purchaseService;

    /**
     * Creates the controller. Spring injects the service through this constructor.
     *
     * @param purchaseService the service that records purchases
     */
    PurchaseController(PurchaseService purchaseService) {
        this.purchaseService = purchaseService;
    }

    /**
     * Handles {@code POST /api/invoices/purchase}.
     *
     * @param request the customer and items being purchased, read from the JSON body
     * @return the completed purchase (HTTP 201 Created) with a {@code Location}
     *         header pointing to {@code /api/invoices/{invoiceId}}
     */
    @Operation(summary = "Record a complete purchase",
            description = "Creates an invoice and one invoice line per item in a single transaction. "
                    + "Prices and the total are calculated from current track prices; the client cannot set them. "
                    + "Requires the ADMIN authority.")
    @ApiResponse(responseCode = "201", description = "Purchase recorded; body contains the invoice and its lines")
    @ApiResponse(responseCode = "400", description = "Invalid request: missing customerId, no items, quantity not positive, or a track listed twice")
    @ApiResponse(responseCode = "401", description = "Not authenticated")
    @ApiResponse(responseCode = "403", description = "Authenticated but not an ADMIN")
    @ApiResponse(responseCode = "404", description = "The customer or one of the tracks does not exist")
    @PostMapping("/purchase")
    ResponseEntity<PurchaseResponse> purchase(@Valid @RequestBody PurchaseRequest request) {
        PurchaseResponse response = purchaseService.purchase(request);
        return ResponseEntity
                .created(URI.create("/api/invoices/" + response.invoiceId()))
                .body(response);
    }

    /**
     * Reports an unknown customer or track as HTTP 404 Not Found.
     *
     * @param ex the exception naming what was not found
     * @return a 404 response whose body is the exception message
     */
    @ExceptionHandler(PurchaseNotFoundException.class)
    ResponseEntity<String> handleNotFound(PurchaseNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(ex.getMessage());
    }

    /**
     * Reports a request that breaks a purchase rule as HTTP 400 Bad Request.
     *
     * @param ex the exception describing the problem
     * @return a 400 response whose body is the exception message
     */
    @ExceptionHandler(InvalidPurchaseException.class)
    ResponseEntity<String> handleInvalid(InvalidPurchaseException ex) {
        return ResponseEntity.badRequest().body(ex.getMessage());
    }
}
