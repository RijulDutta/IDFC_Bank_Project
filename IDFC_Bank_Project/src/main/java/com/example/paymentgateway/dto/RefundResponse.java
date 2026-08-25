package com.example.paymentgateway.dto;

import com.example.paymentgateway.entity.TransactionStatus;

import java.math.BigDecimal;
import java.time.Instant;

public class RefundResponse {

    private Long id;
    private String refundReference;
    private String originalTransactionReference;
    private String refundTransactionReference;
    private BigDecimal amount;
    private TransactionStatus status;
    private Instant createdAt;

    public RefundResponse(Long id, String refundReference, String originalTransactionReference,
                          String refundTransactionReference, BigDecimal amount,
                          TransactionStatus status, Instant createdAt) {
        this.id = id;
        this.refundReference = refundReference;
        this.originalTransactionReference = originalTransactionReference;
        this.refundTransactionReference = refundTransactionReference;
        this.amount = amount;
        this.status = status;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public String getRefundReference() {
        return refundReference;
    }

    public String getOriginalTransactionReference() {
        return originalTransactionReference;
    }

    public String getRefundTransactionReference() {
        return refundTransactionReference;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public TransactionStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
