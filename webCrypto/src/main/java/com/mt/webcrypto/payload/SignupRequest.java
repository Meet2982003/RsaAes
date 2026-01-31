package com.mt.webcrypto.payload;

public record SignupRequest(String email, String password, String name, String captcha) {
}