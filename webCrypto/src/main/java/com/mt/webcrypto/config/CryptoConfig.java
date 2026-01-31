package com.mt.webcrypto.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import lombok.Data;

@Component
@Data
public class CryptoConfig {

    @Value("${app.encryption.enabled:true}")
    private boolean encryptionEnabled;
}