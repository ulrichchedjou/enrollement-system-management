package com.kfokam48.signUpManager;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class SignUpManagerApplication {

	public static void main(String[] args) {
		SpringApplication.run(SignUpManagerApplication.class, args);
	}

}
