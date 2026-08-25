package com.example.paymentgateway.controller;

import com.example.paymentgateway.dto.AdminSummaryResponse;
import com.example.paymentgateway.dto.MerchantProfileResponse;
import com.example.paymentgateway.dto.ReconciliationResponse;
import com.example.paymentgateway.dto.TransactionResponse;
import com.example.paymentgateway.dto.UserProfileResponse;
import com.example.paymentgateway.service.AdminService;
import com.example.paymentgateway.service.PaymentService;
import com.example.paymentgateway.service.ReconciliationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
@Tag(name = "Admin", description = "System-level views: users, merchants, transactions, reconciliation")
@SecurityRequirement(name = "bearerAuth")
public class AdminController {

    private final AdminService adminService;
    private final PaymentService paymentService;
    private final ReconciliationService reconciliationService;

    public AdminController(AdminService adminService,
                           PaymentService paymentService,
                           ReconciliationService reconciliationService) {
        this.adminService = adminService;
        this.paymentService = paymentService;
        this.reconciliationService = reconciliationService;
    }

    @GetMapping("/users")
    @Operation(summary = "List all users")
    public ResponseEntity<List<UserProfileResponse>> users() {
        return ResponseEntity.ok(adminService.listUsers());
    }

    @GetMapping("/merchants")
    @Operation(summary = "List all merchants")
    public ResponseEntity<List<MerchantProfileResponse>> merchants() {
        return ResponseEntity.ok(adminService.listMerchants());
    }

    @GetMapping("/transactions")
    @Operation(summary = "List all transactions")
    public ResponseEntity<List<TransactionResponse>> transactions() {
        return ResponseEntity.ok(paymentService.listAllTransactions());
    }

    @GetMapping("/reconciliation")
    @Operation(summary = "Run simulated reconciliation against an external feed")
    public ResponseEntity<ReconciliationResponse> reconciliation() {
        return ResponseEntity.ok(reconciliationService.reconcile());
    }

    @GetMapping("/summary")
    @Operation(summary = "System-level payment statistics")
    public ResponseEntity<AdminSummaryResponse> summary() {
        return ResponseEntity.ok(adminService.getSummary());
    }
}
