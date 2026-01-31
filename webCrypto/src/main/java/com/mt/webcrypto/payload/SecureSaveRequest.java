package com.mt.webcrypto.payload;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.mt.webcrypto.config.StringDeserializer;

@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown = true)
public record SecureSaveRequest(
        String encryptedKey,
        String iv,
        String cipherText,
        @JsonDeserialize(using = StringDeserializer.class) String clientPublicKey) {
}
