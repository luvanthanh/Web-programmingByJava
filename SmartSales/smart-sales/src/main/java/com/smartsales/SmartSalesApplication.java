package com.smartsales;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class SmartSalesApplication {

	public static void main(String[] args) {

		SpringApplication.run(
				SmartSalesApplication.class,
				args
		);
	}
}