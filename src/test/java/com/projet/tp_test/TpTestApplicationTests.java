package com.projet.tp_test;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.security.SecureRandom;
import java.util.Base64;

@SpringBootTest
@ActiveProfiles("test")
class TpTestApplicationTests {

	@DynamicPropertySource
	static void registerDynamicProperties(DynamicPropertyRegistry registry) {
		byte[] bytes = new byte[32];
		new SecureRandom().nextBytes(bytes);
		registry.add("app.jwt.secret-base64", () -> Base64.getEncoder().encodeToString(bytes));
	}

	@Test
	void contextLoads() {
	}

}
