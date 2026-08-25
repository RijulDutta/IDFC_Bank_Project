package com.example.paymentgateway.controller;

import com.example.paymentgateway.dto.AccountResponse;
import com.example.paymentgateway.dto.TransactionResponse;
import com.example.paymentgateway.dto.UserProfileResponse;
import com.example.paymentgateway.security.SecurityUtils;
import com.example.paymentgateway.security.UserPrincipal;
import com.example.paymentgateway.service.CustomerService;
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
@RequestMapping("/api/customer")
@Tag(name = "Customer", description = "Customer profile, account, and transactions")
@SecurityRequirement(name = "bearerAuth")
public class CustomerController {

    private final CustomerService customerService;
    private final PaymentService paymentService;

    public CustomerController(CustomerService customerService, PaymentService paymentService) {
        this.customerService = customerService;
        this.paymentService = paymentService;
    }

    @GetMapping("/profile")
    @Operation(summary = "Get own customer profile")
    public ResponseEntity<UserProfileResponse> profile() {
        UserPrincipal principal = SecurityUtils.currentUser();
        return ResponseEntity.ok(customerService.getProfile(principal));
    }

    @GetMapping("/account")
    @Operation(summary = "Get own payment account and balance")
    public ResponseEntity<AccountResponse> account() {
        UserPrincipal principal = SecurityUtils.currentUser();
        return ResponseEntity.ok(customerService.getAccount(principal));
    }

    @GetMapping("/transactions")
    @Operation(summary = "List own transactions (derived from JWT, not URL params)")
    public ResponseEntity<List<TransactionResponse>> transactions() {
        UserPrincipal principal = SecurityUtils.currentUser();
        return ResponseEntity.ok(paymentService.listCustomerTransactions(principal));
    }
}
