package com.frydayBackend.fryday.web.backend.dto;

import jakarta.validation.constraints.*;
import lombok.Data;

public class AuthDto {

    @Data
    public static class RegisterRequest {
        @NotBlank @Size(min = 2, max = 100)
        private String fullName;

        @NotBlank @Email
        private String email;

        @NotBlank @Size(min = 8, max = 64)
        private String password;

        private String phone;
        private String region;
        private String referralCode; // code of the person who referred this user
    }

    @Data
    public static class LoginRequest {
        @NotBlank @Email
        private String email;

        @NotBlank
        private String password;
    }

    @Data
    public static class AuthResponse {
        private String accessToken;
        private UserProfile user;
    }

    @Data
    public static class UserProfile {
        private String id;
        private String fullName;
        private String email;
        private String phone;
        private String region;
        private String referralCode;
        private java.math.BigDecimal walletBalance;
        private java.math.BigDecimal affiliateBalance;
        private int qualifyingReferrals;
        private String role;
    }
}
