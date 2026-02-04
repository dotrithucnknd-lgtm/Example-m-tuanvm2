package com.cereal_management;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class CerealManagementApplication {

	public static void main(String[] args) {
		SpringApplication.run(CerealManagementApplication.class, args);
	}

}
