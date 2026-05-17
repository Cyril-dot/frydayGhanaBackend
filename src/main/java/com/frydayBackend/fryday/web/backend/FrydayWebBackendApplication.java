package com.frydayBackend.fryday.web.backend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class FrydayWebBackendApplication {

	public static void main(String[] args) {
		SpringApplication.run(FrydayWebBackendApplication.class, args);
	}

}