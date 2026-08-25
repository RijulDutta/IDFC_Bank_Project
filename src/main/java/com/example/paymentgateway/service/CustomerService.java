package com.example.paymentgateway.service;

import com.example.paymentgateway.dto.AccountResponse;
import com.example.paymentgateway.dto.UserProfileResponse;
import com.example.paymentgateway.exception.ResourceNotFoundException;
import com.example.paymentgateway.repository.AccountRepository;
import com.example.paymentgateway.repository.UserRepository;
import com.example.paymentgateway.security.UserPrincipal;
import com.example.paymentgateway.util.Mapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CustomerService {

    private final UserRepository userRepository;
    private final AccountRepository accountRepository;

    public CustomerService(UserRepository userRepository, AccountRepository accountRepository) {
        this.userRepository = userRepository;
        this.accountRepository = accountRepository;
    }

    @Transactional(readOnly = true)
    public UserProfileResponse getProfile(UserPrincipal principal) {
        return userRepository.findById(principal.getId())
                .map(Mapper::toUserProfile)
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found"));
    }

    @Transactional(readOnly = true)
    public AccountResponse getAccount(UserPrincipal principal) {
        return accountRepository.findByUserId(principal.getId())
                .map(Mapper::toAccountResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Customer account not found"));
    }
}
