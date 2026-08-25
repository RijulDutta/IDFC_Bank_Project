package com.example.paymentgateway;

import com.example.paymentgateway.dto.AuthResponse;
import com.example.paymentgateway.dto.LoginRequest;
import com.example.paymentgateway.dto.PaymentRequest;
import com.example.paymentgateway.dto.RefundRequest;
import com.example.paymentgateway.dto.RegisterRequest;
import com.example.paymentgateway.dto.TransactionResponse;
import com.example.paymentgateway.entity.Account;
import com.example.paymentgateway.entity.EntryType;
import com.example.paymentgateway.entity.LedgerEntry;
import com.example.paymentgateway.entity.Role;
import com.example.paymentgateway.entity.TransactionStatus;
import com.example.paymentgateway.repository.AccountRepository;
import com.example.paymentgateway.repository.LedgerEntryRepository;
import com.example.paymentgateway.repository.MerchantRepository;
import com.example.paymentgateway.repository.PaymentTransactionRepository;
import com.example.paymentgateway.repository.RefundRepository;
import com.example.paymentgateway.repository.UserRepository;
import com.example.paymentgateway.security.UserPrincipal;
import com.example.paymentgateway.service.PaymentService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class PaymentGatewayIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private MerchantRepository merchantRepository;

    @Autowired
    private PaymentTransactionRepository transactionRepository;

    @Autowired
    private LedgerEntryRepository ledgerEntryRepository;

    @Autowired
    private RefundRepository refundRepository;

    @Autowired
    private PaymentService paymentService;

    private String customerToken;
    private Long customerUserId;
    private String merchantToken;
    private Long merchantId;
    private Long customerAccountId;
    private Long merchantAccountId;

    @BeforeEach
    void setUp() throws Exception {
        paymentService.setFailureInjector(null);
        refundRepository.deleteAll();
        ledgerEntryRepository.deleteAll();
        transactionRepository.deleteAll();
        merchantRepository.deleteAll();
        accountRepository.deleteAll();
        userRepository.deleteAll();

        String suffix = UUID.randomUUID().toString().substring(0, 8);

        AuthResponse customer = register("Customer " + suffix, "customer_" + suffix + "@test.com",
                "password123", Role.CUSTOMER, null);
        customerToken = customer.getAccessToken();
        customerUserId = customer.getUserId();

        AuthResponse merchant = register("Merchant " + suffix, "merchant_" + suffix + "@test.com",
                "password123", Role.MERCHANT, "Electronics");
        merchantToken = merchant.getAccessToken();
        merchantId = merchantRepository.findByUserId(merchant.getUserId()).orElseThrow().getId();

        customerAccountId = accountRepository.findByUserId(customerUserId).orElseThrow().getId();
        merchantAccountId = merchantRepository.findById(merchantId).orElseThrow().getAccount().getId();
    }

    @Test
    @DisplayName("Test 1 — Successful payment updates balances and creates balanced ledger")
    void successfulPayment() throws Exception {
        setCustomerBalance("10000.00");
        setMerchantBalance("5000.00");

        TransactionResponse txn = pay(merchantId, "2000.00", "PAY-SUCCESS-1");

        assertThat(txn.getStatus()).isEqualTo(TransactionStatus.SUCCESS);
        assertThat(txn.getAmount()).isEqualByComparingTo("2000.00");
        assertThat(balanceOf(customerAccountId)).isEqualByComparingTo("8000.00");
        assertThat(balanceOf(merchantAccountId)).isEqualByComparingTo("7000.00");

        List<LedgerEntry> entries = ledgerEntryRepository.findByTransactionId(txn.getId());
        assertThat(entries).hasSize(2);
        BigDecimal debits = entries.stream()
                .filter(e -> e.getEntryType() == EntryType.DEBIT)
                .map(LedgerEntry::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal credits = entries.stream()
                .filter(e -> e.getEntryType() == EntryType.CREDIT)
                .map(LedgerEntry::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        assertThat(debits).isEqualByComparingTo(credits).isEqualByComparingTo("2000.00");
    }

    @Test
    @DisplayName("Test 2 — Insufficient balance fails without moving money")
    void insufficientBalance() throws Exception {
        setCustomerBalance("1000.00");
        setMerchantBalance("5000.00");

        mockMvc.perform(post("/api/payments")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(paymentBody(merchantId, "2000.00", "PAY-NSF-1"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("INSUFFICIENT_BALANCE"));

        assertThat(balanceOf(customerAccountId)).isEqualByComparingTo("1000.00");
        assertThat(balanceOf(merchantAccountId)).isEqualByComparingTo("5000.00");
        assertThat(transactionRepository.findAll()).anyMatch(t ->
                t.getStatus() == TransactionStatus.FAILED
                        && t.getIdempotencyKey().equals("PAY-NSF-1"));
        assertThat(ledgerEntryRepository.findAll()).isEmpty();
    }

    @Test
    @DisplayName("Test 3 — Idempotent replay returns same transaction and charges once")
    void idempotency() throws Exception {
        setCustomerBalance("10000.00");
        setMerchantBalance("1000.00");

        TransactionResponse first = pay(merchantId, "1500.00", "PAY-IDEM-1");
        TransactionResponse second = pay(merchantId, "1500.00", "PAY-IDEM-1");

        assertThat(second.getTransactionReference()).isEqualTo(first.getTransactionReference());
        assertThat(transactionRepository.findAll().stream()
                .filter(t -> "PAY-IDEM-1".equals(t.getIdempotencyKey()))
                .count()).isEqualTo(1);
        assertThat(balanceOf(customerAccountId)).isEqualByComparingTo("8500.00");
        assertThat(balanceOf(merchantAccountId)).isEqualByComparingTo("2500.00");
    }

    @Test
    @DisplayName("Test 4 — Same idempotency key with different amount is rejected")
    void idempotencyConflict() throws Exception {
        setCustomerBalance("10000.00");
        pay(merchantId, "1000.00", "PAY-CONFLICT-1");

        mockMvc.perform(post("/api/payments")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                paymentBody(merchantId, "5000.00", "PAY-CONFLICT-1"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("IDEMPOTENCY_KEY_CONFLICT"));

        assertThat(balanceOf(customerAccountId)).isEqualByComparingTo("9000.00");
    }

    @Test
    @DisplayName("Test 5 — Forced error mid-payment rolls back balances and ledger")
    void transactionRollback() {
        setCustomerBalance("10000.00");
        setMerchantBalance("2000.00");

        paymentService.setFailureInjector(() -> {
            throw new IllegalStateException("Forced failure for rollback test");
        });

        UserPrincipal principal = new UserPrincipal(userRepository.findById(customerUserId).orElseThrow());
        PaymentRequest request = paymentBody(merchantId, "1000.00", "PAY-ROLLBACK-1");

        assertThatThrownBy(() -> paymentService.processPayment(principal, request))
                .isInstanceOf(IllegalStateException.class);

        paymentService.setFailureInjector(null);

        assertThat(balanceOf(customerAccountId)).isEqualByComparingTo("10000.00");
        assertThat(balanceOf(merchantAccountId)).isEqualByComparingTo("2000.00");
        assertThat(ledgerEntryRepository.findAll()).isEmpty();
        assertThat(transactionRepository.findByIdempotencyKey("PAY-ROLLBACK-1")).isEmpty();
    }

    @Test
    @DisplayName("Test 6 — Refund reverses balances and keeps audit trail")
    void refund() throws Exception {
        setCustomerBalance("10000.00");
        setMerchantBalance("5000.00");

        TransactionResponse payment = pay(merchantId, "1000.00", "PAY-REFUND-1");

        RefundRequest refundRequest = new RefundRequest();
        refundRequest.setTransactionId(payment.getTransactionReference());
        refundRequest.setAmount(new BigDecimal("1000.00"));

        mockMvc.perform(post("/api/refunds")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(refundRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("SUCCESS"));

        assertThat(balanceOf(customerAccountId)).isEqualByComparingTo("10000.00");
        assertThat(balanceOf(merchantAccountId)).isEqualByComparingTo("5000.00");
        assertThat(refundRepository.findAll()).hasSize(1);
        assertThat(ledgerEntryRepository.findAll().size()).isGreaterThanOrEqualTo(4);
        assertThat(transactionRepository.findByTransactionReference(payment.getTransactionReference())
                .orElseThrow().getStatus()).isEqualTo(TransactionStatus.REFUNDED);
    }

    @Test
    @DisplayName("Test 7 — Refund greater than remaining refundable amount is rejected")
    void invalidPartialRefund() throws Exception {
        setCustomerBalance("10000.00");
        setMerchantBalance("5000.00");

        TransactionResponse payment = pay(merchantId, "1000.00", "PAY-PARTIAL-1");

        RefundRequest first = new RefundRequest();
        first.setTransactionId(payment.getTransactionReference());
        first.setAmount(new BigDecimal("400.00"));
        mockMvc.perform(post("/api/refunds")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(first)))
                .andExpect(status().isCreated());

        RefundRequest second = new RefundRequest();
        second.setTransactionId(payment.getTransactionReference());
        second.setAmount(new BigDecimal("700.00"));
        mockMvc.perform(post("/api/refunds")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(second)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("INVALID_REFUND"));

        assertThat(balanceOf(customerAccountId)).isEqualByComparingTo("9400.00");
        assertThat(balanceOf(merchantAccountId)).isEqualByComparingTo("5600.00");
    }

    @Test
    @DisplayName("Test 8 — Customer A cannot access Customer B financial data")
    void authorizationIsolation() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        AuthResponse other = register("Other Customer", "other_" + suffix + "@test.com",
                "password123", Role.CUSTOMER, null);

        // Customer endpoints never take another user's id — they use JWT.
        // Attempting to fetch another customer's payment by reference must be forbidden.
        setCustomerBalance("10000.00");
        setMerchantBalance("1000.00");
        TransactionResponse txn = pay(merchantId, "100.00", "PAY-AUTHZ-1");

        mockMvc.perform(get("/api/payments/" + txn.getTransactionReference())
                        .header("Authorization", "Bearer " + other.getAccessToken()))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/customer/transactions")
                        .header("Authorization", "Bearer " + other.getAccessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    @DisplayName("Login returns JWT and customer opening balance is ₹25,000")
    void loginAndOpeningBalance() throws Exception {
        LoginRequest login = new LoginRequest();
        login.setEmail(userRepository.findById(customerUserId).orElseThrow().getEmail());
        login.setPassword("password123");

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(login)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.role").value("CUSTOMER"));

        // Default opening balance from registration before setUp overrides in other tests
        assertThat(accountRepository.findByUserId(customerUserId).orElseThrow().getBalance())
                .isEqualByComparingTo("25000.00");
    }

    private AuthResponse register(String name, String email, String password, Role role, String category)
            throws Exception {
        RegisterRequest request = new RegisterRequest();
        request.setName(name);
        request.setEmail(email);
        request.setPassword(password);
        request.setRole(role);
        request.setMerchantCategory(category);

        MvcResult result = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn();

        return objectMapper.readValue(result.getResponse().getContentAsString(), AuthResponse.class);
    }

    private TransactionResponse pay(Long merchantId, String amount, String key) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/payments")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(paymentBody(merchantId, amount, key))))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readValue(result.getResponse().getContentAsString(), TransactionResponse.class);
    }

    private PaymentRequest paymentBody(Long merchantId, String amount, String key) {
        PaymentRequest request = new PaymentRequest();
        request.setMerchantId(merchantId);
        request.setAmount(new BigDecimal(amount));
        request.setCurrency("INR");
        request.setIdempotencyKey(key);
        return request;
    }

    private void setCustomerBalance(String amount) {
        Account account = accountRepository.findById(customerAccountId).orElseThrow();
        account.setBalance(new BigDecimal(amount));
        accountRepository.save(account);
    }

    private void setMerchantBalance(String amount) {
        Account account = accountRepository.findById(merchantAccountId).orElseThrow();
        account.setBalance(new BigDecimal(amount));
        accountRepository.save(account);
    }

    private BigDecimal balanceOf(Long accountId) {
        return accountRepository.findById(accountId).orElseThrow().getBalance();
    }
}
