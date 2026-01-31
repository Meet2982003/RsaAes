package com.mt.webcrypto.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.mt.webcrypto.model.OTP;
import com.mt.webcrypto.repository.OtpRepository;

import java.time.LocalDateTime;
import java.util.Random;

@Service
public class OTPService {

    @Autowired
    private OtpRepository otpRepository;
    private final Random random = new Random();

    public String generateOTP(String email) {
        String otp = String.format("%06d", random.nextInt(999999));
        OTP otpEntity = new OTP();
        otpEntity.setEmail(email);
        otpEntity.setOtpCode(otp);
        otpEntity.setExpiresAt(LocalDateTime.now().plusMinutes(5));
        System.out.println(otp);
        otpRepository.save(otpEntity);
        return otp;
    }

    public boolean verifyOTP(String email, String otp) {
        return otpRepository.findByEmailAndOtpCode(email, otp)
                .filter(o -> o.getExpiresAt().isAfter(LocalDateTime.now()))
                .isPresent();
    }
}
