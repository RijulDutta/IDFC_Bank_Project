package com.example.paymentgateway.util;

import com.example.paymentgateway.dto.AccountResponse;
import com.example.paymentgateway.dto.LedgerEntryResponse;
import com.example.paymentgateway.dto.MerchantProfileResponse;
import com.example.paymentgateway.dto.RefundResponse;
import com.example.paymentgateway.dto.TransactionResponse;
import com.example.paymentgateway.dto.UserProfileResponse;
import com.example.paymentgateway.entity.Account;
import com.example.paymentgateway.entity.LedgerEntry;
import com.example.paymentgateway.entity.Merchant;
import com.example.paymentgateway.entity.PaymentTransaction;
import com.example.paymentgateway.entity.Refund;
import com.example.paymentgateway.entity.User;

import java.util.List;

public final class Mapper {

    private Mapper() {
    }

    public static UserProfileResponse toUserProfile(User user) {
        return new UserProfileResponse(user.getId(), user.getName(), user.getEmail(),
                user.getRole(), user.getCreatedAt());
    }

    public static AccountResponse toAccountResponse(Account account) {
        return new AccountResponse(
                account.getId(),
                account.getAccountNumber(),
                account.getBalance(),
                account.getCurrency(),
                account.getStatus(),
                account.getCreatedAt(),
                account.getUpdatedAt()
        );
    }

    public static MerchantProfileResponse toMerchantProfile(Merchant merchant) {
        return new MerchantProfileResponse(
                merchant.getId(),
                merchant.getName(),
                merchant.getEmail(),
                merchant.getCategory(),
                merchant.getStatus(),
                toAccountResponse(merchant.getAccount()),
                merchant.getCreatedAt()
        );
    }

    public static LedgerEntryResponse toLedgerEntry(LedgerEntry entry) {
        return new LedgerEntryResponse(
                entry.getId(),
                entry.getAccount().getId(),
                entry.getAccount().getAccountNumber(),
                entry.getEntryType(),
                entry.getAmount(),
                entry.getCreatedAt()
        );
    }

    public static TransactionResponse toTransactionResponse(PaymentTransaction txn, List<LedgerEntry> entries) {
        TransactionResponse response = new TransactionResponse();
        response.setId(txn.getId());
        response.setTransactionReference(txn.getTransactionReference());
        response.setCustomerAccountId(txn.getCustomerAccount().getId());
        response.setMerchantAccountId(txn.getMerchantAccount().getId());
        response.setAmount(txn.getAmount());
        response.setCurrency(txn.getCurrency());
        response.setStatus(txn.getStatus());
        response.setIdempotencyKey(txn.getIdempotencyKey());
        response.setTransactionType(txn.getTransactionType());
        response.setFailureReason(txn.getFailureReason());
        response.setCreatedAt(txn.getCreatedAt());
        if (entries != null) {
            response.setLedgerEntries(entries.stream().map(Mapper::toLedgerEntry).toList());
        }
        return response;
    }

    public static RefundResponse toRefundResponse(Refund refund) {
        return new RefundResponse(
                refund.getId(),
                refund.getRefundReference(),
                refund.getOriginalTransaction().getTransactionReference(),
                refund.getRefundTransaction().getTransactionReference(),
                refund.getAmount(),
                refund.getStatus(),
                refund.getCreatedAt()
        );
    }
}
