package com.mt.webcrypto.config;

import com.mt.webcrypto.annotation.DecryptRequestResolver;
import com.mt.webcrypto.annotation.EncryptResponseAdvice;
import com.mt.webcrypto.service.CryptoService;
import com.mt.webcrypto.service.RateLimiterService;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.HandlerMethodReturnValueHandler;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.List;

@Configuration
@EnableWebSecurity
public class WebSecurityConfig implements WebMvcConfigurer {

    // Dependencies for crypto service, rate limiter, object mapper, and crypto
    // config
    private final CryptoService cryptoService;
    private final ObjectMapper objectMapper;
    private final RateLimiterService rateLimiterService;
    private final CryptoConfig cryptoConfig; // Add CryptoConfig here

    // Constructor injection for all the required services and configurations
    public WebSecurityConfig(CryptoService cryptoService, ObjectMapper objectMapper,
            RateLimiterService rateLimiterService, CryptoConfig cryptoConfig) {
        this.cryptoService = cryptoService;
        this.objectMapper = objectMapper;
        this.rateLimiterService = rateLimiterService;
        this.cryptoConfig = cryptoConfig; // Initialize CryptoConfig
    }

    // CORS Configuration
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(List.of("http://localhost:3000")); // Allow requests from frontend
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS")); // Allow multiple HTTP methods
        config.setAllowedHeaders(List.of("*")); // Allow all headers
        config.setAllowCredentials(true); // Allow credentials (cookies, etc.)
        config.setExposedHeaders(List.of("Authorization")); // Expose the Authorization header to frontend

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config); // Apply to all endpoints
        return source;
    }

    // Register custom argument resolvers for decryption and response encryption
    @Override
    public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
        // Inject DecryptRequestResolver with required parameters
        resolvers.add(new DecryptRequestResolver(cryptoService, objectMapper, cryptoConfig, rateLimiterService));
    }

    // Register custom return value handlers for encryption in the response
    @Override
    public void addReturnValueHandlers(List<HandlerMethodReturnValueHandler> handlers) {
        // Inject EncryptResponseAdvice with CryptoService
        // handlers.add(new EncryptResponseAdvice(cryptoService, cryptoConfig));
    }

    // Security Filter Chain
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable()) // Disable CSRF for stateless APIs
                .cors(cors -> cors.configure(http)) // Enable CORS support
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(
                                "/.well-known/jwks.json", // JWKS endpoint should be public
                                "/api/auth/login", // Login endpoint
                                "/api/auth/signup", // Registration endpoint
                                "/api/auth/refresh", // Token refresh (optional)
                                "/api/auth/verify-otp",
                                "/health", // Health check endpoint
                                "/error" // Error page endpoint
                        ).permitAll() // Permit these endpoints without authentication
                        .anyRequest().authenticated() // Any other requests need to be authenticated
                )
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS)) // Stateless
                                                                                                              // session
                .formLogin(form -> form.disable()) // Disable default form login
                .httpBasic(basic -> basic.disable()); // Optional: Disable HTTP Basic Auth

        return http.build();
    }
}
