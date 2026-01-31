package com.mt.webcrypto.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.mt.webcrypto.model.OTP;

public interface OtpRepository extends JpaRepository<OTP, Long> {
     Optional<OTP> findByEmailAndOtpCode(String email, String otpCode);
}
