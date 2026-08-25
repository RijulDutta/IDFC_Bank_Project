package com.example.paymentgateway.controller;

import com.example.paymentgateway.dto.PaymentRequest;
import com.example.paymentgateway.dto.TransactionResponse;
import com.example.paymentgateway.security.SecurityUtils;
import com.example.paymentgateway.security.UserPrincipal;
import com.example.paymentgateway.service.PaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/payments")
@Tag(name = "Payments", description = "Idempotent payment processing with double-entry ledger")
@SecurityRequirement(name = "bearerAuth")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping
    @Operation(summary = "Process a payment",
            description = "Customer is taken from the JWT. Requires idempotencyKey. Debits customer, credits merchant, writes ledger entries atomically.")
    @ApiResponse(responseCode = "201", description = "Payment successful (or idempotent replay)")
    @ApiResponse(responseCode = "400", description = "Validation / insufficient balance / idempotency conflict")
    public ResponseEntity<TransactionResponse> pay(@Valid @RequestBody PaymentRequest request) {
        UserPrincipal principal = SecurityUtils.currentUser();
        TransactionResponse response = paymentService.processPayment(principal, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{transactionReference}")
    @Operation(summary = "Get payment by transaction reference")
    public ResponseEntity<TransactionResponse> get(@PathVariable String transactionReference) {
        UserPrincipal principal = SecurityUtils.currentUser();
        return ResponseEntity.ok(paymentService.getByReference(principal, transactionReference));
    }
}
