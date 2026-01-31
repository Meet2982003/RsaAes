package com.mt.webcrypto.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigInteger;
import java.security.KeyPair;
import java.security.interfaces.RSAPublicKey;
import java.util.Base64;
import java.util.Collections;
import java.util.List;
import java.util.Map;

@RestController
public class JwksController {

    @Autowired
    private KeyPair keyPair;

    @GetMapping("/.well-known/jwks.json")
    public Map<String, Object> getJwks() {
        RSAPublicKey publicKey = (RSAPublicKey) keyPair.getPublic();

        String n = base64UrlEncodeUnsigned(publicKey.getModulus());
        String e = base64UrlEncodeUnsigned(publicKey.getPublicExponent());
        Map<String, Object> jwk = Map.of(
                "kty", "RSA",
                "use", "enc",
                "alg", "RSA-OAEP-256",
                "kid", "server-key-1",
                "key_ops", List.of("encrypt", "wrapKey"),
                "ext", true,
                "n", n,
                "e", e);

        return Map.of("keys", Collections.singletonList(jwk));
    }

    // for no leading zero(0)
    private String base64UrlEncodeUnsigned(BigInteger value) {
        byte[] bytes = value.toByteArray();

        // Strip leading zero if present
        if (bytes[0] == 0x00) {
            byte[] tmp = new byte[bytes.length - 1];
            System.arraycopy(bytes, 1, tmp, 0, tmp.length);
            bytes = tmp;
        }

        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
