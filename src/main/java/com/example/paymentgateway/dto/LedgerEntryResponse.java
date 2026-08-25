package com.example.paymentgateway.dto;

import com.example.paymentgateway.entity.EntryType;

import java.math.BigDecimal;
import java.time.Instant;

public class LedgerEntryResponse {

    private Long id;
    private Long accountId;
    private String accountNumber;
    private EntryType entryType;
    private BigDecimal amount;
    private Instant createdAt;

    public LedgerEntryResponse(Long id, Long accountId, String accountNumber, EntryType entryType,
                               BigDecimal amount, Instant createdAt) {
        this.id = id;
        this.accountId = accountId;
        this.accountNumber = accountNumber;
        this.entryType = entryType;
        this.amount = amount;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public Long getAccountId() {
        return accountId;
    }

    public String getAccountNumber() {
        return accountNumber;
    }

    public EntryType getEntryType() {
        return entryType;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
