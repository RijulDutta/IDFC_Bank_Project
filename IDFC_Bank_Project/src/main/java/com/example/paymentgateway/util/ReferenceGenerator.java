package com.example.paymentgateway.util;

import java.security.SecureRandom;
import java.util.concurrent.atomic.AtomicLong;

public final class ReferenceGenerator {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final AtomicLong COUNTER = new AtomicLong(System.currentTimeMillis() % 100_000);

    private ReferenceGenerator() {
    }

    public static String nextTransactionReference() {
        return "TXN" + nextSuffix();
    }

    public static String nextRefundReference() {
        return "RFD" + nextSuffix();
    }

    public static String nextAccountNumber() {
        int suffix = 1000 + RANDOM.nextInt(9000);
        long mid = Math.abs(RANDOM.nextLong() % 1_000_000L);
        return String.format("XXXX%06d%04d", mid, suffix).substring(0, 12);
    }

    private static String nextSuffix() {
        long n = COUNTER.incrementAndGet();
        int r = RANDOM.nextInt(900) + 100;
        return String.format("%d%03d", n, r);
    }
}
