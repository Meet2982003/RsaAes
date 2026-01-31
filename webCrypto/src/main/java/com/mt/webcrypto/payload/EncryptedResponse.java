package com.mt.webcrypto.payload;

public record EncryptedResponse(String encryptedKey,
                String iv,
                String cipherText) {

}
