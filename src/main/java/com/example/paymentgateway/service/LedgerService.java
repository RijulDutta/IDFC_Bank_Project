package com.example.paymentgateway.service;

import com.example.paymentgateway.entity.Account;
import com.example.paymentgateway.entity.EntryType;
import com.example.paymentgateway.entity.LedgerEntry;
import com.example.paymentgateway.entity.PaymentTransaction;
import com.example.paymentgateway.repository.LedgerEntryRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

@Service
public class LedgerService {

    private final LedgerEntryRepository ledgerEntryRepository;

    public LedgerService(LedgerEntryRepository ledgerEntryRepository) {
        this.ledgerEntryRepository = ledgerEntryRepository;
    }

    /**
     * Creates balanced double-entry ledger rows for a payment:
     * customer DEBIT, merchant CREDIT.
     */
    public void createDoubleEntry(PaymentTransaction transaction,
                                  Account debitAccount,
                                  Account creditAccount,
                                  BigDecimal amount) {
        LedgerEntry debit = new LedgerEntry();
        debit.setTransaction(transaction);
        debit.setAccount(debitAccount);
        debit.setEntryType(EntryType.DEBIT);
        debit.setAmount(amount);

        LedgerEntry credit = new LedgerEntry();
        credit.setTransaction(transaction);
        credit.setAccount(creditAccount);
        credit.setEntryType(EntryType.CREDIT);
        credit.setAmount(amount);

        ledgerEntryRepository.save(debit);
        ledgerEntryRepository.save(credit);
    }

    /**
     * Creates reversing entries for a refund:
     * merchant DEBIT, customer CREDIT.
     */
    public void createRefundEntries(PaymentTransaction refundTransaction,
                                    Account merchantAccount,
                                    Account customerAccount,
                                    BigDecimal amount) {
        createDoubleEntry(refundTransaction, merchantAccount, customerAccount, amount);
    }
}
