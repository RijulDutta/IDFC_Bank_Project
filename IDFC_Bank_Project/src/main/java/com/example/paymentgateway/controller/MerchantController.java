package com.example.paymentgateway.controller;

import com.example.paymentgateway.dto.MerchantProfileResponse;
import com.example.paymentgateway.dto.MerchantSummaryResponse;
import com.example.paymentgateway.dto.TransactionResponse;
import com.example.paymentgateway.security.SecurityUtils;
import com.example.paymentgateway.security.UserPrincipal;
import com.example.paymentgateway.service.MerchantService;
import com.example.paymentgateway.service.PaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/merchant")
@Tag(name = "Merchant", description = "Merchant profile, payments received, and summary stats")
@SecurityRequirement(name = "bearerAuth")
public class MerchantController {

    private final MerchantService merchantService;
    private final PaymentService paymentService;

    public MerchantController(MerchantService merchantService, PaymentService paymentService) {
        this.merchantService = merchantService;
        this.paymentService = paymentService;
    }

    @GetMapping("/profile")
    @Operation(summary = "Get own merchant profile")
    public ResponseEntity<MerchantProfileResponse> profile() {
        UserPrincipal principal = SecurityUtils.currentUser();
        return ResponseEntity.ok(merchantService.getProfile(principal));
    }

    @GetMapping("/transactions")
    @Operation(summary = "List payments/refunds for this merchant")
    public ResponseEntity<List<TransactionResponse>> transactions() {
        UserPrincipal principal = SecurityUtils.currentUser();
        return ResponseEntity.ok(paymentService.listMerchantTransactions(principal));
    }

    @GetMapping("/summary")
    @Operation(summary = "Basic payment statistics for this merchant")
    public ResponseEntity<MerchantSummaryResponse> summary() {
        UserPrincipal principal = SecurityUtils.currentUser();
        return ResponseEntity.ok(merchantService.getSummary(principal));
    }
}
