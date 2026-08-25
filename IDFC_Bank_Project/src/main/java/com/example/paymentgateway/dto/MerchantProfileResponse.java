package com.example.paymentgateway.dto;

import com.example.paymentgateway.entity.MerchantStatus;

import java.math.BigDecimal;
import java.time.Instant;

public class MerchantProfileResponse {

    private Long id;
    private String name;
    private String email;
    private String category;
    private MerchantStatus status;
    private AccountResponse account;
    private Instant createdAt;

    public MerchantProfileResponse(Long id, String name, String email, String category,
                                   MerchantStatus status, AccountResponse account, Instant createdAt) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.category = category;
        this.status = status;
        this.account = account;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public String getCategory() {
        return category;
    }

    public MerchantStatus getStatus() {
        return status;
    }

    public AccountResponse getAccount() {
        return account;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
