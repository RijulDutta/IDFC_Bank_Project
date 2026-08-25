package com.example.paymentgateway.service;

import com.example.paymentgateway.dto.MerchantProfileResponse;
import com.example.paymentgateway.dto.MerchantSummaryResponse;
import com.example.paymentgateway.entity.Merchant;
import com.example.paymentgateway.entity.MerchantStatus;
import com.example.paymentgateway.entity.PaymentTransaction;
import com.example.paymentgateway.entity.TransactionStatus;
import com.example.paymentgateway.entity.TransactionType;
import com.example.paymentgateway.exception.ResourceNotFoundException;
import com.example.paymentgateway.repository.MerchantRepository;
import com.example.paymentgateway.repository.PaymentTransactionRepository;
import com.example.paymentgateway.security.UserPrincipal;
import com.example.paymentgateway.util.Mapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class MerchantService {

    private final MerchantRepository merchantRepository;
    private final PaymentTransactionRepository transactionRepository;

    public MerchantService(MerchantRepository merchantRepository,
                           PaymentTransactionRepository transactionRepository) {
        this.merchantRepository = merchantRepository;
        this.transactionRepository = transactionRepository;
    }

    @Transactional(readOnly = true)
    public List<MerchantProfileResponse> listActiveMerchants() {
        return merchantRepository.findAll().stream()
                .filter(m -> m.getStatus() == MerchantStatus.ACTIVE)
                .map(Mapper::toMerchantProfile)
                .toList();
    }

    @Transactional(readOnly = true)
    public MerchantProfileResponse getProfile(UserPrincipal principal) {
        Merchant merchant = merchantRepository.findByUserId(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Merchant profile not found"));
        return Mapper.toMerchantProfile(merchant);
    }

    @Transactional(readOnly = true)
    public MerchantSummaryResponse getSummary(UserPrincipal principal) {
        Merchant merchant = merchantRepository.findByUserId(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Merchant profile not found"));

        List<PaymentTransaction> txns =
                transactionRepository.findByMerchantAccountOrderByCreatedAtDesc(merchant.getAccount());

        long successfulPayments = txns.stream()
                .filter(t -> t.getTransactionType() == TransactionType.PAYMENT)
                .filter(t -> t.getStatus() == TransactionStatus.SUCCESS
                        || t.getStatus() == TransactionStatus.REFUNDED)
                .count();

        BigDecimal totalReceived = txns.stream()
                .filter(t -> t.getTransactionType() == TransactionType.PAYMENT)
                .filter(t -> t.getStatus() == TransactionStatus.SUCCESS
                        || t.getStatus() == TransactionStatus.REFUNDED)
                .map(PaymentTransaction::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        long refundCount = txns.stream()
                .filter(t -> t.getTransactionType() == TransactionType.REFUND)
                .filter(t -> t.getStatus() == TransactionStatus.SUCCESS)
                .count();

        BigDecimal totalRefunded = txns.stream()
                .filter(t -> t.getTransactionType() == TransactionType.REFUND)
                .filter(t -> t.getStatus() == TransactionStatus.SUCCESS)
                .map(PaymentTransaction::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new MerchantSummaryResponse(
                merchant.getId(),
                merchant.getName(),
                successfulPayments,
                totalReceived,
                merchant.getAccount().getBalance(),
                refundCount,
                totalRefunded
        );
    }
}
