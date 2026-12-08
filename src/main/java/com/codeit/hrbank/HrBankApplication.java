package com.codeit.hrbank;

import com.codeit.hrbank.storage.FileStorage;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

import java.io.ByteArrayInputStream;
import java.util.UUID;

@SpringBootApplication
public class HrBankApplication {

    public static void main(String[] args) {
        SpringApplication.run(HrBankApplication.class, args);
    }
    @Bean
    CommandLineRunner checkStorage(FileStorage fileStorage) {
        return args -> {
            String fileName = UUID.randomUUID().toString();
            fileStorage.put(fileName, new ByteArrayInputStream(new byte[] {1, 2, 3}));
            System.out.println("저장된 파일명: " + fileName);
        };
    }
}
