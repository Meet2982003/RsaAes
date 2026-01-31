package com.mt.webcrypto.payload;

public record LoginRequest(String email, String password, String otp) {
}