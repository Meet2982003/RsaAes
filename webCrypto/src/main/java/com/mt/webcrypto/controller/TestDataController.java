package com.mt.webcrypto.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mt.webcrypto.annotation.DecryptRequest;
import com.mt.webcrypto.annotation.EncryptResponse;
import com.mt.webcrypto.model.TestData;
import com.mt.webcrypto.repository.TestDataRepository;

@RestController
@RequestMapping("/test")
public class TestDataController {

    @Autowired
    private TestDataRepository testDataRepository;

    // @PostMapping("/save")
    // public ResponseEntity<TestData> saveTest(@RequestBody TestData data){
    // return new ResponseEntity<TestData>(testDataRepository.save(data),
    // HttpStatus.OK);
    // }

    @PostMapping("/save")
    @EncryptResponse
    public ResponseEntity<TestData> saveTest(@DecryptRequest(TestData.class) TestData data) {
        if (data == null) {
            return ResponseEntity.badRequest().body(null);
        }
        TestData savedData = testDataRepository.save(data);
        return new ResponseEntity<>(savedData, HttpStatus.OK);
    }

}