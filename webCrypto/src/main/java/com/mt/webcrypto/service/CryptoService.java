package com.mt.webcrypto.service;

import org.springframework.stereotype.Service;

import javax.crypto.BadPaddingException;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.OAEPParameterSpec;
import javax.crypto.spec.PSource;
import javax.crypto.spec.SecretKeySpec;
import java.security.*;
import java.security.spec.MGF1ParameterSpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;

@Service
public class CryptoService {

    private final KeyPair keyPair;
    private static final int AES_KEY_BITS = 256;
    private static final int GCM_IV_BYTES = 12;

    public CryptoService(KeyPair keyPair) {
        this.keyPair = keyPair;
    }

    public KeyPair getKeyPair() {
        return keyPair;
    }

    public String decryptHybrid(String encryptedKeyB64, String ivB64, String cipherTextB64) throws Exception {
        byte[] encryptedKey = Base64.getDecoder().decode(encryptedKeyB64);
        byte[] iv = Base64.getDecoder().decode(ivB64);
        byte[] cipherText = Base64.getDecoder().decode(cipherTextB64);

        Cipher rsaCipher = Cipher.getInstance("RSA/ECB/OAEPWithSHA-256AndMGF1Padding");
        OAEPParameterSpec oaepParams = new OAEPParameterSpec(
                "SHA-256",
                "MGF1",
                new MGF1ParameterSpec("SHA-256"),
                PSource.PSpecified.DEFAULT);
        rsaCipher.init(Cipher.DECRYPT_MODE, keyPair.getPrivate(), oaepParams);

        byte[] aesKey;
        try {
            aesKey = rsaCipher.doFinal(encryptedKey);
        } catch (BadPaddingException e) {
            throw new IllegalArgumentException("RSA unwrap failed. Is client using the correct public key?", e);
        }

        Cipher aesCipher = Cipher.getInstance("AES/GCM/NoPadding");
        SecretKeySpec keySpec = new SecretKeySpec(aesKey, "AES");
        aesCipher.init(Cipher.DECRYPT_MODE, keySpec, new GCMParameterSpec(128, iv));
        byte[] plain = aesCipher.doFinal(cipherText);

        return new String(plain, java.nio.charset.StandardCharsets.UTF_8);
    }

    public EncryptedPayload encryptHybridForRecipient(String recipientPublicKeyB64, String plaintext) throws Exception {
        KeyGenerator keyGen = KeyGenerator.getInstance("AES");
        keyGen.init(AES_KEY_BITS);
        SecretKey aesKey = keyGen.generateKey();

        byte[] iv = new byte[GCM_IV_BYTES];
        SecureRandom random = new SecureRandom();
        random.nextBytes(iv);

        Cipher aesCipher = Cipher.getInstance("AES/GCM/NoPadding");
        aesCipher.init(Cipher.ENCRYPT_MODE, aesKey, new GCMParameterSpec(128, iv));
        byte[] cipherText = aesCipher.doFinal(plaintext.getBytes(java.nio.charset.StandardCharsets.UTF_8));

        PublicKey recipientPubKey = parsePublicKeyFromBase64(recipientPublicKeyB64);

        Cipher rsaCipher = Cipher.getInstance("RSA/ECB/OAEPWithSHA-256AndMGF1Padding");
        rsaCipher.init(Cipher.ENCRYPT_MODE, recipientPubKey);
        byte[] encryptedAesKey = rsaCipher.doFinal(aesKey.getEncoded());

        return new EncryptedPayload(
                Base64.getEncoder().encodeToString(encryptedAesKey),
                Base64.getEncoder().encodeToString(iv),
                Base64.getEncoder().encodeToString(cipherText));
    }

    private PublicKey parsePublicKeyFromBase64(String base64PublicKey) throws Exception {
        byte[] keyBytes = Base64.getDecoder().decode(base64PublicKey);
        X509EncodedKeySpec spec = new X509EncodedKeySpec(keyBytes);
        return KeyFactory.getInstance("RSA").generatePublic(spec);
    }

    public record EncryptedPayload(String encryptedKey, String iv, String cipherText) {
    }
}
