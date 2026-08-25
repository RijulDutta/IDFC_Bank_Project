package com.example.paymentgateway.service;

import com.example.paymentgateway.dto.ReconciliationResponse;
import com.example.paymentgateway.entity.PaymentTransaction;
import com.example.paymentgateway.entity.TransactionStatus;
import com.example.paymentgateway.entity.TransactionType;
import com.example.paymentgateway.repository.PaymentTransactionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class ReconciliationService {

    private static final Logger log = LoggerFactory.getLogger(ReconciliationService.class);

    private final PaymentTransactionRepository transactionRepository;
    private final ExternalTransactionSource externalTransactionSource;

    public ReconciliationService(PaymentTransactionRepository transactionRepository,
                                 ExternalTransactionSource externalTransactionSource) {
        this.transactionRepository = transactionRepository;
        this.externalTransactionSource = externalTransactionSource;
    }

    @Transactional(readOnly = true)
    public ReconciliationResponse reconcile() {
        List<PaymentTransaction> internal = transactionRepository
                .findByStatusAndTransactionType(TransactionStatus.SUCCESS, TransactionType.PAYMENT);

        Map<String, BigDecimal> internalMap = new HashMap<>();
        for (PaymentTransaction txn : internal) {
            internalMap.put(txn.getTransactionReference(), txn.getAmount());
        }

        Map<String, BigDecimal> externalMap = externalTransactionSource.loadExternalTransactions(internal);

        Set<String> allKeys = new HashSet<>();
        allKeys.addAll(internalMap.keySet());
        allKeys.addAll(externalMap.keySet());

        int matched = 0;
        int amountMismatches = 0;
        int missingInternal = 0;
        int missingExternal = 0;
        List<ReconciliationResponse.ReconciliationDetail> details = new ArrayList<>();

        for (String ref : allKeys) {
            boolean hasInternal = internalMap.containsKey(ref);
            boolean hasExternal = externalMap.containsKey(ref);

            if (hasInternal && hasExternal) {
                BigDecimal internalAmt = internalMap.get(ref);
                BigDecimal externalAmt = externalMap.get(ref);
                if (internalAmt.compareTo(externalAmt) == 0) {
                    matched++;
                    details.add(new ReconciliationResponse.ReconciliationDetail(
                            ref, "MATCHED", internalAmt, externalAmt));
                } else {
                    amountMismatches++;
                    details.add(new ReconciliationResponse.ReconciliationDetail(
                            ref, "AMOUNT_MISMATCH", internalAmt, externalAmt));
                }
            } else if (hasInternal) {
                missingExternal++;
                details.add(new ReconciliationResponse.ReconciliationDetail(
                        ref, "MISSING_EXTERNAL", internalMap.get(ref), null));
            } else {
                missingInternal++;
                details.add(new ReconciliationResponse.ReconciliationDetail(
                        ref, "MISSING_INTERNAL", null, externalMap.get(ref)));
            }
        }

        ReconciliationResponse response = new ReconciliationResponse();
        response.setMatched(matched);
        response.setAmountMismatches(amountMismatches);
        response.setMissingInternal(missingInternal);
        response.setMissingExternal(missingExternal);
        response.setDetails(details);

        log.info("Reconciliation result matched={} mismatches={} missingInternal={} missingExternal={}",
                matched, amountMismatches, missingInternal, missingExternal);
        return response;
    }
}
