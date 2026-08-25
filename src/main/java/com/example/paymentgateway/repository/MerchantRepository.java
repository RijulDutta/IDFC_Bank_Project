package com.example.paymentgateway.repository;

import com.example.paymentgateway.entity.Merchant;
import com.example.paymentgateway.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface MerchantRepository extends JpaRepository<Merchant, Long> {
    Optional<Merchant> findByUser(User user);
    Optional<Merchant> findByUserId(Long userId);
}
