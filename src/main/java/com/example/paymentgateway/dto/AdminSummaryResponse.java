package com.example.paymentgateway.dto;

import java.math.BigDecimal;

public class AdminSummaryResponse {

    private long totalUsers;
    private long totalMerchants;
    private long totalTransactions;
    private long successfulPayments;
    private long failedPayments;
    private long refundedPayments;
    private BigDecimal totalPaymentVolume;

    public AdminSummaryResponse(long totalUsers, long totalMerchants, long totalTransactions,
                                long successfulPayments, long failedPayments, long refundedPayments,
                                BigDecimal totalPaymentVolume) {
        this.totalUsers = totalUsers;
        this.totalMerchants = totalMerchants;
        this.totalTransactions = totalTransactions;
        this.successfulPayments = successfulPayments;
        this.failedPayments = failedPayments;
        this.refundedPayments = refundedPayments;
        this.totalPaymentVolume = totalPaymentVolume;
    }

    public long getTotalUsers() {
        return totalUsers;
    }

    public long getTotalMerchants() {
        return totalMerchants;
    }

    public long getTotalTransactions() {
        return totalTransactions;
    }

    public long getSuccessfulPayments() {
        return successfulPayments;
    }

    public long getFailedPayments() {
        return failedPayments;
    }

    public long getRefundedPayments() {
        return refundedPayments;
    }

    public BigDecimal getTotalPaymentVolume() {
        return totalPaymentVolume;
    }
}
