package com.mt.webcrypto.model;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

@Entity
@Data
public class OTP {
    @Id
    @GeneratedValue
    private Long id;
    private String email;
    private String otpCode;
    private LocalDateTime expiresAt;

}
