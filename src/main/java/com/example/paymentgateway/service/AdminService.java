package com.example.paymentgateway.service;

import com.example.paymentgateway.dto.AdminSummaryResponse;
import com.example.paymentgateway.dto.MerchantProfileResponse;
import com.example.paymentgateway.dto.UserProfileResponse;
import com.example.paymentgateway.entity.PaymentTransaction;
import com.example.paymentgateway.entity.TransactionStatus;
import com.example.paymentgateway.entity.TransactionType;
import com.example.paymentgateway.repository.MerchantRepository;
import com.example.paymentgateway.repository.PaymentTransactionRepository;
import com.example.paymentgateway.repository.UserRepository;
import com.example.paymentgateway.util.Mapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class AdminService {

    private final UserRepository userRepository;
    private final MerchantRepository merchantRepository;
    private final PaymentTransactionRepository transactionRepository;

    public AdminService(UserRepository userRepository,
                        MerchantRepository merchantRepository,
                        PaymentTransactionRepository transactionRepository) {
        this.userRepository = userRepository;
        this.merchantRepository = merchantRepository;
        this.transactionRepository = transactionRepository;
    }

    @Transactional(readOnly = true)
    public List<UserProfileResponse> listUsers() {
        return userRepository.findAll().stream().map(Mapper::toUserProfile).toList();
    }

    @Transactional(readOnly = true)
    public List<MerchantProfileResponse> listMerchants() {
        return merchantRepository.findAll().stream().map(Mapper::toMerchantProfile).toList();
    }

    @Transactional(readOnly = true)
    public AdminSummaryResponse getSummary() {
        List<PaymentTransaction> all = transactionRepository.findAll();

        long successfulPayments = all.stream()
                .filter(t -> t.getTransactionType() == TransactionType.PAYMENT)
                .filter(t -> t.getStatus() == TransactionStatus.SUCCESS)
                .count();
        long failedPayments = all.stream()
                .filter(t -> t.getTransactionType() == TransactionType.PAYMENT)
                .filter(t -> t.getStatus() == TransactionStatus.FAILED)
                .count();
        long refundedPayments = all.stream()
                .filter(t -> t.getTransactionType() == TransactionType.PAYMENT)
                .filter(t -> t.getStatus() == TransactionStatus.REFUNDED)
                .count();

        BigDecimal volume = all.stream()
                .filter(t -> t.getTransactionType() == TransactionType.PAYMENT)
                .filter(t -> t.getStatus() == TransactionStatus.SUCCESS
                        || t.getStatus() == TransactionStatus.REFUNDED)
                .map(PaymentTransaction::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new AdminSummaryResponse(
                userRepository.count(),
                merchantRepository.count(),
                all.size(),
                successfulPayments,
                failedPayments,
                refundedPayments,
                volume
        );
    }
}
