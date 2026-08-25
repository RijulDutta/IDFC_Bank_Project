package com.example.paymentgateway.controller;

import com.example.paymentgateway.dto.RefundRequest;
import com.example.paymentgateway.dto.RefundResponse;
import com.example.paymentgateway.security.SecurityUtils;
import com.example.paymentgateway.security.UserPrincipal;
import com.example.paymentgateway.service.RefundService;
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
@RequestMapping("/api/refunds")
@Tag(name = "Refunds", description = "Full and partial refunds with reversing ledger entries")
@SecurityRequirement(name = "bearerAuth")
public class RefundController {

    private final RefundService refundService;

    public RefundController(RefundService refundService) {
        this.refundService = refundService;
    }

    @PostMapping
    @Operation(summary = "Request a refund",
            description = "Supports partial refunds. Original payment is never deleted.")
    @ApiResponse(responseCode = "201", description = "Refund successful")
    @ApiResponse(responseCode = "400", description = "Invalid refund request")
    public ResponseEntity<RefundResponse> refund(@Valid @RequestBody RefundRequest request) {
        UserPrincipal principal = SecurityUtils.currentUser();
        return ResponseEntity.status(HttpStatus.CREATED).body(refundService.processRefund(principal, request));
    }

    @GetMapping("/{refundReference}")
    @Operation(summary = "Get refund by reference")
    public ResponseEntity<RefundResponse> get(@PathVariable String refundReference) {
        UserPrincipal principal = SecurityUtils.currentUser();
        return ResponseEntity.ok(refundService.getByReference(principal, refundReference));
    }
}
