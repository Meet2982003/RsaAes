package com.mt.webcrypto.payload;

public record OTPVerifyRequest(String email, String otp) {
}