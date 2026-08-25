package com.example.paymentgateway.dto;

import java.math.BigDecimal;

public class MerchantSummaryResponse {

    private Long merchantId;
    private String merchantName;
    private long successfulPayments;
    private BigDecimal totalReceived;
    private BigDecimal currentBalance;
    private long refundCount;
    private BigDecimal totalRefunded;

    public MerchantSummaryResponse(Long merchantId, String merchantName, long successfulPayments,
                                   BigDecimal totalReceived, BigDecimal currentBalance,
                                   long refundCount, BigDecimal totalRefunded) {
        this.merchantId = merchantId;
        this.merchantName = merchantName;
        this.successfulPayments = successfulPayments;
        this.totalReceived = totalReceived;
        this.currentBalance = currentBalance;
        this.refundCount = refundCount;
        this.totalRefunded = totalRefunded;
    }

    public Long getMerchantId() {
        return merchantId;
    }

    public String getMerchantName() {
        return merchantName;
    }

    public long getSuccessfulPayments() {
        return successfulPayments;
    }

    public BigDecimal getTotalReceived() {
        return totalReceived;
    }

    public BigDecimal getCurrentBalance() {
        return currentBalance;
    }

    public long getRefundCount() {
        return refundCount;
    }

    public BigDecimal getTotalRefunded() {
        return totalRefunded;
    }
}
