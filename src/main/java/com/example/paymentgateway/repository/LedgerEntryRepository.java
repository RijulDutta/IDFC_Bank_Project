package com.example.paymentgateway.repository;

import com.example.paymentgateway.entity.LedgerEntry;
import com.example.paymentgateway.entity.PaymentTransaction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LedgerEntryRepository extends JpaRepository<LedgerEntry, Long> {
    List<LedgerEntry> findByTransaction(PaymentTransaction transaction);
    List<LedgerEntry> findByTransactionId(Long transactionId);
}
