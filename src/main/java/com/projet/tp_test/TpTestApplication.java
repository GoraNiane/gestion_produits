package com.projet.tp_test;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;

@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class TpTestApplication {

	public static void main(String[] args) {
		SpringApplication.run(TpTestApplication.class, args);
	}

}
