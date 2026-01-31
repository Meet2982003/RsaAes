package com.mt.webcrypto.annotation;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mt.webcrypto.config.CryptoConfig;
import com.mt.webcrypto.service.CryptoService;
import com.mt.webcrypto.service.RateLimiterService;

import io.github.bucket4j.Bucket;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice;
import jakarta.servlet.http.HttpServletRequest;

import java.util.Map;

@Component
public class EncryptResponseAdvice implements ResponseBodyAdvice<Object> {

    private final CryptoService cryptoService;
    private final CryptoConfig cryptoConfig;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private HttpServletRequest httpRequest;

    @Autowired
    private RateLimiterService rateLimiterService;

    public EncryptResponseAdvice(CryptoService cryptoService, CryptoConfig cryptoConfig) {
        this.cryptoService = cryptoService;
        this.cryptoConfig = cryptoConfig;
    }

    @Override
    public boolean supports(MethodParameter returnType, Class<? extends HttpMessageConverter<?>> converterType) {
        return returnType.hasMethodAnnotation(EncryptResponse.class)
                || returnType.getContainingClass().isAnnotationPresent(EncryptResponse.class);
    }

    @Override
    public Object beforeBodyWrite(Object body, MethodParameter returnType, MediaType selectedContentType,
            Class<? extends HttpMessageConverter<?>> selectedConverterType,
            ServerHttpRequest request, ServerHttpResponse response) {

        if (!cryptoConfig.isEncryptionEnabled()) {
            System.out.println("Encryption is disabled, returning raw body.");
            return body;
        }

        // Rate limiting
        String clientId = httpRequest.getRemoteAddr();
        Bucket bucket = rateLimiterService.resolveBucket(clientId);
        if (!bucket.tryConsume(1)) {
            response.setStatusCode(HttpStatus.TOO_MANY_REQUESTS);
            Map<String, String> errorResponse = Map.of(
                    "error", "Rate limit exceeded. You can try again later.");
            System.out.println("Rate limit exceeded for client: " + clientId);
            return errorResponse;
        }

        try {
            String clientPublicKey = (String) httpRequest.getAttribute("clientPublicKey");
            if (clientPublicKey == null || clientPublicKey.isBlank()) {
                System.out.println("Client did not provide public key, returning raw body.");
                return body;
            }

            String plaintext = objectMapper.writeValueAsString(body);
            System.out.println("Response before encryption: " + plaintext);

            var encrypted = cryptoService.encryptHybridForRecipient(clientPublicKey, plaintext);

            return new com.mt.webcrypto.payload.EncryptedResponse(
                    encrypted.encryptedKey(),
                    encrypted.iv(),
                    encrypted.cipherText());

        } catch (Exception e) {
            throw new RuntimeException("Response encryption failed: " + e.getMessage(), e);
        }
    }
}
