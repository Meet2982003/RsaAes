package com.mt.webcrypto.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.mt.webcrypto.model.User;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);
}
