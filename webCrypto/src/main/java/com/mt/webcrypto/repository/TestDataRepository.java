package com.mt.webcrypto.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.mt.webcrypto.model.TestData;

public interface TestDataRepository extends JpaRepository<TestData, Long> {

}
