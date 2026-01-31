package com.mt.webcrypto.annotation;

import java.io.BufferedReader;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mt.webcrypto.config.CryptoConfig;
import com.mt.webcrypto.payload.SecureSaveRequest;
import com.mt.webcrypto.service.CryptoService;
import com.mt.webcrypto.service.RateLimiterService;

import io.github.bucket4j.Bucket;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class DecryptRequestResolver implements HandlerMethodArgumentResolver {

    private final CryptoService cryptoService;
    private final ObjectMapper mapper;
    private final CryptoConfig cryptoConfig;
    private final RateLimiterService rateLimiterService;

    public DecryptRequestResolver(CryptoService cryptoService, ObjectMapper mapper, CryptoConfig cryptoConfig,
            RateLimiterService rateLimiterService) {
        this.cryptoService = cryptoService;
        this.mapper = mapper;
        this.cryptoConfig = cryptoConfig;
        this.rateLimiterService = rateLimiterService;
    }

    @Override
    public boolean supportsParameter(MethodParameter parameter) {
        return parameter.hasParameterAnnotation(DecryptRequest.class);
    }

    @Override
    public Object resolveArgument(
            MethodParameter parameter,
            ModelAndViewContainer mavContainer,
            NativeWebRequest webRequest,
            WebDataBinderFactory binderFactory) throws Exception {

        HttpServletRequest request = webRequest.getNativeRequest(HttpServletRequest.class);

        // Check rate limit before processing further
        String clientId = request.getRemoteAddr(); // You can replace this with a custom identifier like API key
        Bucket bucket = rateLimiterService.resolveBucket(clientId);

        if (!bucket.tryConsume(1)) {
            // If rate limit is exceeded, return a proper ResponseEntity with error message
            // and status
            HttpServletResponse response = webRequest.getNativeResponse(HttpServletResponse.class);
            if (response != null) {
                response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value()); // 429 Too Many Requests
                response.getWriter().write("{\"error\": \"Rate limit exceeded. You can try again later.\"}");
            }
            return null; // Prevent further processing of the request
        }

        // Read encrypted request body
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = request.getReader()) {
            String line;
            while ((line = reader.readLine()) != null)
                sb.append(line);
        }

        // Log the raw encrypted data
        String body = sb.toString();
        System.out.println("Raw encrypted payload: " + body);

        // Check if body is empty or null
        if (body == null || body.trim().isEmpty()) {
            System.out.println("⚠️  Request body is empty!");
            throw new RuntimeException("Request body cannot be empty");
        }

        // If encryption is disabled, just deserialize the request body
        if (!cryptoConfig.isEncryptionEnabled()) {
            try {
                Object result = mapper.readValue(body, parameter.getParameterType());
                if (result == null) {
                    throw new RuntimeException("Failed to deserialize request body - resulted in null");
                }
                return result;
            } catch (Exception e) {
                System.out.println("Error deserializing unencrypted body: " + e.getMessage());
                throw new RuntimeException("Failed to deserialize request body: " + e.getMessage(), e);
            }
        }

        // Otherwise, decrypt the encrypted data
        String decryptedJson = null;
        SecureSaveRequest secureRequest = null;
        try {
            secureRequest = mapper.readValue(body, SecureSaveRequest.class);

            // Log the decrypted key, iv, and ciphertext (for debugging)
            System.out.println("Decrypted payload components: " +
                    "\nEncrypted Key: " + secureRequest.encryptedKey() +
                    "\nIV: " + secureRequest.iv() +
                    "\nCiphertext: " + secureRequest.cipherText());

            // Decrypt the payload using RSA and AES
            decryptedJson = cryptoService.decryptHybrid(
                    secureRequest.encryptedKey(),
                    secureRequest.iv(),
                    secureRequest.cipherText());
            System.out.println("Decrypted JSON: " + decryptedJson);

        } catch (com.fasterxml.jackson.databind.exc.MismatchedInputException e) {
            System.out.println("❌ Deserialization error - clientPublicKey might be malformed: " + e.getMessage());
            throw new RuntimeException("Invalid payload format: " + e.getMessage(), e);
        } catch (Exception e) {
            System.out.println("Error during decryption: " + e.getMessage());
            throw new RuntimeException("Decryption failed: " + e.getMessage(), e);
        }

        // Store client public key (if present) for response encryption
        if (secureRequest != null && secureRequest.clientPublicKey() != null
                && !secureRequest.clientPublicKey().isBlank()) {
            request.setAttribute("clientPublicKey", secureRequest.clientPublicKey());
        }

        // If the decrypted JSON is stringified, remove the quotes and escape sequences
        if (decryptedJson.startsWith("\"") && decryptedJson.endsWith("\"")) {
            decryptedJson = decryptedJson.substring(1, decryptedJson.length() - 1)
                    .replace("\\\"", "\""); // Unescape quotes
            System.out.println("Decrypted JSON after unwrapping: " + decryptedJson);
        }

        // Deserialize the decrypted JSON into the target class
        DecryptRequest annotation = parameter.getParameterAnnotation(DecryptRequest.class);
        Class<?> targetClass = annotation.value();

        try {
            return mapper.readValue(decryptedJson, targetClass);
        } catch (Exception e) {
            System.out.println("Error during deserialization: " + e.getMessage());
            throw new RuntimeException("Decrypted payload deserialization failed", e);
        }
    }
}
