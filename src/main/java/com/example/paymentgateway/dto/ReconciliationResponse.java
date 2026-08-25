package com.example.paymentgateway.dto;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class ReconciliationResponse {

    private int matched;
    private int amountMismatches;
    private int missingInternal;
    private int missingExternal;
    private List<ReconciliationDetail> details = new ArrayList<>();

    public int getMatched() {
        return matched;
    }

    public void setMatched(int matched) {
        this.matched = matched;
    }

    public int getAmountMismatches() {
        return amountMismatches;
    }

    public void setAmountMismatches(int amountMismatches) {
        this.amountMismatches = amountMismatches;
    }

    public int getMissingInternal() {
        return missingInternal;
    }

    public void setMissingInternal(int missingInternal) {
        this.missingInternal = missingInternal;
    }

    public int getMissingExternal() {
        return missingExternal;
    }

    public void setMissingExternal(int missingExternal) {
        this.missingExternal = missingExternal;
    }

    public List<ReconciliationDetail> getDetails() {
        return details;
    }

    public void setDetails(List<ReconciliationDetail> details) {
        this.details = details;
    }

    public static class ReconciliationDetail {
        private String transactionReference;
        private String result;
        private BigDecimal internalAmount;
        private BigDecimal externalAmount;

        public ReconciliationDetail(String transactionReference, String result,
                                    BigDecimal internalAmount, BigDecimal externalAmount) {
            this.transactionReference = transactionReference;
            this.result = result;
            this.internalAmount = internalAmount;
            this.externalAmount = externalAmount;
        }

        public String getTransactionReference() {
            return transactionReference;
        }

        public String getResult() {
            return result;
        }

        public BigDecimal getInternalAmount() {
            return internalAmount;
        }

        public BigDecimal getExternalAmount() {
            return externalAmount;
        }
    }
}
