package com.example.paymentgateway.service;

import com.example.paymentgateway.dto.RefundRequest;
import com.example.paymentgateway.dto.RefundResponse;
import com.example.paymentgateway.entity.Account;
import com.example.paymentgateway.entity.AccountStatus;
import com.example.paymentgateway.entity.PaymentTransaction;
import com.example.paymentgateway.entity.Refund;
import com.example.paymentgateway.entity.Role;
import com.example.paymentgateway.entity.TransactionStatus;
import com.example.paymentgateway.entity.TransactionType;
import com.example.paymentgateway.exception.InvalidRefundException;
import com.example.paymentgateway.exception.ResourceNotFoundException;
import com.example.paymentgateway.exception.UnauthorizedResourceAccessException;
import com.example.paymentgateway.repository.AccountRepository;
import com.example.paymentgateway.repository.PaymentTransactionRepository;
import com.example.paymentgateway.repository.RefundRepository;
import com.example.paymentgateway.security.UserPrincipal;
import com.example.paymentgateway.util.Mapper;
import com.example.paymentgateway.util.ReferenceGenerator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
public class RefundService {

    private static final Logger log = LoggerFactory.getLogger(RefundService.class);

    private final PaymentTransactionRepository transactionRepository;
    private final RefundRepository refundRepository;
    private final AccountRepository accountRepository;
    private final LedgerService ledgerService;

    public RefundService(PaymentTransactionRepository transactionRepository,
                         RefundRepository refundRepository,
                         AccountRepository accountRepository,
                         LedgerService ledgerService) {
        this.transactionRepository = transactionRepository;
        this.refundRepository = refundRepository;
        this.accountRepository = accountRepository;
        this.ledgerService = ledgerService;
    }

    @Transactional
    public RefundResponse processRefund(UserPrincipal principal, RefundRequest request) {
        log.info("Refund initiation userId={} originalTxn={} amount={}",
                principal.getId(), request.getTransactionId(), request.getAmount());

        PaymentTransaction original = transactionRepository
                .findByTransactionReference(request.getTransactionId())
                .orElseThrow(() -> new ResourceNotFoundException("Original transaction not found"));

        if (original.getTransactionType() != TransactionType.PAYMENT) {
            throw new InvalidRefundException("Only payment transactions can be refunded");
        }

        if (original.getStatus() != TransactionStatus.SUCCESS
                && original.getStatus() != TransactionStatus.REFUNDED) {
            throw new InvalidRefundException("Original transaction must be SUCCESS to refund");
        }

        // Ownership: customer who paid, or admin
        if (principal.getRole() == Role.CUSTOMER) {
            if (!original.getCustomerAccount().getUser().getId().equals(principal.getId())) {
                throw new UnauthorizedResourceAccessException("You cannot refund this transaction");
            }
        } else if (principal.getRole() != Role.ADMIN) {
            throw new UnauthorizedResourceAccessException("You cannot initiate refunds");
        }

        BigDecimal alreadyRefunded = refundRepository.sumRefundedAmount(original, TransactionStatus.SUCCESS);
        if (alreadyRefunded == null) {
            alreadyRefunded = BigDecimal.ZERO;
        }
        BigDecimal refundable = original.getAmount().subtract(alreadyRefunded);
        if (request.getAmount().compareTo(refundable) > 0) {
            throw new InvalidRefundException(
                    "Refund amount exceeds refundable balance of " + refundable);
        }

        Long customerAccountId = original.getCustomerAccount().getId();
        Long merchantAccountId = original.getMerchantAccount().getId();
        Long firstId = Math.min(customerAccountId, merchantAccountId);
        Long secondId = Math.max(customerAccountId, merchantAccountId);

        Account first = accountRepository.findByIdForUpdate(firstId)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found"));
        Account second = accountRepository.findByIdForUpdate(secondId)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found"));

        Account customerAccount = first.getId().equals(customerAccountId) ? first : second;
        Account merchantAccount = first.getId().equals(merchantAccountId) ? first : second;

        if (customerAccount.getStatus() != AccountStatus.ACTIVE
                || merchantAccount.getStatus() != AccountStatus.ACTIVE) {
            throw new InvalidRefundException("Accounts involved in refund must be active");
        }

        if (merchantAccount.getBalance().compareTo(request.getAmount()) < 0) {
            throw new InvalidRefundException("Merchant has insufficient balance to process refund");
        }

        PaymentTransaction refundTxn = new PaymentTransaction();
        refundTxn.setTransactionReference(ReferenceGenerator.nextTransactionReference());
        refundTxn.setCustomerAccount(customerAccount);
        refundTxn.setMerchantAccount(merchantAccount);
        refundTxn.setAmount(request.getAmount());
        refundTxn.setCurrency(original.getCurrency());
        refundTxn.setStatus(TransactionStatus.PENDING);
        refundTxn.setIdempotencyKey(null);
        refundTxn.setTransactionType(TransactionType.REFUND);
        refundTxn = transactionRepository.save(refundTxn);

        // Reverse money movement: debit merchant, credit customer
        merchantAccount.setBalance(merchantAccount.getBalance().subtract(request.getAmount()));
        customerAccount.setBalance(customerAccount.getBalance().add(request.getAmount()));
        accountRepository.save(merchantAccount);
        accountRepository.save(customerAccount);

        ledgerService.createRefundEntries(refundTxn, merchantAccount, customerAccount, request.getAmount());

        refundTxn.setStatus(TransactionStatus.SUCCESS);
        refundTxn = transactionRepository.save(refundTxn);

        Refund refund = new Refund();
        refund.setRefundReference(ReferenceGenerator.nextRefundReference());
        refund.setOriginalTransaction(original);
        refund.setRefundTransaction(refundTxn);
        refund.setAmount(request.getAmount());
        refund.setStatus(TransactionStatus.SUCCESS);
        refund = refundRepository.save(refund);

        BigDecimal totalRefunded = alreadyRefunded.add(request.getAmount());
        if (totalRefunded.compareTo(original.getAmount()) == 0) {
            original.setStatus(TransactionStatus.REFUNDED);
            transactionRepository.save(original);
        }

        log.info("Refund success refundRef={} amount={}", refund.getRefundReference(), request.getAmount());
        return Mapper.toRefundResponse(refund);
    }

    @Transactional(readOnly = true)
    public RefundResponse getByReference(UserPrincipal principal, String refundReference) {
        Refund refund = refundRepository.findByRefundReference(refundReference)
                .orElseThrow(() -> new ResourceNotFoundException("Refund not found"));

        if (principal.getRole() == Role.ADMIN) {
            return Mapper.toRefundResponse(refund);
        }
        if (principal.getRole() == Role.CUSTOMER
                && refund.getOriginalTransaction().getCustomerAccount().getUser().getId()
                .equals(principal.getId())) {
            return Mapper.toRefundResponse(refund);
        }
        if (principal.getRole() == Role.MERCHANT
                && refund.getOriginalTransaction().getMerchantAccount().getUser().getId()
                .equals(principal.getId())) {
            return Mapper.toRefundResponse(refund);
        }
        throw new UnauthorizedResourceAccessException("You cannot access this refund");
    }
}
