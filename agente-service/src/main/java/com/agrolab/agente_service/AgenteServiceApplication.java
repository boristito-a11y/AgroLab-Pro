package com.agrolab.agente_service;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class AgenteServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(AgenteServiceApplication.class, args);
	}

}
