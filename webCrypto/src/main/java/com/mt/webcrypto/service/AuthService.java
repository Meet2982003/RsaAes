package com.mt.webcrypto.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import com.mt.webcrypto.model.User;
import com.mt.webcrypto.repository.UserRepository;

@Service
public class AuthService {

    @Autowired
    private UserRepository userRepository;
    @Autowired
    private OTPService otpService;
    @Autowired
    private JwtService jwtService;

    private BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public User signup(String email, String password, String name) throws Exception {
        if (userRepository.findByEmail(email).isPresent()) {
            throw new Exception("Email already exists");
        }

        User user = new User();
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(password));
        user.setName(name);
        userRepository.save(user);

        otpService.generateOTP(email); // optional OTP verification

        return user;
    }

    public boolean checkPassword(String email, String password) {
        return userRepository.findByEmail(email)
                .filter(u -> passwordEncoder.matches(password, u.getPassword()))
                .isPresent();
    }

    public String login(String email, String password) throws Exception {
        // Check if email exists
        if (userRepository.findByEmail(email).isEmpty()) {
            throw new Exception("Email not found");
        }

        // Check password validity
        if (!checkPassword(email, password)) {
            throw new Exception("Invalid credentials");
        }

        // Generate OTP if 2FA enabled, otherwise return JWT directly
        otpService.generateOTP(email);

        // Respond with JSON to indicate that OTP is required
        return "{\"requiresOtp\": true, \"message\": \"OTP sent\"}";
    }

    public String verifyOTPAndGetJWT(String email, String otp) throws Exception {
        if (!otpService.verifyOTP(email, otp)) {
            throw new Exception("Invalid OTP");
        }

        return jwtService.generateToken(email);
    }
}
