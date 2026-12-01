package com.agrolab.cultivos_service;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class CultivosServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(CultivosServiceApplication.class, args);
	}

}
