package com.example.paymentgateway.service;

import com.example.paymentgateway.entity.PaymentTransaction;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Simulated external settlement feed. In production this would come from a
 * payment network file; here we derive a mock feed from internal SUCCESS
 * payments and intentionally inject one mismatch / one missing entry when
 * enough data exists so the reconciliation demo is meaningful.
 */
@Component
public class ExternalTransactionSource {

    public Map<String, BigDecimal> loadExternalTransactions(List<PaymentTransaction> internalSuccessPayments) {
        Map<String, BigDecimal> external = new HashMap<>();

        for (int i = 0; i < internalSuccessPayments.size(); i++) {
            PaymentTransaction txn = internalSuccessPayments.get(i);
            if (i == 0 && internalSuccessPayments.size() >= 1) {
                // First txn: match exactly
                external.put(txn.getTransactionReference(), txn.getAmount());
            } else if (i == 1 && internalSuccessPayments.size() >= 2) {
                // Second txn: amount mismatch (subtract 200 if possible, else add 200)
                BigDecimal mismatched = txn.getAmount().compareTo(new BigDecimal("200.00")) > 0
                        ? txn.getAmount().subtract(new BigDecimal("200.00"))
                        : txn.getAmount().add(new BigDecimal("200.00"));
                external.put(txn.getTransactionReference(), mismatched);
            } else if (i == 2) {
                // Third txn: missing from external feed
                // intentionally skip
            } else {
                external.put(txn.getTransactionReference(), txn.getAmount());
            }
        }

        // Inject a phantom external-only transaction for demo when we have data
        if (!internalSuccessPayments.isEmpty()) {
            external.put("TXN-EXT-PHANTOM", new BigDecimal("999.00"));
        }

        return external;
    }
}
