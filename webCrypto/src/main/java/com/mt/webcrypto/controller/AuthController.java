package com.mt.webcrypto.controller;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mt.webcrypto.annotation.DecryptRequest;
import com.mt.webcrypto.annotation.EncryptResponse;
import com.mt.webcrypto.model.User;
import com.mt.webcrypto.payload.LoginRequest;
import com.mt.webcrypto.payload.OTPVerifyRequest;
import com.mt.webcrypto.payload.SignupRequest;
import com.mt.webcrypto.service.AuthService;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/signup")
    @EncryptResponse
    public User signup(@DecryptRequest(SignupRequest.class) SignupRequest req) throws Exception {
        System.out.println("Decrypted request: " + req);

        return authService.signup(req.email(), req.password(), req.name());
    }

    @PostMapping("/login")
    @EncryptResponse
    public String login(@DecryptRequest(LoginRequest.class) LoginRequest req) throws Exception {
        return authService.login(req.email(), req.password());
    }

    @PostMapping("/verify-otp")
    @EncryptResponse
    public String verifyOTP(@DecryptRequest(OTPVerifyRequest.class) OTPVerifyRequest req) throws Exception {
        System.out.println("Raw request body: " + req);

        return authService.verifyOTPAndGetJWT(req.email(), req.otp());
    }
}
