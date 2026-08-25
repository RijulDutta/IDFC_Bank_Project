package com.example.paymentgateway.service;

import com.example.paymentgateway.dto.AuthResponse;
import com.example.paymentgateway.dto.LoginRequest;
import com.example.paymentgateway.dto.RegisterRequest;
import com.example.paymentgateway.entity.Account;
import com.example.paymentgateway.entity.AccountStatus;
import com.example.paymentgateway.entity.Merchant;
import com.example.paymentgateway.entity.MerchantStatus;
import com.example.paymentgateway.entity.Role;
import com.example.paymentgateway.entity.User;
import com.example.paymentgateway.exception.BadRequestException;
import com.example.paymentgateway.exception.ConflictException;
import com.example.paymentgateway.repository.AccountRepository;
import com.example.paymentgateway.repository.MerchantRepository;
import com.example.paymentgateway.repository.UserRepository;
import com.example.paymentgateway.security.JwtService;
import com.example.paymentgateway.security.UserPrincipal;
import com.example.paymentgateway.util.ReferenceGenerator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);
    private static final BigDecimal CUSTOMER_OPENING_BALANCE = new BigDecimal("25000.00");
    private static final BigDecimal MERCHANT_OPENING_BALANCE = new BigDecimal("10000.00");
    private static final String CURRENCY = "INR";

    private final UserRepository userRepository;
    private final AccountRepository accountRepository;
    private final MerchantRepository merchantRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;

    public AuthService(UserRepository userRepository,
                       AccountRepository accountRepository,
                       MerchantRepository merchantRepository,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService,
                       AuthenticationManager authenticationManager) {
        this.userRepository = userRepository;
        this.accountRepository = accountRepository;
        this.merchantRepository = merchantRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.authenticationManager = authenticationManager;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.getEmail().toLowerCase().trim())) {
            throw new ConflictException("Email already registered");
        }

        if (request.getRole() == Role.MERCHANT
                && (request.getMerchantCategory() == null || request.getMerchantCategory().isBlank())) {
            throw new BadRequestException("merchantCategory is required when registering a MERCHANT");
        }

        User user = new User();
        user.setName(request.getName().trim());
        user.setEmail(request.getEmail().toLowerCase().trim());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRole(request.getRole());
        user = userRepository.save(user);

        if (request.getRole() == Role.CUSTOMER) {
            createAccount(user, CUSTOMER_OPENING_BALANCE);
        } else if (request.getRole() == Role.MERCHANT) {
            Account account = createAccount(user, MERCHANT_OPENING_BALANCE);
            Merchant merchant = new Merchant();
            merchant.setUser(user);
            merchant.setName(request.getName().trim());
            merchant.setEmail(user.getEmail());
            merchant.setCategory(request.getMerchantCategory().trim());
            merchant.setStatus(MerchantStatus.ACTIVE);
            merchant.setAccount(account);
            merchantRepository.save(merchant);
        }

        log.info("Registered user id={} role={}", user.getId(), user.getRole());
        UserPrincipal principal = new UserPrincipal(user);
        String token = jwtService.generateToken(principal);
        return new AuthResponse(token, user.getId(), user.getName(), user.getEmail(), user.getRole());
    }

    public AuthResponse login(LoginRequest request) {
        log.info("Login attempt for email={}", request.getEmail().toLowerCase().trim());
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.getEmail().toLowerCase().trim(),
                        request.getPassword()
                )
        );

        User user = userRepository.findByEmail(request.getEmail().toLowerCase().trim())
                .orElseThrow(() -> new BadRequestException("Invalid email or password"));

        UserPrincipal principal = new UserPrincipal(user);
        String token = jwtService.generateToken(principal);
        log.info("Login success for userId={}", user.getId());
        return new AuthResponse(token, user.getId(), user.getName(), user.getEmail(), user.getRole());
    }

    private Account createAccount(User user, BigDecimal openingBalance) {
        Account account = new Account();
        account.setUser(user);
        account.setAccountNumber(ReferenceGenerator.nextAccountNumber());
        account.setBalance(openingBalance);
        account.setCurrency(CURRENCY);
        account.setStatus(AccountStatus.ACTIVE);
        return accountRepository.save(account);
    }
}
