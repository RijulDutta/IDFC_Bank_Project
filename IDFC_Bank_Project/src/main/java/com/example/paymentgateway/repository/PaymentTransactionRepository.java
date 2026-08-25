package com.example.paymentgateway.repository;

import com.example.paymentgateway.entity.Account;
import com.example.paymentgateway.entity.PaymentTransaction;
import com.example.paymentgateway.entity.TransactionStatus;
import com.example.paymentgateway.entity.TransactionType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PaymentTransactionRepository extends JpaRepository<PaymentTransaction, Long> {

    Optional<PaymentTransaction> findByTransactionReference(String transactionReference);

    Optional<PaymentTransaction> findByIdempotencyKey(String idempotencyKey);

    List<PaymentTransaction> findByCustomerAccountOrderByCreatedAtDesc(Account customerAccount);

    List<PaymentTransaction> findByMerchantAccountOrderByCreatedAtDesc(Account merchantAccount);

    List<PaymentTransaction> findByStatusAndTransactionType(TransactionStatus status, TransactionType type);

    long countByStatus(TransactionStatus status);
}
