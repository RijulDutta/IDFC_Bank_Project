package com.example.paymentgateway.service;

import com.example.paymentgateway.entity.Account;
import com.example.paymentgateway.entity.PaymentTransaction;
import com.example.paymentgateway.entity.TransactionStatus;
import com.example.paymentgateway.entity.TransactionType;
import com.example.paymentgateway.repository.AccountRepository;
import com.example.paymentgateway.repository.PaymentTransactionRepository;
import com.example.paymentgateway.util.ReferenceGenerator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

/**
 * Persists FAILED payment attempts in an independent transaction so the
 * failure record survives when the outer payment flow throws.
 */
@Service
public class PaymentFailureRecorder {

    private final PaymentTransactionRepository transactionRepository;
    private final AccountRepository accountRepository;

    public PaymentFailureRecorder(PaymentTransactionRepository transactionRepository,
                                  AccountRepository accountRepository) {
        this.transactionRepository = transactionRepository;
        this.accountRepository = accountRepository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public PaymentTransaction recordFailedPayment(Long customerAccountId,
                                                  Long merchantAccountId,
                                                  BigDecimal amount,
                                                  String currency,
                                                  String idempotencyKey,
                                                  String reason) {
        Account customerAccount = accountRepository.findById(customerAccountId).orElseThrow();
        Account merchantAccount = accountRepository.findById(merchantAccountId).orElseThrow();

        PaymentTransaction transaction = new PaymentTransaction();
        transaction.setTransactionReference(ReferenceGenerator.nextTransactionReference());
        transaction.setCustomerAccount(customerAccount);
        transaction.setMerchantAccount(merchantAccount);
        transaction.setAmount(amount);
        transaction.setCurrency(currency);
        transaction.setStatus(TransactionStatus.FAILED);
        transaction.setIdempotencyKey(idempotencyKey);
        transaction.setTransactionType(TransactionType.PAYMENT);
        transaction.setFailureReason(reason);
        return transactionRepository.save(transaction);
    }
}
