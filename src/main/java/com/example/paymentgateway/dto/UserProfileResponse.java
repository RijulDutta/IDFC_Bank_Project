package com.example.paymentgateway.dto;

import com.example.paymentgateway.entity.Role;

import java.time.Instant;

public class UserProfileResponse {

    private Long id;
    private String name;
    private String email;
    private Role role;
    private Instant createdAt;

    public UserProfileResponse(Long id, String name, String email, Role role, Instant createdAt) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.role = role;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public Role getRole() {
        return role;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
