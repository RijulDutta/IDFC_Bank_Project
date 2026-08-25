package com.example.paymentgateway.service;

import com.example.paymentgateway.dto.PaymentRequest;
import com.example.paymentgateway.dto.TransactionResponse;
import com.example.paymentgateway.entity.Account;
import com.example.paymentgateway.entity.AccountStatus;
import com.example.paymentgateway.entity.LedgerEntry;
import com.example.paymentgateway.entity.Merchant;
import com.example.paymentgateway.entity.MerchantStatus;
import com.example.paymentgateway.entity.PaymentTransaction;
import com.example.paymentgateway.entity.Role;
import com.example.paymentgateway.entity.TransactionStatus;
import com.example.paymentgateway.entity.TransactionType;
import com.example.paymentgateway.entity.User;
import com.example.paymentgateway.exception.BadRequestException;
import com.example.paymentgateway.exception.DuplicateIdempotencyKeyException;
import com.example.paymentgateway.exception.InsufficientBalanceException;
import com.example.paymentgateway.exception.ResourceNotFoundException;
import com.example.paymentgateway.exception.UnauthorizedResourceAccessException;
import com.example.paymentgateway.repository.AccountRepository;
import com.example.paymentgateway.repository.LedgerEntryRepository;
import com.example.paymentgateway.repository.MerchantRepository;
import com.example.paymentgateway.repository.PaymentTransactionRepository;
import com.example.paymentgateway.repository.UserRepository;
import com.example.paymentgateway.security.UserPrincipal;
import com.example.paymentgateway.util.Mapper;
import com.example.paymentgateway.util.ReferenceGenerator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);

    private final UserRepository userRepository;
    private final AccountRepository accountRepository;
    private final MerchantRepository merchantRepository;
    private final PaymentTransactionRepository transactionRepository;
    private final LedgerEntryRepository ledgerEntryRepository;
    private final LedgerService ledgerService;
    private final PaymentFailureRecorder paymentFailureRecorder;

    /**
     * Optional hook used only by tests to force a failure after balances move,
     * verifying @Transactional rollback.
     */
    private Runnable failureInjector;

    public PaymentService(UserRepository userRepository,
                          AccountRepository accountRepository,
                          MerchantRepository merchantRepository,
                          PaymentTransactionRepository transactionRepository,
                          LedgerEntryRepository ledgerEntryRepository,
                          LedgerService ledgerService,
                          PaymentFailureRecorder paymentFailureRecorder) {
        this.userRepository = userRepository;
        this.accountRepository = accountRepository;
        this.merchantRepository = merchantRepository;
        this.transactionRepository = transactionRepository;
        this.ledgerEntryRepository = ledgerEntryRepository;
        this.ledgerService = ledgerService;
        this.paymentFailureRecorder = paymentFailureRecorder;
    }

    public void setFailureInjector(Runnable failureInjector) {
        this.failureInjector = failureInjector;
    }

    @Transactional
    public TransactionResponse processPayment(UserPrincipal principal, PaymentRequest request) {
        if (principal.getRole() != Role.CUSTOMER) {
            throw new UnauthorizedResourceAccessException("Only customers can initiate payments");
        }

        log.info("Payment initiation userId={} merchantId={} amount={} key={}",
                principal.getId(), request.getMerchantId(), request.getAmount(), request.getIdempotencyKey());

        Merchant merchant = merchantRepository.findById(request.getMerchantId())
                .orElseThrow(() -> new ResourceNotFoundException("Merchant not found"));

        Optional<PaymentTransaction> existing =
                transactionRepository.findByIdempotencyKey(request.getIdempotencyKey());
        if (existing.isPresent()) {
            PaymentTransaction prior = existing.get();
            boolean sameRequest = prior.getAmount().compareTo(request.getAmount()) == 0
                    && prior.getCurrency().equalsIgnoreCase(request.getCurrency())
                    && prior.getMerchantAccount().getId().equals(merchant.getAccount().getId());
            if (!sameRequest) {
                throw new DuplicateIdempotencyKeyException(
                        "Idempotency key already exists for a different request.");
            }
            log.info("Idempotent replay for key={} returning txn={}",
                    request.getIdempotencyKey(), prior.getTransactionReference());
            return Mapper.toTransactionResponse(prior, ledgerEntryRepository.findByTransaction(prior));
        }

        User customer = userRepository.findById(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found"));

        Account customerAccount = accountRepository.findByUser(customer)
                .orElseThrow(() -> new ResourceNotFoundException("Customer account not found"));

        if (merchant.getStatus() != MerchantStatus.ACTIVE) {
            throw new BadRequestException("Merchant is not active");
        }

        Long customerAccountId = customerAccount.getId();
        Long merchantAccountId = merchant.getAccount().getId();
        Long firstId = Math.min(customerAccountId, merchantAccountId);
        Long secondId = Math.max(customerAccountId, merchantAccountId);

        Account first = accountRepository.findByIdForUpdate(firstId)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found"));
        Account second = accountRepository.findByIdForUpdate(secondId)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found"));

        Account lockedCustomer = first.getId().equals(customerAccountId) ? first : second;
        Account lockedMerchant = first.getId().equals(merchantAccountId) ? first : second;

        if (lockedCustomer.getStatus() != AccountStatus.ACTIVE) {
            throw new BadRequestException("Customer account is not active");
        }
        if (lockedMerchant.getStatus() != AccountStatus.ACTIVE) {
            throw new BadRequestException("Merchant account is not active");
        }
        if (!"INR".equals(lockedCustomer.getCurrency()) || !"INR".equalsIgnoreCase(request.getCurrency())) {
            throw new BadRequestException("Only INR currency is supported");
        }

        if (lockedCustomer.getBalance().compareTo(request.getAmount()) < 0) {
            paymentFailureRecorder.recordFailedPayment(
                    lockedCustomer.getId(),
                    lockedMerchant.getId(),
                    request.getAmount(),
                    request.getCurrency(),
                    request.getIdempotencyKey(),
                    "Insufficient account balance"
            );
            log.info("Payment failed userId={} reason=INSUFFICIENT_BALANCE", principal.getId());
            throw new InsufficientBalanceException("Insufficient account balance");
        }

        PaymentTransaction transaction = new PaymentTransaction();
        transaction.setTransactionReference(ReferenceGenerator.nextTransactionReference());
        transaction.setCustomerAccount(lockedCustomer);
        transaction.setMerchantAccount(lockedMerchant);
        transaction.setAmount(request.getAmount());
        transaction.setCurrency(request.getCurrency());
        transaction.setStatus(TransactionStatus.PENDING);
        transaction.setIdempotencyKey(request.getIdempotencyKey());
        transaction.setTransactionType(TransactionType.PAYMENT);
        transaction = transactionRepository.save(transaction);

        lockedCustomer.setBalance(lockedCustomer.getBalance().subtract(request.getAmount()));
        lockedMerchant.setBalance(lockedMerchant.getBalance().add(request.getAmount()));
        accountRepository.save(lockedCustomer);
        accountRepository.save(lockedMerchant);

        ledgerService.createDoubleEntry(transaction, lockedCustomer, lockedMerchant, request.getAmount());

        if (failureInjector != null) {
            failureInjector.run();
        }

        transaction.setStatus(TransactionStatus.SUCCESS);
        transaction = transactionRepository.save(transaction);

        log.info("Payment success txn={} amount={}", transaction.getTransactionReference(), request.getAmount());
        List<LedgerEntry> entries = ledgerEntryRepository.findByTransaction(transaction);
        return Mapper.toTransactionResponse(transaction, entries);
    }

    @Transactional(readOnly = true)
    public TransactionResponse getByReference(UserPrincipal principal, String transactionReference) {
        PaymentTransaction txn = transactionRepository.findByTransactionReference(transactionReference)
                .orElseThrow(() -> new ResourceNotFoundException("Transaction not found"));

        assertCanViewTransaction(principal, txn);
        return Mapper.toTransactionResponse(txn, ledgerEntryRepository.findByTransaction(txn));
    }

    @Transactional(readOnly = true)
    public List<TransactionResponse> listCustomerTransactions(UserPrincipal principal) {
        Account account = accountRepository.findByUserId(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Customer account not found"));
        return transactionRepository.findByCustomerAccountOrderByCreatedAtDesc(account).stream()
                .map(txn -> Mapper.toTransactionResponse(txn, ledgerEntryRepository.findByTransaction(txn)))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<TransactionResponse> listMerchantTransactions(UserPrincipal principal) {
        Merchant merchant = merchantRepository.findByUserId(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Merchant profile not found"));
        return transactionRepository.findByMerchantAccountOrderByCreatedAtDesc(merchant.getAccount()).stream()
                .map(txn -> Mapper.toTransactionResponse(txn, ledgerEntryRepository.findByTransaction(txn)))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<TransactionResponse> listAllTransactions() {
        return transactionRepository.findAll().stream()
                .map(txn -> Mapper.toTransactionResponse(txn, ledgerEntryRepository.findByTransaction(txn)))
                .toList();
    }

    private void assertCanViewTransaction(UserPrincipal principal, PaymentTransaction txn) {
        if (principal.getRole() == Role.ADMIN) {
            return;
        }
        if (principal.getRole() == Role.CUSTOMER) {
            if (!txn.getCustomerAccount().getUser().getId().equals(principal.getId())) {
                throw new UnauthorizedResourceAccessException("You cannot access this transaction");
            }
            return;
        }
        if (principal.getRole() == Role.MERCHANT) {
            Merchant merchant = merchantRepository.findByUserId(principal.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Merchant profile not found"));
            if (!txn.getMerchantAccount().getId().equals(merchant.getAccount().getId())) {
                throw new UnauthorizedResourceAccessException("You cannot access this transaction");
            }
            return;
        }
        throw new UnauthorizedResourceAccessException("You cannot access this transaction");
    }
}
